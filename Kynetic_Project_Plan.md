# Kynetic — Project Plan

> **Product name:** Kynetic  
> **Document type:** Product requirements, product design, technical architecture, data specification, UX specification, and implementation roadmap  
> **Status:** Consolidated implementation blueprint  
> **Primary platform:** Android  
> **Primary stack:** Kotlin, Jetpack Compose, Room, and Google Filament through SceneView  
> **Core promise:** A private, offline-first gym companion that records training precisely and turns workout history into an anatomically detailed, explorable map of estimated muscle-training exposure.

---

## 1. Product Overview

Kynetic is a native Android gym companion for people who want more than a basic workout log. It connects four capabilities into one coherent product:

1. **An offline exercise library** covering common free-weight, machine, cable, and bodyweight exercises, with searchable names, aliases, equipment, instructions, and variations.
2. **Precise workout logging** for exercises, sets, reps, load, effort, rest, and variable-load set structures such as drop sets, pyramid sets, and other multi-segment sets.
3. **A structured anatomical catalogue** that maps exercises to individual muscles and supported anatomical regions, including muscle heads where the underlying evidence and 3D asset justify that distinction.
4. **A 3D muscle map and training analytics** that show how logged training is associated with different muscles over daily, weekly, monthly, and custom date ranges.

All core functionality must work without an account, internet connection, subscription, or remote service. The app should be useful immediately after installation and remain fully usable in airplane mode.

### 1.1 Product principles

- **Offline-first and local-only:** Exercise data, anatomy data, the 3D model, workout records, and calculations are available locally. The MVP must not depend on a network service.
- **User-owned data:** Users can export and restore their complete workout history and custom catalogue data in a readable, documented format.
- **Anatomical specificity without false precision:** Track individual muscles and regions wherever the evidence and model support them. Do not claim to measure literal muscle activation from a workout log.
- **Data-driven catalogue:** Exercise definitions, equipment, anatomy, and exercise-to-muscle mappings live in structured data, not in UI code.
- **Fast gym-floor logging:** Common logging actions must take very few taps and must not require leaving the active workout.
- **Modular and testable:** UI, domain calculations, persistence, and 3D rendering have clear boundaries.
- **Progressive detail:** The main interface stays easy to scan, while exercise details, anatomical information, and analytics are available on demand.
- **No unnecessary AI presentation:** Kynetic is a training tool, not an AI assistant or social network. Avoid AI branding, chat-style interfaces, and decorative futuristic effects.

### 1.2 Scientific and product limitation

Kynetic cannot determine the exact muscle activation of an individual user from an exercise name and a workout log. Muscle activity varies with anatomy, technique, range of motion, fatigue, setup, grip, equipment, load, and individual biomechanics. Direct measurement requires appropriate measurement equipment and a validated protocol; even EMG does not provide a universal, exact percentage of an entire muscle being activated.

The app must therefore distinguish two things:

- **Exercise contribution mapping:** A curated description of the muscles that are expected to contribute to a particular exercise and setup.
- **Estimated training exposure:** A score calculated from the user's logged sets and the exercise contribution mapping over a selected period.

Use labels such as **Prime mover**, **Strong synergist**, **Moderate contributor**, **Stabilizer**, **Not meaningfully targeted**, and **Estimated training exposure**. Never describe a database-derived score as an exact activation percentage, a direct physiological measurement, or a medical result.

The interface can still be highly specific: it should show which anatomical structures the curated mapping associates with an exercise, the confidence and rationale behind that mapping, and the workout records that contributed to the user's exposure score.

---

## 2. Goals, Non-Goals, and Release Criteria

### 2.1 Goals

- Provide a useful built-in exercise library without requiring internet access or initial manual setup.
- Map an exercise to multiple individual muscles or anatomical regions with different contribution roles.
- Reuse each muscle record across many exercises rather than duplicating anatomy definitions.
- Log conventional sets and compound set structures containing multiple load/repetition segments.
- Preserve performed sets as structured data that can be edited and queried later.
- Calculate workout, performance, and muscle-exposure summaries over arbitrary date ranges.
- Display muscle-specific exposure on a rotatable, selectable 3D body model.
- Support exercise variants, custom exercises, and user-controlled mapping overrides.
- Export and import all user-created and user-recorded data safely.
- Remain useful on devices with no network connection.

### 2.2 Non-goals for the first release

The first release should not be delayed by:

- Social feeds, followers, leaderboards, public profiles, or workout sharing.
- Accounts, mandatory cloud synchronization, or subscriptions.
- AI-generated workout plans or a conversational assistant.
- Medical diagnosis, injury detection, rehabilitation prescriptions, or clinical recommendations.
- Camera-based pose estimation or automatic exercise recognition.
- Claims about literal muscle force, motor-unit recruitment, or physiological activation percentages.
- A complete atlas of every microscopic or deep anatomical structure.
- Nutrition, calorie, or meal tracking.
- Wearable integrations or a companion watch app.

These may be evaluated later as independent enhancements. They must not become dependencies for offline workout logging, the exercise catalogue, or the muscle map.

### 2.3 MVP success criteria

The MVP is successful when a user can:

1. Install and launch Kynetic in airplane mode.
2. Search and inspect the bundled exercise library.
3. Start a workout, add exercises, and log load, reps, and sets.
4. Record a drop/progressive set with multiple load-and-rep segments inside one logical set.
5. Edit an incorrectly entered set and review a completed workout.
6. Close and reopen the app without losing an active workout.
7. View daily, weekly, monthly, and custom-range history and analytics.
8. Rotate and zoom the 3D body, select a muscle, and inspect its estimated exposure for the selected period.
9. See a muscle or supported anatomical region highlighted without unnecessarily coloring an entire broad muscle group.
10. Inspect which logged exercises contributed to a selected muscle's score.
11. Export a complete backup, reinstall or clear app data, and restore workouts and custom data from that backup.
12. Create or customize an exercise and its mapping through a structured editor.
13. Continue to inspect anatomy and analytics through a 2D/list fallback if 3D rendering is unavailable.

---

## 3. Platform and Technology Stack

### 3.1 Platform strategy

Build Android first. A native implementation is well suited to a phone used between sets and provides reliable local persistence, file handling, and responsive touch interactions. Keep business rules independent of Android UI wherever practical so another client could be built later without rewriting the calculations.

### 3.2 Recommended stack

| Area | Technology | Responsibility |
|---|---|---|
| Language | Kotlin 2.x | Application and domain implementation |
| Async/state | Coroutines and `StateFlow` | Background work and observable state |
| UI | Jetpack Compose + Material 3 components | Native interface and reusable UI |
| Navigation | Jetpack Navigation Compose with type-safe routes | App-level navigation |
| Architecture | Feature-first modularization with clean boundaries | Separate presentation, domain, data, and rendering |
| Local database | Room over SQLite | Catalogue cache, relationships, and workout history |
| Preferences | DataStore | Units, theme, user options, and other key/value settings |
| Serialization | `kotlinx.serialization` JSON | Catalogue parsing and backup serialization |
| 3D rendering | SceneView backed by Google Filament | Render and interact with segmented GLB anatomy assets |
| 3D format | glTF 2.0 / GLB | Anatomical meshes, materials, and stable node names |
| Dependency injection | Hilt | Dependency construction and module wiring |
| File handling | Android Storage Access Framework (SAF) | User-selected backup import and export destinations |
| Tests | JUnit, `kotlinx-coroutines-test`, Turbine, Room tests, Compose UI tests | Domain, persistence, UI, and integration coverage |

**Version policy:** Use compatible stable releases available when implementation begins. Pin versions in `gradle/libs.versions.toml`; do not copy old SceneView examples or hard-code versions from this document. Verify the current SceneView API, Android Gradle Plugin, Kotlin, Compose BOM, Room, and Hilt compatibility before integration. Set the minimum Android API during project setup (API 26 is a reasonable initial baseline) and set the target SDK to the current Play-required level at release time.

Useful technical references:

- Android Room: https://developer.android.com/training/data-storage/room
- Room releases: https://developer.android.com/jetpack/androidx/releases/room
- Kotlin serialization: https://kotlinlang.org/docs/serialization.html
- SceneView documentation: https://sceneview.github.io/docs/3d-ar-library/
- SceneView model formats: https://sceneview.github.io/docs/formats/

### 3.3 Build and dependency rules

