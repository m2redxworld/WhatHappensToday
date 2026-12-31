package com.m2redx.whtandroid.domain.speech

import com.m2redx.whtandroid.core.time.TurkishLocale
import com.m2redx.whtandroid.domain.model.RecurrenceRule
import java.time.DateTimeException
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.Month
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters

/**
 * What a sentence says about when something happens.
 *
 * @property title the sentence without the parts that were understood.
 * @property date null when no day was mentioned and none follows from the time.
 * @property end at or before [start] means the next day.
 * @property isAllDay it was said to take the whole day, which is more than not naming a time.
 */
data class SpokenPlan(
    val title: String,
    val date: LocalDate? = null,
    val start: LocalTime? = null,
    val end: LocalTime? = null,
    val recurrence: RecurrenceRule? = null,
    val isAllDay: Boolean = false,
)

/**
 * Finds the day, time and repetition in a Turkish sentence, such as "yarın akşam 7'de spor".
 *
 * Follows fixed rules and leaves alone what it is not sure about: those words simply stay in the title.
 *
 * @param openedDay the day the user is adding to, if they chose one; used when the sentence names no other.
 */
fun readSpokenPlan(text: String, now: LocalDateTime, openedDay: LocalDate? = null): SpokenPlan =
    SpokenPlanReader(text.trim(), now, openedDay).read()

private class SpokenPlanReader(private val text: String, private val now: LocalDateTime, private val openedDay: LocalDate?) {

    private val today = now.toLocalDate()

    /** Lowercase, with everything that was understood blanked out. Always as long as [text]. */
    private val rest = StringBuilder(withTurkishLetters(text.lowercase(TurkishLocale)))

    private var date: LocalDate? = null

    /** Set when a weekday was named without saying which week. */
    private var isNextWeekday = false
    private var start: LocalTime? = null
    private var end: LocalTime? = null
    private var recurrence: RecurrenceRule? = null

    /** Set when only that was said, so that the day decides on which one. */
    private var period: ChronoUnit? = null

    /** The day was named as 29 February, whatever [date] became. */
    private var isLeapDay = false

    /** After midnight belongs to the evening before in speech, but not in a calendar. */
    private var isAfterMidnight = false

    fun read(): SpokenPlan {
        // Some letters of other languages change their length, and positions would no longer match.
        if (rest.length != text.length) return SpokenPlan(text)
        readDelay()
        readRepetition()
        if (recurrence == null && date == null) readDate()
        if (start == null) readTime()
        val isAllDay = start == null && take(AllDay) { true }
        return SpokenPlan(title(), resolveDate(), start, end, recurrence, isAllDay)
    }

    /** "2 saat sonra", "yarım saat sonra", "3 gün sonra". */
    private fun readDelay() = take(Delay) { match ->
        val (amount, half, unit) = match.destructured
        val isHalf = half.isNotEmpty()
        val count = if (amount == "yarım") 0 else number(amount) ?: return@take false
        if ((amount == "yarım" || isHalf) && unit != "saat") return@take false
        when (unit) {
            "dakika", "dk" -> setMoment(now.plusMinutes(count.toLong()))
            "saat" -> setMoment(now.plusMinutes(count * 60L + if (isHalf || count == 0) 30 else 0))
            "gün" -> date = today.plusDays(count.toLong())
            "hafta" -> date = today.plusWeeks(count.toLong())
            else -> date = today.plusMonths(count.toLong())
        }
        true
    }

    private fun setMoment(at: LocalDateTime) {
        date = at.toLocalDate()
        start = at.toLocalTime().truncatedTo(ChronoUnit.MINUTES)
    }

