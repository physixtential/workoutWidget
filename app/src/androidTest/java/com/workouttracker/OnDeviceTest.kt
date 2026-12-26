package com.workouttracker

import android.app.Activity
import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.os.Bundle
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.Until
import com.workouttracker.data.Store
import com.workouttracker.data.WorkoutLog
import com.workouttracker.data.newest
import com.workouttracker.ui.MainActivity
import com.workouttracker.widget.WorkoutWidgetReceiver
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TestWatcher
import org.junit.runner.Description
import org.junit.runner.RunWith
import java.io.File
import java.util.regex.Pattern

/** Runs on a real Android: the widget is placed on a screen, tapped and photographed. The pictures end up in the app's own files folder. */
@RunWith(AndroidJUnit4::class)
class OnDeviceTest {
    private val device = UiDevice.getInstance(InstrumentationRegistry.getInstrumentation())
    private val app: Context = ApplicationProvider.getApplicationContext()
    private val store = Store(app)
    private val wait = 30_000L

    /** What was on the screen when a step failed: a picture, and the list of everything Android says is there. */
    @get:Rule val watch = object : TestWatcher() {
        override fun failed(e: Throwable?, description: Description) {
            val folder = app.getExternalFilesDir(null)
            device.takeScreenshot(File(folder, "failed-${description.methodName}.png"))
            device.dumpWindowHierarchy(File(folder, "failed-${description.methodName}.xml"))
        }
    }

    private lateinit var before: List<WorkoutLog>

    /** What is on the phone already is set aside during a test and put back after it. */
    @Before fun setAside() = runBlocking {
        before = store.all()
        before.forEach { store.delete(it.id) }
    }

    @After fun putBack() = runBlocking {
        store.all().forEach { store.delete(it.id) }
        before.forEach { store.restore(it) }
    }

    private fun picture(name: String) {
        Thread.sleep(1500)
        device.takeScreenshot(File(app.getExternalFilesDir(null), "$name.png"))
    }

    @Test fun tapLogsAndTapAgainTakesItBack() {
        device.executeShellCommand("appwidget grantbind --package ${app.packageName} --user 0")
        val widgets = AppWidgetManager.getInstance(app)
        val host = AppWidgetHost(app, 1)
        val id = host.allocateAppWidgetId()
        val (w, h) = 340 to 170
        val options = Bundle().apply {
            putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, w); putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, w)
            putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, h); putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, h)
        }
        assertTrue("allowed to place the widget", widgets.bindAppWidgetIdIfAllowed(id, ComponentName(app, WorkoutWidgetReceiver::class.java), options))
        ActivityScenario.launch(MainActivity::class.java).use { scene ->
            scene.onActivity { activity: Activity ->
                val d = activity.resources.displayMetrics.density
                val view = host.createView(activity, id, widgets.getAppWidgetInfo(id))
                val frame = FrameLayout(activity).apply { setBackgroundColor(0xFF586E84.toInt()); addView(view, FrameLayout.LayoutParams((w * d).toInt(), (h * d).toInt(), android.view.Gravity.CENTER)) }
                activity.setContentView(frame, ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
                host.startListening()
            }
            assertTrue("the empty widget is drawn", device.wait(Until.hasObject(By.text("Tap a workout when you are done")), wait))
            picture("1-widget-new")

            device.findObject(By.text("Legs")).click()
            assertTrue("the cell offers to undo", device.wait(Until.hasObject(By.text("Undo")), wait))
            assertEquals(listOf("Legs"), runBlocking { store.all() }.map { it.workoutType })
            picture("2-widget-tapped")

            device.findObject(By.text("Undo")).click()
            assertTrue("the log is gone from the widget", device.wait(Until.gone(By.text("Undo")), wait))
            assertEquals(0, runBlocking { store.all() }.size)

            val now = System.currentTimeMillis()
            val hours = mapOf("Chest" to 0, "Back" to 121, "Legs" to 53, "Arms" to 25, "Shoulders" to 190, "Cardio" to 4)
            runBlocking { hours.forEach { (type, h) -> store.log(type, now - h * 3_600_000L) } }
            assertTrue("a change in the app reaches the widget", device.wait(Until.hasObject(By.text("Next: Shoulders, 7 days ago")), wait))
            picture("3-widget-full")
        }
        host.deleteHost()
    }

    @Test fun theAppLogsAndUndoes() {
        ActivityScenario.launch(MainActivity::class.java).use {
            assertTrue(device.wait(Until.hasObject(By.text("Nothing logged yet")), wait))
            picture("4-app-new")
            device.findObjects(By.text("Log"))[1].click()
            assertTrue(device.wait(Until.hasObject(By.text("Back logged")), wait))
            assertEquals("Back", runBlocking { store.all() }.single().workoutType)
            picture("5-app-logged")
            device.findObject(By.text("Undo")).click()
            assertTrue(device.wait(Until.hasObject(By.text("Nothing logged yet")), wait))
            assertEquals(0, runBlocking { store.all() }.size)
        }
    }

    /** Through the menu entry and the home screen's own question, as a person would do it. */
    @Test fun theWidgetGoesOnTheHomeScreen() {
        ActivityScenario.launch(MainActivity::class.java).use {
            assertTrue(device.wait(Until.hasObject(By.text("Put the widget on the home screen")), wait))
            device.findObject(By.text("Put the widget on the home screen")).click()
            val add = device.wait(Until.findObject(By.text(Pattern.compile("add( automatically| to home screen)?", Pattern.CASE_INSENSITIVE))), wait)
            picture("6-asked")
            assertNotNull("the home screen asks", add)
            add.click()
            Thread.sleep(3000)
        }
        device.pressHome()
        for (page in 1..4) {                                                 // the home screen picks the page
            if (device.wait(Until.hasObject(By.text("Chest")), 8_000)) break
            picture("7-home-screen-page-$page-without")
            device.swipe(device.displayWidth * 9 / 10, device.displayHeight / 2, device.displayWidth / 10, device.displayHeight / 2, 20)
        }
        picture("7-home-screen")
        assertTrue("the widget is on the home screen", device.hasObject(By.text("Chest")))
        device.findObject(By.text("Chest")).click()
        assertTrue(device.wait(Until.hasObject(By.text("Undo")), wait))
        assertEquals("Chest", runBlocking { store.all() }.newest().values.single().workoutType)
        picture("8-home-screen-tapped")
    }
}
