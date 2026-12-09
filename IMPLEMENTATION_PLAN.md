# Kynetic — Phased Implementation Plan

> **Source blueprint:** [Kynetic_Project_Plan.md](./Kynetic_Project_Plan.md)  
> **Primary stack:** Kotlin, Jetpack Compose (Material 3), Room, DataStore, Hilt, `kotlinx.serialization`, Google Filament via SceneView  
> **Core constraint:** 100% offline-first (no `INTERNET` permission), canonical kg storage, categorical muscle exposure estimates (never activation percentages), and release-blocking JSON backup round-trip safety.

---

## Architecture & Module Map

```text
kynetic/
├── app/                         # Application entry, MainActivity, AppNavHost, assets/
├── core/
│   ├── common/                  # Result wrappers, ID types, clock/date utilities (pure Kotlin/JVM)
│   ├── model/                   # Domain models & enums (pure Kotlin/JVM, zero Android imports)
│   ├── domain/                  # Use cases, analytics/exposure calculators, repo interfaces (pure Kotlin/JVM)
│   ├── database/                # Room database, entities, DAOs, migrations, schema exports
│   ├── data/                    # Repository implementations, asset seeding, DataStore preferences
│   ├── dataio/                  # Backup DTOs, JSON serialization, staged validator, migrations
│   └── designsystem/            # Theme tokens, tabular typography, heatmap palette, shared UI components
├── feature/                     # Feature UIs & ViewModels (isolated from each other & from Room)
│   ├── dashboard/
│   ├── workout/
│   ├── exercise-library/
│   ├── exercise-detail/
│   ├── history/
│   ├── muscle-map/
│   └── settings/
├── visualization/
│   └── anatomy3d/               # App-owned 3D contract, SceneView/Filament adapter, procedural fallback
└── docs/                        # Data dictionary, authoring, mapping, backup, and 3D asset specs
```

**Dependency rules:**
- `:core:model`, `:core:domain`, and `:core:common` are pure Kotlin/JVM modules (`android.*` / `androidx.*` forbidden).
- Feature modules depend only on `:core:model`, `:core:domain`, `:core:designsystem`, and `:core:common` (never on `:core:database` or sibling feature modules).
- `:visualization:anatomy3d` consumes domain-provided `MuscleRenderState` only; it never computes exposure or reads Room directly.

---

## Phase 0 — Project Foundation, Build System & App Shell

**Goal:** Replace the initial Views template with a modular Compose + Hilt + Room + DataStore foundation and working navigation/test infrastructure.

### Steps
1. **Gradle & Version Catalog**
   - Create `gradle/libs.versions.toml` and migrate hardcoded dependencies from `app/build.gradle.kts` and `build.gradle.kts`.
   - Pin compatible versions for AGP 9.x (built-in Kotlin), Kotlin JVM/Compose/Serialization plugins, KSP, Compose BOM, Navigation Compose (type-safe routes), Hilt, Room, DataStore, `kotlinx-serialization-json`, and test libraries (`junit`, `kotlinx-coroutines-test`, `turbine`, Room testing, Compose UI test).
   - Keep `android.permission.INTERNET` absent from `app/src/main/AndroidManifest.xml`.
2. **Module Scaffolding**
   - Register `:core:common`, `:core:model`, `:core:domain`, `:core:database`, `:core:data`, `:core:dataio`, `:core:designsystem`, `:visualization:anatomy3d`, and `:feature:*` modules in `settings.gradle.kts`.
3. **Design System & Compose Shell**
   - Implement dark (`#0E1013` bg, `#16191E` surface, `#1E2229` elevated, `#2A2F38` border, `#F59E0B` accent) and light color tokens, tabular-numeral (`tnum`) numeric styles, and heatmap palette tokens in `:core:designsystem`.
   - Build shared components: `KyneticTopBar`, `KyneticBottomBar`, `SectionHeader`, `EmptyState`, `ErrorState`, `ConfirmActionDialog`.
   - Convert `MainActivity` to `ComponentActivity` with `enableEdgeToEdge()`, add `KyneticApplication` (`@HiltAndroidApp`), remove unused XML boilerplate, and wire `AppNavHost` with 5 primary destinations (**Home**, **Workout**, **Exercises**, **Muscles**, **History**) + **Settings**.
