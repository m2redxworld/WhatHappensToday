package com.m2redx.whtandroid.domain.plan

import com.m2redx.whtandroid.domain.model.Event
import com.m2redx.whtandroid.domain.model.EventCategory
import com.m2redx.whtandroid.domain.model.EventType
import com.m2redx.whtandroid.domain.searchKey

/** What to draw next to a plan. */
enum class PlanPicture {
    DUMBBELL, SHOE, BAG, TOOTH, PHONE, BOOK, CAKE, PILL, DROP, CUP, SCREEN, CAT, HEART, PLATE, BOX, LEAF, MOON,

    // For everything else.
    CALENDAR, CHECK, REPEAT, BELL,
}

/** Goes by what the app knows about the plan, then by the words in its title. */
fun planPicture(event: Event, isMeeting: Boolean = false): PlanPicture {
    when (event.category) {
        EventCategory.WORKOUT -> return PlanPicture.DUMBBELL
        EventCategory.SHOPPING -> return PlanPicture.BAG
        EventCategory.GENERAL -> Unit
    }
    if (event.medicineId != null) return PlanPicture.PILL
    return pictureFor(event.title) ?: when {
        event.petId != null -> PlanPicture.CAT
        isMeeting -> PlanPicture.CUP
        else -> when (event.type) {
            EventType.EVENT -> PlanPicture.CALENDAR
            EventType.TASK -> PlanPicture.CHECK
            EventType.ROUTINE -> PlanPicture.REPEAT
            EventType.REMINDER -> PlanPicture.BELL
        }
    }
}

/** The first word that means something decides. */
internal fun pictureFor(title: String): PlanPicture? =
    searchKey(title).split(NotALetter).firstNotNullOfOrNull { word ->
        WholeWords[word] ?: Beginnings.entries.firstOrNull { (beginning, _) -> word.startsWith(beginning) }?.value
    }

private val NotALetter = Regex("[^\\p{L}]+")

/** Short ones, which are also the start of other words: "ara" is not "araba". */
private val WholeWords = mapOf(
    "ara" to PlanPicture.PHONE,
    "dis" to PlanPicture.TOOTH,
    "disci" to PlanPicture.TOOTH,
    "su" to PlanPicture.DROP,
    "dus" to PlanPicture.DROP,
    "cay" to PlanPicture.CUP,
    "hap" to PlanPicture.PILL,
    "uyu" to PlanPicture.MOON,
    "uyku" to PlanPicture.MOON,
    "yat" to PlanPicture.MOON,
    "ders" to PlanPicture.BOOK,
    "oku" to PlanPicture.BOOK,
    "pasta" to PlanPicture.CAKE,
)

private val Beginnings = mapOf(
    "spor" to PlanPicture.DUMBBELL,
    "fitness" to PlanPicture.DUMBBELL,
    "idman" to PlanPicture.DUMBBELL,
    "antrenman" to PlanPicture.DUMBBELL,
    "kosu" to PlanPicture.SHOE,
    "yuru" to PlanPicture.SHOE,
    "gezdir" to PlanPicture.SHOE,
    "market" to PlanPicture.BAG,
    "alisveris" to PlanPicture.BAG,
    "telefon" to PlanPicture.PHONE,
    "kitap" to PlanPicture.BOOK,
    "okuma" to PlanPicture.BOOK,
    "sinav" to PlanPicture.BOOK,
    "odev" to PlanPicture.BOOK,
    "dogum" to PlanPicture.CAKE,
    "yildonum" to PlanPicture.CAKE,
    "kutla" to PlanPicture.CAKE,
    "ilac" to PlanPicture.PILL,
    "vitamin" to PlanPicture.PILL,
    "kahve" to PlanPicture.CUP,
    "toplanti" to PlanPicture.CUP,
    "bulus" to PlanPicture.CUP,
    "gorusme" to PlanPicture.CUP,
    "sunum" to PlanPicture.SCREEN,
    "rapor" to PlanPicture.SCREEN,
    "proje" to PlanPicture.SCREEN,
    "mail" to PlanPicture.SCREEN,
    "kedi" to PlanPicture.CAT,
    "kopek" to PlanPicture.CAT,
    "mama" to PlanPicture.CAT,
    "veteriner" to PlanPicture.CAT,
    "doktor" to PlanPicture.HEART,
    "hastane" to PlanPicture.HEART,
    "muayene" to PlanPicture.HEART,
    "kahvalti" to PlanPicture.PLATE,
    "yemek" to PlanPicture.PLATE,
    "yemeg" to PlanPicture.PLATE,
    "kargo" to PlanPicture.BOX,
    "paket" to PlanPicture.BOX,
    "cicek" to PlanPicture.LEAF,
    "bitki" to PlanPicture.LEAF,
    "sula" to PlanPicture.LEAF,
)
