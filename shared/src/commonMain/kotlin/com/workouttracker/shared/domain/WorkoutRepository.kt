package com.workouttracker.shared.domain

import com.workouttracker.shared.data.WorkoutQueries
import com.workouttracker.shared.data.WorkoutLog
import kotlinx.coroutines.flow.Flow

class WorkoutRepository(private val queries: WorkoutQueries) {

    fun observeAllLogs(): Flow<List<WorkoutLog>> = queries.observeAllLogs()

    suspend fun insert(workoutType: String, loggedAt: Long) {
        queries.insert(WorkoutLog(workoutType = workoutType, loggedAt = loggedAt))
    }

    suspend fun getLastLog(type: String): WorkoutLog? = queries.getLastLog(type)

    suspend fun deleteLastEntry(type: String) {
        queries.deleteLastEntry(type)
    }
}