- Use a Gradle version catalog and pin compatible dependency versions.
- Keep the 3D library behind an app-owned rendering interface so it can be replaced without rewriting anatomy or analytics logic.
- Avoid adding libraries for functionality already covered by the selected stack.
- Record relevant library licences, telemetry behavior, and any network requirements.
- The MVP must not request the Android `INTERNET` permission. Any future network feature must be optional, separately designed, and must not make core workflows depend on connectivity.

---

## 4. Application Architecture

### 4.1 Architectural boundaries

Use a feature-first architecture with clean separation:

- **Presentation:** Compose screens, UI state, ViewModels/state holders, and screen-specific components.
- **Domain:** Pure Kotlin models, use cases, validation, analytics calculations, and repository interfaces.
- **Data:** Room entities/DAOs, repository implementations, catalogue seed loading, and persistence mappings.
- **Data I/O:** Backup DTOs, serialization, schema validation, migrations, and SAF integration at the Android boundary.
- **3D presentation adapter:** Model loading, mesh lookup, camera controls, raycasting, material changes, and renderer lifecycle management.

A Compose screen must not issue raw SQL or call Room DAOs directly. UI events should flow through a ViewModel or state holder to a use case/repository.

### 4.2 Suggested project structure

```text
kynetic/
├── app/
│   └── src/main/
│       ├── AndroidManifest.xml
│       ├── assets/
│       │   ├── catalogue/
│       │   │   ├── muscles.json
│       │   │   ├── body_regions.json
│       │   │   ├── muscle_groups.json
│       │   │   ├── exercises.json
│       │   │   ├── exercise_muscle_mappings.json
│       │   │   ├── equipment.json
│       │   │   └── catalogue_manifest.json
│       │   ├── models/
│       │   │   └── human_muscular_system.glb
│       │   └── exercise_images/
│       └── kotlin/.../
│           ├── KyneticApplication.kt
│           ├── MainActivity.kt
│           └── navigation/AppNavHost.kt
├── core/
│   ├── model/                 # Pure Kotlin shared models and enums
│   ├── domain/                # Pure Kotlin use cases, rules, and repository interfaces
│   ├── database/              # Room database, entities, DAOs, migrations
│   ├── data/                  # Repositories, asset loaders, seed/update logic
│   ├── designsystem/          # Theme, typography, tokens, common Compose components
│   ├── dataio/                # Backup schema, serializer, validator, migrations
│   └── common/                # Shared result types, IDs, and utilities
├── feature/
│   ├── dashboard/
│   ├── workout/
│   ├── exercise-library/
│   ├── exercise-detail/
│   ├── history/
│   ├── muscle-map/
│   ├── analytics/
│   └── settings/
├── visualization/
│   └── anatomy3d/             # SceneView/Filament adapter and 3D contracts
├── docs/
│   ├── DATA_DICTIONARY.md
│   ├── CATALOGUE_AUTHORING_GUIDE.md
│   ├── MUSCLE_MAPPING_GUIDE.md
│   ├── IMPORT_EXPORT_FORMAT.md
│   └── 3D_ASSET_SPEC.md
└── README.md
```

The exact number of Gradle modules may be reduced for the first commit if build overhead becomes excessive. Keep the package boundaries and dependency direction even if some packages initially share a module. Do not put the complete application into `MainActivity` or a few oversized files.

### 4.3 Module dependency rules

1. `:core:model` and `:core:domain` must use the Kotlin JVM plugin and contain no `android.*`, `androidx.*`, or Compose imports.
2. Feature modules must not depend on other feature modules' implementation classes.
3. App-level navigation is wired in `:app`; feature modules expose navigation contracts or entry points.
4. Feature modules access persistence through domain repository interfaces, not directly through Room.
5. `:visualization:anatomy3d` renders domain-provided muscle state. It does not calculate exposure or decide which muscles an exercise uses.
6. Every muscle/region ID referenced by an exercise mapping or GLB manifest must resolve to a canonical catalogue record.
7. All unit conversion happens at the presentation boundary. Store external load values canonically in kilograms.

### 4.4 Dependency direction

```text
Compose feature modules
        ↓
     ViewModels
        ↓
    Use cases
        ↓
Repository interfaces (domain)
        ↑
Repository implementations (data)
        ↓
     Room / assets / files

Muscle Map feature
        ↓
Anatomy and exposure domain queries
        ↓
App-owned 3D rendering contract
        ↓
SceneView / Filament / GLB model
```

---

## 5. Navigation and Screen Requirements

Use five primary navigation destinations. Keep analytics related to the data it explains, and place backup/configuration options in Settings rather than adding a separate bottom-navigation destination for every capability.

1. **Home** — today's overview and quick actions.
2. **Workout** — active session and workout logging.
3. **Exercises** — searchable offline exercise library and exercise details.
4. **Muscles** — 3D anatomy map and muscle exposure.
5. **History** — completed sessions and historical analytics.

Settings and data management are reached from the Home header or a consistent app-level settings action.

### 5.1 Home dashboard

Display:

- Current date and a restrained greeting.
- Primary action: Start Workout or Resume Workout.
- Current workout status and recent session summary.
- Weekly training consistency, such as days trained.
- Recently trained muscles, with a compact legend or anatomy preview.
- Recent personal records or progress highlights, only when actual data exists.
- A route to settings, backup, and data management.

Do not invent empty-state statistics. Explain unfamiliar metrics the first time they appear.

### 5.2 Active workout screen

This is the most important screen for gym-floor usability. It must support fast one-handed logging.

Display:

- Session name, date/time, and elapsed duration.
- Add Exercise action.
- Exercise cards in performed order.
- Previous-session performance as a reference when available.
- Set rows with load, reps, completion, and optional RPE/RIR.
- Exercise notes and an exercise-detail shortcut.
- Finish workout action.
- A visible but non-blocking rest timer.

A user should be able to add a set, adjust weight and reps, mark it complete, and move to the next set without opening a full-screen form for each entry.

### 5.3 Exercise library

Required functionality:

- Search by exercise name, alias, equipment, target muscle, or movement pattern.
- Filter by muscle, equipment, movement pattern, difficulty, category, and favorites.
- Sort alphabetically or by recently used.
- Display a thumbnail or exercise icon when available.
- Show primary target labels without hiding secondary contributors.
- Work fully offline without requiring a special offline mode.

### 5.4 Exercise detail

Include:

- Main exercise name and aliases.
- Equipment, movement pattern, category, and relevant variant options.
- Concise description, setup instructions, and ordered execution steps.
- Common form mistakes and conservative safety notes.
- Target muscles separated into prime movers, strong/moderate contributors, and stabilizers.
- A small anatomy preview highlighting mapped structures.
- Variations and related exercises.
- User notes and favorites.
- Edit, duplicate, archive, or restore actions for custom catalogue records.

### 5.5 History

Provide day, week, month, and custom date filters. Show:

- Workout calendar or date list.
- Completed sessions and session duration.
- Exercises, sets, and individual set segments.
- Volume load where meaningful.
- Exercise-specific performance trends.
- Edit, duplicate, and delete actions, with confirmation for destructive operations.

A calendar heatmap is optional. Prefer a simple, fast date list over a complex calendar if that better serves the first release.

### 5.6 Muscle map

This is Kynetic's signature feature and needs dedicated design and implementation time.

Display:

- Full-screen or near-full-screen rotatable 3D muscular model.
- Front, back, left, right, and reset-camera controls.
- Drag-to-orbit and pinch-to-zoom gestures.
- Day, week, month, and custom date selectors.
- An always-visible heatmap legend and concise explanation of the score.
- Left/right/both-side selection where the model supports it.
- Superficial/deep layer controls where available.
- Muscle selection by tapping the rendered structure or by using a synchronized searchable list.
- A no-data state when no recorded work contributes in the selected period.
- A 2D/list fallback exposing the same muscle records if 3D rendering is unavailable.

When a muscle is selected, show its anatomical name, parent group, estimated exposure, contributing set count, sessions, contributing exercises, mapping confidence, and source/rationale caveat where useful.

### 5.7 Analytics

Provide concise summary cards and drill-down views, not a dashboard crowded with charts.

Potential metrics:

- Sessions completed and training days.
- Total working sets and repetitions.
- Volume load, with units and limitations stated.
- Exercise frequency and exercise-specific trends.
- Estimated muscle exposure.
- Personal records.
- Rest intervals only when logged reliably.