    private fun readRepetition() {
        take(Workdays) {
            recurrence = RecurrenceRule.Weekly(DayOfWeek.entries.take(5).toSet())
            true
        } || take(Weekends) {
            recurrence = RecurrenceRule.Weekly(setOf(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY))
            true
        } || take(EveryDay) {
            recurrence = RecurrenceRule.Daily
            true
        } || take(EveryWeekday) { match ->
            val isRepeated = match.groupValues[1].isNotEmpty() || match.groupValues[3].isNotEmpty() ||
                PluralWeekday.containsMatchIn(match.value)
            if (isRepeated) {
                val days = Regex(WEEKDAY).findAll(match.value).mapNotNull { Weekdays[it.value] }.toSet()
                recurrence = RecurrenceRule.Weekly(days)
            }
            isRepeated
        } || take(EveryWeek) {
            period = ChronoUnit.WEEKS
            true
        } || take(EveryMonthDay) { match ->
            val day = match.groupValues.drop(1).firstOrNull { it.isNotEmpty() }?.let(::number)
            if (day == null || day !in 1..31) return@take false
            recurrence = RecurrenceRule.Monthly(day)
            true
        } || take(EveryMonthEdge) { match ->
            val isStart = match.groupValues.any { it == "ilk" || it == "baş" }
            recurrence = RecurrenceRule.Monthly(if (isStart) 1 else 31)
            true
        } || take(EveryMonth) {
            period = ChronoUnit.MONTHS
            true
        } || take(EveryYear) {
            period = ChronoUnit.YEARS
            true
        }
    }

    private fun readDate() {
        take(NamedDate) { match ->
            val (day, month, year) = match.destructured
            setDate(day.toInt(), Months.indexOf(month) + 1, year.toIntOrNull())
        } || take(NumericDate) { match ->
            val (day, month, year) = match.destructured
            setDate(day.toInt(), month.toInt(), year.toIntOrNull())
        } || take(DayOfMonth) { match ->
            val day = match.groupValues[1].toInt()
            // A month without that day is skipped.
            date = generateSequence(today) { it.plusDays(1) }.take(62).firstOrNull { it.dayOfMonth == day }
            date != null
        } || take(DayAfterTomorrow) {
            date = today.plusDays(2)
            true
        } || take(Tomorrow) {
            date = today.plusDays(1)
            true
        } || take(Today) {
            date = today
            true
        } || take(NextWeek) { match ->
            val weekday = Weekdays[match.groupValues[1]]
            val inAWeek = today.plusWeeks(1)
            date = if (weekday == null) inAWeek else inAWeek.with(DayOfWeek.MONDAY).with(TemporalAdjusters.nextOrSame(weekday))
            true
        } || take(Weekend) {
            date = today.with(TemporalAdjusters.nextOrSame(DayOfWeek.SATURDAY))
            true
        } || take(Weekday) { match ->
            // "Salı ve perşembe" is two days, which one plan cannot hold.
            if (Regex(WEEKDAY + WORD_END).findAll(rest).count() > 1) return@take false
            date = today.with(TemporalAdjusters.nextOrSame(Weekdays.getValue(match.groupValues[1])))
            isNextWeekday = true
            true
        }
    }

    /** @param year null for the next time that day comes. */
    private fun setDate(day: Int, month: Int, year: Int?): Boolean {
        if (period == ChronoUnit.YEARS && day == 29 && month == 2 && year == null) {
            isLeapDay = true
            date = RecurrenceRule.Yearly(Month.FEBRUARY, day).firstFrom(today)
            return true
        }
        date = try {
            val candidate = LocalDate.of(year ?: today.year, month, day)
            if (year == null && candidate < today) candidate.plusYears(1) else candidate
        } catch (_: DateTimeException) {
            return false
        }
        return true
    }

    private fun readTime() {
        take(Midnight) {
            start = LocalTime.MIDNIGHT
            isAfterMidnight = true
            true
        } || take(TimeRange) { match ->
            val (part, _, hour, minutes, separator, endHour, endMinutes, ending, closing) = match.destructured
            val isCertain = when {
                separator.isBlank() -> false
                separator.trim() in setOf("-", "–") -> minutes.isNotBlank() && endMinutes.isNotBlank()
                separator.trim() in setOf("ile", "ve") -> closing.trim().startsWith("ara")
                else -> (ending.isNotEmpty() || closing.isNotBlank()) && hour != "bir"
            }
            val from = if (isCertain) time(hour, minutes, part) else null
            val to = number(endHour)?.takeIf { it <= 24 }?.let { LocalTime.of(it % 24, minute(endMinutes)) }
            if (from == null || to == null) return@take false
            start = from
            val laterToday = to.plusHours(12).takeIf { to.hour in 1..12 && it > from }
            end = if (to > from) to else laterToday ?: to
            true
        } || take(MinutesPast) { match ->
            val (part, hour, minutes) = match.destructured
            val past = if (minutes == "çeyrek") 15 else number(minutes)
            start = time(hour, "", part)?.plusMinutes((past ?: return@take false).toLong())
            start != null
        } || take(MinutesTo) { match ->
            val (part, hour, minutes) = match.destructured
            val left = if (minutes == "çeyrek") 15 else number(minutes)
            start = time(hour, "", part)?.minusMinutes((left ?: return@take false).toLong())
            start != null
        } || take(PlainTime) { match ->
            val (part, clock, hour, minutes, at) = match.destructured
            val isAtEnd = match.range.last >= rest.trimEnd().lastIndex
            val isHalf = minutes.trim() == "buçuk"
            val isCertain = when {
                clock.isNotEmpty() || (minutes.isNotEmpty() && !isHalf) -> true
                part.isNotEmpty() -> at.isNotEmpty() || isHalf || isAtEnd
                // "Onda" and "birde" are usually not about the time, and "ikide bir" never is.
                hour == "bir" || hour == "on" -> isHalf && at.isNotEmpty()
                else -> at.isNotEmpty() && !rest.startsWith(" bir", match.range.last + 1)
            }
            start = if (isCertain) time(hour, minutes, part) else null
            start != null
        }
    }