4. **Persistence Skeleton & Docs**
   - Create `KyneticDatabase` skeleton (`exportSchema = true`) with an initial health-check entity/DAO and `UserPreferencesDataStore` (`weightUnit`, `themeMode`, `includeWarmupsInExposure`, `heatmapScaleMode`).
   - Add initial `docs/` stubs (`DATA_DICTIONARY.md`, `CATALOGUE_AUTHORING_GUIDE.md`, `MUSCLE_MAPPING_GUIDE.md`, `IMPORT_EXPORT_FORMAT.md`, `3D_ASSET_SPEC.md`).

### Acceptance Criteria
- Project syncs and builds cleanly offline.
- 5-tab navigation + Settings route work end-to-end.
- A sample Room/DataStore Flow is observed by a Compose screen via ViewModel + Repository.
- Unit and UI/Room test runners execute and pass.

---

## Phase 1 — Anatomy & Exercise Catalogue Foundation

**Goal:** Establish the hierarchical anatomy catalogue, exercise catalogue, mapping schema, offline asset seeding, and Exercise Library/Detail screens.

### Steps
1. **Domain Models & Repository Contracts (`:core:model`, `:core:domain`)**
   - Define `BodyRegion`, `MuscleGroup`, `Muscle` (`parentId`, `anatomicalLevel`, `sideMode`, `depthLayer`, `isVisibleIn3D`, `meshNodeIds`), `Equipment`, `MovementPattern`, `ExerciseCategory`, `Exercise`, `ExerciseAlias`, `ExerciseVariant`, `MappingSource`, and `ExerciseMuscleMapping` (0–4 categorical contribution scale, `confidence`, `rationale`, `conditions`, `reviewStatus`, `revision`).
   - Define `ExerciseRepository` and `AnatomyRepository` interfaces.
2. **Pilot Catalogue Assets & Integrity Validator**
   - Create JSON schemas and seed files under `app/src/main/assets/catalogue/`:
     - `body_regions.json`, `muscle_groups.json`, `muscles.json`, `equipment.json`, `movement_patterns.json`, `exercise_categories.json`, `exercises.json`, `exercise_muscle_mappings.json`, `mapping_sources.json`, `catalogue_manifest.json`.
   - Author a **reviewed 20–30 exercise pilot catalogue** across chest, back, shoulders, arms, legs, core, and compound lifts.
   - Implement an automated **Catalogue & Mesh-Reference Validator** (executed in JVM tests) verifying valid IDs, no unpublished `draft` mappings, and valid `meshNodeIds` or explicit `isVisibleIn3D = false`.
3. **Room Entities, Indices & Idempotent Seeder (`:core:database`, `:core:data`)**
   - Create relational tables with foreign keys, lookup indices (`exercise.name`, `exercise.slug`, `exercise_alias`, mappings), and `catalogue_metadata` checksum/version tracking.
   - Seed built-in catalogue transactionally on first launch and support idempotent upgrades without touching user tables.
4. **Exercise Library & Detail Screens (`:feature:exercise-library`, `:feature:exercise-detail`)**
   - Offline search by name, alias, equipment, target muscle, or movement pattern; filter chips; alphabetical/recent sort; loading/empty/error states.
   - Exercise Detail displaying aliases, equipment, ordered execution steps, conservative safety notes, variations, favorites/notes, and target muscles separated into **Prime movers**, **Strong/Moderate contributors**, and **Stabilizers**.

### Acceptance Criteria
- App launches and seeds the pilot catalogue in airplane mode.
- Catalogue and mesh-reference validator tests pass.
- Exercise Library search/filter and Exercise Detail work offline with zero hardcoded UI lists.

---

## Phase 2 — Workout Logging Core & Active Session Recovery

**Goal:** Deliver fast, one-handed gym-floor logging with first-class multi-segment drop sets and crash/restart durability.

### Steps
1. **Workout Domain & Relational Persistence**
   - Model `WorkoutSession` (timestamps, local date/timezone, status `IN_PROGRESS`/`COMPLETED`/`ABANDONED`, notes), `WorkoutExerciseEntry` (order, `exerciseNameSnapshot`, `variantId`, `mappingRevisionSnapshot`), `PerformedSet` (`setNumber`, `setType`, `isCompleted`, optional `rpe`/`rir`, `restSecondsAfter`), and `SetSegment` (`segmentIndex`, canonical `loadKg`, `loadKind`, nullable `reps`/`durationSeconds`/`distance`, `side`).
   - Implement Room entities, foreign keys, indices, and transactional DAOs.
