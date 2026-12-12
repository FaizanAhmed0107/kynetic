package com.kernarix.kynetic.visualization.anatomy3d

enum class ProceduralShapeKind {
    ELLIPSOID,
    CAPSULE_CYLINDER
}

data class ProceduralMuscleGeometrySpec(
    val muscleId: String,
    val shape: ProceduralShapeKind,
    val centerX: Float, // Positive X = anatomical LEFT; mirrored to -centerX for RIGHT
    val centerY: Float,
    val centerZ: Float,
    val scaleX: Float,
    val scaleY: Float,
    val scaleZ: Float,
    val rotXDeg: Float = 0f,
    val rotYDeg: Float = 0f,
    val rotZDeg: Float = 0f
)

data class ProceduralMannequinPartSpec(
    val id: String,
    val shape: ProceduralShapeKind,
    val centerX: Float,
    val centerY: Float,
    val centerZ: Float,
    val scaleX: Float,
    val scaleY: Float,
    val scaleZ: Float,
    val rotZDeg: Float = 0f
)

data class ResolvedProceduralNodeSpec(
    val nodeId: String,
    val muscleId: String,
    val side: ManifestSide,
    val shape: ProceduralShapeKind,
    val x: Float,
    val y: Float,
    val z: Float,
    val scaleX: Float,
    val scaleY: Float,
    val scaleZ: Float,
    val rotXDeg: Float,
    val rotYDeg: Float,
    val rotZDeg: Float
)

object ProceduralAnatomySpec {

    val mannequinCoreParts: List<ProceduralMannequinPartSpec> = listOf(
        ProceduralMannequinPartSpec("head", ProceduralShapeKind.ELLIPSOID, 0f, 0.72f, 0f, 0.095f, 0.115f, 0.105f),
        ProceduralMannequinPartSpec("neck", ProceduralShapeKind.CAPSULE_CYLINDER, 0f, 0.58f, -0.005f, 0.048f, 0.11f, 0.048f),
        ProceduralMannequinPartSpec("thorax_core", ProceduralShapeKind.ELLIPSOID, 0f, 0.34f, 0f, 0.135f, 0.18f, 0.088f),
        ProceduralMannequinPartSpec("pelvis_core", ProceduralShapeKind.ELLIPSOID, 0f, 0.01f, 0f, 0.125f, 0.085f, 0.080f),
        ProceduralMannequinPartSpec("hand_left", ProceduralShapeKind.ELLIPSOID, 0.335f, -0.045f, 0.01f, 0.032f, 0.060f, 0.022f, rotZDeg = 8f),
        ProceduralMannequinPartSpec("hand_right", ProceduralShapeKind.ELLIPSOID, -0.335f, -0.045f, 0.01f, 0.032f, 0.060f, 0.022f, rotZDeg = -8f),
        ProceduralMannequinPartSpec("knee_left", ProceduralShapeKind.ELLIPSOID, 0.100f, -0.455f, 0.015f, 0.044f, 0.042f, 0.044f),
        ProceduralMannequinPartSpec("knee_right", ProceduralShapeKind.ELLIPSOID, -0.100f, -0.455f, 0.015f, 0.044f, 0.042f, 0.044f),
        ProceduralMannequinPartSpec("foot_left", ProceduralShapeKind.ELLIPSOID, 0.100f, -0.825f, 0.045f, 0.042f, 0.028f, 0.088f),
        ProceduralMannequinPartSpec("foot_right", ProceduralShapeKind.ELLIPSOID, -0.100f, -0.825f, 0.045f, 0.042f, 0.028f, 0.088f)
    )

