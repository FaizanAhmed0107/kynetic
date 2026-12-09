package com.kernarix.kynetic.core.model

enum class AnatomicalLevel {
    GROUP,
    MUSCLE,
    HEAD,
    REGION
}

enum class MuscleSideMode {
    BILATERAL,
    LEFT_RIGHT_SPECIFIC,
    MIDLINE
}

enum class MuscleDepthLayer {
    SUPERFICIAL,
    INTERMEDIATE,
    DEEP
}

data class BodyRegion(
    val id: String,
    val name: String,
    val sortOrder: Int
)

data class MuscleGroup(
    val id: String,
    val bodyRegionId: String,
    val name: String,
    val sortOrder: Int
)

data class Muscle(
    val id: String,
    val parentId: String?,
    val bodyRegionId: String,
    val muscleGroupId: String,
    val name: String,
    val commonName: String?,
    val anatomicalLevel: AnatomicalLevel,
    val sideMode: MuscleSideMode,
    val depthLayer: MuscleDepthLayer,
    val description: String,
    val functionTags: List<String>,
    val isVisibleIn3D: Boolean,
    val meshNodeIds: List<String>,
    val source: String,
    val confidenceNotes: String,
    val revision: Int
)
