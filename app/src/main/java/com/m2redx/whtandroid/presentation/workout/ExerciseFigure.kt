package com.m2redx.whtandroid.presentation.workout

import com.m2redx.whtandroid.domain.model.ExerciseKind
import com.m2redx.whtandroid.domain.workout.exerciseKey

// People seen from the front and from the side, standing on y = 44 of a 48 × 48 grid.
private const val FRONT = "h24,9 l24,13:24,28 l24,28:19,44 l24,28:29,44"
private const val SIDE = "h20,9 l20,13:20,27 l20,27:21,35:20,44"
private const val LYING = "h8,28 l12,30:26,30 l26,30:35,31:36,43"
private const val FLAT_BENCH = "b8,33:30,33 b12,33:12,44 b27,33:27,44"
private const val SEATED = "h15,12 l15,16:15,30 l15,30:26,31:26,43"
private const val SEAT = "b11,14:11,33 b11,33:23,33 b17,33:17,44"
private const val BENT_OVER = "h34,16 l30,19:17,26 l17,26:21,35:18,44"
private const val GROUND = "b4,45:44,45"

/**
 * A small drawing of an exercise: where it ends in full, and where it starts faded behind it.
 *
 * Shapes are written as a letter and points: `h` a head, `l` a limb or back, `b` a bar, bench or cable, `w` a weight
 * plate, `d` a dumbbell or handle, `o` a ring with a radius, `a` an arrow.
 *
 * @property end the figure and what it holds at the end of the movement.
 * @property start the same at the start. Only what moves, when the rest stays in place.
 * @property props what stands still.
 */
