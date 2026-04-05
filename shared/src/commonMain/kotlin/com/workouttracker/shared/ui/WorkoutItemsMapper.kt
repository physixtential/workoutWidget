package com.workouttracker.shared.ui

import com.workouttracker.shared.WORKOUT_TYPES
import com.workouttracker.shared.data.WorkoutLog
import com.workouttracker.shared.domain.WorkoutRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

fun Flow<List<WorkoutLog>>.toWorkoutItems(): Flow<List<WorkoutItem>> {
    return map { logs ->
        val logMap = logs.groupBy { it.workoutType }.mapValues { it.value.first() }
        WORKOUT_TYPES.map { type -> WorkoutItem(name = type, lastLog = logMap[type]) }
    }
}
