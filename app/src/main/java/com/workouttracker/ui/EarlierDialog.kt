package com.workouttracker.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimeInput
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset

/** For a workout that was not logged when it was done: first the day, then the time. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EarlierDialog(type: String, now: Long, zone: ZoneId, onDone: (Long?) -> Unit) {
    val today = Instant.ofEpochMilli(now).atZone(zone)
    val last = today.toLocalDate().atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()          // the picker thinks in UTC days
    val day = rememberDatePickerState(
        initialSelectedDateMillis = last,
        selectableDates = object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long) = utcTimeMillis <= last
            override fun isSelectableYear(year: Int) = year <= today.year
        }
    )
    val time = rememberTimePickerState(today.hour, today.minute)
    var dayChosen by rememberSaveable { mutableStateOf(false) }
    if (!dayChosen) {
        DatePickerDialog(
            onDismissRequest = { onDone(null) },
            confirmButton = { TextButton(onClick = { dayChosen = true }, enabled = day.selectedDateMillis != null) { Text("Next") } },
            dismissButton = { TextButton(onClick = { onDone(null) }) { Text("Cancel") } }
        ) { DatePicker(day, title = { Text("When did you do $type?", Modifier.padding(start = 24.dp, top = 16.dp)) }) }
    } else {
        val at = Instant.ofEpochMilli(day.selectedDateMillis!!).atOffset(ZoneOffset.UTC).toLocalDate().atTime(LocalTime.of(time.hour, time.minute)).atZone(zone).toInstant().toEpochMilli()
        AlertDialog(
            onDismissRequest = { onDone(null) },
            title = { Text("At what time?") },
            text = { Column { TimeInput(time); if (at > now) Text("That is still to come.") } },
            confirmButton = { TextButton(onClick = { onDone(at) }, enabled = at <= now) { Text("Log $type") } },
            dismissButton = { TextButton(onClick = { dayChosen = false }) { Text("Back") } }
        )
    }
}
