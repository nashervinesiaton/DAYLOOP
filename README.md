<p align="center">
  <img src="app/src/main/res/drawable-nodpi/dayloop_icon_art.jpg" alt="DAYLOOP logo" width="160">
</p>

<h1 align="center">DAYLOOP</h1>

<p align="center">
  A thoughtful daily planner for turning priorities into steady progress.
</p>

DAYLOOP is an Android productivity app for organizing tasks, planning your schedule, and reflecting on how your time is spent. It combines a calm, colorful interface with local-first task storage and flexible reminder controls.

## Features

- **Home dashboard** — See your day, task progress, and what to focus on next.
- **Task management** — Create and edit tasks with categories, priorities, estimated durations, subtasks, energy, and scheduling flexibility.
- **Planner** — Browse tasks by month, week, or day. Choose whether your week starts on Monday or Sunday.
- **Flow Engine** — Get task suggestions based on available time, energy, priority, and deadlines.
- **Focus sessions** — Start a focused work session for a task and record actual time spent.
- **Reflection Loop** — Review completion, postponement, and duration history with weekly summaries.
- **Reminders and deadline alerts** — Set task reminders independently from deadline alerts; eligible alerts can be restored after device events.
- **Personal settings** — Choose Light, Dark, or System appearance, date and time formats, week start, and a default duration for new tasks.
- **Local persistence** — Tasks and their activity history are stored on-device.

## Tech stack

- Kotlin and Jetpack Compose
- Room 3 with KSP
- Coroutines and Flow
- DataStore Preferences
- Android AlarmManager and notification channels

## Requirements

- Android Studio with the Android SDK for API 37
- JDK supported by the project’s Gradle wrapper
- Android 8.0 (API 26) or newer to run the app

The project uses Gradle 9.6.0, Android Gradle Plugin 9.5.3, and Kotlin 2.2.10. Dependency versions and aliases are maintained in [`gradle/libs.versions.toml`](gradle/libs.versions.toml).

## Build and run

1. Clone the repository:

   ```bash
   git clone https://github.com/<YOUR-USERNAME>/DAYLOOP.git
   cd DAYLOOP
   ```

   Replace `<YOUR-USERNAME>` with the GitHub account or organization that hosts the repository.

2. Open the project in Android Studio and allow Gradle sync to finish.

3. Select the `app` run configuration and launch it on a device or emulator running Android 8.0 or newer.

To build a debug APK from a terminal:

```bash
# macOS / Linux
./gradlew :app:assembleDebug

# Windows
gradlew.bat :app:assembleDebug
```

The APK is written to `app/build/outputs/apk/debug/app-debug.apk`.

## Run tests

```bash
# Unit tests
./gradlew :app:testDebugUnitTest

# Instrumentation tests (requires a connected device or emulator)
./gradlew :app:connectedDebugAndroidTest
```

On Windows, use `gradlew.bat` instead of `./gradlew`.

## Project structure

```text
app/src/main/java/com/nash/dayloop/
├── data/          Room database, repositories, settings, reminders, and reflection calculations
├── notifications/ Notification channels, permissions, and notification delivery
└── ui/            Compose screens, components, task state, and DAYLOOP theme
```

Task screens share a task state holder backed by `TaskRepository` and Room. Room exposes task and activity data through Flow; reminder and deadline-alert coordinators use the existing AlarmManager scheduling path. Appearance and personal preferences are stored separately with DataStore.

## Permissions

Android notification permission is requested when the user enables notifications. Exact-alarm access is subject to Android’s system settings and restrictions. Users can manage app notification channels and alarm access in Android Settings.
