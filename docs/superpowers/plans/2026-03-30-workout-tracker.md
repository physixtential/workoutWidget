# Workout Tracker Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Build an Android app with a home screen widget showing 6 workout types and hours since each was last done; tapping a cell logs the workout; the main app shows last-done with per-workout undo.

**Architecture:** Single-module Android app using Jetpack Glance for the home screen widget and Jetpack Compose for the main activity. A Room database stores workout logs (append-only). Widget taps write a new log entry and trigger a widget refresh. Undo in the app deletes the most recent entry for that workout type and also refreshes the widget.

**Tech Stack:** Kotlin, Jetpack Compose, Jetpack Glance 1.1.0, Room 2.6.1, Kotlin Coroutines, KSP (annotation processor), JUnit 4

---

## File Map

```
app/
  build.gradle.kts
  src/
    main/
      AndroidManifest.xml
      java/com/workouttracker/
        Constants.kt                     -- WORKOUT_TYPES list
        data/
          WorkoutLog.kt                  -- Room entity
          WorkoutDao.kt                  -- DAO with queries and Flow
          WorkoutDatabase.kt             -- Room singleton
        util/
          TimeUtils.kt                   -- Widget/app time formatting
        widget/
          LogWorkoutAction.kt            -- ActionCallback for widget taps
          WorkoutWidget.kt               -- GlanceAppWidget subclass
          WorkoutWidgetReceiver.kt       -- GlanceAppWidgetReceiver
        ui/
          MainActivity.kt                -- ComponentActivity entry point
          MainViewModel.kt               -- AndroidViewModel + StateFlow
          MainScreen.kt                  -- Compose screen with undo buttons
      res/
        xml/
          workout_widget_info.xml        -- Widget provider metadata
        values/
          themes.xml                     -- App theme
    test/
      java/com/workouttracker/
        util/
          TimeUtilsTest.kt               -- Unit tests for time formatting
build.gradle.kts                         -- Project-level Gradle
settings.gradle.kts
```

---

### Task 1: Create Android Project and Configure Dependencies

**Files:**
- Create: `settings.gradle.kts`
- Create: `build.gradle.kts` (project-level)
- Modify: `app/build.gradle.kts`
- Create: `app/src/main/res/values/themes.xml`

- [ ] **Step 1: Create project in Android Studio**

  File → New → New Project → **Empty Activity** template.
  - Name: `WorkoutTracker`
  - Package: `com.workouttracker`
  - Save location: `C:\Users\force\Desktop\code\workoutTracker`
  - Language: Kotlin
  - Minimum SDK: API 26 (Android 8.0)

  Click Finish and wait for the initial Gradle sync.

- [ ] **Step 2: Replace `settings.gradle.kts`**

```kotlin
pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}
rootProject.name = "WorkoutTracker"
include(":app")
```

- [ ] **Step 3: Replace project-level `build.gradle.kts`**

```kotlin
plugins {
    id("com.android.application") version "8.7.3" apply false
    id("org.jetbrains.kotlin.android") version "2.0.21" apply false
    id("com.google.devtools.ksp") version "2.0.21-1.0.27" apply false
}
```

- [ ] **Step 4: Replace `app/build.gradle.kts`**

```kotlin
plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("com.google.devtools.ksp")
}

android {
    namespace = "com.workouttracker"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.workouttracker"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"
    }

    buildFeatures {
        compose = true
    }

    composeOptions {
        kotlinCompilerExtensionVersion = "1.5.14"
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.12.01")
    implementation(composeBom)
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-core")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")

    // Glance (home screen widget)
    implementation("androidx.glance:glance-appwidget:1.1.0")
    implementation("androidx.glance:glance-material3:1.1.0")

    // Room
    implementation("androidx.room:room-runtime:2.6.1")
    implementation("androidx.room:room-ktx:2.6.1")
    ksp("androidx.room:room-compiler:2.6.1")

    // Coroutines
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.8.1")

    // Testing
    testImplementation("junit:junit:4.13.2")
}
```

- [ ] **Step 5: Create `app/src/main/res/values/themes.xml`**

