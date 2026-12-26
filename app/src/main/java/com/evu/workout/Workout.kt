package com.evu.workout

data class Exercise(val name: String, val sets: Int, val reps: String, val rest: Int)

val workoutDays = listOf(
    listOf(
        Exercise("Dumbbell floor press", 4, "6-12", 120),
        Exercise("Standing barbell overhead press", 3, "6-10", 120),
        Exercise("Push-ups", 3, "to failure", 90),
        Exercise("Lateral raise", 3, "12-20", 60),
        Exercise("Overhead triceps extension", 3, "10-15", 60)
    ),
    listOf(
        Exercise("Barbell bent-over row", 4, "6-12", 120),
        Exercise("One-arm dumbbell row", 3, "8-12 each", 60),
        Exercise("Dumbbell pullover (floor)", 3, "10-15", 90),
        Exercise("Rear delt fly", 3, "12-20", 60),
        Exercise("Barbell curl", 3, "8-12", 90)
    ),
    listOf(
        Exercise("Barbell floor press (keep 1 rep left)", 3, "6-12", 120),
        Exercise("Underhand barbell row", 3, "8-12", 120),
        Exercise("Seated dumbbell shoulder press", 3, "8-12", 90),
        Exercise("Hammer curl", 3, "10-15", 60),
        Exercise("Close-grip push-ups", 3, "to failure", 60),
        Exercise("Lateral raise", 2, "12-20", 60)
    )
)