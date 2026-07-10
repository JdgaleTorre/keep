# Keep

Minimal habit tracker and personal reminders for Android. No notifications, no cloud, no account. Just keep it going.

## Features

**Reminders** — tasks with a due date. Shows how long until (or how overdue) each one is. Mark done; recurring reminders reschedule from the completion date.

**Trackers** — GitHub-style contribution grid of the last 365 days. Tap to toggle today. Green square means done.

**Home screen widgets** — three of them, all reactive to the database:
- *Single task* (1×1) — one reminder, circular progress ring. Pick which one when you place it.
- *Task grid* — all reminders with their progress rings.
- *Contribution* — a tracker's 365-day grid.

**Household rotation** is designed but not built yet — the tab is present and disabled.

## Stack

Kotlin, Jetpack Compose + Material 3, Room, Glance (widgets). Coroutines and Flow throughout. No network permission, no external services. Min SDK 31.

## Build

```sh
./gradlew assembleDebug        # APK at build/outputs/apk/debug/
./gradlew installDebug         # to a connected device or emulator
```

Needs JDK 21 and an Android SDK. Point `local.properties` at yours:

```properties
sdk.dir=/path/to/Android/Sdk
```

## Layout

Single Gradle module, sources under `src/main/kotlin/`:

```
data/local/database/     Room entities, DAOs, database
data/local/repositories/ data access
ui/components/           CreateTaskSheet
ui/viewmodels/           PersonalTaskViewModel
widget/                  Glance widgets + config activity
keep/MainActivity.kt     tabs, task cards, progress math
```

## Data

Everything lives in a local SQLite file. No sync, no export yet — uninstalling the app deletes your history.
