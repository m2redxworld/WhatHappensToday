package com.m2redx.whtandroid.domain.speech

import com.m2redx.whtandroid.domain.model.RecurrenceRule
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.Month
import org.junit.Assert.assertEquals
import org.junit.Test

class SpokenPlanTest {

    /** A Thursday, ten in the morning. */
    private val today = LocalDate.of(2026, 12, 24)
    private val now = today.atTime(10, 0)

    private fun read(text: String) = readSpokenPlan(text, now)

    /** @param days from today; null when no day should be found. */
    private fun check(text: String, title: String, days: Long?, start: String? = null, end: String? = null) =
        assertEquals(
            text,
            SpokenPlan(title, days?.let(today::plusDays), start?.let(LocalTime::parse), end?.let(LocalTime::parse)),
            read(text),
        )

    private fun checkRepeated(text: String, title: String, start: String?, vararg days: DayOfWeek) {
        val plan = read(text)
        val rule = if (days.isEmpty()) RecurrenceRule.Daily else RecurrenceRule.Weekly(days.toSet())
        assertEquals(text, Triple(title, start?.let(LocalTime::parse), rule), Triple(plan.title, plan.start, plan.recurrence))
        assertEquals(text, true, rule.matches(plan.date!!))
    }

    @Test
    fun `day and time`() {
        check("Yarın 18:00'de spor", "spor", 1, "18:00")
        check("yarın akşam 7'de spor", "spor", 1, "19:00")
        check("Yarın akşam yedi buçukta annemi ara", "annemi ara", 1, "19:30")
        check("bugün saat 3'te toplantı", "toplantı", 0, "15:00")
        check("bu akşam sekizde film izle", "film izle", 0, "20:00")
        check("Diş hekimi yarın saat 09.30", "Diş hekimi", 1, "09:30")
        check("öbür gün öğleden sonra 2'de kuaför", "kuaför", 2, "14:00")
        check("yarın sabah saat 6 buçukta koşu", "koşu", 1, "06:30")
        check("yarın öğlen 12'de yemek", "yemek", 1, "12:00")
        check("yarın 5'e çeyrek kala servis", "servis", 1, "16:45")
        check("yarın sekizi on geçe tren", "tren", 1, "08:10")
        check("YARIN 14:00'TE İLAÇ AL", "İLAÇ AL", 1, "14:00")
    }

    @Test
    fun `a time without a day is the next time it comes`() {
        check("14:00'te toplantı", "toplantı", 0, "14:00")
        check("08:00'de ilaç", "ilaç", 1, "08:00")
        // The morning is over, the evening is not.
        check("8'de film", "film", 0, "20:00")
        check("yarın 8'de kahvaltı", "kahvaltı", 1, "08:00")
        check("akşam yemeği 7'de", "akşam yemeği", 0, "19:00")
    }

    @Test
    fun `every month and every year`() {
        fun check(text: String, title: String, rule: RecurrenceRule, date: String, start: String? = null) =
            assertEquals(text, SpokenPlan(title, LocalDate.parse(date), start?.let(LocalTime::parse), null, rule), read(text))

        check("Her ayın 15'inde kira öde", "kira öde", RecurrenceRule.Monthly(15), "2027-01-15")
        check("her ayin 15inde kira", "kira", RecurrenceRule.Monthly(15), "2027-01-15")
        check("her ayın on beşinde saat 9'da fatura", "fatura", RecurrenceRule.Monthly(15), "2027-01-15", "09:00")
        check("her ay 28'inde maaş", "maaş", RecurrenceRule.Monthly(28), "2026-12-28")
        check("her ay ayın 5'inde aidat", "aidat", RecurrenceRule.Monthly(5), "2027-01-05")
        check("her ayın son günü rapor", "rapor", RecurrenceRule.Monthly(31), "2026-12-31")
        check("her ay başı bütçe", "bütçe", RecurrenceRule.Monthly(1), "2027-01-01")
        check("her ay kitap al", "kitap al", RecurrenceRule.Monthly(24), "2026-12-24")
        check("her ay onu ara", "onu ara", RecurrenceRule.Monthly(24), "2026-12-24")
        check("Her yıl 3 Mayıs'ta Ayşe'nin doğum günü", "Ayşe'nin doğum günü", RecurrenceRule.Yearly(Month.MAY, 3), "2027-05-03")
        check("10 ocakta her sene sigorta yenile", "sigorta yenile", RecurrenceRule.Yearly(Month.JANUARY, 10), "2027-01-10")
        check("her yıl 29 şubatta kutlama", "kutlama", RecurrenceRule.Yearly(Month.FEBRUARY, 29), "2027-02-28")
        assertEquals("her ayın 32'sinde olmaz", read("her ayın 32'sinde olmaz").title)
    }

    @Test
    fun `nights belong to the evening before`() {
        check("bu gece 2'de maç", "maç", 1, "02:00")
        check("yarın gece 12'de uçuş", "uçuş", 2, "00:00")
        check("bu gece 11'de film", "film", 0, "23:00")
        check("gece yarısı kutlama", "kutlama", 1, "00:00")
    }

