package com.m2redx.whtandroid.domain.food

import com.m2redx.whtandroid.domain.model.Food
import com.m2redx.whtandroid.domain.nameKey
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FoodCatalogTest {

    private val all = FoodCatalog.search("", used = emptyList()).flatMap { it.foods }

    @Test
    fun `values are possible for the weight of the portion`() {
        assertEquals(all.size, all.distinctBy { nameKey(it.name) }.size)
        all.forEach { food ->
            val grams = Regex("""(\d+) (g|ml)""").find(food.portion!!)?.groupValues?.get(1)?.toInt()
            assertTrue("$food has no weight", grams != null && grams > 0)
            // Pure fat has 9 kcal per gram.
            assertTrue("$food", food.calories!! in 1..grams!! * 9)
            val energy = food.macros!!.run { carbs * 4 + protein * 4 + fat * 9 }
            assertTrue("$food gives $energy", abs(energy - food.calories) <= maxOf(6, food.calories * 15 / 100))
            assertTrue("$food", food.macros.run { carbs + protein + fat } <= grams)
        }
    }

    @Test
    fun `every food has a picture`() {
        all.forEach { assertTrue(it.name, FoodCatalog.symbolOf(it.name).codePointAt(0) > 0x2000) }
        val symbols = listOf("SİMİT", "Tavuklu pilav", "Köfte ekmek", "Su", "Sushi", "Etli ekmek", "Annemin tarifi")
            .map(FoodCatalog::symbolOf)
        assertEquals(listOf("🥨", "🍚", "🍞", "💧", "🍽️", "🍞", "🍽️"), symbols)
    }

    @Test
    fun `finds words inside a name`() {
        fun found(query: String) = FoodCatalog.search(query, emptyList()).flatMap { it.foods }.map { it.name }

        assertEquals(listOf("Mercimek çorbası", "Yeşil mercimek yemeği"), found("MERCİMEK"))
        assertTrue("Izgara somon" in found("ızg"))
        assertEquals(emptyList<String>(), found("xyz"))
    }

    @Test
    fun `what was eaten before comes first and replaces the listed value`() {
        val own = Food("Simit", "1 adet", 320)

        val groups = FoodCatalog.search("simit", used = listOf(own))

        assertEquals(listOf(FoodGroup(null, listOf(own))), groups)
    }
}
