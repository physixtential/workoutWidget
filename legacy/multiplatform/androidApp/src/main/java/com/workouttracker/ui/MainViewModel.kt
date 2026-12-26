package com.workouttracker.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.workouttracker.shared.domain.WorkoutRepository
import com.workouttracker.shared.ui.WorkoutItem
import com.workouttracker.shared.ui.toWorkoutItems
import androidx.glance.appwidget.updateAll
import com.workouttracker.widget.WorkoutWidget
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import android.content.Context

class MainViewModel(private val repository: WorkoutRepository) : ViewModel() {

    val workouts: StateFlow<List<WorkoutItem>> = repository.observeAllLogs()
        .toWorkoutItems()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = com.workouttracker.shared.WORKOUT_TYPES.map { WorkoutItem(it, null) }
        )

    fun undoLast(workoutType: String, context: Context, onComplete: () -> Unit = {}) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.deleteLastEntry(workoutType)
            WorkoutWidget().updateAll(context)
            kotlinx.coroutines.withContext(Dispatchers.Main) {
                onComplete()
            }
        }
    }
}
