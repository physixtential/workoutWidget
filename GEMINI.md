# Workout Tracker - Project Context

## Project Overview
A minimal Android application designed to track workout frequency via a home screen widget and a companion app. The core functionality allows users to log workouts (Chest, Back, Legs, Arms, Shoulders, Cardio) with a single tap and view the time elapsed since each workout was last performed.

## Tech Stack
- **Language:** Kotlin
- **UI Framework (App):** Jetpack Compose
- **UI Framework (Widget):** Jetpack Glance (Compose-based widget API)
- **Database:** Room (SQLite)
- **Concurrency:** Kotlin Coroutines
- **Build System:** Gradle (Kotlin DSL)
- **Minimum SDK:** 26 (Android 8.0)
- **Target SDK:** 35

## Architecture
The project follows a standard Android architecture with a separation of concerns:
- `com.workouttracker.data`: Room entities, DAOs, and Database configuration.
- `com.workouttracker.ui`: Jetpack Compose screens, ViewModels, and Activity.
- `com.workouttracker.widget`: Jetpack Glance widget implementation and actions.
- `com.workouttracker.util`: Shared utility classes (e.g., `TimeUtils`).

## Key Files
- `Constants.kt`: Contains the fixed list of workout types.
- `data/WorkoutLog.kt`: The Room entity for log entries.
- `data/WorkoutDao.kt`: Data access object with queries for logging, observing, and undoing.
- `widget/WorkoutWidget.kt`: The Glance-based home screen widget definition.
- `util/TimeUtils.kt`: Logic for formatting durations for both the widget (short) and the app (long).

## Building and Running
- **Build Project:** `./gradlew assembleDebug`
- **Run Unit Tests:** `./gradlew test`
- **Install on Device:** `./gradlew installDebug`

## Development Conventions
- **Data Persistence:** All workout logs must be persisted in the Room database.
- **UI State:** Use `StateFlow` in ViewModels to expose data to Compose UI.
- **Widget Updates:** Any database modification that affects the widget must trigger a widget refresh using `WorkoutWidget().updateAll(context)`.
- **Time Handling:** Use `System.currentTimeMillis()` for logging and `TimeUtils` for all display formatting.
