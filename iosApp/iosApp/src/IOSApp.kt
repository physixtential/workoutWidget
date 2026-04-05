package com.workouttracker.ios

import androidx.compose.ui.window.ComposeUIViewController
import com.workouttracker.shared.data.createWorkoutDatabase
import com.workouttracker.shared.domain.WorkoutRepository
import com.workouttracker.shared.ui.MainScreen
import com.workouttracker.shared.ui.MainViewModel
import com.workouttracker.shared.ui.theme.WorkoutTrackerTheme

fun mainViewController(): ComposeUIViewController {
    val repository = WorkoutRepository(createWorkoutDatabase().workoutQueries())
    val viewModel = MainViewModel(repository)
    
    return ComposeUIViewController {
        WorkoutTrackerTheme {
            MainScreen(viewModel)
        }
    }
}
