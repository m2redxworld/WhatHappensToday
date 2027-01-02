package com.m2redx.whtandroid.domain.food

import com.m2redx.whtandroid.domain.matchesSearch
import com.m2redx.whtandroid.domain.model.Food
import com.m2redx.whtandroid.domain.model.Macros
import com.m2redx.whtandroid.domain.nameKey

/** A titled part of the list; what the user has eaten before has no [title]. */
data class FoodGroup(
    val title: String?,
    val foods: List<Food>,
    val isFrequent: Boolean = false,
    val isSuitable: Boolean = false,
)

/** The foods to choose from: what was eaten before first, then a fixed list. */
object FoodCatalog {

    /**
     * @param query the beginning of any word of the name; empty for everything.
     * @param frequent those of [used] to put first.
     */
    fun search(query: String, used: List<Food>, frequent: List<Food> = emptyList()): List<FoodGroup> {
        val frequentKeys = frequent.map { nameKey(it.name) }.toSet()
        val usedKeys = used.map { nameKey(it.name) }.toSet()
        val builtIn = groups.map { group -> group.copy(foods = group.foods.filter { nameKey(it.name) !in usedKeys }) }
        val own = listOf(
            FoodGroup(null, frequent, isFrequent = true),
            FoodGroup(null, used.filter { nameKey(it.name) !in frequentKeys }),
        )
        return (own + builtIn)
            .map { group -> group.copy(foods = group.foods.filter { it.name.matchesSearch(query) }) }
            .filter { it.foods.isNotEmpty() }
    }

    fun symbolOf(name: String): String = Symbols[nameKey(name)] ?: symbolForWords(name)