Allow users to change date ranges and compare equivalent periods. Show incomplete-data caveats where appropriate. Muscle-specific exposure should be explored primarily in the Muscles destination; workout and performance metrics belong in History/Analytics.

### 5.8 Settings and data management

Include:

- Full backup export and import.
- Import validation and preview.
- Custom exercise and mapping management.
- Equipment/tags management if required.
- Weight units: kg/lb.
- Theme: light, dark, system.
- Warm-up counting preference.
- Heatmap normalization preference.
- Optional bodyweight value for bodyweight-related performance calculations.
- Local backup reminder, if enabled by the user.
- About, app version, catalogue version, data-format version, and licence notices.
- Database reset with a clear warning and confirmation.

---

## 6. Exercise Catalogue

### 6.1 Initial coverage and rollout size

The catalogue should cover common exercises across:

- Chest.
- Back and lats.
- Shoulders and rotator cuff where supported.
- Biceps, triceps, forearms, and grip.
- Quadriceps, hamstrings, glutes, calves, adductors, and abductors.
- Abdominals and trunk.
- Compound and full-body lifts.
- Bodyweight exercises.
- Cardio and conditioning, tracked separately from resistance-training volume.

Include common equipment:

- Barbell and dumbbell.
- Cable machine and selectorized machine.
- Smith machine and landmine.
- Bench and pull-up/dip station.
- Resistance band and kettlebell.
- Bodyweight and specialty equipment where relevant.

Build a **20–30 exercise pilot catalogue** first to validate the schema and mapping workflow. Expand to approximately **60–100 reviewed exercises for the initial release**, then grow toward **100–150** as high-quality records are ready. A smaller reviewed catalogue is better than a larger one with shallow or misleading mappings.

### 6.2 Exercise record fields

Each exercise should support:

| Field | Purpose |
|---|---|
| `id` | Stable ID; never derive relational identity from a display name |
| `slug` | Human-readable stable key for tooling and URLs/internal lookup |
| `name` | Main display name |
| `aliases` | Alternate names, spelling variants, and search terms |
| `description` | Concise explanation |
| `instructions` | Ordered execution steps |
| `equipmentIds` | References to equipment records |
| `movementPatternIds` | Push, pull, hinge, squat, lunge, rotation, carry, isolation, etc. |
| `categoryIds` | Broad exercise categories |
| `difficulty` | Optional beginner/intermediate/advanced tag |
| `unilateralMode` | Bilateral, unilateral, alternating, or either |
| `isBodyweight` | Whether body weight is the main resistance |
| `isTimed` | Whether duration is a primary measure |
| `isCustom` | Whether created by the user |
| `source` | Provenance of the exercise description and mapping |
| `revision` | Catalogue record revision |
| `createdAt`, `updatedAt` | Maintenance and conflict resolution |
| `isArchived` | Hide an exercise without breaking historical references |

Instructions should be practical and concise. Do not imply that one setup or technique is universal where legitimate variations exist.

### 6.3 Exercise variants

Avoid creating unrelated hard-coded exercise logic for every grip or equipment variation. Model an exercise plus optional variants when the movements share a base identity but differ in setup or muscle contribution.

Examples:

- Lat pulldown: wide pronated, neutral, and underhand grip.
- Bench press: flat, incline, and decline.
- Dumbbell curl: supinated, hammer, and incline.

A variant can inherit the base mapping and override only the entries that meaningfully change. Store setup assumptions and variant-specific mapping revisions. Do not duplicate a complete base mapping when a small override is sufficient.

### 6.4 User catalogue management

Users must be able to:

- Create a custom exercise.
- Duplicate an existing exercise and edit its name, equipment, instructions, or mapping.
- Add aliases, tags, and notes.
- Archive and restore custom exercises.
- Override selected fields or mappings of built-in exercises without modifying the shipped asset.

Built-in records must not be silently overwritten. Store changes as separate overrides or user-owned records so catalogue updates do not erase personal customizations.

---

## 7. Anatomy and Muscle Catalogue

### 7.1 Anatomy hierarchy

Represent anatomy hierarchically rather than as one flat list:

```text
Body region
  └── Muscle group
        └── Individual muscle
              └── Head / anatomical region
                    └── Left/right 3D mesh segment(s)
```

Example:

```text
Upper body
  └── Chest
        └── Pectoralis major
              ├── Clavicular region
              ├── Sternocostal region
              └── Abdominal region (only where the source and model support it)
```

A broad muscle group is useful for navigation and summary labels, but it must not replace specific muscle-region IDs in mappings or analytics.

### 7.2 Initial muscle and region coverage

The initial catalogue should prioritize visible and commonly trained muscles. Add deep structures only when the anatomy source and final model support an honest representation. The following is an initial coverage guide, not a requirement to invent a separate mesh for every listed subdivision.

| Region | Initial muscle/region IDs or structures |
|---|---|
| Chest | `pec_clavicular`, `pec_sternal`, `pec_costal`; pectoralis minor as a deep structure where supported |
| Shoulders | `delt_anterior`, `delt_lateral`, `delt_posterior`; rotator cuff structures such as supraspinatus, infraspinatus, teres minor, and subscapularis where supported |
| Biceps/anterior arm | `biceps_long_head`, `biceps_short_head`, `brachialis`, `brachioradialis` |
| Triceps | `triceps_long_head`, `triceps_lateral_head`, `triceps_medial_head` |
| Forearms | `forearm_flexors`, `forearm_extensors`; individual muscles only where mesh and data support them |
| Upper/mid back | `traps_upper`, `traps_mid`, `traps_lower`, rhomboids, `teres_major`, `infraspinatus` |
| Lats/lower back | `lats_upper`, `lats_lower`, `erector_spinae`; finer erector subdivisions only where supported |
| Core/trunk | `rectus_abdominis_upper`, `rectus_abdominis_lower`, `obliques_external`, `serratus_anterior`; internal oblique, transversus abdominis, quadratus lumborum, and multifidus as deep structures where supported |
| Glutes/hips | `glute_maximus`, `glute_medius`, gluteus minimus, `tfl` |
| Quads | `quad_rectus_femoris`, `quad_vastus_lateralis`, `quad_vastus_medialis`, `quad_vastus_intermedius` |
| Hamstrings | `ham_biceps_femoris` (long/short head if separately supported), `ham_semitendinosus`, `ham_semimembranosus` |
| Inner/outer thigh | `hip_adductors`; adductor longus, brevis, magnus, gracilis, pectineus, sartorius, and TFL where supported |
| Calves/shins | `gastrocnemius_medial`, `gastrocnemius_lateral`, `soleus`, `tibialis_anterior`; fibularis/peroneal muscles where supported |

**Anatomy integrity rule:** Do not create a separate visual region simply because a label sounds specific. It must correspond to a valid anatomical structure, a defensible exercise mapping, and either a distinct selectable mesh or an explicitly shared/approximate mesh representation.

### 7.3 Muscle record fields

Each muscle or region record should include:

- `id`: stable canonical ID, such as `biceps_long_head`.
- `parentId`: parent muscle, group, or region.
- `name`: anatomically correct display name.
- `commonName`: optional user-friendly label.
- `bodyRegionId` and `muscleGroupId`.
- `anatomicalLevel`: group, muscle, head, or region.
- `sideMode`: bilateral, left/right-specific, or midline.
- `depthLayer`: superficial, intermediate, or deep.
- `description`: concise anatomical explanation.
- `functionTags`: relevant actions, such as elbow flexion or shoulder extension.
- `isVisibleIn3D`: whether the chosen model has a distinct representation.
- `meshNodeIds`: one or more GLB node names, when available.
- `source` and `confidenceNotes`.
- `revision`, `createdAt`, and `updatedAt`.

For bilateral muscles, keep one logical canonical ID where possible and map it to left and right mesh nodes. This avoids changing catalogue identity if unilateral analytics are added later. Side-specific training information belongs on the performed set/segment and renderer state.

### 7.4 Muscle mapping rules

1. Map exercises to individual muscle or region IDs, not only broad labels such as `chest` or `biceps`.
2. Do not automatically highlight an entire muscle when the mapping only supports a specific region and the 3D asset can distinguish it.
3. Label stabilizers separately from primary hypertrophy targets. A stabilizer should not automatically receive the same heatmap contribution as a prime mover.
4. Do not assume every region of a broad muscle receives equal contribution.
5. If head-specific evidence is weak, map to the parent muscle and mark the finer region as unresolved. Do not invent precision.
6. Account for setup and variation: angle, grip, arm path, stance, range of motion, and equipment can change relative contributions.
7. Store the mapping revision or a mapping snapshot reference with each performed exercise so a future catalogue edit does not silently rewrite historical analytics.
8. Every built-in mapping must have a rationale, confidence level, and provenance/source reference before publication.
9. Distinguish `not_mapped`, `not_separately_visualized`, and `zero_logged_exposure`. They are not the same state.

