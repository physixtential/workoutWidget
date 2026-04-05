package com.workouttracker.shared.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.workouttracker.shared.WORKOUT_TYPES
import com.workouttracker.shared.data.WorkoutLog
import com.workouttracker.shared.domain.WorkoutRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MainViewModel(private val repository: WorkoutRepository) : ViewModel() {

    val workouts: StateFlow<List<WorkoutItem>> = repository.observeAllLogs()
        .toWorkoutItems()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = WORKOUT_TYPES.map { WorkoutItem(it, null) }
        )

    fun undoLast(workoutType: String, onComplete: () -> Unit = {}) {
        viewModelScope.launch {
            repository.deleteLastEntry(workoutType)
            onComplete()
        }
    }
}
