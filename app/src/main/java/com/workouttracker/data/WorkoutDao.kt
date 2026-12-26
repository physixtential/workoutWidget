package com.workouttracker.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface WorkoutDao {

    @Insert
    suspend fun insert(log: WorkoutLog): Long

    @Insert
    suspend fun insertAll(logs: List<WorkoutLog>)

    @Query("SELECT * FROM workout_log ORDER BY loggedAt DESC, id DESC")
    fun observeAllLogs(): Flow<List<WorkoutLog>>

    @Query("SELECT * FROM workout_log ORDER BY loggedAt DESC, id DESC")
    suspend fun allLogs(): List<WorkoutLog>

    @Query("DELETE FROM workout_log WHERE id = :id")
    suspend fun delete(id: Long)
}
