package com.m2redx.whtandroid.domain.model

data class Pet(val id: String, val name: String, val kind: PetKind)

/** @property cares what is usually done for such a pet, the most common first. */
enum class PetKind(val symbol: String, val cares: List<PetCare>) {
    CAT("🐱", listOf(PetCare.FEED, PetCare.WATER, PetCare.LITTER, PetCare.BRUSH, PetCare.MEDICINE, PetCare.VET)),
    DOG("🐶", listOf(PetCare.FEED, PetCare.WALK, PetCare.WATER, PetCare.BRUSH, PetCare.MEDICINE, PetCare.VET)),
    BIRD("🐦", listOf(PetCare.FEED, PetCare.WATER, PetCare.CLEAN, PetCare.MEDICINE, PetCare.VET)),
    FISH("🐟", listOf(PetCare.FEED, PetCare.CLEAN, PetCare.MEDICINE)),
    RABBIT("🐰", listOf(PetCare.FEED, PetCare.WATER, PetCare.CLEAN, PetCare.BRUSH, PetCare.MEDICINE, PetCare.VET)),
    OTHER("🐾", listOf(PetCare.FEED, PetCare.WATER, PetCare.CLEAN, PetCare.MEDICINE, PetCare.VET)),
}

/** Something done for a pet. Planned as an ordinary event, so it is on the plan and can remind. */
enum class PetCare { FEED, WALK, WATER, LITTER, CLEAN, BRUSH, MEDICINE, VET }
