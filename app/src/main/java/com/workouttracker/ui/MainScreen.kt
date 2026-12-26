package com.workouttracker.ui

import android.text.format.DateFormat
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.workouttracker.WORKOUT_TYPES
import com.workouttracker.core.Entry
import com.workouttracker.core.Rest
import com.workouttracker.core.TimeUtils
import com.workouttracker.core.Weeks
import com.workouttracker.core.nextUp
import com.workouttracker.core.restOf
import com.workouttracker.core.restShare
import com.workouttracker.core.usualGapDays
import com.workouttracker.core.weeksOf
import com.workouttracker.data.WorkoutLog
import com.workouttracker.data.entry
import com.workouttracker.data.newest
import com.workouttracker.widget.WorkoutWidgetReceiver
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.temporal.WeekFields
import java.util.Locale

@Composable
fun MainScreen(model: MainViewModel = viewModel()) {
    val logs by model.logs.collectAsStateWithLifecycle()
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LifecycleResumeEffect(Unit) { now = System.currentTimeMillis(); onPauseOrDispose { } }
    LaunchedEffect(Unit) { while (true) { delay(TimeUtils.MINUTE / 2); now = System.currentTimeMillis() } }

    val context = LocalContext.current
    val snack = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    fun say(text: String) { scope.launch { snack.currentSnackbarData?.dismiss(); snack.showSnackbar(text) } }
    fun offer(text: String, undo: () -> Unit) {
        scope.launch {
            snack.currentSnackbarData?.dismiss()
            if (snack.showSnackbar(text, "Undo", duration = SnackbarDuration.Long) == SnackbarResult.ActionPerformed) undo()
        }
    }

    val save = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { it?.let { file -> model.save(file, ::say) } }
    val load = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { it?.let { file -> model.load(file, ::say) } }

    WorkoutScreen(
        logs = logs ?: return,
        now = now,
        snack = snack,
        onLog = { type, at -> model.log(type, at) { log -> now = System.currentTimeMillis(); offer("$type logged") { model.delete(log) } } },
        onDelete = { log -> model.delete(log); offer("${log.workoutType} deleted") { model.restore(log) } },
        onSave = { save.launch("workouts.csv") },
        onLoad = { load.launch(arrayOf("text/*", "application/octet-stream", "application/vnd.ms-excel")) },
        onWidget = { scope.launch { if (!GlanceAppWidgetManager(context).requestPinGlanceAppWidget(WorkoutWidgetReceiver::class.java)) say("Your home screen does not take widgets this way. Hold a free spot on it and pick Widgets.") } }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkoutScreen(
    logs: List<WorkoutLog>,
    now: Long,
    snack: SnackbarHostState = remember { SnackbarHostState() },
    onLog: (String, Long) -> Unit = { _, _ -> },
    onDelete: (WorkoutLog) -> Unit = {},
    onSave: () -> Unit = {},
    onLoad: () -> Unit = {},
    onWidget: () -> Unit = {}
) {
    val zone = remember { ZoneId.systemDefault() }
    val entries = remember(logs) { logs.map { it.entry() } }
    val last = remember(logs) { logs.newest() }
    val weeks = remember(entries, now / TimeUtils.HOUR) { weeksOf(entries, now, zone, WeekFields.of(Locale.getDefault()).firstDayOfWeek) }
    var earlier by rememberSaveable { mutableStateOf<String?>(null) }
    var menu by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Workouts") },
                actions = {
                    Box {
                        IconButton(onClick = { menu = true }) { Icon(Icons.Default.MoreVert, "More") }
                        DropdownMenu(menu, onDismissRequest = { menu = false }) {
                            DropdownMenuItem(text = { Text("Put the widget on the home screen") }, onClick = { menu = false; onWidget() })
                            DropdownMenuItem(text = { Text("Save a copy") }, onClick = { menu = false; onSave() })
                            DropdownMenuItem(text = { Text("Load a copy") }, onClick = { menu = false; onLoad() })
                        }
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snack) }
    ) { inside ->
        LazyColumn(contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = inside.calculateTopPadding(), bottom = inside.calculateBottomPadding() + 24.dp)) {
            item { Next(last, now) }
            if (logs.isEmpty()) item { FilledTonalButton(onClick = onWidget, modifier = Modifier.padding(bottom = 12.dp)) { Text("Put the widget on the home screen") } }
            items(WORKOUT_TYPES, key = { it }) { type ->
                WorkoutRow(type, last[type]?.loggedAt, now, usual = remember(entries) { usualGapDays(type, entries) }, onLog = { onLog(type, System.currentTimeMillis()) }, onEarlier = { earlier = type })
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            }
            item { Heading("Last eight weeks"); WeekTable(weeks) }
            if (logs.isNotEmpty()) item { Heading("Everything logged") }
            items(logs, key = { "log ${it.id}" }) { log -> LogRow(log, now, zone, onDelete = { onDelete(log) }) }
        }
    }
    earlier?.let { type -> EarlierDialog(type, now, zone, onDone = { at -> earlier = null; if (at != null) onLog(type, at) }) }
}

