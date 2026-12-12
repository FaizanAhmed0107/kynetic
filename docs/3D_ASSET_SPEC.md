# Kynetic 3D Asset Specification

- **Format:** glTF 2.0 / GLB (`app/src/main/assets/models/human_muscular_system.glb`)
- **Manifest:** `app/src/main/assets/models/anatomy_3d_manifest.json` (`version = 1.0.0-contract`, 80 bilateral node entries covering 40 `isVisibleIn3D = true` muscles)
- **Node naming contract:** `muscle.<canonical_muscle_id>.<left|right|midline>` (matched case-sensitively by `AnatomyManifestParser` and verified against `muscles.json` in `AnatomyManifestAndFallbackTest` and `CatalogueIntegrityValidatorTest`)
- **Depth layers:**
  - `superficial` (70 nodes) and `intermediate` (10 nodes) are mapped to renderable nodes.
  - Deep muscles (`rotator_cuff`, `rhomboids`, `transversus_abdominis`, `quad_vastus_intermedius`) set `isVisibleIn3D = false`, `meshNodeIds = []` and are explicitly disclosed in `MuscleDetailSheet`, `ExerciseDetailScreen`, and the synchronized muscle list rather than falsely highlighted on a superficial mesh.
- **Lazy Loading & Lifecycle:**
  - `Anatomy3dViewport` (`:visualization:anatomy3d`) loads the GLB lazily and asynchronously only when the Muscles screen is opened (never on cold app startup).
  - Node references and material instances are indexed once on load; exposure/date-range updates modify material colors in-place without recreating the scene or resetting the camera position.
- **Procedural 3D Fallback & 2D Interactive Map:**
  - Until a licensed sculpted GLB asset is bundled at `models/human_muscular_system.glb`, `Anatomy3dViewport` builds an interactive procedural 3D humanoid figure (`ProceduralAnatomySpec`) using the exact same `muscle.<id>.<left|right>` manifest contract and discloses `"PROCEDURAL 3D PREVIEW · GLB NOT BUNDLED"`.
  - A synchronized 2D front/back anatomical Canvas map (`Anatomy2dBodyMap`) shares the exact same canonical muscle IDs, `MuscleRenderState`, and `BilateralExposureBands` and activates automatically if 3D/OpenGL ES 3.0 is unavailable or when selected by the user.
- **Licensing & Provenance Requirements for Bundled GLB:**
  - Any future sculpted `human_muscular_system.glb` asset bundled in `app/src/main/assets/models/` must permit offline bundling, redistribution, modification/mesh separation, and commercial use with documented attribution in this file and in-app notices.
