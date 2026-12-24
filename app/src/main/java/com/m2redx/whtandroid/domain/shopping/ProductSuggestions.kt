package com.m2redx.whtandroid.domain.shopping

import com.m2redx.whtandroid.core.time.TurkishLocale

/** Suggests what to buy from the user's own lists, then from a fixed list of everyday products. */
object ProductSuggestions {

    /**
     * @param query the beginning of any word of the product; empty for general suggestions.
     * @param frequent the user's products, most frequent first.
     * @param onList products that need no suggestion any more.
     */
    fun suggest(query: String, frequent: List<String>, onList: List<String>, limit: Int = 12): List<String> {
        val key = productKey(query)
        val excluded = onList.map(::productKey).toSet()
        return (frequent + CommonProducts)
            .asSequence()
            .filter { name -> key.isEmpty() || productKey(name).let { it.startsWith(key) || " $key" in it } }
            .distinctBy(::productKey)
            .filter { productKey(it) !in excluded }
            .take(limit)
            .toList()
    }

    /** The most common ones come first, because they are shown before anything is typed. */
    private val CommonProducts = """
        Ekmek, Süt, Yumurta, Peynir, Yoğurt, Domates, Salatalık, Patates, Soğan, Su, Çay, Kahve,
        Tereyağı, Zeytin, Bal, Reçel, Kaşar peyniri, Beyaz peynir, Labne, Kaymak, Ayran, Kefir, Krema,
        Biber, Sivri biber, Kapya biber, Patlıcan, Kabak, Havuç, Sarımsak, Marul, Maydanoz, Dereotu, Nane, Roka,
        Ispanak, Brokoli, Karnabahar, Lahana, Pırasa, Kereviz, Taze fasulye, Bezelye, Mantar, Mısır, Turp, Limon, Avokado,
        Elma, Muz, Portakal, Mandalina, Armut, Üzüm, Çilek, Karpuz, Kavun, Kiraz, Şeftali, Kayısı, Nar, Kivi, Ananas,
        Kıyma, Kuşbaşı, Tavuk göğsü, Tavuk but, Köfte, Sucuk, Salam, Sosis, Pastırma, Balık, Ton balığı,
        Makarna, Pirinç, Bulgur, Kırmızı mercimek, Yeşil mercimek, Nohut, Kuru fasulye, Yulaf, Un, Şeker, Tuz, Maya,
        Kabartma tozu, Vanilya, Kakao, Nişasta, İrmik, Yufka, Lavaş, Galeta unu, Tost ekmeği,
        Ayçiçek yağı, Zeytinyağı, Sirke, Domates salçası, Biber salçası, Ketçap, Mayonez, Hardal, Nar ekşisi, Turşu,
        Karabiber, Pul biber, Kimyon, Kekik, Tarçın, Fıstık ezmesi, Tahin, Pekmez,
        Bisküvi, Çikolata, Cips, Kraker, Kuruyemiş, Ceviz, Badem, Fındık, Dondurma, Kek, Gofret, Mısır gevreği,
        Maden suyu, Meyve suyu, Kola, Gazoz, Soğuk çay, Bitki çayı,
        Tuvalet kâğıdı, Kâğıt havlu, Peçete, Islak mendil, Bulaşık deterjanı, Bulaşık makinesi tableti,
        Çamaşır deterjanı, Yumuşatıcı, Çamaşır suyu, Yüzey temizleyici, Çöp poşeti, Sünger, Alüminyum folyo, Streç film,
        Şampuan, Duş jeli, Sabun, Diş macunu, Diş fırçası, Deodorant, Pamuk, Tıraş köpüğü, Bebek bezi,
        Kedi maması, Köpek maması, Pil, Ampul
    """.split(",").map { it.trim().replaceFirstChar { first -> first.titlecase(TurkishLocale) } }
}
