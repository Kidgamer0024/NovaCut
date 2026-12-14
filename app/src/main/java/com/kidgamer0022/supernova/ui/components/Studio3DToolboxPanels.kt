package com.kidgamer0022.supernova.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddToPhotos
import androidx.compose.material.icons.filled.Animation
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.ColorLens
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ControlCamera
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FileOpen
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.MovieCreation
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.ViewInAr
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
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
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kidgamer0022.supernova.data.Saved3DCreation
import com.kidgamer0022.supernova.data.local.ProjectEntity
import com.kidgamer0022.supernova.model.Keyframe3DEntry
import com.kidgamer0022.supernova.model.Library3DModel
import com.kidgamer0022.supernova.model.Model3DConfig
import com.kidgamer0022.supernova.model.Model3DSource
import com.kidgamer0022.supernova.model.Primitive3DShape
import com.kidgamer0022.supernova.model.RenderMode3D
import com.kidgamer0022.supernova.model.Studio3DSceneObject
import com.kidgamer0022.supernova.ui.theme.studioPalette
import com.kidgamer0022.supernova.ui.theme.studioStrings
import com.kidgamer0022.supernova.ui.theme.studioUiConfig
import java.util.Locale
import kotlin.math.abs

internal enum class Studio3DToolTab(val label: String, val fullTitle: String, val icon: ImageVector) {
    OBJECTS("Scene", "Scene Objects", Icons.Default.ViewInAr),
    SOURCE("Shape", "3D Shape & Font", Icons.Default.Category),
    TRANSFORM("Move", "Free Transform", Icons.Default.ControlCamera),
    STYLE("Color", "Color & Lighting", Icons.Default.ColorLens),
    ANIMATE("Anim", "Keyframe Animator", Icons.Default.Animation),
    PROJECT("Export", "Save & Export", Icons.Default.MovieCreation)
}

