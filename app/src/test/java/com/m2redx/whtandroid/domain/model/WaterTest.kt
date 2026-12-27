package com.m2redx.whtandroid.domain.model

import org.junit.Assert.assertEquals
import org.junit.Test

class WaterTest {

    @Test
    fun `the title tells how much is drunk`() {
        val expected = mapOf(
            "Su iç" to 1,
            "SU İÇ (2 bardak)" to 2,
            "İki bardak su iç" to 2,
            "Su içmeyi unutma" to 1,
            "su ic" to 1,
            "Su iç 500 bardak" to 20,
            "Suyu kapat" to null,
            "Su içeren ürünleri al" to null,
            "Soğuk su içecek al" to null,
            "2 bardak süt iç" to null,
        )
        assertEquals(expected, expected.mapValues { (title, _) -> event(title).waterGlasses })
    }

    @Test
    fun `pets and meetings do not count`() {
        assertEquals(null, event("Su iç").copy(petId = "p").waterGlasses)
        assertEquals(null, event("Su iç").copy(type = EventType.EVENT).waterGlasses)
    }

    private fun event(title: String) = Event(
        id = "a",
        title = title,
        description = null,
        type = EventType.ROUTINE,
        startAt = null,
        endAt = null,
        isAllDay = false,
        timezone = "Europe/Istanbul",
        recurrenceRule = null,
        reminderMinutesBefore = null,
        isCompleted = false,
        createdAt = 0,
        updatedAt = 0,
    )
}
