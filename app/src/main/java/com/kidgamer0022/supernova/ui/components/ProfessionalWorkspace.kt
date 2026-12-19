package com.kidgamer0022.supernova.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddBox
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.ClosedCaption
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.ControlCamera
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FilterVintage
import androidx.compose.material.icons.filled.Flare
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.Grain
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.Hd
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material.icons.filled.TrackChanges
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.ViewInAr
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.kidgamer0022.supernova.data.EditorUiMode
import com.kidgamer0022.supernova.data.StudioSettingsManager
import com.kidgamer0022.supernova.engine.gpu.PreviewRenderScale
import com.kidgamer0022.supernova.model.AnimatableProperty
import com.kidgamer0022.supernova.model.ClipItem
import com.kidgamer0022.supernova.model.ExportResolution
import com.kidgamer0022.supernova.model.FrameRate
import com.kidgamer0022.supernova.model.Project
import com.kidgamer0022.supernova.ui.EditorToolTab
import com.kidgamer0022.supernova.ui.EditorViewModel
import com.kidgamer0022.supernova.ui.theme.studioPalette
import com.kidgamer0022.supernova.ui.theme.studioUiConfig
import java.util.Locale

@Composable
fun ProfessionalTopWorkstationBar(
    project: Project,
    canUndo: Boolean,
    canRedo: Boolean,
    lastUndoDesc: String?,
    lastRedoDesc: String?,
    onNavigateToLanding: (() -> Unit)?,
    onOpenProjectPicker: () -> Unit,
    onSelectResolution: (ExportResolution) -> Unit,
    onSelectFrameRate: (FrameRate) -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onOpenThemes: () -> Unit,
    onOpenMediaLibrary: () -> Unit,
    onOpenSettings: () -> Unit,
    onExportClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val palette = studioPalette()
    val uiConfig = studioUiConfig()
    val strokeWidth = uiConfig.uiStyle.borderWidthDp.dp
    var showResMenu by remember { mutableStateOf(false) }
    var showFpsMenu by remember { mutableStateOf(false) }

    val elevationDp = uiConfig.uiStyle.elevationDp.dp

    Surface(
        color = palette.surface,
        border = BorderStroke(strokeWidth, palette.border),
        shadowElevation = elevationDp,
        tonalElevation = elevationDp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("pro_top_workstation_bar")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(uiConfig.scaledDp(46f).coerceIn(40.dp, 58.dp))
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Left: Nova Cut Brand Logo + Subtitle (tappable for Project Picker)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .clip(uiConfig.buttonShape)
                    .clickable(onClick = onOpenProjectPicker)
                    .padding(horizontal = 4.dp, vertical = 3.dp)
                    .testTag("project_picker_button")
            ) {
                Box(
                    modifier = Modifier
                        .size(uiConfig.scaledDp(28f))
                        .clip(uiConfig.chipShape)
                        .background(
                            Brush.linearGradient(
                                listOf(palette.accentPrimary, palette.accentSecondary)
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = "Nova Cut",
                        tint = palette.onAccentPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Column {
                    Text(
                        text = "Nova Cut",
                        color = palette.textPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1
                    )
                    Text(
                        text = project.title.ifBlank { "Create • Edit • Export" },
                        color = palette.textSecondary,
                        fontSize = 9.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.width(102.dp)
                    )
                }
            }

            // Middle: Scrollable Resolution Pill, FPS Pill, Undo/Redo, and Studio Utilities
            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState()),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (onNavigateToLanding != null) {
                    ProTopIconButton(
                        icon = Icons.Default.Folder,
                        contentDescription = "Projects Hub",
                        tint = palette.accentPrimary,
                        onClick = onNavigateToLanding,
                        tag = "back_to_landing_button"
                    )
                }

                // Resolution Selector Pill
                Box {
                    val resShort = when (project.resolution) {
                        ExportResolution.HD_720P -> "720p (HD)"
                        ExportResolution.FHD_1080P -> "1080p (FHD)"
                        ExportResolution.UHD_4K -> "4K (UHD)"
                    }
                    Surface(
                        color = palette.cardBg,
                        shape = uiConfig.chipShape,
                        border = BorderStroke(strokeWidth, palette.border),
                        modifier = Modifier
                            .clip(uiConfig.chipShape)
                            .clickable { showResMenu = true }
                            .testTag("pro_top_resolution_dropdown")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Text(
                                text = resShort,
                                color = palette.textPrimary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                            Icon(
                                imageVector = Icons.Default.KeyboardArrowDown,
                                contentDescription = "Select Resolution",
                                tint = palette.textSecondary,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                    DropdownMenu(
                        expanded = showResMenu,
                        onDismissRequest = { showResMenu = false }
                    ) {
                        ExportResolution.entries.forEach { res ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = res.label,
                                        fontWeight = if (project.resolution == res) FontWeight.Bold else FontWeight.Normal,
                                        color = if (project.resolution == res) palette.accentPrimary else Color.Unspecified
                                    )
                                },
                                onClick = {
                                    onSelectResolution(res)
                                    showResMenu = false
                                }
                            )
                        }
                    }
                }

                // FPS Selector Pill
                Box {
                    Surface(
                        color = palette.cardBg,
                        shape = uiConfig.chipShape,
                        border = BorderStroke(strokeWidth, palette.border),
                        modifier = Modifier
                            .clip(uiConfig.chipShape)
                            .clickable { showFpsMenu = true }
                            .testTag("pro_top_fps_dropdown")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Text(
                                text = "${project.frameRate.fps} FPS",
                                color = palette.textPrimary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                            Icon(
                                imageVector = Icons.Default.KeyboardArrowDown,
                                contentDescription = "Select Frame Rate",
                                tint = palette.textSecondary,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                    DropdownMenu(
                        expanded = showFpsMenu,
                        onDismissRequest = { showFpsMenu = false }
                    ) {
                        FrameRate.entries.forEach { fps ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = fps.label,
                                        fontWeight = if (project.frameRate == fps) FontWeight.Bold else FontWeight.Normal,
                                        color = if (project.frameRate == fps) palette.accentPrimary else Color.Unspecified
                                    )
                                },
                                onClick = {
                                    onSelectFrameRate(fps)
                                    showFpsMenu = false
                                }
                            )
                        }
                    }
                }

                // Undo / Redo
                ProTopIconButton(
                    icon = Icons.AutoMirrored.Filled.Undo,
                    contentDescription = lastUndoDesc?.let { "Undo $it" } ?: "Undo",
                    tint = if (canUndo) palette.textPrimary else palette.textMuted,
                    enabled = canUndo,
                    onClick = onUndo,
                    tag = "global_undo_button"
                )
                ProTopIconButton(
                    icon = Icons.AutoMirrored.Filled.Redo,
                    contentDescription = lastRedoDesc?.let { "Redo $it" } ?: "Redo",
                    tint = if (canRedo) palette.textPrimary else palette.textMuted,
                    enabled = canRedo,
                    onClick = onRedo,
                    tag = "global_redo_button"
                )

                // Theme / Library / PRO-STD / Settings
                ProTopIconButton(
                    icon = Icons.Default.Palette,
                    contentDescription = "Themes & Custom UI",
                    tint = palette.accentPrimary,
                    onClick = onOpenThemes,
                    tag = "editor_theme_button"
                )
                ProTopIconButton(
                    icon = Icons.Default.VideoLibrary,
                    contentDescription = "Media Library",
                    tint = palette.accentPrimary,
                    onClick = onOpenMediaLibrary,
                    tag = "editor_video_library_button"
                )
                Surface(
                    color = palette.accentContainer,
                    shape = uiConfig.chipShape,
                    border = BorderStroke(strokeWidth, palette.accentPrimary),
                    modifier = Modifier
                        .clip(uiConfig.chipShape)
                        .clickable {
                            StudioSettingsManager.setEditorUiMode(EditorUiMode.STANDARD, context)
                        }
                        .testTag("editor_toggle_ui_mode_button")
                ) {
                    Text(
                        text = "PRO",
                        color = palette.onAccentContainer,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                    )
                }
                ProTopIconButton(
                    icon = Icons.Default.Settings,
                    contentDescription = "Studio Settings",
                    tint = palette.textPrimary,
                    onClick = onOpenSettings,
                    tag = "editor_settings_button"
                )
            }

            // Right: Themed Export Button
            Box(
                modifier = Modifier
                    .height(uiConfig.scaledDp(34f))
                    .clip(uiConfig.buttonShape)
                    .background(
                        Brush.horizontalGradient(
                            listOf(palette.accentPrimary, palette.accentSecondary)
                        )
                    )
                    .clickable(onClick = onExportClick)
                    .padding(horizontal = 11.dp)
                    .testTag("open_export_dialog_button"),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Upload,
                        contentDescription = "Export Video",
                        tint = palette.onAccentPrimary,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = "Export",
                        color = palette.onAccentPrimary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                    Icon(
                        imageVector = Icons.Default.KeyboardArrowDown,
                        contentDescription = null,
                        tint = palette.onAccentPrimary.copy(alpha = 0.85f),
                        modifier = Modifier.size(13.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ProTopIconButton(
    icon: ImageVector,
    contentDescription: String,
    tint: Color,
    enabled: Boolean = true,
    onClick: () -> Unit,
    tag: String
) {
    val palette = studioPalette()
    val uiConfig = studioUiConfig()
    val strokeWidth = uiConfig.uiStyle.borderWidthDp.dp

    Surface(
        color = palette.cardBg.copy(alpha = if (enabled) palette.cardBg.alpha else 0.35f),
        shape = uiConfig.chipShape,
        border = BorderStroke(strokeWidth, palette.border.copy(alpha = if (enabled) 1f else 0.4f)),
        shadowElevation = if (enabled) uiConfig.uiStyle.elevationDp.dp * 0.5f else 0.dp,
        modifier = Modifier
            .size(uiConfig.scaledDp(32f))
            .clip(uiConfig.chipShape)
            .clickable(enabled = enabled, onClick = onClick)
            .testTag(tag)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = tint,
                modifier = Modifier.size(uiConfig.scaledDp(16f))
            )
        }
    }
}

@Composable
fun ProfessionalWorkspace(
    viewModel: EditorViewModel,
    project: Project,
    selectedClipId: String?,
    selectedClip: ClipItem?,
    resolvedTargetClip: ClipItem?,
    activeToolTab: EditorToolTab,
    activeProperty: AnimatableProperty,
    isPlaying: Boolean,
    showScopes: Boolean,
    selectedScope: ScopeMode,
    canUndo: Boolean,
    canRedo: Boolean,
    isMagneticSnapEnabled: Boolean,
    ramPreviewEnabled: Boolean,
    ramCacheProgress: Float,
    useProxies: Boolean,
    hardwareAccelerationEnabled: Boolean,
    previewRenderScale: PreviewRenderScale,
    playbackSpeed: Float,
    isCameraTracking: Boolean,
    cameraTrackingStatus: String?,
    onOpenAdd3DModal: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = studioPalette()
    val uiConfig = studioUiConfig()
    val strokeWidth = uiConfig.uiStyle.borderWidthDp.dp
    val context = LocalContext.current

    var activeSection by remember { mutableStateOf(ProInspectorSection.TRANSFORM) }
    var isStudioToolActive by remember { mutableStateOf(false) }
    var showCompactInspector by remember { mutableStateOf(false) }
    var showSafeGrid by remember { mutableStateOf(false) }
    var isFullscreenMonitor by remember { mutableStateOf(false) }
    var timelineZoom by remember { mutableFloatStateOf(1.0f) }
    var openLayersTrigger by remember { mutableIntStateOf(0) }
    val isScalePositionLocked by viewModel.isScalePositionLocked.collectAsState()
    val isRotatePositionLocked by viewModel.isRotatePositionLocked.collectAsState()

    fun openInspectorSection(section: ProInspectorSection) {
        activeSection = section
        isStudioToolActive = false
        showCompactInspector = true
    }

    fun openStudioTool(tab: EditorToolTab) {
        viewModel.setToolTab(tab)
        isStudioToolActive = true
        showCompactInspector = true
    }

    val elevationDp = uiConfig.uiStyle.elevationDp.dp

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .background(Color.Transparent)
            .padding(horizontal = 8.dp, vertical = 5.dp)
            .testTag("professional_workspace_root")
    ) {
        val isCompactHeight = maxHeight < 430.dp
        val isWideWorkstation = maxWidth >= 560.dp
        val railWidth = when {
            maxWidth >= 900.dp -> 148.dp
            maxWidth >= 680.dp -> 132.dp
            else -> 114.dp
        }
        val inspectorWidth = when {
            maxWidth >= 900.dp -> 280.dp
            maxWidth >= 700.dp -> 244.dp
            else -> 212.dp
        }

        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(if (isCompactHeight) 5.dp else 8.dp)
        ) {
            // Upper 3-Column Workstation: Left Tool Rail (with AI + Studio features), Center Monitor Card, Right Inspector Card
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(if (isCompactHeight) 1.28f else 1.22f),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // 1. Left Vertical Tool Bar (Core, AI Features & Other Studio Features)
                ProfessionalToolRail(
                    selectedClip = selectedClip,
                    activeSection = activeSection,
                    isStudioToolActive = isStudioToolActive,
                    activeToolTab = activeToolTab,
                    onTransformClick = { openInspectorSection(ProInspectorSection.TRANSFORM) },
                    onAddOverlayClick = { viewModel.openAddLayerOnTab(AddLayerTab.MEDIA) },
                    onAddAudioClick = { viewModel.openAddLayerOnTab(AddLayerTab.AUDIO) },
                    onOpenEffects = {
                        openInspectorSection(ProInspectorSection.EFFECT)
                        viewModel.openEffectLibraryCategory("All")
                    },
                    onElementClick = { viewModel.openAddLayerWithSideTool(AddSidePanelTool.LIGHT_PICKER) },
                    onNullClick = {
                        viewModel.createQuickNullClip()
                        openInspectorSection(ProInspectorSection.TRANSFORM)
                    },
                    onLightClick = {
                        viewModel.createQuickLightClip()
                        openInspectorSection(ProInspectorSection.TRANSFORM)
                    },
                    onCameraClick = {
                        viewModel.createQuickCameraClip()
                        openInspectorSection(ProInspectorSection.TRANSFORM)
                    },
                    onRemoveBg = { viewModel.applyQuickRemoveBg(context) },
                    onAutoCaptions = { viewModel.autoCaptionFromAudioTracks(context = context) },
                    onOpenUpscale = { viewModel.setShowUpscaleDialog(true) },
                    onOpenDepth = { viewModel.applyCloudDepthPass(context) },
                    onOpenAiColorize = { viewModel.setShowAiColorizeDialog(true) },
                    onOpenFilters = { viewModel.setShowFiltersDialog(true) },
                    onOpenAdjust = { openInspectorSection(ProInspectorSection.ADJUST) },
                    onOpenKeyframes = { openStudioTool(EditorToolTab.KEYFRAMES) },
                    onOpenSpeed = { openStudioTool(EditorToolTab.SPEED) },
                    onOpen3D = { openStudioTool(EditorToolTab.MODEL_3D) },
                    onOpenTrack = { openStudioTool(EditorToolTab.CAMERA_TRACK) },
                    onOpenVoiceover = { viewModel.setShowVoiceOverSheet(true) },
                    onSplitClip = { viewModel.splitActiveClipAtPlayhead() },
                    onDuplicateClip = { viewModel.duplicateSelectedClip() },
                    onFreezeClip = { viewModel.freezeSelectedClipAtPlayhead() },
                    onReverseClip = { viewModel.toggleSelectedClipReverse() },
                    onReplaceClip = { viewModel.openReplaceClipPicker() },
                    onOpenLayout = { viewModel.setShowLayoutDialog(true) },
                    onOpenSplitParts = { viewModel.setShowSplitPartsDialog(true) },
                    onOpenVolume = { viewModel.setShowVolumeDialog(true) },
                    onOpenAnimations = { viewModel.setShowAnimationsDialog(true) },
                    onToggleLink = { viewModel.toggleSelectedClipLink() },
                    onDeleteClip = { viewModel.deleteSelectedClip() },
                    modifier = Modifier
                        .width(railWidth)
                        .fillMaxHeight()
                )

                // 2. Center Monitor Card + Right Inspector Card
                if (isWideWorkstation) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ProfessionalMonitorCard(
                            viewModel = viewModel,
                            project = project,
                            selectedClipId = selectedClipId,
                            selectedClip = selectedClip,
                            isPlaying = isPlaying,
                            showScopes = showScopes,
                            selectedScope = selectedScope,
                            useProxies = useProxies,
                            ramPreviewEnabled = ramPreviewEnabled,
                            hardwareAccelerationEnabled = hardwareAccelerationEnabled,
                            previewRenderScale = previewRenderScale,
                            playbackSpeed = playbackSpeed,
                            showSafeGrid = showSafeGrid,
                            isCompactHeight = isCompactHeight,
                            onToggleSafeGrid = { showSafeGrid = !showSafeGrid },
                            onToggleFullscreen = { isFullscreenMonitor = true },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        )

                        ProfessionalInspectorCard(
                            viewModel = viewModel,
                            project = project,
                            selectedClip = selectedClip,
                            resolvedTargetClip = resolvedTargetClip,
                            activeSection = activeSection,
                            activeToolTab = activeToolTab,
                            isStudioToolActive = isStudioToolActive,
                            activeProperty = activeProperty,
                            isCameraTracking = isCameraTracking,
                            cameraTrackingStatus = cameraTrackingStatus,
                            showCloseButton = false,
                            onSelectSection = { openInspectorSection(it) },
                            onExitStudioTool = { isStudioToolActive = false },
                            onOpenAdd3DModal = onOpenAdd3DModal,
                            onClose = {},
                            modifier = Modifier
                                .width(inspectorWidth)
                                .fillMaxHeight()
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ProfessionalMonitorCard(
                            viewModel = viewModel,
                            project = project,
                            selectedClipId = selectedClipId,
                            selectedClip = selectedClip,
                            isPlaying = isPlaying,
                            showScopes = showScopes,
                            selectedScope = selectedScope,
                            useProxies = useProxies,
                            ramPreviewEnabled = ramPreviewEnabled,
                            hardwareAccelerationEnabled = hardwareAccelerationEnabled,
                            previewRenderScale = previewRenderScale,
                            playbackSpeed = playbackSpeed,
                            showSafeGrid = showSafeGrid,
                            isCompactHeight = isCompactHeight,
                            onToggleSafeGrid = { showSafeGrid = !showSafeGrid },
                            onToggleFullscreen = { isFullscreenMonitor = true },
                            trailingCompactAction = {
                                Surface(
                                    color = if (showCompactInspector) palette.accentContainer else palette.cardBg,
                                    shape = uiConfig.chipShape,
                                    border = BorderStroke(
                                        strokeWidth,
                                        if (showCompactInspector) palette.accentPrimary else palette.border
                                    ),
                                    modifier = Modifier
                                        .clip(uiConfig.chipShape)
                                        .clickable { showCompactInspector = !showCompactInspector }
                                        .testTag("pro_transport_inspector_toggle")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Tune,
                                        contentDescription = "Toggle Inspector",
                                        tint = palette.accentPrimary,
                                        modifier = Modifier
                                            .padding(6.dp)
                                            .size(16.dp)
                                    )
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(if (showCompactInspector) 0.56f else 1f)
                        )

                        if (showCompactInspector) {
                            ProfessionalInspectorCard(
                                viewModel = viewModel,
                                project = project,
                                selectedClip = selectedClip,
                                resolvedTargetClip = resolvedTargetClip,
                                activeSection = activeSection,
                                activeToolTab = activeToolTab,
                                isStudioToolActive = isStudioToolActive,
                                activeProperty = activeProperty,
                                isCameraTracking = isCameraTracking,
                                cameraTrackingStatus = cameraTrackingStatus,
                                showCloseButton = true,
                                onSelectSection = { openInspectorSection(it) },
                                onExitStudioTool = { isStudioToolActive = false },
                                onOpenAdd3DModal = onOpenAdd3DModal,
                                onClose = { showCompactInspector = false },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(0.65f)
                            )
                        }
                    }
                }
            }

            // Bottom Multi-Track Timeline Card (Mini Action Bar + Tracks + Bottom-Right Zoom Slider)
            Surface(
                color = palette.panelBg,
                shape = uiConfig.cardShape,
                border = BorderStroke(strokeWidth, palette.border),
                shadowElevation = elevationDp,
                tonalElevation = elevationDp,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(if (isCompactHeight) 0.84f else 0.88f)
                    .testTag("professional_bottom_timeline_card")
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    // Mini Action Toolbar above timeline
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(palette.surfaceVariant)
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ProMiniToolIcon(
                                icon = Icons.AutoMirrored.Filled.Undo,
                                contentDescription = "Undo",
                                enabled = canUndo,
                                onClick = { viewModel.undo() },
                                tag = "pro_tl_undo"
                            )
                            ProMiniToolIcon(
                                icon = Icons.AutoMirrored.Filled.Redo,
                                contentDescription = "Redo",
                                enabled = canRedo,
                                onClick = { viewModel.redo() },
                                tag = "pro_tl_redo"
                            )
                            ProMiniToolIcon(
                                icon = Icons.Default.ContentCut,
                                contentDescription = "Split Clip",
                                enabled = selectedClip != null || resolvedTargetClip != null,
                                onClick = { viewModel.splitActiveClipAtPlayhead() },
                                tag = "pro_tl_split"
                            )
                            ProMiniToolIcon(
                                icon = Icons.Default.Delete,
                                contentDescription = "Delete Clip",
                                enabled = selectedClip != null,
                                tintOverride = if (selectedClip != null) palette.danger else palette.textMuted,
                                onClick = { viewModel.deleteSelectedClip() },
                                tag = "pro_tl_delete"
                            )
                            ProMiniToolIcon(
                                icon = Icons.Default.AddBox,
                                contentDescription = "Add Layer or Freeze Frame",
                                onClick = { viewModel.openAddLayerOnTab(AddLayerTab.MEDIA) },
                                tag = "pro_tl_add"
                            )
                            ProMiniToolIcon(
                                icon = Icons.Default.ContentCopy,
                                contentDescription = "Duplicate Clip",
                                enabled = selectedClip != null || resolvedTargetClip != null,
                                onClick = { viewModel.duplicateSelectedClip() },
                                tag = "pro_tl_duplicate"
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                color = if (isMagneticSnapEnabled) palette.accentContainer else palette.cardBg,
                                shape = uiConfig.chipShape,
                                border = BorderStroke(
                                    strokeWidth,
                                    if (isMagneticSnapEnabled) palette.accentPrimary else palette.border
                                ),
                                modifier = Modifier
                                    .clip(uiConfig.chipShape)
                                    .clickable { viewModel.toggleMagneticSnap() }
                                    .testTag("pro_tl_snap_toggle")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        Icons.Default.Straighten,
                                        contentDescription = "Toggle Snap",
                                        tint = if (isMagneticSnapEnabled) palette.accentPrimary else palette.textSecondary,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Text(
                                        "Snap",
                                        color = if (isMagneticSnapEnabled) palette.onAccentContainer else palette.textPrimary,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }

                            Surface(
                                color = palette.cardBg,
                                shape = uiConfig.chipShape,
                                border = BorderStroke(strokeWidth, palette.border),
                                modifier = Modifier
                                    .clip(uiConfig.chipShape)
                                    .clickable { openLayersTrigger++ }
                                    .testTag("pro_tl_layers_btn")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        Icons.Default.Layers,
                                        contentDescription = "Layer Order",
                                        tint = palette.accentPrimary,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Text("Layers", color = palette.textPrimary, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = palette.divider)

                    TimelineView(
                        project = project,
                        currentTimeMsFlow = viewModel.playbackEngine.currentTimeMs,
                        selectedClipId = selectedClipId,
                        activeProperty = activeProperty,
                        isPlaying = isPlaying,
                        onTogglePlay = { viewModel.togglePlay() },
                        canUndo = canUndo,
                        canRedo = canRedo,
                        onUndo = { viewModel.undo() },
                        onRedo = { viewModel.redo() },
                        onSeek = { viewModel.seek(it) },
                        onSelectClip = { viewModel.selectClip(it) },
                        onSelectProperty = { viewModel.setActiveProperty(it) },
                        onSplitClip = { id, time -> viewModel.splitClip(id, time) },
                        onDuplicateClip = { id -> viewModel.duplicateClip(id) },
                        onDeleteClip = { id -> viewModel.deleteClip(id) },
                        onToggleKeyframe = {
                            if (activeProperty == AnimatableProperty.POSITION_X || activeProperty == AnimatableProperty.POSITION_Y) {
                                viewModel.toggleMoveKeyframe()
                            } else if (activeProperty == AnimatableProperty.PIVOT_X || activeProperty == AnimatableProperty.PIVOT_Y) {
                                viewModel.togglePivotKeyframe()
                            } else {
                                viewModel.toggleKeyframeOnSelectedClip()
                            }
                        },
                        onAddClipRequested = { viewModel.setShowAddLayer(true) },
                        onRecordVoiceOverRequested = { viewModel.setShowVoiceOverSheet(true) },
                        isMagneticSnapEnabled = isMagneticSnapEnabled,
                        onToggleMagneticSnap = { viewModel.toggleMagneticSnap() },
                        ramPreviewEnabled = ramPreviewEnabled,
                        ramCacheProgress = ramCacheProgress,
                        onToggleRamPreview = { viewModel.toggleRamPreview() },
                        onMoveClip = { id, newStartMs -> viewModel.moveClipWithMagneticSnap(id, newStartMs) },
                        onOpenTransitionEditor = { id -> viewModel.openTransitionEditor(id) },
                        onMoveTrackUp = { id -> viewModel.moveTrackUp(id) },
                        onMoveTrackDown = { id -> viewModel.moveTrackDown(id) },
                        onMoveClipLayerUp = { id -> viewModel.moveClipLayerUp(id) },
                        onMoveClipLayerDown = { id -> viewModel.moveClipLayerDown(id) },
                        onRenameTrack = { id, newName -> viewModel.renameTrack(id, newName) },
                        onDeleteTrack = { id -> viewModel.deleteTrack(id) },
                        onMoveClipTiming = { id, s, d -> viewModel.moveClipTimingFromOptions(id, s, d) },
                        onMoveEffectWindow = { clipId, fxId, s, d -> viewModel.moveEffectWindow(clipId, fxId, s, d) },
                        showHeaderPlayButton = false,
                        showActionHeader = false,
                        showAssistBar = false,
                        pxPerSecondMultiplier = timelineZoom,
                        onToggleTrackVisibility = { id -> viewModel.toggleTrackVisibility(id) },
                        openLayersTrigger = openLayersTrigger,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .testTag("professional_bottom_timeline")
                    )

                    // Bottom-Right Timeline Zoom Controls (- [Slider] +)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(palette.surfaceVariant)
                            .padding(horizontal = 10.dp, vertical = 3.dp),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            color = palette.cardBg,
                            shape = uiConfig.chipShape,
                            border = BorderStroke(strokeWidth, palette.border)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                IconButton(
                                    onClick = { timelineZoom = (timelineZoom - 0.25f).coerceIn(0.4f, 2.5f) },
                                    modifier = Modifier
                                        .size(24.dp)
                                        .testTag("pro_tl_zoom_out")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Remove,
                                        contentDescription = "Zoom Out Timeline",
                                        tint = palette.textSecondary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                                Slider(
                                    value = timelineZoom,
                                    onValueChange = { timelineZoom = it.coerceIn(0.4f, 2.5f) },
                                    valueRange = 0.4f..2.5f,
                                    colors = SliderDefaults.colors(
                                        thumbColor = palette.accentPrimary,
                                        activeTrackColor = palette.accentPrimary,
                                        inactiveTrackColor = palette.border
                                    ),
                                    modifier = Modifier
                                        .width(104.dp)
                                        .height(22.dp)
                                        .testTag("pro_tl_zoom_slider")
                                )
                                IconButton(
                                    onClick = { timelineZoom = (timelineZoom + 0.25f).coerceIn(0.4f, 2.5f) },
                                    modifier = Modifier
                                        .size(24.dp)
                                        .testTag("pro_tl_zoom_in")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Add,
                                        contentDescription = "Zoom In Timeline",
                                        tint = palette.textSecondary,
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

    if (isFullscreenMonitor) {
        Dialog(
            onDismissRequest = { isFullscreenMonitor = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                color = palette.darkBg,
                modifier = Modifier
                    .fillMaxSize()
                    .navigationBarsPadding()
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${project.title} • ${project.resolution.label} • ${project.frameRate.fps} FPS",
                            color = palette.textPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                        IconButton(
                            onClick = { isFullscreenMonitor = false },
                            modifier = Modifier.testTag("pro_fullscreen_close")
                        ) {
                            Icon(
                                imageVector = Icons.Default.FullscreenExit,
                                contentDescription = "Exit Fullscreen",
                                tint = palette.accentPrimary
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .padding(horizontal = 12.dp)
                    ) {
                        VideoMonitorCanvas(
                            project = project,
                            currentTimeMsFlow = viewModel.playbackEngine.currentTimeMs,
                            selectedClipId = selectedClipId,
                            isPlaying = isPlaying,
                            showScopes = showScopes,
                            onTogglePlay = { viewModel.togglePlay() },
                            onStepFrame = { forward -> viewModel.stepFrame(forward) },
                            onToggleScopes = { viewModel.toggleScopes() },
                            onUpdateClipTransform = { clipId, panX, panY, zoom, rot ->
                                viewModel.updateClipTransform(clipId, panX, panY, zoom, rot)
                            },
                            useProxies = useProxies,
                            ramPreviewEnabled = ramPreviewEnabled,
                            renderPipeline = viewModel.renderPipeline,
                            hardwareAccelerationEnabled = hardwareAccelerationEnabled,
                            previewRenderScale = previewRenderScale,
                            playbackSpeed = playbackSpeed,
                            ramTransformLookup = { timeMs, clipId -> viewModel.getCachedRamTransform(timeMs, clipId) },
                            onCyclePreviewScale = { viewModel.cyclePreviewRenderScale() },
                            showOverlayHud = false,
                            showSafeGrid = showSafeGrid,
                            isScalePositionLocked = isScalePositionLocked,
                            isRotatePositionLocked = isRotatePositionLocked,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    ProMonitorTransportRow(
                        viewModel = viewModel,
                        totalDurationMs = project.durationMs,
                        isPlaying = isPlaying,
                        showSafeGrid = showSafeGrid,
                        isFullscreen = true,
                        isCompactHeight = false,
                        onToggleSafeGrid = { showSafeGrid = !showSafeGrid },
                        onToggleFullscreen = { isFullscreenMonitor = false }
                    )
                }
            }
        }
    }
}

@Composable
private fun ProfessionalMonitorCard(
    viewModel: EditorViewModel,
    project: Project,
    selectedClipId: String?,
    selectedClip: ClipItem?,
    isPlaying: Boolean,
    showScopes: Boolean,
    selectedScope: ScopeMode,
    useProxies: Boolean,
    ramPreviewEnabled: Boolean,
    hardwareAccelerationEnabled: Boolean,
    previewRenderScale: PreviewRenderScale,
    playbackSpeed: Float,
    showSafeGrid: Boolean,
    isCompactHeight: Boolean,
    onToggleSafeGrid: () -> Unit,
    onToggleFullscreen: () -> Unit,
    trailingCompactAction: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val palette = studioPalette()
    val uiConfig = studioUiConfig()
    val strokeWidth = uiConfig.uiStyle.borderWidthDp.dp
    val isScalePositionLocked by viewModel.isScalePositionLocked.collectAsState()
    val isRotatePositionLocked by viewModel.isRotatePositionLocked.collectAsState()

    val elevationDp = uiConfig.uiStyle.elevationDp.dp

    Surface(
        color = palette.panelBg,
        shape = uiConfig.cardShape,
        border = BorderStroke(strokeWidth, palette.border),
        shadowElevation = elevationDp,
        tonalElevation = elevationDp,
        modifier = modifier.testTag("pro_monitor_card")
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(6.dp)
                    .clip(uiConfig.buttonShape)
            ) {
                VideoMonitorCanvas(
                    project = project,
                    currentTimeMsFlow = viewModel.playbackEngine.currentTimeMs,
                    selectedClipId = selectedClipId,
                    isPlaying = isPlaying,
                    showScopes = showScopes,
                    onTogglePlay = { viewModel.togglePlay() },
                    onStepFrame = { forward -> viewModel.stepFrame(forward) },
                    onToggleScopes = { viewModel.toggleScopes() },
                    onUpdateClipTransform = { clipId, panX, panY, zoom, rot ->
                        viewModel.updateClipTransform(clipId, panX, panY, zoom, rot)
                    },
                    useProxies = useProxies,
                    ramPreviewEnabled = ramPreviewEnabled,
                    renderPipeline = viewModel.renderPipeline,
                    hardwareAccelerationEnabled = hardwareAccelerationEnabled,
                    previewRenderScale = previewRenderScale,
                    playbackSpeed = playbackSpeed,
                    ramTransformLookup = { timeMs, clipId -> viewModel.getCachedRamTransform(timeMs, clipId) },
                    onCyclePreviewScale = { viewModel.cyclePreviewRenderScale() },
                    showOverlayHud = false,
                    showSafeGrid = showSafeGrid,
                    isScalePositionLocked = isScalePositionLocked,
                    isRotatePositionLocked = isRotatePositionLocked,
                    modifier = Modifier.fillMaxSize()
                )

                // Top-Right Fullscreen Expand Button
                Surface(
                    color = palette.surface.copy(alpha = 0.78f),
                    shape = uiConfig.chipShape,
                    border = BorderStroke(strokeWidth, palette.border),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                        .size(28.dp)
                        .clip(uiConfig.chipShape)
                        .clickable(onClick = onToggleFullscreen)
                        .testTag("pro_monitor_expand_btn")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Fullscreen,
                            contentDescription = "Fullscreen Preview",
                            tint = palette.textPrimary,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }

                if (showScopes) {
                    val activeGrading = selectedClip?.colorGrading ?: project.masterColorGrading
                    ScopesVisualizer(
                        colorGradingSettings = activeGrading,
                        selectedScope = selectedScope,
                        onSelectScope = { viewModel.setScopeMode(it) },
                        onClose = { viewModel.toggleScopes() },
                        modifier = Modifier
                            .fillMaxWidth(0.92f)
                            .align(Alignment.TopCenter)
                            .padding(top = 8.dp)
                    )
                }
            }

            // Embedded Monitor Bottom Transport Strip
            ProMonitorTransportRow(
                viewModel = viewModel,
                totalDurationMs = project.durationMs,
                isPlaying = isPlaying,
                showSafeGrid = showSafeGrid,
                isFullscreen = false,
                isCompactHeight = isCompactHeight,
                onToggleSafeGrid = onToggleSafeGrid,
                onToggleFullscreen = onToggleFullscreen,
                trailingCompactAction = trailingCompactAction
            )
        }
    }
}

@Composable
private fun ProMonitorTransportRow(
    viewModel: EditorViewModel,
    totalDurationMs: Long,
    isPlaying: Boolean,
    showSafeGrid: Boolean,
    isFullscreen: Boolean,
    isCompactHeight: Boolean,
    onToggleSafeGrid: () -> Unit,
    onToggleFullscreen: () -> Unit,
    trailingCompactAction: (@Composable () -> Unit)? = null
) {
    val palette = studioPalette()
    val uiConfig = studioUiConfig()
    val currentTimeMs by viewModel.playbackEngine.currentTimeMs.collectAsState()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(uiConfig.scaledDp(if (isCompactHeight) 36f else 42f).coerceIn(34.dp, 54.dp))
            .padding(horizontal = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "${formatMockupTimecode(currentTimeMs)} / ${formatMockupTimecode(totalDurationMs)}",
            color = palette.textSecondary,
            fontFamily = FontFamily.Monospace,
            fontSize = 10.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1
        )

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IconButton(
                onClick = {
                    val target = (viewModel.playbackEngine.currentTimeMs.value - 1000L).coerceAtLeast(0L)
                    viewModel.seek(target)
                },
                modifier = Modifier
                    .size(uiConfig.scaledDp(32f))
                    .testTag("pro_transport_rewind")
            ) {
                Icon(
                    imageVector = Icons.Default.SkipPrevious,
                    contentDescription = "Skip Back 1s",
                    tint = palette.textPrimary,
                    modifier = Modifier.size(19.dp)
                )
            }

            Surface(
                onClick = { viewModel.togglePlay() },
                shape = CircleShape,
                color = if (isPlaying) palette.accentPrimary else Color.Transparent,
                modifier = Modifier
                    .size(uiConfig.scaledDp(32f))
                    .testTag("play_pause_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = if (isPlaying) "Pause" else "Play",
                        tint = if (isPlaying) palette.onAccentPrimary else palette.textPrimary,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            IconButton(
                onClick = {
                    val maxDur = totalDurationMs.coerceAtLeast(1000L)
                    val target = (viewModel.playbackEngine.currentTimeMs.value + 1000L).coerceAtMost(maxDur)
                    viewModel.seek(target)
                },
                modifier = Modifier
                    .size(32.dp)
                    .testTag("pro_transport_forward")
            ) {
                Icon(
                    imageVector = Icons.Default.SkipNext,
                    contentDescription = "Skip Forward 1s",
                    tint = palette.textPrimary,
                    modifier = Modifier.size(19.dp)
                )
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            IconButton(
                onClick = onToggleSafeGrid,
                modifier = Modifier
                    .size(28.dp)
                    .testTag("pro_monitor_grid_btn")
            ) {
                Icon(
                    imageVector = Icons.Default.GridOn,
                    contentDescription = "Toggle Safe Grid",
                    tint = if (showSafeGrid) palette.accentPrimary else palette.textSecondary,
                    modifier = Modifier.size(16.dp)
                )
            }
            if (trailingCompactAction != null) {
                trailingCompactAction()
            } else {
                IconButton(
                    onClick = onToggleFullscreen,
                    modifier = Modifier
                        .size(28.dp)
                        .testTag("pro_monitor_fullscreen_btn")
                ) {
                    Icon(
                        imageVector = if (isFullscreen) Icons.Default.FullscreenExit else Icons.Default.Fullscreen,
                        contentDescription = if (isFullscreen) "Exit Fullscreen" else "Fullscreen",
                        tint = palette.textSecondary,
                        modifier = Modifier.size(17.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ProfessionalToolRail(
    selectedClip: ClipItem?,
    activeSection: ProInspectorSection,
    isStudioToolActive: Boolean,
    activeToolTab: EditorToolTab,
    onTransformClick: () -> Unit,
    onAddOverlayClick: () -> Unit,
    onAddAudioClick: () -> Unit,
    onOpenEffects: () -> Unit,
    onElementClick: () -> Unit,
    onNullClick: () -> Unit,
    onLightClick: () -> Unit,
    onCameraClick: () -> Unit,
    onRemoveBg: () -> Unit,
    onAutoCaptions: () -> Unit,
    onOpenUpscale: () -> Unit,
    onOpenDepth: () -> Unit,
    onOpenAiColorize: () -> Unit,
    onOpenFilters: () -> Unit,
    onOpenAdjust: () -> Unit,
    onOpenKeyframes: () -> Unit,
    onOpenSpeed: () -> Unit,
    onOpen3D: () -> Unit,
    onOpenTrack: () -> Unit,
    onOpenVoiceover: () -> Unit,
    onSplitClip: () -> Unit,
    onDuplicateClip: () -> Unit,
    onFreezeClip: () -> Unit,
    onReverseClip: () -> Unit,
    onReplaceClip: () -> Unit,
    onOpenLayout: () -> Unit,
    onOpenSplitParts: () -> Unit,
    onOpenVolume: () -> Unit,
    onOpenAnimations: () -> Unit,
    onToggleLink: () -> Unit,
    onDeleteClip: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = studioPalette()
    val uiConfig = studioUiConfig()
    val strokeWidth = uiConfig.uiStyle.borderWidthDp.dp

    val elevationDp = uiConfig.uiStyle.elevationDp.dp

    Surface(
        color = palette.panelBg,
        shape = uiConfig.cardShape,
        border = BorderStroke(strokeWidth, palette.border),
        shadowElevation = elevationDp,
        tonalElevation = elevationDp,
        modifier = modifier.testTag("professional_tool_rail")
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.Transparent,
                            palette.accentContainer.copy(alpha = 0.22f)
                        )
                    )
                )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                ProRailButton(
                    label = "Transform",
                    icon = Icons.Default.Home,
                    isActive = !isStudioToolActive && activeSection == ProInspectorSection.TRANSFORM,
                    onClick = onTransformClick,
                    tag = "pro_rail_transform"
                )
                ProRailButton(
                    label = "Add Overlay",
                    icon = Icons.Default.Layers,
                    onClick = onAddOverlayClick,
                    tag = "pro_rail_add_overlay"
                )
                ProRailButton(
                    label = "Add Audio",
                    icon = Icons.Default.MusicNote,
                    onClick = onAddAudioClick,
                    tag = "pro_rail_add_audio"
                )
                ProRailButton(
                    label = "Effects",
                    icon = Icons.Default.AutoAwesome,
                    isActive = !isStudioToolActive && activeSection == ProInspectorSection.EFFECT,
                    onClick = onOpenEffects,
                    tag = "pro_rail_effects"
                )
                ProRailButton(
                    label = "Element",
                    icon = Icons.Default.Category,
                    onClick = onElementClick,
                    tag = "pro_rail_element"
                )
                ProRailButton(
                    label = "Null",
                    icon = Icons.Default.ControlCamera,
                    onClick = onNullClick,
                    tag = "pro_rail_null"
                )
                ProRailButton(
                    label = "Light",
                    icon = Icons.Default.LightMode,
                    onClick = onLightClick,
                    tag = "pro_rail_light"
                )
                ProRailButton(
                    label = "Camera",
                    icon = Icons.Default.Videocam,
                    onClick = onCameraClick,
                    tag = "pro_rail_camera"
                )

                HorizontalDivider(
                    color = palette.divider,
                    modifier = Modifier.padding(vertical = 3.dp)
                )

                Text(
                    text = "AI FEATURES",
                    color = palette.accentPrimary,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.8.sp,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                )

                ProRailButton(
                    label = "Remove BG",
                    icon = Icons.Default.Flare,
                    onClick = onRemoveBg,
                    tag = "pro_rail_clip_removebg"
                )
                ProRailButton(
                    label = "Auto Captions",
                    icon = Icons.Default.ClosedCaption,
                    onClick = onAutoCaptions,
                    tag = "pro_rail_captions"
                )
                ProRailButton(
                    label = "AI Upscale",
                    icon = Icons.Default.Hd,
                    onClick = onOpenUpscale,
                    tag = "pro_rail_clip_upscale"
                )
                ProRailButton(
                    label = "Depth Cloud",
                    icon = Icons.Default.Grain,
                    onClick = onOpenDepth,
                    tag = "pro_rail_clip_depth"
                )
                ProRailButton(
                    label = "AI Colorize",
                    icon = Icons.Default.Palette,
                    onClick = onOpenAiColorize,
                    tag = "pro_rail_ai_colorize"
                )

                HorizontalDivider(
                    color = palette.divider,
                    modifier = Modifier.padding(vertical = 3.dp)
                )

                Text(
                    text = "OTHER TOOLS",
                    color = palette.textMuted,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.8.sp,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                )

                ProRailButton(
                    label = "Filters",
                    icon = Icons.Default.FilterVintage,
                    onClick = onOpenFilters,
                    tag = "pro_rail_filters"
                )
                ProRailButton(
                    label = "Adjust",
                    icon = Icons.Default.Tune,
                    isActive = !isStudioToolActive && activeSection == ProInspectorSection.ADJUST,
                    onClick = onOpenAdjust,
                    tag = "pro_rail_color"
                )
                ProRailButton(
                    label = "Keyframes",
                    icon = Icons.Default.Timeline,
                    isActive = isStudioToolActive && activeToolTab == EditorToolTab.KEYFRAMES,
                    onClick = onOpenKeyframes,
                    tag = "pro_rail_keyframes"
                )
                ProRailButton(
                    label = "Speed",
                    icon = Icons.Default.Speed,
                    isActive = isStudioToolActive && activeToolTab == EditorToolTab.SPEED,
                    onClick = onOpenSpeed,
                    tag = "pro_rail_speed"
                )
                ProRailButton(
                    label = "3D Studio",
                    icon = Icons.Default.ViewInAr,
                    isActive = isStudioToolActive && activeToolTab == EditorToolTab.MODEL_3D,
                    onClick = onOpen3D,
                    tag = "pro_rail_3d"
                )
                ProRailButton(
                    label = "Motion Track",
                    icon = Icons.Default.TrackChanges,
                    isActive = isStudioToolActive && activeToolTab == EditorToolTab.CAMERA_TRACK,
                    onClick = onOpenTrack,
                    tag = "pro_rail_track"
                )
                ProRailButton(
                    label = "Voiceover",
                    icon = Icons.Default.Mic,
                    onClick = onOpenVoiceover,
                    tag = "pro_rail_voiceover"
                )
                ProRailButton(
                    label = "Split Clip",
                    icon = Icons.Default.ContentCut,
                    onClick = onSplitClip,
                    tag = "pro_rail_clip_split"
                )
                ProRailButton(
                    label = "Duplicate",
                    icon = Icons.Default.ContentCopy,
                    onClick = onDuplicateClip,
                    tag = "pro_rail_clip_duplicate"
                )
                ProRailButton(
                    label = "Freeze",
                    icon = Icons.Default.AcUnit,
                    onClick = onFreezeClip,
                    tag = "pro_rail_clip_freeze"
                )
                ProRailButton(
                    label = "Reverse",
                    icon = Icons.Default.Replay,
                    onClick = onReverseClip,
                    tag = "pro_rail_clip_reverse"
                )
                ProRailButton(
                    label = "Replace",
                    icon = Icons.Default.SwapHoriz,
                    onClick = onReplaceClip,
                    tag = "pro_rail_clip_replace"
                )
                ProRailButton(
                    label = "Layout",
                    icon = Icons.Default.Tune,
                    onClick = onOpenLayout,
                    tag = "pro_rail_clip_layout"
                )
                ProRailButton(
                    label = "Split Parts",
                    icon = Icons.Default.Layers,
                    onClick = onOpenSplitParts,
                    tag = "pro_rail_clip_split_parts"
                )
                ProRailButton(
                    label = "Volume",
                    icon = Icons.Default.VolumeUp,
                    onClick = onOpenVolume,
                    tag = "pro_rail_clip_volume"
                )
                ProRailButton(
                    label = "Animations",
                    icon = Icons.Default.AutoFixHigh,
                    onClick = onOpenAnimations,
                    tag = "pro_rail_clip_animate"
                )
                ProRailButton(
                    label = "Link",
                    icon = Icons.Default.Link,
                    onClick = onToggleLink,
                    tag = "pro_rail_clip_link"
                )
                if (selectedClip != null) {
                    ProRailButton(
                        label = "Delete",
                        icon = Icons.Default.Delete,
                        tintOverride = palette.danger,
                        onClick = onDeleteClip,
                        tag = "pro_rail_clip_delete"
                    )
                }
            }
        }
    }
}

@Composable
private fun ProRailButton(
    label: String,
    icon: ImageVector,
    isActive: Boolean = false,
    tintOverride: Color? = null,
    onClick: () -> Unit,
    tag: String
) {
    val palette = studioPalette()
    val uiConfig = studioUiConfig()
    val shape = uiConfig.buttonShape
    val strokeWidth = uiConfig.uiStyle.borderWidthDp.dp
    val bgBrush = if (isActive) {
        Brush.horizontalGradient(
            listOf(
                palette.accentContainer,
                palette.accentContainer.copy(alpha = 0.65f)
            )
        )
    } else null
    val fg = tintOverride ?: if (isActive) palette.onAccentContainer else palette.textSecondary

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(shape)
            .then(if (bgBrush != null) Modifier.background(bgBrush) else Modifier)
            .then(
                if (isActive) Modifier.border(strokeWidth, palette.accentPrimary.copy(alpha = 0.72f), shape)
                else Modifier
            )
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 7.dp, vertical = uiConfig.scaledDp(7f))
            .testTag(tag)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (isActive && tintOverride == null) palette.accentPrimary else fg,
                modifier = Modifier.size(uiConfig.scaledDp(15f))
            )
            Text(
                text = label,
                color = fg,
                fontSize = 11.sp,
                fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ProMiniToolIcon(
    icon: ImageVector,
    contentDescription: String,
    enabled: Boolean = true,
    tintOverride: Color? = null,
    onClick: () -> Unit,
    tag: String
) {
    val palette = studioPalette()
    val uiConfig = studioUiConfig()
    val tint = tintOverride ?: if (enabled) palette.textSecondary else palette.textMuted.copy(alpha = 0.45f)
    Box(
        modifier = Modifier
            .size(uiConfig.scaledDp(28f))
            .clip(uiConfig.chipShape)
            .clickable(enabled = enabled, onClick = onClick)
            .testTag(tag),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(uiConfig.scaledDp(15f))
        )
    }
}

private fun formatMockupTimecode(ms: Long): String {
    val safeMs = ms.coerceAtLeast(0L)
    val totalSecs = safeMs / 1000L
    val hours = totalSecs / 3600L
    val mins = (totalSecs % 3600L) / 60L
    val secs = totalSecs % 60L
    return String.format(Locale.US, "%02d:%02d:%02d", hours, mins, secs)
}
