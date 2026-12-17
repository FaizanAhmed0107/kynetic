package com.kernarix.kynetic.visualization.anatomy3d

import android.app.ActivityManager
import android.content.Context
import android.view.MotionEvent
import android.view.View
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.colorspace.ColorSpaces
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.unit.dp
import com.google.android.filament.Engine
import com.google.android.filament.MaterialInstance
import com.kernarix.kynetic.core.designsystem.theme.KyneticTheme
import com.kernarix.kynetic.core.model.MuscleRenderState
import io.github.sceneview.Scene
import io.github.sceneview.SceneView
import io.github.sceneview.gesture.CameraGestureDetector
import io.github.sceneview.loaders.MaterialLoader
import io.github.sceneview.material.setColor
import io.github.sceneview.math.Position
import io.github.sceneview.math.Rotation
import io.github.sceneview.math.Scale
import io.github.sceneview.math.Transform
import io.github.sceneview.node.CylinderNode
import io.github.sceneview.node.GeometryNode
import io.github.sceneview.node.ModelNode
import io.github.sceneview.node.Node
import io.github.sceneview.node.RenderableNode
import io.github.sceneview.node.SphereNode
import io.github.sceneview.rememberCameraNode
import io.github.sceneview.rememberEngine
import io.github.sceneview.rememberEnvironment
import io.github.sceneview.rememberEnvironmentLoader
import io.github.sceneview.rememberMainLightNode
import io.github.sceneview.rememberMaterialLoader
import io.github.sceneview.rememberModelLoader
import io.github.sceneview.rememberNodes
import io.github.sceneview.rememberOnGestureListener
import io.github.sceneview.safeDestroyGeometry
import io.github.sceneview.safeDestroyRenderable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private val TargetOrigin = Position(0.0f, 0.0f, 0.0f)

private fun presetOrbitPosition(preset: CameraPreset): Position = when (preset) {
    CameraPreset.FRONT, CameraPreset.RESET -> Position(0.0f, 0.06f, 2.45f)
    CameraPreset.BACK -> Position(0.0f, 0.06f, -2.45f)
    CameraPreset.LEFT -> Position(2.45f, 0.06f, 0.0f)
    CameraPreset.RIGHT -> Position(-2.45f, 0.06f, 0.0f)
}

private class AnatomyCameraManipulator(
    initialOrbitPosition: Position,
    initialTargetPosition: Position
) : CameraGestureDetector.CameraManipulator {

    private var viewportWidth: Int = 1
    private var viewportHeight: Int = 1

    private var delegate: CameraGestureDetector.DefaultCameraManipulator =
        CameraGestureDetector.DefaultCameraManipulator(
            orbitHomePosition = initialOrbitPosition,
            targetPosition = initialTargetPosition
        )

    fun jumpTo(orbitPosition: Position, target: Position = TargetOrigin) {
        delegate = CameraGestureDetector.DefaultCameraManipulator(
            orbitHomePosition = orbitPosition,
            targetPosition = target
        ).apply {
            setViewport(viewportWidth.coerceAtLeast(1), viewportHeight.coerceAtLeast(1))
        }
    }

    override fun setViewport(width: Int, height: Int) {
        viewportWidth = width.coerceAtLeast(1)
        viewportHeight = height.coerceAtLeast(1)
        delegate.setViewport(viewportWidth, viewportHeight)
    }

    override fun getTransform(): Transform = delegate.getTransform()

    override fun grabBegin(x: Int, y: Int, strafe: Boolean) {
        delegate.grabBegin(x, y, strafe)
    }

    override fun grabUpdate(x: Int, y: Int) {
        delegate.grabUpdate(x, y)
    }

    override fun grabEnd() {
        delegate.grabEnd()
    }

    override fun scrollBegin(x: Int, y: Int, separation: Float) {
        delegate.scrollBegin(x, y, separation)
    }

    override fun scrollUpdate(x: Int, y: Int, prevSeparation: Float, currSeparation: Float) {
        delegate.scrollUpdate(x, y, prevSeparation, currSeparation)
    }

    override fun scrollEnd() {
        delegate.scrollEnd()
    }

    override fun update(deltaTime: Float) {
        delegate.update(deltaTime)
    }
}

