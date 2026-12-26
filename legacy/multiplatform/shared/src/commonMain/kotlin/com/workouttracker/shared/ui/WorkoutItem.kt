package com.workouttracker.shared.ui

import com.workouttracker.shared.data.WorkoutLog

data class WorkoutItem(
    val name: String,
    val lastLog: WorkoutLog?
)