    val muscleTemplates: Map<String, ProceduralMuscleGeometrySpec> = listOf(
        // Chest
        ProceduralMuscleGeometrySpec("pec_clavicular", ProceduralShapeKind.ELLIPSOID, 0.088f, 0.432f, 0.082f, 0.072f, 0.030f, 0.028f, rotYDeg = -14f, rotZDeg = -10f),
        ProceduralMuscleGeometrySpec("pec_sternal", ProceduralShapeKind.ELLIPSOID, 0.086f, 0.358f, 0.092f, 0.078f, 0.048f, 0.032f, rotYDeg = -12f),

        // Shoulders
        ProceduralMuscleGeometrySpec("delt_anterior", ProceduralShapeKind.ELLIPSOID, 0.195f, 0.458f, 0.044f, 0.040f, 0.048f, 0.038f, rotXDeg = 10f),
        ProceduralMuscleGeometrySpec("delt_lateral", ProceduralShapeKind.ELLIPSOID, 0.228f, 0.452f, 0.000f, 0.036f, 0.056f, 0.044f, rotZDeg = 12f),
        ProceduralMuscleGeometrySpec("delt_posterior", ProceduralShapeKind.ELLIPSOID, 0.195f, 0.456f, -0.044f, 0.040f, 0.048f, 0.038f, rotXDeg = -10f),

        // Upper Arm - Anterior & Radial
        ProceduralMuscleGeometrySpec("biceps_long_head", ProceduralShapeKind.ELLIPSOID, 0.268f, 0.312f, 0.028f, 0.024f, 0.072f, 0.024f, rotZDeg = 8f),
        ProceduralMuscleGeometrySpec("biceps_short_head", ProceduralShapeKind.ELLIPSOID, 0.236f, 0.312f, 0.030f, 0.024f, 0.070f, 0.024f, rotZDeg = 8f),
        ProceduralMuscleGeometrySpec("brachialis", ProceduralShapeKind.ELLIPSOID, 0.266f, 0.245f, 0.006f, 0.025f, 0.048f, 0.022f, rotZDeg = 8f),
        ProceduralMuscleGeometrySpec("brachioradialis", ProceduralShapeKind.ELLIPSOID, 0.298f, 0.135f, 0.022f, 0.024f, 0.068f, 0.024f, rotZDeg = 10f),

        // Upper Arm - Posterior
        ProceduralMuscleGeometrySpec("triceps_long_head", ProceduralShapeKind.ELLIPSOID, 0.242f, 0.315f, -0.030f, 0.025f, 0.074f, 0.026f, rotZDeg = 8f),
        ProceduralMuscleGeometrySpec("triceps_lateral_head", ProceduralShapeKind.ELLIPSOID, 0.272f, 0.322f, -0.024f, 0.024f, 0.062f, 0.024f, rotZDeg = 8f),
        ProceduralMuscleGeometrySpec("triceps_medial_head", ProceduralShapeKind.ELLIPSOID, 0.256f, 0.245f, -0.024f, 0.022f, 0.045f, 0.022f, rotZDeg = 8f),

        // Forearms
        ProceduralMuscleGeometrySpec("forearm_flexors", ProceduralShapeKind.CAPSULE_CYLINDER, 0.298f, 0.075f, 0.018f, 0.024f, 0.145f, 0.022f, rotZDeg = 10f),
        ProceduralMuscleGeometrySpec("forearm_extensors", ProceduralShapeKind.CAPSULE_CYLINDER, 0.312f, 0.082f, -0.018f, 0.024f, 0.145f, 0.022f, rotZDeg = 10f),

        // Upper Back & Scapula
        ProceduralMuscleGeometrySpec("traps_upper", ProceduralShapeKind.ELLIPSOID, 0.095f, 0.515f, -0.032f, 0.065f, 0.034f, 0.036f, rotZDeg = -22f),
        ProceduralMuscleGeometrySpec("traps_mid", ProceduralShapeKind.ELLIPSOID, 0.064f, 0.420f, -0.086f, 0.056f, 0.045f, 0.024f),
        ProceduralMuscleGeometrySpec("traps_lower", ProceduralShapeKind.ELLIPSOID, 0.048f, 0.328f, -0.082f, 0.044f, 0.056f, 0.022f, rotZDeg = 12f),
        ProceduralMuscleGeometrySpec("teres_major", ProceduralShapeKind.ELLIPSOID, 0.145f, 0.368f, -0.070f, 0.038f, 0.024f, 0.022f, rotZDeg = 22f),
        ProceduralMuscleGeometrySpec("infraspinatus", ProceduralShapeKind.ELLIPSOID, 0.116f, 0.418f, -0.078f, 0.044f, 0.034f, 0.022f),

        // Lats & Lower Back
        ProceduralMuscleGeometrySpec("lats_upper", ProceduralShapeKind.ELLIPSOID, 0.132f, 0.295f, -0.068f, 0.054f, 0.066f, 0.028f, rotYDeg = 18f, rotZDeg = 10f),
        ProceduralMuscleGeometrySpec("lats_lower", ProceduralShapeKind.ELLIPSOID, 0.105f, 0.195f, -0.072f, 0.048f, 0.060f, 0.026f, rotYDeg = 14f, rotZDeg = 14f),
        ProceduralMuscleGeometrySpec("erector_spinae", ProceduralShapeKind.CAPSULE_CYLINDER, 0.042f, 0.200f, -0.076f, 0.026f, 0.195f, 0.022f),

        // Core & Trunk
        ProceduralMuscleGeometrySpec("rectus_abdominis_upper", ProceduralShapeKind.ELLIPSOID, 0.044f, 0.245f, 0.092f, 0.038f, 0.052f, 0.024f),
        ProceduralMuscleGeometrySpec("rectus_abdominis_lower", ProceduralShapeKind.ELLIPSOID, 0.042f, 0.140f, 0.088f, 0.036f, 0.052f, 0.024f),
        ProceduralMuscleGeometrySpec("obliques_external", ProceduralShapeKind.ELLIPSOID, 0.118f, 0.195f, 0.042f, 0.032f, 0.088f, 0.044f, rotYDeg = -28f),
        ProceduralMuscleGeometrySpec("serratus_anterior", ProceduralShapeKind.ELLIPSOID, 0.142f, 0.295f, 0.044f, 0.028f, 0.052f, 0.042f, rotYDeg = -32f),

        // Glutes & Hips
        ProceduralMuscleGeometrySpec("glute_maximus", ProceduralShapeKind.ELLIPSOID, 0.086f, -0.015f, -0.082f, 0.068f, 0.078f, 0.052f),
        ProceduralMuscleGeometrySpec("glute_medius", ProceduralShapeKind.ELLIPSOID, 0.128f, 0.045f, -0.048f, 0.042f, 0.046f, 0.042f, rotYDeg = 28f),
        ProceduralMuscleGeometrySpec("tfl", ProceduralShapeKind.ELLIPSOID, 0.136f, 0.022f, 0.042f, 0.030f, 0.056f, 0.034f, rotYDeg = -24f),

        // Quads
        ProceduralMuscleGeometrySpec("quad_rectus_femoris", ProceduralShapeKind.ELLIPSOID, 0.098f, -0.265f, 0.066f, 0.034f, 0.145f, 0.032f),
        ProceduralMuscleGeometrySpec("quad_vastus_lateralis", ProceduralShapeKind.ELLIPSOID, 0.140f, -0.275f, 0.038f, 0.036f, 0.155f, 0.042f),
        ProceduralMuscleGeometrySpec("quad_vastus_medialis", ProceduralShapeKind.ELLIPSOID, 0.072f, -0.352f, 0.058f, 0.030f, 0.072f, 0.030f),

        // Hamstrings & Adductors
        ProceduralMuscleGeometrySpec("ham_biceps_femoris", ProceduralShapeKind.ELLIPSOID, 0.124f, -0.278f, -0.056f, 0.034f, 0.148f, 0.036f),
        ProceduralMuscleGeometrySpec("ham_semitendinosus", ProceduralShapeKind.ELLIPSOID, 0.076f, -0.278f, -0.062f, 0.030f, 0.142f, 0.034f),
        ProceduralMuscleGeometrySpec("ham_semimembranosus", ProceduralShapeKind.ELLIPSOID, 0.064f, -0.322f, -0.048f, 0.028f, 0.105f, 0.030f),
        ProceduralMuscleGeometrySpec("hip_adductors", ProceduralShapeKind.ELLIPSOID, 0.052f, -0.205f, 0.016f, 0.030f, 0.125f, 0.036f, rotZDeg = 8f),

        // Lower Legs
        ProceduralMuscleGeometrySpec("gastrocnemius_medial", ProceduralShapeKind.ELLIPSOID, 0.080f, -0.578f, -0.036f, 0.026f, 0.082f, 0.030f),
        ProceduralMuscleGeometrySpec("gastrocnemius_lateral", ProceduralShapeKind.ELLIPSOID, 0.118f, -0.578f, -0.034f, 0.026f, 0.082f, 0.030f),
        ProceduralMuscleGeometrySpec("soleus", ProceduralShapeKind.ELLIPSOID, 0.098f, -0.665f, -0.028f, 0.032f, 0.088f, 0.028f),
        ProceduralMuscleGeometrySpec("tibialis_anterior", ProceduralShapeKind.ELLIPSOID, 0.106f, -0.638f, 0.028f, 0.024f, 0.118f, 0.024f)
    ).associateBy { it.muscleId }

    fun resolveNodeSpec(node: AnatomyManifestNode): ResolvedProceduralNodeSpec? {
        val template = muscleTemplates[node.muscleId] ?: return null
        val sign = when (node.side) {
            ManifestSide.LEFT -> 1f
            ManifestSide.RIGHT -> -1f
            ManifestSide.MIDLINE -> 0f
        }
        return ResolvedProceduralNodeSpec(
            nodeId = node.nodeId,
            muscleId = node.muscleId,
            side = node.side,
            shape = template.shape,
            x = template.centerX * sign,
            y = template.centerY,
            z = template.centerZ,
            scaleX = template.scaleX,
            scaleY = template.scaleY,
            scaleZ = template.scaleZ,
            rotXDeg = template.rotXDeg,
            rotYDeg = template.rotYDeg * sign,
            rotZDeg = template.rotZDeg * sign
        )
    }
}
