package com.workouttracker

import android.app.AlarmManager
import android.app.Application
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.TextView
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.DpSize
import androidx.glance.GlanceTheme
import androidx.glance.appwidget.ExperimentalGlanceRemoteViewsApi
import androidx.glance.appwidget.GlanceRemoteViews
import androidx.activity.ComponentActivity
import androidx.glance.action.actionParametersOf
import androidx.test.core.app.ApplicationProvider
import com.workouttracker.core.TimeUtils
import com.workouttracker.data.Store
import com.workouttracker.data.WorkoutDatabase
import com.workouttracker.data.WorkoutLog
import com.workouttracker.data.newest
import com.workouttracker.ui.WorkoutScreen
import com.workouttracker.ui.WorkoutTheme
import com.workouttracker.widget.LogWorkoutAction
import com.workouttracker.widget.Refresh
import com.workouttracker.widget.WidgetContent
import com.workouttracker.widget.WorkoutWidget
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.io.File
import java.util.TimeZone

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w412dp-h915dp-420dpi")
class AppTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    private val app: Context get() = ApplicationProvider.getApplicationContext<Application>()
    private val now = 1_798_250_400_000L                          // 26 December 2026, 02:00 UTC: Friday evening in Oregon
    private fun hoursAgo(h: Number) = now - (h.toDouble() * TimeUtils.HOUR).toLong()

    @After fun forget() {
        WorkoutDatabase.forget()
        app.deleteDatabase("workout_tracker.db")
    }

    /** Two months of a believable plan. */
    private val sample: List<WorkoutLog> by lazy {
        TimeZone.setDefault(TimeZone.getTimeZone("America/Los_Angeles"))
        val days = listOf("Chest" to 3, "Back" to 4, "Legs" to 5, "Arms" to 4, "Shoulders" to 6, "Cardio" to 2)
        val first = mapOf("Chest" to 0.05, "Back" to 121.0, "Legs" to 53.0, "Arms" to 25.0, "Shoulders" to 190.0, "Cardio" to 4.0)
        var id = 0L
        days.flatMap { (type, gap) -> (0..50 step gap).map { d -> type to first.getValue(type) + d * 24 + (d * 7 % 5) } }
            .sortedBy { it.second }.map { (type, h) -> WorkoutLog(++id, type, hoursAgo(h)) }
    }

    private fun picture(name: String, bitmap: Bitmap) {
        val folder = File(System.getProperty("pictures") ?: "build/pictures").apply { mkdirs() }
        File(folder, "$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test fun `logs from the March app open and show`() = runBlocking {
        val file = app.getDatabasePath("workout_tracker.db").apply { parentFile!!.mkdirs() }
        SQLiteDatabase.openOrCreateDatabase(file, null).use { old ->           // what the March version's own generated code creates
            old.execSQL("CREATE TABLE IF NOT EXISTS `workout_log` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `workoutType` TEXT NOT NULL, `loggedAt` INTEGER NOT NULL)")
            old.execSQL("CREATE TABLE IF NOT EXISTS room_master_table (id INTEGER PRIMARY KEY,identity_hash TEXT)")
            old.execSQL("INSERT OR REPLACE INTO room_master_table (id,identity_hash) VALUES(42, 'f9c4fa115523745277e9a7ced83ce504')")
            old.execSQL("INSERT INTO workout_log (workoutType, loggedAt) VALUES ('Legs', 1774900000000)")
            old.version = 1
        }
        assertEquals(listOf(WorkoutLog(1, "Legs", 1774900000000)), Store(app).all())
    }

    @Test fun `what is logged is still there after a restart`() = runBlocking {
        Store(app).log("Chest", now)
        WorkoutDatabase.forget()                                                // as if the app had been closed; the April version lost everything here
        assertEquals(listOf("Chest"), Store(app).all().map { it.workoutType })
    }

    @Test fun `a tap logs, and the tap that undoes takes back that very log`() = runBlocking {
        val store = Store(app)
        val old = store.log("Back", hoursAgo(50))
        val glance = object : androidx.glance.GlanceId {}
        LogWorkoutAction().onAction(app, glance, actionParametersOf(LogWorkoutAction.workoutTypeKey to "Back"))
        val new = store.all().newest().getValue("Back")
        assertTrue(new.id != old && System.currentTimeMillis() - new.loggedAt in 0..60_000)
        LogWorkoutAction().onAction(app, glance, actionParametersOf(LogWorkoutAction.undoKey to new.id))
        assertEquals(listOf(old), store.all().map { it.id })
    }

    @Test fun `the next redraw is planned without waking the phone`() = runBlocking {
        val alarms = shadowOf(app.getSystemService(AlarmManager::class.java))
        assertNull(Refresh.next(emptyList(), now))
        Refresh.plan(app, listOf(WorkoutLog(1, "Legs", hoursAgo(30.5)), WorkoutLog(2, "Arms", hoursAgo(130))), now)
        val alarm = alarms.peekNextScheduledAlarm()
        assertNotNull(alarm)
        assertEquals(now + TimeUtils.HOUR / 2, alarm!!.triggerAtMs)
        assertEquals(AlarmManager.RTC, alarm.type)
    }

    @Test fun `a copy can be saved and loaded`() = runBlocking {
        val store = Store(app)
        store.log("Chest", hoursAgo(3)); store.log("Legs", hoursAgo(90))
        val text = store.backup()
        store.all().forEach { store.delete(it.id) }
        assertEquals(2, store.load(text).new.size)
        assertEquals(2, store.load(text).already)
        assertEquals(setOf("Chest", "Legs"), store.all().map { it.workoutType }.toSet())
    }

    @Test fun `the buttons do what they say`() {
        val done = ArrayList<String>()
        rule.setContent { WorkoutTheme(false) { WorkoutScreen(sample.take(1), now, onLog = { type, _ -> done += "log $type" }, onDelete = { done += "delete ${it.workoutType}" }) } }
        rule.onAllNodesWithText("Log")[1].performClick()
        rule.onAllNodesWithText("Earlier")[2].performClick()
        rule.onNodeWithText("When did you do Legs?").assertExists()
        rule.onNode(hasText("Next") and hasClickAction()).performClick()
        rule.onNodeWithText("Log Legs").performClick()
        rule.onNodeWithText("When did you do Legs?").assertDoesNotExist()
        assertEquals(listOf("log Back", "log Legs"), done)
    }

    private fun screen(name: String, logs: List<WorkoutLog>, dark: Boolean) {
        rule.setContent { WorkoutTheme(dark) { WorkoutScreen(logs, now) } }
        rule.waitForIdle()
        val view = rule.activity.window.decorView
        val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        view.draw(Canvas(bitmap))
        picture(name, bitmap)
    }

    @Test fun `picture of the app`() = screen("app", sample, false)
    @Test fun `picture of the app at night`() = screen("app-night", sample, true)
    @Test fun `picture of the app when new`() = screen("app-new", emptyList(), false)
    @Test @Config(qualifiers = "w412dp-h2600dp-420dpi") fun `picture of the whole page`() = screen("app-long", sample.take(12) , false)

    @OptIn(ExperimentalGlanceRemoteViewsApi::class)
    private fun widget(name: String, logs: List<WorkoutLog>, size: DpSize) = runBlocking {
        val views = GlanceRemoteViews().compose(app, size) { GlanceTheme { WidgetContent(logs.newest(), now) } }.remoteViews
        val d = app.resources.displayMetrics.density
        val (w, h) = (size.width.value * d).toInt() to (size.height.value * d).toInt()
        val frame = FrameLayout(app)
        val view = views.apply(app, frame)
        frame.addView(view, ViewGroup.LayoutParams(w, h))
        frame.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY))
        frame.layout(0, 0, w, h)
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        frame.draw(Canvas(bitmap))
        picture(name, bitmap)
        val texts = ArrayList<TextView>().also { gather(frame, it) }
        assertEquals("cells in $name", 6, texts.count { t -> WORKOUT_TYPES.any { it == t.text.toString() } || t.text.toString() == "Shldrs" })
        for (t in texts) assertTrue("${t.text} is cut off in $name", t.height >= t.lineHeight && t.layout.getEllipsisCount(0) == 0 && t.bottom <= (t.parent as View).height)
    }

    private fun gather(view: View, into: MutableList<TextView>) {
        if (view is TextView) into += view
        if (view is ViewGroup) for (i in 0 until view.childCount) gather(view.getChildAt(i), into)
    }

    @Test fun `picture of the widget`() {
        widget("widget", sample, DpSize(WorkoutWidget.USUAL.width + 90f.dp, WorkoutWidget.USUAL.height + 40f.dp))
        widget("widget-large", sample, WorkoutWidget.LARGE)
        widget("widget-small", sample, DpSize(150f.dp, 150f.dp))
        widget("widget-strip", sample, DpSize(340f.dp, 60f.dp))
        widget("widget-low", sample, WorkoutWidget.LOW)
        widget("widget-new", emptyList(), WorkoutWidget.USUAL)
    }

    @Test @Config(qualifiers = "w412dp-h915dp-night-420dpi") fun `picture of the widget at night`() = widget("widget-night", sample, DpSize(340f.dp, 150f.dp))

    private val Float.dp get() = androidx.compose.ui.unit.Dp(this)
}
