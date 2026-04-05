package com.workouttracker.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.workouttracker.util.TimeUtils
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(viewModel: MainViewModel = viewModel()) {
    val workouts by viewModel.workouts.collectAsState()
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var undoingTypes by remember { mutableStateOf(emptySet<String>()) }

    LaunchedEffect(Unit) {
        while (true) {
            delay(30 * 60 * 1000L)  // refresh display every 30 minutes
            now = System.currentTimeMillis()
        }
    }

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
            items(workouts, key = { it.name }) { item ->
                WorkoutRow(
                    name = item.name,
                    lastDone = TimeUtils.formatApp(item.lastLog?.loggedAt, now),
                    canUndo = item.lastLog != null && item.name !in undoingTypes,
                    onUndo = {
                        undoingTypes = undoingTypes + item.name
                        viewModel.undoLast(item.name) {
                            undoingTypes = undoingTypes - item.name
                        }
                    }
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
