package com.workouttracker.shared.data

import kotlinx.coroutines.flow.Flow

interface WorkoutDatabase {
    fun workoutQueries(): WorkoutQueries
}

interface WorkoutQueries {
    fun observeAllLogs(): Flow<List<WorkoutLog>>
    suspend fun insert(log: WorkoutLog)
    suspend fun getLastLog(type: String): WorkoutLog?
    suspend fun deleteLastEntry(type: String)
}
