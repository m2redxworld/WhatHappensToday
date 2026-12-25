package com.m2redx.whtandroid.domain.model

import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.roundToInt

enum class Gender { FEMALE, MALE }

data class WeightEntry(val date: LocalDate, val kilograms: Double)

/**
 * What the user told about their body. Each part is null while it is not known.
 *
 * @property weightKg the most recent one.
 */
data class BodyInfo(
    val gender: Gender? = null,
    val birthDate: LocalDate? = null,
    val heightCm: Int? = null,
    val weightKg: Double? = null,
)

enum class BodyPart { GENDER, BIRTH_DATE, HEIGHT, WEIGHT }

/** The energy a body uses in a day while completely at rest. */
sealed interface BasalMetabolism {
    data class Known(val calories: Int) : BasalMetabolism

    data class MissingInfo(val parts: List<BodyPart>) : BasalMetabolism

    /** The formula is made for adults. */
    data object AdultsOnly : BasalMetabolism
}

/** An estimate with the Mifflin-St Jeor formula. */
fun BodyInfo.basalMetabolism(today: LocalDate): BasalMetabolism {
    if (gender == null || birthDate == null || heightCm == null || weightKg == null) {
        val parts = listOf(
            BodyPart.GENDER to gender,
            BodyPart.BIRTH_DATE to birthDate,
            BodyPart.HEIGHT to heightCm,
            BodyPart.WEIGHT to weightKg,
        )
        return BasalMetabolism.MissingInfo(parts.filter { (_, value) -> value == null }.map { (part, _) -> part })
    }
    val age = ChronoUnit.YEARS.between(birthDate, today)
    if (age < ADULT_AGE) return BasalMetabolism.AdultsOnly
    val constant = when (gender) {
        Gender.FEMALE -> -161
        Gender.MALE -> 5
    }
    return BasalMetabolism.Known((10 * weightKg + 6.25 * heightCm - 5 * age + constant).roundToInt())
}

private const val ADULT_AGE = 18