private data class IndexedMuscleNode(
    val manifestNode: AnatomyManifestNode,
    val renderableNode: RenderableNode,
    val opaqueMaterial: MaterialInstance,
    val transparentMaterial: MaterialInstance
)

private data class IndexedContextNode(
    val nodeName: String,
    val renderableNode: RenderableNode,
    val material: MaterialInstance
)

private fun contextColorForNode(nodeName: String, isDark: Boolean): Color = when (nodeName) {
    "context.head" -> if (isDark) Color(0xFF20252E) else Color(0xFFC2C9D4)
    "context.tendons_fascia" -> if (isDark) Color(0xFF3A414D) else Color(0xFFE5E9F0)
    else -> if (isDark) Color(0xFF1A1E25) else Color(0xFFB4BCC8)
}

@Composable
fun Anatomy3dViewport(
    renderStates: Map<String, MuscleRenderState>,
    bilateralBands: Map<String, BilateralExposureBands>,
    sideFilter: SideFilter,
    layerFilter: LayerFilter,
    isolateSelected: Boolean,
    selectedMuscleId: String?,
    cameraPreset: CameraPreset,
    presetTrigger: Int,
    onSelectMuscle: (String?) -> Unit,
    onRenderSourceChanged: (AnatomyRenderSource) -> Unit,
    modifier: Modifier = Modifier,
    onBindingReport: (SceneNodeBindingReport) -> Unit = {},
    on3dUnavailable: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val isInspection = LocalInspectionMode.current

    if (isInspection) {
        Box(modifier = modifier, contentAlignment = Alignment.Center) {
            Text(
                text = "3D Anatomy Preview",
                style = MaterialTheme.typography.titleMedium
            )
        }
        return
    }

    val isGlEs3Supported = remember(context) {
        runCatching {
            val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
            (activityManager?.deviceConfigurationInfo?.reqGlEsVersion ?: 0) >= 0x30000
        }.getOrDefault(true)
    }

    if (!isGlEs3Supported) {
        LaunchedEffect(Unit) {
            on3dUnavailable("OpenGL ES 3.0 is unavailable on this device; using 2D anatomy map.")
        }
        Box(modifier = modifier, contentAlignment = Alignment.Center) {
            Text(
                text = "3D rendering unavailable — switching to 2D view.",
                style = MaterialTheme.typography.bodyMedium
            )
        }
        return
    }

    val manifestResult = remember(context) {
        AnatomyManifestParser.loadFromAssets(context)
    }
    val manifest = manifestResult.getOrNull()
    if (manifest == null) {
        LaunchedEffect(Unit) {
            on3dUnavailable("Unable to load 3D anatomy manifest; using 2D anatomy map.")
        }
        return
    }

    val heatmapColors = KyneticTheme.extended.heatmap
    val selectionHighlight = MaterialTheme.colorScheme.primary
    val viewportBackground = MaterialTheme.colorScheme.background
    val isDark = KyneticTheme.extended.isDark

    val engine = rememberEngine()
    val modelLoader = rememberModelLoader(engine)
    val materialLoader = rememberMaterialLoader(engine)
    val environmentLoader = rememberEnvironmentLoader(engine)
    val environment = rememberEnvironment(environmentLoader = environmentLoader, isOpaque = true) {
        SceneView.createEnvironment(environmentLoader = environmentLoader, isOpaque = true).apply {
            val linearBg = viewportBackground.convert(ColorSpaces.LinearSrgb)
            skybox?.setColor(linearBg.red, linearBg.green, linearBg.blue, 1.0f)
        }
    }
    val mainLightNode = rememberMainLightNode(engine) {
        intensity = 110_000.0f
    }
    val cameraNode = rememberCameraNode(engine) {
        position = presetOrbitPosition(CameraPreset.FRONT)
        lookAt(TargetOrigin)
    }
    val cameraManipulator = remember {
        AnatomyCameraManipulator(
            initialOrbitPosition = presetOrbitPosition(CameraPreset.FRONT),
            initialTargetPosition = TargetOrigin
        )
    }
    val childNodes = rememberNodes()

    var sceneViewRef by remember { mutableStateOf<SceneView?>(null) }
    var isLoadingModel by remember { mutableStateOf(true) }
    var indexedNodes by remember { mutableStateOf<List<IndexedMuscleNode>>(emptyList()) }
    var indexedContextNodes by remember { mutableStateOf<List<IndexedContextNode>>(emptyList()) }
    var managedRootNodes by remember { mutableStateOf<List<Node>>(emptyList()) }
    var managedRenderables by remember { mutableStateOf<List<RenderableNode>>(emptyList()) }
    var managedModelNode by remember { mutableStateOf<ModelNode?>(null) }
    var managedMaterials by remember { mutableStateOf<List<MaterialInstance>>(emptyList()) }

    val currentManifest by rememberUpdatedState(manifest)
    val currentOnSelectMuscle by rememberUpdatedState(onSelectMuscle)

    // Dispose all child renderables and materials BEFORE rememberMaterialLoader / rememberEngine dispose
    DisposableEffect(engine, materialLoader) {
        onDispose {
            sceneViewRef?.let { sv ->
                sv.visibility = View.GONE
                runCatching { sv.childNodes = emptyList() }
            }
            childNodes.clear()
            disposeAnatomySceneResources(
                engine = engine,
                materialLoader = materialLoader,
                rootNodes = managedRootNodes,
                renderables = managedRenderables,
                modelNode = managedModelNode,
                materials = managedMaterials
            )
            indexedNodes = emptyList()
            indexedContextNodes = emptyList()
            managedRootNodes = emptyList()
            managedRenderables = emptyList()
            managedModelNode = null
            managedMaterials = emptyList()
            sceneViewRef = null
        }
    }

    LaunchedEffect(viewportBackground, environment) {
        val linearBg = viewportBackground.convert(ColorSpaces.LinearSrgb)
        environment.skybox?.setColor(linearBg.red, linearBg.green, linearBg.blue, 1.0f)
    }

    // Load sculpted GLB lazily if present; otherwise construct procedural 3D anatomy matching manifest
    LaunchedEffect(manifest) {
        isLoadingModel = true
        val hasGlbAsset = withContext(Dispatchers.IO) {
            AnatomyManifestParser.assetExists(context, manifest.assetFile)
        }

        val loadedGlbInstance = if (hasGlbAsset) {
            runCatching {
                modelLoader.loadModelInstance(manifest.assetFile)
            }.getOrNull()
        } else {
            null
        }

        sceneViewRef?.let { sv ->
            runCatching { sv.childNodes = emptyList() }
        }
        childNodes.clear()
        disposeAnatomySceneResources(
            engine = engine,
            materialLoader = materialLoader,
            rootNodes = managedRootNodes,
            renderables = managedRenderables,
            modelNode = managedModelNode,
            materials = managedMaterials
        )
        indexedNodes = emptyList()
        indexedContextNodes = emptyList()
        managedRootNodes = emptyList()
        managedRenderables = emptyList()
        managedModelNode = null
        managedMaterials = emptyList()

        val builtNodes = mutableListOf<IndexedMuscleNode>()
        val builtContextNodes = mutableListOf<IndexedContextNode>()
        val rootChildren = mutableListOf<Node>()
        val createdRenderables = mutableListOf<RenderableNode>()
        val createdMaterials = mutableListOf<MaterialInstance>()
        var createdModelNode: ModelNode? = null
        val availableNames = linkedSetOf<String>()

        if (loadedGlbInstance != null) {
            val modelNode = ModelNode(
                modelInstance = loadedGlbInstance,
                autoAnimate = false,
                scaleToUnits = 1.68f,
                centerOrigin = Position(0f, 0f, 0f)
            ).apply {
                // Disable whole-model AABB hit-testing so taps resolve directly to individual muscle nodes
                isTouchable = false
                isHittable = false
                collisionShape = null
            }
            createdModelNode = modelNode
            modelNode.renderableNodes.forEach { renderable ->
                val nodeName = renderable.name
                if (nodeName != null) {
                    availableNames += nodeName
                    val manifestNode = manifest.findNode(nodeName)
                    if (manifestNode != null) {
                        val opaque = materialLoader.createColorInstance(
                            color = heatmapColors.none,
                            metallic = 0.05f,
                            roughness = 0.55f
                        )
                        val transparent = materialLoader.createColorInstance(
                            color = heatmapColors.none.copy(alpha = 0.35f),
                            metallic = 0.05f,
                            roughness = 0.55f
                        )
                        createdMaterials += opaque
                        createdMaterials += transparent
                        renderable.setMaterialInstances(opaque)
                        renderable.updateCollisionShape()
                        renderable.isTouchable = true
                        renderable.isHittable = true
                        builtNodes += IndexedMuscleNode(
                            manifestNode = manifestNode,
                            renderableNode = renderable,
                            opaqueMaterial = opaque,
                            transparentMaterial = transparent
                        )
                    } else {
                        val contextMaterial = materialLoader.createColorInstance(
                            color = contextColorForNode(nodeName, isDark),
                            metallic = 0.0f,
                            roughness = if (nodeName == "context.tendons_fascia") 0.65f else 0.75f
                        )
                        createdMaterials += contextMaterial
                        renderable.setMaterialInstances(contextMaterial)
                        renderable.isTouchable = false
                        renderable.isHittable = false
                        renderable.collisionShape = null
                        renderable.isShadowCaster = false
                        builtContextNodes += IndexedContextNode(
                            nodeName = nodeName,
                            renderableNode = renderable,
                            material = contextMaterial
                        )
                    }
                }
            }
            rootChildren += modelNode
            onRenderSourceChanged(AnatomyRenderSource.SCULPTED_GLB)
        } else {
            val proceduralResult = buildProceduralAnatomyScene(
                engine = engine,
                materialLoader = materialLoader,
                manifest = manifest,
                neutralColor = heatmapColors.none,
                mannequinColor = if (isDark) Color(0xFF1A1E24) else Color(0xFFB8C0CC)
            )
            rootChildren += proceduralResult.rootNodes
            createdRenderables += proceduralResult.allRenderables
            createdMaterials += proceduralResult.allMaterials
            builtNodes += proceduralResult.indexedNodes
            availableNames += proceduralResult.indexedNodes.map { it.manifestNode.nodeId }
            onRenderSourceChanged(AnatomyRenderSource.PROCEDURAL_3D)
        }

        managedRootNodes = rootChildren
        managedRenderables = createdRenderables
        managedModelNode = createdModelNode
        managedMaterials = createdMaterials
        childNodes.addAll(rootChildren)
        indexedNodes = builtNodes
        indexedContextNodes = builtContextNodes
        onBindingReport(
            AnatomyManifestParser.bindAvailableSceneNodes(
                manifest = manifest,
                availableSceneNodeNames = availableNames
            )
        )
        isLoadingModel = false
    }

    // Apply camera presets ONLY when user explicitly triggers a preset (never on date-range change)
    LaunchedEffect(presetTrigger) {
        if (presetTrigger > 0) {
            val pos = presetOrbitPosition(cameraPreset)
            cameraManipulator.jumpTo(pos, TargetOrigin)
            cameraNode.transform = cameraManipulator.getTransform()
        }
    }

    // Update material colors & visibility in-place when exposure/filter/selection state changes
    LaunchedEffect(
        indexedNodes,
        indexedContextNodes,
        renderStates,
        bilateralBands,
        sideFilter,
        layerFilter,
        isolateSelected,
        selectedMuscleId,
        heatmapColors,
        selectionHighlight,
        isDark
    ) {
        indexedContextNodes.forEach { ctx ->
            ctx.material.setColor(contextColorForNode(ctx.nodeName, isDark))
        }
        if (indexedNodes.isEmpty()) return@LaunchedEffect
        indexedNodes.forEach { entry ->
            val appearance = AnatomyVisualStyleResolver.resolveNodeAppearance(
                node = entry.manifestNode,
                renderStates = renderStates,
                bilateralBands = bilateralBands,
                sideFilter = sideFilter,
                layerFilter = layerFilter,
                isolateSelected = isolateSelected,
                selectedMuscleId = selectedMuscleId,
                heatmapColors = heatmapColors,
                selectionHighlightColor = selectionHighlight,
                isDark = isDark
            )
            entry.renderableNode.isVisible = appearance.isVisible
            entry.renderableNode.isTouchable = appearance.isInteractive
            entry.renderableNode.isHittable = appearance.isInteractive
            if (appearance.isVisible) {
                if (appearance.alpha >= 0.99f) {
                    entry.opaqueMaterial.setColor(appearance.color.copy(alpha = 1.0f))
                    entry.renderableNode.setMaterialInstances(entry.opaqueMaterial)
                } else {
                    entry.transparentMaterial.setColor(
                        appearance.color.copy(alpha = appearance.alpha.coerceIn(0.08f, 0.95f))
                    )
                    entry.renderableNode.setMaterialInstances(entry.transparentMaterial)
                }
            }
        }
    }

    val gestureListener = rememberOnGestureListener(
        onSingleTapConfirmed = { _, touchedNode ->
            val resolvedMuscleId = resolveMuscleIdFromNodeHierarchy(
                node = touchedNode,
                manifest = currentManifest
            )
            currentOnSelectMuscle(resolvedMuscleId)
        }
    )

    Box(modifier = modifier) {
        Scene(
            modifier = Modifier.fillMaxSize(),
            engine = engine,
            modelLoader = modelLoader,
            materialLoader = materialLoader,
            environmentLoader = environmentLoader,
            isOpaque = true,
            environment = environment,
            mainLightNode = mainLightNode,
            cameraNode = cameraNode,
            childNodes = childNodes,
            cameraManipulator = cameraManipulator,
            onGestureListener = gestureListener,
            onTouchEvent = { event, _ ->
                when (event.actionMasked) {
                    MotionEvent.ACTION_DOWN -> sceneViewRef?.parent?.requestDisallowInterceptTouchEvent(true)
                    MotionEvent.ACTION_UP,
                    MotionEvent.ACTION_CANCEL -> sceneViewRef?.parent?.requestDisallowInterceptTouchEvent(false)
                }
                false
            },
            onViewCreated = {
                sceneViewRef = this
            }
        )

        if (isLoadingModel) {
            Surface(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(16.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
                shape = MaterialTheme.shapes.medium
            ) {
                Box(modifier = Modifier.padding(16.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
        }
    }
}

private fun resolveMuscleIdFromNodeHierarchy(
    node: Node?,
    manifest: AnatomyManifest
): String? {
    var cursor = node
    while (cursor != null) {
        val nodeName = cursor.name
        if (nodeName != null) {
            val match = manifest.muscleIdForNode(nodeName)
            if (match != null) return match
        }
        cursor = cursor.parent
    }
    return null
}

private data class ProceduralBuildOutput(
    val rootNodes: List<Node>,
    val allRenderables: List<RenderableNode>,
    val indexedNodes: List<IndexedMuscleNode>,
    val allMaterials: List<MaterialInstance>
)

private fun disposeAnatomySceneResources(
    engine: Engine,
    materialLoader: MaterialLoader,
    rootNodes: List<Node>,
    renderables: List<RenderableNode>,
    modelNode: ModelNode?,
    materials: List<MaterialInstance>
) {
    val modelRenderables = modelNode?.renderableNodes.orEmpty()
    (renderables + modelRenderables).distinct().forEach { renderable ->
        runCatching { renderable.parent = null }
        engine.safeDestroyRenderable(renderable.entity)
        if (renderable is GeometryNode) {
            engine.safeDestroyGeometry(renderable.geometry)
        }
        runCatching { renderable.destroy() }
    }
    modelNode?.let { node ->
        runCatching { node.parent = null }
        runCatching { node.destroy() }
    }
    rootNodes.forEach { root ->
        runCatching { root.parent = null }
        runCatching { root.destroy() }
    }
    materials.distinct().forEach { instance ->
        runCatching { materialLoader.destroyMaterialInstance(instance) }
    }
}

private fun buildProceduralAnatomyScene(
    engine: Engine,
    materialLoader: MaterialLoader,
    manifest: AnatomyManifest,
    neutralColor: Color,
    mannequinColor: Color
): ProceduralBuildOutput {
    val rootNode = Node(engine).apply {
        name = "procedural_anatomy_root"
        isTouchable = false
    }
    val indexed = mutableListOf<IndexedMuscleNode>()
    val allRenderables = mutableListOf<RenderableNode>()
    val allMaterials = mutableListOf<MaterialInstance>()

    val mannequinMaterial = materialLoader.createColorInstance(
        color = mannequinColor,
        metallic = 0.0f,
        roughness = 0.8f
    )
    allMaterials += mannequinMaterial

    ProceduralAnatomySpec.mannequinCoreParts.forEach { part ->
        val partNode: RenderableNode = when (part.shape) {
            ProceduralShapeKind.ELLIPSOID -> SphereNode(
                engine = engine,
                radius = 1.0f,
                stacks = 12,
                slices = 16,
                materialInstance = mannequinMaterial
            )
            ProceduralShapeKind.CAPSULE_CYLINDER -> CylinderNode(
                engine = engine,
                radius = 1.0f,
                height = 1.0f,
                sideCount = 14,
                materialInstance = mannequinMaterial
            )
        }.apply {
            name = "mannequin.${part.id}"
            position = Position(part.centerX, part.centerY, part.centerZ)
            scale = Scale(part.scaleX, part.scaleY, part.scaleZ)
            rotation = Rotation(0f, 0f, part.rotZDeg)
            isTouchable = false
            isHittable = false
            collisionShape = null
            parent = rootNode
        }
        partNode.isShadowCaster = false
        allRenderables += partNode
    }

    manifest.nodes.forEach { manifestNode ->
        val spec = ProceduralAnatomySpec.resolveNodeSpec(manifestNode) ?: return@forEach
        val opaque = materialLoader.createColorInstance(
            color = neutralColor,
            metallic = 0.05f,
            roughness = 0.45f
        )
        val transparent = materialLoader.createColorInstance(
            color = neutralColor.copy(alpha = 0.30f),
            metallic = 0.05f,
            roughness = 0.45f
        )
        allMaterials += opaque
        allMaterials += transparent

        val muscleNode: RenderableNode = when (spec.shape) {
            ProceduralShapeKind.ELLIPSOID -> SphereNode(
                engine = engine,
                radius = 1.0f,
                stacks = 12,
                slices = 16,
                materialInstance = opaque
            )
            ProceduralShapeKind.CAPSULE_CYLINDER -> CylinderNode(
                engine = engine,
                radius = 1.0f,
                height = 1.0f,
                sideCount = 14,
                materialInstance = opaque
            )
        }.apply {
            name = spec.nodeId
            position = Position(spec.x, spec.y, spec.z)
            scale = Scale(spec.scaleX, spec.scaleY, spec.scaleZ)
            rotation = Rotation(spec.rotXDeg, spec.rotYDeg, spec.rotZDeg)
            isTouchable = true
            isHittable = true
            parent = rootNode
        }
        allRenderables += muscleNode

        indexed += IndexedMuscleNode(
            manifestNode = manifestNode,
            renderableNode = muscleNode,
            opaqueMaterial = opaque,
            transparentMaterial = transparent
        )
    }

    return ProceduralBuildOutput(
        rootNodes = listOf(rootNode),
        allRenderables = allRenderables,
        indexedNodes = indexed,
        allMaterials = allMaterials
    )
}