### 7.5 Contribution scale

Use a categorical scale as the catalogue-authoring standard:

| Level | Role | Meaning |
|---:|---|---|
| 0 | None / not mapped | No meaningful contribution recorded for this mapping |
| 1 | Stabilizer | Supports position or joint control; not normally a direct primary target |
| 2 | Moderate contributor | Meaningful assistance or secondary contribution |
| 3 | Strong synergist | Major contributor, but not the principal target for the movement |
| 4 | Prime mover | One of the main muscles responsible for the movement |

Also store:

- `confidence`: low, medium, or high.
- `mappingRationale`: short explanation.
- `sourceIds`: references to evidence/source records.
- `conditions`: setup or variant assumptions.
- `reviewStatus`: draft, reviewed, or published.

These are curated relative roles, not EMG percentages, force shares, or universal physiological constants. Do not store arbitrary floating-point values and label them as activation percentages.

---

## 8. Exercise-to-Muscle Mapping Data

Store mapping records separately from exercise and muscle records. This allows many exercises to reference the same anatomical structure and supports variant overrides without duplicating the whole catalogue.

### 8.1 Mapping record example

```json
{
  "id": "mapping_incline_press_pec_clavicular",
  "exerciseId": "incline_dumbbell_press",
  "muscleRegionId": "pec_clavicular",
  "contributionLevel": 4,
  "role": "prime_mover",
  "confidence": "medium",
  "rationale": "The selected incline setup is intended to emphasize the clavicular region; contribution depends on angle and arm path.",
  "conditions": ["incline angle and arm path influence relative contribution"],
  "sourceIds": ["source_mapping_review_001"],
  "reviewStatus": "reviewed",
  "revision": 1
}
```

This is a schema example only, not a universal claim about every incline-press setup. Actual catalogue entries must be reviewed before release.

### 8.2 Mapping behavior

Mappings should support:

- Base exercise mappings.
- Variant-specific overrides.
- Setup/technique conditions.
- Bilateral and side-specific execution.
- Contribution role and level.
- Confidence, rationale, and source records.
- Revision history and review status.

### 8.3 Mapping review workflow

For each built-in exercise:

1. Identify the movement pattern and relevant joint actions.
2. Identify likely prime movers and synergists.
3. Separate stabilizers from direct training targets.
4. Decide whether head/region-specific mapping is adequately supported.
5. Record setup assumptions and variant differences.
6. Add provenance, rationale, and confidence.
7. Validate all IDs against the anatomy catalogue and GLB manifest.
8. Review the preview to ensure the UI highlights only intended regions.
9. Mark the mapping as reviewed/published only after checks pass.

Draft mappings should not silently appear as authoritative built-in content.

---

## 9. Workout Logging and Set Data Model

### 9.1 Workout session

A workout session stores:

- Stable ID.
- Start and end timestamps.
- Local calendar date and timezone context.
- Optional name, such as Push Day.
- Session notes.
- Status: in progress, completed, or abandoned.
- Ordered exercise entries.
- Optional routine/template reference for future support.

Autosave meaningful changes throughout an active workout. Process termination or an app restart must not erase already-entered sets.

### 9.2 Exercise entry

An exercise entry within a workout stores:

- Entry ID and parent workout ID.
- Exercise ID.
- Exercise name snapshot for historical display if the catalogue record is renamed or archived.
- Position within the workout.
- Optional variant ID and setup notes.
- Optional rest target.
- Exercise-level notes.
- Mapping revision/snapshot reference used for this session.
- Ordered performed sets.

### 9.3 Logical sets and segments

A normal set has one load/repetition segment. A drop set, pyramid set, or other continuous variable-load effort can contain multiple segments within one logical set.

```text
WorkoutSession
  └── WorkoutExerciseEntry
        └── PerformedSet #1 (one logical set)
              ├── SetSegment #1: 60 kg × 8 reps
              └── SetSegment #2: 45 kg × 6 reps
```

A second ordinary set is a new `PerformedSet`; a load change within the same continuous set is another `SetSegment`. This distinction is mandatory for consistent analytics and backup/restore behavior.

### 9.4 Data fields

**PerformedSet**

- `id`
- `workoutExerciseEntryId`
- `setNumber`
- `setType`: `WARMUP`, `WORKING`, `DROP`, `REST_PAUSE`, `CLUSTER`, `FAILURE`, `ASSISTED`, `BODYWEIGHT`, `TIMED`, or `OTHER`
- `isCompleted`
- `rpe` (optional, 1–10)
- `rir` (optional)
- `isFailure` (optional)
- `restSecondsAfter` (optional)
- `notes`
- `completedAt`

**SetSegment**

- `id`
- `performedSetId`
- `segmentIndex`
- `loadValue` (nullable for pure bodyweight or timed work)
- `loadKind`: external load, bodyweight, assisted, or no load
- `loadUnit` at the input boundary; normalize external loads to kilograms in stored domain data
- `reps` (nullable for timed work)
- `durationSeconds` (nullable)
- `distanceValue` and unit (optional for carries/cardio)
- `assistanceValue` (optional)
- `side`: left, right, both, alternating, or not applicable
- `notes`

Keep optional fields nullable instead of forcing users to enter fake load or repetition values for timed, assisted, or bodyweight exercises.

### 9.5 Logging UX

- Provide a fast inline row for the common case: load, reps, completion.
- Add a clear **Add drop segment** or **Add variable-load segment** action within a logical set.
- Allow segments to be added, removed, and reordered.
- Make it visually obvious whether the user is adding another set or another segment to the current set.
- Support previous-session values as a one-tap suggestion; never overwrite current data automatically.
- Allow duplication of a previous set.
- Keep RPE/RIR optional and collapsed by default.
- Support bodyweight and assisted exercises without requiring a fabricated weight.
- Track warm-up sets but exclude them from default working-set/exposure calculations; provide a setting to include them at a reduced configurable weight if desired.
- Allow completed workouts to be edited without losing original timestamps or duplicating records.
- Provide quick weight steppers (for example, configurable increments around ±2.5 kg) where appropriate.
- Use an unobtrusive rest timer that never blocks set entry.
- Minimum touch target: 48 dp × 48 dp.

### 9.6 Routines and templates

Routines are a later enhancement, not a dependency for free-form workout logging. Future support may include named templates, exercise order, target set/rep ranges, rest targets, and starting a workout from a template. Editing an active workout must not mutate the source template.

---

## 10. Muscle Exposure and Analytics Engine

### 10.1 Keep mapping and exposure separate

Kynetic must not conflate:

1. **Exercise mapping:** Which muscles are expected to contribute to an exercise, and their relative roles.
2. **Training exposure:** How much logged training in a selected period is associated with those muscles.

The 3D heatmap visualizes estimated training exposure computed from the mapping and the user's completed workout records. It is not a live muscle sensor.

### 10.2 Default exposure calculation

Implement a pure Kotlin `MuscleExposureCalculator` in `:core:domain`. The first version should use completed logical working sets, mapping contribution level, and optional conservative effort/set-type modifiers.

Suggested contribution weights for a relative index:

| Contribution level | Weight |
|---:|---:|
| 0 — None | 0.00 |
| 1 — Stabilizer | 0.25 |
| 2 — Moderate contributor | 0.50 |
| 3 — Strong synergist | 0.75 |
| 4 — Prime mover | 1.00 |

Conceptual default formula:

```text
setExposure(muscle) = contributionWeight(muscle, exercise)
                      × setTypeWeight
                      × optionalEffortModifier

muscleExposure(muscle, period) = sum(setExposure for completed relevant logical sets)
```

Rules:

