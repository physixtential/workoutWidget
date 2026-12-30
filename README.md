# Workout Tracker

An Android home screen widget with six workouts. Tap one when you are done. Each cell shows how long that workout has rested, and the top line says which
one is next.

![Left: on the home screen of an Android 14 phone, just after a tap on Chest. Right: after a few weeks of use](docs/widget.png)

- **One tap logs.** For the next ten minutes that cell says Undo, and a tap takes the log back. A double tap no longer logs twice.
- **Colour says what to train.** Grey is resting (48 hours, cardio 24), filled is rested, the second colour is overdue (a week or more). The colours are
  your phone's own from Android 12 on.
- **Any size**, from a single row to a large one with rest bars.
- **The app** has the same six with Log and Earlier (for a workout you forgot to log), the last eight weeks, how often you usually do each one, and every
  entry with a delete button. Deleting and logging can both be undone.
- **Your data stays yours.** It is a small file on the phone. The menu saves a copy as a table any spreadsheet opens, and loads one back without doubling
  anything.
- **It is quiet.** No permissions, no internet, no notifications, and it never wakes the phone. It redraws when a number on it is about to change.

![The app by day and at night](docs/app.png)

## Install

On the phone: open the [latest build](https://github.com/physixtential/workoutWidget/releases/tag/latest) and tap `WorkoutTracker.apk`. (That page exists
once this branch is merged into `master`. Until then the APK is under Actions, in the newest run.)

From the PC with the phone on USB: `./gradlew installDebug`.

**If the March version is on your phone and you want to keep its logs**, use the PC route, on the same PC that installed it. Android only updates an app
that was signed with the same key, and that key is on that PC. The database is the same, so the logs carry over. If Android refuses the update, the old app
has to be removed first, and its logs go with it: the March and April versions had no way to save a copy.

## What happened to the April version

In April the app was rewritten for Android and iPhone at once. That rewrite kept the logs in memory only: every restart lost them, and each tap on the
widget went into a list of its own that nothing read. The iPhone half used Java's clock and calendar, so it cannot have compiled, and its widget showed
made-up numbers. It is in `legacy/multiplatform/` to look things up in. Version 2 is built on the March app, which did save.

For an iPhone version, `app/src/main/java/com/workouttracker/core/` holds all the rules (rest, what is next, weeks, the text for every time, the saved
copy) and uses nothing from Android.

## Work on it

```
./gradlew testDebugUnitTest      34 tests, and a picture of every screen in app/build/pictures/
sh tools/on_device.sh            3 tests on a connected phone or emulator, with pictures in device-pictures/
./gradlew assembleDebug          the APK, in app/build/outputs/apk/debug/
```

GitHub runs all of them on every push. The device tests use a virtual Android 14 phone: they put the widget on its home screen through the app's menu, tap a
cell, check that the workout was saved, and take it back.

| Where | What |
|---|---|
| `Constants.kt` | the six workouts and the rest times |
| `core/` | the rules, no Android |
| `data/Store.kt` | the only code that changes what is saved, and it redraws the widget every time |
| `widget/` | the widget, its tap, and the alarm for the next redraw |
| `ui/` | the app |

`on_device.sh` sets aside the workouts on the phone and puts them back at the end. If it is cut off halfway they are lost, so save a copy first on your own
phone.
