package com.m2redx.whtandroid.domain.shopping

import com.m2redx.whtandroid.core.time.TurkishLocale

/** A product as typed or dictated, for example "2 litre süt" or "süt 2 litre". */
data class ShoppingEntry(val name: String, val quantity: String?) {

    companion object {
        private const val UNIT = "(?:kg|kilo|kilogram|gr|g|gram|lt|l|litre|ml|adet|tane|paket|kutu|şişe|kavanoz|demet|" +
            "bağ|düzine|poşet|koli|dilim|torba|çuval|file)"
        private const val NUMBER = """\d+(?:[.,/]\d+)?"""
        private const val NUMBER_WORD = "(?:yarım|çeyrek|bir|iki|üç|dört|beş|altı|yedi|sekiz|dokuz|on)(?: buçuk)?"

        /** A number may stand alone, as in "3 ekmek". A word needs a unit, because "bir" is not always an amount. */
        private const val AMOUNT = "$NUMBER(?: ?$UNIT)?|$NUMBER_WORD $UNIT"
        private val AmountFirst = Regex("^($AMOUNT)(?: (.*))?$")
        private val AmountLast = Regex("^(.+) ($AMOUNT)$")

        /** Commas separate products, except inside a number such as "2,5". */
        private val Separator = Regex("""(?<!\d),|,(?!\d)|\n""")
        private val Spaces = Regex("""\s+""")

        fun parseAll(text: String): List<ShoppingEntry> = parse(text.split(Separator))

        /** The product being typed: whatever comes after the last comma. The name is empty until it is started. */
        fun parseLast(text: String): ShoppingEntry = parse(text.split(Separator).last())

        /** Everything before the product being typed. */
        fun parseFinished(text: String): List<ShoppingEntry> = parse(text.split(Separator).dropLast(1))

        private fun parse(parts: List<String>): List<ShoppingEntry> {
            val entries = mutableListOf<ShoppingEntry>()
            parts.filter { it.isNotBlank() }.map(::parse).forEach { entry ->
                val previous = entries.lastOrNull()
                when {
                    entry.name.isNotEmpty() -> entries += entry
                    // "süt, 2 litre" is one product.
                    previous != null && previous.quantity == null ->
                        entries[entries.lastIndex] = previous.copy(quantity = entry.quantity)
                    // Only an amount. Better to keep it than to drop what the user wrote.
                    else -> entries += ShoppingEntry(name = entry.quantity.orEmpty(), quantity = null)
                }
            }
            return entries
        }

        private fun parse(part: String): ShoppingEntry {
            val text = part.trim().replace(Spaces, " ")
            // Lower case only for matching. Turkish letters keep their number, so positions stay the same.
            val lowercase = text.lowercase(TurkishLocale)
            AmountFirst.find(lowercase)?.let { match ->
                val length = match.groupValues[1].length
                return ShoppingEntry(name = text.drop(length).trim(), quantity = text.take(length))
            }
            AmountLast.find(lowercase)?.let { match ->
                val length = match.groupValues[1].length
                return ShoppingEntry(name = text.take(length), quantity = text.drop(length).trim())
            }
            return ShoppingEntry(name = text, quantity = null)
        }
    }
}

/** Two spellings of a product with the same key are the same product. */
fun productKey(name: String): String = name.trim().lowercase(TurkishLocale)