- A completed working set has a default set-type multiplier of `1.0`.
- Warm-up sets contribute `0.0` by default. A user setting may include them at a reduced multiplier, such as `0.25` or `0.50`; the chosen rule must be visible and consistent.
- A multi-segment drop/progressive set contributes **one logical set-equivalent by default**. Do not count every segment as a separate full set. Segment count, load, and reps remain available for drill-down and performance statistics.
- RPE/RIR can be stored and explored. Do not let an arbitrary effort formula dominate the score. The initial default should use a neutral modifier of `1.0`; any later modifier must be conservative, bounded, documented, optional, and tested.
- Load and reps are used for performance and volume statistics, but must not directly make the muscle heatmap scale linearly with external load. A 100 kg set must not automatically count as twice the muscle exposure of a 50 kg set.
- Unilateral work must define whether one left/right completed set contributes one side-specific exposure or bilateral summary exposure. Do not silently double-count it.
- Use the mapping revision/snapshot associated with the workout exercise so catalogue edits do not retroactively rewrite historical analytics.

The values above are product weights for a consistent relative index. They are not scientifically calibrated physiological values.

### 10.3 Heatmap normalization

Provide two clearly labelled scale modes:

1. **Relative to selected period:** Normalize each muscle against the highest exposure score in the selected date range. This makes the distribution within the period easy to inspect but is not suitable by itself for comparing two periods with different overall training volume.
2. **Consistent scale:** Use fixed, documented thresholds so the same color band has the same meaning across date ranges. Thresholds must be calibrated as product display rules, not presented as physiological thresholds.

An optional target-based view may later compare exposure with a user-configured target. Do not invent weekly muscle targets or imply they are medical recommendations. Whichever scale is selected, show its name and legend visibly.

Use qualitative bands such as:

- No recorded exposure.
- Low.
- Moderate.
- High.
- Very high.

Avoid meaningless precision such as “76.43% activated.” Prefer a labelled relative index or qualitative band with a short explanation.

### 10.4 Muscle detail analytics

When a user selects a muscle/region, show:

- Anatomical name and parent group.
- Estimated exposure score/band for the selected period.
- Number of contributing working sets.
- Number of sessions containing a contributing exercise.
- Contributing exercises, sorted by exposure or frequency.
- Each exercise's contribution role and confidence.
- Trend against the previous equivalent period, when enough data exists.
- Mapping provenance/caveat where useful.
- Whether the region is separately represented in 3D or shares an approximate parent mesh.

### 10.5 Other analytics definitions

Implement each metric separately and document its rules:

- **Volume load:** Sum of `load × reps` for valid externally weighted segments. Do not mix bodyweight or assisted movements into the same number unless a separately defined method is used.
- **Working sets:** Count completed logical working sets. A drop set with multiple segments remains one logical set by default.
- **Repetitions:** Sum valid recorded repetitions across segments.
- **Exercise frequency:** Count sessions in which the exercise was performed.
- **Personal records:** Store the metric type (maximum load, estimated 1RM, reps at load, or volume) and calculation method. Do not compare unlike variants without a warning.
- **Training frequency:** Count days containing at least one completed workout.
- **Duration/rest:** Report only when timestamps or rest data are recorded reliably.

All calculations must be deterministic, documented, and covered by unit tests.

---

## 11. 3D Anatomy Visualization

### 11.1 Model requirements

The anatomy asset must be more than a decorative full-body mesh. It must support independent selection and material updates for the muscles/regions included in the catalogue.

Required properties:

- Front and back body representation, with left/right symmetry where anatomically appropriate.
- Separate mesh primitives or nodes for independently selectable muscles/regions.
- Stable machine-readable node IDs linked to catalogue muscle IDs through a manifest.
- Material separation for muscle tissue and any included connective tissue/bone/non-highlighted structures.
- Sensible anatomical proportions, orientation, coordinate system, and documented scale.
- Separate superficial/deep layers when supported by the asset.
- Mobile-appropriate mesh complexity and texture sizes.
- Documented asset licence and attribution.

### 11.2 Node naming and manifest

Use stable names rather than relying on visible labels or node order. Example:

```text
muscle.pec_clavicular.left
muscle.pec_clavicular.right
muscle.biceps_long_head.left
muscle.biceps_long_head.right
muscle.triceps_long_head.left
muscle.triceps_long_head.right
```

A manifest must map canonical muscle IDs to one or more GLB node names. Validate all manifest entries automatically. The canonical logical muscle ID should remain stable even if the GLB asset is replaced.

### 11.3 SceneView/Filament integration

- Embed the SceneView Compose component inside the Muscle Map feature through an app-owned adapter.
- Load the GLB asynchronously only when the Muscle Map screen is opened.
- Retain the model instance across Compose recompositions; do not reload it for every heatmap state change.
- Index renderable child nodes/material instances by the manifest's node IDs when the model loads.
- When a `Map<MuscleId, MuscleRenderState>` changes, update material colors on the appropriate render/main thread without recreating the scene.
- Release or pause rendering resources when the feature is disposed/backgrounded as appropriate.
- Keep renderer lifecycle handling explicit and testable.

**Development fallback:** Provide a procedural placeholder anatomy builder using primitives with the same node naming contract. It exists to test selection, material binding, and interaction before the final sculpted GLB is available; it must not be presented as an anatomically accurate production model.

### 11.4 Interaction requirements

- Drag: 360-degree orbit/rotation.
- Pinch: zoom.
- Optional two-finger drag: pan.
- Tap a muscle: select the corresponding domain record.
- Tap empty space: consistently clear selection or preserve it.
- Camera presets: front, back, left, and right; upper/lower views may be added if useful.
- Reset camera: restore default framing.
- Muscle isolate: emphasize the selected region and dim surrounding anatomy.
- Side toggle: left, right, both.
- Layer toggle: superficial/deep where available.
- Searchable muscle list synchronized with 3D selection.
- Camera position should not reset when the user changes the selected date range.

### 11.5 Material and heatmap state

The renderer should receive a presentation state, not recalculate domain values. A state may contain:

```text
MuscleRenderState(
  muscleId,
  exposureBand,
  isSelected,
  isVisible,
  dataState,
  confidenceLevel
)
```

Support:

- Neutral unworked color.
- Several heatmap bands.
- A clear selected-muscle treatment.
- Muted surrounding structures when isolating a region.
- A distinct visual/data state for unknown, unmapped, or unavailable structures.
- A text-labelled legend; never communicate meaning through color alone.

### 11.6 Deep muscles, shared meshes, and fallback

If a deep muscle is absent or not separately segmented:

- Do not pretend it is visible as a distinct structure.
- Show it in the anatomical list with a “not separately visualized” note.
- If a parent mesh is used as a proxy, disclose that the visualization is shared/approximate.
- Avoid recoloring an entire parent muscle when a specific sub-region is known unless no better mesh exists; in that case explain the limitation and prioritize accurate list/detail information.
- Provide a 2D front/back fallback using the same canonical IDs and exposure data.

### 11.7 Asset licensing and acquisition

Before integrating an anatomy model, confirm:

- Redistribution and commercial-use rights.
- Whether modification and mesh separation are permitted.
- Attribution obligations.
- Anatomical quality and suitability for the labels used by the app.
- Ability to export to GLB with stable named nodes.

A single inseparable mesh does not meet the 3D heatmap requirement. Obtain, create, commission, or license a segmented model instead. Do not assume a model found online is safe to redistribute.

---

## 12. Offline Storage and Database Design

### 12.1 Data separation

Keep four data categories logically separate.

**A. Built-in reference catalogue**

- Exercise definitions and aliases.
- Muscle groups, body regions, and individual muscles.
- Equipment and movement patterns.
- Exercise-to-muscle mappings and variants.
- Provenance and review records.

**B. User-owned catalogue data**

- Custom exercises and variants.
- Exercise overrides.
- Custom mappings where editing is allowed.
- Custom tags, favorites, and notes.

**C. Personal training data**

- Workout sessions.
- Workout exercise entries.
- Performed sets and set segments.
- Personal records and workout notes.
- Mapping snapshots/references used by historical entries.

**D. Preferences and presentation configuration**

- Units and theme.
- Default date range and heatmap scale.
- Warm-up counting preference.
- Camera/view preferences and onboarding state.

This separation allows built-in catalogue revisions without rewriting a user's history or customizations.

### 12.2 Room schema

Use normalized relational tables and foreign keys for query-heavy relationships. Suggested tables:

- `exercise`
- `exercise_alias`
- `exercise_variant`
- `equipment`
- `movement_pattern`
- `exercise_category`
- `body_region`
- `muscle_group`
- `muscle`
- `exercise_muscle_mapping`
- `mapping_source`
- `catalogue_metadata`
- `workout_session`
- `workout_exercise_entry`
- `performed_set`
- `set_segment`
- `user_exercise_override`
- `custom_exercise`
- `custom_mapping`
- `exercise_favorite`
- `user_tag`
- `personal_record`

