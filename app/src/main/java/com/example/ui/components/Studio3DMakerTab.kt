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
import androidx.compose.material.icons.filled.AddToPhotos
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FileOpen
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.MovieCreation
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.ViewInAr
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
import androidx.compose.runtime.mutableFloatStateOf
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
import com.example.engine.Mesh3DRenderer.drawModel3D
import com.example.model.ClipItem
import com.example.model.ClipType
import com.example.model.Library3DModel
import com.example.model.Model3DConfig
import com.example.model.Model3DSource
import com.example.model.Primitive3DShape
import com.example.model.RenderMode3D
import com.example.ui.theme.studioPalette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun Studio3DMakerTab(
    savedProjects: List<ProjectEntity>,
    contentPadding: PaddingValues,
    onCreateProjectWith3D: (title: String, clip: ClipItem) -> Unit,
    onAdd3DToExistingProject: (projectId: String, clip: ClipItem) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val palette = studioPalette()

    LaunchedEffect(context) {
        Studio3DObjectStore.initialize(context)
    }
    val savedCreations by Studio3DObjectStore.creations.collectAsStateWithLifecycle()

    var selectedSource by remember { mutableStateOf(Model3DSource.PRIMITIVE) }
    var selectedPrimitive by remember { mutableStateOf(Primitive3DShape.CUBE) }
    var selectedLibraryModel by remember { mutableStateOf(Library3DModel.ROCKET) }
    var extrudedText by remember { mutableStateOf("NOVACUT 3D") }
    var objectName by remember { mutableStateOf("3D Cube") }

    var rotationX by remember { mutableFloatStateOf(20f) }
    var rotationY by remember { mutableFloatStateOf(-30f) }
    var extrusionDepth by remember { mutableFloatStateOf(0.42f) }
    var modelScale by remember { mutableFloatStateOf(1.05f) }
    var fovDegrees by remember { mutableFloatStateOf(45f) }
    var materialColorHex by remember { mutableLongStateOf(0xFF00E5FFL) }
    var metallic by remember { mutableFloatStateOf(0.42f) }
    var lightAzimuth by remember { mutableFloatStateOf(40f) }
    var lightElevation by remember { mutableFloatStateOf(35f) }
    var renderMode by remember { mutableStateOf(RenderMode3D.SHADED) }
    var showEdges by remember { mutableStateOf(true) }
    var autoSpin by remember { mutableStateOf(false) }

    var importedUri by remember { mutableStateOf<String?>(null) }
    var importedFileName by remember { mutableStateOf<String?>(null) }
    var importError by remember { mutableStateOf<String?>(null) }
    var isImporting by remember { mutableStateOf(false) }

    var imagePlaneUri by remember { mutableStateOf<String?>(null) }
    var textureMix by remember { mutableFloatStateOf(0.85f) }
    var statusBanner by remember { mutableStateOf<String?>(null) }
    var showProjectPickerForInsert by remember { mutableStateOf(false) }

    LaunchedEffect(autoSpin) {
        while (autoSpin && isActive) {
            rotationY = ((rotationY + 2.2f + 180f) % 360f) - 180f
            delay(32L)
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
                    importedUri = durableUriStr
                    importedFileName = resolvedName
                    objectName = resolvedName.substringBeforeLast('.').ifBlank { "Imported 3D" }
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
                imagePlaneUri = durable.toString()
            }
        }
    }

    val previewTextureBmp by produceState<ImageBitmap?>(initialValue = null, key1 = imagePlaneUri) {
        value = imagePlaneUri?.let { uri ->
            DeviceMediaScanner.loadFullImageBitmap(context, uri, isVideoHint = false)
        }
    }

    val config = remember(
        selectedSource, selectedPrimitive, selectedLibraryModel, extrudedText,
        importedUri, importedFileName, imagePlaneUri, textureMix,
        rotationX, rotationY, extrusionDepth, modelScale, fovDegrees,
        materialColorHex, metallic, lightAzimuth, lightElevation, renderMode, showEdges
    ) {
        Model3DConfig(
            source = selectedSource,
            primitiveShape = selectedPrimitive,
            libraryModel = selectedLibraryModel,
            importedUri = importedUri,
            importedFileName = importedFileName,
            extrudedText = extrudedText,
            imageUri = imagePlaneUri,
            textureMix = textureMix,
            rotationX = rotationX,
            rotationY = rotationY,
            extrusionDepth = extrusionDepth,
            modelScale = modelScale,
            fovDegrees = fovDegrees,
            materialColorHex = materialColorHex,
            metallic = metallic,
            lightAzimuthDeg = lightAzimuth,
            lightElevationDeg = lightElevation,
            renderMode = renderMode,
            showEdges = showEdges
        )
    }

    val mesh = remember(
        selectedSource, selectedPrimitive, selectedLibraryModel, extrudedText,
        importedUri, importedFileName, imagePlaneUri, extrusionDepth
    ) {
        Mesh3DParser.getOrBuildMesh(context, config, extrusionDepth)
    }

    fun buildClipItem(): ClipItem {
        val cleanTitle = objectName.trim().ifEmpty { Studio3DObjectStore.defaultNameFor(config) }
        return ClipItem(
            title = cleanTitle,
            type = ClipType.MODEL_3D,
            mediaUri = imagePlaneUri ?: importedUri,
            colorHex = materialColorHex,
            startTimeMs = 0L,
            durationMs = 5000L,
            model3dConfig = config
        )
    }

    fun applyCreation(entry: Saved3DCreation) {
        val c = entry.config
        objectName = entry.name
        selectedSource = c.source
        selectedPrimitive = c.primitiveShape
        selectedLibraryModel = c.libraryModel
        extrudedText = c.extrudedText
        importedUri = c.importedUri
        importedFileName = c.importedFileName
        imagePlaneUri = c.imageUri
        textureMix = c.textureMix
        rotationX = c.rotationX
        rotationY = c.rotationY
        extrusionDepth = c.extrusionDepth
        modelScale = c.modelScale
        fovDegrees = c.fovDegrees
        materialColorHex = c.materialColorHex
        metallic = c.metallic
        lightAzimuth = c.lightAzimuthDeg
        lightElevation = c.lightElevationDeg
        renderMode = c.renderMode
        showEdges = c.showEdges
        statusBanner = "Loaded \"${entry.name}\""
    }

    val swatches = listOf(
        0xFF00E5FFL, 0xFF10E878L, 0xFFD580FFL, 0xFFFFB020L,
        0xFFFF4D6DL, 0xFF38BDF8L, 0xFFF1F5F9L
    )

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
                            text = "Drag viewport to orbit • Export straight into video timelines",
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
                        text = "${mesh.vertices.size}v • ${mesh.faces.size}f",
                        color = palette.accentPrimary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            // Interactive 3D Viewport
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(230.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(palette.surface)
                    .border(1.dp, palette.border, RoundedCornerShape(16.dp))
                    .pointerInput(Unit) {
                        detectDragGestures { change, dragAmount ->
                            change.consume()
                            autoSpin = false
                            rotationY = ((rotationY + dragAmount.x * 0.55f + 180f) % 360f) - 180f
                            rotationX = (rotationX - dragAmount.y * 0.45f).coerceIn(-85f, 85f)
                        }
                    }
                    .testTag("studio3d_viewport")
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val gridStep = 28.dp.toPx()
                    val gridColor = palette.border.copy(alpha = 0.28f)
                    var gx = 0f
                    while (gx <= size.width) {
                        drawLine(gridColor, Offset(gx, 0f), Offset(gx, size.height), strokeWidth = 1f)
                        gx += gridStep
                    }
                    var gy = 0f
                    while (gy <= size.height) {
                        drawLine(gridColor, Offset(0f, gy), Offset(size.width, gy), strokeWidth = 1f)
                        gy += gridStep
                    }
                    translate(left = size.width / 2f, top = size.height / 2f) {
                        drawModel3D(
                            mesh = mesh,
                            config = config,
                            viewportSize = size.minDimension * 1.15f,
                            planeImageBitmap = previewTextureBmp
                        )
                    }
                }

                // Viewport overlay pills
                Row(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        color = palette.darkBg.copy(alpha = 0.85f),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, if (autoSpin) palette.accentPrimary else palette.border),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(8.dp))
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
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, palette.border),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable {
                                autoSpin = false
                                rotationX = 20f
                                rotationY = -30f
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

                Text(
                    text = "${mesh.name} • Pitch ${rotationX.toInt()}° • Yaw ${rotationY.toInt()}°",
                    color = palette.textSecondary,
                    fontSize = 10.sp,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(10.dp)
                )
            }

            // Object Name + Save + Project Actions
            OutlinedTextField(
                value = objectName,
                onValueChange = { objectName = it },
                label = { Text("3D Object Name", fontSize = 11.sp) },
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
                        val saved = Studio3DObjectStore.saveCreation(context, objectName, config)
                        statusBanner = "Saved \"${saved.name}\" to 3D Studio shelf"
                    },
                    border = BorderStroke(1.dp, palette.accentPrimary),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("studio3d_save_button")
                ) {
                    Icon(Icons.Default.BookmarkAdd, contentDescription = null, tint = palette.accentPrimary, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Save 3D", color = palette.accentPrimary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }

                Button(
                    onClick = {
                        val clip = buildClipItem()
                        onCreateProjectWith3D("${clip.title} Edit", clip)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.accentPrimary,
                        contentColor = palette.onAccentPrimary
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1.35f)
                        .height(48.dp)
                        .testTag("studio3d_create_project_button")
                ) {
                    Icon(Icons.Default.MovieCreation, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("New Video with 3D", fontWeight = FontWeight.Bold, fontSize = 12.sp, maxLines = 1)
                }
            }

            if (savedProjects.isNotEmpty()) {
                OutlinedButton(
                    onClick = {
                        if (savedProjects.size == 1) {
                            onAdd3DToExistingProject(savedProjects.first().id, buildClipItem())
                        } else {
                            showProjectPickerForInsert = true
                        }
                    },
                    border = BorderStroke(1.dp, palette.border),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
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
                                        text = item.config.source.label,
                                        color = palette.textMuted,
                                        fontSize = 9.sp
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        Studio3DObjectStore.deleteCreation(context, item.id)
                                    },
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

            // Source Type Selector
            Text(
                text = "3D GEOMETRY SOURCE",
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
                    val active = src == selectedSource
                    Surface(
                        color = if (active) palette.accentContainer else palette.surfaceVariant,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, if (active) palette.accentPrimary else palette.border),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable {
                                selectedSource = src
                                objectName = Studio3DObjectStore.defaultNameFor(config.copy(source = src))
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

            // Source-specific Builder Controls
            when (selectedSource) {
                Model3DSource.PRIMITIVE -> {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Primitive3DShape.entries.forEach { prim ->
                            val active = prim == selectedPrimitive
                            Surface(
                                color = if (active) palette.accentContainer else palette.cardBg,
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, if (active) palette.accentPrimary else palette.border),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable {
                                        selectedPrimitive = prim
                                        objectName = "3D ${prim.label}"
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
                            val active = libModel == selectedLibraryModel
                            Surface(
                                color = if (active) palette.accentContainer else palette.cardBg,
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, if (active) palette.accentPrimary else palette.border),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable {
                                        selectedLibraryModel = libModel
                                        objectName = "3D ${libModel.displayName}"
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
                        value = extrudedText,
                        onValueChange = {
                            extrudedText = it
                            if (it.isNotBlank()) objectName = "3D ${it.trim().take(18)}"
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
                            text = if (importedFileName != null) "Replace Mesh ($importedFileName)" else "Import .OBJ / .GLTF / .GLB Mesh",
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
                        text = if (imagePlaneUri != null) "Change Texture Image" else "Apply Image Texture",
                        color = palette.accentPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp
                    )
                }
                if (imagePlaneUri != null) {
                    OutlinedButton(
                        onClick = { imagePlaneUri = null },
                        border = BorderStroke(1.dp, palette.danger),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Text("Clear", color = palette.danger, fontSize = 11.sp)
                    }
                }
            }

            if (imagePlaneUri != null) {
                Studio3DSliderRow("Texture Mix", textureMix, 0f..1f, "${(textureMix * 100).toInt()}%") {
                    textureMix = it
                }
            }

            HorizontalDivider(color = palette.divider)

            // Look-dev: Material, Shading & Lighting
            Text(
                text = "MATERIAL, SHADING & LIGHTING",
                style = MaterialTheme.typography.labelSmall,
                color = palette.accentPrimary,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Color", color = palette.textSecondary, fontSize = 11.sp)
                swatches.forEach { hex ->
                    val selected = hex == materialColorHex
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(Color(hex))
                            .border(2.dp, if (selected) palette.accentPrimary else palette.border, CircleShape)
                            .clickable { materialColorHex = hex }
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                RenderMode3D.entries.forEach { mode ->
                    val active = renderMode == mode
                    Surface(
                        color = if (active) palette.accentContainer else palette.surfaceVariant,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, if (active) palette.accentPrimary else palette.border),
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { renderMode = mode }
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
                    checked = showEdges,
                    onCheckedChange = { showEdges = it },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = palette.onAccentPrimary,
                        checkedTrackColor = palette.accentPrimary
                    ),
                    modifier = Modifier.testTag("studio3d_edges_switch")
                )
            }

            Studio3DSliderRow("Extrusion", extrusionDepth, 0.08f..1.2f, String.format(Locale.US, "%.2f", extrusionDepth)) {
                extrusionDepth = it
            }
            Studio3DSliderRow("Scale", modelScale, 0.4f..2.2f, String.format(Locale.US, "%.2fx", modelScale)) {
                modelScale = it
            }
            Studio3DSliderRow("Metallic", metallic, 0f..1f, "${(metallic * 100).toInt()}%") {
                metallic = it
            }
            Studio3DSliderRow("Camera FOV", fovDegrees, 25f..90f, "${fovDegrees.toInt()}°") {
                fovDegrees = it
            }
            Studio3DSliderRow("Light Angle", lightAzimuth, -180f..180f, "${lightAzimuth.toInt()}°") {
                lightAzimuth = it
            }
            Studio3DSliderRow("Light Elev", lightElevation, -60f..85f, "${lightElevation.toInt()}°") {
                lightElevation = it
            }
        }
    }

    if (showProjectPickerForInsert) {
        AlertDialog(
            onDismissRequest = { showProjectPickerForInsert = false },
            containerColor = palette.darkBg,
            title = {
                Text("Insert 3D Object Into Project", color = palette.textPrimary, fontWeight = FontWeight.Bold)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Choose a video project to add \"${objectName.ifBlank { "3D Object" }}\":",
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
                                    onAdd3DToExistingProject(proj.id, buildClipItem())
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
            value = value,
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
            modifier = Modifier.width(44.dp)
        )
    }
}