@Composable
private fun Next(last: Map<String, WorkoutLog>, now: Long) {
    val next = nextUp(last.mapValues { it.value.loggedAt }, now)
    val (head, more) = when {
        last.isEmpty() -> "Nothing logged yet" to "Tap Log when you finish a workout. The widget does the same from your home screen."
        next == null -> "Rest day" to "Everything was trained within the last two days."
        last[next] == null -> next to "You have not done this one yet."
        else -> next to "Rested, and has waited longest: ${TimeUtils.formatApp(last[next]!!.loggedAt, now)}."
    }
    Column(Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 20.dp)) {
        if (next != null) Text("Next", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(head, style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.SemiBold)
        Text(more, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun WorkoutRow(type: String, loggedAt: Long?, now: Long, usual: Double?, onLog: () -> Unit, onEarlier: () -> Unit) {
    val rest = restOf(type, loggedAt, now)
    val state = when (rest) {
        Rest.NEVER -> ""
        Rest.JUST_LOGGED, Rest.RESTING -> "resting"
        Rest.READY -> "rested"
        Rest.OVERDUE -> "overdue"
    }
    Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(type, style = MaterialTheme.typography.titleMedium)
            Text(
                listOf(TimeUtils.formatApp(loggedAt, now), state).filter { it.isNotEmpty() }.joinToString(", "),
                style = MaterialTheme.typography.bodyMedium,
                color = if (rest == Rest.OVERDUE) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (usual != null) Text(usualText(usual), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (loggedAt != null && (rest == Rest.RESTING || rest == Rest.JUST_LOGGED)) {
                Spacer(Modifier.height(6.dp))
                LinearProgressIndicator(progress = { restShare(type, loggedAt, now) }, modifier = Modifier.width(120.dp).clearAndSetSemantics { }, drawStopIndicator = {})
            }
        }
        TextButton(onClick = onEarlier) { Text("Earlier") }
        FilledTonalButton(onClick = onLog) { Text("Log") }
    }
}

private fun usualText(days: Double): String {
    val tenths = Math.round(days * 10)
    return if (tenths == 10L) "Usually every day" else "Usually every ${if (tenths % 10 == 0L) "${tenths / 10}" else String.format(Locale.getDefault(), "%.1f", days)} days"
}

@Composable
private fun Heading(text: String) = Text(text, style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(top = 28.dp, bottom = 12.dp))

/** One row a workout, one column a week, newest on the right. */
@Composable
private fun WeekTable(weeks: Weeks) {
    val empty = MaterialTheme.colorScheme.surfaceVariant
    val full = MaterialTheme.colorScheme.primary
    val names = Modifier.width(84.dp)
    val day = DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(Locale.getDefault(), "dMMM"), Locale.getDefault())
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        for ((type, counts) in weeks.counts) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.clearAndSetSemantics { contentDescription = "$type, " + counts.indices.joinToString { "week of ${day.format(weeks.starts[it])}: ${counts[it]}" } }
            ) {
                Text(type, names, style = MaterialTheme.typography.bodyMedium)
                for (n in counts) {
                    val color = if (n == 0) empty else full
                    Box(Modifier.weight(1f).padding(horizontal = 2.dp).height(30.dp).clip(RoundedCornerShape(6.dp)).background(color), contentAlignment = Alignment.Center) {
                        if (n > 0) Text("$n", color = MaterialTheme.colorScheme.onPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                    }
                }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Week of", names, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(day.format(weeks.starts.first()), Modifier.weight(1f), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(day.format(weeks.starts.last()), Modifier.weight(1f), textAlign = TextAlign.End, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        val now = weeks.total(weeks.starts.lastIndex)
        val streak = weeks.streak
        Text(
            "$now this week" + if (streak > 1) ". $streak weeks in a row." else ".",
            style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(top = 8.dp)
        )
    }
}

@Composable
private fun LogRow(log: WorkoutLog, now: Long, zone: ZoneId, onDelete: () -> Unit) {
    val time = Instant.ofEpochMilli(log.loggedAt).atZone(zone)
    val text = remember(log, now / TimeUtils.DAY) { DateTimeFormatter.ofPattern("EEE", Locale.getDefault()).format(time) + " " + DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT).format(time) }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(log.workoutType, Modifier.width(100.dp), style = MaterialTheme.typography.bodyLarge)
        Text(text, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        IconButton(onClick = onDelete) { Icon(Icons.Default.Delete, "Delete ${log.workoutType}, $text", tint = MaterialTheme.colorScheme.onSurfaceVariant) }
    }
}
