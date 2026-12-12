package com.kernarix.kynetic.core.model

enum class ExerciseDifficulty {
    BEGINNER,
    INTERMEDIATE,
    ADVANCED
}

enum class UnilateralMode {
    BILATERAL,
    UNILATERAL,
    ALTERNATING,
    EITHER
}

enum class ReviewStatus {
    DRAFT,
    REVIEWED,
    PUBLISHED
}

data class Equipment(
    val id: String,
    val name: String,
    val category: String
)

data class MovementPattern(
    val id: String,
    val name: String,
    val description: String
)

data class ExerciseCategory(
    val id: String,
    val name: String
)

data class MappingSource(
    val id: String,
    val title: String,
    val authorOrOrg: String,
    val url: String?,
    val accessDate: String,
    val licenseNote: String
)

data class ExerciseVariant(
    val id: String,
    val exerciseId: String,
    val name: String,
    val setupNotes: String,
    val revision: Int
)

data class ExerciseMuscleMapping(
    val id: String,
    val exerciseId: String,
    val variantId: String?,
    val muscleRegionId: String,
    val contributionLevel: ContributionLevel,
    val role: String,
    val confidence: ConfidenceLevel,
    val rationale: String,
    val conditions: List<String>,
    val sourceIds: List<String>,
    val reviewStatus: ReviewStatus,
    val revision: Int
)

data class Exercise(
    val id: String,
    val slug: String,
    val name: String,
    val aliases: List<String>,
    val description: String,
    val instructions: List<String>,
    val formMistakes: List<String>,
    val safetyNotes: List<String>,
    val equipmentIds: List<String>,
    val movementPatternIds: List<String>,
    val categoryIds: List<String>,
    val difficulty: ExerciseDifficulty?,
    val unilateralMode: UnilateralMode,
    val isBodyweight: Boolean,
    val isTimed: Boolean,
    val isCustom: Boolean,
    val source: String,
    val revision: Int,
    val isArchived: Boolean,
    val hasOverride: Boolean = false,
    val userTags: List<String> = emptyList()
)

data class ExerciseListItem(
    val exercise: Exercise,
    val primeMoverLabels: List<String>,
    val secondaryContributorCount: Int,
    val equipmentNames: List<String>,
    val movementPatternNames: List<String>,
    val isFavorite: Boolean,
    val lastPerformedEpochMillis: Long?
)

data class ExerciseMuscleContribution(
    val muscle: Muscle,
    val mapping: ExerciseMuscleMapping,
    val isVariantOverride: Boolean
)

data class ExerciseDetail(
    val exercise: Exercise,
    val equipment: List<Equipment>,
    val movementPatterns: List<MovementPattern>,
    val categories: List<ExerciseCategory>,
    val variants: List<ExerciseVariant>,
    val baseContributions: List<ExerciseMuscleContribution>,
    val variantContributions: Map<String, List<ExerciseMuscleContribution>>,
    val sourcesById: Map<String, MappingSource>,
    val isFavorite: Boolean,
    val userNotes: String,
    val override: UserExerciseOverride? = null,
    val hasCustomMappings: Boolean = false,
    val userTags: List<String> = emptyList()
)

enum class ExerciseSortOrder {
    ALPHABETICAL,
    RECENTLY_USED
}

data class ExerciseSearchQuery(
    val query: String = "",
    val muscleGroupId: String? = null,
    val muscleId: String? = null,
    val equipmentId: String? = null,
    val movementPatternId: String? = null,
    val categoryId: String? = null,
    val difficulty: ExerciseDifficulty? = null,
    val favoritesOnly: Boolean = false,
    val customOnly: Boolean = false,
    val includeArchivedCustom: Boolean = false,
    val tag: String? = null,
    val sortOrder: ExerciseSortOrder = ExerciseSortOrder.ALPHABETICAL
)

data class ExerciseFilterOptions(
    val muscleGroups: List<MuscleGroup> = emptyList(),
    val equipment: List<Equipment> = emptyList(),
    val movementPatterns: List<MovementPattern> = emptyList(),
    val categories: List<ExerciseCategory> = emptyList(),
    val userTags: List<String> = emptyList()
)
