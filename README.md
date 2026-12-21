# TraceBack

TraceBack is an Android app for keeping track of your belongings. Record where you stored, borrowed, or lost an item, attach photos, set reminders, and see the full history of every move — all stored locally on the device.

## Features

- **Item tracking** — name, location, description, category, and photo per item.
- **Status workflow** — items are `Stored`, `Available`, `Borrowed`, or `Lost`.
- **Categories** — user-defined categories with icons.
- **Reminders** — scheduled notifications (with exact-alarm support where permitted) and optional actions.
- **History** — item location changes and a log of triggered notifications.
- **Dashboard** — statistics and an overview of lost items on the Home tab.
- **Images** — thumbnails, full-screen zoomable viewer, and a global photo viewer.
- **Backup & restore** — export/import all data as JSON, optionally password-encrypted.
- **In-app updates** — checks GitHub Releases for a newer build and installs it.

## Screens

The bottom navigation exposes four tabs:

| Tab | Purpose |
| --- | --- |
| Home | Dashboard statistics, lost-item overview, and the item list |
| History | Item location history and notification history |
| Reminders | Create, edit, complete, and delete reminders |
| Settings | Backup/import, notification preferences, and app updates |

## Tech stack

- **Kotlin** + **Jetpack Compose** (Material 3)
- **Room** for persistence, with **KSP** for code generation
- **Kotlinx Serialization** for backup JSON
- **Lifecycle ViewModel** for state
- Gradle Kotlin DSL, `minSdk 26`, `targetSdk 37`
- Application ID: `com.traceback.app`

## Project structure

```
app/src/main/java/com/traceback/app/
├── MainActivity.kt            # Compose UI, navigation, screens
├── data/
│   ├── entity/                # Room entities (Item, Category, Reminder, history)
│   ├── dao/                   # Room DAOs
│   ├── database/              # Database + provider
│   ├── repository/            # ItemRepository
│   ├── backup/                # Export, import, validation, AES-256-GCM crypto
│   └── image/                 # On-disk image storage
├── notification/              # Reminder scheduling, receivers, settings
├── ui/                        # Reusable Compose components (viewer, stats, etc.)
├── update/                    # GitHub Releases updater
└── viewmodel/                 # ItemViewModel + factory
```

## Building

Requirements: JDK and the Android SDK.

```bash
# Debug build
./gradlew assembleDebug

# Unit tests
./gradlew testDebugUnitTest

# Release build
./gradlew assembleRelease
```

The debug APK is written to `app/build/outputs/apk/debug/`.

## Release signing

Release signing is configured from Gradle properties (kept outside version control):

| Property | Description |
| --- | --- |
| `TRACEBACK_STORE_FILE` | Path to the keystore file |
| `TRACEBACK_STORE_PASSWORD` | Keystore password |
| `TRACEBACK_KEY_ALIAS` | Key alias |
| `TRACEBACK_KEY_PASSWORD` | Key password |

`TRACEBACK_VERSION_CODE` and `TRACEBACK_VERSION_NAME` optionally override the version.
If the signing properties are absent, the release build is produced unsigned.

## CI

`.github/workflows/android.yml` builds debug + unit tests on every push and pull request to `master`. On push it also builds a signed release (when signing secrets are configured) and publishes a GitHub Release, which the in-app updater consumes.

## Backup format

Backups are a `TraceBackBackup` JSON snapshot (current schema version `2`) containing items, categories, item history, reminders, and notification history. Encrypted backups wrap the JSON in an envelope using PBKDF2-HMAC-SHA256 key derivation and AES-256-GCM.
