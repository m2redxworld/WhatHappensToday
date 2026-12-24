package com.m2redx.whtandroid.domain.shopping

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ShoppingEntryTest {

    @Test
    fun `amount is recognised before or after the product`() {
        mapOf(
            "2 litre süt" to ShoppingEntry("süt", "2 litre"),
            "süt 2 litre" to ShoppingEntry("süt", "2 litre"),
            "  500gr   Kıyma " to ShoppingEntry("Kıyma", "500gr"),
            "1,5 KG elma" to ShoppingEntry("elma", "1,5 KG"),
            "3 ekmek" to ShoppingEntry("ekmek", "3"),
            "yarım kilo İncir" to ShoppingEntry("İncir", "yarım kilo"),
            "bir buçuk kilo elma" to ShoppingEntry("elma", "bir buçuk kilo"),
        ).forEach { (text, expected) -> assertEquals(text, listOf(expected), ShoppingEntry.parseAll(text)) }
    }

    @Test
    fun `names that only look like an amount stay whole`() {
        listOf("7up", "bir şeyler", "on iki havlu", "2li pil", "gram altın").forEach {
            assertEquals(listOf(ShoppingEntry(it, null)), ShoppingEntry.parseAll(it))
        }
    }

    @Test
    fun `commas separate products`() {
        assertEquals(
            listOf(ShoppingEntry("süt", "2 litre"), ShoppingEntry("ekmek", null), ShoppingEntry("elma", "2,5 kg")),
            ShoppingEntry.parseAll("süt, 2 litre, ekmek,, 2,5 kg elma,"),
        )
        assertEquals(listOf(ShoppingEntry("7", null)), ShoppingEntry.parseAll("7"))
        assertTrue(ShoppingEntry.parseAll(" , ").isEmpty())
    }

    @Test
    fun `product being typed is told apart from the finished ones`() {
        assertEquals(ShoppingEntry("", "2 litre"), ShoppingEntry.parseLast("ekmek, 2 litre "))
        assertEquals(listOf(ShoppingEntry("ekmek", null)), ShoppingEntry.parseFinished("ekmek, 2 litre "))
        assertEquals(listOf(ShoppingEntry("süt", null)), ShoppingEntry.parseFinished("süt, "))
    }

    @Test
    fun `own products are suggested first, without those on the list`() {
        val suggestions = ProductSuggestions.suggest("", frequent = listOf("Glutensiz un", "süt"), onList = listOf("EKMEK"))

        assertEquals(listOf("Glutensiz un", "süt", "Yumurta"), suggestions.take(3))
        assertFalse("Süt" in suggestions || "Ekmek" in suggestions)
    }

    @Test
    fun `suggestions match the beginning of any word, in Turkish`() {
        assertEquals("Isırgan", ProductSuggestions.suggest("ı", listOf("Isırgan"), emptyList()).first())
        assertTrue("Beyaz peynir" in ProductSuggestions.suggest("PEY", emptyList(), emptyList()))
        assertTrue(ProductSuggestions.suggest("eynir", emptyList(), emptyList()).isEmpty())
    }
}
