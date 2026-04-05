package com.workouttracker.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.updateAll
import com.workouttracker.WORKOUT_TYPES
import com.workouttracker.data.WorkoutDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class WorkoutWidgetReceiver : GlanceAppWidgetReceiver() {

    override val glanceAppWidget: GlanceAppWidget = WorkoutWidget()

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == ACTION_UPDATE) {
            val pendingResult = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val dao = WorkoutDatabase.getInstance(context).workoutDao()
                    val mostRecent = WORKOUT_TYPES.mapNotNull { dao.getLastLog(it) }
                        .maxByOrNull { it.loggedAt }
                    WorkoutWidget().updateAll(context)
                    scheduleNextUpdate(context, mostRecent?.loggedAt)
                } finally {
                    pendingResult.finish()
                }
            }
        } else {
            super.onReceive(context, intent)
        }
    }

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        super.onUpdate(context, appWidgetManager, appWidgetIds)
        CoroutineScope(Dispatchers.IO).launch {
            val dao = WorkoutDatabase.getInstance(context).workoutDao()
            val mostRecent = WORKOUT_TYPES.mapNotNull { dao.getLastLog(it) }
                .maxByOrNull { it.loggedAt }
            scheduleNextUpdate(context, mostRecent?.loggedAt)
        }
    }

    companion object {
        const val ACTION_UPDATE = "com.workouttracker.widget.ACTION_UPDATE"

        fun scheduleNextUpdate(context: Context, mostRecentLoggedAt: Long?) {
            val am = context.getSystemService(AlarmManager::class.java)
            val now = System.currentTimeMillis()
            val pi = PendingIntent.getBroadcast(
                context, 1,
                Intent(ACTION_UPDATE).setClass(context, WorkoutWidgetReceiver::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            am.cancel(pi)

            val delayMs = when {
                mostRecentLoggedAt == null -> return  // no logs; rely on updatePeriodMillis
                now - mostRecentLoggedAt < 60_000L -> 1_000L
                now - mostRecentLoggedAt < 3_600_000L -> 60_000L
                else -> return  // older than 1h; rely on updatePeriodMillis (30 min)
            }

            val triggerAt = now + delayMs
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && am.canScheduleExactAlarms()) {
                am.setExact(AlarmManager.RTC_WAKEUP, triggerAt, pi)
            } else if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
                am.setExact(AlarmManager.RTC_WAKEUP, triggerAt, pi)
            } else {
                // Android 12+ without exact-alarm permission — inexact fallback
                am.setWindow(AlarmManager.RTC_WAKEUP, triggerAt, (delayMs / 5).coerceAtLeast(200L), pi)
            }
        }
    }
}
