# Kynetic

Private, offline-first Android gym companion combining workout logging, a structured anatomical exercise catalogue, and a 3D estimated muscle-exposure map.

## Documents
- [Kynetic_Project_Plan.md](./Kynetic_Project_Plan.md) — Complete product, architecture, and data specification.
- [IMPLEMENTATION_PLAN.md](./IMPLEMENTATION_PLAN.md) — Step-by-step phased implementation roadmap.
- [docs/](./docs/) — Data dictionary, catalogue authoring, muscle mapping, backup format, and 3D asset specifications.

## Module Architecture
- `:core:common` — Pure Kotlin/JVM dispatchers, time provider, and canonical unit conversion helpers.
- `:core:model` — Pure Kotlin/JVM shared domain models and enums (no Android/Compose imports).
- `:core:domain` — Pure Kotlin/JVM use cases, calculations, and repository interfaces.
- `:core:database` — Room database, entities, DAOs, and schema exports.
- `:core:data` — Repository implementations, asset seeding, and DataStore preferences.
- `:core:dataio` — Backup DTOs, JSON serialization, staged validation, and schema migrations.
- `:core:designsystem` — Light/dark theme tokens, tabular typography, heatmap palette, and shared Compose components.
- `:visualization:anatomy3d` — App-owned 3D rendering contracts and SceneView/Filament adapter.
- `:app` — Application entry point, Hilt DI wiring, Navigation Compose shell, and feature screens.

## Build & Test
- Build debug APK: `:app:assembleDebug`
- Run JVM unit tests: `testDebugUnitTest` and `:core:common:test`, `:core:model:test`, `:core:domain:test`, `:core:dataio:test`
