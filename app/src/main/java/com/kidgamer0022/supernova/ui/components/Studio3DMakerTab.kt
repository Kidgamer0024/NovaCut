package com.kidgamer0022.supernova.ui.components

import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.MovieCreation
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.ViewInAr
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kidgamer0022.supernova.data.DeviceMediaScanner
import com.kidgamer0022.supernova.data.Saved3DCreation
import com.kidgamer0022.supernova.data.Studio3DObjectStore
import com.kidgamer0022.supernova.data.local.ProjectEntity
import com.kidgamer0022.supernova.engine.Mesh3DParser
import com.kidgamer0022.supernova.engine.Mesh3DRenderer.drawBlenderViewportEnvironment
import com.kidgamer0022.supernova.engine.Mesh3DRenderer.drawModel3D
import com.kidgamer0022.supernova.model.ClipItem
import com.kidgamer0022.supernova.model.ClipType
import com.kidgamer0022.supernova.model.Keyframe3DEntry
import com.kidgamer0022.supernova.model.Library3DModel
import com.kidgamer0022.supernova.model.Model3DConfig
import com.kidgamer0022.supernova.model.Model3DSource
import com.kidgamer0022.supernova.model.Primitive3DShape
import com.kidgamer0022.supernova.model.Studio3DAnimationEvaluator
import com.kidgamer0022.supernova.model.Studio3DSceneObject
import com.kidgamer0022.supernova.ui.theme.studioPalette
import com.kidgamer0022.supernova.ui.theme.studioStrings
import com.kidgamer0022.supernova.ui.theme.studioUiConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import java.util.UUID

internal enum class ViewportDragMode3D(val label: String) {
    ORBIT("Orbit"),
    MOVE("Move"),
    SCALE("Scale"),
    ROLL_Z("Roll/Z")
}

