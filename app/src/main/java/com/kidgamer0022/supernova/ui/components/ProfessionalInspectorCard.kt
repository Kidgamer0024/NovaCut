package com.kidgamer0022.supernova.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FilterVintage
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kidgamer0022.supernova.data.EffectCatalog
import com.kidgamer0022.supernova.engine.KeyframeEvaluator
import com.kidgamer0022.supernova.model.AnimatableProperty
import com.kidgamer0022.supernova.model.ClipBlendMode
import com.kidgamer0022.supernova.model.ClipItem
import com.kidgamer0022.supernova.model.ClipType
import com.kidgamer0022.supernova.model.ColorGradingSettings
import com.kidgamer0022.supernova.model.EffectKernel
import com.kidgamer0022.supernova.model.LightConfig
import com.kidgamer0022.supernova.model.Project
import com.kidgamer0022.supernova.model.ShapeConfig
import com.kidgamer0022.supernova.model.TextConfig
import com.kidgamer0022.supernova.model.TransformState
import com.kidgamer0022.supernova.ui.EditorToolTab
import com.kidgamer0022.supernova.ui.EditorViewModel
import com.kidgamer0022.supernova.ui.theme.studioPalette
import com.kidgamer0022.supernova.ui.theme.studioUiConfig
import java.util.Locale
import kotlin.math.roundToInt

internal enum class ProInspectorSection {
    TRANSFORM,
    EFFECT,
    ADJUST
}

private enum class ProTransformEditField {
    POS_X,
    POS_Y,
    SCALE_PCT,
    ROTATION_DEG
}