    /** Null when there is no such time. Decides between morning and evening where that was not said. */
    private fun time(hour: String, minutes: String, partBefore: String): LocalTime? {
        val said = number(hour)?.takeIf { it <= 24 } ?: return null
        val minute = minute(minutes).takeIf { it < 60 } ?: return null
        val part = partBefore.trim().ifEmpty { PartOfDay.find(rest)?.value.orEmpty() }
        val isExact = said > 12 || said == 0 || (hour.length == 2 && hour.startsWith("0"))
        val inDay = when {
            isExact -> said % 24
            part.startsWith("sabah") || part == "öğleden önce" -> said
            part.startsWith("gece") -> when {
                said == 12 -> 0
                said >= 7 -> said + 12
                else -> said
            }
            part.startsWith("öğle") && part != "öğleden sonra" -> if (said < 6) said + 12 else said
            part.isNotEmpty() -> if (said < 12) said + 12 else said
            said < 7 -> said + 12
            // Eight o'clock is in the evening once the morning is over.
            said < 12 && (date ?: openedDay ?: today) == today && recurrence == null &&
                LocalTime.of(said, minute) <= now.toLocalTime() && LocalTime.of(said + 12, minute) > now.toLocalTime() -> said + 12
            else -> said
        }
        isAfterMidnight = part.startsWith("gece") && inDay < 6
        return LocalTime.of(inDay, minute)
    }

    /** From ":30" or " buçuk". */
    private fun minute(text: String): Int = when {
        text.isBlank() -> 0
        text.trim() == "buçuk" -> 30
        else -> text.drop(1).toInt()
    }

    private fun resolveDate(): LocalDate? {
        val time = start
        val isOver = time != null && !isAfterMidnight && time <= now.toLocalTime()
        val rule = recurrence
        if (rule != null) {
            val first = openedDay?.takeIf { it > today } ?: if (isOver) today.plusDays(1) else today
            return rule.firstFrom(first)
        }
        val named = date
        val day = when {
            named != null && isNextWeekday && named == today && (time == null || isOver) -> named.plusWeeks(1)
            named != null -> named
            time == null -> openedDay
            openedDay != null && openedDay != today -> openedDay
            else -> if (isOver) today.plusDays(1) else today
        }
        val calendarDay = if (isAfterMidnight) day?.plusDays(1) else day
        if (period == null) return calendarDay
        val first = calendarDay ?: today
        recurrence = when (period) {
            ChronoUnit.WEEKS -> RecurrenceRule.Weekly(setOf(first.dayOfWeek))
            ChronoUnit.MONTHS -> RecurrenceRule.Monthly(first.dayOfMonth)
            else -> RecurrenceRule.Yearly(first.month, if (isLeapDay) 29 else first.dayOfMonth)
        }
        return first
    }

    private fun title(): String {
        val kept = text.mapIndexed { index, letter -> if (rest[index] == TAKEN) ' ' else letter }.joinToString("")
            .replace(Regex("""\s+(?=[,.;])"""), "")
            .replace(Regex("""\s+"""), " ")
            .trim { it.isWhitespace() || it in ",;.-–" }
        return kept.ifEmpty { text }
    }

    /** Blanks out the first match that [use] accepts. */
    private fun take(pattern: Regex, use: (MatchResult) -> Boolean): Boolean {
        val match = pattern.findAll(rest.toString()).firstOrNull(use) ?: return false
        match.range.forEach { rest[it] = TAKEN }
        return true
    }
}