```xml
<?xml version="1.0" encoding="utf-8"?>
<resources>
    <style name="Theme.WorkoutTracker" parent="android:Theme.Material.Light.NoActionBar" />
</resources>
```

- [ ] **Step 6: Sync Gradle**

  In Android Studio: click **Sync Now** in the top banner, or File → Sync Project with Gradle Files.

  Expected output in Build panel: `BUILD SUCCESSFUL`

- [ ] **Step 7: Commit**

```bash
git add .
git commit -m "chore: project setup with Compose, Glance, Room dependencies"
```

---

### Task 2: Constants and Data Layer

**Files:**
- Create: `app/src/main/java/com/workouttracker/Constants.kt`
- Create: `app/src/main/java/com/workouttracker/data/WorkoutLog.kt`
- Create: `app/src/main/java/com/workouttracker/data/WorkoutDao.kt`
- Create: `app/src/main/java/com/workouttracker/data/WorkoutDatabase.kt`

- [ ] **Step 1: Create `Constants.kt`**

```kotlin
package com.workouttracker

val WORKOUT_TYPES = listOf("Chest", "Back", "Legs", "Arms", "Shoulders", "Cardio")
```

- [ ] **Step 2: Create `data/WorkoutLog.kt`**

```kotlin
package com.workouttracker.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "workout_log")
data class WorkoutLog(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val workoutType: String,
    val loggedAt: Long  // Unix timestamp, milliseconds
)
```

- [ ] **Step 3: Create `data/WorkoutDao.kt`**

```kotlin
package com.workouttracker.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface WorkoutDao {

    @Insert
    suspend fun insert(log: WorkoutLog)

    // Returns all logs newest-first; used by the ViewModel to derive last-per-type
    @Query("SELECT * FROM workout_log ORDER BY loggedAt DESC")
    fun observeAllLogs(): Flow<List<WorkoutLog>>

    // Used by the widget (suspend, not Flow — widget queries on each update)
    @Query("SELECT * FROM workout_log WHERE workoutType = :type ORDER BY loggedAt DESC LIMIT 1")
    suspend fun getLastLog(type: String): WorkoutLog?

    // Undo: deletes the single most recent entry for this workout type
    @Query("""
        DELETE FROM workout_log
        WHERE id = (
            SELECT id FROM workout_log
            WHERE workoutType = :type
            ORDER BY loggedAt DESC
            LIMIT 1
        )
    """)
    suspend fun deleteLastEntry(type: String)
}
```

- [ ] **Step 4: Create `data/WorkoutDatabase.kt`**

```kotlin
package com.workouttracker.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(entities = [WorkoutLog::class], version = 1, exportSchema = false)
abstract class WorkoutDatabase : RoomDatabase() {

    abstract fun workoutDao(): WorkoutDao

    companion object {
        @Volatile private var instance: WorkoutDatabase? = null

        fun getInstance(context: Context): WorkoutDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    WorkoutDatabase::class.java,
                    "workout_tracker.db"
                ).build().also { instance = it }
            }
    }
}
```

- [ ] **Step 5: Build to verify no compile errors**

  Build → Make Project (Ctrl+F9).
  Expected: `BUILD SUCCESSFUL`

- [ ] **Step 6: Commit**

```bash
git add app/src/main/java/com/workouttracker/
git commit -m "feat: add Room data layer — WorkoutLog, DAO, Database"
```

---

### Task 3: TimeUtils with Unit Tests (TDD)

**Files:**
- Test: `app/src/test/java/com/workouttracker/util/TimeUtilsTest.kt`
- Create: `app/src/main/java/com/workouttracker/util/TimeUtils.kt`

- [ ] **Step 1: Write failing tests**

  Create `app/src/test/java/com/workouttracker/util/TimeUtilsTest.kt`:

