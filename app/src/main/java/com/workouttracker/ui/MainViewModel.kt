package com.workouttracker.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.workouttracker.data.Store
import com.workouttracker.data.WorkoutLog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val store = Store(application)

    /** Newest first, or null while the first read is under way. */
    val logs: StateFlow<List<WorkoutLog>?> = store.logs.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun log(type: String, at: Long, then: (WorkoutLog) -> Unit) = viewModelScope.launch { then(WorkoutLog(store.log(type, at), type, at)) }

    fun delete(log: WorkoutLog) = viewModelScope.launch { store.delete(log.id) }

    fun restore(log: WorkoutLog) = viewModelScope.launch { store.restore(log) }

    fun save(to: Uri, say: (String) -> Unit) = viewModelScope.launch {
        val text = store.backup()
        val done = runCatching {
            withContext(Dispatchers.IO) { getApplication<Application>().contentResolver.openOutputStream(to, "wt")!!.use { it.write(text.toByteArray()) } }
        }
        say(if (done.isSuccess) "Saved ${text.lines().count { it.isNotBlank() } - 1} workouts" else "Could not write that file")
    }

    fun load(from: Uri, say: (String) -> Unit) = viewModelScope.launch {
        val text = runCatching {
            withContext(Dispatchers.IO) { getApplication<Application>().contentResolver.openInputStream(from)!!.use { it.readBytes().decodeToString() } }
        }.getOrNull()
        if (text == null) return@launch say("Could not read that file")
        val read = store.load(text)
        say(
            buildList {
                add("${read.new.size} workouts added")
                if (read.already > 0) add("${read.already} were already here")
                if (read.unreadable > 0) add("${read.unreadable} lines not understood")
            }.joinToString(", ")
        )
    }
}