private const val TAKEN = '\u0000'

private val Weekdays = mapOf(
    "pazartesi" to DayOfWeek.MONDAY,
    "salı" to DayOfWeek.TUESDAY,
    "çarşamba" to DayOfWeek.WEDNESDAY,
    "perşembe" to DayOfWeek.THURSDAY,
    "cumartesi" to DayOfWeek.SATURDAY,
    "cuma" to DayOfWeek.FRIDAY,
    "pazar" to DayOfWeek.SUNDAY,
)
private val Months = listOf(
    "ocak", "şubat", "mart", "nisan", "mayıs", "haziran", "temmuz", "ağustos", "eylül", "ekim", "kasım", "aralık",
)
private val Numbers: Map<String, Int> = buildMap {
    val ones = listOf("bir", "iki", "üç", "dört", "beş", "altı", "yedi", "sekiz", "dokuz")
    val tens = listOf("on", "yirmi", "otuz", "kırk", "elli")
    ones.forEachIndexed { index, one -> put(one, index + 1) }
    // Before a vowel: "dördü beş geçe".
    put("dörd", 4)
    tens.forEachIndexed { index, ten ->
        put(ten, (index + 1) * 10)
        ones.forEachIndexed { one, name -> put("$ten $name", (index + 1) * 10 + one + 1) }
    }
}

private fun number(text: String): Int? = text.toIntOrNull() ?: Numbers[text]

private const val WORD_START = """(?<![\p{L}\d:.,'’])"""
private const val WORD_END = """(?![\p{L}\d:'’])"""
private const val AT = """['’]?[dt][ae]"""
private const val PART =
    "sabahleyin|sabah|öğleden önce|öğleden sonra|öğleyin|öğlen|öğle|ikindi|akşamüstü|akşamleyin|akşam|geceleyin|gece"
private const val MINUTES = """[:.]\d{2}|\s+buçuk"""

// The longest first, so that "cumartesi" is not read as "cuma".
private val WEEKDAY = Weekdays.keys.sortedByDescending { it.length }.joinToString("|", "(?:", ")")
private val NUMBER = Numbers.keys.sortedByDescending { it.length }.joinToString("|", "(?:\\d{1,3}|", ")")

/** "yarın" by "yarin", for everything the patterns below look for. "Geçe" is missing, because "gece" is a word too. */
private val WithoutTurkishLetters: Map<String, String> = (
    Weekdays.keys + Months + Numbers.keys.flatMap { it.split(' ') } + listOf(
        "yarın", "yarım", "bugün", "öbür", "önümüzdeki", "gün", "günü", "günleri", "ayın", "içi", "buçuk", "çeyrek",
        "öğle", "akşam", "akşamüstü", "yarısı", "arası", "civarı", "sularında", "için", "yıl", "başı", "tüm", "bütün",
    )
    ).associateBy(::withoutTurkishLetters).filter { (plain, word) -> plain != word }

/** Endings may follow. "Beste" is a name, not five o'clock. */
private val PlainWord = Regex(
    WORD_START + """(?!beste(?!\p{L}))""" + WithoutTurkishLetters.keys.sortedByDescending { it.length }.joinToString("|", "(?:", ")"),
)

/** Many people type without them. Keeps the length; words that do have such a letter are left alone. */
private fun withTurkishLetters(lowercase: String): String =
    PlainWord.replace(lowercase) { WithoutTurkishLetters.getValue(it.value) }

private fun withoutTurkishLetters(word: String): String =
    word.map { letter -> "ığüşöç".indexOf(letter).let { if (it < 0) letter else "igusoc"[it] } }.joinToString("")

private fun words(pattern: String) = Regex(WORD_START + pattern + WORD_END)

private val PartOfDay = words("(?:$PART)")
private val AllDay = words("""(?:tüm|bütün)\s+gün""")
private val Delay = words("""($NUMBER|yarım)(\s+buçuk)?\s+(dakika|dk|saat|gün|hafta|ay)\s+sonra""")
private val Workdays = words("""(?:her\s+)?hafta\s?içi(?:\s+her\s+gün)?""")
private val Weekends = words("""her\s+hafta\s?sonu""")