```kotlin
package com.workouttracker.util

import org.junit.Assert.assertEquals
import org.junit.Test

class TimeUtilsTest {

    private val now = 1_000_000_000L  // fixed reference time

    // --- formatWidget ---

    @Test fun `widget never logged returns dash`() {
        assertEquals("—", TimeUtils.formatWidget(null, now))
    }

    @Test fun `widget just tapped returns 0h`() {
        assertEquals("0h", TimeUtils.formatWidget(now, now))
    }

    @Test fun `widget 48 hours ago returns 48h`() {
        val loggedAt = now - 48 * 3_600_000L
        assertEquals("48h", TimeUtils.formatWidget(loggedAt, now))
    }

    @Test fun `widget 99 hours ago returns 99h`() {
        val loggedAt = now - 99 * 3_600_000L
        assertEquals("99h", TimeUtils.formatWidget(loggedAt, now))
    }

    @Test fun `widget 100 hours ago returns 4d`() {
        val loggedAt = now - 100 * 3_600_000L
        assertEquals("4d", TimeUtils.formatWidget(loggedAt, now))
    }

    @Test fun `widget 240 hours ago returns 10d`() {
        val loggedAt = now - 240 * 3_600_000L
        assertEquals("10d", TimeUtils.formatWidget(loggedAt, now))
    }

    // --- formatApp ---

    @Test fun `app never logged returns Never`() {
        assertEquals("Never", TimeUtils.formatApp(null, now))
    }

    @Test fun `app 1 hour ago returns 1 hour ago`() {
        val loggedAt = now - 1 * 3_600_000L
        assertEquals("1 hour ago", TimeUtils.formatApp(loggedAt, now))
    }

    @Test fun `app 3 hours ago returns 3 hours ago`() {
        val loggedAt = now - 3 * 3_600_000L
        assertEquals("3 hours ago", TimeUtils.formatApp(loggedAt, now))
    }

    @Test fun `app 25 hours ago returns 1 day ago`() {
        val loggedAt = now - 25 * 3_600_000L
        assertEquals("1 day ago", TimeUtils.formatApp(loggedAt, now))
    }

    @Test fun `app 48 hours ago returns 2 days ago`() {
        val loggedAt = now - 48 * 3_600_000L
        assertEquals("2 days ago", TimeUtils.formatApp(loggedAt, now))
    }
}
```

- [ ] **Step 2: Run tests to confirm they fail**

  Right-click `TimeUtilsTest.kt` → Run 'TimeUtilsTest'.
  Expected: **FAIL** — "Unresolved reference: TimeUtils"

- [ ] **Step 3: Create `util/TimeUtils.kt`**

```kotlin
package com.workouttracker.util

object TimeUtils {

    private const val MS_PER_HOUR = 3_600_000L

    /** Short format for widget cell: "0h", "48h", "4d", "—" */
    fun formatWidget(loggedAt: Long?, now: Long = System.currentTimeMillis()): String {
        if (loggedAt == null) return "—"
        val hours = (now - loggedAt) / MS_PER_HOUR
        return if (hours < 100) "${hours}h" else "${hours / 24}d"
    }

    /** Long format for app row: "Never", "3 hours ago", "2 days ago" */
    fun formatApp(loggedAt: Long?, now: Long = System.currentTimeMillis()): String {
        if (loggedAt == null) return "Never"
        val hours = (now - loggedAt) / MS_PER_HOUR
        return if (hours < 24) {
            if (hours == 1L) "1 hour ago" else "$hours hours ago"
        } else {
            val days = hours / 24
            if (days == 1L) "1 day ago" else "$days days ago"
        }
    }
}
```

- [ ] **Step 4: Run tests again to confirm all pass**

  Right-click `TimeUtilsTest.kt` → Run 'TimeUtilsTest'.
  Expected: **All 11 tests PASS** (green bar).

- [ ] **Step 5: Commit**

```bash
git add app/src/main/java/com/workouttracker/util/ app/src/test/
git commit -m "feat: add TimeUtils with widget/app formatting — all tests passing"
```

---

### Task 4: Glance Widget

**Files:**
- Create: `app/src/main/java/com/workouttracker/widget/LogWorkoutAction.kt`
- Create: `app/src/main/java/com/workouttracker/widget/WorkoutWidget.kt`
- Create: `app/src/main/java/com/workouttracker/widget/WorkoutWidgetReceiver.kt`
- Create: `app/src/main/res/xml/workout_widget_info.xml`

