package com.workouttracker.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.LocalSize
import androidx.glance.action.actionParametersOf
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.LinearProgressIndicator
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.color.ColorProviders
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.RowScope
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxHeight
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.semantics.contentDescription
import androidx.glance.semantics.semantics
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.workouttracker.WORKOUT_TYPES
import com.workouttracker.core.Rest
import com.workouttracker.core.TimeUtils
import com.workouttracker.core.nextUp
import com.workouttracker.core.restOf
import com.workouttracker.core.restShare
import com.workouttracker.data.Store
import com.workouttracker.data.WorkoutLog
import com.workouttracker.data.newest
import com.workouttracker.ui.MainActivity
import kotlinx.coroutines.flow.MutableStateFlow

class WorkoutWidget : GlanceAppWidget() {

    override val sizeMode = SizeMode.Responsive(setOf(STRIP, SMALL, LOW, USUAL, LARGE))

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val store = Store(context)
        val first = store.all()
        clock.value = System.currentTimeMillis()
        // Glance keeps this running for the best part of a minute and does not start over for an update in that time. What can change is watched instead.
        provideContent {
            val logs by store.logs.collectAsState(first)
            val now by clock.collectAsState()
            GlanceTheme { WidgetContent(logs.newest(), now) }
        }
    }

    companion object {
        val STRIP = DpSize(250.dp, 40.dp)
        val SMALL = DpSize(110.dp, 110.dp)
        val LOW = DpSize(250.dp, 110.dp)
        val USUAL = DpSize(250.dp, 140.dp)
        val LARGE = DpSize(250.dp, 200.dp)

        private val clock = MutableStateFlow(0L)

        /** Draws every widget again with the time as it is now. */
        suspend fun redraw(context: Context) {
            clock.value = System.currentTimeMillis()
            WorkoutWidget().updateAll(context)
        }
    }
}

class WorkoutWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = WorkoutWidget()

    // The first widget, a restart of the phone and an update of the app all pass here: put the next redraw back in place.
    override fun onUpdate(context: Context, appWidgetManager: android.appwidget.AppWidgetManager, appWidgetIds: IntArray) {
        super.onUpdate(context, appWidgetManager, appWidgetIds)
        context.sendBroadcast(android.content.Intent(context, Refresh::class.java))
    }
}

@Composable
fun WidgetContent(last: Map<String, WorkoutLog>, now: Long) {
    val size = LocalSize.current
    val strip = size.height < 100.dp
    val across = if (strip) 6 else if (size.width < 200.dp) 2 else 3
    val next = nextUp(last.mapValues { it.value.loggedAt }, now)
    val half = if (strip) 2.dp else 3.dp
    Column(
        modifier = GlanceModifier.fillMaxSize().appWidgetBackground().background(GlanceTheme.colors.widgetBackground).cornerRadius(20.dp).padding(half)
    ) {
        if (across == 3 && size.height >= 130.dp) Header(next, last[next]?.loggedAt, now)
        for (row in WORKOUT_TYPES.chunked(across)) {
            Row(modifier = GlanceModifier.fillMaxWidth().defaultWeight()) {
                for (type in row) Cell(type, last[type], now, half, big = size.height >= 190.dp, tight = strip || across == 2)
            }
        }
    }
}

@Composable
private fun Header(next: String?, nextLoggedAt: Long?, now: Long) {
    val text = when {
        next == null -> "Tap a workout when you are done"
        nextLoggedAt == null -> "Next: $next, not done yet"
        else -> "Next: $next, ${TimeUtils.formatApp(nextLoggedAt, now)}"
    }
    Text(
        text = text,
        maxLines = 1,
        style = TextStyle(color = GlanceTheme.colors.onSurface, fontSize = 13.sp, fontWeight = FontWeight.Medium),
        modifier = GlanceModifier.fillMaxWidth().padding(horizontal = 9.dp, vertical = 4.dp).clickable(actionStartActivity<MainActivity>())
    )
}

/** The gap between cells is padding of the outer box and not a spacer: Glance shows ten children of a row at most, and six cells with five gaps are eleven. */
@Composable
private fun RowScope.Cell(type: String, log: WorkoutLog?, now: Long, half: Dp, big: Boolean, tight: Boolean) {
    val rest = restOf(type, log?.loggedAt, now)
    val (ground, ink) = GlanceTheme.colors.of(rest)
    val undo = rest == Rest.JUST_LOGGED && log != null
    val action = if (undo) {
        actionRunCallback<LogWorkoutAction>(actionParametersOf(LogWorkoutAction.undoKey to log!!.id))
    } else {
        actionRunCallback<LogWorkoutAction>(actionParametersOf(LogWorkoutAction.workoutTypeKey to type))
    }
    val spoken = "$type, ${TimeUtils.formatApp(log?.loggedAt, now)}. " + if (undo) "Tap to undo." else "Tap to log."
    Box(modifier = GlanceModifier.defaultWeight().fillMaxHeight().padding(half)) {
        Column(
            modifier = GlanceModifier.fillMaxSize().background(ground).cornerRadius(14.dp).clickable(action).semantics { contentDescription = spoken },
            horizontalAlignment = Alignment.CenterHorizontally, verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (undo) "Undo" else TimeUtils.formatWidget(log?.loggedAt, now),
                maxLines = 1,
                style = TextStyle(color = ink, fontSize = if (big) 26.sp else if (tight) 15.sp else 20.sp, fontWeight = FontWeight.Bold)
            )
            Text(
                text = if (tight) SHORT[type] ?: type else type,
                maxLines = 1,
                style = TextStyle(color = ink, fontSize = if (big) 14.sp else if (tight) 11.sp else 12.sp)
            )
            if (big && rest == Rest.RESTING && log != null) {
                Spacer(GlanceModifier.height(6.dp))
                LinearProgressIndicator(
                    progress = restShare(type, log.loggedAt, now),
                    modifier = GlanceModifier.width(56.dp).height(4.dp),
                    color = GlanceTheme.colors.primary,
                    backgroundColor = GlanceTheme.colors.outline
                )
            }
        }
    }
}

private val SHORT = mapOf("Shoulders" to "Shldrs")

private fun ColorProviders.of(rest: Rest): Pair<ColorProvider, ColorProvider> = when (rest) {
    Rest.JUST_LOGGED -> primary to onPrimary
    Rest.NEVER, Rest.RESTING -> surfaceVariant to onSurfaceVariant
    Rest.READY -> primaryContainer to onPrimaryContainer
    Rest.OVERDUE -> tertiaryContainer to onTertiaryContainer
}
