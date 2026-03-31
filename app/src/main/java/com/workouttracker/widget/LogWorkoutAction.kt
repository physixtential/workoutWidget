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
        WorkoutDatabase.getInstance(context).workoutDao().insert(
            WorkoutLog(workoutType = workoutType, loggedAt = System.currentTimeMillis())
        )
        WorkoutWidget().updateAll(context)
    }

    companion object {
        val workoutTypeKey = ActionParameters.Key<String>("workoutType")
    }
}