- [ ] **Step 1: Create `widget/LogWorkoutAction.kt`**

```kotlin
package com.workouttracker.widget

import android.content.Context
import androidx.glance.GlanceId
import androidx.glance.action.ActionParameters
import androidx.glance.appwidget.action.ActionCallback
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
```

- [ ] **Step 2: Create `widget/WorkoutWidget.kt`**

```kotlin
package com.workouttracker.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.*
import androidx.glance.action.actionParametersOf
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceId
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.layout.*
import androidx.glance.material3.GlanceTheme
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.workouttracker.WORKOUT_TYPES
import com.workouttracker.data.WorkoutDatabase
import com.workouttracker.data.WorkoutLog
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
        Row(modifier = GlanceModifier.fillMaxWidth().defaultWeight()) {
            WORKOUT_TYPES.take(3).forEach { type ->
                WorkoutCell(type, lastLogs[type], now)
            }
        }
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
            .background(GlanceTheme.colors.surface)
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
                    color = GlanceTheme.colors.onSurface,
                    fontSize = 9.sp
                )
            )
        }
    }
}
```

- [ ] **Step 3: Create `widget/WorkoutWidgetReceiver.kt`**

```kotlin
package com.workouttracker.widget

import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver

class WorkoutWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = WorkoutWidget()
}
```

- [ ] **Step 4: Create `app/src/main/res/xml/workout_widget_info.xml`**

  First create the directory: `app/src/main/res/xml/`

```xml
<?xml version="1.0" encoding="utf-8"?>
<appwidget-provider xmlns:android="http://schemas.android.com/apk/res/android"
    android:minWidth="250dp"
    android:minHeight="110dp"
    android:targetCellWidth="4"
    android:targetCellHeight="2"
    android:resizeMode="none"
    android:updatePeriodMillis="1800000"
    android:initialLayout="@layout/glance_default_loading_layout"
    android:widgetCategory="home_screen" />
```

- [ ] **Step 5: Build to verify no compile errors**

  Build → Make Project (Ctrl+F9).
  Expected: `BUILD SUCCESSFUL`

- [ ] **Step 6: Commit**

```bash
git add app/src/main/java/com/workouttracker/widget/ app/src/main/res/xml/
git commit -m "feat: add Glance widget — 3x2 grid, tap to log, auto-refresh"
```

---

### Task 5: Main Activity, ViewModel, and Compose Screen

**Files:**
- Create: `app/src/main/java/com/workouttracker/ui/MainViewModel.kt`
- Create: `app/src/main/java/com/workouttracker/ui/MainScreen.kt`
- Modify: `app/src/main/java/com/workouttracker/ui/MainActivity.kt`

- [ ] **Step 1: Create `ui/MainViewModel.kt`**

```kotlin
package com.workouttracker.ui

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.workouttracker.WORKOUT_TYPES
import com.workouttracker.data.WorkoutDao
import com.workouttracker.data.WorkoutDatabase
import com.workouttracker.data.WorkoutLog
import com.workouttracker.widget.WorkoutWidget
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class WorkoutItem(
    val name: String,
    val lastLog: WorkoutLog?
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val dao: WorkoutDao = WorkoutDatabase.getInstance(application).workoutDao()
    private val context: Context get() = getApplication()

    val workouts: StateFlow<List<WorkoutItem>> = dao.observeAllLogs()
        .map { logs ->
            // logs are newest-first; groupBy preserves order so first() is most recent
            val logMap = logs.groupBy { it.workoutType }.mapValues { it.value.first() }
            WORKOUT_TYPES.map { type -> WorkoutItem(name = type, lastLog = logMap[type]) }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = WORKOUT_TYPES.map { WorkoutItem(it, null) }
        )

    fun undoLast(workoutType: String) {
        viewModelScope.launch(Dispatchers.IO) {
            dao.deleteLastEntry(workoutType)
            WorkoutWidget().updateAll(context)
        }
    }
}
```