@Composable
internal fun Studio3DSideToolbox(
    activeTab: Studio3DToolTab,
    onSelectTab: (Studio3DToolTab) -> Unit,
    sceneObjects: List<Studio3DSceneObject>,
    activeObject: Studio3DSceneObject,
    onSelectObject: (String) -> Unit,
    onToggleObjectVisibility: (String) -> Unit,
    onDuplicateObject: (Studio3DSceneObject) -> Unit,
    onRemoveObject: (String) -> Unit,
    onRenameActiveObject: (String) -> Unit,
    onOpenAddObjectDialog: () -> Unit,
    onSelectSource: (Model3DSource) -> Unit,
    onSelectPrimitive: (Primitive3DShape) -> Unit,
    onSelectLibraryModel: (Library3DModel) -> Unit,
    onExtrudedTextChange: (String) -> Unit,
    onUpdateActiveConfig: ((Model3DConfig) -> Model3DConfig) -> Unit,
    onResetTransform: () -> Unit,
    dragMode: ViewportDragMode3D,
    onSelectDragMode: (ViewportDragMode3D) -> Unit,
    isImporting: Boolean,
    importError: String?,
    onImportModelFile: () -> Unit,
    onPickImageTexture: () -> Unit,
    durationMs: Long,
    onChangeDuration: (Long) -> Unit,
    playheadMs: Long,
    onChangePlayhead: (Long) -> Unit,
    isPlayingAnim: Boolean,
    onTogglePlayAnim: () -> Unit,
    selectedEasing: String,
    onSelectEasing: (String) -> Unit,
    onAddOrUpdateKeyframe: (Keyframe3DEntry?) -> Unit,
    onRemoveKeyframe: (Keyframe3DEntry) -> Unit,
    onJumpToKeyframe: (Keyframe3DEntry) -> Unit,
    savedCreations: List<Saved3DCreation>,
    onLoadCreation: (Saved3DCreation) -> Unit,
    onDeleteCreation: (String) -> Unit,
    savedProjects: List<ProjectEntity>,
    onSaveCreation: () -> Unit,
    onCreateProjectWithScene: () -> Unit,
    onInsertIntoProject: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = studioPalette()
    val uiConfig = studioUiConfig()
    val config = activeObject.config

    Surface(
        color = palette.surface,
        shape = uiConfig.cardShape,
        border = BorderStroke(1.dp, palette.border),
        modifier = modifier.testTag("studio3d_side_toolbox")
    ) {
        Row(modifier = Modifier.fillMaxHeight().fillMaxWidth()) {
            // Left Vertical Tool Category Rail
            Column(
                modifier = Modifier
                    .width(56.dp)
                    .fillMaxHeight()
                    .background(palette.darkBg.copy(alpha = 0.72f))
                    .verticalScroll(rememberScrollState())
                    .padding(vertical = 6.dp, horizontal = 4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Studio3DToolTab.entries.forEach { tab ->
                    val active = tab == activeTab
                    Surface(
                        color = if (active) palette.accentContainer else Color.Transparent,
                        shape = RoundedCornerShape(10.dp),
                        border = if (active) BorderStroke(1.dp, palette.accentPrimary.copy(alpha = 0.75f)) else null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 50.dp)
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onSelectTab(tab) }
                            .testTag("studio3d_toolbox_tab_${tab.name.lowercase()}")
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 6.dp, horizontal = 2.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = tab.icon,
                                contentDescription = tab.fullTitle,
                                tint = if (active) palette.accentPrimary else palette.textMuted,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = tab.label,
                                color = if (active) palette.onAccentContainer else palette.textMuted,
                                fontSize = 9.sp,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1,
                                textAlign = TextAlign.Center,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            VerticalDivider(color = palette.border)

            // Active Tool Pane
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .verticalScroll(rememberScrollState())
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Pane Header with Active Object Context
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = activeTab.fullTitle.uppercase(),
                        color = palette.accentPrimary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Surface(
                        color = palette.surfaceVariant,
                        shape = RoundedCornerShape(6.dp),
                        border = BorderStroke(1.dp, palette.border)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(Color(config.materialColorHex))
                            )
                            Text(
                                text = activeObject.name,
                                color = palette.textPrimary,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                HorizontalDivider(color = palette.divider)

                when (activeTab) {
                    Studio3DToolTab.OBJECTS -> {
                        ObjectsToolboxSection(
                            sceneObjects = sceneObjects,
                            activeObject = activeObject,
                            onSelectObject = onSelectObject,
                            onToggleObjectVisibility = onToggleObjectVisibility,
                            onDuplicateObject = onDuplicateObject,
                            onRemoveObject = onRemoveObject,
                            onRenameActiveObject = onRenameActiveObject,
                            onOpenAddObjectDialog = onOpenAddObjectDialog,
                            savedCreations = savedCreations,
                            onLoadCreation = onLoadCreation,
                            onDeleteCreation = onDeleteCreation
                        )
                    }
                    Studio3DToolTab.SOURCE -> {
                        SourceToolboxSection(
                            activeObject = activeObject,
                            config = config,
                            onSelectSource = onSelectSource,
                            onSelectPrimitive = onSelectPrimitive,
                            onSelectLibraryModel = onSelectLibraryModel,
                            onExtrudedTextChange = onExtrudedTextChange,
                            onUpdateActiveConfig = onUpdateActiveConfig,
                            isImporting = isImporting,
                            importError = importError,
                            onImportModelFile = onImportModelFile,
                            onPickImageTexture = onPickImageTexture
                        )
                    }
                    Studio3DToolTab.TRANSFORM -> {
                        TransformToolboxSection(
                            config = config,
                            dragMode = dragMode,
                            onSelectDragMode = onSelectDragMode,
                            onUpdateActiveConfig = onUpdateActiveConfig,
                            onResetTransform = onResetTransform
                        )
                    }
                    Studio3DToolTab.STYLE -> {
                        StyleToolboxSection(
                            config = config,
                            onUpdateActiveConfig = onUpdateActiveConfig
                        )
                    }
                    Studio3DToolTab.ANIMATE -> {
                        AnimatorToolboxSection(
                            keyframes = activeObject.keyframes,
                            durationMs = durationMs,
                            onChangeDuration = onChangeDuration,
                            playheadMs = playheadMs,
                            onChangePlayhead = onChangePlayhead,
                            isPlayingAnim = isPlayingAnim,
                            onTogglePlayAnim = onTogglePlayAnim,
                            selectedEasing = selectedEasing,
                            onSelectEasing = onSelectEasing,
                            onAddOrUpdateKeyframe = onAddOrUpdateKeyframe,
                            onRemoveKeyframe = onRemoveKeyframe,
                            onJumpToKeyframe = onJumpToKeyframe
                        )
                    }
                    Studio3DToolTab.PROJECT -> {
                        ProjectExportToolboxSection(
                            sceneObjects = sceneObjects,
                            activeObject = activeObject,
                            savedCreations = savedCreations,
                            savedProjects = savedProjects,
                            onSaveCreation = onSaveCreation,
                            onCreateProjectWithScene = onCreateProjectWithScene,
                            onInsertIntoProject = onInsertIntoProject,
                            onLoadCreation = onLoadCreation,
                            onDeleteCreation = onDeleteCreation
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ObjectsToolboxSection(
    sceneObjects: List<Studio3DSceneObject>,
    activeObject: Studio3DSceneObject,
    onSelectObject: (String) -> Unit,
    onToggleObjectVisibility: (String) -> Unit,
    onDuplicateObject: (Studio3DSceneObject) -> Unit,
    onRemoveObject: (String) -> Unit,
    onRenameActiveObject: (String) -> Unit,
    onOpenAddObjectDialog: () -> Unit,
    savedCreations: List<Saved3DCreation>,
    onLoadCreation: (Saved3DCreation) -> Unit,
    onDeleteCreation: (String) -> Unit
) {
    val palette = studioPalette()
    val uiConfig = studioUiConfig()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("studio3d_scene_outliner"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "SCENE (${sceneObjects.size})",
                color = palette.textSecondary,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold
            )
            Button(
                onClick = onOpenAddObjectDialog,
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.accentPrimary,
                    contentColor = palette.onAccentPrimary
                ),
                shape = uiConfig.chipShape,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                modifier = Modifier
                    .heightIn(min = 36.dp)
                    .minimumInteractiveComponentSize()
                    .testTag("studio3d_add_object_button")
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(14.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Add Object", fontSize = 10.sp, fontWeight = FontWeight.Bold)
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            sceneObjects.forEach { sceneObj ->
                val isSelected = sceneObj.id == activeObject.id
                Surface(
                    color = if (isSelected) palette.accentContainer else palette.cardBg,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(
                        width = if (isSelected) 1.5.dp else 1.dp,
                        color = if (isSelected) palette.accentPrimary else palette.border
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onSelectObject(sceneObj.id) }
                        .testTag("scene_obj_pill_${sceneObj.id}")
                ) {
                    Row(
                        modifier = Modifier.padding(start = 8.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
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
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = { onToggleObjectVisibility(sceneObj.id) },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = if (sceneObj.isVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                contentDescription = "Toggle visibility",
                                tint = if (sceneObj.isVisible) palette.accentPrimary else palette.textMuted,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                        IconButton(
                            onClick = { onDuplicateObject(sceneObj) },
                            modifier = Modifier.size(32.dp)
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
                                onClick = { onRemoveObject(sceneObj.id) },
                                modifier = Modifier.size(32.dp)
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

        OutlinedTextField(
            value = activeObject.name,
            onValueChange = onRenameActiveObject,
            label = { Text("Selected Object Name", fontSize = 11.sp) },
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = palette.accentPrimary,
                unfocusedBorderColor = palette.border,
                focusedTextColor = palette.textPrimary,
                unfocusedTextColor = palette.textPrimary,
                focusedContainerColor = palette.darkBg.copy(alpha = 0.45f),
                unfocusedContainerColor = palette.darkBg.copy(alpha = 0.45f)
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("studio3d_name_input")
        )

        if (savedCreations.isNotEmpty()) {
            SavedCreationsShelf(
                savedCreations = savedCreations,
                onLoadCreation = onLoadCreation,
                onDeleteCreation = onDeleteCreation
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SourceToolboxSection(
    activeObject: Studio3DSceneObject,
    config: Model3DConfig,
    onSelectSource: (Model3DSource) -> Unit,
    onSelectPrimitive: (Primitive3DShape) -> Unit,
    onSelectLibraryModel: (Library3DModel) -> Unit,
    onExtrudedTextChange: (String) -> Unit,
    onUpdateActiveConfig: ((Model3DConfig) -> Model3DConfig) -> Unit,
    isImporting: Boolean,
    importError: String?,
    onImportModelFile: () -> Unit,
    onPickImageTexture: () -> Unit
) {
    val palette = studioPalette()

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "GEOMETRY SOURCE",
            color = palette.textSecondary,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Model3DSource.entries.forEach { src ->
                val active = src == config.source
                Surface(
                    color = if (active) palette.accentContainer else palette.surfaceVariant,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, if (active) palette.accentPrimary else palette.border),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onSelectSource(src) }
                        .testTag("studio3d_src_${src.name.lowercase()}")
                ) {
                    Text(
                        text = src.label,
                        color = if (active) palette.onAccentContainer else palette.textSecondary,
                        fontSize = 10.sp,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp)
                    )
                }
            }
        }

        when (config.source) {
            Model3DSource.PRIMITIVE -> {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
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
                                .clickable { onSelectPrimitive(prim) }
                                .testTag("studio3d_prim_${prim.name.lowercase()}")
                        ) {
                            Text(
                                text = prim.label,
                                color = if (active) palette.onAccentContainer else palette.textSecondary,
                                fontSize = 10.sp,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }

            Model3DSource.LIBRARY_MODEL -> {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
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
                                .clickable { onSelectLibraryModel(libModel) }
                                .testTag("studio3d_lib_${libModel.name.lowercase()}")
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)) {
                                Text(
                                    text = libModel.displayName,
                                    color = if (active) palette.onAccentContainer else palette.textPrimary,
                                    fontSize = 10.sp,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                                )
                                Text(
                                    text = libModel.category,
                                    color = if (active) palette.onAccentContainer else palette.textMuted,
                                    fontSize = 8.sp
                                )
                            }
                        }
                    }
                }
            }

            Model3DSource.EXTRUDED_TEXT -> {
                OutlinedTextField(
                    value = config.extrudedText,
                    onValueChange = onExtrudedTextChange,
                    label = { Text("Extruded 3D Text", fontSize = 11.sp) },
                    leadingIcon = { Icon(Icons.Default.TextFields, contentDescription = null, tint = palette.accentPrimary) },
                    maxLines = 3,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = palette.accentPrimary,
                        unfocusedBorderColor = palette.border,
                        focusedTextColor = palette.textPrimary,
                        unfocusedTextColor = palette.textPrimary,
                        focusedContainerColor = palette.darkBg.copy(alpha = 0.45f),
                        unfocusedContainerColor = palette.darkBg.copy(alpha = 0.45f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("studio3d_text_input")
                )

                FontPickerSection(
                    selectedFont = config.fontChoice,
                    onSelectFont = { font -> onUpdateActiveConfig { it.copy(fontChoice = font) } },
                    title = "3D Text Font",
                    tagPrefix = "studio3d_font",
                    compact = true
                )
            }

            Model3DSource.IMPORTED_FILE -> {
                OutlinedButton(
                    onClick = onImportModelFile,
                    border = BorderStroke(1.dp, palette.accentPrimary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("studio3d_import_obj_button")
                ) {
                    if (isImporting) {
                        CircularProgressIndicator(color = palette.accentPrimary, modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Default.FileOpen, contentDescription = null, tint = palette.accentPrimary, modifier = Modifier.size(16.dp))
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (config.importedFileName != null) "Replace (${config.importedFileName})" else "Import .OBJ / .GLTF / .GLB",
                        color = palette.accentPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (importError != null) {
                    Text(text = importError, color = palette.danger, fontSize = 10.sp)
                }
            }

            Model3DSource.IMAGE_PLANE -> {
                Text(
                    text = "Select any photo below to project it onto ${activeObject.name}'s dual-sided 3D card.",
                    color = palette.textSecondary,
                    fontSize = 11.sp
                )
            }
        }

        HorizontalDivider(color = palette.divider)

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedButton(
                onClick = onPickImageTexture,
                border = BorderStroke(1.dp, palette.accentPrimary),
                modifier = Modifier
                    .weight(1f)
                    .height(44.dp)
                    .minimumInteractiveComponentSize()
                    .testTag("studio3d_texture_button")
            ) {
                Icon(Icons.Default.Image, contentDescription = null, tint = palette.accentPrimary, modifier = Modifier.size(15.dp))
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = if (config.imageUri != null) "Change Texture" else "Image Texture",
                    color = palette.accentPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    maxLines = 1
                )
            }
            if (config.imageUri != null) {
                OutlinedButton(
                    onClick = { onUpdateActiveConfig { it.copy(imageUri = null) } },
                    border = BorderStroke(1.dp, palette.danger),
                    modifier = Modifier
                        .height(44.dp)
                        .minimumInteractiveComponentSize()
                ) {
                    Text("Clear", color = palette.danger, fontSize = 10.sp)
                }
            }
        }

        if (config.imageUri != null) {
            Studio3DSliderRow("Tex Mix", config.textureMix, 0f..1f, "${(config.textureMix * 100).toInt()}%") { v ->
                onUpdateActiveConfig { it.copy(textureMix = v) }
            }
        }
    }
}

@Composable
private fun TransformToolboxSection(
    config: Model3DConfig,
    dragMode: ViewportDragMode3D,
    onSelectDragMode: (ViewportDragMode3D) -> Unit,
    onUpdateActiveConfig: ((Model3DConfig) -> Model3DConfig) -> Unit,
    onResetTransform: () -> Unit
) {
    val palette = studioPalette()
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("GIZMO & 6-AXIS", color = palette.textSecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            TextButton(
                onClick = onResetTransform,
                modifier = Modifier.testTag("studio3d_reset_transform_button")
            ) {
                Text("Reset", color = palette.accentPrimary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            ViewportDragMode3D.entries.forEach { mode ->
                val active = dragMode == mode
                Surface(
                    color = if (active) palette.accentPrimary else palette.surfaceVariant,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, if (active) palette.accentPrimary else palette.border),
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onSelectDragMode(mode) }
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 7.dp)) {
                        Text(
                            text = mode.label,
                            color = if (active) palette.onAccentPrimary else palette.textSecondary,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        Studio3DSliderRow("Pos X", config.posX, -4f..4f, String.format(Locale.US, "%.2f", config.posX)) { v ->
            onUpdateActiveConfig { it.copy(posX = v) }
        }
        Studio3DSliderRow("Pos Y", config.posY, -4f..4f, String.format(Locale.US, "%.2f", config.posY)) { v ->
            onUpdateActiveConfig { it.copy(posY = v) }
        }
        Studio3DSliderRow("Depth Z", config.depthZ, -2.2f..5f, String.format(Locale.US, "%.2f", config.depthZ)) { v ->
            onUpdateActiveConfig { it.copy(depthZ = v) }
        }
        Studio3DSliderRow("Pitch X", config.rotationX, -360f..360f, "${config.rotationX.toInt()}°") { v ->
            onUpdateActiveConfig { it.copy(rotationX = v) }
        }
        Studio3DSliderRow("Yaw Y", config.rotationY, -360f..360f, "${config.rotationY.toInt()}°") { v ->
            onUpdateActiveConfig { it.copy(rotationY = v) }
        }
        Studio3DSliderRow("Roll Z", config.rotationZ, -360f..360f, "${config.rotationZ.toInt()}°") { v ->
            onUpdateActiveConfig { it.copy(rotationZ = v) }
        }
        Studio3DSliderRow("Scale", config.modelScale, 0.1f..6.0f, String.format(Locale.US, "%.2fx", config.modelScale)) { v ->
            onUpdateActiveConfig { it.copy(modelScale = v) }
        }
        Studio3DSliderRow("Stretch X", config.scaleX, 0.2f..4.0f, String.format(Locale.US, "%.2fx", config.scaleX)) { v ->
            onUpdateActiveConfig { it.copy(scaleX = v) }
        }
        Studio3DSliderRow("Stretch Y", config.scaleY, 0.2f..4.0f, String.format(Locale.US, "%.2fx", config.scaleY)) { v ->
            onUpdateActiveConfig { it.copy(scaleY = v) }
        }
        Studio3DSliderRow("Stretch Z", config.scaleZ, 0.2f..4.0f, String.format(Locale.US, "%.2fx", config.scaleZ)) { v ->
            onUpdateActiveConfig { it.copy(scaleZ = v) }
        }
    }
}

@Composable
private fun StyleToolboxSection(
    config: Model3DConfig,
    onUpdateActiveConfig: ((Model3DConfig) -> Model3DConfig) -> Unit
) {
    val palette = studioPalette()
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Color3DPickerSection(
            materialColorHex = config.materialColorHex,
            onMaterialColorChange = { hex -> onUpdateActiveConfig { it.copy(materialColorHex = hex) } },
            edgeColorHex = config.edgeColorHex,
            onEdgeColorChange = { hex -> onUpdateActiveConfig { it.copy(edgeColorHex = hex) } },
            testTagPrefix = "studio3d_color",
            expandedByDefault = true
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(5.dp)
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
                        .clickable { onUpdateActiveConfig { it.copy(renderMode = mode) } }
                        .testTag("studio3d_mode_${mode.name.lowercase()}")
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 8.dp)) {
                        Text(
                            text = mode.label,
                            color = if (active) palette.onAccentContainer else palette.textPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp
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
            Text("Wireframe Edges", color = palette.textPrimary, fontSize = 11.sp, fontWeight = FontWeight.Medium)
            Switch(
                checked = config.showEdges,
                onCheckedChange = { checked -> onUpdateActiveConfig { it.copy(showEdges = checked) } },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = palette.onAccentPrimary,
                    checkedTrackColor = palette.accentPrimary
                ),
                modifier = Modifier.testTag("studio3d_edges_switch")
            )
        }

        Studio3DSliderRow("Extrusion", config.extrusionDepth, 0.05f..1.5f, String.format(Locale.US, "%.2f", config.extrusionDepth)) { v ->
            onUpdateActiveConfig { it.copy(extrusionDepth = v) }
        }
        Studio3DSliderRow("Metallic", config.metallic, 0f..1f, "${(config.metallic * 100).toInt()}%") { v ->
            onUpdateActiveConfig { it.copy(metallic = v) }
        }
        Studio3DSliderRow("FOV", config.fovDegrees, 20f..110f, "${config.fovDegrees.toInt()}°") { v ->
            onUpdateActiveConfig { it.copy(fovDegrees = v) }
        }
        Studio3DSliderRow("Light Ang", config.lightAzimuthDeg, -180f..180f, "${config.lightAzimuthDeg.toInt()}°") { v ->
            onUpdateActiveConfig { it.copy(lightAzimuthDeg = v) }
        }
        Studio3DSliderRow("Light Elev", config.lightElevationDeg, -60f..85f, "${config.lightElevationDeg.toInt()}°") { v ->
            onUpdateActiveConfig { it.copy(lightElevationDeg = v) }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AnimatorToolboxSection(
    keyframes: List<Keyframe3DEntry>,
    durationMs: Long,
    onChangeDuration: (Long) -> Unit,
    playheadMs: Long,
    onChangePlayhead: (Long) -> Unit,
    isPlayingAnim: Boolean,
    onTogglePlayAnim: () -> Unit,
    selectedEasing: String,
    onSelectEasing: (String) -> Unit,
    onAddOrUpdateKeyframe: (Keyframe3DEntry?) -> Unit,
    onRemoveKeyframe: (Keyframe3DEntry) -> Unit,
    onJumpToKeyframe: (Keyframe3DEntry) -> Unit
) {
    val palette = studioPalette()
    val uiConfig = studioUiConfig()
    val strings = studioStrings()
    val nearbyKf = remember(keyframes, playheadMs) {
        keyframes.minByOrNull { abs(it.timeMs - playheadMs) }?.takeIf { abs(it.timeMs - playheadMs) <= 250L }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("studio3d_animator_panel"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${String.format(Locale.US, "%.2fs", playheadMs / 1000f)} / ${durationMs / 1000L}s • ${keyframes.size} KF",
                color = palette.textMuted,
                fontSize = 10.sp
            )
            Button(
                onClick = onTogglePlayAnim,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isPlayingAnim) palette.accentSecondary else palette.accentPrimary,
                    contentColor = palette.onAccentPrimary
                ),
                shape = uiConfig.buttonShape,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                modifier = Modifier
                    .height(38.dp)
                    .minimumInteractiveComponentSize()
                    .testTag("studio3d_play_anim_button")
            ) {
                Icon(
                    imageVector = if (isPlayingAnim) Icons.Default.Pause else Icons.Default.PlayArrow,
                    contentDescription = if (isPlayingAnim) strings.pausePreview else strings.playPreview,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = if (isPlayingAnim) strings.pausePreview else strings.playPreview,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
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
                        .clickable { onChangeDuration(dur) }
                        .testTag("studio3d_dur_${dur / 1000L}s")
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 6.dp)) {
                        Text(
                            text = "${dur / 1000L}s",
                            color = if (active) palette.onAccentContainer else palette.textSecondary,
                            fontSize = 10.sp,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                }
            }
        }

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(20.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(palette.darkBg.copy(alpha = 0.7f))
        ) {
            val w = size.width
            val cy = size.height / 2f
            drawLine(palette.border, Offset(8f, cy), Offset(w - 8f, cy), strokeWidth = 2f)
            val durF = durationMs.toFloat().coerceAtLeast(1f)
            keyframes.forEach { kf ->
                val kx = 8f + ((kf.timeMs.toFloat() / durF).coerceIn(0f, 1f)) * (w - 16f)
                val r = 5.5.dp.toPx()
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
            onValueChange = { onChangePlayhead(it.toLong()) },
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

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Button(
                onClick = { onAddOrUpdateKeyframe(nearbyKf) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.accentSecondary,
                    contentColor = palette.onAccentPrimary
                ),
                shape = uiConfig.buttonShape,
                contentPadding = PaddingValues(horizontal = 8.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(42.dp)
                    .minimumInteractiveComponentSize()
                    .testTag("studio3d_add_kf_button")
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(14.dp))
                Spacer(modifier = Modifier.width(3.dp))
                Text(
                    text = if (nearbyKf != null) "Update" else strings.addKeyframe,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }

            OutlinedButton(
                onClick = { nearbyKf?.let(onRemoveKeyframe) },
                enabled = nearbyKf != null,
                border = BorderStroke(1.dp, if (nearbyKf != null) palette.danger else palette.border),
                shape = uiConfig.buttonShape,
                contentPadding = PaddingValues(horizontal = 8.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(42.dp)
                    .minimumInteractiveComponentSize()
                    .testTag("studio3d_remove_kf_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = null,
                    tint = if (nearbyKf != null) palette.danger else palette.textMuted,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(3.dp))
                Text(
                    text = strings.removeKeyframe,
                    color = if (nearbyKf != null) palette.danger else palette.textMuted,
                    fontSize = 10.sp,
                    maxLines = 1
                )
            }
        }

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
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
                        .clickable { onSelectEasing(easing) }
                        .testTag("studio3d_easing_${easing.lowercase().replace(' ', '_').replace('-', '_')}")
                ) {
                    Text(
                        text = easing,
                        color = if (active) palette.onAccentContainer else palette.textSecondary,
                        fontSize = 9.sp,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                    )
                }
            }
        }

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
                            .clickable { onJumpToKeyframe(kf) }
                            .testTag("studio3d_kf_chip_${kf.timeMs}")
                    ) {
                        Text(
                            text = "${String.format(Locale.US, "%.1fs", kf.timeMs / 1000f)} (${kf.easingLabel})",
                            color = if (isHere) palette.accentPrimary else palette.textSecondary,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ProjectExportToolboxSection(
    sceneObjects: List<Studio3DSceneObject>,
    activeObject: Studio3DSceneObject,
    savedCreations: List<Saved3DCreation>,
    savedProjects: List<ProjectEntity>,
    onSaveCreation: () -> Unit,
    onCreateProjectWithScene: () -> Unit,
    onInsertIntoProject: () -> Unit,
    onLoadCreation: (Saved3DCreation) -> Unit,
    onDeleteCreation: (String) -> Unit
) {
    val palette = studioPalette()
    val uiConfig = studioUiConfig()
    val strings = studioStrings()
    val visibleCount = sceneObjects.count { it.isVisible }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "${visibleCount} visible object(s) ready • Active: ${activeObject.name}",
            color = palette.textSecondary,
            fontSize = 11.sp
        )

        OutlinedButton(
            onClick = onSaveCreation,
            border = BorderStroke(1.dp, palette.accentPrimary),
            shape = uiConfig.buttonShape,
            modifier = Modifier
                .fillMaxWidth()
                .height(uiConfig.scaledDp(46f))
                .minimumInteractiveComponentSize()
        ) {
            Icon(Icons.Default.BookmarkAdd, contentDescription = null, tint = palette.accentPrimary, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("${strings.save} 3D Scene", color = palette.accentPrimary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
        }

        Button(
            onClick = onCreateProjectWithScene,
            colors = ButtonDefaults.buttonColors(
                containerColor = palette.accentPrimary,
                contentColor = palette.onAccentPrimary
            ),
            shape = uiConfig.buttonShape,
            modifier = Modifier
                .fillMaxWidth()
                .height(uiConfig.scaledDp(46f))
                .minimumInteractiveComponentSize()
        ) {
            Icon(Icons.Default.MovieCreation, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = if (visibleCount > 1) "New Video ($visibleCount 3D Objects)" else "New Video with 3D",
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                maxLines = 1
            )
        }

        if (savedProjects.isNotEmpty()) {
            OutlinedButton(
                onClick = onInsertIntoProject,
                border = BorderStroke(1.dp, palette.border),
                shape = uiConfig.buttonShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(uiConfig.scaledDp(46f))
                    .minimumInteractiveComponentSize()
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
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        if (savedCreations.isNotEmpty()) {
            HorizontalDivider(color = palette.divider)
            SavedCreationsShelf(
                savedCreations = savedCreations,
                onLoadCreation = onLoadCreation,
                onDeleteCreation = onDeleteCreation
            )
        }
    }
}

@Composable
private fun SavedCreationsShelf(
    savedCreations: List<Saved3DCreation>,
    onLoadCreation: (Saved3DCreation) -> Unit,
    onDeleteCreation: (String) -> Unit
) {
    val palette = studioPalette()
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = "SAVED SHELF (${savedCreations.size})",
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
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, Color(item.config.materialColorHex).copy(alpha = 0.5f)),
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onLoadCreation(item) }
                        .testTag("saved_3d_${item.id}")
                ) {
                    Row(
                        modifier = Modifier.padding(start = 8.dp, end = 4.dp, top = 5.dp, bottom = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(Color(item.config.materialColorHex))
                        )
                        Column {
                            Text(
                                text = item.name,
                                color = palette.textPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp,
                                maxLines = 1
                            )
                            Text(
                                text = if (item.sceneObjects.size > 1) "${item.sceneObjects.size} 3D objects" else item.config.source.label,
                                color = palette.textMuted,
                                fontSize = 8.sp
                            )
                        }
                        IconButton(
                            onClick = { onDeleteCreation(item.id) },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = "Delete ${item.name}",
                                tint = palette.danger,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun Studio3DSliderRow(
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
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = label,
            color = palette.textSecondary,
            fontSize = 10.sp,
            modifier = Modifier.width(60.dp),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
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
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.width(42.dp),
            maxLines = 1
        )
    }
}
