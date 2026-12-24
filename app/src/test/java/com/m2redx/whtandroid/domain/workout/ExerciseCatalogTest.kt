package com.m2redx.whtandroid.domain.workout

import com.m2redx.whtandroid.domain.model.ExerciseKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExerciseCatalogTest {

    @Test
    fun `own exercises come first and are not repeated below`() {
        val groups = ExerciseCatalog.search(ExerciseKind.STRENGTH, "", used = listOf("SQUAT", "Kendi hareketim"))

        assertEquals(ExerciseGroup(null, listOf("SQUAT", "Kendi hareketim")), groups.first())
        assertTrue(groups.drop(1).none { "Squat" in it.names })
    }

    @Test
    fun `English and Turkish names are found by any word`() {
        listOf("INCLINE", "Incline", "incline", "ıncline").forEach {
            assertTrue(it, "Incline bench press" in names(ExerciseKind.STRENGTH, it))
        }
        assertTrue("Close-grip bench press" in names(ExerciseKind.STRENGTH, "grip"))
        assertEquals(listOf("Koşu", "Koşu bandı"), names(ExerciseKind.ENDURANCE, "koşu"))
        assertTrue(names(ExerciseKind.STRENGTH, "ench").isEmpty())
    }

    @Test
    fun `no exercise is listed twice`() {
        ExerciseKind.entries.forEach { kind ->
            val names = names(kind, "")
            assertEquals(names.distinctBy(::exerciseKey), names)
        }
    }

    private fun names(kind: ExerciseKind, query: String) =
        ExerciseCatalog.search(kind, query, used = emptyList()).flatMap { it.names }
}
