package com.m2redx.whtandroid.domain.workout

import com.m2redx.whtandroid.core.time.TurkishLocale
import com.m2redx.whtandroid.domain.model.ExerciseKind

/** Two spellings of an exercise with the same key are the same exercise. */
fun exerciseKey(name: String): String = name.trim().lowercase(TurkishLocale)

/** A titled part of the list; the user's own exercises have no [title]. */
data class ExerciseGroup(val title: String?, val names: List<String>)

/** The exercises to choose from: the user's own first, then a fixed list. */
object ExerciseCatalog {

    /** @param query the beginning of any word of the name; empty for everything. */
    fun search(kind: ExerciseKind, query: String, used: List<String>): List<ExerciseGroup> {
        val key = searchKey(query)
        fun List<String>.matching() = filter { name ->
            key.isEmpty() || searchKey(name).let { it.startsWith(key) || " $key" in it || "-$key" in it || "($key" in it }
        }

        val usedKeys = used.map(::exerciseKey).toSet()
        val builtIn = when (kind) {
            ExerciseKind.STRENGTH -> Strength
            ExerciseKind.ENDURANCE -> Endurance
        }
        return (listOf(ExerciseGroup(null, used.distinctBy(::exerciseKey))) + builtIn)
            .map { group ->
                val names = if (group.title == null) group.names else group.names.filter { exerciseKey(it) !in usedKeys }
                group.copy(names = names.matching())
            }
            .filter { it.names.isNotEmpty() }
    }

    /** Most names are English, so "incline" has to be found whether it is typed with a dotted capital or not. */
    private fun searchKey(text: String) = exerciseKey(text).replace('ı', 'i')

    private val Strength = listOf(
        group("Göğüs", "Bench press, Incline bench press, Decline bench press, Dumbbell press, Incline dumbbell press, " +
            "Dumbbell fly, Cable crossover, Chest press, Pec deck, Şınav, Dips"),
        group("Sırt", "Deadlift, Barfiks, Lat pulldown, Barbell row, Dumbbell row, Seated cable row, T-bar row, " +
            "Face pull, Hyperextension"),
        group("Bacak", "Squat, Front squat, Leg press, Lunge, Bulgarian split squat, Romanian deadlift, Leg extension, " +
            "Leg curl, Hip thrust, Hack squat, Calf raise, Hip abduction, Hip adduction"),
        group("Omuz", "Overhead press, Dumbbell shoulder press, Arnold press, Lateral raise, Front raise, " +
            "Rear delt fly, Upright row, Shrug"),
        group("Kol", "Barbell curl, Dumbbell curl, Hammer curl, Preacher curl, Cable curl, Triceps pushdown, " +
            "Skull crusher, Overhead triceps extension, Close-grip bench press"),
        group("Karın", "Mekik, Crunch, Leg raise, Russian twist, Cable crunch, Ab wheel"),
    )

    private val Endurance = listOf(
        group("Sporlar", "Koşu, Yürüyüş, Koşu bandı, Bisiklet, Yüzme, Eliptik bisiklet, Kürek, İp atlama, Merdiven, " +
            "Plank, Yoga, Pilates, Esneme, HIIT, Futbol, Basketbol, Voleybol, Tenis, Masa tenisi, Boks, Dans, " +
            "Doğa yürüyüşü, Tırmanış, Kayak"),
    )

    private fun group(title: String, names: String) = ExerciseGroup(title, names.split(", "))
}
