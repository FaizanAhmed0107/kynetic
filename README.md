# Kynetic

[![Latest Release](https://img.shields.io/github/v/release/FaizanAhmed0107/kynetic?display_name=tag&sort=semver)](https://github.com/FaizanAhmed0107/kynetic/releases/latest)
[![Android](https://img.shields.io/badge/Android-10%2B%20(API%2029%2B)-3DDC84?logo=android&logoColor=white)](https://developer.android.com)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.4-7F52FF?logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![Offline First](https://img.shields.io/badge/Network-100%25%20Offline-F59E0B)](#privacy--offline-guarantee)

**Kynetic** is a private, 100% offline-first Android gym companion combining fast workout logging, a structured anatomical exercise catalogue, interactive performance & progression graphs, and a 3D/2D estimated muscle-exposure map.

---

## Download & Install

Pre-built release APKs are published on the [**GitHub Releases**](https://github.com/FaizanAhmed0107/kynetic/releases) page.

1. Download the latest `app-release.apk` from [**Releases**](https://github.com/FaizanAhmed0107/kynetic/releases/latest).
2. Open the APK on your Android device (**Android 10 / API 29 or higher**).
3. Allow installation from your browser or file manager if prompted.

> **Current version:** `1.1.0` (`versionCode = 4`) · **Application ID:** `com.kernarix.kynetic`

---

## Features

### Privacy & Offline Guarantee
- **Zero network access:** `android.permission.INTERNET` is explicitly removed in `AndroidManifest.xml`.
- **No accounts, no cloud sync, no telemetry:** All workout history, preferences, and custom exercises stay on your device.
- **Portable JSON backups:** Export and import your full training history, custom exercises, overrides, mappings, tags, and preferences using `.kynetic.json` (`kynetic-backup` schema v1) with staged validation prior to restore.

### Workout Logging
- **Instant local autosave:** Every exercise, set, drop segment, and note is persisted immediately in Room so process death or restarts never lose an active workout.
- **Clean abandon behavior:** Abandoning an in-progress workout deletes the discarded session instead of storing empty or aborted records in history or backups.
- **First-class drop sets & segments:** Add multiple `SetSegment` entries inside a single logical set (load, reps, duration, assistance, execution side) alongside warmup, working, drop, and failure set types.
- **One-handed gym-floor controls:** Inline weight steppers, one-tap previous-performance fill, and a non-blocking rest timer.
- **Canonical unit handling:** Loads are stored canonically in kilograms (`kg`) and converted cleanly at the UI boundary for `kg` or `lb` display.

### Performance Tracking & Graphs (`Progress` Tab)
- **Period-over-period percentage gains:** Compare `7D`, `30D`, `90D`, and `All Time` training volume, working sets, total reps, workout count, and average strength improvement with color-coded `%` delta badges.
- **Interactive workload timeline:** Visual bar chart tracking external volume, working sets, or total reps across adaptive weekly or session buckets with tap-to-inspect readouts.
- **Exercise progression graphs:** Interactive line & area charts for `Est. 1RM`, `Max Load`, `Session Volume`, and `Total Reps` with tap/drag point scrubbing, PR highlights, baseline-to-latest `%` gains, and variant-mixing disclosures.
- **Lift & muscle movers:** Ranked lift improvements (including bodyweight/timed rep progression) and muscle workload `%` comparisons against the prior period.

### Anatomical Exercise Catalogue
- **65 reviewed built-in exercises** seeded offline on first launch across upper body, lower body, core/trunk, and compound lifts.
- **Search & filtering:** Filter by name, alias, equipment, movement pattern, muscle group, personal tags, or favorites.
- **Rich exercise detail:** Instructions, common form mistakes, safety notes, exercise variants, and categorized muscle roles (prime movers, secondary contributors, stabilizers).
- **Customizations:** Create custom exercises, duplicate built-in movements, author custom muscle mappings, or save non-destructive overrides to built-in exercises.

### 3D & 2D Muscle Exposure Map
- **Realistic 3D human muscular system:** Lazy-loaded Filament / SceneView viewport rendering a sculpted anatomical GLB model (`human_muscular_system.glb`) with camera presets (Front, Back, Left, Right, Reset), orbit/zoom gestures, and tap-to-inspect muscle selection.
- **Synchronized 2D body map fallback:** Built-in front/back interactive 2D anatomical canvas for devices without OpenGL ES 3.0 or users who prefer 2D view.
- **Honest exposure modeling:** Estimates relative or threshold-based training exposure across custom date ranges (never fabricated EMG activation percentages), with bilateral left/right, superficial/deep layer, and isolation filters.
- **Deep muscle disclosure:** Deep muscles not separately visible on a superficial 3D mesh (such as the rotator cuff, rhomboids, transversus abdominis, and vastus intermedius) are explicitly flagged in the synchronized muscle list and detail sheet.

---

## Tech Stack

| Layer | Technologies |
| --- | --- |
| **Language & Async** | Kotlin, Coroutines, Flow |
| **UI** | Jetpack Compose (Material 3), Navigation Compose (type-safe routes) |
| **Dependency Injection** | Hilt |
| **Persistence** | Room (`exportSchema = true`), Jetpack DataStore (Preferences) |
| **Serialization** | `kotlinx.serialization` (JSON) |
| **3D Rendering** | Google Filament via [SceneView](https://github.com/SceneView/sceneview-android) (`2.3.3`) + Compose Canvas 2D fallback |
| **Testing** | JUnit 4, `kotlinx-coroutines-test`, Turbine, Room testing, Compose UI tests |

---

## Module Architecture

```text
kynetic/
├── app/                         # Application entry, Hilt DI, NavHost shell, feature screens, assets
├── core/
│   ├── common/                  # Pure Kotlin/JVM dispatchers, time provider, and unit helpers
│   ├── model/                   # Pure Kotlin/JVM shared domain models and enums
│   ├── domain/                  # Pure Kotlin/JVM calculations, analytics, and repository interfaces
│   ├── database/                # Room database, entities, DAOs, and exported schemas
│   ├── data/                    # Repository implementations, offline catalogue seeding, DataStore
│   ├── dataio/                  # Backup DTOs, JSON serialization, staged validation, migrations
│   └── designsystem/            # Light/dark theme tokens, tabular typography, heatmap palette, UI components
├── visualization/
│   └── anatomy3d/               # App-owned 3D/2D anatomy contracts, SceneView/Filament GLB adapter, procedural/2D fallback
└── docs/                        # Data dictionary, catalogue authoring, muscle mapping, backup, and 3D specs
```

---

## Building from Source

### Prerequisites
- **JDK 11+** (or Android Studio's bundled JBR)
- **Android SDK** with `compileSdk = 36` (`minSdk = 29`, `targetSdk = 36`)

### Common Gradle Commands

```bash
# Build debug APK
./gradlew :app:assembleDebug

# Build release APK (R8 minification & resource shrinking enabled)
./gradlew :app:assembleRelease

# Run all JVM unit tests across app and core modules
./gradlew testDebugUnitTest :core:common:test :core:model:test :core:domain:test :core:dataio:test :visualization:anatomy3d:test

# Run instrumented tests on a connected device/emulator
./gradlew :app:connectedDebugAndroidTest
```

> On Windows PowerShell / CMD, use `.\gradlew.bat` instead of `./gradlew`.

---

## Documentation

- [docs/IMPORT_EXPORT_FORMAT.md](./docs/IMPORT_EXPORT_FORMAT.md) — `.kynetic.json` backup envelope, schema validation, and restore policies.
- [docs/3D_ASSET_SPEC.md](./docs/3D_ASSET_SPEC.md) — Scene node contract, lazy loading, and procedural/2D fallback behavior.
- [docs/MUSCLE_MAPPING_GUIDE.md](./docs/MUSCLE_MAPPING_GUIDE.md) — Categorical contribution scale (`0–4`) and mapping rules.
