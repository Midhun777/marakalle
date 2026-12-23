# Marakalle — മറക്കല്ലേ

> **Never Forget What Matters.**

Marakalle (**മറക്കല്ലേ**) is a local-first, offline-capable Android reminder and task manager crafted with a refined **Modern Retro + Neo-Brutalism** design system, dependable `AlarmManager`-backed scheduling, multi-time daily reminders, custom notification sounds with Android O+ channel rotation, and authentic Malayalam brand typography.

## Features

- **Home Dashboard** — Time-aware greeting, today's focus summary card with completion progress, pending & completed task counters, upcoming reminders with retro tabular clock numerals and ringed pill toggles, and quick task check-offs.
- **Reminders** — Search, status filters (`All`, `Upcoming`, `Paused`, `Completed`), category filters, pause/resume switches, mark complete/reopen, delete with Undo.
- **Multi-Time Reminder Editor** — Add multiple independently configurable daily/recurring schedules to a single reminder (e.g., *Daily Medicine* at 8:00 AM, 6:00 PM, 9:00 PM), repeat rules (`Never`, `Every day`, `Every week`, `Every month`, `Custom days`, `Every N days`), start/end dates, per-reminder custom sound override, live notification preview, and a 3× Medicine quick preset.
- **Tasks** — Clean to-do manager with `All`, `Today`, `Upcoming`, and `Completed` tabs, search, category filters, overdue badges, optional reminder alert times, notes, priority pills, and undoable delete.
- **Custom Notification Sound** — System document picker (`audio/*`) with persistent URI permissions, format validation (MP3, WAV, OGG, M4A, AAC, FLAC), missing-file detection, live Preview/Stop player, Restore Default, and versioned notification channel rotation so sound changes take effect immediately on Android 8+.
- **Settings & Reliability** — Light, Dark, and System Default themes, 24-hour clock toggle, runtime notification permission & exact alarm status checks, battery optimization guidance, vibration toggle (channel-aware), snooze duration selector, test notification sender, default preferences, and About Marakalle.

## Architecture

- **UI:** Kotlin, Jetpack Compose, Material 3 primitives themed via custom Marakalle design tokens (`Space Grotesk`, `Plus Jakarta Sans`, `Noto Sans Malayalam` bundled locally in `res/font/`).
- **Navigation:** Navigation Compose with a floating Neo-Brutalist 4-tab bottom bar + Reminder Editor route.
- **Persistence:** Room Database (`categories`, `reminders`, `reminder_schedules`, `tasks`, `fired_occurrences`) with schema export + Preferences DataStore. Zero network permissions, zero accounts, zero tracking.
- **Notification Engine:** `AlarmManager` with deterministic `PendingIntent` URIs, `setExactAndAllowWhileIdle` (falling back honestly to `setAndAllowWhileIdle` if exact alarms are denied), `FiredOccurrenceEntity` deduplication ledger, `Done`/`Snooze` notification actions, and `BootReceiver` recovery across device restarts, app updates, timezone changes, and clock changes.

## Requirements & Build

- **JDK:** 21 (or 17)
- **Android SDK:** API 35 (`compileSdk = 35`, `targetSdk = 35`, `minSdk = 26`)

```bash
# Run unit tests and build debug APK
./gradlew testDebugUnitTest assembleDebug

# Build minified release APK (signed locally with debug keystore unless overridden)
./gradlew assembleRelease
```

On Windows PowerShell:

```powershell
.\gradlew.bat testDebugUnitTest assembleDebug
.\gradlew.bat assembleRelease
```

Generated APKs:
- Debug: `app/build/outputs/apk/debug/app-debug.apk`
- Release: `app/build/outputs/apk/release/app-release.apk`

Install to a connected device or emulator:

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```