    @Test
    fun ranges() {
        check("yarın 14:00-15:30 toplantı", "toplantı", 1, "14:00", "15:30")
        check("yarın 2'den 4'e kadar ders", "ders", 1, "14:00", "16:00")
        check("yarın 9'dan 5'e kadar eğitim", "eğitim", 1, "09:00", "17:00")
        check("yarın 10 ile 12 arasında temizlik", "temizlik", 1, "10:00", "12:00")
    }

    @Test
    fun `dates and weekdays`() {
        check("25 Aralık'ta hediye al", "hediye al", 1)
        check("3 Ocak doktor randevusu", "doktor randevusu", 10)
        check("15.01.2027 saat 10:00 sınav", "sınav", 22, "10:00")
        check("ayın 28'inde kira öde", "kira öde", 4)
        check("cuma günü saat 17'de sinema", "sinema", 1, "17:00")
        check("Cumartesi pikniğe git", "pikniğe git", 2)
        check("cumaya kadar ödevi bitir", "ödevi bitir", 1)
        check("haftaya salı toplantı", "toplantı", 5)
        check("hafta sonu temizlik", "temizlik", 2)
        check("3 gün sonra kargo", "kargo", 3)
        // Today, unless it is over or no time was said.
        check("perşembe 12:00'de yemek", "yemek", 0, "12:00")
        check("perşembe 09:00'da yemek", "yemek", 7, "09:00")
        check("perşembe yemek", "yemek", 7)
        check("yarım saat sonra çayı kapat", "çayı kapat", 0, "10:30")
        check("bir buçuk saat sonra ara", "ara", 0, "11:30")
        check("20 dakika sonra fırını kapat", "fırını kapat", 0, "10:20")
    }

    @Test
    fun repetitions() {
        checkRepeated("her gün 08:00'de vitamin al", "vitamin al", "08:00")
        checkRepeated("her sabah 7'de koşu", "koşu", "07:00")
        checkRepeated("her akşam kitap oku", "akşam kitap oku", null)
        checkRepeated("her salı 19:00'da yoga", "yoga", "19:00", DayOfWeek.TUESDAY)
        checkRepeated("pazartesi, çarşamba ve cuma günleri spor", "spor", null, DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY)
        checkRepeated("salıları saat 6'da kurs", "kurs", "18:00", DayOfWeek.TUESDAY)
        checkRepeated("hafta içi 9'da toplantı", "toplantı", "09:00", *DayOfWeek.entries.take(5).toTypedArray())
        checkRepeated("her hafta cuma rapor", "rapor", null, DayOfWeek.FRIDAY)
        checkRepeated("her hafta rapor", "rapor", null, DayOfWeek.THURSDAY)
    }

    @Test
    fun `leaves alone what is not about the time`() {
        listOf(
            "Marketten 2 süt al", "Akşam 2 ekmek al", "Pazardan domates al", "Pazar alışverişi", "Cuma namazı",
            "Yarınki toplantıya hazırlan", "Onda kalan kitabı iste", "İkide bir mola ver", "12.50 lira borç öde",
            "3x10 bench press", "Akşam yemeği", "5-6 kişi davet et", "Salı ve perşembe spor", "2 saat çalış",
            "Ayda bir rapor", "31 Şubat", "Saatçiye uğra", "25'te bir indirim",
        ).forEach { check(it, it, null) }
    }

    @Test
    fun `days and times typed without Turkish letters`() {
        check("yarin 18:00de spor", "spor", 1, "18:00")
        check("yarin aksam yedi bucukta annemi ara", "annemi ara", 1, "19:30")
        check("Obur gun ogleden sonra 2'de kuafor", "kuafor", 2, "14:00")
        check("3 subat sinav", "sinav", 41)
        check("haftaya sali saat ucte toplanti", "toplanti", 5, "15:00")
        checkRepeated("her persembe altida kurs", "kurs", "18:00", DayOfWeek.THURSDAY)
        checkRepeated("carsambalari yoga", "yoga", null, DayOfWeek.WEDNESDAY)
        checkRepeated("hafta ici 9'da toplanti", "toplanti", "09:00", *DayOfWeek.entries.take(5).toTypedArray())
        listOf("Beste ile bulus", "Kırmızı şalı al", "Salih'i ara", "Altin al", "Ucak bileti al", "Pazar alisverisi")
            .forEach { check(it, it, null) }
    }

    @Test
    fun `a sentence with only a time keeps its words as the title`() = check("yarın 18:00'de", "yarın 18:00'de", 1, "18:00")

    @Test
    fun `the opened day counts unless another is named`() {
        val opened = today.plusDays(10)
        assertEquals(opened, readSpokenPlan("08:00'de ilaç", now, opened).date)
        assertEquals(today.plusDays(1), readSpokenPlan("yarın ilaç", now, opened).date)
    }

    @Test
    fun `all day is only read without a time`() {
        assertEquals(SpokenPlan("İzin", today.plusDays(1), isAllDay = true), read("Yarın tüm gün İzin"))
        assertEquals(SpokenPlan("Temizlik", isAllDay = true), read("butun gun Temizlik"))
        assertEquals("tüm gün nöbet", read("09:00'da tüm gün nöbet").title)
        assertEquals(false, read("Tüm günlükleri oku").isAllDay)
    }
}
