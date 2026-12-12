package com.kernarix.kynetic.core.dataio.catalogue

data class CatalogueValidationResult(
    val errors: List<String>
) {
    val isValid: Boolean get() = errors.isEmpty()
}

object CatalogueIntegrityValidator {

    private val validAnatomicalLevels = setOf("group", "muscle", "head", "region")
    private val validSideModes = setOf("bilateral", "left_right_specific", "midline")
    private val validDepthLayers = setOf("superficial", "intermediate", "deep")
    private val validDifficulties = setOf("beginner", "intermediate", "advanced")
    private val validUnilateralModes = setOf("bilateral", "unilateral", "alternating", "either")
    private val validConfidenceLevels = setOf("low", "medium", "high")
    private val validPublishedStatuses = setOf("reviewed", "published")

    fun validate(bundle: CatalogueBundle): CatalogueValidationResult {
        val errors = mutableListOf<String>()

        if (bundle.manifest.catalogueVersion.isBlank()) {
            errors += "catalogue_manifest.catalogueVersion must not be blank"
        }

        val regionIds = checkUniqueIds(bundle.bodyRegions.map { it.id }, "body_region", errors)
        val groupIds = checkUniqueIds(bundle.muscleGroups.map { it.id }, "muscle_group", errors)
        val muscleIds = checkUniqueIds(bundle.muscles.map { it.id }, "muscle", errors)
        val equipmentIds = checkUniqueIds(bundle.equipment.map { it.id }, "equipment", errors)
        val patternIds = checkUniqueIds(bundle.movementPatterns.map { it.id }, "movement_pattern", errors)
        val categoryIds = checkUniqueIds(bundle.exerciseCategories.map { it.id }, "exercise_category", errors)
        val sourceIds = checkUniqueIds(bundle.mappingSources.map { it.id }, "mapping_source", errors)
        val exerciseIds = checkUniqueIds(bundle.exercises.map { it.id }, "exercise", errors)
        checkUniqueIds(bundle.exercises.map { it.slug }, "exercise.slug", errors)
        checkUniqueIds(bundle.mappings.map { it.id }, "exercise_muscle_mapping", errors)

        val manifestNodeIds = checkUniqueIds(
            bundle.anatomy3dManifest.nodes.map { it.nodeId },
            "anatomy_3d_manifest.node",
            errors
        )

        bundle.muscleGroups.forEach { group ->
            if (group.bodyRegionId !in regionIds) {
                errors += "MuscleGroup '${group.id}' references missing bodyRegionId '${group.bodyRegionId}'"
            }
        }

        bundle.muscles.forEach { muscle ->
            if (muscle.bodyRegionId !in regionIds) {
                errors += "Muscle '${muscle.id}' references missing bodyRegionId '${muscle.bodyRegionId}'"
            }
            if (muscle.muscleGroupId !in groupIds) {
                errors += "Muscle '${muscle.id}' references missing muscleGroupId '${muscle.muscleGroupId}'"
            }
            if (muscle.parentId != null && muscle.parentId !in muscleIds) {
                errors += "Muscle '${muscle.id}' references missing parentId '${muscle.parentId}'"
            }
            if (muscle.anatomicalLevel !in validAnatomicalLevels) {
                errors += "Muscle '${muscle.id}' has invalid anatomicalLevel '${muscle.anatomicalLevel}'"
            }
            if (muscle.sideMode !in validSideModes) {
                errors += "Muscle '${muscle.id}' has invalid sideMode '${muscle.sideMode}'"
            }
            if (muscle.depthLayer !in validDepthLayers) {
                errors += "Muscle '${muscle.id}' has invalid depthLayer '${muscle.depthLayer}'"
            }
            if (muscle.isVisibleIn3D) {
                if (muscle.meshNodeIds.isEmpty()) {
                    errors += "Muscle '${muscle.id}' has isVisibleIn3D=true but empty meshNodeIds"
                }
                muscle.meshNodeIds.forEach { nodeId ->
                    if (nodeId !in manifestNodeIds) {
                        errors += "Muscle '${muscle.id}' references unknown mesh node '$nodeId'"
                    }
                }
            } else if (muscle.meshNodeIds.isNotEmpty()) {
                errors += "Muscle '${muscle.id}' has isVisibleIn3D=false but defines meshNodeIds"
            }
        }

        bundle.anatomy3dManifest.nodes.forEach { node ->
            if (node.muscleId !in muscleIds) {
                errors += "3D manifest node '${node.nodeId}' references unknown muscleId '${node.muscleId}'"
            }
        }

        val variantsByExercise = mutableMapOf<String, Set<String>>()
        val allVariantIds = mutableSetOf<String>()

        bundle.exercises.forEach { ex ->
            if (ex.name.isBlank() || ex.instructions.isEmpty()) {
                errors += "Exercise '${ex.id}' must have a non-blank name and at least one instruction"
            }
            ex.equipmentIds.forEach { eqId ->
                if (eqId !in equipmentIds) errors += "Exercise '${ex.id}' references missing equipmentId '$eqId'"
            }
            ex.movementPatternIds.forEach { pId ->
                if (pId !in patternIds) errors += "Exercise '${ex.id}' references missing movementPatternId '$pId'"
            }
            ex.categoryIds.forEach { cId ->
                if (cId !in categoryIds) errors += "Exercise '${ex.id}' references missing categoryId '$cId'"
            }
            if (ex.difficulty != null && ex.difficulty !in validDifficulties) {
                errors += "Exercise '${ex.id}' has invalid difficulty '${ex.difficulty}'"
            }
            if (ex.unilateralMode !in validUnilateralModes) {
                errors += "Exercise '${ex.id}' has invalid unilateralMode '${ex.unilateralMode}'"
            }
            val variantSet = mutableSetOf<String>()
            ex.variants.forEach { v ->
                if (!allVariantIds.add(v.id)) {
                    errors += "Duplicate variant ID '${v.id}'"
                }
                variantSet += v.id
            }
            variantsByExercise[ex.id] = variantSet
        }

        bundle.mappings.forEach { m ->
            if (m.exerciseId !in exerciseIds) {
                errors += "Mapping '${m.id}' references missing exerciseId '${m.exerciseId}'"
            }
            if (m.variantId != null) {
                val allowedVariants = variantsByExercise[m.exerciseId].orEmpty()
                if (m.variantId !in allowedVariants) {
                    errors += "Mapping '${m.id}' references variantId '${m.variantId}' not belonging to exercise '${m.exerciseId}'"
                }
            }
            if (m.muscleRegionId !in muscleIds) {
                errors += "Mapping '${m.id}' references missing muscleRegionId '${m.muscleRegionId}'"
            }
            if (m.contributionLevel !in 0..4) {
                errors += "Mapping '${m.id}' has out-of-range contributionLevel ${m.contributionLevel}"
            }
            if (m.confidence !in validConfidenceLevels) {
                errors += "Mapping '${m.id}' has invalid confidence '${m.confidence}'"
            }
            if (m.rationale.isBlank()) {
                errors += "Mapping '${m.id}' must include a non-blank rationale"
            }
            if (m.sourceIds.isEmpty()) {
                errors += "Mapping '${m.id}' must include at least one sourceId"
            }
            m.sourceIds.forEach { sId ->
                if (sId !in sourceIds) errors += "Mapping '${m.id}' references missing sourceId '$sId'"
            }
            if (m.reviewStatus !in validPublishedStatuses) {
                errors += "Mapping '${m.id}' has non-published reviewStatus '${m.reviewStatus}'"
            }
        }

        val baseMappedExercises = bundle.mappings.filter { it.variantId == null && it.contributionLevel > 0 }
            .map { it.exerciseId }
            .toSet()
        bundle.exercises.forEach { ex ->
            if (ex.id !in baseMappedExercises) {
                errors += "Exercise '${ex.id}' has no published base muscle mapping"
            }
        }

        return CatalogueValidationResult(errors = errors)
    }

    private fun checkUniqueIds(
        ids: List<String>,
        entityName: String,
        errors: MutableList<String>
    ): Set<String> {
        val seen = mutableSetOf<String>()
        ids.forEach { id ->
            if (id.isBlank()) {
                errors += "$entityName contains a blank ID"
            } else if (!seen.add(id)) {
                errors += "Duplicate $entityName ID: '$id'"
            }
        }
        return seen
    }
}
