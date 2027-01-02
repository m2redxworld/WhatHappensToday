package com.m2redx.whtandroid.domain.food

import com.m2redx.whtandroid.domain.food.Ingredient.EGG
import com.m2redx.whtandroid.domain.food.Ingredient.FISH
import com.m2redx.whtandroid.domain.food.Ingredient.GLUTEN
import com.m2redx.whtandroid.domain.food.Ingredient.HONEY
import com.m2redx.whtandroid.domain.food.Ingredient.MEAT
import com.m2redx.whtandroid.domain.food.Ingredient.MILK
import com.m2redx.whtandroid.domain.food.Ingredient.NUTS
import com.m2redx.whtandroid.domain.food.Ingredient.PEANUT
import com.m2redx.whtandroid.domain.food.Ingredient.SESAME
import com.m2redx.whtandroid.domain.food.Ingredient.SOY
import com.m2redx.whtandroid.domain.model.Allergen
import com.m2redx.whtandroid.domain.model.Diet
import com.m2redx.whtandroid.domain.model.EatingHabits
import com.m2redx.whtandroid.domain.model.Meal
import com.m2redx.whtandroid.domain.model.NutritionGoal
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class IngredientsTest {

    private fun foodsWith(vararg ingredients: Ingredient) = FoodCatalog.groups.flatMap { it.foods }.map { it.name }
        .filter { name -> usualIngredients(name).any { it in ingredients } }.toSet()

    /** The whole list, so that a new food or word cannot slip through unseen. */
    @Test
    fun `every food on the list with meat or fish is known`() {
        assertEquals(
            setOf(
                "Sucuk", "Lahmacun", "Kıymalı pide", "Mantı", "Tavuk çorbası", "Karnıyarık", "Biber dolması",
                "Izgara tavuk göğsü", "Fırında tavuk but", "Tavuk şiş", "Izgara köfte", "Izgara biftek", "Adana kebap",
                "Et döner", "Tavuk döner", "Döner dürüm", "Hamburger",
            ),
            foodsWith(MEAT),
        )
        assertEquals(setOf("Izgara somon", "Izgara levrek", "Hamsi tava", "Ton balığı"), foodsWith(FISH))
    }

    @Test
    fun `every food on the list with an allergen is known`() {
        assertEquals(
            setOf("Haşlanmış yumurta", "Sahanda yumurta", "Menemen", "Omlet", "Açma", "Poğaça", "Su böreği", "Mantı",
                "Izgara köfte", "Çiğ köfte dürüm", "Kek"),
            foodsWith(EGG),
        )
        assertEquals(
            setOf("Müsli", "Badem", "Ceviz", "Fındık", "Antep fıstığı", "Baklava", "Künefe"),
            foodsWith(NUTS),
        )
        assertEquals(setOf("Fıstık ezmesi", "Yer fıstığı"), foodsWith(PEANUT))
        assertEquals(setOf("Tahin pekmez", "Simit", "Hamburger", "Helva"), foodsWith(SESAME))
        assertEquals(setOf("Bal"), foodsWith(HONEY))
        val withMilk = foodsWith(MILK)
        assertTrue(withMilk.containsAll(listOf("Tereyağı", "Yayla çorbası", "Cacık", "Sütlaç", "Latte", "Patates püresi")))
        assertTrue(withMilk.none { it in setOf("Zeytin", "Kuru fasulye", "Karpuz", "Kuru kayısı", "Cips") })
        val withGluten = foodsWith(GLUTEN)
        assertTrue(withGluten.containsAll(listOf("Makarna", "Bulgur pilavı", "Mercimek çorbası", "Yulaf ezmesi", "Künefe")))
        assertTrue(withGluten.none { it in setOf("Izgara somon", "Yoğurt", "Haşlanmış patates", "Elma") })
    }

    @Test
    fun `words that only look alike are told apart`() {
        assertEquals(setOf(NUTS), usualIngredients("Badem sütü"))
        assertEquals(setOf(SOY), usualIngredients("soya sütü"))
        assertEquals(emptySet<Ingredient>(), usualIngredients("Hindistan cevizi"))
        assertEquals(setOf(MILK, GLUTEN), usualIngredients("Etimek tatlısı, sütlü ekmek"))
        assertTrue(MEAT !in usualIngredients("Mercimek köftesi"))
        assertTrue(MEAT !in usualIngredients("Vejetaryen burger"))
        assertEquals(setOf(FISH), usualIngredients("BALIK IZGARA"))
        assertEquals(emptySet<Ingredient>(), usualIngredients("Balkabağı"))
    }

    @Test
    fun `a diet, allergies and the user's own words speak against a food`() {
        assertNull(EatingHabits().conflictWith("Mantı"))
        assertNull(EatingHabits(Diet.VEGETARIAN).conflictWith("Menemen"))
        assertNull(EatingHabits(Diet.PESCATARIAN).conflictWith("Izgara somon"))
        assertEquals(setOf(EGG), EatingHabits(Diet.VEGAN).conflictWith("Menemen")?.ingredients)
        assertEquals(setOf(MILK), EatingHabits(allergens = setOf(Allergen.MILK)).conflictWith("Ayran")?.ingredients)

        val own = EatingHabits(avoided = listOf("ıspanak", "bal", "Ispanak yemeği x"))
        assertEquals(FoodConflict(emptySet(), listOf("ıspanak")), own.conflictWith("Ispanak yemeği"))
        assertNull(own.conflictWith("Balık"))
        assertEquals(listOf("fıstık"), EatingHabits(avoided = listOf("fıstık")).conflictWith("Antep fıstığı")?.avoided)
        val basic = EatingHabits(avoided = listOf("Yumurta", "süt"))
        assertEquals(FoodConflict(setOf(EGG), emptyList()), basic.conflictWith("Omlet"))
        assertNull(basic.conflictWith("Beyaz peynir"))
    }

    @Test
    fun `protein goes first while it is still needed`() {
        val day = LocalDate.of(2026, 12, 24)
        val foods = suitableFoods(Meal.DINNER, EatingHabits(), NutritionGoal(protein = 40), day)
        assertEquals(4, foods.size)
        assertTrue(foods.all { it.macros!!.protein * 20 >= it.calories!! })
        // The same all day long.
        assertEquals(foods, suitableFoods(Meal.DINNER, EatingHabits(), NutritionGoal(protein = 40), day))
        assertTrue(suitableFoods(Meal.DINNER, EatingHabits(), NutritionGoal(), day).isEmpty())
    }
}
