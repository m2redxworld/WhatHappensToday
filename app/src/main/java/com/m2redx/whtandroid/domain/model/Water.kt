package com.m2redx.whtandroid.domain.model

import com.m2redx.whtandroid.domain.nameKey

/** Goals to choose from. Even, because the suggested reminders are for two glasses at a time. */
val WaterGoals = listOf(6, 8, 10, 12)

/**
 * How many glasses are drunk by completing this event, going by its title, such as "Su iç (2 bardak)".
 * Null when it is not about drinking water.
 */
val Event.waterGlasses: Int?
    get() {
        // Pets have to drink as well.
        if (petId != null || !type.isCompletable) return null
        val name = nameKey(title)
        if (!DrinkWater.containsMatchIn(name)) return null
        val amount = Glasses.find(name)?.groupValues?.get(1) ?: return 1
        return (amount.toIntOrNull() ?: (NumberWords.indexOf(amount) + 1)).coerceIn(1, MAX_AT_ONCE)
    }

private val NumberWords = listOf("bir", "iki", "üç", "dört", "beş")

/** Also found when typed without Turkish letters. */
private val DrinkWater = Regex("""(?<!\p{L})su i[cç](me|mek|meyi)?(?!\p{L})""")
private val Glasses = Regex("""(?<![\p{L}\d])(\d{1,3}|${NumberWords.joinToString("|")}) bardak""")
private const val MAX_AT_ONCE = 20
