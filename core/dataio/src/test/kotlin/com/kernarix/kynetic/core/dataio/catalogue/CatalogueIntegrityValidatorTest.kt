package com.kernarix.kynetic.core.dataio.catalogue

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class CatalogueIntegrityValidatorTest {

    private fun resolveAppAssetsDir(): File {
        val candidates = listOf(
            File("app/src/main/assets"),
            File("../app/src/main/assets"),
            File("../../app/src/main/assets")
        )
        return candidates.firstOrNull { it.exists() && it.isDirectory }
            ?: error("Could not locate app/src/main/assets from working dir: ${File(".").absolutePath}")
    }

    private fun loadRealBundle(): CatalogueBundle {
        val assetsDir = resolveAppAssetsDir()
        val catalogueDir = File(assetsDir, "catalogue")
        return CatalogueBundleParser.parse(
            manifestJson = File(catalogueDir, "catalogue_manifest.json").readText(),
            bodyRegionsJson = File(catalogueDir, "body_regions.json").readText(),
            muscleGroupsJson = File(catalogueDir, "muscle_groups.json").readText(),
            musclesJson = File(catalogueDir, "muscles.json").readText(),
            equipmentJson = File(catalogueDir, "equipment.json").readText(),
            movementPatternsJson = File(catalogueDir, "movement_patterns.json").readText(),
            exerciseCategoriesJson = File(catalogueDir, "exercise_categories.json").readText(),
            mappingSourcesJson = File(catalogueDir, "mapping_sources.json").readText(),
            exercisesJson = File(catalogueDir, "exercises.json").readText(),
            mappingsJson = File(catalogueDir, "exercise_muscle_mappings.json").readText(),
            anatomy3dManifestJson = File(assetsDir, "models/anatomy_3d_manifest.json").readText()
        )
    }

    @Test
    fun pilotCatalogueAssetsPassIntegrityAndMeshValidation() {
        val bundle = loadRealBundle()
        val result = CatalogueIntegrityValidator.validate(bundle)

        assertTrue(
            "Expected pilot catalogue to pass validation, but found errors:\n${result.errors.joinToString("\n")}",
            result.isValid
        )
        assertEquals("1.0.0-pilot", bundle.manifest.catalogueVersion)
        assertEquals(26, bundle.exercises.size)
        assertEquals(44, bundle.muscles.size)
        assertEquals(80, bundle.anatomy3dManifest.nodes.size)
    }

    @Test
    fun validatorRejectsDraftReviewStatus() {
        val bundle = loadRealBundle()
        val broken = bundle.copy(
            mappings = bundle.mappings.mapIndexed { index, mapping ->
                if (index == 0) mapping.copy(reviewStatus = "draft") else mapping
            }
        )

        val result = CatalogueIntegrityValidator.validate(broken)
        assertFalse(result.isValid)
        assertTrue(result.errors.any { it.contains("non-published reviewStatus 'draft'") })
    }

    @Test
    fun validatorRejectsMissingMuscleReferenceInMapping() {
        val bundle = loadRealBundle()
        val broken = bundle.copy(
            mappings = bundle.mappings.mapIndexed { index, mapping ->
                if (index == 0) mapping.copy(muscleRegionId = "non_existent_muscle") else mapping
            }
        )

        val result = CatalogueIntegrityValidator.validate(broken)
        assertFalse(result.isValid)
        assertTrue(result.errors.any { it.contains("missing muscleRegionId 'non_existent_muscle'") })
    }

    @Test
    fun validatorRejectsUnknownMeshNodeId() {
        val bundle = loadRealBundle()
        val broken = bundle.copy(
            muscles = bundle.muscles.map { muscle ->
                if (muscle.isVisibleIn3D && muscle.id == "pec_clavicular") {
                    muscle.copy(meshNodeIds = listOf("muscle.missing_node.left"))
                } else {
                    muscle
                }
            }
        )

        val result = CatalogueIntegrityValidator.validate(broken)
        assertFalse(result.isValid)
        assertTrue(result.errors.any { it.contains("unknown mesh node 'muscle.missing_node.left'") })
    }

    @Test
    fun validatorRejectsVisible3dMuscleWithEmptyMeshNodeIds() {
        val bundle = loadRealBundle()
        val broken = bundle.copy(
            muscles = bundle.muscles.map { muscle ->
                if (muscle.id == "rotator_cuff") {
                    muscle.copy(isVisibleIn3D = true, meshNodeIds = emptyList())
                } else {
                    muscle
                }
            }
        )

        val result = CatalogueIntegrityValidator.validate(broken)
        assertFalse(result.isValid)
        assertTrue(result.errors.any { it.contains("isVisibleIn3D=true but empty meshNodeIds") })
    }
}
