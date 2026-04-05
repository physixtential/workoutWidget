package com.workouttracker.widget

import android.content.Context
import androidx.glance.GlanceId
import androidx.glance.action.ActionParameters
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.updateAll
import com.workouttracker.data.WorkoutDatabase
import com.workouttracker.data.WorkoutLog

class LogWorkoutAction : ActionCallback {

    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        val workoutType = parameters[workoutTypeKey] ?: return
        val loggedAt = System.currentTimeMillis()
        WorkoutDatabase.getInstance(context).workoutDao().insert(
            WorkoutLog(workoutType = workoutType, loggedAt = loggedAt)
        )
        WorkoutWidget().updateAll(context)
        WorkoutWidgetReceiver.scheduleNextUpdate(context, loggedAt)
    }

    companion object {
        val workoutTypeKey = ActionParameters.Key<String>("workoutType")
    }
}
