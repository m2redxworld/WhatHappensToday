package com.m2redx.whtandroid.presentation.workout

import com.m2redx.whtandroid.domain.model.ExerciseKind
import com.m2redx.whtandroid.domain.workout.ExerciseCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExerciseFigureTest {

    @Test
    fun `every exercise of the list has its own drawing`() {
        val plain = setOf(ExerciseFigure.DUMBBELL, ExerciseFigure.STOPWATCH)
        val missing = ExerciseKind.entries.flatMap { kind ->
            ExerciseCatalog.search(kind, "", used = emptyList()).flatMap { it.names }.filter { figureOf(it, kind) in plain }
        }

        assertEquals(emptyList<String>(), missing)
        assertEquals(ExerciseFigure.PUSH_UP, figureOf("ŞINAV", ExerciseKind.STRENGTH))
        assertEquals(ExerciseFigure.DUMBBELL, figureOf("Kendi hareketim", ExerciseKind.STRENGTH))
        assertEquals(ExerciseFigure.STOPWATCH, figureOf("Kendi sporum", ExerciseKind.ENDURANCE))
    }

    @Test
    fun `every drawing can be read and fits its frame`() {
        ExerciseFigure.entries.forEach { figure ->
            val shapes = listOf(figure.end, figure.start, figure.props).flatMap(::parseShapes)
            assertTrue(figure.name, shapes.isNotEmpty())
            shapes.forEach { shape ->
                assertTrue("${figure.name} $shape", shape.type in "hlbwdoa")
                assertTrue("${figure.name} $shape", shape.points.all { it.x in 0f..GRID && it.y in 0f..GRID })
                assertEquals("${figure.name} $shape", shape.type == 'o', shape.radius != null)
            }
        }
    }
}
