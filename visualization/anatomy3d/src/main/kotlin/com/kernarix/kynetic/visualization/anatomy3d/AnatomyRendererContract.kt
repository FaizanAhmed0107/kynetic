package com.kernarix.kynetic.visualization.anatomy3d

import com.kernarix.kynetic.core.model.ExposureBand
import com.kernarix.kynetic.core.model.MuscleRenderState

enum class CameraPreset {
    FRONT,
    BACK,
    LEFT,
    RIGHT,
    RESET
}

enum class SideFilter {
    BOTH,
    LEFT,
    RIGHT
}

enum class LayerFilter {
    SUPERFICIAL,
    DEEP
}

enum class AnatomyViewMode {
    THREE_D,
    TWO_D,
    LIST
}

enum class AnatomyRenderSource {
    SCULPTED_GLB,
    PROCEDURAL_3D,
    FALLBACK_2D
}

data class BilateralExposureBands(
    val left: ExposureBand,
    val right: ExposureBand
)

interface AnatomyViewportController {
    fun applyCameraPreset(preset: CameraPreset)
    fun setSideFilter(sideFilter: SideFilter)
    fun setLayerFilter(layerFilter: LayerFilter)
    fun setIsolateSelected(isolate: Boolean)
    fun updateMuscleStates(states: Map<String, MuscleRenderState>)
}
