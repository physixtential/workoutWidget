package com.workouttracker.shared.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.workouttracker.shared.util.TimeUtils
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(viewModel: MainViewModel) {
    val workouts by viewModel.workouts.collectAsState()
    var now by remember { mutableStateOf(System.currentTimeMillis()) }
    var undoingTypes by remember { mutableStateOf(emptySet<String>()) }

    androidx.compose.runtime.LaunchedEffect(Unit) {
        while (true) {
            delay(30 * 60 * 1000L)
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
                Text(name, style = androidx.compose.material3.MaterialTheme.typography.titleMedium)
                Text(lastDone, style = androidx.compose.material3.MaterialTheme.typography.bodySmall)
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
