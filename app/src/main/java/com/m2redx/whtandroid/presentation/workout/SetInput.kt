package com.m2redx.whtandroid.presentation.workout

import com.m2redx.whtandroid.domain.model.ExerciseKind
import com.m2redx.whtandroid.domain.model.SetValues
import java.math.BigDecimal
import java.math.RoundingMode

/** The fields of a set as typed. Which ones are used depends on the kind of exercise. */
data class SetInput(
    val reps: String = "",
    val kilograms: String = "",
    val minutes: String = "",
    val seconds: String = "",
    val kilometers: String = "",
) {
    /** Null while something is not a number. Strength sets may be incomplete, because they are saved while typing. */
    fun toValues(kind: ExerciseKind): SetValues? = when (kind) {
        ExerciseKind.STRENGTH -> {
            val count = reps.toWhole()?.takeIf { it > 0 }
            val grams = kilograms.toThousandths()
            if ((count == null && reps.isNotBlank()) || grams == null) {
                null
            } else {
                SetValues.Strength(count, grams.takeIf { it > 0 })
            }
        }
        ExerciseKind.ENDURANCE -> {
            val minutes = if (minutes.isBlank()) 0 else minutes.toWhole()
            val seconds = if (seconds.isBlank()) 0 else seconds.toWhole()
            val meters = kilometers.toThousandths()
            if (minutes == null || seconds == null || meters == null || (minutes + seconds + meters == 0)) {
                null
            } else {
                SetValues.Endurance((minutes * 60 + seconds).takeIf { it > 0 }, meters.takeIf { it > 0 })
            }
        }
    }

    private fun String.toWhole(): Int? = trim().toIntOrNull()?.takeIf { it in 0..MAX_VALUE }

    /** From kilos to grams or from kilometres to metres. Nothing typed counts as zero. */
    private fun String.toThousandths(): Int? {
        if (isBlank()) return 0
        val number = trim().replace(',', '.').toBigDecimalOrNull() ?: return null
        if (number < BigDecimal.ZERO || number > BigDecimal(MAX_VALUE)) return null
        return number.movePointRight(3).setScale(0, RoundingMode.HALF_UP).toInt()
    }

    private companion object {
        const val MAX_VALUE = 9_999
    }
}

fun SetValues.toInput(): SetInput = when (this) {
    is SetValues.Strength -> SetInput(
        reps = reps?.toString().orEmpty(),
        kilograms = weightGrams?.toThousandsText().orEmpty(),
    )
    is SetValues.Endurance -> SetInput(
        minutes = seconds?.div(60)?.takeIf { it > 0 }?.toString().orEmpty(),
        seconds = seconds?.rem(60)?.takeIf { it > 0 }?.toString().orEmpty(),
        kilometers = meters?.toThousandsText().orEmpty(),
    )
}

/** Writes 2500 as "2,5". */
fun Int.toThousandsText(): String =
    BigDecimal(this).movePointLeft(3).stripTrailingZeros().toPlainString().replace('.', ',')
