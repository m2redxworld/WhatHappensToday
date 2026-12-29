package com.m2redx.whtandroid.domain.model

import com.m2redx.whtandroid.presentation.profile.BodyInput
import com.m2redx.whtandroid.presentation.profile.toBirthDateText
import com.m2redx.whtandroid.presentation.profile.toInput
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BodyTest {

    private val today = LocalDate.of(2026, 12, 24)

    @Test
    fun `follows the Mifflin-St Jeor formula`() {
        val body = BodyInfo(Gender.FEMALE, LocalDate.of(1996, 12, 24), 165, 60.5)
        // 605 + 1031.25 - 150 - 161
        assertEquals(BasalMetabolism.Known(1325), body.basalMetabolism(today))
        // Still 29 the day before the birthday.
        assertEquals(BasalMetabolism.Known(1330), body.basalMetabolism(today.minusDays(1)))
    }

    @Test
    fun `needs everything and an adult`() {
        val body = BodyInfo(Gender.MALE, LocalDate.of(2008, 12, 25), 175, 70.0)
        assertEquals(BasalMetabolism.AdultsOnly, body.basalMetabolism(today))
        assertEquals(BasalMetabolism.MissingInfo(listOf(BodyPart.GENDER)), body.copy(gender = null).basalMetabolism(today))
        assertEquals(BasalMetabolism.MissingInfo(listOf(BodyPart.WEIGHT)), body.copy(weightKg = null).basalMetabolism(today))
    }

    @Test
    fun `reads what is typed and writes it back`() {
        val body = BodyInfo(Gender.FEMALE, LocalDate.of(1990, 2, 5), 170, 70.5)
        assertEquals(BodyInput(Gender.FEMALE, LocalDate.of(1990, 2, 5), "170", "70,5"), body.toInput())
        assertEquals(body, body.toInput().toBody())
        assertEquals("05.02.1990", body.birthDate?.toBirthDateText())
        assertEquals(BodyInfo(), BodyInput().toBody())
    }

    @Test
    fun `refuses what cannot be right`() = listOf(
        BodyInput(height = "1,75"),
        BodyInput(weight = "7"),
        BodyInput(weight = "NaN"),
    ).forEach { assertNull(it.toString(), it.toBody()) }
}
