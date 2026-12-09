package com.kernarix.kynetic.core.data.catalogue

import android.content.Context
import com.kernarix.kynetic.core.common.DispatcherProvider
import com.kernarix.kynetic.core.dataio.catalogue.CatalogueBundle
import com.kernarix.kynetic.core.dataio.catalogue.CatalogueBundleParser
import com.kernarix.kynetic.core.dataio.catalogue.CatalogueIntegrityValidator
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AssetCatalogueLoader @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val dispatcherProvider: DispatcherProvider
) {
    suspend fun loadAndValidate(): CatalogueBundle = withContext(dispatcherProvider.io) {
        val bundle = CatalogueBundleParser.parse(
            manifestJson = readAssetText("catalogue/catalogue_manifest.json"),
            bodyRegionsJson = readAssetText("catalogue/body_regions.json"),
            muscleGroupsJson = readAssetText("catalogue/muscle_groups.json"),
            musclesJson = readAssetText("catalogue/muscles.json"),
            equipmentJson = readAssetText("catalogue/equipment.json"),
            movementPatternsJson = readAssetText("catalogue/movement_patterns.json"),
            exerciseCategoriesJson = readAssetText("catalogue/exercise_categories.json"),
            mappingSourcesJson = readAssetText("catalogue/mapping_sources.json"),
            exercisesJson = readAssetText("catalogue/exercises.json"),
            mappingsJson = readAssetText("catalogue/exercise_muscle_mappings.json"),
            anatomy3dManifestJson = readAssetText("models/anatomy_3d_manifest.json")
        )
        val validation = CatalogueIntegrityValidator.validate(bundle)
        check(validation.isValid) {
            "Built-in catalogue validation failed:\n${validation.errors.joinToString("\n")}"
        }
        bundle
    }

    private fun readAssetText(path: String): String =
        context.assets.open(path).bufferedReader().use { it.readText() }
}