2. **Session Lifecycle, Autosave & Boundary Unit Conversion**
   - Implement Start, Resume, Finish, Abandon, and Edit Completed Workout use cases.
   - Persist every set/segment mutation immediately in Room transactions so process death never loses active workout data.
   - Store all external loads canonically in kilograms; convert kg/lb only at the UI boundary.
3. **Active Workout & Home Dashboard UI (`:feature:workout`, `:feature:dashboard`)**
   - Build inline `SetEntryRow` (≥48dp touch targets, tabular numerals, ±2.5 kg steppers, one-tap previous-session suggestion, collapsed optional RPE/RIR).
   - Build inline nested `SetSegmentEditor` ("Add drop segment" vs "Add set") supporting add, remove, and reorder inside one logical set.
   - Add an unobtrusive, non-blocking rest timer.
   - Wire Home Dashboard with today's date, Start/Resume Workout action, recent session summary, and weekly training consistency (no fabricated empty-state stats).

### Acceptance Criteria
- Complete workouts with ordinary sets, multi-segment drop sets, bodyweight, and timed work log smoothly offline.
- Force-closing and relaunching the app recovers the in-progress session intact.
- Completed workouts can be edited without breaking references or duplicating records.

---

## Phase 3 — History, Analytics Engine & Exposure Calculations

**Goal:** Implement deterministic pure-Kotlin analytics and muscle exposure calculations, plus History and Analytics views.

### Steps
1. **Pure Kotlin Exposure & Analytics Engine (`:core:domain`)**
   - Implement `MuscleExposureCalculator`:
     - Contribution weights: `0 -> 0.00`, `1 -> 0.25`, `2 -> 0.50`, `3 -> 0.75`, `4 -> 1.00`.
     - Warm-up sets = `0.0` by default (configurable reduced multiplier in settings).
     - Multi-segment drop/progressive set = **1 logical set-equivalent** by default.
     - Neutral `1.0` effort modifier default; explicit unilateral rule preventing double-counting.
     - Historical lookup using each entry's `mappingRevisionSnapshot`.
   - Implement **Relative to selected period** and **Consistent scale** normalizers producing qualitative bands (`No recorded exposure`, `Low`, `Moderate`, `High`, `Very high`).
   - Implement `VolumeLoadCalculator` (`load × reps` for externally loaded segments only), `PersonalRecordCalculator` (with variant caveats), `TrainingFrequencyCalculator`, and period-over-period comparisons.
2. **History & Analytics UI (`:feature:history`)**
   - Implement Day, Week, Month, and Custom `DateRangeSelector`.
   - Build fast date-grouped workout list, session/exercise/segment drill-down, exercise-specific performance trends, and edit/duplicate/delete actions with confirmation dialogs.
   - Label all muscle metrics explicitly as **Estimated training exposure** (never activation percentages).

### Acceptance Criteria
- Unit tests verify deterministic results across date/timezone boundaries, warm-up rules, drop-set equivalence, unilateral counting, and unit conversions.
- Empty and incomplete periods show clear non-misleading states.

---

## Phase 4 — 3D Anatomy Viewer, Heatmap & 2D Fallback

**Goal:** Deliver the interactive 3D muscle map backed by a licensed, segmented GLB asset, with a synchronized 2D/list fallback.

### Steps
1. **3D Asset Acquisition, Licensing & Manifest**
   - Verify redistribution, modification, and attribution terms for `human_muscular_system.glb`; document in `docs/3D_ASSET_SPEC.md`.
   - Author `anatomy_3d_manifest.json` linking canonical `MuscleId`s to stable GLB node IDs (`muscle.<id>.left`, `muscle.<id>.right`).
   - Build a procedural primitive anatomy fallback using the same node-naming contract for early integration and automated tests.
2. **Rendering Contract & SceneView/Filament Adapter (`:visualization:anatomy3d`)**
   - Define an app-owned renderer contract accepting `Map<MuscleId, MuscleRenderState>` (`exposureBand`, `isSelected`, `isVisible`, `dataState`, `confidenceLevel`).
   - Load the GLB lazily and asynchronously when opening the Muscles screen (never at cold app startup).
   - Index renderable nodes/material instances once on load; update material colors in-place when date ranges or filters change without recreating the scene or resetting camera position.
   - Support 360° orbit drag, pinch-zoom, tap raycast selection, camera presets (Front, Back, Left, Right, Reset), isolate mode, side toggle (Left/Right/Both), superficial/deep layer toggle, and explicit lifecycle disposal.
