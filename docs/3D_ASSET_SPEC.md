# Kynetic 3D Asset Specification

- **Format:** glTF 2.0 / GLB (`app/src/main/assets/models/human_muscular_system.glb`, uncompressed standard glTF 2.0 binary without required extensions for direct offline loading via Google Filament / SceneView)
- **Manifest:** `app/src/main/assets/models/anatomy_3d_manifest.json` (`version = 1.0.0`, 80 bilateral node entries covering 40 `isVisibleIn3D = true` muscles)
- **Node naming contract:** `muscle.<canonical_muscle_id>.<left|right|midline>` (matched case-sensitively by `AnatomyManifestParser` and verified against `muscles.json` and the bundled GLB in `AnatomyManifestAndFallbackTest` and `CatalogueIntegrityValidatorTest`)
- **Non-interactive context nodes:** `context.head`, `context.body_muscles`, and `context.tendons_fascia` provide anatomical silhouette and connective-tissue context and are styled neutrally with touch picking disabled so taps resolve directly to interactive muscles.
- **Depth layers:**
  - `superficial` (70 nodes) and `intermediate` (10 nodes) are mapped to renderable nodes.
  - Deep muscles (`rotator_cuff`, `rhomboids`, `transversus_abdominis`, `quad_vastus_intermedius`) set `isVisibleIn3D = false`, `meshNodeIds = []` and are explicitly disclosed in `MuscleDetailSheet`, `ExerciseDetailScreen`, and the synchronized muscle list rather than falsely highlighted on a superficial mesh.
- **Lazy Loading & Lifecycle:**
  - `Anatomy3dViewport` (`:visualization:anatomy3d`) loads the bundled GLB lazily and asynchronously only when the Muscles screen is opened (never on cold app startup).
  - Node references and material instances are indexed once on load; exposure/date-range updates modify material colors in-place without recreating the scene or resetting the camera position.
- **Procedural 3D & 2D Fallbacks:**
  - If the GLB fails to load at runtime, `Anatomy3dViewport` falls back to `ProceduralAnatomySpec` (`PROCEDURAL 3D PREVIEW · GLB NOT BUNDLED`).
  - A synchronized 2D front/back anatomical Canvas map (`Anatomy2dBodyMap`) shares the exact same canonical muscle IDs, `MuscleRenderState`, and `BilateralExposureBands` and activates automatically if 3D/OpenGL ES 3.0 is unavailable or when selected by the user.
- **Bundled GLB Provenance & Licensing:**
  - **Muscular anatomy & connective tissues (`muscle.*`, `context.body_muscles`, `context.tendons_fascia`):** Derived from [Z-Anatomy](https://www.z-anatomy.com/) (by Gauthier Kervyn & contributors) / [BodyParts3D](https://lifesciencedb.jp/bp3d/) (by DBCLS), licensed under **CC BY-SA 4.0** (sourced via [abhitsian/kinetic-atlas](https://github.com/abhitsian/kinetic-atlas)). Modifications for Kynetic: reoriented from Z-up mm to Y-up meters centered at origin, grouped/merged into Kynetic's 80 canonical bilateral `muscle.<id>.<side>` nodes (with `latissimus dorsi` and `rectus abdominis` cleanly plane-split into upper/lower divisions), non-manifest superficial/tendon anatomy grouped into neutral context nodes, and geometry decimated via `gltf-transform` (`meshoptimizer`) for mobile GPU performance.
  - **Sculpted head bust (`context.head`):** Derived from the Lee Perry-Smith head scan, licensed under **CC BY 3.0**, neck-clipped, centered, and simplified to sit cleanly atop the cervical anatomy.
