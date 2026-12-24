package com.m2redx.whtandroid.presentation.workout

import com.m2redx.whtandroid.domain.model.Exercise
import com.m2redx.whtandroid.domain.model.ExerciseKind
import com.m2redx.whtandroid.domain.model.ExerciseKind.ENDURANCE
import com.m2redx.whtandroid.domain.model.ExerciseKind.STRENGTH
import com.m2redx.whtandroid.domain.model.SetValues.Endurance
import com.m2redx.whtandroid.domain.model.SetValues.Strength
import com.m2redx.whtandroid.domain.model.WorkoutSet
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SetInputTest {

    @Test
    fun `strength sets may be incomplete but not wrong`() {
        assertEquals(Strength(10, 100_000), SetInput(reps = "10", kilograms = "100").toValues(STRENGTH))
        assertEquals(Strength(8, 22_500), SetInput(reps = " 8 ", kilograms = "22,5").toValues(STRENGTH))
        assertEquals(Strength(8, 1_250), SetInput(reps = "8", kilograms = "1.25").toValues(STRENGTH))
        assertEquals(Strength(12, null), SetInput(reps = "12").toValues(STRENGTH))
        assertEquals(Strength(null, 100_000), SetInput(kilograms = "100").toValues(STRENGTH))
        assertEquals(Strength(null, null), SetInput().toValues(STRENGTH))
        listOf("0" to "", "-1" to "", "1,5" to "", "10" to "abc", "10" to "-5", "10" to "99999999999")
            .forEach { (reps, kg) -> assertNull("$reps $kg", SetInput(reps, kg).toValues(STRENGTH)) }
    }

    @Test
    fun `endurance needs a duration or a distance`() {
        assertEquals(Endurance(1_830, 5_250), SetInput(minutes = "30", seconds = "30", kilometers = "5,25").toValues(ENDURANCE))
        assertEquals(Endurance(45, null), SetInput(seconds = "45").toValues(ENDURANCE))
        assertEquals(Endurance(null, 400), SetInput(kilometers = "0,4").toValues(ENDURANCE))
        assertNull(SetInput().toValues(ENDURANCE))
        assertNull(SetInput(minutes = "0").toValues(ENDURANCE))
        assertNull(SetInput(minutes = "x", kilometers = "5").toValues(ENDURANCE))
    }

    @Test
    fun `saved values fill the fields again`() {
        listOf(STRENGTH to Strength(10, 22_500), STRENGTH to Strength(12, null), STRENGTH to Strength(null, null), ENDURANCE to Endurance(1_830, 5_000), ENDURANCE to Endurance(null, 400))
            .forEach { (kind, values) -> assertEquals(values, values.toInput().toValues(kind)) }
        assertEquals("100", 100_000.toThousandsText())
        assertEquals("0,4", 400.toThousandsText())
    }

    @Test
    fun `next set follows the last workout, then the last set`() {
        fun exercise(done: Int) = Exercise(
            id = 1,
            name = "a",
            kind = ExerciseKind.STRENGTH,
            sets = List(done) { WorkoutSet(it.toLong(), Strength(5, null)) },
            previousSets = listOf(Strength(10, 1), Strength(8, 2)),
        )

        assertEquals(Strength(10, 1), exercise(done = 0).suggestNextSet())
        assertEquals(Strength(8, 2), exercise(done = 1).suggestNextSet())
        assertEquals(Strength(5, null), exercise(done = 2).suggestNextSet())
        assertNull(exercise(done = 0).copy(previousSets = emptyList()).suggestNextSet())
    }
}
