package com.workouttracker.shared.data

data class WorkoutLog(
    val id: Long = 0,
    val workoutType: String,
    val loggedAt: Long
)
