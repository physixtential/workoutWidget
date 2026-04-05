package com.workouttracker.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.*
import androidx.glance.action.actionParametersOf
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.action.actionRunCallback
import android.content.Intent
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.layout.*
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.workouttracker.WORKOUT_TYPES
import com.workouttracker.data.WorkoutDatabase
import com.workouttracker.data.WorkoutLog
import com.workouttracker.ui.MainActivity
import com.workouttracker.util.TimeUtils

class WorkoutWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val dao = WorkoutDatabase.getInstance(context).workoutDao()
        val lastLogs: Map<String, WorkoutLog?> = WORKOUT_TYPES.associateWith { dao.getLastLog(it) }
        val now = System.currentTimeMillis()

        provideContent {
            GlanceTheme {
                WidgetContent(lastLogs, now)
            }
        }
    }
}

@Composable
private fun WidgetContent(lastLogs: Map<String, WorkoutLog?>, now: Long) {
    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(GlanceTheme.colors.background)
            .padding(4.dp)
    ) {
        Box(
            modifier = GlanceModifier
                .fillMaxWidth()
                .height(20.dp)
                .cornerRadius(6.dp)
                .background(GlanceTheme.colors.surface)
                .clickable(actionStartActivity(
                    Intent(LocalContext.current, MainActivity::class.java)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "WORKOUT TRACKER  ↗",
                style = TextStyle(
                    color = GlanceTheme.colors.onSurface,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold
                )
            )
        }
        Spacer(modifier = GlanceModifier.height(3.dp))
        Row(modifier = GlanceModifier.fillMaxWidth().defaultWeight()) {
            WORKOUT_TYPES.take(3).forEach { type ->
                WorkoutCell(type, lastLogs[type], now)
            }
        }
        Spacer(modifier = GlanceModifier.height(2.dp))
        Row(modifier = GlanceModifier.fillMaxWidth().defaultWeight()) {
            WORKOUT_TYPES.drop(3).forEach { type ->
                WorkoutCell(type, lastLogs[type], now)
            }
        }
    }
}

@Composable
private fun RowScope.WorkoutCell(type: String, lastLog: WorkoutLog?, now: Long) {
    val elapsed = TimeUtils.formatWidget(lastLog?.loggedAt, now)
    Box(
        modifier = GlanceModifier
            .defaultWeight()
            .fillMaxHeight()
            .padding(2.dp)
            .background(GlanceTheme.colors.primaryContainer)
            .cornerRadius(8.dp)
            .clickable(
                actionRunCallback<LogWorkoutAction>(
                    actionParametersOf(LogWorkoutAction.workoutTypeKey to type)
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = elapsed,
                style = TextStyle(
                    color = ColorProvider(Color(0xFF4FC3F7)),
                    fontSize = 18.sp
                )
            )
            Text(
                text = type.uppercase(),
                style = TextStyle(
                    color = GlanceTheme.colors.onPrimaryContainer,
                    fontSize = 9.sp
                )
            )
        }
    }
}