Use separate `performed_set` and `set_segment` records. Segments are first-class data needed for editing, ordering, performance calculations, and faithful backup/restore; do not collapse them into a display-only string.

Use foreign keys and appropriate delete behavior. Prefer archiving catalogue records referenced by history rather than deleting them. Preserve exercise name snapshots and mapping revisions for historical display and reproducible analytics.

### 12.3 Preferences

Use DataStore for simple values such as:

- Weight unit (kg/lb).
- Theme (light/dark/system).
- Include warm-up sets in exposure (off by default).
- Heatmap normalization mode.
- Default history range.
- Optional user bodyweight and relevant calculation preferences.

Store external load values canonically in kilograms. Convert to/from the selected unit at the UI boundary.

### 12.4 Catalogue seed and update strategy

- Ship versioned JSON catalogue files in app assets.
- Validate catalogue integrity before seeding.
- Seed canonical catalogue records into Room on first launch if Room-backed queries are used.
- Store a catalogue version/checksum so the process is idempotent.
- On app upgrades, apply explicit catalogue upserts/migrations without deleting user records.
- Keep user edits in separate override/custom tables.
- Verify every mapping points to a valid exercise and muscle ID.
- Verify every 3D node reference resolves through the GLB manifest or is explicitly marked unavailable.

### 12.5 Offline guarantees

The following must work in airplane mode:

- App launch and navigation.
- Exercise search, details, and muscle previews.
- Workout creation, editing, and set logging.
- Active-session autosave and recovery.
- History and analytics.
- Muscle map rendering from bundled assets, with 2D fallback.
- Import and export through SAF.
- Settings and custom catalogue management.

No remote API may be required to calculate exposure, render anatomy, load exercise descriptions, or restore a backup.

---

## 13. Full Backup and Restore

### 13.1 Canonical format

Use **pretty-printed UTF-8 JSON** as the single canonical backup format. JSON is plain text, preserves nested workout/set structures, and can be opened in a text editor. Use the `.kynetic.json` extension and `application/json` MIME type.

Suggested filename:

```text
kynetic-backup-YYYY-MM-DD.kynetic.json
```

Do not maintain separate `.txt` and `.json` backup schemas. A single versioned JSON text format avoids two competing formats while retaining the portability intended by a human-readable text backup.

### 13.2 Export contents

A full backup should include:

- Format identifier, schema version, app version, and export timestamp.
- Relevant preferences and unit configuration.
- Complete workout history, including sessions, exercise entries, performed sets, all set segments, notes, and timestamps.
- User-created exercises, variants, aliases, and overrides.
- User-created/custom muscle mappings and mapping revisions.
- Favorites and tags.
- Personal records or sufficient source data to rebuild them deterministically.
- Catalogue version identifiers and mapping snapshots/references needed to interpret historical records.

Do not export runtime caches, compiled data, thumbnail caches, or the bundled GLB asset. Those are app resources, not personal records.

### 13.3 Import workflow and safety

Import must be staged and previewable:

1. Let the user select a `.json` or `.kynetic.json` file through Android's Storage Access Framework, or paste raw JSON text.
2. Read into a staging model without modifying the live database.
3. Validate file size, JSON syntax, format identifier, schema version, required fields, IDs, references, timestamps, numeric ranges, and duplicate IDs.
4. Show a preview of sessions, exercises, set segments, custom mappings, favorites, and other records to be restored.
5. Ask the user to select a conflict policy:
   - **Merge:** preserve existing records and add/merge incoming records by stable IDs and documented timestamps.
   - **Replace User Data:** replace personal workout records and user-owned catalogue customizations while preserving the installed built-in reference catalogue.
6. Create an internal recovery snapshot before destructive replacement.
7. Apply the import inside a database transaction or staged database-swap strategy.
8. Rebuild derived analytics and personal records as needed.
9. Report imported, skipped, and warning counts.

A failed import must leave the current database unchanged. Do not partially import an invalid backup.

### 13.4 Schema versioning

Include `schemaVersion` at the root. When the format changes:

- Increment the schema version.
- Add migration functions from every supported older version.
- Reject future unsupported versions with a clear explanation.
- Preserve unknown optional fields where feasible, or document when they are dropped.
- Keep representative backup fixtures for supported versions in automated tests.

### 13.5 Example backup envelope

This is an illustrative shape; the final DTOs and field constraints must be documented in `docs/IMPORT_EXPORT_FORMAT.md`.

```json
{
  "format": "kynetic-backup",
  "schemaVersion": 1,
  "appVersion": "1.0.0",
  "exportedAt": "2026-12-09T18:00:00Z",
  "preferences": {
    "weightUnit": "kg",
    "theme": "system",
    "includeWarmupsInExposure": false
  },
  "catalogue": {
    "version": "1.0.0",
    "customExercises": [],
    "exerciseOverrides": [],
    "customMappings": []
  },
  "workouts": [
    {
      "id": "workout-uuid",
      "startedAt": "2026-12-09T15:30:00Z",
      "endedAt": "2026-12-09T16:45:00Z",
      "name": "Push Day",
      "exercises": [
        {
          "exerciseId": "incline_dumbbell_press",
          "sets": [
            {
              "setNumber": 1,
              "setType": "DROP",
              "segments": [
                { "segmentIndex": 0, "loadValue": 20, "loadUnit": "kg", "reps": 10 },
                { "segmentIndex": 1, "loadValue": 15, "loadUnit": "kg", "reps": 6 }
              ]
            }
          ]
        }
      ]
    }
  ]
}
```

### 13.6 Export UX

- Use `ActivityResultContracts.CreateDocument("application/json")` so the user chooses the save location.
- Use `ActivityResultContracts.OpenDocument()` for import.
- Write UTF-8 pretty-printed JSON through `ContentResolver.openOutputStream`.
- Offer a **Copy raw JSON** action.
- Show the resulting filename and an explicit success state only after the output stream has completed and closed successfully.
- Large import/export work may show progress and allow cancellation before the database commit.
- Keep full backup as the primary export. A simplified workout-history export may be added separately later, but it must not replace the restorable full backup.

---

## 14. UI and Visual Design Direction

### 14.1 Visual identity

Kynetic should feel like a precise, modern training instrument: utilitarian, calm, athletic without being aggressive, and technical where it improves understanding. Use a restrained Swiss-grid/industrial visual language rather than generic fitness-app decoration.

Avoid:

- Neon gradients, glowing edges, glassmorphism, and decorative blur.
- A dashboard made entirely of cards.
- Excessive charts or dense labels over the 3D model.
- Chat bubbles, AI branding, or assistant-like elements.
- Confetti and gamification on every interaction.
- Red/green-only meaning.

### 14.2 Suggested design tokens

Dark theme starting point:

| Token | Value |
|---|---|
| Primary background | `#0E1013` |
| Card surface | `#16191E` |
| Elevated surface | `#1E2229` |
| Hairline border | `#2A2F38` |
| Primary text | `#F1F3F5` |
| Secondary text | `#8B949E` |
| Active accent | `#F59E0B` |

Provide a complete light theme with equivalent contrast. Use accent colors for active states and important controls, not as decoration on every component.

### 14.3 Typography

- UI labels and body copy: Inter or IBM Plex Sans.
- Weights, reps, sets, timers, and numeric scores: JetBrains Mono or an equivalent tabular-numeric face.
- Use tabular numerals (`tnum`) so changing values do not shift the layout.
- Maintain a clear hierarchy for title, section label, supporting text, and metadata.

### 14.4 Heatmap palette

Use a muted but legible multi-band palette rather than a harsh rainbow. A starting scale may be:

- No exposure: slate/neutral (`#2B303A` dark; `#D8DDE6` light).
- Low: steel blue (`#4A7C9B`).
- Moderate: warm amber (`#D98A2B`).
- High: burnt coral (`#D94E28`).
- Very high: deep crimson (`#B81D24`).

Verify contrast and color-vision accessibility in both themes. Pair every color state with a text label or other visual cue. Do not use color as the only source of meaning.

### 14.5 Reusable components

Build shared components rather than repeating screen-specific styling:

