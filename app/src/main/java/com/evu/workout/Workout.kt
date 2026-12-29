package com.evu.workout

// pair: exercises with the same letter are done as a superset
data class Exercise(val name: String, val sets: Int, val reps: String, val rest: Int, val pair: String)

val workoutDays = listOf(
    listOf(
        Exercise("Dumbbell floor press", 4, "6-12", 75, "A"),
        Exercise("Dumbbell gorilla row", 4, "8-12 each", 75, "A"),
        Exercise("Lateral raise", 3, "10-20", 60, "B"),
        Exercise("Overhead triceps extension", 3, "10-15 each", 60, "B"),
        Exercise("Push-ups", 3, "to failure", 60, "C"),
        Exercise("Rear delt fly", 3, "12-20", 60, "C")
    ),
    listOf(
        Exercise("Standing barbell overhead press", 3, "6-10", 90, "A"),
        Exercise("Barbell bent-over row", 3, "6-12", 90, "A"),
        Exercise("Barbell curl", 3, "8-12", 60, "B"),
        Exercise("Close-grip push-ups", 3, "to failure", 60, "B"),
        Exercise("Lateral raise", 3, "10-20", 60, "C"),
        Exercise("Rear delt fly", 3, "12-20", 60, "C")
    ),
    listOf(
        Exercise("Barbell floor press (keep 1 rep left)", 3, "6-12", 90, "A"),
        Exercise("Underhand barbell row", 3, "8-12", 90, "A"),
        Exercise("Lateral raise", 3, "10-20", 60, "B"),
        Exercise("Overhead triceps extension", 3, "10-15 each", 60, "B"),
        Exercise("One-arm dumbbell row", 3, "8-12 each", 60, "C"),
        Exercise("Hammer curl", 3, "10-15", 60, "C")
    )
)

// 5-minute warm-up for each session: step to amount
private val general = listOf(
    "Jog in place" to "1 min",
    "Arm circles" to "30 sec",
    "Shoulder rotations" to "30 sec"
)

val warmups = listOf(
    general + listOf("Push-ups" to "10 easy reps", "Dumbbell floor press" to "1-2 light sets of 10"),
    general + listOf("Bodyweight good mornings" to "10 reps", "Barbell bent-over row" to "1-2 light sets of 10"),
    general + listOf("Push-ups" to "8 easy reps", "Barbell floor press" to "1-2 light sets of 10")
)