/** Leaves "sabah" in "her sabah", which the time still needs. */
private val EveryDay = words("""(?:her\s?gün|her(?=\s+(?:$PART)$WORD_END))""")
private val EveryWeekday = words(
    """(her\s+(?:hafta\s+)?)?$WEEKDAY(?:l[ae]r[ıi])?((?:\s*,\s*|\s+ve\s+|\s+)$WEEKDAY(?:l[ae]r[ıi])?)*(\s+günleri)?(?:\s+günü)?""",
)
private val PluralWeekday = Regex("""l[ae]r[ıi]$WORD_END""")
private val EveryWeek = words("""her\s+hafta""")

/** Without "ayın" only with digits, because "her ay onu ara" is about a person. */
private val EveryMonthDay = words(
    """her\s+(?:ayın\s+($NUMBER)['’]?s?[ıiuü](?:n[dt]?[ae])?|ay\s+(?:ayın\s+)?(\d{1,2})['’]?s?[ıiuü](?:n[dt]?[ae])?|ayın\s+(\d{1,2})\.?\s+günü(?:nde)?)""",
)
private val EveryMonthEdge = words("""her\s+ay(?:ın)?\s+(?:(ilk|son)\s+günü(?:nde)?|(baş|son)[ıu](?:n[dt]?a)?)""")
private val EveryMonth = words("""her\s+ay""")
private val EveryYear = words("""her\s+(?:yıl|sene)""")
private val NamedDate = words("""(\d{1,2})\s+(${Months.joinToString("|")})(?:\s+(\d{4}))?(?:['’]?(?:[dt][ae]|y?[ae]))?(?:\s+$WEEKDAY)?(?:\s+günü)?(?:\s+kadar)?""")

/** Without a year only with a slash, because "10.12" is just as well a time. */
private val NumericDate = words("""(\d{1,2})(?:/|\.(?=\d{1,2}\.\d{4}))(\d{1,2})(?:[/.](\d{4}))?(?:$AT)?""")
private val DayOfMonth = words("""ayın\s+(\d{1,2})['’]?s?[ıiuü](?:n[dt]?[ae])?(?:\s+kadar)?""")
private val DayAfterTomorrow = words("""(?:yarın\s+değil\s+)?öbür\s?gün""")
private val Tomorrow = words("""yarın(?:a(?:\s+kadar)?)?""")

/** Leaves "akşam" in "bu akşam", which the time still needs. */
private val Today = words("""(?:bugün|bu(?=\s+(?:$PART)$WORD_END))""")
private val NextWeek = words("""(?:haftaya|(?:gelecek|önümüzdeki|öbür)\s+hafta)(?:\s+($WEEKDAY)(?:\s+günü)?|\s+bugün)?""")
private val Weekend = words("""(?:bu\s+)?hafta\s?sonu""")

/** "Pazar" is a market too, so it is only a day without an ending, and "cuma namazı" is a name. */
private val Weekday = words(
    """(?:bu\s+|önümüzdeki\s+|gelecek\s+)?($WEEKDAY)(?:(?<!pazar)['’]?y[ae](?:\s+kadar)?|\s+günü)?""" +
        """(?!\s+(?:namaz|al[ıi][şs]veri[şs]|yeri|pazar[ıi]|kahvalt[ıi]))""",
)
private val Midnight = words("""gece\s+yarısı(?:nda)?""")
private val TimeRange = words(
    """(?:($PART)\s+)?(saat\s+)?($NUMBER)($MINUTES)?(['’]?[dt][ae]n\s+|\s*[-–]\s*|\s+(?:ile|ve)\s+)""" +
        """($NUMBER)($MINUTES)?(['’]?y?[ae])?(\s+kadar|\s+arası(?:nda)?)?""",
)
private val MinutesPast = words("""(?:($PART)\s+)?(?:saat\s+)?($NUMBER)['’]?y?[ıiuü]\s+($NUMBER|çeyrek)\s+geçe""")
private val MinutesTo = words("""(?:($PART)\s+)?(?:saat\s+)?($NUMBER)['’]?y?[ae]\s+($NUMBER|çeyrek)\s+(?:kala|var)""")

/** Not an amount, such as "12.50 lira". */
private val PlainTime = words(
    """(?:($PART)\s+)?(saat\s+)?($NUMBER)($MINUTES)?($AT)?(?:\s+(?:gibi|civarı(?:nda)?|sularında|için))?""" +
        """(?!\s*(?:tl|lira|₺|euro|dolar|kg|kilo|km|litre|gram)$WORD_END)""",
)
