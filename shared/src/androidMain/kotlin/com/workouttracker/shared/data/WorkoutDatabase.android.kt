package com.workouttracker.shared.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import java.util.concurrent.atomic.AtomicInteger

actual fun createWorkoutDatabase(): WorkoutDatabase {
    return AndroidWorkoutDatabase()
}

class AndroidWorkoutDatabase : WorkoutDatabase {
    private val counter = AtomicInteger(1)
    private val logs = mutableListOf<WorkoutLog>()

    override fun workoutQueries(): WorkoutQueries = AndroidWorkoutQueries()

    inner class AndroidWorkoutQueries : WorkoutQueries {
        override fun observeAllLogs(): Flow<List<WorkoutLog>> {
            return flowOf(logs.sortedByDescending { it.loggedAt })
        }

        override suspend fun insert(log: WorkoutLog) {
            val newLog = log.copy(id = counter.getAndIncrement().toLong())
            logs.add(newLog)
        }

        override suspend fun getLastLog(type: String): WorkoutLog? {
            return logs.filter { it.workoutType == type }
                .maxByOrNull { it.loggedAt }
        }

        override suspend fun deleteLastEntry(type: String) {
            val entry = logs.filter { it.workoutType == type }
                .maxByOrNull { it.loggedAt }
            if (entry != null) {
                logs.remove(entry)
            }
        }
    }
}
