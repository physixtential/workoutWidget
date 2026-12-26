# Notes for whoever works on this

Start with `STATUS.md`, then `README.md`.

## Commands

```bash
./gradlew testDebugUnitTest   # tests, and pictures of every screen in app/build/pictures: look at them after changing the look
./gradlew lintDebug
./gradlew assembleDebug       # APK
./gradlew installDebug        # build and install on a connected phone
sh tools/on_device.sh         # tests on a connected phone or emulator. Sets aside the workouts on it and puts them back
```

## Rules

- **Saving:** every change to the database goes through `data/Store.kt`. It redraws the widget (`WorkoutWidget.redraw`, which calls
  `WorkoutWidget().updateAll(context)`) and plans the next redraw. Never write through the DAO from anywhere else.
- **Threads:** all database work runs on `Dispatchers.IO`.
- **Time:** log with `System.currentTimeMillis()`; every elapsed time on screen comes from `core/TimeUtils.kt`.
- **Workout types** are a fixed list in `Constants.kt`. Do not make them configurable.
- **All logs live in the Room database.** The table and version 1 are the March ones, so old logs open. Changing the table needs a migration and a test.
- **ViewModels** give the screens a `StateFlow`.
- `core/` must not use Android, so that an iPhone version can use it.
- A Glance row or column shows ten children at most and drops the rest without a word. Gaps are padding for that reason.
- No permissions, no exact alarms, no notifications.
- `page/index.html` holds a small copy of the rules in `core/` for people to try. Change both. It is the artifact named under `live:` in `STATUS.md`.
- Writing: plain words, no em dashes.

## Wrapping up

When the owner says "wrap up", and at the end of a longer stretch of work: bring `STATUS.md` up to date, commit and push to a branch.
Then update this project's record in the owner's private Claude artifact "Project hub", document `projects/workout-widget`: `next`, `state`,
`updated` (the date) and one line in `log`. Say so if you cannot reach it.
