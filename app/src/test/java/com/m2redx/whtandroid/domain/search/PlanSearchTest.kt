package com.m2redx.whtandroid.domain.search

import com.m2redx.whtandroid.domain.model.Event
import com.m2redx.whtandroid.domain.model.EventDay
import com.m2redx.whtandroid.domain.model.EventType
import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PlanSearchTest {

    private val zone = ZoneId.of("Europe/Istanbul")
    private val today = LocalDate.of(2026, 12, 27)

    private fun event(title: String, date: LocalDate?, note: String? = null, rule: String? = null) = Event(
        id = title,
        title = title,
        description = note,
        type = EventType.TASK,
        startAt = date?.atTime(9, 0)?.atZone(zone)?.toInstant()?.toEpochMilli(),
        endAt = null,
        isAllDay = false,
        timezone = zone.id,
        recurrenceRule = rule,
        reminderMinutesBefore = null,
        isCompleted = false,
        createdAt = 0,
        updatedAt = 0,
    )

    private fun titles(results: List<SearchResult>) = results.map { it.event.title }

    @Test
    fun `words are found without Turkish letters, in any order, in the title and the note`() {
        val source = SearchSource(
            listOf(event("Dişçi randevusu", today, note = "Röntgeni götür"), event("Işık faturası", today), event("Gündüz işi", today)),
            emptyMap(),
        )
        fun find(query: String) = titles(source.search(query, today).upcoming)

        listOf("dişçi", "DISCI", "disci", "DİŞÇİ", "rand dis", "disci rontgen").forEach {
            assertEquals(it, listOf("Dişçi randevusu"), find(it))
        }
        assertEquals(listOf("Işık faturası"), find("isik"))
        // Only the beginning of a word counts.
        assertEquals(emptyList<String>(), find("evusu"))
        assertTrue(source.search("  ", today).isEmpty)
    }

    @Test
    fun `the nearest come first, and those without a date after them`() {
        val source = SearchSource(
            listOf(
                event("Spor a", today.plusDays(9)),
                event("Spor b", null),
                event("Spor c", today),
                event("Spor d", today.minusDays(9)),
                event("Spor e", today.minusDays(1)),
            ),
            emptyMap(),
        )
        val results = source.search("spor", today)

        assertEquals(listOf("Spor c", "Spor a", "Spor b"), titles(results.upcoming))
        assertEquals(listOf("Spor e", "Spor d"), titles(results.past))
    }

    @Test
    fun `a recurring plan is found once, and its lists on their own days`() {
        val weekly = event("Market", today.minusDays(27), rule = "FREQ=WEEKLY;BYDAY=TU")
        val once = event("Bakkal", today.minusDays(3))
        val day = today.minusDays(5)
        val source = SearchSource(
            listOf(weekly, once),
            mapOf(EventDay("Market", day) to listOf("Süt", "Tam yağlı süt", "Ekmek"), EventDay("Bakkal", null) to listOf("Süt")),
        )

        val series = source.search("market", today).upcoming.single()
        assertEquals(LocalDate.of(2026, 12, 29) to true, series.date to series.isSeries)

        val lists = source.search("sut", today)
        assertTrue(lists.upcoming.isEmpty())
        assertEquals(
            listOf(once.firstDate to listOf("Süt"), day to listOf("Süt", "Tam yağlı süt")),
            lists.past.map { it.date to it.contents },
        )
    }
}