- `KyneticTopBar`
- `KyneticBottomBar`
- `SectionHeader`
- `MetricSummary`
- `ExerciseListItem`
- `ExerciseMuscleBadge`
- `SetEntryRow`
- `SetSegmentEditor`
- `DateRangeSelector`
- `FilterChipGroup`
- `EmptyState`
- `ErrorState`
- `HeatmapLegend`
- `MuscleDetailSheet`
- `ConfirmActionDialog`

Components should include previews/test states and appropriate accessibility semantics.

### 14.6 Gym-floor ergonomics and adaptive layout

- Minimum touch targets: 48 dp × 48 dp.
- Prioritize common Android phone dimensions and one-handed set entry.
- Use an inline variable-load editor nested visually within its parent set.
- Use compact, clear controls for weight and reps.
- Support previous-session values, quick steppers, and a non-blocking rest timer.
- Adapt to larger phones/tablets where sensible, but do not delay the phone experience for tablet-specific work.

---

## 15. Catalogue Quality, Provenance, and Governance

### 15.1 Quality over quantity

A large exercise library with inaccurate muscle mappings damages trust. Launch with fewer carefully reviewed records rather than hundreds of shallow or misleading entries.

### 15.2 Provenance fields

For each built-in exercise and mapping, store as applicable:

- Source title or stable identifier.
- Author/organization.
- URL or publication citation.
- Publication/access date.
- Licence/permission note for reused content.
- Internal reviewer and review status.
- Mapping confidence and limitations.
- Revision metadata.

Do not redistribute exercise images, descriptions, or anatomy assets without checking licence terms. Prefer original concise descriptions or properly licensed material.

### 15.3 Editorial rules

- Use consistent anatomical naming; include common names as aliases.
- Do not infer activation from marketing claims alone.
- Avoid arbitrary activation percentages.
- Flag disputed, setup-dependent, or low-confidence mappings.
- Do not publish draft mappings as authoritative built-in data.
- Review mapping changes against both the data schema and 3D segmentation.

---

## 16. Privacy, Safety, and Reliability

### 16.1 Privacy

- No account or cloud storage is required in the first release.
- No analytics or advertising SDK by default.
- Do not collect or transmit workout data.
- Keep backups under the user's control.
- Explain that uninstalling the app may remove local data unless it has been exported/backed up.
- Do not write workout notes or personal information to production logs.
- Do not request broad storage permissions; use SAF for import/export.

### 16.2 Fitness safety

- Exercise descriptions must not promise injury prevention or guaranteed results.
- Safety notes should be conservative and general.
- Do not diagnose pain or injuries.
- Let users record variations rather than forcing them into a rigid exercise definition.
- Do not automatically recommend load increases based on a single personal record in the MVP.
- Clearly identify analytics as training-record summaries, not medical guidance.

### 16.3 Reliability

- Autosave active workout changes.
- Use transactions for multi-record writes and imports.
- Handle process death and app restarts.
- Test database migrations.
- Validate imports before committing.
- Guard against negative load/reps, invalid timestamps, NaN/infinite numbers, and broken foreign keys.
- Make destructive actions confirmable and reversible where practical.
- Keep historical workout records stable when catalogue entries change.

---

## 17. Performance Requirements

Targets must be verified on representative physical devices rather than assumed from emulator performance.

- Cold launch should feel responsive; do not load the 3D model at startup.
- Exercise search should feel immediate for the intended catalogue size.
- Set logging must update immediately and persist reliably.
- History and analytics queries must remain responsive as workout history grows.
- The 3D model should load on demand and remain usable on mid-range hardware.
- Heatmap updates should modify existing material instances rather than rebuild the scene.
- Large import/export operations should show progress and remain cancellable before commit.
- Release rendering resources appropriately to avoid memory leaks and unnecessary battery use.

Add database indices for:

- Exercise name/slug and alias lookup.
- Workout date and status.
- Workout-to-exercise relation.
- Exercise-to-mapping relation.
- Muscle-to-mapping relation.
- Set-to-segment relation.

Do not prematurely denormalize the data model. Add summary tables only after profiling and document how they are rebuilt after import or data edits.

---

## 18. Testing Strategy

### 18.1 Domain/unit tests

Required coverage:

- Mapping contribution-level conversion to relative exposure weights.
- Set-type weighting and warm-up inclusion/exclusion.
- A multi-segment drop set counting as one logical set-equivalent by default.
- RPE/RIR neutral default and any optional effort modifier.
- Unilateral set counting rules.
- Date-range boundaries and timezone behavior.
- Daily, weekly, monthly, and custom-range aggregation.
- Volume-load calculations and unit conversion.
- Personal-record calculations.
- Mapping inheritance and variant overrides.
- Exercise archive behavior.
- Catalogue reference validation.
- Backup schema validation and migration.

### 18.2 Database tests

- First-launch catalogue seed is idempotent.
- Catalogue updates do not erase workout history.
- Foreign keys prevent dangling mappings.
- Editing a custom exercise does not mutate its built-in source record.
- Archived exercises remain visible in historical workout detail.
- Database migrations preserve user data.
- Workout edits persist correctly after process recreation.

### 18.3 UI tests

- Start, resume, and finish a workout.
- Add and edit an exercise.
- Log normal sets.
- Log a multi-segment drop/progressive set.
- Edit a completed workout.
- Search and filter the exercise library.
- Switch date ranges and heatmap scale modes.
- Select a muscle from the 3D/list interface.
- Verify heatmap legend and no-data states.
- Export and import through a test document provider where possible.

### 18.4 3D tests

- Every required mesh ID resolves to a valid GLB node or an explicit unavailable state.
- Missing nodes produce a logged validation error and fallback, not a crash.
- Muscle selection maps to the correct domain ID.
- Heatmap changes update only the intended materials.
- Camera controls do not obstruct selection.
- Deep-layer toggles do not make unrelated structures selectable.
- 2D/list fallback exposes the same canonical muscle records.
- Scene/model lifecycle does not leak resources across navigation.

### 18.5 Backup round-trip tests

This is a release blocker. For representative data containing custom exercises, normal sets, drop sets, notes, variants, and custom mappings:

1. Export a backup.
2. Import it into a clean database.
3. Compare every user-owned record and relationship.
4. Confirm dates, units, segments, notes, IDs, and mapping snapshots are preserved.
5. Confirm malformed imports leave the database unchanged.
6. Confirm unsupported future schema versions are rejected safely.
7. Confirm both Merge and Replace User Data obey their documented conflict rules.

---

## 19. Implementation Roadmap

Build in vertical slices so Kynetic becomes useful early. Do not begin by polishing the 3D model while workout logging and data architecture remain undefined.

### Phase 0 — Project foundation

**Deliverables**

- Android project and Gradle version catalog.
- Compose theme and navigation shell.
- Module/package structure and dependency rules.
- Room database skeleton and migration setup.
- Pure Kotlin domain model conventions and repository contracts.
- Basic CI/build verification and README.

**Acceptance criteria**

- App builds and launches.
- Primary navigation works.
- A sample Room query can be observed by a Compose screen through a repository/ViewModel.
- Unit and UI test infrastructure is active.

### Phase 1 — Catalogue and anatomy data foundation

**Deliverables**

- Exercise, equipment, movement pattern, body region, muscle group, muscle, and mapping schemas.
- Versioned JSON seed files and catalogue manifest.
- A reviewed 20–30 exercise pilot catalogue.
- Search/filter repository queries.
- Exercise list/detail screens.
- Catalogue and mesh-reference validators.

**Acceptance criteria**

- App works in airplane mode.
- Catalogue seed is idempotent and can be updated safely.
- Every published exercise mapping references valid IDs.
- Exercise detail separates prime movers, contributors, and stabilizers.
- Unsupported fine-grained anatomy is marked unresolved/unavailable rather than invented.

### Phase 2 — Workout logging core

**Deliverables**

- Workout session lifecycle and recovery.
- Exercise entries and ordering.
- Performed sets and set segments.
- Fast inline set-entry UI.
- Drop/variable-load set editor.
- Previous-session suggestions and rest timer.
- Autosave and basic workout history.

**Acceptance criteria**

- User can record a complete workout without account or network.
- Multiple loads in one logical set are preserved as ordered segments.
- App restart does not discard an active workout.
- Completed workouts can be edited without breaking references.

### Phase 3 — Analytics engine and date filters

**Deliverables**

- Pure Kotlin exposure and workout analytics.
- Day/week/month/custom date filters.
- Working-set, repetition, volume-load, and frequency metrics.
- Exercise-specific history.
- Muscle exposure aggregation and scale modes.
- Unit tests for date and calculation rules.

