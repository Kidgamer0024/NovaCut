package com.example.ui.components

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
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddToPhotos
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FileOpen
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.MovieCreation
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.ViewInAr
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.DeviceMediaScanner
import com.example.data.Saved3DCreation
import com.example.data.Studio3DObjectStore
import com.example.data.local.ProjectEntity
import com.example.engine.Mesh3DParser
import com.example.engine.Mesh3DRenderer.drawBlenderViewportEnvironment
import com.example.engine.Mesh3DRenderer.drawModel3D
import com.example.model.ClipItem
import com.example.model.ClipType
import com.example.model.Keyframe3DEntry
import com.example.model.Library3DModel
import com.example.model.Model3DConfig
import com.example.model.Model3DSource
import com.example.model.Primitive3DShape
import com.example.model.RenderMode3D
import com.example.model.Studio3DAnimationEvaluator
import com.example.model.Studio3DSceneObject
import com.example.ui.theme.studioPalette
import com.example.ui.theme.studioStrings
import com.example.ui.theme.studioUiConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import java.util.UUID
import kotlin.math.abs

private enum class ViewportDragMode3D(val label: String) {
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
        config.extrudedText, config.importedUri, config.importedFileName,
        config.imageUri, config.extrusionDepth
    ) {
        Mesh3DParser.getOrBuildMesh(context, config, config.extrusionDepth)
    }

    // Evaluate and depth-sort all visible scene objects for rendering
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
        statusBanner = "Added \"${newObj.name}\" to 3D scene (${sceneObjects.size} objects)"
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(
                start = 16.dp,
                end = 16.dp,
                top = contentPadding.calculateTopPadding() + 12.dp,
                bottom = contentPadding.calculateBottomPadding() + 24.dp
            ),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 640.dp)
                .testTag("studio_3d_tab_root"),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.ViewInAr,
                        contentDescription = null,
                        tint = palette.accentPrimary,
                        modifier = Modifier.size(22.dp)
                    )
                    Column {
                        Text(
                            text = "3D Object Studio",
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.textPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${sceneObjects.size} object(s) in scene • Drag viewport to ${dragMode.label.lowercase()}",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textMuted,
                            fontSize = 11.sp
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = palette.surfaceVariant,
                    border = BorderStroke(1.dp, palette.border)
                ) {
                    Text(
                        text = "${activeMesh.vertices.size}v • ${activeMesh.faces.size}f",
                        color = palette.accentPrimary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            // Interactive Blender-style Multi-Object 3D Viewport
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(270.dp)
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

                // Viewport overlay top-right pills (Spin + Reset)
                Row(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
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
                            .clickable {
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

                Text(
                    text = "${activeObject.name} • P ${evaluatedActiveConfig.rotationX.toInt()}° Y ${evaluatedActiveConfig.rotationY.toInt()}° R ${evaluatedActiveConfig.rotationZ.toInt()}°",
                    color = palette.textSecondary,
                    fontSize = 9.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(start = 10.dp, end = 178.dp, bottom = 10.dp)
                )
            }

            // Multi-Object 3D Scene Outliner Bar
            Surface(
                color = palette.surface,
                shape = uiConfig.cardShape,
                border = BorderStroke(1.dp, palette.accentPrimary.copy(alpha = 0.45f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("studio3d_scene_outliner")
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "SCENE OBJECTS (${sceneObjects.size})",
                            color = palette.accentPrimary,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Button(
                            onClick = { showAddObjectDialog = true },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.accentPrimary,
                                contentColor = palette.onAccentPrimary
                            ),
                            shape = uiConfig.chipShape,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier
                                .heightIn(min = 34.dp)
                                .testTag("studio3d_add_object_button")
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Add 3D Object", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(sceneObjects, key = { it.id }) { sceneObj ->
                            val isSelected = sceneObj.id == activeObject.id
                            Surface(
                                color = if (isSelected) palette.accentContainer else palette.cardBg,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(
                                    width = if (isSelected) 1.5.dp else 1.dp,
                                    color = if (isSelected) palette.accentPrimary else palette.border
                                ),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { activeObjectId = sceneObj.id }
                                    .testTag("scene_obj_pill_${sceneObj.id}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(start = 8.dp, end = 4.dp, top = 5.dp, bottom = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .clip(CircleShape)
                                            .background(Color(sceneObj.config.materialColorHex))
                                    )
                                    Text(
                                        text = sceneObj.name,
                                        color = if (isSelected) palette.onAccentContainer else palette.textPrimary,
                                        fontSize = 11.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        maxLines = 1
                                    )
                                    IconButton(
                                        onClick = {
                                            sceneObjects = sceneObjects.map {
                                                if (it.id == sceneObj.id) it.copy(isVisible = !it.isVisible) else it
                                            }
                                        },
                                        modifier = Modifier.size(26.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (sceneObj.isVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                            contentDescription = "Toggle visibility",
                                            tint = if (sceneObj.isVisible) palette.accentPrimary else palette.textMuted,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            val dup = sceneObj.copy(
                                                id = "obj_${UUID.randomUUID().toString().take(8)}",
                                                name = "${sceneObj.name} Copy",
                                                config = sceneObj.config.copy(posX = (sceneObj.config.posX + 0.65f).coerceIn(-6f, 6f))
                                            )
                                            sceneObjects = sceneObjects + dup
                                            activeObjectId = dup.id
                                            statusBanner = "Duplicated \"${sceneObj.name}\""
                                        },
                                        modifier = Modifier.size(26.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.ContentCopy,
                                            contentDescription = "Duplicate ${sceneObj.name}",
                                            tint = palette.textSecondary,
                                            modifier = Modifier.size(13.dp)
                                        )
                                    }
                                    if (sceneObjects.size > 1) {
                                        IconButton(
                                            onClick = {
                                                val remaining = sceneObjects.filterNot { it.id == sceneObj.id }
                                                sceneObjects = remaining
                                                if (activeObjectId == sceneObj.id) {
                                                    activeObjectId = remaining.first().id
                                                }
                                            },
                                            modifier = Modifier.size(26.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Delete,
                                                contentDescription = "Remove ${sceneObj.name}",
                                                tint = palette.danger,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Object Name + Save + Project Actions
            OutlinedTextField(
                value = activeObject.name,
                onValueChange = { nextName -> updateActiveObject { it.copy(name = nextName) } },
                label = { Text("Selected 3D Object Name", fontSize = 11.sp) },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = palette.accentPrimary,
                    unfocusedBorderColor = palette.border,
                    focusedTextColor = palette.textPrimary,
                    unfocusedTextColor = palette.textPrimary,
                    focusedContainerColor = palette.surface,
                    unfocusedContainerColor = palette.surface
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("studio3d_name_input")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        val saved = Studio3DObjectStore.saveCreation(
                            context = context,
                            name = if (sceneObjects.size > 1) "${activeObject.name} Scene (${sceneObjects.size})" else activeObject.name,
                            config = config,
                            durationMs = durationMs,
                            keyframes = keyframes,
                            sceneObjects = sceneObjects
                        )
                        statusBanner = "Saved \"${saved.name}\" (${sceneObjects.size} obj, ${saved.keyframes.size} KF) to shelf"
                    },
                    border = BorderStroke(1.dp, palette.accentPrimary),
                    shape = uiConfig.buttonShape,
                    modifier = Modifier
                        .weight(1f)
                        .height(uiConfig.scaledDp(48f))
                        .testTag("studio3d_save_button")
                ) {
                    Icon(Icons.Default.BookmarkAdd, contentDescription = null, tint = palette.accentPrimary, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(strings.save, color = palette.accentPrimary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }

                Button(
                    onClick = {
                        val clips = buildSceneClips()
                        if (clips.size > 1 && onCreateProjectWith3DScene != null) {
                            onCreateProjectWith3DScene("${activeObject.name} 3D Scene", clips)
                        } else {
                            val clip = clips.first()
                            onCreateProjectWith3D("${clip.title} Edit", clip)
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.accentPrimary,
                        contentColor = palette.onAccentPrimary
                    ),
                    shape = uiConfig.buttonShape,
                    modifier = Modifier
                        .weight(1.35f)
                        .height(uiConfig.scaledDp(48f))
                        .testTag("studio3d_create_project_button")
                ) {
                    Icon(Icons.Default.MovieCreation, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (sceneObjects.count { it.isVisible } > 1) "New Video (${sceneObjects.count { it.isVisible }} 3D)" else "New Video with 3D",
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        maxLines = 1
                    )
                }
            }

            if (savedProjects.isNotEmpty()) {
                OutlinedButton(
                    onClick = {
                        if (savedProjects.size == 1) {
                            val clips = buildSceneClips()
                            if (clips.size > 1 && onAdd3DSceneToExistingProject != null) {
                                onAdd3DSceneToExistingProject(savedProjects.first().id, clips)
                            } else {
                                onAdd3DToExistingProject(savedProjects.first().id, clips.first())
                            }
                        } else {
                            showProjectPickerForInsert = true
                        }
                    },
                    border = BorderStroke(1.dp, palette.border),
                    shape = uiConfig.buttonShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(uiConfig.scaledDp(48f))
                        .testTag("studio3d_add_to_project_button")
                ) {
                    Icon(Icons.Default.AddToPhotos, contentDescription = null, tint = palette.accentSecondary, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (savedProjects.size == 1) {
                            "Insert into \"${savedProjects.first().title}\""
                        } else {
                            "Insert into Existing Project..."
                        },
                        color = palette.textPrimary,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (statusBanner != null) {
                Text(
                    text = statusBanner!!,
                    color = palette.success,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            // Blender-style Keyframe Sequencer & Unrestricted 6-Axis Transform + Per-Axis Stretch Panel
            Surface(
                color = palette.surface,
                shape = uiConfig.cardShape,
                border = BorderStroke(1.dp, palette.accentSecondary.copy(alpha = 0.4f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("studio3d_animator_panel")
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.studio3dAnimator.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.accentSecondary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp
                            )
                            Text(
                                text = "${String.format(Locale.US, "%.2fs", playheadMs / 1000f)} / ${durationMs / 1000L}s • ${keyframes.size} keyframe(s)",
                                color = palette.textMuted,
                                fontSize = 10.sp
                            )
                        }

                        Button(
                            onClick = { isPlayingAnim = !isPlayingAnim },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isPlayingAnim) palette.accentSecondary else palette.accentPrimary,
                                contentColor = palette.onAccentPrimary
                            ),
                            shape = uiConfig.buttonShape,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier
                                .height(40.dp)
                                .minimumInteractiveComponentSize()
                                .testTag("studio3d_play_anim_button")
                        ) {
                            Icon(
                                imageVector = if (isPlayingAnim) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = if (isPlayingAnim) strings.pausePreview else strings.playPreview,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (isPlayingAnim) strings.pausePreview else strings.playPreview,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    // Duration selector chips
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Span:", color = palette.textSecondary, fontSize = 10.sp)
                        listOf(3000L, 5000L, 8000L, 12000L).forEach { dur ->
                            val active = durationMs == dur
                            Surface(
                                color = if (active) palette.accentContainer else palette.surfaceVariant,
                                shape = uiConfig.chipShape,
                                border = BorderStroke(1.dp, if (active) palette.accentPrimary else palette.border),
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .clip(uiConfig.chipShape)
                                    .clickable {
                                        durationMs = dur
                                        playheadMs = playheadMs.coerceAtMost(dur)
                                    }
                                    .testTag("studio3d_dur_${dur / 1000L}s")
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 8.dp)) {
                                    Text(
                                        text = "${dur / 1000L}s",
                                        color = if (active) palette.onAccentContainer else palette.textSecondary,
                                        fontSize = 11.sp,
                                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                                    )
                                }
                            }
                        }
                    }

                    // Keyframe Diamond Track Strip
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(22.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(palette.darkBg.copy(alpha = 0.7f))
                    ) {
                        val w = size.width
                        val cy = size.height / 2f
                        drawLine(palette.border, Offset(8f, cy), Offset(w - 8f, cy), strokeWidth = 2f)
                        val durF = durationMs.toFloat().coerceAtLeast(1f)
                        keyframes.forEach { kf ->
                            val kx = 8f + ((kf.timeMs.toFloat() / durF).coerceIn(0f, 1f)) * (w - 16f)
                            val r = 6.dp.toPx()
                            val diamond = Path().apply {
                                moveTo(kx, cy - r)
                                lineTo(kx + r, cy)
                                lineTo(kx, cy + r)
                                lineTo(kx - r, cy)
                                close()
                            }
                            val nearPlayhead = abs(kf.timeMs - playheadMs) <= 180L
                            drawPath(diamond, color = if (nearPlayhead) palette.accentPrimary else palette.accentSecondary)
                            drawPath(diamond, color = Color.White.copy(alpha = 0.75f), style = Stroke(width = 1.2f))
                        }
                        val px = 8f + ((playheadMs.toFloat() / durF).coerceIn(0f, 1f)) * (w - 16f)
                        drawLine(palette.accentTertiary, Offset(px, 2f), Offset(px, size.height - 2f), strokeWidth = 2.5f)
                    }

                    Slider(
                        value = playheadMs.toFloat(),
                        onValueChange = {
                            isPlayingAnim = false
                            playheadMs = it.toLong().coerceIn(0L, durationMs)
                        },
                        valueRange = 0f..durationMs.toFloat(),
                        colors = SliderDefaults.colors(
                            thumbColor = palette.accentTertiary,
                            activeTrackColor = palette.accentSecondary,
                            inactiveTrackColor = palette.border
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("studio3d_timeline_slider")
                    )

                    val nearbyKf = remember(keyframes, playheadMs) {
                        keyframes.minByOrNull { abs(it.timeMs - playheadMs) }?.takeIf { abs(it.timeMs - playheadMs) <= 250L }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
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
                                statusBanner = "Keyframe set at ${String.format(Locale.US, "%.2fs", snappedTime / 1000f)}"
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.accentSecondary,
                                contentColor = palette.onAccentPrimary
                            ),
                            shape = uiConfig.buttonShape,
                            modifier = Modifier
                                .weight(1f)
                                .height(uiConfig.scaledDp(44f))
                                .testTag("studio3d_add_kf_button")
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (nearbyKf != null) "Update Key" else strings.addKeyframe,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }

                        OutlinedButton(
                            onClick = {
                                nearbyKf?.let { target ->
                                    updateActiveObject { obj ->
                                        obj.copy(keyframes = obj.keyframes.filterNot { it.timeMs == target.timeMs })
                                    }
                                    statusBanner = "Removed keyframe at ${String.format(Locale.US, "%.2fs", target.timeMs / 1000f)}"
                                }
                            },
                            enabled = nearbyKf != null,
                            border = BorderStroke(1.dp, if (nearbyKf != null) palette.danger else palette.border),
                            shape = uiConfig.buttonShape,
                            modifier = Modifier
                                .weight(1f)
                                .height(uiConfig.scaledDp(44f))
                                .testTag("studio3d_remove_kf_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = null,
                                tint = if (nearbyKf != null) palette.danger else palette.textMuted,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = strings.removeKeyframe,
                                color = if (nearbyKf != null) palette.danger else palette.textMuted,
                                fontSize = 11.sp,
                                maxLines = 1
                            )
                        }
                    }

                    // Easing Curve selector
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("Linear", "Ease In", "Ease Out", "Ease In-Out", "Bounce").forEach { easing ->
                            val active = selectedEasing == easing
                            Surface(
                                color = if (active) palette.accentContainer else palette.cardBg,
                                shape = uiConfig.chipShape,
                                border = BorderStroke(1.dp, if (active) palette.accentSecondary else palette.border),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(uiConfig.chipShape)
                                    .clickable { selectedEasing = easing }
                                    .testTag("studio3d_easing_${easing.lowercase().replace(' ', '_').replace('-', '_')}")
                            ) {
                                Text(
                                    text = easing,
                                    color = if (active) palette.onAccentContainer else palette.textSecondary,
                                    fontSize = 10.sp,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }

                    // Jump-to-keyframe chips
                    if (keyframes.isNotEmpty()) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(keyframes, key = { it.timeMs }) { kf ->
                                val isHere = abs(kf.timeMs - playheadMs) <= 180L
                                Surface(
                                    color = if (isHere) palette.accentPrimary.copy(alpha = 0.2f) else palette.cardBg,
                                    shape = uiConfig.chipShape,
                                    border = BorderStroke(1.dp, if (isHere) palette.accentPrimary else palette.border),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clip(uiConfig.chipShape)
                                        .clickable { jumpToKeyframe(kf) }
                                        .testTag("studio3d_kf_chip_${kf.timeMs}")
                                ) {
                                    Text(
                                        text = "${String.format(Locale.US, "%.1fs", kf.timeMs / 1000f)} (${kf.easingLabel})",
                                        color = if (isHere) palette.accentPrimary else palette.textSecondary,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = palette.divider)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "FREE TRANSFORM (LOCATION, 360° ROTATION & STRETCH)",
                            color = palette.accentPrimary,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(
                            onClick = {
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
                            },
                            modifier = Modifier.testTag("studio3d_reset_transform_button")
                        ) {
                            Text("Reset Transform", color = palette.textSecondary, fontSize = 10.sp)
                        }
                    }

                    Studio3DSliderRow("Pos X", config.posX, -4f..4f, String.format(Locale.US, "%.2f", config.posX)) { v ->
                        updateActiveConfig { it.copy(posX = v) }
                    }
                    Studio3DSliderRow("Pos Y", config.posY, -4f..4f, String.format(Locale.US, "%.2f", config.posY)) { v ->
                        updateActiveConfig { it.copy(posY = v) }
                    }
                    Studio3DSliderRow("Depth Z", config.depthZ, -2.2f..5f, String.format(Locale.US, "%.2f", config.depthZ)) { v ->
                        updateActiveConfig { it.copy(depthZ = v) }
                    }
                    Studio3DSliderRow("Pitch X", config.rotationX, -360f..360f, "${config.rotationX.toInt()}°") { v ->
                        updateActiveConfig { it.copy(rotationX = v) }
                    }
                    Studio3DSliderRow("Yaw Y", config.rotationY, -360f..360f, "${config.rotationY.toInt()}°") { v ->
                        updateActiveConfig { it.copy(rotationY = v) }
                    }
                    Studio3DSliderRow("Roll Z", config.rotationZ, -360f..360f, "${config.rotationZ.toInt()}°") { v ->
                        updateActiveConfig { it.copy(rotationZ = v) }
                    }
                    Studio3DSliderRow("Scale", config.modelScale, 0.1f..6.0f, String.format(Locale.US, "%.2fx", config.modelScale)) { v ->
                        updateActiveConfig { it.copy(modelScale = v) }
                    }
                    Studio3DSliderRow("Stretch X", config.scaleX, 0.2f..4.0f, String.format(Locale.US, "%.2fx", config.scaleX)) { v ->
                        updateActiveConfig { it.copy(scaleX = v) }
                    }
                    Studio3DSliderRow("Stretch Y", config.scaleY, 0.2f..4.0f, String.format(Locale.US, "%.2fx", config.scaleY)) { v ->
                        updateActiveConfig { it.copy(scaleY = v) }
                    }
                    Studio3DSliderRow("Stretch Z", config.scaleZ, 0.2f..4.0f, String.format(Locale.US, "%.2fx", config.scaleZ)) { v ->
                        updateActiveConfig { it.copy(scaleZ = v) }
                    }
                }
            }

            // Saved 3D Creations Shelf
            if (savedCreations.isNotEmpty()) {
                HorizontalDivider(color = palette.divider)
                Text(
                    text = "SAVED 3D OBJECTS (${savedCreations.size})",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.accentPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp
                )
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("studio3d_saved_shelf")
                ) {
                    items(savedCreations, key = { it.id }) { item ->
                        Surface(
                            color = palette.cardBg,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, Color(item.config.materialColorHex).copy(alpha = 0.5f)),
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { applyCreation(item) }
                                .testTag("saved_3d_${item.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(start = 10.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(12.dp)
                                        .clip(CircleShape)
                                        .background(Color(item.config.materialColorHex))
                                )
                                Column {
                                    Text(
                                        text = item.name,
                                        color = palette.textPrimary,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp,
                                        maxLines = 1
                                    )
                                    Text(
                                        text = if (item.sceneObjects.size > 1) "${item.sceneObjects.size} 3D objects" else item.config.source.label,
                                        color = palette.textMuted,
                                        fontSize = 9.sp
                                    )
                                }
                                IconButton(
                                    onClick = { Studio3DObjectStore.deleteCreation(context, item.id) },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Delete,
                                        contentDescription = "Delete ${item.name}",
                                        tint = palette.danger,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = palette.divider)

            // Look-dev: Full Material & Edge Color + Shading + Lighting
            Text(
                text = "COLOR, MATERIAL & LIGHTING",
                style = MaterialTheme.typography.labelSmall,
                color = palette.accentPrimary,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp
            )

            Color3DPickerSection(
                materialColorHex = config.materialColorHex,
                onMaterialColorChange = { hex -> updateActiveConfig { it.copy(materialColorHex = hex) } },
                edgeColorHex = config.edgeColorHex,
                onEdgeColorChange = { hex -> updateActiveConfig { it.copy(edgeColorHex = hex) } },
                testTagPrefix = "studio3d_color",
                expandedByDefault = true
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                RenderMode3D.entries.forEach { mode ->
                    val active = config.renderMode == mode
                    Surface(
                        color = if (active) palette.accentContainer else palette.surfaceVariant,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, if (active) palette.accentPrimary else palette.border),
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { updateActiveConfig { it.copy(renderMode = mode) } }
                            .testTag("studio3d_mode_${mode.name.lowercase()}")
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 10.dp)) {
                            Text(
                                text = mode.label,
                                color = if (active) palette.onAccentContainer else palette.textPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Show Wireframe Edges", color = palette.textPrimary, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                Switch(
                    checked = config.showEdges,
                    onCheckedChange = { checked -> updateActiveConfig { it.copy(showEdges = checked) } },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = palette.onAccentPrimary,
                        checkedTrackColor = palette.accentPrimary
                    ),
                    modifier = Modifier.testTag("studio3d_edges_switch")
                )
            }

            Studio3DSliderRow("Extrusion", config.extrusionDepth, 0.05f..1.5f, String.format(Locale.US, "%.2f", config.extrusionDepth)) { v ->
                updateActiveConfig { it.copy(extrusionDepth = v) }
            }
            Studio3DSliderRow("Metallic", config.metallic, 0f..1f, "${(config.metallic * 100).toInt()}%") { v ->
                updateActiveConfig { it.copy(metallic = v) }
            }
            Studio3DSliderRow("Camera FOV", config.fovDegrees, 20f..110f, "${config.fovDegrees.toInt()}°") { v ->
                updateActiveConfig { it.copy(fovDegrees = v) }
            }
            Studio3DSliderRow("Light Angle", config.lightAzimuthDeg, -180f..180f, "${config.lightAzimuthDeg.toInt()}°") { v ->
                updateActiveConfig { it.copy(lightAzimuthDeg = v) }
            }
            Studio3DSliderRow("Light Elev", config.lightElevationDeg, -60f..85f, "${config.lightElevationDeg.toInt()}°") { v ->
                updateActiveConfig { it.copy(lightElevationDeg = v) }
            }

            HorizontalDivider(color = palette.divider)

            // Source Type Selector for the active object
            Text(
                text = "3D GEOMETRY SOURCE (${activeObject.name})",
                style = MaterialTheme.typography.labelSmall,
                color = palette.accentPrimary,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Model3DSource.entries.forEach { src ->
                    val active = src == config.source
                    Surface(
                        color = if (active) palette.accentContainer else palette.surfaceVariant,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, if (active) palette.accentPrimary else palette.border),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable {
                                val nextCfg = config.copy(source = src)
                                updateActiveObject { obj ->
                                    obj.copy(
                                        name = Studio3DObjectStore.defaultNameFor(nextCfg),
                                        config = nextCfg
                                    )
                                }
                            }
                            .testTag("studio3d_src_${src.name.lowercase()}")
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp)) {
                            Text(
                                text = src.label,
                                color = if (active) palette.onAccentContainer else palette.textSecondary,
                                fontSize = 11.sp,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                            )
                        }
                    }
                }
            }

            // Source-specific Builder Controls (expanded Primitives & Library Models)
            when (config.source) {
                Model3DSource.PRIMITIVE -> {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Primitive3DShape.entries.forEach { prim ->
                            val active = prim == config.primitiveShape
                            Surface(
                                color = if (active) palette.accentContainer else palette.cardBg,
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, if (active) palette.accentPrimary else palette.border),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable {
                                        updateActiveObject { obj ->
                                            obj.copy(
                                                name = "3D ${prim.label}",
                                                config = obj.config.copy(primitiveShape = prim)
                                            )
                                        }
                                    }
                                    .testTag("studio3d_prim_${prim.name.lowercase()}")
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp)) {
                                    Text(
                                        text = prim.label,
                                        color = if (active) palette.onAccentContainer else palette.textSecondary,
                                        fontSize = 11.sp,
                                        fontWeight = if (active) FontWeight.Bold else FontWeight.Normal
                                    )
                                }
                            }
                        }
                    }
                }

                Model3DSource.LIBRARY_MODEL -> {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Library3DModel.entries.forEach { libModel ->
                            val active = libModel == config.libraryModel
                            Surface(
                                color = if (active) palette.accentContainer else palette.cardBg,
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, if (active) palette.accentPrimary else palette.border),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable {
                                        updateActiveObject { obj ->
                                            obj.copy(
                                                name = "3D ${libModel.displayName}",
                                                config = obj.config.copy(libraryModel = libModel)
                                            )
                                        }
                                    }
                                    .testTag("studio3d_lib_${libModel.name.lowercase()}")
                            ) {
                                Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                                    Text(
                                        text = libModel.displayName,
                                        color = if (active) palette.onAccentContainer else palette.textPrimary,
                                        fontSize = 11.sp,
                                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                                    )
                                    Text(
                                        text = libModel.category,
                                        color = if (active) palette.onAccentContainer else palette.textMuted,
                                        fontSize = 9.sp
                                    )
                                }
                            }
                        }
                    }
                }

                Model3DSource.EXTRUDED_TEXT -> {
                    OutlinedTextField(
                        value = config.extrudedText,
                        onValueChange = { txt ->
                            updateActiveObject { obj ->
                                obj.copy(
                                    name = if (txt.isNotBlank()) "3D ${txt.trim().take(18)}" else obj.name,
                                    config = obj.config.copy(extrudedText = txt)
                                )
                            }
                        },
                        label = { Text("Extruded 3D Text", fontSize = 11.sp) },
                        leadingIcon = { Icon(Icons.Default.TextFields, contentDescription = null, tint = palette.accentPrimary) },
                        maxLines = 4,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = palette.accentPrimary,
                            unfocusedBorderColor = palette.border,
                            focusedTextColor = palette.textPrimary,
                            unfocusedTextColor = palette.textPrimary,
                            focusedContainerColor = palette.surface,
                            unfocusedContainerColor = palette.surface
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("studio3d_text_input")
                    )
                }

                Model3DSource.IMPORTED_FILE -> {
                    OutlinedButton(
                        onClick = { modelFileLauncher.launch(arrayOf("*/*")) },
                        border = BorderStroke(1.dp, palette.accentPrimary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("studio3d_import_obj_button")
                    ) {
                        if (isImporting) {
                            CircularProgressIndicator(color = palette.accentPrimary, modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Default.FileOpen, contentDescription = null, tint = palette.accentPrimary, modifier = Modifier.size(18.dp))
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (config.importedFileName != null) "Replace Mesh (${config.importedFileName})" else "Import .OBJ / .GLTF / .GLB Mesh",
                            color = palette.accentPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    }
                    if (importError != null) {
                        Text(text = importError!!, color = palette.danger, fontSize = 11.sp)
                    }
                }

                Model3DSource.IMAGE_PLANE -> {
                    Text(
                        text = "Select any photo below to project it onto a 3D dual-sided card.",
                        color = palette.textSecondary,
                        fontSize = 11.sp
                    )
                }
            }

            // Texture Picker
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = {
                        imagePlaneLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    border = BorderStroke(1.dp, palette.accentPrimary),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("studio3d_texture_button")
                ) {
                    Icon(Icons.Default.Image, contentDescription = null, tint = palette.accentPrimary, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (config.imageUri != null) "Change Texture Image" else "Apply Image Texture",
                        color = palette.accentPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp
                    )
                }
                if (config.imageUri != null) {
                    OutlinedButton(
                        onClick = { updateActiveConfig { it.copy(imageUri = null) } },
                        border = BorderStroke(1.dp, palette.danger),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Text("Clear", color = palette.danger, fontSize = 11.sp)
                    }
                }
            }

            if (config.imageUri != null) {
                Studio3DSliderRow("Texture Mix", config.textureMix, 0f..1f, "${(config.textureMix * 100).toInt()}%") { v ->
                    updateActiveConfig { it.copy(textureMix = v) }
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
                        .heightIn(max = 380.dp)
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

@Composable
private fun Studio3DSliderRow(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    formattedValue: String,
    onValueChange: (Float) -> Unit
) {
    val palette = studioPalette()
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = label,
            color = palette.textSecondary,
            fontSize = 11.sp,
            modifier = Modifier.width(72.dp)
        )
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onValueChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = palette.accentPrimary,
                activeTrackColor = palette.accentPrimary,
                inactiveTrackColor = palette.border
            ),
            modifier = Modifier.weight(1f)
        )
        Text(
            text = formattedValue,
            color = palette.accentPrimary,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.width(46.dp)
        )
    }
}
