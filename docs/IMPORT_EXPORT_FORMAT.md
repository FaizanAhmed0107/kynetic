# Kynetic Import / Export Format

- **Format identifier:** `kynetic-backup`
- **Current schema version:** `1` (`MIN_SUPPORTED_SCHEMA_VERSION = 1`)
- **File extension:** `.kynetic.json`
- **MIME type:** `application/json` (pretty-printed UTF-8 JSON)
- **Suggested export filename:** `kynetic-backup-YYYY-MM-DD.kynetic.json`
- **Max payload size:** `25 MiB`

---

## 1. Root Envelope Schema (`schemaVersion = 1`)

```json
{
  "format": "kynetic-backup",
  "schemaVersion": 1,
  "appVersion": "1.0.0",
  "catalogueVersion": "1.0.0-pilot",
  "exportedAtEpochMillis": 1765300000000,
  "exportedAtIso": "2026-12-09T18:00:00Z",
  "preferences": {
    "weightUnit": "KG",
    "themeMode": "SYSTEM",
    "includeWarmupsInExposure": false,
    "warmupExposureWeight": 0.25,
    "heatmapScaleMode": "RELATIVE_TO_PERIOD",
    "userBodyweightKg": null
  },
  "catalogue": {
    "customExercises": [],
    "exerciseOverrides": [],
    "customMappings": [],
    "exerciseStates": [],
    "userTags": []
  },
  "workouts": []
}
```

### Field Reference

- **Envelope:** `format` (`"kynetic-backup"`), `schemaVersion` (`Int`), `appVersion` (`String`), `catalogueVersion` (`String`), `exportedAtEpochMillis` (`Long > 0`), `exportedAtIso` (`ISO-8601 UTC`).
- **Preferences (`BackupPreferencesDto`):**
  - `weightUnit`: `KG` | `LB`
  - `themeMode`: `SYSTEM` | `LIGHT` | `DARK`
  - `includeWarmupsInExposure`: `Boolean`
  - `warmupExposureWeight`: `Double` (`0.0..1.0`)
  - `heatmapScaleMode`: `RELATIVE_TO_PERIOD` | `CONSISTENT_THRESHOLD`
  - `userBodyweightKg`: `Double?` (canonical kg, `> 0.0` and `<= 500.0` when present)
- **User Catalogue Extensions (`BackupCatalogueDto`):**
  - `customExercises`: complete user-authored exercises (`isCustom = true`), including `aliases`, `equipmentIds`, `movementPatternIds`, `categoryIds`, `difficulty`, `unilateralMode`, `isBodyweight`, `isTimed`, `isArchived`, and `variants`.
  - `exerciseOverrides`: non-destructive overrides for built-in exercises (`exerciseId`, nullable `customName`, `customAliases`, `customDescription`, `customInstructions`, `customNotes`, `isArchivedOverride`, `updatedAtEpochMillis`). Bundled JSON assets are never modified.
  - `customMappings`: user-authored muscle mappings (`id`, `exerciseId`, optional `variantId`, `muscleRegionId`, `contributionLevel` `0..4`, `role`, `confidence`, `rationale`, `conditions`, `revision`, `updatedAtEpochMillis`).
  - `exerciseStates`: per-exercise favorites, personal notes, and `lastPerformedEpochMillis`.
  - `userTags`: exercise tags (`id`, `exerciseId`, `tag`, `createdAtEpochMillis`).
- **Workouts (`BackupWorkoutSessionDto`):**
  - Complete workout sessions (`id`, `name`, `startedAtEpochMillis`, `endedAtEpochMillis`, `localDateIso`, `timezoneId`, `status`, `notes`, `templateId`)
  - Nested `entries` (`id`, `exerciseId`, `exerciseNameSnapshot`, `position`, `variantId`, `variantNameSnapshot`, `setupNotes`, `restTargetSeconds`, `notes`, `mappingRevisionSnapshot`, `isBodyweight`, `isTimed`)
  - Nested `sets` (`id`, `setNumber`, `setType`, `isCompleted`, `rpe`, `rir`, `isFailure`, `restSecondsAfter`, `notes`, `completedAtEpochMillis`)
  - Nested `segments` (`id`, `segmentIndex`, `loadKg` canonical kg, `loadKind`, `reps`, `durationSeconds`, `distanceMeters`, `assistanceKg`, `side`, `notes`)

Derived personal records and muscle exposure scores are computed deterministically from workout sessions and `mappingRevisionSnapshot` on restore; `last_performed_epoch_millis` is deterministically rebuilt inside the restore transaction.

---

## 2. Staged Validation Pipeline (`BackupValidator`)

1. **Size & Non-Empty Check:** Rejects blank payloads and files larger than 25 MiB.
2. **UTF-8 JSON Syntax Check:** Rejects malformed JSON before decoding.
3. **Envelope & Schema Version Check:** Verifies `format == "kynetic-backup"` and integer `schemaVersion` within `MIN_SUPPORTED_SCHEMA_VERSION..CURRENT_SCHEMA_VERSION`. Future unsupported `schemaVersion` values are rejected cleanly with an upgrade message; older supported versions run through `BackupSchemaMigrator`.
4. **Typed DTO Decode:** Reports unrecognized top-level fields as warnings while strictly validating typed fields.
5. **Domain Bounds & Enums:** Validates enums (`WeightUnit`, `ThemeMode`, `HeatmapScaleMode`, `WorkoutSessionStatus`, `SetType`, `LoadKind`, `ExecutionSide`), numeric bounds (`loadKg >= 0`, `reps >= 0`, `rpe in 1..10`, `rir in 0..20`, `contributionLevel in 0..4`), and `LocalDate` / timestamp ordering.
6. **Duplicate ID & Referential Integrity Check:** Rejects duplicate session/entry/set/segment/exercise/variant/mapping/override/tag IDs, verifies `variant.exerciseId == parent.id`, and validates `customMapping.muscleRegionId` against the installed anatomy catalogue.

Any validation error aborts import before any database write or DataStore mutation occurs.

---

## 3. Conflict Policies & Recovery Snapshot

- **Merge (`ImportMode.MERGE`):**
  - Preserves existing workout sessions, existing custom exercises, and current user preferences.
  - Adds missing workout sessions (including nested entries/sets/segments) and missing custom exercises by stable ID/slug.
  - Merges `user_exercise_override` and `custom_mapping` records using newer `updatedAtEpochMillis`.
  - Merges `user_exercise_state` favorites (`existing || incoming`), keeps non-blank existing notes, and deduplicates `user_tag` pairs.
- **Replace User Data (`ImportMode.REPLACE_USER_DATA`):**
  - Automatically writes a pre-restore recovery snapshot (`filesDir/backup_recovery/pre_restore_snapshot.json`) before modifying live tables.
  - Clears all user-owned tables (`workout_session`, `custom_exercise` rows, `user_exercise_override`, `custom_mapping`, `user_exercise_state`, `user_tag`) inside a single Room `withTransaction` block while **preserving the installed built-in anatomy and reference catalogue**.
  - Inserts all backup records, deterministically rebuilds `lastPerformedEpochMillis`, and restores `preferences` atomically after the database transaction commits.
