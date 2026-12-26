package com.workouttracker.ui

import android.app.AlarmManager
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.workouttracker.shared.ui.theme.WorkoutTrackerTheme
import com.workouttracker.shared.data.createWorkoutDatabase
import com.workouttracker.shared.domain.WorkoutRepository
import com.workouttracker.shared.ui.MainViewModel

class MainActivity : ComponentActivity() {
    
    private val repository: WorkoutRepository by lazy {
        WorkoutRepository(createWorkoutDatabase().workoutQueries())
    }
    
    private val mainViewModel: MainViewModel by lazy {
        MainViewModel(repository)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            WorkoutTrackerTheme {
                com.workouttracker.shared.ui.MainScreen(mainViewModel)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val am = getSystemService(AlarmManager::class.java)
            if (!am.canScheduleExactAlarms()) {
                startActivity(
                    Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                        data = Uri.parse("package:$packageName")
                    }
                )
            }
        }
    }
}
