package com.workouttracker.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.workouttracker.util.TimeUtils

@Composable
fun MainScreen(viewModel: MainViewModel = viewModel()) {
    val workouts by viewModel.workouts.collectAsState()
    val now = System.currentTimeMillis()

    Scaffold(
        topBar = { TopAppBar(title = { Text("Workout Tracker") }) }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(vertical = 8.dp)
        ) {
            items(workouts) { item ->
                WorkoutRow(
                    name = item.name,
                    lastDone = TimeUtils.formatApp(item.lastLog?.loggedAt, now),
                    canUndo = item.lastLog != null,
                    onUndo = { viewModel.undoLast(item.name) }
                )
            }
        }
    }
}

@Composable
private fun WorkoutRow(
    name: String,
    lastDone: String,
    canUndo: Boolean,
    onUndo: () -> Unit
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(name, style = MaterialTheme.typography.titleMedium)
                Text(lastDone, style = MaterialTheme.typography.bodySmall)
            }
            if (canUndo) {
                IconButton(onClick = onUndo) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Undo last $name log"
                    )
                }
            }
        }
    }
}
