package com.workouttracker.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.workouttracker.core.TimeUtils
import com.workouttracker.data.Store
import com.workouttracker.data.WorkoutLog
import com.workouttracker.data.newest
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Redraws the widget when a number on it is about to change, and not before. The alarm needs no permission, never wakes the phone, and may come up to
 * ten minutes late, which is why nothing on the widget is finer than an hour.
 */
class Refresh : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val done = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                WorkoutWidget.redraw(context)
                plan(context, Store(context).all())
            } finally {
                done.finish()
            }
        }
    }

    companion object {
        fun next(logs: List<WorkoutLog>, now: Long): Long? = logs.newest().values.minOfOrNull { TimeUtils.nextChange(it.loggedAt, now) }

        fun plan(context: Context, logs: List<WorkoutLog>, now: Long = System.currentTimeMillis()) {
            val alarms = context.getSystemService(AlarmManager::class.java)
            val intent = PendingIntent.getBroadcast(
                context, 1, Intent(context, Refresh::class.java), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val at = next(logs, now)
            if (at == null) alarms.cancel(intent) else alarms.setWindow(AlarmManager.RTC, at, UNHURRIED, intent)
        }

        private const val UNHURRIED = 10 * TimeUtils.MINUTE
    }
}