- [ ] **Step 2: Create `ui/MainScreen.kt`**

```kotlin
package com.workouttracker.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.workouttracker.util.TimeUtils

@Composable
fun MainScreen(viewModel: MainViewModel = viewModel()) {
    val workouts by viewModel.workouts.collectAsState()
    val now = System.currentTimeMillis()

    Scaffold(
        topBar = { TopAppBar(title = { Text("Workout Tracker") }) }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(vertical = 8.dp)
        ) {
            items(workouts) { item ->
                WorkoutRow(
                    name = item.name,
                    lastDone = TimeUtils.formatApp(item.lastLog?.loggedAt, now),
                    canUndo = item.lastLog != null,
                    onUndo = { viewModel.undoLast(item.name) }
                )
            }
        }
    }
}

@Composable
private fun WorkoutRow(
    name: String,
    lastDone: String,
    canUndo: Boolean,
    onUndo: () -> Unit
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(name, style = MaterialTheme.typography.titleMedium)
                Text(lastDone, style = MaterialTheme.typography.bodySmall)
            }
            if (canUndo) {
                IconButton(onClick = onUndo) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Undo last $name log"
                    )
                }
            }
        }
    }
}
```

- [ ] **Step 3: Replace `ui/MainActivity.kt`**

```kotlin
package com.workouttracker.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                MainScreen()
            }
        }
    }
}
```

- [ ] **Step 4: Build to verify no compile errors**

  Build → Make Project (Ctrl+F9).
  Expected: `BUILD SUCCESSFUL`

- [ ] **Step 5: Commit**

```bash
git add app/src/main/java/com/workouttracker/ui/
git commit -m "feat: add main screen with workout list and per-workout undo"
```

---

### Task 6: AndroidManifest and Smoke Test

**Files:**
- Modify: `app/src/main/AndroidManifest.xml`

- [ ] **Step 1: Replace `AndroidManifest.xml`**

```xml
<?xml version="1.0" encoding="utf-8"?>
<manifest xmlns:android="http://schemas.android.com/apk/res/android">

    <application
        android:allowBackup="true"
        android:label="Workout Tracker"
        android:theme="@style/Theme.WorkoutTracker">

        <activity
            android:name=".ui.MainActivity"
            android:exported="true">
            <intent-filter>
                <action android:name="android.intent.action.MAIN" />
                <category android:name="android.intent.category.LAUNCHER" />
            </intent-filter>
        </activity>

        <receiver
            android:name=".widget.WorkoutWidgetReceiver"
            android:exported="true">
            <intent-filter>
                <action android:name="android.appwidget.action.APPWIDGET_UPDATE" />
            </intent-filter>
            <meta-data
                android:name="android.appwidget.provider"
                android:resource="@xml/workout_widget_info" />
        </receiver>

    </application>

</manifest>
```

- [ ] **Step 2: Full build**

  Build → Make Project (Ctrl+F9).
  Expected: `BUILD SUCCESSFUL — 0 errors`

- [ ] **Step 3: Run app on device or emulator**

  - Connect an Android device (API 26+) or start an emulator via AVD Manager.
  - Click Run (Shift+F10).
  - Verify the app opens showing 6 workout rows, each labeled with the workout name and "Never".

- [ ] **Step 4: Add widget to home screen**

  On the device: long-press the home screen → Widgets → search "Workout Tracker" → drag onto home screen.
  Expected: 3×2 grid appears with 6 cells, each showing `—` above the workout name in gray.

- [ ] **Step 5: Smoke test the core flow**

  1. Tap **Chest** in the widget → Chest cell shows `0h`
  2. Tap **Back** in the widget → Back cell shows `0h`, Chest still shows `0h` (or `1h` if a minute has passed)
  3. Open the app → both rows show a human-readable time ("less than an hour ago" / "1 hour ago")
  4. Tap the delete icon (🗑) on Chest → Chest reverts to "Never" in the app and `—` in the widget

- [ ] **Step 6: Final commit**

```bash
git add app/src/main/AndroidManifest.xml
git commit -m "feat: wire manifest — workout tracker v1.0 complete"
```
