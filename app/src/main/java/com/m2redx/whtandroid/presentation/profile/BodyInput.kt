package com.m2redx.whtandroid.presentation.profile

import com.m2redx.whtandroid.domain.model.BodyInfo
import com.m2redx.whtandroid.domain.model.Gender
import java.io.Serializable
import java.math.BigDecimal
import java.time.LocalDate

/** [BodyInfo] as it is being typed. Every field may stay empty. */
data class BodyInput(
    val gender: Gender? = null,
    val birthDate: LocalDate? = null,
    val height: String = "",
    val weight: String = "",
) : Serializable {

    val isHeightValid get() = height.isBlank() || height.trim().toIntOrNull() in HeightRange

    val isWeightValid get() = weight.isBlank() || parseWeight()?.let { it in WeightRange } == true

    /** Null while something typed cannot be right. */
    fun toBody(): BodyInfo? {
        if (!isHeightValid || !isWeightValid) return null
        return BodyInfo(gender, birthDate, height.trim().toIntOrNull(), parseWeight())
    }

    private fun parseWeight(): Double? = weight.trim().replace(',', '.').toDoubleOrNull()

    private companion object {
        private const val serialVersionUID = 2L
        val HeightRange = 50..250
        val WeightRange = 20.0..400.0
    }
}

fun BodyInfo.toInput() = BodyInput(
    gender = gender,
    birthDate = birthDate,
    height = heightCm?.toString().orEmpty(),
    weight = weightKg?.toWeightText().orEmpty(),
)

/** Such as "05.02.1990". */
internal fun LocalDate.toBirthDateText(): String = "%02d.%02d.%04d".format(dayOfMonth, monthValue, year)

/** Such as "70,5", without zeros at the end. */
internal fun Double.toWeightText(): String =
    BigDecimal.valueOf(this).stripTrailingZeros().toPlainString().replace('.', ',')
