package com.kernarix.kynetic.core.dataio.catalogue

import kotlinx.serialization.Serializable

@Serializable
data class CatalogueManifestDto(
    val catalogueVersion: String,
    val checksum: String,
    val description: String
)

@Serializable
data class BodyRegionDto(
    val id: String,
    val name: String,
    val sortOrder: Int
)

@Serializable
data class MuscleGroupDto(
    val id: String,
    val bodyRegionId: String,
    val name: String,
    val sortOrder: Int
)

@Serializable
data class MuscleDto(
    val id: String,
    val parentId: String? = null,
    val bodyRegionId: String,
    val muscleGroupId: String,
    val name: String,
    val commonName: String? = null,
    val anatomicalLevel: String,
    val sideMode: String,
    val depthLayer: String,
    val description: String,
    val functionTags: List<String>,
    val isVisibleIn3D: Boolean,
    val meshNodeIds: List<String> = emptyList(),
    val source: String,
    val confidenceNotes: String,
    val revision: Int
)

@Serializable
data class EquipmentDto(
    val id: String,
    val name: String,
    val category: String
)

@Serializable
data class MovementPatternDto(
    val id: String,
    val name: String,
    val description: String
)

@Serializable
data class ExerciseCategoryDto(
    val id: String,
    val name: String
)

@Serializable
data class MappingSourceDto(
    val id: String,
    val title: String,
    val authorOrOrg: String,
    val url: String? = null,
    val accessDate: String,
    val licenseNote: String
)

@Serializable
data class ExerciseVariantDto(
    val id: String,
    val name: String,
    val setupNotes: String,
    val revision: Int = 1
)

@Serializable
data class ExerciseDto(
    val id: String,
    val slug: String,
    val name: String,
    val aliases: List<String> = emptyList(),
    val description: String,
    val instructions: List<String>,
    val formMistakes: List<String> = emptyList(),
    val safetyNotes: List<String> = emptyList(),
    val equipmentIds: List<String>,
    val movementPatternIds: List<String>,
    val categoryIds: List<String>,
    val difficulty: String? = null,
    val unilateralMode: String,
    val isBodyweight: Boolean = false,
    val isTimed: Boolean = false,
    val source: String,
    val revision: Int,
    val variants: List<ExerciseVariantDto> = emptyList()
)

@Serializable
data class ExerciseMuscleMappingDto(
    val id: String,
    val exerciseId: String,
    val variantId: String? = null,
    val muscleRegionId: String,
    val contributionLevel: Int,
    val role: String,
    val confidence: String,
    val rationale: String,
    val conditions: List<String> = emptyList(),
    val sourceIds: List<String>,
    val reviewStatus: String,
    val revision: Int
)

@Serializable
data class AnatomyMeshNodeDto(
    val nodeId: String,
    val muscleId: String,
    val side: String,
    val depthLayer: String
)

@Serializable
data class Anatomy3dManifestDto(
    val assetFile: String,
    val version: String,
    val isPlaceholderContract: Boolean,
    val nodes: List<AnatomyMeshNodeDto>
)

data class CatalogueBundle(
    val manifest: CatalogueManifestDto,
    val bodyRegions: List<BodyRegionDto>,
    val muscleGroups: List<MuscleGroupDto>,
    val muscles: List<MuscleDto>,
    val equipment: List<EquipmentDto>,
    val movementPatterns: List<MovementPatternDto>,
    val exerciseCategories: List<ExerciseCategoryDto>,
    val mappingSources: List<MappingSourceDto>,
    val exercises: List<ExerciseDto>,
    val mappings: List<ExerciseMuscleMappingDto>,
    val anatomy3dManifest: Anatomy3dManifestDto
)
