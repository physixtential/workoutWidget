# Workout Tracker — Design Spec
**Date:** 2026-03-30

## Overview

A minimal Android app that places a home screen widget showing 6 workout types. Each cell displays how long ago that workout was last done. Tapping a cell logs the current time. The companion app screen shows the same data with an undo button per workout to delete accidental taps.

---

## Tech Stack

- **Language:** Kotlin
- **UI (widget):** Jetpack Glance (Compose-based widget API)
- **UI (app):** Jetpack Compose
- **Database:** Room (SQLite)
- **Concurrency:** Kotlin Coroutines

---

## Workout Types

Fixed list, not user-configurable:

1. Chest
2. Back
3. Legs
4. Arms
5. Shoulders
6. Cardio

---

## Architecture

Two components sharing one Room database:

```
[Glance Widget] ──tap──▶ [Room DB] ◀──undo── [Main Activity]
                              │
                         widget refresh
```

### Glance Widget
- Home screen size: 4×2 slots
- Layout: 3 columns × 2 rows grid of tappable cells
- Each cell displays:
  - Workout name (small, gray text)
  - Hours/days since last log (large, blue text)
- Tapping a cell: writes current timestamp to DB, triggers widget refresh via `GlanceAppWidgetManager.updateAll()`
- Tap handler: `actionRunCallback<LogWorkoutAction>()`

### Main Activity
- Single screen, no navigation
- Jetpack Compose list of 6 rows
- Each row: workout name + human-readable last-done time + undo icon button
- Undo: deletes the most recent DB entry for that workout, triggers widget refresh

---

## Data Layer

### Room Entity

```kotlin
@Entity(tableName = "workout_log")
data class WorkoutLog(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val workoutType: String,   // e.g. "Chest"
    val loggedAt: Long         // Unix timestamp, milliseconds
)
```

### DAO Queries

```kotlin
// Get most recent entry per workout type
@Query("SELECT * FROM workout_log WHERE workoutType = :type ORDER BY loggedAt DESC LIMIT 1")
suspend fun getLastLog(type: String): WorkoutLog?

// Log a workout
@Insert
suspend fun insert(log: WorkoutLog)

// Undo: delete most recent entry for a workout type
@Query("DELETE FROM workout_log WHERE id = (SELECT id FROM workout_log WHERE workoutType = :type ORDER BY loggedAt DESC LIMIT 1)")
suspend fun deleteLastEntry(type: String)
```

---

## Display Logic

| Condition | Widget cell | App row |
|---|---|---|
| Never logged | `—` | "Never" |
| < 100 hours ago | `Xh` (e.g. `48h`) | "48 hours ago" |
| ≥ 100 hours ago | `Xd` (e.g. `4d`) | "4 days ago" or exact date if > 7 days |

All times computed at render time from `System.currentTimeMillis() - loggedAt`.

---

## Error Handling

- All DB operations run on `Dispatchers.IO` via coroutines — no main thread access
- Widget tap failures (DB error) are silent; the counter simply does not reset
- No-data state (first launch) shows `—` in widget and "Never" in app — no crash path

---

## Out of Scope

- User-configurable workout types
- Sets / reps / duration tracking
- Notifications or reminders
- History/timeline view (full log of all past entries)
- Any settings screen
- Unit tests (logic too trivial to warrant them)
