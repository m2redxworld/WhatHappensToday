package com.m2redx.whtandroid.presentation.profile

import com.m2redx.whtandroid.domain.model.BodyInfo
import com.m2redx.whtandroid.domain.model.Gender
import java.io.Serializable
import java.math.BigDecimal
import java.time.DateTimeException
import java.time.LocalDate

/** [BodyInfo] as it is being typed. Every field may stay empty. */
data class BodyInput(
    val gender: Gender? = null,
    val birthDate: String = "",
    val height: String = "",
    val weight: String = "",
) : Serializable {

    fun isBirthDateValid(today: LocalDate) =
        birthDate.isBlank() || parseBirthDate()?.let { it <= today && it > today.minusYears(MAX_AGE) } == true

    val isHeightValid get() = height.isBlank() || height.trim().toIntOrNull() in HeightRange

    val isWeightValid get() = weight.isBlank() || parseWeight()?.let { it in WeightRange } == true

    /** Null while something typed cannot be right. */
    fun toBody(today: LocalDate): BodyInfo? {
        if (!isBirthDateValid(today) || !isHeightValid || !isWeightValid) return null
        return BodyInfo(gender, parseBirthDate(), height.trim().toIntOrNull(), parseWeight())
    }

    /** Day, month and year, with anything or, for eight digits, nothing in between. */
    private fun parseBirthDate(): LocalDate? {
        val text = birthDate.trim()
        val match = PlainDate.matchEntire(text) ?: SeparatedDate.matchEntire(text) ?: return null
        val (day, month, year) = match.destructured
        return try {
            LocalDate.of(year.toInt(), month.toInt(), day.toInt())
        } catch (_: DateTimeException) {
            null
        }
    }

    private fun parseWeight(): Double? = weight.trim().replace(',', '.').toDoubleOrNull()

    private companion object {
        private const val serialVersionUID = 1L
        const val MAX_AGE = 120L
        val HeightRange = 50..250
        val WeightRange = 20.0..400.0
        val PlainDate = Regex("""(\d{2})(\d{2})(\d{4})""")
        val SeparatedDate = Regex("""(\d{1,2})[./ -](\d{1,2})[./ -](\d{4})""")
    }
}

fun BodyInfo.toInput() = BodyInput(
    gender = gender,
    birthDate = birthDate?.let { "%02d.%02d.%04d".format(it.dayOfMonth, it.monthValue, it.year) }.orEmpty(),
    height = heightCm?.toString().orEmpty(),
    weight = weightKg?.toWeightText().orEmpty(),
)

/** Such as "70,5", without zeros at the end. */
internal fun Double.toWeightText(): String =
    BigDecimal.valueOf(this).stripTrailingZeros().toPlainString().replace('.', ',')
