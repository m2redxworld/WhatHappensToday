package com.m2redx.whtandroid.domain.food

import com.m2redx.whtandroid.domain.matchesSearch
import com.m2redx.whtandroid.domain.model.Food
import com.m2redx.whtandroid.domain.nameKey

/** A titled part of the list; what the user has eaten before has no [title]. */
data class FoodGroup(val title: String?, val foods: List<Food>)

/** The foods to choose from: what was eaten before first, then a fixed list. */
object FoodCatalog {

    /** @param query the beginning of any word of the name; empty for everything. */
    fun search(query: String, used: List<Food>): List<FoodGroup> {
        val usedKeys = used.map { nameKey(it.name) }.toSet()
        val builtIn = BuiltIn.map { group -> group.copy(foods = group.foods.filter { nameKey(it.name) !in usedKeys }) }
        return (listOf(FoodGroup(null, used)) + builtIn)
            .map { group -> group.copy(foods = group.foods.filter { it.name.matchesSearch(query) }) }
            .filter { it.foods.isNotEmpty() }
    }

    /** Typical values for an ordinary portion. Recipes differ, so the user can change them. */
    private val BuiltIn = listOf(
        group(
            "Kahvaltılık",
            """
            Haşlanmış yumurta|1 adet (50 g)|78
            Sahanda yumurta|1 adet (55 g)|100
            Menemen|1 porsiyon (200 g)|210
            Omlet|1 porsiyon (120 g)|190
            Beyaz peynir|1 dilim (30 g)|80
            Kaşar peyniri|1 dilim (30 g)|110
            Zeytin|5 adet (20 g)|35
            Bal|1 yemek kaşığı (20 g)|61
            Reçel|1 yemek kaşığı (20 g)|50
            Tereyağı|1 tatlı kaşığı (5 g)|36
            Tahin pekmez|2 yemek kaşığı (40 g)|180
            Fıstık ezmesi|1 yemek kaşığı (16 g)|95
            Sucuk|4 dilim (30 g)|130
            Yulaf ezmesi|4 yemek kaşığı (40 g)|150
            Müsli|1 kâse (50 g)|190
            """,
        ),
        group(
            "Ekmek ve hamur işi",
            """
            Beyaz ekmek|1 dilim (30 g)|80
            Tam buğday ekmeği|1 dilim (30 g)|73
            Lavaş|1 adet (60 g)|170
            Simit|1 adet (100 g)|290
            Açma|1 adet (90 g)|330
            Poğaça|1 adet (80 g)|290
            Su böreği|1 dilim (150 g)|400
            Gözleme|1 adet (200 g)|450
            Tost|1 adet (120 g)|330
            Lahmacun|1 adet (150 g)|330
            Kıymalı pide|1 porsiyon (250 g)|620
            Pizza|1 dilim (110 g)|290
            Mantı|1 porsiyon (250 g)|450
            Makarna|1 porsiyon (200 g)|310
            Pirinç pilavı|1 porsiyon (150 g)|260
            Bulgur pilavı|1 porsiyon (150 g)|200
            """,
        ),
        group(
            "Çorba ve ev yemekleri",
            """
            Mercimek çorbası|1 kâse (250 g)|160
            Ezogelin çorbası|1 kâse (250 g)|160
            Tarhana çorbası|1 kâse (250 g)|150
            Yayla çorbası|1 kâse (250 g)|150
            Tavuk çorbası|1 kâse (250 g)|110
            Kuru fasulye|1 porsiyon (250 g)|300
            Nohut yemeği|1 porsiyon (250 g)|320
            Yeşil mercimek yemeği|1 porsiyon (250 g)|260
            Taze fasulye|1 porsiyon (200 g)|150
            Ispanak yemeği|1 porsiyon (200 g)|170
            Türlü|1 porsiyon (250 g)|200
            Karnıyarık|1 porsiyon (250 g)|360
            İmam bayıldı|1 porsiyon (250 g)|270
            Biber dolması|2 adet (250 g)|320
            Yaprak sarma|5 adet (125 g)|220
            Haşlanmış patates|1 orta boy (150 g)|130
            Patates püresi|1 porsiyon (200 g)|210
            Patates kızartması|1 porsiyon (150 g)|460
            Çoban salata|1 kâse (200 g)|110
            Mevsim salata|1 kâse (150 g)|70
            """,
        ),
        group(
            "Et, tavuk ve balık",
            """
            Izgara tavuk göğsü|100 g|165
            Fırında tavuk but|100 g|215
            Tavuk şiş|1 porsiyon (150 g)|240
            Izgara köfte|4 adet (120 g)|290
            Izgara biftek|1 porsiyon (150 g)|330
            Adana kebap|1 porsiyon (150 g)|400
            Et döner|100 g|250
            Tavuk döner|100 g|200
            Döner dürüm|1 adet (250 g)|550
            Çiğ köfte dürüm|1 adet (200 g)|360
            Hamburger|1 adet (220 g)|540
            Izgara somon|1 porsiyon (150 g)|310
            Izgara levrek|1 porsiyon (150 g)|185
            Hamsi tava|1 porsiyon (150 g)|330
            Ton balığı|1 küçük kutu (80 g)|150
            """,
        ),
        group(
            "Süt ürünleri",
            """
            Süt|1 su bardağı (200 ml)|122
            Yoğurt|1 kâse (200 g)|125
            Süzme yoğurt|100 g|97
            Ayran|1 su bardağı (200 ml)|75
            Kefir|1 su bardağı (200 ml)|120
            Cacık|1 kâse (200 g)|110
            """,
        ),
        group(
            "Meyve ve sebze",
            """
            Elma|1 orta boy (180 g)|95
            Muz|1 orta boy (120 g)|105
            Portakal|1 orta boy (130 g)|62
            Mandalina|1 adet (75 g)|40
            Armut|1 orta boy (180 g)|100
            Üzüm|1 kâse (150 g)|104
            Çilek|1 kâse (150 g)|48
            Kiraz|1 kâse (140 g)|88
            Karpuz|1 dilim (280 g)|85
            Kavun|1 dilim (160 g)|54
            Şeftali|1 orta boy (150 g)|58
            Kayısı|3 adet (105 g)|50
            Kivi|1 adet (70 g)|42
            Nar|yarım (140 g)|116
            Avokado|yarım (100 g)|160
            Domates|1 orta boy (120 g)|22
            Salatalık|1 orta boy (120 g)|18
            Havuç|1 orta boy (60 g)|25
            """,
        ),
        group(
            "Kuruyemiş ve atıştırmalık",
            """
            Badem|1 avuç (30 g)|174
            Ceviz|1 avuç (30 g)|196
            Fındık|1 avuç (30 g)|188
            Antep fıstığı|1 avuç (30 g)|168
            Yer fıstığı|1 avuç (30 g)|170
            Kuru üzüm|1 avuç (30 g)|90
            Kuru kayısı|5 adet (35 g)|85
            Hurma|1 adet (24 g)|66
            Cips|1 küçük paket (30 g)|160
            Patlamış mısır|1 kâse (25 g)|120
            Bisküvi|4 adet (30 g)|140
            Sütlü çikolata|4 kare (25 g)|134
            Bitter çikolata|4 kare (25 g)|140
            Kek|1 dilim (70 g)|260
            """,
        ),
        group(
            "Tatlı",
            """
            Baklava|2 dilim (80 g)|340
            Künefe|1 porsiyon (150 g)|480
            Sütlaç|1 kâse (200 g)|270
            Kazandibi|1 porsiyon (150 g)|240
            Dondurma|2 top (100 g)|205
            Lokum|2 adet (30 g)|105
            Helva|1 dilim (40 g)|205
            """,
        ),
        group(
            "İçecek",
            """
            Çay (şekersiz)|1 bardak (100 ml)|1
            Türk kahvesi (sade)|1 fincan (60 ml)|5
            Filtre kahve (sade)|1 fincan (240 ml)|2
            Latte|1 fincan (240 ml)|150
            Küp şeker|1 adet (3 g)|12
            Portakal suyu|1 su bardağı (200 ml)|90
            Limonata|1 su bardağı (200 ml)|90
            Kola|1 kutu (330 ml)|139
            Şekersiz kola|1 kutu (330 ml)|1
            """,
        ),
    )

    private fun group(title: String, lines: String) = FoodGroup(
        title = title,
        foods = lines.trimIndent().trim().lines().map { line ->
            val (name, portion, calories) = line.split('|')
            Food(name, portion, calories.toInt())
        },
    )
}