internal enum class ExerciseFigure(val end: String, val start: String = "", val props: String = "") {
    BENCH_PRESS("$LYING l14,30:14,23:14,16 w14,15", "l14,30:20,27:15,23 w15,23", FLAT_BENCH),
    INCLINE_PRESS(
        "h12,15 l15,19:25,33 l25,33:34,32:36,43 l16,20:19,14:21,8 w21,8",
        "l16,20:23,22:22,16 w22,16",
        "b11,19:22,36 b22,36:32,36 b26,36:26,44",
    ),
    DECLINE_PRESS(
        "h8,33 l12,32:26,26 l26,26:34,22:39,31 l13,31:13,24:12,16 w12,15",
        "l13,31:19,28:14,23 w14,23",
        "b7,38:30,28 b13,36:13,44 b27,30:27,44",
    ),
    DUMBBELL_PRESS("$LYING l14,30:14,23:14,16 d14,14", "l14,30:20,27:15,23 d15,22", FLAT_BENCH),
    INCLINE_DUMBBELL_PRESS(
        "h12,15 l15,19:25,33 l25,33:34,32:36,43 l16,20:19,14:21,8 d21,6",
        "l16,20:23,22:22,16 d22,15",
        "b11,19:22,36 b22,36:32,36 b26,36:26,44",
    ),
    LYING_FLY(
        "h24,28 l17,31:31,31 l17,31:16,22:21,14 l31,31:32,22:27,14 d20,12 d28,12",
        "l17,31:9,29:4,23 l31,31:39,29:44,23 d4,21 d44,21",
        "b15,34:33,34 b24,34:24,44",
    ),
    STANDING_FLY(
        "$FRONT l24,15:16,18:22,25 l24,15:32,18:26,25 b22,25:3,5 b26,25:45,5",
        "l24,15:14,16:7,13 l24,15:34,16:41,13",
        "b3,5:3,44 b45,5:45,44",
    ),
    SEATED_FLY(
        "h24,10 l24,14:24,31 l24,31:17,33:17,44 l24,31:31,33:31,44 l24,17:15,18:21,13 l24,17:33,18:27,13 " +
            "b21,8:21,18 b27,8:27,18",
        "l24,17:15,17:7,16 l24,17:33,17:41,16 b7,11:7,21 b41,11:41,21",
        "b16,35:32,35",
    ),
    CHEST_PRESS("$SEATED l15,18:23,20:30,20 b30,15:30,25", "l15,18:17,25:22,20 b22,15:22,25", SEAT),
    PUSH_UP(
        "h39,22 l35,25:22,32:8,43 l34,26:34,35:34,43",
        "h39,34 l35,36:22,39:8,43 l34,37:27,36:34,43",
        GROUND,
    ),
    DIPS(
        "h26,7 l26,11:25,25 l25,25:22,33:15,34 l26,13:28,18:27,24",
        "h29,16 l28,20:25,34 l25,34:21,41:14,41 l28,22:20,20:27,24",
        "b20,24:38,24 b36,24:36,45",
    ),
    PULL_UP(
        "h24,6 l24,10:24,25 l24,25:21,33:22,41 l24,25:27,33:26,41 l24,11:14,18:14,10 l24,11:34,18:34,10",
        "h24,20 l24,24:24,38 l24,38:22,46 l24,38:26,46 l24,24:17,18:14,10 l24,24:31,18:34,10",
        "b5,10:43,10",
    ),
    PULLDOWN(
        "h24,15 l24,19:24,35 l24,35:16,37:16,45 l24,35:32,37:32,45 l24,21:14,27:12,20 l24,21:34,27:36,20 " +
            "b7,20:41,20",
        "l24,21:15,16:12,9 l24,21:33,16:36,9 b7,9:41,9",
        "b24,1:24,8 b17,39:31,39",
    ),
    BENT_ROW("$BENT_OVER l29,20:21,17:23,27 w23,27", "l29,20:29,27:29,34 w29,34"),
    DUMBBELL_ROW(
        "$BENT_OVER l29,20:21,17:22,27 l29,20:35,26:36,33 d22,28",
        "l29,20:28,27:28,35 d28,36",
        "b32,34:46,34 b39,34:39,44",
    ),
    SEATED_ROW(
        "h15,13 l15,17:15,33 l15,33:25,29:33,37 l15,20:9,26:18,26 b18,26:44,26",
        "l15,20:22,22:29,24 b29,24:44,26",
        "b8,36:22,36 b15,36:15,44 b35,30:35,43 b44,16:44,44",
    ),
    ROWING(
        "h13,14 l14,18:18,33 l18,33:27,32:36,36 l15,20:12,27:21,25 b21,25:42,30",
        "h22,15 l22,19:22,33 l22,33:27,24:36,36 l22,21:29,24:35,26",
        "b6,37:44,37 b42,27:42,43 b9,37:9,43 o42,30,4",
    ),
    FACE_PULL(
        "h16,9 l16,13:16,27 l16,27:20,35:19,44 l16,27:12,36:9,44 l16,16:9,14:19,10 b19,10:43,8",
        "l16,16:23,14:30,10",
        "b43,3:43,44",
    ),
    DEADLIFT(
        "h22,8 l22,12:21,26 l21,26:21,35:20,43 l22,14:23,21:24,27 w24,28",
        "h30,16 l26,20:14,29 l14,29:23,34:20,43 l26,21:26,30:26,38 w26,38",
        GROUND,
    ),
    ROMANIAN_DEADLIFT(
        "h32,17 l28,20:14,25 l14,25:19,34:18,43 l27,21:27,29:27,35 w27,35",
        "h20,8 l20,12:20,26 l20,26:19,35:18,43",
        GROUND,
    ),
    BACK_EXTENSION(
        "h39,16 l35,19:22,28:8,40 l34,20:29,26:34,25",
        "h31,43 l29,39:22,28",
        "b17,36:27,31 b22,34:22,45 b13,45:31,45 b8,43:8,45",
    ),
    SQUAT(
        "h25,15 l22,19:14,32 l14,32:26,32:22,43 l22,20:19,26:20,19 w20,19",
        "h23,6 l22,10:22,25:22,43 w20,11",
        GROUND,
    ),
    FRONT_SQUAT(
        "h22,14 l21,18:15,32 l15,32:27,32:23,43 l21,20:29,21:26,18 w26,18",
        "h22,6 l22,10:22,25:23,43 w26,11",
        GROUND,
    ),
    HACK_SQUAT(
        "h12,14 l13,18:18,32 l18,32:29,28:31,42",
        "h8,5 l9,9:14,23 l14,23:22,32:31,42",
        "b5,8:19,42 b25,45:38,41",
    ),
    LEG_PRESS(
        "h8,18 l9,22:15,35 l15,35:26,28:34,19 b30,14:39,24",
        "l15,35:18,23:27,27 b23,22:32,32",
        "b5,21:13,39 b13,39:24,39 b18,39:18,45",
    ),
    LUNGE(
        "h24,10 l24,14:24,28 l24,28:34,30:34,43 l24,28:20,40:10,43 l24,16:25,22:25,28 d25,29",
        "h16,7 l16,11:16,25:16,43",
        GROUND,
    ),
    SPLIT_SQUAT(
        "h25,11 l25,15:24,29 l24,29:34,30:33,43 l24,29:20,40:9,34 l25,17:26,23:26,29 d26,30",
        "h26,5 l26,9:26,23 l26,23:32,32:33,43",
        "b3,36:14,36 b8,36:8,45",
    ),
    LEG_EXTENSION("$SEATED l15,18:17,25:20,30 l26,31:38,29 d38,27", "d28,43", SEAT),
    LEG_CURL(
        "h6,27 l10,29:24,30:33,30 l33,30:35,19 l11,30:13,36:9,37 d33,18",
        "l33,30:44,30 d44,28",
        "b7,33:32,33 b12,33:12,44 b28,33:28,44",
    ),
    HIP_THRUST(
        "h7,23 l11,27:23,28:33,30:32,43 l12,27:17,31:21,25 w22,24",
        "l11,27:19,38:31,32 w19,33",
        "b3,30:12,30 b8,30:8,44 b3,45:44,45",
    ),
    CALF_RAISE(
        "h22,6 l22,10:22,23 l22,23:22,32:22,40:26,43 l22,12:23,18:23,24 d23,25 a34,32:34,22",
        "l22,40:22,43:26,43",
        GROUND,
    ),
    HIP_ABDUCTION(
        "h24,10 l24,14:24,30 l24,30:12,33:10,44 l24,30:36,33:38,44 l24,16:18,22:18,30 l24,16:30,22:30,30 " +
            "a15,39:8,39 a33,39:40,39",
        "l24,30:21,33:21,44 l24,30:27,33:27,44",
        "b16,34:32,34",
    ),
    HIP_ADDUCTION(
        "h24,10 l24,14:24,30 l24,30:21,33:21,44 l24,30:27,33:27,44 l24,16:18,22:18,30 l24,16:30,22:30,30 " +
            "a8,39:17,39 a40,39:31,39",
        "l24,30:12,33:10,44 l24,30:36,33:38,44",
        "b16,34:32,34",
    ),
    OVERHEAD_PRESS(
        "h24,17 l24,21:24,33 l24,33:20,45 l24,33:28,45 l24,22:15,15:15,6 l24,22:33,15:33,6 " +
            "b5,6:43,6 b7,2:7,10 b41,2:41,10",
        "l24,22:15,28:15,21 l24,22:33,28:33,21 b5,21:43,21",
    ),
    DUMBBELL_OVERHEAD_PRESS(
        "h24,17 l24,21:24,33 l24,33:20,45 l24,33:28,45 l24,22:14,15:17,6 l24,22:34,15:31,6 d17,4 d31,4",
        "l24,22:13,27:12,18 l24,22:35,27:36,18 d12,17 d36,17",
    ),
    LATERAL_RAISE(
        "$FRONT l24,15:14,15:5,15 l24,15:34,15:43,15 d4,15 d44,15",
        "l24,15:17,21:16,28 l24,15:31,21:32,28 d16,29 d32,29",
    ),
    FRONT_RAISE("$SIDE l20,15:28,15:36,14 d37,14", "l20,15:22,22:24,28 d24,29"),
    REAR_FLY(
        "h24,17 l24,21:24,30 l24,30:19,37:20,45 l24,30:29,37:28,45 l24,22:14,21:5,18 l24,22:34,21:43,18 " +
            "d4,18 d44,18",
        "l24,22:18,29:21,36 l24,22:30,29:27,36 d21,37 d27,37",
    ),
    UPRIGHT_ROW(
        "$FRONT l24,15:13,13:20,20 l24,15:35,13:28,20 b10,20:38,20",
        "l24,15:17,22:20,30 l24,15:31,22:28,30 b10,30:38,30",
    ),
    SHRUG("$FRONT l24,14:16,15:15,29 l24,14:32,15:33,29 d15,30 d33,30 a7,20:7,11 a41,20:41,11"),
    BARBELL_CURL("$SIDE l20,15:20,22:28,17 w28,16", "l20,22:23,29 w23,30"),
    DUMBBELL_CURL("$SIDE l20,15:20,22:28,17 d29,15", "l20,22:23,29 d23,31"),
    PREACHER_CURL(
        "h14,11 l15,15:14,31 l14,31:23,33:23,44 l16,17:27,25:27,15 w27,14",
        "l27,25:36,30 w36,30",
        "b21,20:31,30 b27,28:27,44 b8,34:19,34 b13,34:13,44",
    ),
    CABLE_CURL("$SIDE l20,15:20,22:28,17 b28,17:40,43", "l20,22:24,28", "b40,8:40,44"),
    PUSHDOWN("$SIDE l20,15:20,22:23,29 b23,29:31,4", "l20,22:28,19", "b31,4:41,4:41,44"),
    SKULL_CRUSHER("$LYING l14,30:14,21:15,13 w15,12", "l14,21:6,18 w5,18", FLAT_BENCH),
    OVERHEAD_EXTENSION(
        "h20,17 l20,21:20,33 l20,33:21,39:20,45 l20,22:23,13:23,4 d23,3",
        "l23,13:14,15 d12,16",
    ),
    SIT_UP(
        "h20,22 l20,27:24,41 l24,41:33,31:38,43 l20,29:26,32:31,33",
        "h6,40 l10,41:24,41",
        GROUND,
    ),
    CRUNCH(
        "h10,31 l12,35:18,40:24,41 l24,41:33,31:38,43 l12,36:17,31:11,28",
        "h6,40 l10,41:24,41",
        GROUND,
    ),
    LEG_RAISE("h6,40 l10,41:24,41 l24,41:25,31:26,21 l11,41:19,43", "l24,41:42,41", GROUND),
    RUSSIAN_TWIST(
        "h11,21 l13,25:20,40 l20,40:29,30:38,36 l14,28:20,32:26,27 d27,26 a32,22:24,18",
        "l14,28:10,34:13,40 d13,41",
        GROUND,
    ),
    CABLE_CRUNCH(
        "h33,29 l29,27:20,32 l20,32:24,43:12,43 l28,28:33,36:37,28 b37,28:41,4",
        "h22,14 l21,18:20,32 l21,20:28,20:26,13",
        "b33,4:41,4 b4,45:44,45",
    ),
    AB_WHEEL(
        "h37,30 l33,33:22,35 l22,35:12,43:4,43 l33,34:38,38:42,41 w42,40",
        "h24,19 l21,23:13,32:12,43 l21,24:23,33:24,41",
        GROUND,
    ),
    RUNNING("h28,8 l25,12:22,25 l22,25:31,29:28,38 l22,25:19,34:9,35 l25,14:18,18:20,24 l25,14:31,20:36,15"),
    TREADMILL(
        "h26,7 l23,11:20,24 l20,24:29,28:26,37 l20,24:17,33:7,34 l23,13:16,17:18,23 l23,13:29,19:34,14",
        props = "b4,44:40,44 b39,44:43,19:36,19",
    ),
    WALKING("h24,8 l24,12:24,26 l24,26:28,35:32,43 l24,26:22,35:15,43 l24,14:28,20:32,24 l24,14:20,20:17,25"),
    HIKING(
        "h23,8 l23,12:22,26 l22,26:29,31:30,38 l22,26:19,35:13,43 l23,14:28,20:33,21 b34,17:37,39 " +
            "o17,18,4",
        props = "b4,46:18,44:32,40:45,34",
    ),
    CYCLING(
        "h29,8 l26,13:17,22 l17,22:27,27:23,37 l25,14:29,20:34,20",
        props = "o11,36,8 o37,36,8 b11,36:18,26:32,25 b18,26:23,37:32,25 b33,20:37,36 b14,24:20,24",
    ),
    ELLIPTICAL(
        "h22,7 l22,11:22,25 l22,25:27,33:28,41 l22,25:20,34:13,39 l22,13:28,19:33,17 l22,13:19,20:25,22",
        props = "b8,41:34,43 b33,12:38,43 o38,40,5",
    ),
    SWIMMING(
        "h35,23 l30,25:16,27:5,28 l30,25:33,15:42,19",
        props = "b3,34:9,31:15,34:21,31:27,34:33,31:39,34:45,31 b3,41:9,38:15,41:21,38:27,41:33,38:39,41:45,38",
    ),
    JUMP_ROPE(
        "h24,10 l24,14:24,27 l24,27:21,34:22,40 l24,27:27,34:26,40 l24,16:17,21:11,22 l24,16:31,21:37,22 " +
            "b11,22:6,14:12,5:24,2:36,5:42,14:37,22",
        props = "b14,45:34,45",
    ),
    STAIRS(
        "h23,6 l22,10:20,23 l20,23:29,25:28,33 l20,23:18,32:14,41 l22,12:27,17:31,16 l22,12:17,17:18,22",
        props = "b5,43:19,43:19,35:33,35:33,27:45,27",
    ),
    PLANK("h39,27 l35,30:22,34:7,43 l34,31:33,43:41,43", props = GROUND),
    YOGA(
        "h24,14 l24,18:24,30 l24,30:24,44 l24,30:34,34:25,37 l24,19:18,12:24,4 l24,19:30,12:24,4",
        props = "b14,45:34,45",
    ),
    PILATES("h12,22 l14,26:21,40 l21,40:31,31:41,23 l15,29:23,30:31,29", props = GROUND),
    STRETCHING("h29,29 l24,30:16,32:11,41 l11,41:27,41:42,41 l24,32:32,36:40,38", props = GROUND),
    JUMPING_JACK(
        "h24,10 l24,14:24,27 l24,27:15,42 l24,27:33,42 l24,15:14,10:9,3 l24,15:34,10:39,3",
        "l24,27:23,43 l24,27:25,43 l24,15:18,21:17,28 l24,15:30,21:31,28",
        "b10,45:38,45",
    ),
    FOOTBALL("h18,8 l19,12:20,26 l20,26:17,35:15,44 l20,26:28,32:34,37 l19,14:12,18:8,14 l19,14:26,18:31,16 o41,39,4"),
    BASKETBALL(
        "h18,16 l18,20:18,31 l18,31:21,38:19,45 l18,31:15,38:12,44 l18,21:25,18:25,10 l18,21:21,16:22,10 o24,5,4",
        props = "b45,4:45,16 b35,14:45,14 b36,14:38,21:43,21:45,14",
    ),
    VOLLEYBALL(
        "h17,14 l18,18:17,30 l17,30:22,37:19,45 l17,30:14,38:10,43 l18,20:25,18:28,11 l18,20:12,24:16,28 o31,6,4",
        props = "b40,14:40,45 b40,14:46,14 b40,20:46,20 b40,26:46,26",
    ),
    TENNIS("h20,9 l20,13:20,27 l20,27:26,35:27,44 l20,27:15,35:12,44 l20,15:27,18:32,14 l20,15:14,20:10,18 b32,14:35,11 o38,8,4 o44,21,1"),
    BOXING("h21,9 l20,13:18,27 l18,27:25,34:26,44 l18,27:13,35:10,44 l20,15:28,15:36,14 l20,15:25,21:27,15 d38,14 d28,13"),
    DANCING("h24,9 l24,13:22,27 l22,27:23,36:22,44 l22,27:31,31:28,39 l24,15:16,12:12,4 l24,15:33,17:39,11"),
    CLIMBING(
        "h20,14 l19,18:17,30 l17,30:26,29:29,36 l17,30:20,38:28,43 l19,19:26,16:30,8 l19,19:26,22:30,20",
        props = "b34,2:31,9:34,17:30,25:33,34:29,45 b34,2:44,2",
    ),
    SKIING(
        "h26,12 l23,16:16,27 l16,27:26,30:21,39 l23,18:28,23:34,21 b34,20:26,35",
        props = "b6,35:36,44:41,42",
    ),
    DUMBBELL("b16,24:32,24 b10,18:10,30 b14,15:14,33 b34,15:34,33 b38,18:38,30"),
    STOPWATCH("o24,27,15 b24,27:24,18 b24,27:30,30 b20,6:28,6 b24,6:24,12"),
}