private val MULTI_OBJECT_DEFAULT_COLORS = listOf(
    0xFF00E5FFL,
    0xFF10E878L,
    0xFFD580FFL,
    0xFFFFB020L,
    0xFFFF4D6DL,
    0xFF38BDF8L
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun Studio3DMakerTab(
    savedProjects: List<ProjectEntity>,
    contentPadding: PaddingValues,
    onCreateProjectWith3D: (title: String, clip: ClipItem) -> Unit,
    onAdd3DToExistingProject: (projectId: String, clip: ClipItem) -> Unit,
    buildAnimatedClip: ((title: String, config: Model3DConfig, durationMs: Long, keyframes: List<Keyframe3DEntry>) -> ClipItem)? = null,
    onCreateProjectWith3DScene: ((title: String, clips: List<ClipItem>) -> Unit)? = null,
    onAdd3DSceneToExistingProject: ((projectId: String, clips: List<ClipItem>) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val palette = studioPalette()
    val uiConfig = studioUiConfig()
    val strings = studioStrings()

    LaunchedEffect(context) {
        Studio3DObjectStore.initialize(context)
    }
    val savedCreations by Studio3DObjectStore.creations.collectAsStateWithLifecycle()

    // Multi-Object 3D Scene state
    var sceneObjects by remember {
        mutableStateOf(
            listOf(
                Studio3DSceneObject(
                    id = "obj_primary",
                    name = "3D Cube",
                    config = Model3DConfig(
                        rotationX = 20f,
                        rotationY = -30f,
                        extrusionDepth = 0.42f,
                        modelScale = 1.05f,
                        metallic = 0.42f
                    )
                )
            )
        )
    }
    var activeObjectId by remember { mutableStateOf("obj_primary") }
    val activeObject = remember(sceneObjects, activeObjectId) {
        sceneObjects.find { it.id == activeObjectId } ?: sceneObjects.first()
    }
    val config = activeObject.config
    val keyframes = activeObject.keyframes

    fun updateActiveObject(transform: (Studio3DSceneObject) -> Studio3DSceneObject) {
        sceneObjects = sceneObjects.map { obj ->
            if (obj.id == activeObject.id) transform(obj) else obj
        }
    }

    fun updateActiveConfig(transform: (Model3DConfig) -> Model3DConfig) {
        updateActiveObject { obj -> obj.copy(config = transform(obj.config)) }
    }

    var activeToolboxTab by remember { mutableStateOf(Studio3DToolTab.OBJECTS) }
    var dragMode by remember { mutableStateOf(ViewportDragMode3D.ORBIT) }
    var autoSpin by remember { mutableStateOf(false) }

    // Blender-style Animator & Keyframe Sequencer state
    var durationMs by remember { mutableLongStateOf(5000L) }
    var playheadMs by remember { mutableLongStateOf(0L) }
    var isPlayingAnim by remember { mutableStateOf(false) }
    var selectedEasing by remember { mutableStateOf("Ease In-Out") }

    var importError by remember { mutableStateOf<String?>(null) }
    var isImporting by remember { mutableStateOf(false) }
    var statusBanner by remember { mutableStateOf<String?>(null) }
    var showProjectPickerForInsert by remember { mutableStateOf(false) }
    var showAddObjectDialog by remember { mutableStateOf(false) }

    LaunchedEffect(autoSpin) {
        if (autoSpin) isPlayingAnim = false
        while (autoSpin && isActive) {
            updateActiveConfig { cfg ->
                val nextYaw = cfg.rotationY + 2.2f
                cfg.copy(rotationY = if (nextYaw > 360f) nextYaw - 720f else nextYaw)
            }
            delay(32L)
        }
    }

    LaunchedEffect(isPlayingAnim, durationMs) {
        if (isPlayingAnim) autoSpin = false
        var lastTickNs = System.nanoTime()
        while (isPlayingAnim && isActive) {
            delay(32L)
            val nowNs = System.nanoTime()
            val dtMs = ((nowNs - lastTickNs) / 1_000_000L).coerceIn(16L, 100L)
            lastTickNs = nowNs
            val next = playheadMs + dtMs
            playheadMs = if (next > durationMs) 0L else next
        }
    }

    val modelFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            isImporting = true
            importError = null
            scope.launch {
                val (resolvedName, durableUriStr) = withContext(Dispatchers.IO) {
                    var name: String? = null
                    context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                        if (c.moveToFirst()) name = c.getString(0)
                    }
                    val finalName = name ?: uri.lastPathSegment ?: "model.obj"
                    val durableUri = DeviceMediaScanner.materializeUriToAppStorage(context, uri, categoryHint = "models")
                    finalName to durableUri.toString()
                }
                val result = withContext(Dispatchers.IO) {
                    Mesh3DParser.loadFromUri(context, durableUriStr, resolvedName)
                }
                isImporting = false
                result.onSuccess {
                    val cleanName = resolvedName.substringBeforeLast('.').ifBlank { "Imported 3D" }
                    updateActiveObject { obj ->
                        obj.copy(
                            name = cleanName,
                            config = obj.config.copy(
                                source = Model3DSource.IMPORTED_FILE,
                                importedUri = durableUriStr,
                                importedFileName = resolvedName
                            )
                        )
                    }
                    importError = null
                }.onFailure { err ->
                    importError = err.localizedMessage ?: "Unsupported 3D file (.obj, .gltf, .glb)"
                }
            }
        }
    }

    val imagePlaneLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val durable = withContext(Dispatchers.IO) {
                    DeviceMediaScanner.materializeUriToAppStorage(context, uri, categoryHint = "images")
                }
                updateActiveConfig { it.copy(imageUri = durable.toString()) }
            }
        }
    }

    val uniqueImageUris = remember(sceneObjects) {
        sceneObjects.mapNotNull { it.config.imageUri }.distinct()
    }
    val textureCache by produceState<Map<String, ImageBitmap>>(initialValue = emptyMap(), key1 = uniqueImageUris) {
        val loaded = HashMap<String, ImageBitmap>()
        for (uri in uniqueImageUris) {
            DeviceMediaScanner.loadFullImageBitmap(context, uri, isVideoHint = false)?.let { bmp ->
                loaded[uri] = bmp
            }
        }
        value = loaded
    }

    val evaluatedActiveConfig = remember(config, keyframes, playheadMs, isPlayingAnim) {
        if (keyframes.isEmpty()) config
        else Studio3DAnimationEvaluator.evaluateAt(config, keyframes, playheadMs)
    }

    val activeMesh = remember(
        config.source, config.primitiveShape, config.libraryModel,
        config.extrudedText, config.fontChoice, config.importedUri, config.importedFileName,
        config.imageUri, config.extrusionDepth
    ) {
        Mesh3DParser.getOrBuildMesh(context, config, config.extrusionDepth)
    }

    val renderedSceneObjects = remember(sceneObjects, playheadMs) {
        sceneObjects
            .filter { it.isVisible }
            .map { obj ->
                val evalCfg = if (obj.keyframes.isEmpty()) obj.config
                else Studio3DAnimationEvaluator.evaluateAt(obj.config, obj.keyframes, playheadMs)
                val objMesh = Mesh3DParser.getOrBuildMesh(context, evalCfg, evalCfg.extrusionDepth)
                Triple(obj, evalCfg, objMesh)
            }
            .sortedByDescending { it.second.depthZ }
    }

    fun buildClipForObject(obj: Studio3DSceneObject): ClipItem {
        val c = obj.config
        val cleanTitle = obj.name.trim().ifEmpty { Studio3DObjectStore.defaultNameFor(c) }
        return buildAnimatedClip?.invoke(cleanTitle, c, durationMs, obj.keyframes)
            ?: ClipItem(
                title = cleanTitle,
                type = ClipType.MODEL_3D,
                mediaUri = c.imageUri ?: c.importedUri,
                colorHex = c.materialColorHex,
                startTimeMs = 0L,
                durationMs = durationMs,
                model3dConfig = c
            )
    }

    fun buildSceneClips(): List<ClipItem> {
        val visible = sceneObjects.filter { it.isVisible }.ifEmpty { listOf(activeObject) }
        return visible.map { buildClipForObject(it) }
    }

    fun saveSceneToShelf() {
        val saved = Studio3DObjectStore.saveCreation(
            context = context,
            name = if (sceneObjects.size > 1) "${activeObject.name} Scene (${sceneObjects.size})" else activeObject.name,
            config = config,
            durationMs = durationMs,
            keyframes = keyframes,
            sceneObjects = sceneObjects
        )
        statusBanner = "Saved \"${saved.name}\" (${sceneObjects.size} obj, ${saved.keyframes.size} KF)"
    }

    fun launchProjectFromScene() {
        val clips = buildSceneClips()
        if (clips.size > 1 && onCreateProjectWith3DScene != null) {
            onCreateProjectWith3DScene("${activeObject.name} 3D Scene", clips)
        } else {
            val clip = clips.first()
            onCreateProjectWith3D("${clip.title} Edit", clip)
        }
    }

    fun insertSceneIntoProject() {
        if (savedProjects.size == 1) {
            val clips = buildSceneClips()
            if (clips.size > 1 && onAdd3DSceneToExistingProject != null) {
                onAdd3DSceneToExistingProject(savedProjects.first().id, clips)
            } else {
                onAdd3DToExistingProject(savedProjects.first().id, clips.first())
            }
        } else if (savedProjects.isNotEmpty()) {
            showProjectPickerForInsert = true
        }
    }

    fun resetActiveTransform() {
        autoSpin = false
        isPlayingAnim = false
        updateActiveConfig { cur ->
            cur.copy(
                posX = 0f,
                posY = 0f,
                depthZ = 0f,
                rotationX = 20f,
                rotationY = -30f,
                rotationZ = 0f,
                modelScale = 1.05f,
                scaleX = 1.0f,
                scaleY = 1.0f,
                scaleZ = 1.0f
            )
        }
    }

    fun applyCreation(entry: Saved3DCreation) {
        isPlayingAnim = false
        autoSpin = false
        playheadMs = 0L
        durationMs = entry.durationMs.coerceIn(1000L, 60_000L)
        if (entry.sceneObjects.isNotEmpty()) {
            sceneObjects = entry.sceneObjects
            activeObjectId = entry.sceneObjects.first().id
        } else {
            val singleId = "obj_${entry.id.take(8)}"
            sceneObjects = listOf(
                Studio3DSceneObject(
                    id = singleId,
                    name = entry.name,
                    config = entry.config,
                    keyframes = entry.keyframes.sortedBy { it.timeMs },
                    isVisible = true
                )
            )
            activeObjectId = singleId
        }
        statusBanner = "Loaded \"${entry.name}\""
    }

    fun jumpToKeyframe(kf: Keyframe3DEntry) {
        isPlayingAnim = false
        autoSpin = false
        playheadMs = kf.timeMs.coerceIn(0L, durationMs)
        updateActiveConfig { c ->
            c.copy(
                posX = kf.posX,
                posY = kf.posY,
                depthZ = kf.depthZ,
                rotationX = kf.rotationX,
                rotationY = kf.rotationY,
                rotationZ = kf.rotationZ,
                modelScale = kf.modelScale,
                scaleX = kf.scaleX,
                scaleY = kf.scaleY,
                scaleZ = kf.scaleZ
            )
        }
        selectedEasing = kf.easingLabel
    }

    fun addNewObjectToScene(
        source: Model3DSource,
        primitive: Primitive3DShape = Primitive3DShape.CUBE,
        libraryModel: Library3DModel = Library3DModel.ROCKET,
        text: String = "3D TEXT"
    ) {
        val index = sceneObjects.size
        val offsetPattern = listOf(-0.85f, 0.85f, -1.45f, 1.45f, 0f)
        val xOff = offsetPattern[index % offsetPattern.size]
        val yOff = if (index >= 4) 0.45f else 0f
        val color = MULTI_OBJECT_DEFAULT_COLORS[index % MULTI_OBJECT_DEFAULT_COLORS.size]
        val newCfg = Model3DConfig(
            source = source,
            primitiveShape = primitive,
            libraryModel = libraryModel,
            extrudedText = text,
            posX = xOff,
            posY = yOff,
            rotationX = 18f,
            rotationY = -28f,
            extrusionDepth = 0.42f,
            modelScale = 0.95f,
            materialColorHex = color
        )
        val newObj = Studio3DSceneObject(
            id = "obj_${UUID.randomUUID().toString().take(8)}",
            name = Studio3DObjectStore.defaultNameFor(newCfg),
            config = newCfg
        )
        sceneObjects = sceneObjects + newObj
        activeObjectId = newObj.id
        statusBanner = "Added \"${newObj.name}\" (${sceneObjects.size} objects)"
    }

    // Landscape Dual-Pane 3D Workstation: Side Toolbox (Left) + Full-Height Viewport (Right)
    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
            .padding(
                start = 8.dp,
                end = 8.dp,
                top = contentPadding.calculateTopPadding() + 4.dp,
                bottom = contentPadding.calculateBottomPadding() + 4.dp
            )
            .testTag("studio_3d_tab_root")
    ) {
        val toolboxWidth = (maxWidth * 0.43f).coerceIn(215.dp, 390.dp)

        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // 1. SIDE TOOLBOX (Left Rail + Active Tool Inspector Pane)
            Studio3DSideToolbox(
                activeTab = activeToolboxTab,
                onSelectTab = { activeToolboxTab = it },
                sceneObjects = sceneObjects,
                activeObject = activeObject,
                onSelectObject = { activeObjectId = it },
                onToggleObjectVisibility = { id ->
                    sceneObjects = sceneObjects.map {
                        if (it.id == id) it.copy(isVisible = !it.isVisible) else it
                    }
                },
                onDuplicateObject = { sceneObj ->
                    val dup = sceneObj.copy(
                        id = "obj_${UUID.randomUUID().toString().take(8)}",
                        name = "${sceneObj.name} Copy",
                        config = sceneObj.config.copy(posX = (sceneObj.config.posX + 0.65f).coerceIn(-6f, 6f))
                    )
                    sceneObjects = sceneObjects + dup
                    activeObjectId = dup.id
                    statusBanner = "Duplicated \"${sceneObj.name}\""
                },
                onRemoveObject = { id ->
                    if (sceneObjects.size > 1) {
                        val remaining = sceneObjects.filterNot { it.id == id }
                        sceneObjects = remaining
                        if (activeObjectId == id) activeObjectId = remaining.first().id
                    }
                },
                onRenameActiveObject = { nextName -> updateActiveObject { it.copy(name = nextName) } },
                onOpenAddObjectDialog = { showAddObjectDialog = true },
                onSelectSource = { src ->
                    val nextCfg = config.copy(source = src)
                    updateActiveObject { obj ->
                        obj.copy(
                            name = Studio3DObjectStore.defaultNameFor(nextCfg),
                            config = nextCfg
                        )
                    }
                },
                onSelectPrimitive = { prim ->
                    updateActiveObject { obj ->
                        obj.copy(
                            name = "3D ${prim.label}",
                            config = obj.config.copy(primitiveShape = prim)
                        )
                    }
                },
                onSelectLibraryModel = { libModel ->
                    updateActiveObject { obj ->
                        obj.copy(
                            name = "3D ${libModel.displayName}",
                            config = obj.config.copy(libraryModel = libModel)
                        )
                    }
                },
                onExtrudedTextChange = { txt ->
                    updateActiveObject { obj ->
                        obj.copy(
                            name = if (txt.isNotBlank()) "3D ${txt.trim().take(18)}" else obj.name,
                            config = obj.config.copy(extrudedText = txt)
                        )
                    }
                },
                onUpdateActiveConfig = ::updateActiveConfig,
                onResetTransform = ::resetActiveTransform,
                dragMode = dragMode,
                onSelectDragMode = { dragMode = it },
                isImporting = isImporting,
                importError = importError,
                onImportModelFile = { modelFileLauncher.launch(arrayOf("*/*")) },
                onPickImageTexture = {
                    imagePlaneLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                durationMs = durationMs,
                onChangeDuration = { dur ->
                    durationMs = dur
                    playheadMs = playheadMs.coerceAtMost(dur)
                },
                playheadMs = playheadMs,
                onChangePlayhead = { ms ->
                    isPlayingAnim = false
                    playheadMs = ms.coerceIn(0L, durationMs)
                },
                isPlayingAnim = isPlayingAnim,
                onTogglePlayAnim = { isPlayingAnim = !isPlayingAnim },
                selectedEasing = selectedEasing,
                onSelectEasing = { selectedEasing = it },
                onAddOrUpdateKeyframe = { nearbyKf ->
                    isPlayingAnim = false
                    val snappedTime = nearbyKf?.timeMs ?: playheadMs
                    val entry = Keyframe3DEntry(
                        timeMs = snappedTime,
                        posX = config.posX,
                        posY = config.posY,
                        depthZ = config.depthZ,
                        rotationX = config.rotationX,
                        rotationY = config.rotationY,
                        rotationZ = config.rotationZ,
                        modelScale = config.modelScale,
                        scaleX = config.scaleX,
                        scaleY = config.scaleY,
                        scaleZ = config.scaleZ,
                        easingLabel = selectedEasing
                    )
                    val nextKfs = (keyframes.filterNot { it.timeMs == snappedTime } + entry).sortedBy { it.timeMs }
                    updateActiveObject { it.copy(keyframes = nextKfs) }
                    statusBanner = "Keyframe at ${String.format(Locale.US, "%.2fs", snappedTime / 1000f)}"
                },
                onRemoveKeyframe = { target ->
                    updateActiveObject { obj ->
                        obj.copy(keyframes = obj.keyframes.filterNot { it.timeMs == target.timeMs })
                    }
                    statusBanner = "Removed KF at ${String.format(Locale.US, "%.2fs", target.timeMs / 1000f)}"
                },
                onJumpToKeyframe = ::jumpToKeyframe,
                savedCreations = savedCreations,
                onLoadCreation = ::applyCreation,
                onDeleteCreation = { id -> Studio3DObjectStore.deleteCreation(context, id) },
                savedProjects = savedProjects,
                onSaveCreation = ::saveSceneToShelf,
                onCreateProjectWithScene = ::launchProjectFromScene,
                onInsertIntoProject = ::insertSceneIntoProject,
                modifier = Modifier
                    .width(toolboxWidth)
                    .fillMaxHeight()
            )

            // 2. RIGHT VIEWPORT WORKSPACE (Compact Top Bar + Full-Height Interactive 3D Viewport)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // Compact Top Action Strip
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.ViewInAr,
                            contentDescription = null,
                            tint = palette.accentPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "3D Studio",
                            color = palette.textPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = palette.surfaceVariant,
                            border = BorderStroke(1.dp, palette.border)
                        ) {
                            Text(
                                text = "${activeMesh.vertices.size}v • ${activeMesh.faces.size}f",
                                color = palette.accentPrimary,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                        if (statusBanner != null) {
                            Text(
                                text = statusBanner!!,
                                color = palette.success,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            color = palette.surfaceVariant,
                            shape = uiConfig.chipShape,
                            border = BorderStroke(1.dp, palette.border),
                            modifier = Modifier
                                .heightIn(min = 36.dp)
                                .minimumInteractiveComponentSize()
                                .clip(uiConfig.chipShape)
                                .clickable { showAddObjectDialog = true }
                                .testTag("studio3d_header_add_object_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(Icons.Default.Add, contentDescription = "Add 3D Object", tint = palette.accentPrimary, modifier = Modifier.size(14.dp))
                                Text("Add", color = palette.textPrimary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        OutlinedButton(
                            onClick = ::saveSceneToShelf,
                            border = BorderStroke(1.dp, palette.accentPrimary),
                            shape = uiConfig.chipShape,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier
                                .height(36.dp)
                                .minimumInteractiveComponentSize()
                                .testTag("studio3d_save_button")
                        ) {
                            Icon(Icons.Default.BookmarkAdd, contentDescription = null, tint = palette.accentPrimary, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(strings.save, color = palette.accentPrimary, fontWeight = FontWeight.Bold, fontSize = 10.sp)
                        }

                        Button(
                            onClick = ::launchProjectFromScene,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.accentPrimary,
                                contentColor = palette.onAccentPrimary
                            ),
                            shape = uiConfig.chipShape,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier
                                .height(36.dp)
                                .minimumInteractiveComponentSize()
                                .testTag("studio3d_create_project_button")
                        ) {
                            Icon(Icons.Default.MovieCreation, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (sceneObjects.count { it.isVisible } > 1) "Video (${sceneObjects.count { it.isVisible }})" else "New Video",
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp,
                                maxLines = 1
                            )
                        }
                    }
                }

                // Full-Height Interactive Blender-style Multi-Object 3D Viewport
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .clip(uiConfig.cardShape)
                        .background(palette.surface)
                        .border(uiConfig.uiStyle.borderWidthDp.dp, palette.border, uiConfig.cardShape)
                        .pointerInput(activeObject.id, dragMode) {
                            detectDragGestures { change, dragAmount ->
                                change.consume()
                                autoSpin = false
                                isPlayingAnim = false
                                updateActiveConfig { cur ->
                                    when (dragMode) {
                                        ViewportDragMode3D.ORBIT -> {
                                            val nextYaw = ((cur.rotationY + dragAmount.x * 0.55f + 360f) % 720f) - 360f
                                            val nextPitch = ((cur.rotationX - dragAmount.y * 0.55f + 360f) % 720f) - 360f
                                            cur.copy(rotationY = nextYaw, rotationX = nextPitch)
                                        }
                                        ViewportDragMode3D.MOVE -> {
                                            val nx = (cur.posX + dragAmount.x * 0.008f).coerceIn(-6.0f, 6.0f)
                                            val ny = (cur.posY - dragAmount.y * 0.008f).coerceIn(-6.0f, 6.0f)
                                            cur.copy(posX = nx, posY = ny)
                                        }
                                        ViewportDragMode3D.SCALE -> {
                                            val deltaScale = (dragAmount.x - dragAmount.y) * 0.005f
                                            cur.copy(modelScale = (cur.modelScale + deltaScale).coerceIn(0.1f, 6.0f))
                                        }
                                        ViewportDragMode3D.ROLL_Z -> {
                                            val nextRoll = ((cur.rotationZ + dragAmount.x * 0.55f + 360f) % 720f) - 360f
                                            val nextZ = (cur.depthZ + dragAmount.y * 0.01f).coerceIn(-2.2f, 5.0f)
                                            cur.copy(rotationZ = nextRoll, depthZ = nextZ)
                                        }
                                    }
                                }
                            }
                        }
                        .testTag("studio3d_viewport")
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawBlenderViewportEnvironment(
                            viewportSize = size.minDimension * 1.15f,
                            cameraPitchDeg = evaluatedActiveConfig.rotationX,
                            cameraYawDeg = evaluatedActiveConfig.rotationY,
                            fovDegrees = evaluatedActiveConfig.fovDegrees
                        )
                        translate(left = size.width / 2f, top = size.height / 2f) {
                            renderedSceneObjects.forEach { (_, evalCfg, objMesh) ->
                                drawModel3D(
                                    mesh = objMesh,
                                    config = evalCfg,
                                    viewportSize = size.minDimension * 1.15f,
                                    planeImageBitmap = evalCfg.imageUri?.let { textureCache[it] }
                                )
                            }
                        }
                    }

                    // Viewport overlay top-right pills (Play KF + Spin + Reset)
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (keyframes.isNotEmpty()) {
                            Surface(
                                color = palette.darkBg.copy(alpha = 0.85f),
                                shape = uiConfig.chipShape,
                                border = BorderStroke(1.dp, if (isPlayingAnim) palette.accentSecondary else palette.border),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(uiConfig.chipShape)
                                    .clickable { isPlayingAnim = !isPlayingAnim }
                                    .testTag("studio3d_viewport_play_kf")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isPlayingAnim) Icons.Default.Pause else Icons.Default.PlayArrow,
                                        contentDescription = "Play animation",
                                        tint = palette.accentSecondary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = if (isPlayingAnim) "Pause" else "Play",
                                        color = palette.accentSecondary,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        Surface(
                            color = palette.darkBg.copy(alpha = 0.85f),
                            shape = uiConfig.chipShape,
                            border = BorderStroke(1.dp, if (autoSpin) palette.accentPrimary else palette.border),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(uiConfig.chipShape)
                                .clickable { autoSpin = !autoSpin }
                                .testTag("studio3d_turntable_toggle")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = if (autoSpin) Icons.Default.Pause else Icons.Default.PlayArrow,
                                    contentDescription = if (autoSpin) "Pause spin" else "Auto spin",
                                    tint = if (autoSpin) palette.accentPrimary else palette.textSecondary,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "Spin",
                                    color = if (autoSpin) palette.accentPrimary else palette.textSecondary,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        Surface(
                            color = palette.darkBg.copy(alpha = 0.85f),
                            shape = uiConfig.chipShape,
                            border = BorderStroke(1.dp, palette.border),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(uiConfig.chipShape)
                                .clickable { resetActiveTransform() }
                                .testTag("studio3d_reset_camera_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Refresh,
                                    contentDescription = "Reset 3D view",
                                    tint = palette.textSecondary,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text("Reset", color = palette.textSecondary, fontSize = 10.sp)
                            }
                        }
                    }

                    // Viewport Drag Gizmo Mode Pills (Bottom-Right)
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(6.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        ViewportDragMode3D.entries.forEach { mode ->
                            val active = dragMode == mode
                            Surface(
                                color = if (active) palette.accentPrimary else palette.darkBg.copy(alpha = 0.86f),
                                shape = RoundedCornerShape(7.dp),
                                border = BorderStroke(1.dp, if (active) palette.accentPrimary else palette.border),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(7.dp))
                                    .clickable { dragMode = mode }
                                    .testTag("studio3d_drag_${mode.name.lowercase()}")
                            ) {
                                Text(
                                    text = mode.label,
                                    color = if (active) palette.onAccentPrimary else palette.textSecondary,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }

                    if (keyframes.isNotEmpty()) {
                        Surface(
                            color = palette.darkBg.copy(alpha = 0.86f),
                            shape = uiConfig.chipShape,
                            border = BorderStroke(1.dp, palette.accentSecondary.copy(alpha = 0.65f)),
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(start = 52.dp, top = 8.dp)
                        ) {
                            Text(
                                text = "KF ${keyframes.size} • ${String.format(Locale.US, "%.1fs", playheadMs / 1000f)}",
                                color = palette.accentSecondary,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }

                    // Active Object + Angles HUD (Bottom-Left)
                    Surface(
                        color = palette.darkBg.copy(alpha = 0.72f),
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(start = 8.dp, end = 188.dp, bottom = 8.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(Color(config.materialColorHex))
                            )
                            Text(
                                text = "${activeObject.name} • P ${evaluatedActiveConfig.rotationX.toInt()}° Y ${evaluatedActiveConfig.rotationY.toInt()}° R ${evaluatedActiveConfig.rotationZ.toInt()}°",
                                color = palette.textSecondary,
                                fontSize = 9.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }

    // "+ Add 3D Object to Scene" Picker Dialog
    if (showAddObjectDialog) {
        AlertDialog(
            onDismissRequest = { showAddObjectDialog = false },
            containerColor = palette.darkBg,
            title = {
                Text("Add Object to 3D Scene", color = palette.textPrimary, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 320.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Primitives", color = palette.accentPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Primitive3DShape.entries.forEach { prim ->
                            Surface(
                                color = palette.cardBg,
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, palette.border),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable {
                                        showAddObjectDialog = false
                                        addNewObjectToScene(Model3DSource.PRIMITIVE, primitive = prim)
                                    }
                                    .testTag("add_scene_prim_${prim.name.lowercase()}")
                            ) {
                                Text(
                                    text = prim.label,
                                    color = palette.textPrimary,
                                    fontSize = 11.sp,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }

                    Text("3D Library Models", color = palette.accentPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Library3DModel.entries.forEach { lib ->
                            Surface(
                                color = palette.cardBg,
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, palette.border),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable {
                                        showAddObjectDialog = false
                                        addNewObjectToScene(Model3DSource.LIBRARY_MODEL, libraryModel = lib)
                                    }
                                    .testTag("add_scene_lib_${lib.name.lowercase()}")
                            ) {
                                Text(
                                    text = lib.displayName,
                                    color = palette.textPrimary,
                                    fontSize = 11.sp,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }

                    Text("Text & Photo Cards", color = palette.accentPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                showAddObjectDialog = false
                                addNewObjectToScene(Model3DSource.EXTRUDED_TEXT, text = "STAR 3D")
                                activeToolboxTab = Studio3DToolTab.SOURCE
                            },
                            border = BorderStroke(1.dp, palette.accentPrimary),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("3D Text", color = palette.accentPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = {
                                showAddObjectDialog = false
                                addNewObjectToScene(Model3DSource.IMAGE_PLANE)
                                activeToolboxTab = Studio3DToolTab.SOURCE
                            },
                            border = BorderStroke(1.dp, palette.accentPrimary),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("3D Card", color = palette.accentPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showAddObjectDialog = false }) {
                    Text("Close", color = palette.textMuted)
                }
            }
        )
    }

    if (showProjectPickerForInsert) {
        AlertDialog(
            onDismissRequest = { showProjectPickerForInsert = false },
            containerColor = palette.darkBg,
            title = {
                Text("Insert 3D Scene Into Project", color = palette.textPrimary, fontWeight = FontWeight.Bold)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Choose a video project to add ${sceneObjects.count { it.isVisible }} 3D object(s):",
                        color = palette.textSecondary,
                        fontSize = 12.sp
                    )
                    savedProjects.take(8).forEach { proj ->
                        Surface(
                            color = palette.surface,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, palette.border),
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    showProjectPickerForInsert = false
                                    val clips = buildSceneClips()
                                    if (clips.size > 1 && onAdd3DSceneToExistingProject != null) {
                                        onAdd3DSceneToExistingProject(proj.id, clips)
                                    } else {
                                        onAdd3DToExistingProject(proj.id, clips.first())
                                    }
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = proj.title,
                                    color = palette.textPrimary,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = proj.aspectRatioRatioText,
                                    color = palette.accentPrimary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showProjectPickerForInsert = false }) {
                    Text("Cancel", color = palette.textMuted)
                }
            }
        )
    }
}
