package com.workouttracker.data

import android.content.Context
import com.workouttracker.core.Backup
import com.workouttracker.core.Entry
import com.workouttracker.widget.Refresh
import com.workouttracker.widget.WorkoutWidget
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.time.ZoneId

/** The only way to change what is saved: every change here also redraws the widget. */
class Store(context: Context) {
    private val context = context.applicationContext
    private val dao = WorkoutDatabase.getInstance(this.context).workoutDao()

    val logs: Flow<List<WorkoutLog>> = dao.observeAllLogs()

    suspend fun all(): List<WorkoutLog> = withContext(Dispatchers.IO) { dao.allLogs() }

    suspend fun log(type: String, at: Long = System.currentTimeMillis()): Long = change { dao.insert(WorkoutLog(workoutType = type, loggedAt = at)) }

    suspend fun delete(id: Long) = change { dao.delete(id) }

    /** Puts back an entry that was just deleted. */
    suspend fun restore(log: WorkoutLog) = change { dao.insert(log) }

    suspend fun backup(zone: ZoneId = ZoneId.systemDefault()): String = Backup.write(all().map { it.entry() }, zone)

    suspend fun load(text: String): Backup.Read {
        val read = Backup.read(text, all().map { it.entry() })
        if (read.new.isNotEmpty()) change { dao.insertAll(read.new.map { WorkoutLog(workoutType = it.type, loggedAt = it.loggedAt) }) }
        return read
    }

    private suspend fun <T> change(work: suspend () -> T): T = withContext(Dispatchers.IO) {
        work().also {
            WorkoutWidget.redraw(context)
            Refresh.plan(context, dao.allLogs())
        }
    }
}

fun WorkoutLog.entry() = Entry(workoutType, loggedAt)

/** The newest log of each workout. */
fun List<WorkoutLog>.newest(): Map<String, WorkoutLog> = groupBy { it.workoutType }.mapValues { (_, logs) -> logs.maxWith(compareBy({ it.loggedAt }, { it.id })) }