3. **Muscle Map Screen & 2D Fallback (`:feature:muscle-map`)**
   - Pair the 3D viewport with date-range & scale-mode controls, an always-visible text-labelled `HeatmapLegend`, and a synchronized searchable muscle list.
   - Build `MuscleDetailSheet` showing anatomical name, parent group, estimated exposure band, contributing sets, sessions, contributing exercises sorted by exposure, confidence, provenance caveat, and explicit disclosure for `not_mapped`, `not_separately_visualized`, or shared-mesh proxies.
   - Build a 2D front/back vector fallback sharing the exact same canonical muscle IDs and exposure state.

### Acceptance Criteria
- Automated manifest and missing-node fallback tests pass without crashes.
- Selecting a muscle in 3D or the list stays synchronized; camera position persists across date-range changes.
- Only intended regions highlight where segmented; 2D/list fallback exposes full functionality.
- Acceptable frame rate and memory behavior verified on a physical mid-range device.

---

## Phase 5 — Full JSON Backup/Restore & Custom Catalogue Management

**Goal:** Enable complete, verifiable `.kynetic.json` backup/restore and non-destructive user exercise/mapping customization.

### Steps
1. **Versioned Backup Format & Staged Validator (`:core:dataio`)**
   - Define `schemaVersion = 1` (`format = "kynetic-backup"`) pretty-printed UTF-8 JSON DTOs and document in `docs/IMPORT_EXPORT_FORMAT.md`.
   - Include preferences, custom exercises/variants/overrides, custom mappings, favorites, tags, complete workout sessions/entries/sets/segments, and mapping snapshot references.
   - Implement staged validation (file size, JSON syntax, format ID, schema version, required fields, referential integrity, numeric/timestamp bounds, duplicate IDs) and schema migration hooks.
2. **SAF Export/Import & Safe Restore (`:feature:settings`)**
   - Integrate `ActivityResultContracts.CreateDocument("application/json")` and `OpenDocument()` plus **Copy raw JSON**; show success only after stream flush/close.
   - Display a staged import preview (counts + warnings) and let the user choose **Merge** or **Replace User Data**.
   - Create an internal recovery snapshot before destructive replacement, commit inside a single Room transaction, and deterministically rebuild derived PRs/summaries.
3. **Custom Exercises, Variants & Non-Destructive Overrides**
   - Wire user-owned tables (`custom_exercise`, `user_exercise_override`, `custom_mapping`, `exercise_favorite`, `user_tag`) merged with built-in catalogue queries in repositories.
   - Build a structured editor to create custom exercises, duplicate built-in exercises, customize aliases/instructions, and edit muscle mappings without modifying bundled JSON assets.

### Acceptance Criteria (Release Blocker)
- Full round-trip test passes: export → clean database → import → 100% parity across sessions, segments, dates, units, custom exercises, overrides, and mappings.
- Malformed JSON and unsupported future `schemaVersion` values fail safely leaving live data unchanged.
- Both Merge and Replace User Data modes obey their conflict rules.

---

## Phase 6 — Catalogue Expansion, Polish, Profiling & Release Hardening

**Goal:** Expand reviewed content, refine accessibility and dark/light UI, verify database migrations and device performance, and finalize release checks.

### Steps
1. **Catalogue Expansion**
   - Expand from the 20–30 pilot to **60–100 reviewed exercises** with sources, rationales, confidence levels, variant overrides, and 3D highlight verification.
2. **Design Polish, Accessibility & Settings Completeness**
   - Audit light/dark contrast, color-vision safety (text/icon cues alongside every color state), 48dp+ touch targets, TalkBack semantics, and tabular numeric alignment.
   - Complete Settings features: optional bodyweight, local backup reminder, about/versions/licence notices, and double-confirmed database reset.
   - Add concise first-run onboarding explaining offline storage, backup ownership, and estimated training exposure.
3. **Profiling, Migration Tests & Release Verification**
   - Add Room migration tests across all schema versions.
   - Profile cold startup, exercise search, history aggregation, and 3D memory/battery usage on physical hardware.
   - Verify release R8/ProGuard rules, app icon/splash, and confirm zero `INTERNET` permission in the final merged manifest.
