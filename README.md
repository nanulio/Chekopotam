# Habit Tracker for Android

Personal habit and one-time task tracker for the user and their acquaintances. The first version is local-only; accounts and sync are out of scope for now.

## Project status

Product scope is being shaped. `MVP.md` records the first version. The Compose app persists entries, schedule versions, completion history, archive status, palette colors, and pictograms for habits and tasks in Room; the selected theme is stored with Preferences DataStore. It has month calendars, per-entry calendars, range marking, future tasks, and light/dark themes. Real notifications are not implemented yet. Room migrations from schema version 1 through 3 were exercised on the Android 37 emulator with existing records still present.

## Proposed Android stack

- Kotlin and Jetpack Compose for the Android app and screens.
- Room 2.8 for structured local data.
- Preferences DataStore for the selected theme mode.
- Android local notifications, with permission requested only when the user enables reminders.

## Opening the project

The build files target Android Gradle Plugin 9.5, Gradle 9.6, Android SDK 37, and JDK 17+. The Gradle Wrapper is included. In Android Studio, open this project folder and run the `app` configuration on an emulator or connected Android device. The debug APK is at `app/build/outputs/apk/debug/app-debug.apk`.
