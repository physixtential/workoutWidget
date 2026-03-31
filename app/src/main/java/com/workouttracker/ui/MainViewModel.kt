package com.workouttracker.ui

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.workouttracker.WORKOUT_TYPES
import com.workouttracker.data.WorkoutDao
import com.workouttracker.data.WorkoutDatabase
import com.workouttracker.data.WorkoutLog
import androidx.glance.appwidget.updateAll
import com.workouttracker.widget.WorkoutWidget
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class WorkoutItem(
    val name: String,
    val lastLog: WorkoutLog?
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val dao: WorkoutDao = WorkoutDatabase.getInstance(application).workoutDao()
    private val context: Context get() = getApplication()

    val workouts: StateFlow<List<WorkoutItem>> = dao.observeAllLogs()
        .map { logs ->
            // logs are newest-first; groupBy preserves order so first() is most recent
            val logMap = logs.groupBy { it.workoutType }.mapValues { it.value.first() }
            WORKOUT_TYPES.map { type -> WorkoutItem(name = type, lastLog = logMap[type]) }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = WORKOUT_TYPES.map { WorkoutItem(it, null) }
        )

    fun undoLast(workoutType: String, onComplete: () -> Unit = {}) {
        viewModelScope.launch(Dispatchers.IO) {
            dao.deleteLastEntry(workoutType)
            WorkoutWidget().updateAll(context)
            kotlinx.coroutines.withContext(Dispatchers.Main) {
                onComplete()
            }
        }
    }
}
