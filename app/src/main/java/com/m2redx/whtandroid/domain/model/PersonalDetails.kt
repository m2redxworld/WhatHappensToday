package com.m2redx.whtandroid.domain.model

/** What the user told about themselves besides their body. Everything can be left out. */
data class PersonalDetails(
    val goal: BodyGoal = BodyGoal(),
    val eating: EatingHabits = EatingHabits(),
    val health: HealthInfo = HealthInfo(),
)

data class BodyGoal(
    val activity: Activity? = null,
    val aim: WeightAim? = null,
    val targetWeightKg: Double? = null,
)

enum class WeightAim { LOSE, KEEP, GAIN }

/** @property avoided what the user does not eat for any other reason, in their own words. */
data class EatingHabits(
    val diet: Diet? = null,
    val allergens: Set<Allergen> = emptySet(),
    val avoided: List<String> = emptyList(),
)

enum class Diet { PESCATARIAN, VEGETARIAN, VEGAN }

enum class Allergen { GLUTEN, MILK, EGG, NUTS, PEANUT, FISH, SESAME, SOY }

/** For someone who helps in an emergency. Only repeated as it was written, never judged. */
data class HealthInfo(
    val bloodType: BloodType? = null,
    val conditions: String? = null,
    /** Allergies to medicines and anything else that is not food. */
    val allergies: String? = null,
    val contactName: String? = null,
    val contactPhone: String? = null,
)

enum class BloodType(val text: String) {
    A_POSITIVE("A Rh+"),
    A_NEGATIVE("A Rh−"),
    B_POSITIVE("B Rh+"),
    B_NEGATIVE("B Rh−"),
    AB_POSITIVE("AB Rh+"),
    AB_NEGATIVE("AB Rh−"),
    O_POSITIVE("0 Rh+"),
    O_NEGATIVE("0 Rh−"),
}