    /**
     * Each line has the name, the portion, its calories, its grams of carbohydrates, protein and fat, and a picture.
     *
     * Typical values for an ordinary portion. Recipes differ, so the user can change them.
     */
    private val Lines = listOf(
        "Kahvaltılık" to
            """
            Haşlanmış yumurta|1 adet (50 g)|78|1 6 5|🥚
            Sahanda yumurta|1 adet (55 g)|100|1 7 8|🍳
            Menemen|1 porsiyon (200 g)|210|9 10 15|🍳
            Omlet|1 porsiyon (120 g)|190|2 12 15|🍳
            Beyaz peynir|1 dilim (30 g)|80|1 5 6|🧀
            Kaşar peyniri|1 dilim (30 g)|110|1 7 9|🧀
            Zeytin|5 adet (20 g)|35|1 0 3|🌿
            Bal|1 yemek kaşığı (20 g)|61|16 0 0|🍯
            Reçel|1 yemek kaşığı (20 g)|50|13 0 0|🍓
            Tereyağı|1 tatlı kaşığı (5 g)|36|0 0 4|🍞
            Tahin pekmez|2 yemek kaşığı (40 g)|180|19 4 10|🍯
            Fıstık ezmesi|1 yemek kaşığı (16 g)|95|3 4 8|🥜
            Sucuk|4 dilim (30 g)|130|1 6 11|🥓
            Yulaf ezmesi|4 yemek kaşığı (40 g)|150|27 5 3|🥣
            Müsli|1 kâse (50 g)|190|33 5 4|🥣
            """,
        "Ekmek ve hamur işi" to
            """
            Beyaz ekmek|1 dilim (30 g)|80|15 3 1|🍞
            Tam buğday ekmeği|1 dilim (30 g)|73|13 4 1|🍞
            Lavaş|1 adet (60 g)|170|34 5 1|🌯
            Simit|1 adet (100 g)|290|56 9 4|🥨
            Açma|1 adet (90 g)|330|44 7 14|🥐
            Poğaça|1 adet (80 g)|290|34 7 14|🥐
            Su böreği|1 dilim (150 g)|400|40 14 20|🥐
            Gözleme|1 adet (200 g)|450|56 16 18|🥙
            Tost|1 adet (120 g)|330|32 15 16|🥪
            Lahmacun|1 adet (150 g)|330|42 15 11|🍕
            Kıymalı pide|1 porsiyon (250 g)|620|78 30 21|🍕
            Pizza|1 dilim (110 g)|290|34 12 12|🍕
            Mantı|1 porsiyon (250 g)|450|56 19 17|🥟
            Makarna|1 porsiyon (200 g)|310|60 10 3|🍝
            Pirinç pilavı|1 porsiyon (150 g)|260|44 4 7|🍚
            Bulgur pilavı|1 porsiyon (150 g)|200|34 5 5|🍚
            """,
        "Çorba ve ev yemekleri" to
            """
            Mercimek çorbası|1 kâse (250 g)|160|23 9 4|🍲
            Ezogelin çorbası|1 kâse (250 g)|160|25 7 4|🍲
            Tarhana çorbası|1 kâse (250 g)|150|22 6 4|🍲
            Yayla çorbası|1 kâse (250 g)|150|17 6 6|🍲
            Tavuk çorbası|1 kâse (250 g)|110|10 9 4|🍲
            Kuru fasulye|1 porsiyon (250 g)|300|40 15 9|🥘
            Nohut yemeği|1 porsiyon (250 g)|320|42 14 11|🥘
            Yeşil mercimek yemeği|1 porsiyon (250 g)|260|35 14 7|🥘
            Taze fasulye|1 porsiyon (200 g)|150|14 3 9|🥦
            Ispanak yemeği|1 porsiyon (200 g)|170|13 6 10|🥦
            Türlü|1 porsiyon (250 g)|200|21 4 11|🥘
            Karnıyarık|1 porsiyon (250 g)|360|17 14 26|🍆
            İmam bayıldı|1 porsiyon (250 g)|270|19 3 20|🍆
            Biber dolması|2 adet (250 g)|320|42 6 14|🌶️
            Yaprak sarma|5 adet (125 g)|220|30 4 9|🍃
            Haşlanmış patates|1 orta boy (150 g)|130|29 3 0|🥔
            Patates püresi|1 porsiyon (200 g)|210|31 4 8|🥔
            Patates kızartması|1 porsiyon (150 g)|460|58 5 23|🍟
            Çoban salata|1 kâse (200 g)|110|9 2 7|🥗
            Mevsim salata|1 kâse (150 g)|70|6 1 5|🥗
            """,
        "Et, tavuk ve balık" to
            """
            Izgara tavuk göğsü|100 g|165|0 31 4|🍗
            Fırında tavuk but|100 g|215|0 26 12|🍗
            Tavuk şiş|1 porsiyon (150 g)|240|2 39 8|🍗
            Izgara köfte|4 adet (120 g)|290|7 24 19|🍖
            Izgara biftek|1 porsiyon (150 g)|330|0 40 19|🥩
            Adana kebap|1 porsiyon (150 g)|400|3 28 31|🍖
            Et döner|100 g|250|3 21 17|🍖
            Tavuk döner|100 g|200|4 22 11|🍗
            Döner dürüm|1 adet (250 g)|550|55 29 24|🌯
            Çiğ köfte dürüm|1 adet (200 g)|360|64 10 7|🌯
            Hamburger|1 adet (220 g)|540|42 28 29|🍔
            Izgara somon|1 porsiyon (150 g)|310|0 34 19|🐟
            Izgara levrek|1 porsiyon (150 g)|185|0 35 5|🐟
            Hamsi tava|1 porsiyon (150 g)|330|12 29 18|🐟
            Ton balığı|1 küçük kutu (80 g)|150|0 20 8|🐟
            """,
        "Süt ürünleri" to
            """
            Süt|1 su bardağı (200 ml)|122|9 6 7|🥛
            Yoğurt|1 kâse (200 g)|125|9 7 7|🥣
            Süzme yoğurt|100 g|97|4 9 5|🥣
            Ayran|1 su bardağı (200 ml)|75|6 4 4|🥛
            Kefir|1 su bardağı (200 ml)|120|9 7 6|🥛
            Cacık|1 kâse (200 g)|110|8 6 6|🥣
            """,
        "Meyve ve sebze" to
            """
            Elma|1 orta boy (180 g)|95|25 0 0|🍎
            Muz|1 orta boy (120 g)|105|27 1 0|🍌
            Portakal|1 orta boy (130 g)|62|15 1 0|🍊
            Mandalina|1 adet (75 g)|40|10 0 0|🍊
            Armut|1 orta boy (180 g)|100|27 1 0|🍐
            Üzüm|1 kâse (150 g)|104|27 1 0|🍇
            Çilek|1 kâse (150 g)|48|12 1 0|🍓
            Kiraz|1 kâse (140 g)|88|22 1 0|🍒
            Karpuz|1 dilim (280 g)|85|21 2 0|🍉
            Kavun|1 dilim (160 g)|54|13 1 0|🍈
            Şeftali|1 orta boy (150 g)|58|14 1 0|🍑
            Kayısı|3 adet (105 g)|50|12 1 0|🍑
            Kivi|1 adet (70 g)|42|10 1 0|🥝
            Nar|yarım (140 g)|116|26 2 1|🍒
            Avokado|yarım (100 g)|160|9 2 15|🥑
            Domates|1 orta boy (120 g)|22|5 1 0|🍅
            Salatalık|1 orta boy (120 g)|18|4 1 0|🥒
            Havuç|1 orta boy (60 g)|25|6 1 0|🥕
            """,
        "Kuruyemiş ve atıştırmalık" to
            """
            Badem|1 avuç (30 g)|174|6 6 15|🥜
            Ceviz|1 avuç (30 g)|196|4 5 20|🌰
            Fındık|1 avuç (30 g)|188|5 4 18|🌰
            Antep fıstığı|1 avuç (30 g)|168|8 6 14|🥜
            Yer fıstığı|1 avuç (30 g)|170|5 8 15|🥜
            Kuru üzüm|1 avuç (30 g)|90|24 1 0|🍇
            Kuru kayısı|5 adet (35 g)|85|22 1 0|🍑
            Hurma|1 adet (24 g)|66|18 0 0|🌴
            Cips|1 küçük paket (30 g)|160|16 2 10|🍟
            Patlamış mısır|1 kâse (25 g)|120|15 2 6|🍿
            Bisküvi|4 adet (30 g)|140|21 2 5|🍪
            Sütlü çikolata|4 kare (25 g)|134|15 2 7|🍫
            Bitter çikolata|4 kare (25 g)|140|11 2 10|🍫
            Kek|1 dilim (70 g)|260|35 4 11|🍰
            """,
        "Tatlı" to
            """
            Baklava|2 dilim (80 g)|340|38 5 19|🍰
            Künefe|1 porsiyon (150 g)|480|55 11 24|🍰
            Sütlaç|1 kâse (200 g)|270|47 7 6|🍮
            Kazandibi|1 porsiyon (150 g)|240|40 6 6|🍮
            Dondurma|2 top (100 g)|205|24 4 11|🍨
            Lokum|2 adet (30 g)|105|26 0 0|🍬
            Helva|1 dilim (40 g)|205|20 5 12|🍬
            """,
        "İçecek" to
            """
            Çay (şekersiz)|1 bardak (100 ml)|1|0 0 0|🍵
            Türk kahvesi (sade)|1 fincan (60 ml)|5|1 0 0|☕
            Filtre kahve (sade)|1 fincan (240 ml)|2|0 0 0|☕
            Latte|1 fincan (240 ml)|150|12 8 8|☕
            Küp şeker|1 adet (3 g)|12|3 0 0|🍬
            Portakal suyu|1 su bardağı (200 ml)|90|21 1 0|🍊
            Limonata|1 su bardağı (200 ml)|90|22 0 0|🍋
            Kola|1 kutu (330 ml)|139|35 0 0|🥤
            Şekersiz kola|1 kutu (330 ml)|1|0 0 0|🥤
            """,
    )

    /** The fixed list. */
    val groups: List<FoodGroup> = Lines.map { (title, lines) -> FoodGroup(title, foods(lines)) }

    private val Symbols = Lines.flatMap { (_, lines) -> symbols(lines) }.toMap()

    private fun foods(lines: String) = lines.trimIndent().trim().lines().map { line ->
        val (name, portion, calories, grams) = line.split('|')
        val (carbs, protein, fat) = grams.split(' ').map { it.toInt() }
        Food(name, portion, calories.toInt(), Macros(carbs, protein, fat))
    }

    /** The last part of each line. */
    private fun symbols(lines: String) = lines.trimIndent().trim().lines()
        .map { nameKey(it.substringBefore('|')) to it.substringAfterLast('|') }
}
