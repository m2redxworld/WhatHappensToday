package com.m2redx.whtandroid.domain.food

import com.m2redx.whtandroid.domain.nameKey

/** A small picture for a food the user typed, chosen by the words in its name. */
internal fun symbolForWords(name: String): String {
    // The last word says what it is: "tavuklu pilav" is a kind of pilav.
    val words = nameKey(name).split(' ', '-', '(', ')').filter { it.isNotEmpty() }.reversed()
    return words.firstNotNullOfOrNull { word ->
        SymbolsByWord.firstOrNull { (beginning, _) ->
            // Short words are the beginning of too many others.
            if (beginning.length < 4) word == beginning else word.startsWith(beginning)
        }?.second
    } ?: DEFAULT_SYMBOL
}

private const val DEFAULT_SYMBOL = "🍽️"

/** Only pictures that Android 8 already has. */
private val SymbolsByWord = listOf(
    "🍲" to "çorba güveç türlü yahni",
    "🥗" to "salata",
    "🍗" to "tavuk hindi piliç kanat",
    "🍖" to "köfte kebap kebab döner kavurma pirzola",
    "🥩" to "et biftek bonfile antrikot",
    "🐟" to "balık balığı somon levrek çipura hamsi uskumru ton",
    "🍤" to "karides kalamar",
    "🥚" to "yumurta omlet menemen",
    "🧀" to "peynir lor",
    "🍞" to "ekmek ekmeği",
    "🥐" to "börek böreği poğaça açma kruvasan çörek",
    "🥨" to "simit simid",
    "🥪" to "sandviç tost",
    "🍕" to "pizza pide lahmacun",
    "🍔" to "burger hamburger çizburger",
    "🌯" to "dürüm wrap lavaş",
    "🍚" to "pilav pirinç bulgur risotto",
    "🍝" to "makarna spagetti erişte noodle",
    "🥟" to "mantı",
    "🥣" to "yoğurt yulaf müsli granola cacık puding",
    "🥛" to "süt ayran kefir",
    "🥔" to "patates",
    "🍟" to "kızartma cips",
    "🍆" to "patlıcan",
    "🌽" to "mısır",
    "🥦" to "brokoli ıspanak fasulye bezelye kabak sebze pırasa",
    "🍅" to "domates",
    "🥒" to "salatalık turşu",
    "🥕" to "havuç",
    "🍎" to "elma meyve",
    "🍌" to "muz",
    "🍊" to "portakal mandalina greyfurt",
    "🍋" to "limon",
    "🍍" to "ananas",
    "🍇" to "üzüm",
    "🍓" to "çilek",
    "🍉" to "karpuz",
    "🥜" to "fıstık fındık ceviz badem kuruyemiş leblebi",
    "🍫" to "çikolata gofret",
    "🍪" to "kurabiye bisküvi kraker",
    "🍰" to "pasta kek tatlı baklava künefe",
    "🍮" to "sütlaç muhallebi kazandibi",
    "🍨" to "dondurma",
    "🍯" to "bal reçel pekmez",
    "☕" to "kahve kahvesi latte espresso cappuccino",
    "🍵" to "çay çayı",
    "🥤" to "kola gazoz limonata suyu smoothie soda",
    "💧" to "su",
).flatMap { (symbol, words) -> words.split(' ').map { nameKey(it) to symbol } }