/** The drawing for an exercise, or a plain symbol for one the user made up. */
internal fun figureOf(name: String, kind: ExerciseKind): ExerciseFigure = Figures[exerciseKey(name)] ?: when (kind) {
    ExerciseKind.STRENGTH -> ExerciseFigure.DUMBBELL
    ExerciseKind.ENDURANCE -> ExerciseFigure.STOPWATCH
}

private val Figures: Map<String, ExerciseFigure> = mapOf(
    "Bench press" to ExerciseFigure.BENCH_PRESS,
    "Incline bench press" to ExerciseFigure.INCLINE_PRESS,
    "Decline bench press" to ExerciseFigure.DECLINE_PRESS,
    "Dumbbell press" to ExerciseFigure.DUMBBELL_PRESS,
    "Incline dumbbell press" to ExerciseFigure.INCLINE_DUMBBELL_PRESS,
    "Dumbbell fly" to ExerciseFigure.LYING_FLY,
    "Cable crossover" to ExerciseFigure.STANDING_FLY,
    "Chest press" to ExerciseFigure.CHEST_PRESS,
    "Pec deck" to ExerciseFigure.SEATED_FLY,
    "Şınav" to ExerciseFigure.PUSH_UP,
    "Dips" to ExerciseFigure.DIPS,
    "Deadlift" to ExerciseFigure.DEADLIFT,
    "Barfiks" to ExerciseFigure.PULL_UP,
    "Lat pulldown" to ExerciseFigure.PULLDOWN,
    "Barbell row" to ExerciseFigure.BENT_ROW,
    "Dumbbell row" to ExerciseFigure.DUMBBELL_ROW,
    "Seated cable row" to ExerciseFigure.SEATED_ROW,
    "T-bar row" to ExerciseFigure.BENT_ROW,
    "Face pull" to ExerciseFigure.FACE_PULL,
    "Hyperextension" to ExerciseFigure.BACK_EXTENSION,
    "Squat" to ExerciseFigure.SQUAT,
    "Front squat" to ExerciseFigure.FRONT_SQUAT,
    "Leg press" to ExerciseFigure.LEG_PRESS,
    "Lunge" to ExerciseFigure.LUNGE,
    "Bulgarian split squat" to ExerciseFigure.SPLIT_SQUAT,
    "Romanian deadlift" to ExerciseFigure.ROMANIAN_DEADLIFT,
    "Leg extension" to ExerciseFigure.LEG_EXTENSION,
    "Leg curl" to ExerciseFigure.LEG_CURL,
    "Hip thrust" to ExerciseFigure.HIP_THRUST,
    "Hack squat" to ExerciseFigure.HACK_SQUAT,
    "Calf raise" to ExerciseFigure.CALF_RAISE,
    "Hip abduction" to ExerciseFigure.HIP_ABDUCTION,
    "Hip adduction" to ExerciseFigure.HIP_ADDUCTION,
    "Overhead press" to ExerciseFigure.OVERHEAD_PRESS,
    "Dumbbell shoulder press" to ExerciseFigure.DUMBBELL_OVERHEAD_PRESS,
    "Arnold press" to ExerciseFigure.DUMBBELL_OVERHEAD_PRESS,
    "Lateral raise" to ExerciseFigure.LATERAL_RAISE,
    "Front raise" to ExerciseFigure.FRONT_RAISE,
    "Rear delt fly" to ExerciseFigure.REAR_FLY,
    "Upright row" to ExerciseFigure.UPRIGHT_ROW,
    "Shrug" to ExerciseFigure.SHRUG,
    "Barbell curl" to ExerciseFigure.BARBELL_CURL,
    "Dumbbell curl" to ExerciseFigure.DUMBBELL_CURL,
    "Hammer curl" to ExerciseFigure.DUMBBELL_CURL,
    "Preacher curl" to ExerciseFigure.PREACHER_CURL,
    "Cable curl" to ExerciseFigure.CABLE_CURL,
    "Triceps pushdown" to ExerciseFigure.PUSHDOWN,
    "Skull crusher" to ExerciseFigure.SKULL_CRUSHER,
    "Overhead triceps extension" to ExerciseFigure.OVERHEAD_EXTENSION,
    "Close-grip bench press" to ExerciseFigure.BENCH_PRESS,
    "Mekik" to ExerciseFigure.SIT_UP,
    "Crunch" to ExerciseFigure.CRUNCH,
    "Leg raise" to ExerciseFigure.LEG_RAISE,
    "Russian twist" to ExerciseFigure.RUSSIAN_TWIST,
    "Cable crunch" to ExerciseFigure.CABLE_CRUNCH,
    "Ab wheel" to ExerciseFigure.AB_WHEEL,
    "Koşu" to ExerciseFigure.RUNNING,
    "Yürüyüş" to ExerciseFigure.WALKING,
    "Koşu bandı" to ExerciseFigure.TREADMILL,
    "Bisiklet" to ExerciseFigure.CYCLING,
    "Yüzme" to ExerciseFigure.SWIMMING,
    "Eliptik bisiklet" to ExerciseFigure.ELLIPTICAL,
    "Kürek" to ExerciseFigure.ROWING,
    "İp atlama" to ExerciseFigure.JUMP_ROPE,
    "Merdiven" to ExerciseFigure.STAIRS,
    "Plank" to ExerciseFigure.PLANK,
    "Yoga" to ExerciseFigure.YOGA,
    "Pilates" to ExerciseFigure.PILATES,
    "Esneme" to ExerciseFigure.STRETCHING,
    "HIIT" to ExerciseFigure.JUMPING_JACK,
    "Futbol" to ExerciseFigure.FOOTBALL,
    "Basketbol" to ExerciseFigure.BASKETBALL,
    "Voleybol" to ExerciseFigure.VOLLEYBALL,
    "Tenis" to ExerciseFigure.TENNIS,
    "Masa tenisi" to ExerciseFigure.TENNIS,
    "Boks" to ExerciseFigure.BOXING,
    "Dans" to ExerciseFigure.DANCING,
    "Doğa yürüyüşü" to ExerciseFigure.HIKING,
    "Tırmanış" to ExerciseFigure.CLIMBING,
    "Kayak" to ExerciseFigure.SKIING,
).mapKeys { (name, _) -> exerciseKey(name) }
