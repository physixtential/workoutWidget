package com.workouttracker.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface WorkoutDao {

    @Insert
    suspend fun insert(log: WorkoutLog)

    // Returns all logs newest-first; used by the ViewModel to derive last-per-type
    @Query("SELECT * FROM workout_log ORDER BY loggedAt DESC")
    fun observeAllLogs(): Flow<List<WorkoutLog>>

    // Used by the widget (suspend, not Flow — widget queries on each update)
    @Query("SELECT * FROM workout_log WHERE workoutType = :type ORDER BY loggedAt DESC LIMIT 1")
    suspend fun getLastLog(type: String): WorkoutLog?

    // Undo: deletes the single most recent entry for this workout type
    @Query("""
        DELETE FROM workout_log
        WHERE id = (
            SELECT id FROM workout_log
            WHERE workoutType = :type
            ORDER BY loggedAt DESC
            LIMIT 1
        )
    """)
    suspend fun deleteLastEntry(type: String)
}