@Composable
internal fun ProfessionalInspectorCard(
    viewModel: EditorViewModel,
    project: Project,
    selectedClip: ClipItem?,
    resolvedTargetClip: ClipItem?,
    activeSection: ProInspectorSection,
    activeToolTab: EditorToolTab,
    isStudioToolActive: Boolean,
    activeProperty: AnimatableProperty,
    isCameraTracking: Boolean,
    cameraTrackingStatus: String?,
    showCloseButton: Boolean,
    onSelectSection: (ProInspectorSection) -> Unit,
    onExitStudioTool: () -> Unit,
    onOpenAdd3DModal: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val palette = studioPalette()
    val uiConfig = studioUiConfig()
    val isScalePositionLocked by viewModel.isScalePositionLocked.collectAsState()
    val isZPositionLocked by viewModel.isZPositionLocked.collectAsState()
    val isRotatePositionLocked by viewModel.isRotatePositionLocked.collectAsState()
    val strokeWidth = uiConfig.uiStyle.borderWidthDp.dp
    val elevationDp = uiConfig.uiStyle.elevationDp.dp
    var showFullTransformPad by remember { mutableStateOf(false) }
    var showFullGradingPanel by remember { mutableStateOf(false) }

    Surface(
        color = palette.panelBg,
        shape = uiConfig.cardShape,
        border = BorderStroke(strokeWidth, palette.border),
        shadowElevation = elevationDp,
        tonalElevation = elevationDp,
        modifier = modifier.testTag("professional_inspector_pane")
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // 3-Tab Strip: Transform | Effect | Adjust
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(palette.surfaceVariant)
                    .padding(horizontal = 6.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ProInspectorHeaderTab(
                        label = "Transform",
                        icon = Icons.Default.Crop,
                        selected = !isStudioToolActive && activeSection == ProInspectorSection.TRANSFORM,
                        onClick = {
                            showFullTransformPad = false
                            onSelectSection(ProInspectorSection.TRANSFORM)
                        },
                        tag = "pro_inspector_tab_transform",
                        modifier = Modifier.weight(1f)
                    )
                    ProInspectorHeaderTab(
                        label = "Effect",
                        icon = Icons.Default.AutoAwesome,
                        selected = !isStudioToolActive && activeSection == ProInspectorSection.EFFECT,
                        onClick = { onSelectSection(ProInspectorSection.EFFECT) },
                        tag = "pro_inspector_tab_effect",
                        modifier = Modifier.weight(1f)
                    )
                    ProInspectorHeaderTab(
                        label = "Adjust",
                        icon = Icons.Default.Tune,
                        selected = !isStudioToolActive && activeSection == ProInspectorSection.ADJUST,
                        onClick = {
                            showFullGradingPanel = false
                            onSelectSection(ProInspectorSection.ADJUST)
                        },
                        tag = "pro_inspector_tab_adjust",
                        modifier = Modifier.weight(1f)
                    )
                }
                if (showCloseButton) {
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier
                            .size(32.dp)
                            .testTag("pro_inspector_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close Inspector",
                            tint = palette.textSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            HorizontalDivider(color = palette.divider)

            val targetClip = selectedClip ?: resolvedTargetClip
            val currentTimeMs by viewModel.playbackEngine.currentTimeMs.collectAsState()

            if (isStudioToolActive) {
                Column(modifier = Modifier.fillMaxSize()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(palette.cardBg.copy(alpha = 0.78f))
                            .clickable { onExitStudioTool() }
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back to Transform",
                            tint = palette.accentPrimary,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "${activeToolTab.label} • Back to Transform",
                            color = palette.textPrimary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
                        when (activeToolTab) {
                            EditorToolTab.KEYFRAMES -> {
                                if (targetClip != null) {
                                    KeyframeGraphEditor(
                                        clip = targetClip,
                                        currentTimeMs = currentTimeMs,
                                        selectedProperty = activeProperty,
                                        onSelectProperty = { viewModel.setActiveProperty(it) },
                                        onToggleKeyframe = { viewModel.toggleKeyframeOnSelectedClip() },
                                        onDeleteKeyframe = { prop, kfId -> viewModel.deleteKeyframe(prop, kfId) },
                                        onClearTrack = { prop -> viewModel.clearKeyframesForProperty(prop) },
                                        onJumpToKeyframe = { next -> viewModel.jumpToAdjacentKeyframe(next) },
                                        onSeekInClip = { timeMs -> viewModel.seek(timeMs) },
                                        onUpdateEasing = { prop, kfId, easing ->
                                            viewModel.updateKeyframeEasing(prop, kfId, easing)
                                        },
                                        onUpdateValue = { prop, newVal ->
                                            viewModel.updatePropertyValue(prop, newVal)
                                        },
                                        onToggleMoveKeyframe = { viewModel.toggleMoveKeyframe() },
                                        onDeleteMoveKeyframeAtTime = { targetTimeMs ->
                                            viewModel.seek(targetTimeMs)
                                            viewModel.deleteMoveKeyframeAtPlayhead()
                                        },
                                        onClearMoveKeyframes = { viewModel.clearMoveKeyframes() },
                                        onUpdateMoveEasing = { relTimeMs, easing ->
                                            viewModel.updateMoveKeyframeEasing(relTimeMs, easing)
                                        },
                                        onUpdateMoveValues = { x, y -> viewModel.setMovePosition(x, y) },
                                        onTogglePivotKeyframe = { viewModel.togglePivotKeyframe() },
                                        onDeletePivotKeyframeAtTime = { targetTimeMs ->
                                            viewModel.seek(targetTimeMs)
                                            viewModel.deletePivotKeyframeAtPlayhead()
                                        },
                                        onClearPivotKeyframes = { viewModel.clearPivotKeyframes() },
                                        onUpdatePivotEasing = { relTimeMs, easing ->
                                            viewModel.updatePivotKeyframeEasing(relTimeMs, easing)
                                        },
                                        onUpdatePivotValues = { px, py -> viewModel.setPivotPosition(px, py) },
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    ProEmptyInspectorState("Select a clip to edit keyframes")
                                }
                            }
                            EditorToolTab.SPEED -> {
                                ClipSpeedPanel(
                                    selectedClip = targetClip,
                                    onApplySpeed = { speed, preservePitch, reversed, adjustDur ->
                                        viewModel.updateClipSpeed(speed, preservePitch, reversed, adjustDur)
                                    },
                                    onApplySpeedRamp = { points -> viewModel.updateClipSpeedRamp(points) },
                                    onUpdateClipTiming = { startMs, durMs ->
                                        if (targetClip != null) {
                                            viewModel.moveClipTimingFromOptions(targetClip.id, startMs, durMs)
                                        }
                                    },
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            EditorToolTab.CAMERA_TRACK -> {
                                CameraTrackerPanel(
                                    project = project,
                                    selectedClip = targetClip,
                                    isTracking = isCameraTracking,
                                    statusMessage = cameraTrackingStatus,
                                    onRunTracking = { srcId, tgtId, rx, ry, applyPos, applyScale, stabilize ->
                                        viewModel.runCameraTracking(
                                            context = context,
                                            sourceClipId = srcId,
                                            targetClipId = tgtId,
                                            roiNormX = rx,
                                            roiNormY = ry,
                                            applyTranslation = applyPos,
                                            applyScale = applyScale,
                                            stabilizeMode = stabilize
                                        )
                                    },
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            EditorToolTab.MODEL_3D -> {
                                Model3DEditorPanel(
                                    selectedClip = selectedClip,
                                    currentTimeMs = currentTimeMs,
                                    onUpdateModel3D = { clipId, cfg -> viewModel.updateClipModel3D(clipId, cfg) },
                                    onUpdateKeyframeProperty = { prop, newVal -> viewModel.updatePropertyValue(prop, newVal) },
                                    onToggleKeyframeProperty = { prop -> viewModel.toggleKeyframeForProperty(prop) },
                                    onOpenAdd3DModal = onOpenAdd3DModal,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            else -> onExitStudioTool()
                        }
                    }
                }
            } else {
                when (activeSection) {
                    ProInspectorSection.TRANSFORM -> {
                        if (showFullTransformPad) {
                            Column(modifier = Modifier.fillMaxSize()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { showFullTransformPad = false }
                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                        contentDescription = "Back to Quick Transform",
                                        tint = palette.accentPrimary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "Quick Transform",
                                        color = palette.accentPrimary,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                MoveTransformPanel(
                                    selectedClip = targetClip,
                                    currentTimeMs = currentTimeMs,
                                    onSetMoveValues = { x, y, z -> viewModel.setMovePosition(x, y, z, respectZPositionLock = true) },
                                    onSetRotationValue = { deg -> viewModel.setRotationValue(deg) },
                                    onSetScaleValues = { sx, sy -> viewModel.setScaleValues(sx, sy) },
                                    onSetSkewValues = { sx, sy -> viewModel.setSkewValues(sx, sy) },
                                    onToggleKeyframe = { mode -> viewModel.toggleTransformPadKeyframe(mode) },
                                    onResetMode = { mode -> viewModel.resetTransformPadMode(mode) },
                                    onOpenTimeline = { showFullTransformPad = false },
                                    modifier = Modifier.fillMaxWidth().weight(1f),
                                    isScalePositionLocked = isScalePositionLocked,
                                    onToggleScalePositionLock = { viewModel.toggleScalePositionLock() },
                                    isZPositionLocked = isZPositionLocked,
                                    onToggleZPositionLock = { viewModel.toggleZPositionLock() },
                                    isRotatePositionLocked = isRotatePositionLocked,
                                    onToggleRotatePositionLock = { viewModel.toggleRotatePositionLock() },
                                    onAdjustMoveDelta = { dx, dy, dz -> viewModel.adjustMoveDelta(dx, dy, dz, respectZPositionLock = true) },
                                    onAdjustRotationDelta = { deltaDeg -> viewModel.adjustRotationDelta(deltaDeg) },
                                    onAdjustScaleFactor = { fx, fy, linked -> viewModel.adjustScaleFactor(fx, fy, linked) },
                                    onAdjustSkewDelta = { dSkewX, dSkewY -> viewModel.adjustSkewDelta(dSkewX, dSkewY) }
                                )
                            }
                        } else {
                            ProQuickTransformTab(
                                targetClip = targetClip,
                                currentTimeMs = currentTimeMs,
                                onSetPosition = { x, y -> viewModel.setMovePosition(x, y, respectZPositionLock = true) },
                                onAdjustPositionDelta = { dx, dy -> viewModel.adjustMoveDelta(dx, dy, respectZPositionLock = true) },
                                onResetPosition = { viewModel.setMovePosition(0f, 0f, 0f, respectZPositionLock = false) },
                                onSetScale = { scale -> viewModel.setScaleValues(scale, scale) },
                                onSetRotation = { deg -> viewModel.setRotationValue(deg) },
                                onSetOpacity = { op -> viewModel.setClipOpacity(op) },
                                onToggleFlipX = { viewModel.toggleClipFlip(horizontal = true) },
                                onToggleFlipY = { viewModel.toggleClipFlip(horizontal = false) },
                                onToggleKeyframe = { viewModel.toggleMoveKeyframe() },
                                onOpenFullPad = { showFullTransformPad = true },
                                onUpdateShapeConfig = { clipId, cfg -> viewModel.updateShapeConfig(clipId, cfg) },
                                onUpdateLightConfig = { clipId, cfg -> viewModel.updateLightConfig(clipId, cfg) },
                                onUpdateBlendMode = { clipId, mode -> viewModel.updateClipBlendMode(clipId, mode) },
                                onOpenLightStudio = { clipId -> viewModel.openLightStudioForClip(clipId) },
                                onUpdateTextConfig = { clipId, cfg ->
                                    viewModel.selectClip(clipId)
                                    viewModel.updateClipTextConfig(cfg)
                                }
                            )
                        }
                    }
                    ProInspectorSection.EFFECT -> {
                        val clipDur = targetClip?.durationMs ?: 5000L
                        val playheadOffset = if (targetClip != null) {
                            (currentTimeMs - targetClip.startTimeMs).coerceAtLeast(0L)
                        } else {
                            0L
                        }
                        ProEffectsTab(
                            targetClip = targetClip,
                            clipDurationMs = clipDur,
                            clipPlayheadOffsetMs = playheadOffset,
                            onBrowseEffects = { viewModel.openEffectLibraryCategory("All") },
                            onUpdateEffect = { viewModel.updateEffect(it) },
                            onDeleteEffect = { viewModel.deleteEffect(it) },
                            onMoveEffectOrder = { fxId, up -> viewModel.reorderEffect(fxId, up) },
                            onMoveEffectWindow = { fxId, startMs, durMs -> viewModel.moveEffectWindow(fxId, startMs, durMs) }
                        )
                    }
                    ProInspectorSection.ADJUST -> {
                        val activeGrading = targetClip?.colorGrading ?: project.masterColorGrading
                        if (showFullGradingPanel) {
                            Column(modifier = Modifier.fillMaxSize()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { showFullGradingPanel = false }
                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                        contentDescription = "Back to Quick Adjust",
                                        tint = palette.accentPrimary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "Quick Optical Adjust",
                                        color = palette.accentPrimary,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                ColorGradingMainPanel(
                                    settings = activeGrading,
                                    onUpdateSettings = { viewModel.updateColorGrading(it) },
                                    onOpenAiColorist = { viewModel.setShowAiColorizeDialog(true) },
                                    selectedClip = targetClip,
                                    currentTimeMs = currentTimeMs,
                                    onToggleKeyframe = { viewModel.toggleKeyframeForProperty(it) },
                                    modifier = Modifier.fillMaxWidth().weight(1f)
                                )
                            }
                        } else {
                            ProQuickAdjustTab(
                                settings = activeGrading,
                                targetLabel = targetClip?.title ?: "Master Timeline",
                                selectedClip = targetClip,
                                currentTimeMs = currentTimeMs,
                                onToggleKeyframe = { viewModel.toggleKeyframeForProperty(it) },
                                onUpdateSettings = { viewModel.updateColorGrading(it) },
                                onOpenFilters = { viewModel.setShowFiltersDialog(true) },
                                onOpenAiColorist = { viewModel.setShowAiColorizeDialog(true) },
                                onOpenFullWheels = { showFullGradingPanel = true }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProInspectorHeaderTab(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    tag: String,
    modifier: Modifier = Modifier
) {
    val palette = studioPalette()
    val uiConfig = studioUiConfig()
    val strokeWidth = uiConfig.uiStyle.borderWidthDp.dp

    Surface(
        color = if (selected) palette.accentContainer else Color.Transparent,
        shape = uiConfig.buttonShape,
        border = if (selected) BorderStroke(strokeWidth, palette.accentPrimary.copy(alpha = 0.65f)) else null,
        modifier = modifier
            .clip(uiConfig.buttonShape)
            .clickable(onClick = onClick)
            .testTag(tag)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (selected) palette.accentPrimary else palette.textSecondary,
                modifier = Modifier.size(15.dp)
            )
            Text(
                text = label,
                color = if (selected) palette.onAccentContainer else palette.textSecondary,
                fontSize = 10.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.65f)
                    .height(2.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(if (selected) palette.accentPrimary else Color.Transparent)
            )
        }
    }
}

@Composable
private fun ProQuickTransformTab(
    targetClip: ClipItem?,
    currentTimeMs: Long,
    onSetPosition: (Float, Float) -> Unit,
    onAdjustPositionDelta: (Float, Float) -> Unit,
    onResetPosition: () -> Unit,
    onSetScale: (Float) -> Unit,
    onSetRotation: (Float) -> Unit,
    onSetOpacity: (Float) -> Unit,
    onToggleFlipX: () -> Unit,
    onToggleFlipY: () -> Unit,
    onToggleKeyframe: () -> Unit,
    onOpenFullPad: () -> Unit,
    onUpdateShapeConfig: (String, ShapeConfig) -> Unit = { _, _ -> },
    onUpdateLightConfig: (String, LightConfig) -> Unit = { _, _ -> },
    onUpdateBlendMode: (String, ClipBlendMode) -> Unit = { _, _ -> },
    onOpenLightStudio: (String) -> Unit = {},
    onUpdateTextConfig: (String, TextConfig) -> Unit = { _, _ -> }
) {
    val palette = studioPalette()
    val uiConfig = studioUiConfig()
    val strokeWidth = uiConfig.uiStyle.borderWidthDp.dp

    if (targetClip == null) {
        ProEmptyInspectorState("Add or select a clip to edit Transform")
        return
    }

    val eval: TransformState = remember(targetClip, currentTimeMs) {
        KeyframeEvaluator.evaluateClipTransform(targetClip, currentTimeMs)
    }

    var editingField by remember { mutableStateOf<ProTransformEditField?>(null) }
    var numericInputText by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Clip tag & Quick Keyframe Diamond
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = targetClip.title.ifBlank { targetClip.type.label },
                color = palette.textSecondary,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Surface(
                color = palette.cardBg,
                shape = uiConfig.chipShape,
                border = BorderStroke(strokeWidth, palette.accentPrimary.copy(alpha = 0.55f)),
                modifier = Modifier
                    .clip(uiConfig.chipShape)
                    .clickable(onClick = onToggleKeyframe)
                    .testTag("pro_transform_keyframe_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Diamond,
                        contentDescription = "Toggle Keyframe",
                        tint = palette.accentPrimary,
                        modifier = Modifier.size(11.dp)
                    )
                    Text(
                        text = "Key",
                        color = palette.textPrimary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        // Position Row + Target Reset
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Position",
                    color = palette.textPrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
                IconButton(
                    onClick = onResetPosition,
                    modifier = Modifier
                        .size(28.dp)
                        .clip(uiConfig.chipShape)
                        .background(palette.cardBg)
                        .testTag("pro_transform_reset_pos")
                ) {
                    Icon(
                        imageVector = Icons.Default.MyLocation,
                        contentDescription = "Reset Position",
                        tint = palette.textSecondary,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ProAxisScrubPill(
                    axis = "X",
                    value = eval.positionX,
                    onDragDelta = { dx -> onAdjustPositionDelta(dx, 0f) },
                    onClick = {
                        numericInputText = String.format(Locale.US, "%.1f", eval.positionX)
                        editingField = ProTransformEditField.POS_X
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("pro_transform_pos_x")
                )
                ProAxisScrubPill(
                    axis = "Y",
                    value = eval.positionY,
                    onDragDelta = { dy -> onAdjustPositionDelta(0f, dy) },
                    onClick = {
                        numericInputText = String.format(Locale.US, "%.1f", eval.positionY)
                        editingField = ProTransformEditField.POS_Y
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("pro_transform_pos_y")
                )
            }
        }

        // Scale Slider + % Badge (dynamically expandable range + tap badge to enter any %)
        val scaleMin = minOf(0.05f, eval.scaleX.coerceAtLeast(0.001f))
        val scaleMax = maxOf(5.0f, eval.scaleX)
        ProSliderWithBadge(
            label = "Scale",
            value = eval.scaleX.coerceIn(scaleMin, scaleMax),
            valueRange = scaleMin..scaleMax,
            badgeText = "${(eval.scaleX * 100f).roundToInt()}%",
            onValueChange = { onSetScale(it) },
            onBadgeClick = {
                numericInputText = String.format(Locale.US, "%.0f", eval.scaleX * 100f)
                editingField = ProTransformEditField.SCALE_PCT
            },
            tag = "pro_transform_scale_slider"
        )

        // Rotation Slider + Degrees Badge (dynamically expandable range + tap badge to enter any angle)
        val rotMin = minOf(-360f, eval.rotation)
        val rotMax = maxOf(360f, eval.rotation)
        ProSliderWithBadge(
            label = "Rotation",
            value = eval.rotation.coerceIn(rotMin, rotMax),
            valueRange = rotMin..rotMax,
            badgeText = String.format(Locale.US, "%.1f°", eval.rotation),
            onValueChange = { onSetRotation(it) },
            onBadgeClick = {
                numericInputText = String.format(Locale.US, "%.1f", eval.rotation)
                editingField = ProTransformEditField.ROTATION_DEG
            },
            tag = "pro_transform_rotation_slider"
        )

        // Opacity Slider + % Badge
        ProSliderWithBadge(
            label = "Opacity",
            value = eval.opacity.coerceIn(0f, 1f),
            valueRange = 0f..1f,
            badgeText = "${(eval.opacity * 100f).roundToInt()}%",
            onValueChange = { onSetOpacity(it) },
            onBadgeClick = { onSetOpacity(1.0f) },
            tag = "pro_transform_opacity_slider"
        )

        // Flip Horizontal / Vertical
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Flip",
                color = palette.textPrimary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val flipXActive = targetClip.baseTransform.flipX
                val flipYActive = targetClip.baseTransform.flipY
                Surface(
                    color = if (flipXActive) palette.accentContainer else palette.cardBg,
                    shape = uiConfig.buttonShape,
                    border = BorderStroke(
                        strokeWidth,
                        if (flipXActive) palette.accentPrimary else palette.border
                    ),
                    modifier = Modifier
                        .size(uiConfig.scaledDp(34f))
                        .clip(uiConfig.buttonShape)
                        .clickable(onClick = onToggleFlipX)
                        .testTag("pro_transform_flip_x")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.SwapHoriz,
                            contentDescription = "Flip Horizontal",
                            tint = if (flipXActive) palette.accentPrimary else palette.textPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                Surface(
                    color = if (flipYActive) palette.accentContainer else palette.cardBg,
                    shape = uiConfig.buttonShape,
                    border = BorderStroke(
                        strokeWidth,
                        if (flipYActive) palette.accentPrimary else palette.border
                    ),
                    modifier = Modifier
                        .size(uiConfig.scaledDp(34f))
                        .clip(uiConfig.buttonShape)
                        .clickable(onClick = onToggleFlipY)
                        .testTag("pro_transform_flip_y")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.SwapVert,
                            contentDescription = "Flip Vertical",
                            tint = if (flipYActive) palette.accentPrimary else palette.textPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        // Access full Z/Skew/Pivot pad
        Surface(
            color = palette.cardBg,
            shape = uiConfig.buttonShape,
            border = BorderStroke(strokeWidth, palette.border),
            modifier = Modifier
                .fillMaxWidth()
                .clip(uiConfig.buttonShape)
                .clickable(onClick = onOpenFullPad)
                .testTag("pro_transform_open_full_pad")
        ) {
            Text(
                text = "Fine Pad (Z Depth • Skew • Pivot)",
                color = palette.textSecondary,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
            )
        }

        // Contextual Layer Customization (Shape Colors, Light Type/Color/Blending, Text Fonts, Blend Mode)
        when (targetClip.type) {
            ClipType.SHAPE -> {
                val sc = targetClip.shapeConfig ?: ShapeConfig()
                ShapeOptionsCard(
                    shapeConfig = sc,
                    blendMode = targetClip.blendMode,
                    onUpdateShapeConfig = { updated -> onUpdateShapeConfig(targetClip.id, updated) },
                    onUpdateBlendMode = { mode -> onUpdateBlendMode(targetClip.id, mode) }
                )
            }
            ClipType.LIGHT -> {
                val lc = targetClip.lightConfig ?: LightConfig()
                LightOptionsCard(
                    lightConfig = lc,
                    blendMode = targetClip.blendMode,
                    onUpdateLightConfig = { updated -> onUpdateLightConfig(targetClip.id, updated) },
                    onUpdateBlendMode = { mode -> onUpdateBlendMode(targetClip.id, mode) },
                    onOpenLightStudio = { onOpenLightStudio(targetClip.id) }
                )
            }
            ClipType.TEXT -> {
                val tc = targetClip.textConfig ?: TextConfig()
                Surface(
                    color = palette.surfaceVariant,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(strokeWidth, palette.border),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("pro_text_options_card")
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Typography & Style",
                            color = palette.textPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                        OutlinedTextField(
                            value = tc.text,
                            onValueChange = { onUpdateTextConfig(targetClip.id, tc.copy(text = it)) },
                            label = { Text("Caption Text", fontSize = 10.sp) },
                            singleLine = false,
                            maxLines = 3,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("pro_text_input")
                        )
                        FontPickerSection(
                            selectedFont = tc.fontChoice,
                            onSelectFont = { font -> onUpdateTextConfig(targetClip.id, tc.copy(fontChoice = font)) },
                            title = "Font",
                            tagPrefix = "pro_text_font",
                            compact = true
                        )
                        Color3DPickerSection(
                            materialColorHex = tc.textColor,
                            onMaterialColorChange = { onUpdateTextConfig(targetClip.id, tc.copy(textColor = it)) },
                            testTagPrefix = "pro_text_color"
                        )
                    }
                }
            }
            else -> {
                if (targetClip.type != ClipType.AUDIO && targetClip.type != ClipType.CAMERA && targetClip.type != ClipType.NULL_OBJECT) {
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text(
                            text = "Blending Mode",
                            color = palette.textSecondary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            items(ClipBlendMode.entries, key = { it.name }) { mode ->
                                val active = mode == targetClip.blendMode
                                Surface(
                                    color = if (active) palette.accentContainer else palette.cardBg,
                                    shape = uiConfig.chipShape,
                                    border = BorderStroke(strokeWidth, if (active) palette.accentPrimary else palette.border),
                                    modifier = Modifier
                                        .clip(uiConfig.chipShape)
                                        .clickable { onUpdateBlendMode(targetClip.id, mode) }
                                        .testTag("pro_clip_blend_${mode.name.lowercase()}")
                                ) {
                                    Text(
                                        text = mode.label,
                                        color = if (active) palette.onAccentContainer else palette.textSecondary,
                                        fontSize = 10.sp,
                                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    val field = editingField
    if (field != null) {
        val (titleText, labelText, resetLabel, resetAction) = when (field) {
            ProTransformEditField.POS_X -> Quad("Set Position X", "X Offset (px)", "Reset 0", { onSetPosition(0f, eval.positionY) })
            ProTransformEditField.POS_Y -> Quad("Set Position Y", "Y Offset (px)", "Reset 0", { onSetPosition(eval.positionX, 0f) })
            ProTransformEditField.SCALE_PCT -> Quad("Set Scale (%)", "Scale % (no upper limit)", "Reset 100%", { onSetScale(1.0f) })
            ProTransformEditField.ROTATION_DEG -> Quad("Set Rotation (°)", "Rotation Degrees (free spin)", "Reset 0°", { onSetRotation(0f) })
        }
        AlertDialog(
            onDismissRequest = { editingField = null },
            containerColor = palette.surface.copy(alpha = 1f),
            titleContentColor = palette.textPrimary,
            textContentColor = palette.textSecondary,
            title = { Text(titleText, color = palette.textPrimary) },
            text = {
                OutlinedTextField(
                    value = numericInputText,
                    onValueChange = { numericInputText = it },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                    label = { Text(labelText) }
                )
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TextButton(onClick = {
                        resetAction()
                        editingField = null
                    }) {
                        Text(resetLabel)
                    }
                    Button(onClick = {
                        val parsed = numericInputText.trim().toFloatOrNull()
                        if (parsed != null && parsed.isFinite()) {
                            when (field) {
                                ProTransformEditField.POS_X -> onSetPosition(parsed, eval.positionY)
                                ProTransformEditField.POS_Y -> onSetPosition(eval.positionX, parsed)
                                ProTransformEditField.SCALE_PCT -> onSetScale((parsed / 100f).coerceAtLeast(0.001f))
                                ProTransformEditField.ROTATION_DEG -> onSetRotation(parsed)
                            }
                        }
                        editingField = null
                    }) {
                        Text("Apply")
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { editingField = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

private data class Quad(
    val title: String,
    val label: String,
    val resetLabel: String,
    val resetAction: () -> Unit
)

@Composable
private fun ProAxisScrubPill(
    axis: String,
    value: Float,
    onDragDelta: (Float) -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = studioPalette()
    val uiConfig = studioUiConfig()
    val strokeWidth = uiConfig.uiStyle.borderWidthDp.dp

    Surface(
        color = palette.cardBg,
        shape = uiConfig.chipShape,
        border = BorderStroke(strokeWidth, palette.border),
        modifier = modifier
            .height(uiConfig.scaledDp(34f))
            .clip(uiConfig.chipShape)
            .pointerInput(axis) {
                detectHorizontalDragGestures { change, dragAmount ->
                    change.consume()
                    onDragDelta(dragAmount * 0.5f)
                }
            }
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = axis,
                color = palette.textMuted,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = String.format(Locale.US, "%.1f", value),
                color = palette.textPrimary,
                fontFamily = FontFamily.Monospace,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ProSliderWithBadge(
    label: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    badgeText: String,
    onValueChange: (Float) -> Unit,
    onBadgeClick: () -> Unit,
    tag: String,
    keyframeProperty: AnimatableProperty? = null,
    selectedClip: ClipItem? = null,
    currentTimeMs: Long = 0L,
    onToggleKeyframe: ((AnimatableProperty) -> Unit)? = null
) {
    val palette = studioPalette()
    val uiConfig = studioUiConfig()
    val strokeWidth = uiConfig.uiStyle.borderWidthDp.dp

    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            color = palette.textPrimary,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Slider(
                value = value.coerceIn(valueRange.start, valueRange.endInclusive),
                onValueChange = onValueChange,
                valueRange = valueRange,
                colors = SliderDefaults.colors(
                    thumbColor = palette.textPrimary,
                    activeTrackColor = palette.accentPrimary,
                    inactiveTrackColor = palette.border
                ),
                modifier = Modifier
                    .weight(1f)
                    .height(26.dp)
                    .testTag(tag)
            )
            Surface(
                color = palette.cardBg,
                shape = uiConfig.chipShape,
                border = BorderStroke(strokeWidth, palette.border),
                modifier = Modifier
                    .width(56.dp)
                    .clip(uiConfig.chipShape)
                    .clickable(onClick = onBadgeClick)
                    .testTag("${tag}_badge")
            ) {
                Box(
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 5.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = badgeText,
                        color = palette.textPrimary,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (keyframeProperty != null) {
                GradingKeyframeDiamondButton(
                    property = keyframeProperty,
                    selectedClip = selectedClip,
                    currentTimeMs = currentTimeMs,
                    onToggleKeyframe = onToggleKeyframe
                )
            }
        }
    }
}

@Composable
private fun ProEffectsTab(
    targetClip: ClipItem?,
    clipDurationMs: Long,
    clipPlayheadOffsetMs: Long,
    onBrowseEffects: () -> Unit,
    onUpdateEffect: (com.kidgamer0022.supernova.model.VideoEffect) -> Unit,
    onDeleteEffect: (String) -> Unit,
    onMoveEffectOrder: (String, Boolean) -> Unit,
    onMoveEffectWindow: (String, Long, Long?) -> Unit
) {
    val palette = studioPalette()
    val uiConfig = studioUiConfig()
    val strokeWidth = uiConfig.uiStyle.borderWidthDp.dp
    val effects = targetClip?.effects.orEmpty()
    val fxColorSwatches = remember {
        listOf(
            0xFFFFFFFFL,
            0xFF00E5FFL,
            0xFFFFB020L,
            0xFFD580FFL,
            0xFF10E878L,
            0xFFFF4D6DL
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Effects (${effects.size})",
                color = palette.textPrimary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
            Button(
                onClick = onBrowseEffects,
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.accentPrimary,
                    contentColor = palette.onAccentPrimary
                ),
                shape = uiConfig.buttonShape,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                modifier = Modifier
                    .height(uiConfig.scaledDp(32f))
                    .testTag("pro_inspector_browse_fx")
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(4.dp))
                Text("Effects Library", fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }

        if (effects.isEmpty()) {
            Surface(
                color = palette.cardBg,
                shape = uiConfig.cardShape,
                border = BorderStroke(strokeWidth, palette.border),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onBrowseEffects)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = null,
                        tint = palette.accentPrimary,
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = if (targetClip == null) "Select a clip or tap Effects Library"
                        else "No effects on '${targetClip.title}'",
                        color = palette.textPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Tap Effects Library to add FX, glow, glitch, blur or backgrounds.",
                        color = palette.textSecondary,
                        fontSize = 10.sp
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxWidth().weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                itemsIndexed(effects, key = { _, fx -> fx.id }) { idx, fx ->
                    var showOptions by remember(fx.id) { mutableStateOf(false) }
                    val fxAccent = if (fx.colorHex != 0L) Color(fx.colorHex) else palette.accentPrimary
                    val preset = remember(fx.presetId) { fx.presetId?.let { EffectCatalog.findById(it) } }
                    val canMoveUp = idx > 0
                    val canMoveDown = idx < effects.lastIndex

                    Surface(
                        color = palette.cardBg,
                        shape = uiConfig.cardShape,
                        border = BorderStroke(
                            strokeWidth,
                            if (fx.isEnabled) fxAccent.copy(alpha = 0.55f) else palette.border
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = fx.effectiveName,
                                        color = palette.textPrimary,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = fx.effectiveCategory,
                                        color = palette.textMuted,
                                        fontSize = 9.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    if (preset != null) {
                                        IconButton(
                                            onClick = {
                                                onUpdateEffect(
                                                    fx.copy(
                                                        intensity = preset.defaultIntensity,
                                                        speed = preset.defaultSpeed,
                                                        paramA = preset.defaultParamA,
                                                        paramB = preset.defaultParamB,
                                                        colorHex = preset.defaultColorHex,
                                                        paramC = preset.defaultParamC,
                                                        secondaryColorHex = preset.defaultSecondaryColorHex,
                                                        variantEnabled = preset.defaultVariantEnabled,
                                                        depthTiltX = preset.defaultDepthTiltX,
                                                        depthTiltY = preset.defaultDepthTiltY,
                                                        depthExtrusion = preset.defaultDepthExtrusion,
                                                        depthSlices = preset.defaultDepthSlices,
                                                        depthPerspective = preset.defaultDepthPerspective,
                                                        depthRimLight = preset.defaultDepthRimLight,
                                                        depthShadowStrength = preset.defaultDepthShadowStrength,
                                                        depthAutoOrbit = preset.defaultDepthAutoOrbit,
                                                        copyBgMirrorCount = preset.defaultCopyBgMirrorCount,
                                                        copyBgLayoutMode = preset.defaultCopyBgLayoutMode,
                                                        copyBgSpread = preset.defaultCopyBgSpread,
                                                        copyBgScaleStep = preset.defaultCopyBgScaleStep,
                                                        copyBgAngleDeg = preset.defaultCopyBgAngleDeg,
                                                        copyBgOpacityDecay = preset.defaultCopyBgOpacityDecay,
                                                        copyBgFlipAlternate = preset.defaultCopyBgFlipAlternate,
                                                        copyBgTintMix = preset.defaultCopyBgTintMix
                                                    )
                                                )
                                            },
                                            modifier = Modifier
                                                .size(26.dp)
                                                .testTag("pro_fx_reset_${fx.id}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.RestartAlt,
                                                contentDescription = "Reset ${fx.effectiveName}",
                                                tint = palette.textSecondary,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                    }

                                    Surface(
                                        color = if (showOptions) palette.accentContainer else palette.surfaceVariant,
                                        shape = uiConfig.chipShape,
                                        border = BorderStroke(strokeWidth, if (showOptions) palette.accentPrimary else palette.border),
                                        modifier = Modifier
                                            .clip(uiConfig.chipShape)
                                            .clickable { showOptions = !showOptions }
                                            .testTag("pro_fx_options_toggle_${fx.id}")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            Text(
                                                text = "Options",
                                                color = if (showOptions) palette.onAccentContainer else palette.textSecondary,
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            Icon(
                                                imageVector = if (showOptions) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                                contentDescription = "Toggle Effect Options",
                                                tint = if (showOptions) palette.onAccentContainer else palette.textSecondary,
                                                modifier = Modifier.size(12.dp)
                                            )
                                        }
                                    }

                                    Switch(
                                        checked = fx.isEnabled,
                                        onCheckedChange = { onUpdateEffect(fx.copy(isEnabled = it)) },
                                        colors = SwitchDefaults.colors(
                                            checkedThumbColor = palette.onAccentPrimary,
                                            checkedTrackColor = palette.accentPrimary
                                        ),
                                        modifier = Modifier.height(22.dp)
                                    )
                                    IconButton(
                                        onClick = { onDeleteEffect(fx.id) },
                                        modifier = Modifier.size(26.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Delete,
                                            contentDescription = "Remove ${fx.effectiveName}",
                                            tint = palette.danger,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                }
                            }

                            ProSliderWithBadge(
                                label = "Mix",
                                value = fx.intensity.coerceIn(0f, 1f),
                                valueRange = 0f..1f,
                                badgeText = "${(fx.intensity * 100f).roundToInt()}%",
                                onValueChange = { onUpdateEffect(fx.copy(intensity = it)) },
                                onBadgeClick = { onUpdateEffect(fx.copy(intensity = preset?.defaultIntensity ?: 0.7f)) },
                                tag = "pro_fx_intensity_${fx.id}"
                            )

                            if (showOptions) {
                                HorizontalDivider(color = palette.divider)

                                ProSliderWithBadge(
                                    label = "Speed",
                                    value = fx.speed.coerceIn(0.1f, 3.0f),
                                    valueRange = 0.1f..3.0f,
                                    badgeText = String.format(Locale.US, "%.1fx", fx.speed),
                                    onValueChange = { onUpdateEffect(fx.copy(speed = it)) },
                                    onBadgeClick = { onUpdateEffect(fx.copy(speed = preset?.defaultSpeed ?: 1.0f)) },
                                    tag = "pro_fx_speed_${fx.id}"
                                )

                                ProSliderWithBadge(
                                    label = fx.paramALabel,
                                    value = fx.paramA.coerceIn(0f, 1f),
                                    valueRange = 0f..1f,
                                    badgeText = "${(fx.paramA * 100f).roundToInt()}%",
                                    onValueChange = { onUpdateEffect(fx.copy(paramA = it)) },
                                    onBadgeClick = { onUpdateEffect(fx.copy(paramA = preset?.defaultParamA ?: 0.5f)) },
                                    tag = "pro_fx_param_a_${fx.id}"
                                )

                                ProSliderWithBadge(
                                    label = fx.paramBLabel,
                                    value = fx.paramB.coerceIn(0f, 1f),
                                    valueRange = 0f..1f,
                                    badgeText = "${(fx.paramB * 100f).roundToInt()}%",
                                    onValueChange = { onUpdateEffect(fx.copy(paramB = it)) },
                                    onBadgeClick = { onUpdateEffect(fx.copy(paramB = preset?.defaultParamB ?: 0.5f)) },
                                    tag = "pro_fx_param_b_${fx.id}"
                                )

                                ProSliderWithBadge(
                                    label = fx.paramCLabel,
                                    value = fx.paramC.coerceIn(0f, 1f),
                                    valueRange = 0f..1f,
                                    badgeText = "${(fx.paramC * 100f).roundToInt()}%",
                                    onValueChange = { onUpdateEffect(fx.copy(paramC = it)) },
                                    onBadgeClick = { onUpdateEffect(fx.copy(paramC = preset?.defaultParamC ?: 0.5f)) },
                                    tag = "pro_fx_param_c_${fx.id}"
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = fx.variantLabel,
                                        color = palette.textSecondary,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                    Switch(
                                        checked = fx.variantEnabled,
                                        onCheckedChange = { onUpdateEffect(fx.copy(variantEnabled = it)) },
                                        colors = SwitchDefaults.colors(
                                            checkedThumbColor = fxAccent,
                                            checkedTrackColor = fxAccent.copy(alpha = 0.30f)
                                        ),
                                        modifier = Modifier
                                            .height(22.dp)
                                            .testTag("pro_fx_variant_${fx.id}")
                                    )
                                }

                                if (fx.effectiveKernel == EffectKernel.DEPTH_3D_EXTRUDE) {
                                    HorizontalDivider(color = palette.divider)
                                    Text(
                                        text = "3D Depth Controls",
                                        color = palette.accentPrimary,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    ProSliderWithBadge(
                                        label = "Pitch (X Tilt)",
                                        value = fx.depthTiltX,
                                        valueRange = -65f..65f,
                                        badgeText = "${fx.depthTiltX.roundToInt()}°",
                                        onValueChange = { onUpdateEffect(fx.copy(depthTiltX = it)) },
                                        onBadgeClick = { onUpdateEffect(fx.copy(depthTiltX = preset?.defaultDepthTiltX ?: 14f)) },
                                        tag = "pro_fx_3d_pitch_${fx.id}"
                                    )
                                    ProSliderWithBadge(
                                        label = "Yaw (Y Tilt)",
                                        value = fx.depthTiltY,
                                        valueRange = -65f..65f,
                                        badgeText = "${fx.depthTiltY.roundToInt()}°",
                                        onValueChange = { onUpdateEffect(fx.copy(depthTiltY = it)) },
                                        onBadgeClick = { onUpdateEffect(fx.copy(depthTiltY = preset?.defaultDepthTiltY ?: -20f)) },
                                        tag = "pro_fx_3d_yaw_${fx.id}"
                                    )
                                    ProSliderWithBadge(
                                        label = "Extrude Depth",
                                        value = fx.depthExtrusion,
                                        valueRange = 0.05f..1.50f,
                                        badgeText = String.format(Locale.US, "%.2fx", fx.depthExtrusion),
                                        onValueChange = { onUpdateEffect(fx.copy(depthExtrusion = it)) },
                                        onBadgeClick = { onUpdateEffect(fx.copy(depthExtrusion = preset?.defaultDepthExtrusion ?: 0.65f)) },
                                        tag = "pro_fx_3d_extrude_${fx.id}"
                                    )
                                    ProSliderWithBadge(
                                        label = "Depth Slices",
                                        value = fx.depthSlices.toFloat(),
                                        valueRange = 4f..28f,
                                        badgeText = "${fx.depthSlices}",
                                        onValueChange = { onUpdateEffect(fx.copy(depthSlices = it.roundToInt().coerceIn(4, 28))) },
                                        onBadgeClick = { onUpdateEffect(fx.copy(depthSlices = preset?.defaultDepthSlices ?: 14)) },
                                        tag = "pro_fx_3d_slices_${fx.id}"
                                    )
                                    ProSliderWithBadge(
                                        label = "Perspective FOV",
                                        value = fx.depthPerspective,
                                        valueRange = 0.05f..1.0f,
                                        badgeText = "${(fx.depthPerspective * 100f).roundToInt()}%",
                                        onValueChange = { onUpdateEffect(fx.copy(depthPerspective = it)) },
                                        onBadgeClick = { onUpdateEffect(fx.copy(depthPerspective = preset?.defaultDepthPerspective ?: 0.55f)) },
                                        tag = "pro_fx_3d_fov_${fx.id}"
                                    )
                                    ProSliderWithBadge(
                                        label = "Rim Light Glow",
                                        value = fx.depthRimLight,
                                        valueRange = 0f..1f,
                                        badgeText = "${(fx.depthRimLight * 100f).roundToInt()}%",
                                        onValueChange = { onUpdateEffect(fx.copy(depthRimLight = it)) },
                                        onBadgeClick = { onUpdateEffect(fx.copy(depthRimLight = preset?.defaultDepthRimLight ?: 0.6f)) },
                                        tag = "pro_fx_3d_rim_${fx.id}"
                                    )
                                    ProSliderWithBadge(
                                        label = "Cast Shadow",
                                        value = fx.depthShadowStrength,
                                        valueRange = 0f..1f,
                                        badgeText = "${(fx.depthShadowStrength * 100f).roundToInt()}%",
                                        onValueChange = { onUpdateEffect(fx.copy(depthShadowStrength = it)) },
                                        onBadgeClick = { onUpdateEffect(fx.copy(depthShadowStrength = preset?.defaultDepthShadowStrength ?: 0.55f)) },
                                        tag = "pro_fx_3d_shadow_${fx.id}"
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "Auto-Orbit 3D",
                                            color = palette.textSecondary,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Medium
                                        )
                                        Switch(
                                            checked = fx.depthAutoOrbit,
                                            onCheckedChange = { onUpdateEffect(fx.copy(depthAutoOrbit = it)) },
                                            colors = SwitchDefaults.colors(
                                                checkedThumbColor = fxAccent,
                                                checkedTrackColor = fxAccent.copy(alpha = 0.30f)
                                            ),
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .testTag("pro_fx_3d_orbit_${fx.id}")
                                        )
                                    }
                                }

                                if (fx.effectiveKernel == EffectKernel.COPY_BACKGROUND) {
                                    HorizontalDivider(color = palette.divider)
                                    Text(
                                        text = "Copy Background Mirror Controls",
                                        color = palette.accentPrimary,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )

                                    val layoutModes = listOf("Flip H", "Flip V", "Quad", "Radial", "Stack", "Tiled")
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        layoutModes.forEach { mode ->
                                            val isSel = fx.copyBgLayoutMode == mode
                                            Surface(
                                                shape = uiConfig.chipShape,
                                                color = if (isSel) palette.accentPrimary else palette.surfaceVariant,
                                                border = BorderStroke(1.dp, if (isSel) palette.accentPrimary else palette.border),
                                                modifier = Modifier
                                                    .clip(uiConfig.chipShape)
                                                    .clickable { onUpdateEffect(fx.copy(copyBgLayoutMode = mode)) }
                                                    .testTag("pro_fx_copy_bg_mode_${fx.id}_$mode")
                                            ) {
                                                Text(
                                                    text = mode,
                                                    color = if (isSel) palette.onAccentPrimary else palette.textPrimary,
                                                    fontSize = 10.sp,
                                                    fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal,
                                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                                )
                                            }
                                        }
                                    }

                                    ProSliderWithBadge(
                                        label = "Mirrors",
                                        value = fx.copyBgMirrorCount.toFloat(),
                                        valueRange = 1f..12f,
                                        badgeText = "${fx.copyBgMirrorCount}",
                                        onValueChange = { onUpdateEffect(fx.copy(copyBgMirrorCount = it.roundToInt().coerceIn(1, 12))) },
                                        onBadgeClick = { onUpdateEffect(fx.copy(copyBgMirrorCount = preset?.defaultCopyBgMirrorCount ?: 2)) },
                                        tag = "pro_fx_copy_bg_mirrors_${fx.id}"
                                    )

                                    ProSliderWithBadge(
                                        label = "Spread",
                                        value = fx.copyBgSpread,
                                        valueRange = 0f..1.80f,
                                        badgeText = String.format(Locale.US, "%.2f", fx.copyBgSpread),
                                        onValueChange = { onUpdateEffect(fx.copy(copyBgSpread = it)) },
                                        onBadgeClick = { onUpdateEffect(fx.copy(copyBgSpread = preset?.defaultCopyBgSpread ?: 0.55f)) },
                                        tag = "pro_fx_copy_bg_spread_${fx.id}"
                                    )

                                    ProSliderWithBadge(
                                        label = "Mirror Scale",
                                        value = fx.copyBgScaleStep,
                                        valueRange = 0.25f..1.60f,
                                        badgeText = String.format(Locale.US, "%.2fx", fx.copyBgScaleStep),
                                        onValueChange = { onUpdateEffect(fx.copy(copyBgScaleStep = it)) },
                                        onBadgeClick = { onUpdateEffect(fx.copy(copyBgScaleStep = preset?.defaultCopyBgScaleStep ?: 0.90f)) },
                                        tag = "pro_fx_copy_bg_scale_${fx.id}"
                                    )

                                    ProSliderWithBadge(
                                        label = "Angle",
                                        value = fx.copyBgAngleDeg,
                                        valueRange = -180f..180f,
                                        badgeText = "${fx.copyBgAngleDeg.roundToInt()}°",
                                        onValueChange = { onUpdateEffect(fx.copy(copyBgAngleDeg = it)) },
                                        onBadgeClick = { onUpdateEffect(fx.copy(copyBgAngleDeg = 0f)) },
                                        tag = "pro_fx_copy_bg_angle_${fx.id}"
                                    )

                                    ProSliderWithBadge(
                                        label = "Mirror Opacity",
                                        value = fx.copyBgOpacityDecay,
                                        valueRange = 0.10f..1.0f,
                                        badgeText = "${(fx.copyBgOpacityDecay * 100f).roundToInt()}%",
                                        onValueChange = { onUpdateEffect(fx.copy(copyBgOpacityDecay = it)) },
                                        onBadgeClick = { onUpdateEffect(fx.copy(copyBgOpacityDecay = preset?.defaultCopyBgOpacityDecay ?: 0.68f)) },
                                        tag = "pro_fx_copy_bg_opacity_${fx.id}"
                                    )

                                    ProSliderWithBadge(
                                        label = "Backdrop Tint",
                                        value = fx.copyBgTintMix,
                                        valueRange = 0f..1f,
                                        badgeText = "${(fx.copyBgTintMix * 100f).roundToInt()}%",
                                        onValueChange = { onUpdateEffect(fx.copy(copyBgTintMix = it)) },
                                        onBadgeClick = { onUpdateEffect(fx.copy(copyBgTintMix = preset?.defaultCopyBgTintMix ?: 0.24f)) },
                                        tag = "pro_fx_copy_bg_tint_${fx.id}"
                                    )

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "Flip Alternate",
                                            color = palette.textSecondary,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Medium
                                        )
                                        Switch(
                                            checked = fx.copyBgFlipAlternate,
                                            onCheckedChange = { onUpdateEffect(fx.copy(copyBgFlipAlternate = it)) },
                                            colors = SwitchDefaults.colors(
                                                checkedThumbColor = fxAccent,
                                                checkedTrackColor = fxAccent.copy(alpha = 0.30f)
                                            ),
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .testTag("pro_fx_copy_bg_flip_${fx.id}")
                                        )
                                    }
                                }

                                // Primary Tint Swatches
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                                ) {
                                    Text(
                                        text = "Color",
                                        color = palette.textMuted,
                                        fontSize = 10.sp,
                                        modifier = Modifier.width(42.dp)
                                    )
                                    fxColorSwatches.forEach { hex ->
                                        val isSelected = fx.colorHex == hex
                                        Surface(
                                            shape = CircleShape,
                                            color = Color(hex),
                                            border = BorderStroke(
                                                if (isSelected) 2.dp else 1.dp,
                                                if (isSelected) palette.accentPrimary else palette.border
                                            ),
                                            modifier = Modifier
                                                .size(20.dp)
                                                .clip(CircleShape)
                                                .clickable { onUpdateEffect(fx.copy(colorHex = hex)) }
                                                .testTag("pro_fx_color_${fx.id}_${hex.toString(16)}")
                                        ) {}
                                    }
                                }

                                if (fx.supportsSecondaryColor) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                                    ) {
                                        Text(
                                            text = "Tint 2",
                                            color = palette.textMuted,
                                            fontSize = 10.sp,
                                            modifier = Modifier.width(42.dp)
                                        )
                                        fxColorSwatches.forEach { hex ->
                                            val isSelected = fx.secondaryColorHex == hex
                                            Surface(
                                                shape = CircleShape,
                                                color = Color(hex),
                                                border = BorderStroke(
                                                    if (isSelected) 2.dp else 1.dp,
                                                    if (isSelected) palette.accentPrimary else palette.border
                                                ),
                                                modifier = Modifier
                                                    .size(20.dp)
                                                    .clip(CircleShape)
                                                    .clickable { onUpdateEffect(fx.copy(secondaryColorHex = hex)) }
                                                    .testTag("pro_fx_secondary_color_${fx.id}_${hex.toString(16)}")
                                            ) {}
                                        }
                                    }
                                }

                                // Stack Order & Window Timing Card
                                Surface(
                                    color = palette.surfaceVariant,
                                    shape = uiConfig.buttonShape,
                                    border = BorderStroke(strokeWidth, palette.divider),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "Stack Order & Timing",
                                                color = palette.textPrimary,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                                IconButton(
                                                    onClick = { onMoveEffectOrder(fx.id, true) },
                                                    enabled = canMoveUp,
                                                    modifier = Modifier
                                                        .size(26.dp)
                                                        .testTag("pro_fx_move_up_${fx.id}")
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.ArrowUpward,
                                                        contentDescription = "Move Effect Up",
                                                        tint = if (canMoveUp) fxAccent else palette.textMuted.copy(alpha = 0.35f),
                                                        modifier = Modifier.size(14.dp)
                                                    )
                                                }
                                                IconButton(
                                                    onClick = { onMoveEffectOrder(fx.id, false) },
                                                    enabled = canMoveDown,
                                                    modifier = Modifier
                                                        .size(26.dp)
                                                        .testTag("pro_fx_move_down_${fx.id}")
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.ArrowDownward,
                                                        contentDescription = "Move Effect Down",
                                                        tint = if (canMoveDown) fxAccent else palette.textMuted.copy(alpha = 0.35f),
                                                        modifier = Modifier.size(14.dp)
                                                    )
                                                }
                                            }
                                        }

                                        val safeClipDur = clipDurationMs.coerceAtLeast(1000L)
                                        val maxStart = maxOf((safeClipDur - 300L).coerceAtLeast(300L), 120_000L)
                                        val startOffsetSec = fx.startOffsetMs.coerceIn(0L, maxStart) / 1000f
                                        ProSliderWithBadge(
                                            label = "Start",
                                            value = fx.startOffsetMs.coerceIn(0L, maxStart).toFloat(),
                                            valueRange = 0f..maxStart.toFloat(),
                                            badgeText = String.format(Locale.US, "%.1fs", startOffsetSec),
                                            onValueChange = { newStart ->
                                                onMoveEffectWindow(fx.id, newStart.toLong(), fx.durationMs)
                                            },
                                            onBadgeClick = {
                                                onMoveEffectWindow(fx.id, 0L, fx.durationMs)
                                            },
                                            tag = "pro_fx_start_${fx.id}"
                                        )

                                        val customSpanActive = fx.durationMs != null
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Surface(
                                                color = fxAccent.copy(alpha = 0.16f),
                                                shape = uiConfig.chipShape,
                                                border = BorderStroke(strokeWidth, fxAccent.copy(alpha = 0.5f)),
                                                modifier = Modifier
                                                    .clip(uiConfig.chipShape)
                                                    .clickable {
                                                        val clampedTarget = clipPlayheadOffsetMs.coerceIn(0L, maxStart)
                                                        onMoveEffectWindow(fx.id, clampedTarget, fx.durationMs)
                                                    }
                                                    .testTag("pro_fx_playhead_${fx.id}")
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.MyLocation,
                                                        contentDescription = "Move Effect to Playhead",
                                                        tint = fxAccent,
                                                        modifier = Modifier.size(12.dp)
                                                    )
                                                    Text(
                                                        text = "To Playhead",
                                                        color = fxAccent,
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.SemiBold
                                                    )
                                                }
                                            }

                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Text(
                                                    text = if (customSpanActive) "Custom" else "Full Clip",
                                                    color = palette.textSecondary,
                                                    fontSize = 10.sp
                                                )
                                                Switch(
                                                    checked = customSpanActive,
                                                    onCheckedChange = { useCustom ->
                                                        val nextDur = if (useCustom) {
                                                            (safeClipDur - fx.startOffsetMs).coerceIn(500L, safeClipDur)
                                                        } else {
                                                            null
                                                        }
                                                        onMoveEffectWindow(fx.id, fx.startOffsetMs, nextDur)
                                                    },
                                                    modifier = Modifier
                                                        .height(20.dp)
                                                        .testTag("pro_fx_span_toggle_${fx.id}")
                                                )
                                            }
                                        }

                                        if (customSpanActive) {
                                            val currentSpan = fx.durationMs ?: (safeClipDur - fx.startOffsetMs).coerceAtLeast(400L)
                                            val spanMax = maxOf(safeClipDur - fx.startOffsetMs, currentSpan + 10_000L, 60_000L).coerceAtLeast(400L)
                                            ProSliderWithBadge(
                                                label = "Length",
                                                value = currentSpan.toFloat(),
                                                valueRange = 300f..spanMax.toFloat(),
                                                badgeText = String.format(Locale.US, "%.1fs", currentSpan / 1000f),
                                                onValueChange = { newDur ->
                                                    onMoveEffectWindow(fx.id, fx.startOffsetMs, newDur.toLong())
                                                },
                                                onBadgeClick = {
                                                    onMoveEffectWindow(fx.id, fx.startOffsetMs, spanMax)
                                                },
                                                tag = "pro_fx_length_${fx.id}"
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProQuickAdjustTab(
    settings: ColorGradingSettings,
    targetLabel: String,
    selectedClip: ClipItem? = null,
    currentTimeMs: Long = 0L,
    onToggleKeyframe: ((AnimatableProperty) -> Unit)? = null,
    onUpdateSettings: (ColorGradingSettings) -> Unit,
    onOpenFilters: () -> Unit,
    onOpenAiColorist: () -> Unit,
    onOpenFullWheels: () -> Unit
) {
    val palette = studioPalette()
    val uiConfig = studioUiConfig()
    val strokeWidth = uiConfig.uiStyle.borderWidthDp.dp
    val liveSettings = remember(settings, selectedClip, currentTimeMs) {
        selectedClip?.let { KeyframeEvaluator.evaluateColorGrading(it, settings, currentTimeMs) } ?: settings
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = targetLabel,
                color = palette.textSecondary,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            IconButton(
                onClick = { onUpdateSettings(ColorGradingSettings()) },
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("pro_adjust_reset_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = "Reset Adjustments",
                    tint = palette.textSecondary,
                    modifier = Modifier.size(15.dp)
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Surface(
                color = palette.cardBg,
                shape = uiConfig.buttonShape,
                border = BorderStroke(strokeWidth, palette.border),
                modifier = Modifier
                    .weight(1f)
                    .clip(uiConfig.buttonShape)
                    .clickable(onClick = onOpenFilters)
                    .testTag("pro_adjust_filters_btn")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(Icons.Default.FilterVintage, contentDescription = null, tint = palette.accentPrimary, modifier = Modifier.size(13.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Filters", color = palette.textPrimary, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                }
            }
            Surface(
                color = palette.accentContainer,
                shape = uiConfig.buttonShape,
                border = BorderStroke(strokeWidth, palette.accentPrimary.copy(alpha = 0.65f)),
                modifier = Modifier
                    .weight(1f)
                    .clip(uiConfig.buttonShape)
                    .clickable(onClick = onOpenAiColorist)
                    .testTag("pro_adjust_ai_color_btn")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = palette.accentPrimary, modifier = Modifier.size(13.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("AI Color", color = palette.onAccentContainer, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        ProSliderWithBadge(
            label = "Opacity",
            value = liveSettings.opacity.coerceIn(0f, 1f),
            valueRange = 0f..1f,
            badgeText = "${(liveSettings.opacity.coerceIn(0f, 1f) * 100f).roundToInt()}%",
            onValueChange = { onUpdateSettings(liveSettings.copy(opacity = it.coerceIn(0f, 1f))) },
            onBadgeClick = { onUpdateSettings(liveSettings.copy(opacity = 1.0f)) },
            tag = "pro_adjust_opacity",
            keyframeProperty = AnimatableProperty.GRADE_OPACITY,
            selectedClip = selectedClip,
            currentTimeMs = currentTimeMs,
            onToggleKeyframe = onToggleKeyframe
        )
        ProSliderWithBadge(
            label = "Exposure",
            value = liveSettings.exposure.coerceIn(-2f, 2f),
            valueRange = -2f..2f,
            badgeText = String.format(Locale.US, "%+.1f", liveSettings.exposure),
            onValueChange = { onUpdateSettings(liveSettings.copy(exposure = it)) },
            onBadgeClick = { onUpdateSettings(liveSettings.copy(exposure = 0f)) },
            tag = "pro_adjust_exposure",
            keyframeProperty = AnimatableProperty.GRADE_EXPOSURE,
            selectedClip = selectedClip,
            currentTimeMs = currentTimeMs,
            onToggleKeyframe = onToggleKeyframe
        )
        ProSliderWithBadge(
            label = "Contrast",
            value = liveSettings.contrast.coerceIn(0.5f, 2.0f),
            valueRange = 0.5f..2.0f,
            badgeText = "${(liveSettings.contrast * 100f).roundToInt()}%",
            onValueChange = { onUpdateSettings(liveSettings.copy(contrast = it)) },
            onBadgeClick = { onUpdateSettings(liveSettings.copy(contrast = 1.0f)) },
            tag = "pro_adjust_contrast",
            keyframeProperty = AnimatableProperty.GRADE_CONTRAST,
            selectedClip = selectedClip,
            currentTimeMs = currentTimeMs,
            onToggleKeyframe = onToggleKeyframe
        )
        ProSliderWithBadge(
            label = "Saturation",
            value = liveSettings.saturation.coerceIn(0f, 2.0f),
            valueRange = 0f..2.0f,
            badgeText = "${(liveSettings.saturation * 100f).roundToInt()}%",
            onValueChange = { onUpdateSettings(liveSettings.copy(saturation = it)) },
            onBadgeClick = { onUpdateSettings(liveSettings.copy(saturation = 1.0f)) },
            tag = "pro_adjust_saturation",
            keyframeProperty = AnimatableProperty.GRADE_SATURATION,
            selectedClip = selectedClip,
            currentTimeMs = currentTimeMs,
            onToggleKeyframe = onToggleKeyframe
        )
        ProSliderWithBadge(
            label = "Temperature",
            value = liveSettings.temperature.coerceIn(-100f, 100f),
            valueRange = -100f..100f,
            badgeText = "${liveSettings.temperature.roundToInt()}",
            onValueChange = { onUpdateSettings(liveSettings.copy(temperature = it)) },
            onBadgeClick = { onUpdateSettings(liveSettings.copy(temperature = 0f)) },
            tag = "pro_adjust_temp",
            keyframeProperty = AnimatableProperty.GRADE_TEMPERATURE,
            selectedClip = selectedClip,
            currentTimeMs = currentTimeMs,
            onToggleKeyframe = onToggleKeyframe
        )
        ProSliderWithBadge(
            label = "Shadows",
            value = liveSettings.shadows.coerceIn(-100f, 100f),
            valueRange = -100f..100f,
            badgeText = "${liveSettings.shadows.roundToInt()}",
            onValueChange = { onUpdateSettings(liveSettings.copy(shadows = it)) },
            onBadgeClick = { onUpdateSettings(liveSettings.copy(shadows = 0f)) },
            tag = "pro_adjust_shadows",
            keyframeProperty = AnimatableProperty.GRADE_SHADOWS,
            selectedClip = selectedClip,
            currentTimeMs = currentTimeMs,
            onToggleKeyframe = onToggleKeyframe
        )

        Surface(
            color = palette.cardBg,
            shape = uiConfig.buttonShape,
            border = BorderStroke(strokeWidth, palette.border),
            modifier = Modifier
                .fillMaxWidth()
                .clip(uiConfig.buttonShape)
                .clickable(onClick = onOpenFullWheels)
                .testTag("pro_adjust_full_wheels")
        ) {
            Text(
                text = "3-Way Wheels, Curves & LUTs →",
                color = palette.textSecondary,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
            )
        }
    }
}

@Composable
private fun ProEmptyInspectorState(message: String) {
    val palette = studioPalette()
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = message,
            color = palette.textMuted,
            fontSize = 12.sp
        )
    }
}
