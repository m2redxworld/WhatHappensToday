package com.m2redx.whtandroid.domain.shopping

import org.junit.Assert.assertEquals
import org.junit.Test

class ProductSuggestionsTest {

    @Test
    fun `products are found in a title in the order they are named`() {
        check("Marketten süt ve kahve al", "Süt", "Kahve")
        check("Marketten ekmeği, yumurtaları ve şarjlı süpürge al", "Ekmek", "Yumurta", "Şarjlı süpürge", own = listOf("Şarjlı süpürge"))
        check("Marketten sut ve yogurt al", "Süt", "Yoğurt")
        check("Domates salçası al", "Domates salçası")
    }

    @Test
    fun `parts of other words are not products`() {
        check("Market alışverişi")
        check("Sunum için baldan bahset, unutma")
    }

    private fun check(title: String, vararg products: String, own: List<String> = emptyList()) =
        assertEquals(title, products.toList(), ProductSuggestions.namedIn(title, own))
}
