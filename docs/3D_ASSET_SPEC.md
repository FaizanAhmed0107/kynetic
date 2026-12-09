# Kynetic 3D Asset Specification

- **Format:** glTF 2.0 / GLB (`app/src/main/assets/models/human_muscular_system.glb`)
- **Node naming contract:** `muscle.<canonical_muscle_id>.<left|right|midline>`
- **Manifest:** Links canonical `MuscleId`s to one or more GLB node names; verified automatically by unit tests.
- **Licensing:** Must permit offline bundling, redistribution, modification/mesh separation, and commercial use with documented attribution.