**Acceptance criteria**

- Identical input data produces deterministic results.
- Heatmap values are explicitly labelled estimated exposure.
- Drop-set and warm-up counting rules are consistent across screens.
- Empty and incomplete periods do not display misleading data.

### Phase 4 — 3D anatomy viewer and heatmap

**Deliverables**

- Licensed, segmented GLB anatomy asset.
- Mesh manifest and asset validation tests.
- SceneView/Filament adapter.
- Orbit, zoom, camera presets, selection, and layer controls.
- Heatmap material updates.
- Muscle detail panel and synchronized searchable muscle list.
- Static 2D fallback.

**Acceptance criteria**

- Model is rotatable and selectable on supported devices.
- Selecting a structure identifies the correct domain record.
- Only intended regions are highlighted where the asset supports them.
- Missing/shared segments are disclosed rather than misrepresented.
- Viewer remains usable on representative mid-range hardware.

### Phase 5 — Backup, restore, and catalogue customization

**Deliverables**

- Versioned backup DTOs and documented JSON format.
- SAF export and import.
- Staged validation and import preview.
- Merge and Replace User Data restore modes.
- Internal recovery snapshot before destructive restore.
- Custom exercise and mapping editor.

**Acceptance criteria**

- Full backup round-trip passes.
- Import failure leaves live data unchanged.
- Custom edits survive app upgrades.
- User can move data to another installation using only the exported JSON text file.

### Phase 6 — Design polish, hardening, and release

**Deliverables**

- Light/dark visual polish and accessibility pass.
- Performance, battery, and memory profiling.
- Database migration and import stress tests.
- App icon, splash screen, onboarding, privacy text, licence notices, and release documentation.

**Acceptance criteria**

- All core flows work offline.
- No known data-loss issue remains.
- No broken mesh mapping remains for published anatomy entries.
- High-priority tests pass on physical devices.
- Export/import instructions are understandable to a non-developer.

---

## 20. MVP Scope and Later Enhancements

### 20.1 MVP must include

- Android-native app shell and offline architecture.
- Searchable built-in exercise catalogue.
- Hierarchical muscle/region catalogue.
- Exercise-to-muscle mappings with role, confidence, and provenance.
- Workout sessions and edit/recovery support.
- Weight, reps, ordinary sets, and multi-segment logical sets.
- Daily/weekly/monthly/custom history.
- Estimated muscle-exposure calculations.
- Rotatable 3D body with a valid segmented model, or an explicitly staged delivery if the asset is not yet ready; the 2D/list alternative must remain available.
- Full JSON text backup/import.
- Custom exercise support and non-destructive overrides.
- Modern light/dark UI and accessibility basics.

### 20.2 Good follow-up features

- Workout routines and templates.
- Supersets and circuits.
- Rest timer notifications.
- Exercise substitutions based on equipment availability.
- Personal-record dashboards and plate calculator.
- Body measurements and locally stored progress photos with explicit privacy controls.
- Home-screen widgets.
- Wear OS companion.
- Optional encrypted cloud backup/sync, only as a separately designed feature that never removes local access.
- Alternate body models or more detailed deep-muscle layers.

---

## 21. Risks and Mitigations

| Risk | Impact | Mitigation |
|---|---|---|
| Anatomical mappings are too broad or inaccurate | Heatmap loses credibility | Per-region mappings, source records, confidence, review workflow, and conservative claims |
| False precision is implied by the heatmap | Users mistake an estimate for a measurement | Use “estimated exposure,” categorical bands, visible legend, and explanation |
| 3D model is one inseparable mesh | Individual muscles cannot be highlighted | Require segmented GLB and a validated node manifest |
| Model licence is unsuitable | Legal/release blocker | Confirm redistribution, modification, attribution, and commercial terms before integration |
| Drop sets are stored as separate ordinary sets | Volume and exposure become misleading | Store one logical set with multiple ordered segments |
| Catalogue updates overwrite user changes | User data loss | Keep canonical catalogue and user overrides/custom records separate |
| Historical analytics change after mapping edits | Users cannot reproduce old reports | Store mapping revision/snapshot references with performed exercise entries |
| Import partially modifies the database | Data corruption | Stage, validate, snapshot, and apply transactionally |
| 3D performance is poor on lower-end phones | Signature feature becomes unusable | Lazy loading, model optimization, lifecycle handling, 2D fallback, and physical-device testing |
| Scope becomes too large | Delayed delivery | Build in phases; keep cloud, AI, social, and nutrition features out of MVP |
| Catalogue becomes large before quality workflow exists | Trust and maintenance problems | Pilot with 20–30 exercises, then expand only after review tooling works |

---

## 22. Coding-Agent Operating Rules

Any developer or coding agent working on Kynetic must follow these rules:

1. Read this plan and inspect the existing project before implementing a feature.
2. Follow established project conventions; do not create parallel architecture without a reason.
3. Never hard-code exercise lists, muscle mappings, heatmap values, or mesh names inside Compose screens.
4. Load built-in catalogue content from versioned structured assets and combine it with user-owned overrides through repositories.
5. Use stable IDs; never use a display name as a relational key.
6. Never call a muscle heatmap value an exact activation percentage.
7. Never highlight an entire muscle group when only a specific region is mapped and the 3D asset can distinguish it.
8. Keep historical workout meaning stable when catalogue entries or mappings change.
9. Represent multiple load/repetition segments inside one logical set as separate segment records.
10. Keep `:core:model` and `:core:domain` pure Kotlin/JVM.
11. Store external weights canonically in kilograms and convert only at the presentation boundary.
12. Add a unit test for every non-trivial calculation and document its meaning.
13. Every database schema change must include a Room migration and migration test.
14. Every backup schema change must increment `schemaVersion` and include a migration in the backup validator.
15. Do not introduce network dependencies into a core offline workflow.
16. Add loading, empty, and error states to each feature screen.
17. Do not leave placeholder controls that look functional but do nothing.
18. Before finishing a task, run relevant tests and report what was implemented, tested, and left incomplete.
19. Do not introduce large architectural changes without updating this plan and the supporting documentation.

### 22.1 Definition of done

A feature is complete only when:

- Its domain behavior and boundaries are defined.
- Its data model is stable and documented.
- Loading, empty, error, and success states are handled.
- It works offline where applicable.
- Relevant unit, database, and UI tests pass.
- It respects repository and module boundaries.
- It is accessible and visually consistent.
- It does not break database or backup compatibility.
- Known limitations are explicitly recorded.

---

## 23. Initial Development Backlog

Recommended first tasks, in order:

1. Create the Android project, Gradle version catalog, and Compose app shell.
2. Define module boundaries, stable ID conventions, timestamp conventions, and unit conventions.
3. Create pure Kotlin domain models for exercise, muscle, mapping, workout, performed set, and set segment.
4. Define catalogue JSON schemas and a seed/mesh-reference validator.
5. Implement Room entities, DAOs, database, and migration tests.
6. Author a reviewed pilot catalogue of 20–30 exercises across major body regions.
7. Build exercise search and exercise detail screens.
8. Build workout creation and ordinary set logging.
9. Add variable-load/drop-set logging and verify persistence/backup round-trip.
10. Add history and date-range queries.
11. Implement and test muscle exposure calculations independently of the UI.
12. Validate and select the segmented 3D anatomy asset before building the final heatmap renderer.
13. Connect muscle selection and exposure state to the 3D adapter and 2D fallback.
14. Implement full JSON export/import and round-trip tests.
15. Add custom exercise and mapping management.
16. Complete accessibility, performance, privacy, and release checks.

---

## 24. Final Product Standard

Kynetic should not feel like a generic workout tracker with a decorative 3D human model attached. Its defining quality is the trustworthy connection between **structured exercise definitions, detailed workout records, specific anatomical mappings, and clearly explained training-exposure analytics**.

The app should make it possible to answer:

- What exercises did I perform on a particular day?
- What load and how many repetitions did I complete in every set segment?
- Which anatomical structures are associated with each exercise, and with what level of confidence?
- Which muscles and regions received the most estimated training exposure this week or month?
- Which logged exercises contributed to a selected muscle's score?
- How have training frequency and exercise performance changed over time?
- Can I export everything, reinstall the app, and restore my history and custom data?

If Kynetic can answer these questions accurately, quickly, offline, and through a clear interface—without presenting estimates as physiological measurements—the core product vision has been achieved.
