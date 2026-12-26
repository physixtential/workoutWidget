package com.workouttracker.widget

import android.content.Context
import androidx.glance.GlanceId
import androidx.glance.action.ActionParameters
import androidx.glance.appwidget.action.ActionCallback
import com.workouttracker.data.Store

/** Does what the tapped cell said it would: log the workout, or take back the log it was showing. */
class LogWorkoutAction : ActionCallback {

    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val store = Store(context)
        val undo = parameters[undoKey]
        if (undo != null) store.delete(undo) else parameters[workoutTypeKey]?.let { store.log(it) }
    }

    companion object {
        val workoutTypeKey = ActionParameters.Key<String>("workoutType")
        val undoKey = ActionParameters.Key<Long>("undo")
    }
}
