package com.workouttracker

/** The list is fixed on purpose. Order is the order on the widget: first row, second row. */
val WORKOUT_TYPES = listOf("Chest", "Back", "Legs", "Arms", "Shoulders", "Cardio")

/** Hours until a workout counts as rested. The usual advice is at least two days for the same muscles. */
fun restHours(type: String): Int = if (type == "Cardio") 24 else 48

/** After this many days without it, a workout is shown as overdue. */
const val OVERDUE_DAYS = 7

/** For this long after a tap the widget offers to take it back instead of logging a second one. */
const val UNDO_MINUTES = 10L
