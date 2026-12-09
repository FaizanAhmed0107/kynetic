package com.kernarix.kynetic.core.dataio.catalogue

import kotlinx.serialization.json.Json

object CatalogueBundleParser {
    private val json = Json {
        ignoreUnknownKeys = false
        isLenient = false
    }

    fun parse(
        manifestJson: String,
        bodyRegionsJson: String,
        muscleGroupsJson: String,
        musclesJson: String,
        equipmentJson: String,
        movementPatternsJson: String,
        exerciseCategoriesJson: String,
        mappingSourcesJson: String,
        exercisesJson: String,
        mappingsJson: String,
        anatomy3dManifestJson: String
    ): CatalogueBundle = CatalogueBundle(
        manifest = json.decodeFromString(manifestJson),
        bodyRegions = json.decodeFromString(bodyRegionsJson),
        muscleGroups = json.decodeFromString(muscleGroupsJson),
        muscles = json.decodeFromString(musclesJson),
        equipment = json.decodeFromString(equipmentJson),
        movementPatterns = json.decodeFromString(movementPatternsJson),
        exerciseCategories = json.decodeFromString(exerciseCategoriesJson),
        mappingSources = json.decodeFromString(mappingSourcesJson),
        exercises = json.decodeFromString(exercisesJson),
        mappings = json.decodeFromString(mappingsJson),
        anatomy3dManifest = json.decodeFromString(anatomy3dManifestJson)
    )
}
