---
name: Workout Tracker
summary: Android home screen widget that logs six workouts with one tap and shows which one is next
state: ready to install
updated: 2026-12-26
live: https://claude.ai/artifact/CLT57xS7njVqzE9iBkKrin
next: Merge claude/next-2027 into master, then install WorkoutTracker.apk from the latest release and say how the widget looks on your phone
---
# Status

**Where it stands.** Version 2.0, built on the March app after the April rewrite turned out not to save anything. On every push GitHub tests the rules, the
storage, undo and the saved copy, then puts the widget on the home screen of a virtual Android 14 phone and taps it. Not tried on a phone in the hand yet.

A [page with a working copy of the widget](https://claude.ai/artifact/CLT57xS7njVqzE9iBkKrin) shows how it behaves before you install it (`page/index.html`; private to the owner).

**Next**
1. Merge `claude/next-2027` into `master`. GitHub then builds the APK and puts it on the release page.
2. Install it and put the widget on the home screen (the menu in the app does it).
3. Say what looks wrong on your phone: launchers differ in how much room they give a widget.

**Not done.** An iPhone version: the rules in `core/` are ready for it, but it needs a Mac to build.

**Resume with Claude.** "Open the workoutWidget repository and read STATUS.md."

## Log
- 2026-12-26: version 2.0. Saving works again, undo on the widget, rest and next up, eight weeks, log earlier, save and load a copy, no permissions.
- 2026-04-04: rewritten for Android and iPhone at once (now in `legacy/`).
- 2026-03: first version, Android, plans and specs in `docs/superpowers`.
