package com.kidgamer0022.supernova.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.LinkOff
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kidgamer0022.supernova.engine.KeyframeEvaluator
import com.kidgamer0022.supernova.model.AnimatableProperty
import com.kidgamer0022.supernova.model.ClipItem
import com.kidgamer0022.supernova.model.TransformState
import com.kidgamer0022.supernova.ui.theme.studioPalette
import java.util.Locale
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin
import kotlin.math.tan

enum class TransformPadMode(val label: String) {
    MOVE("Move"),
    ROTATE("Rotate"),
    SCALE("Scale"),
    SKEW("Transform")
}

private enum class MoveSubAxis {
    XY,
    Z
}

private class WorkingTransformHolder(var value: TransformState)

@Composable
fun MoveTransformPanel(
    selectedClip: ClipItem?,
    currentTimeMs: Long,
    onSetMoveValues: (posX: Float, posY: Float, posZ: Float?) -> Unit,
    onSetRotationValue: (degrees: Float) -> Unit,
    onSetScaleValues: (scaleX: Float, scaleY: Float) -> Unit,
    onSetSkewValues: (skewX: Float, skewY: Float) -> Unit,
    onToggleKeyframe: (TransformPadMode) -> Unit,
    onResetMode: (TransformPadMode) -> Unit,
    onOpenTimeline: () -> Unit = {},
    modifier: Modifier = Modifier,
    onAdjustMoveDelta: ((dx: Float, dy: Float, dz: Float?) -> Unit)? = null,
    onAdjustRotationDelta: ((deltaDeg: Float) -> Unit)? = null,
    onAdjustScaleFactor: ((factorX: Float, factorY: Float, linked: Boolean) -> Unit)? = null,
    onAdjustSkewDelta: ((dSkewX: Float, dSkewY: Float) -> Unit)? = null,
    isScalePositionLocked: Boolean = false,
    onToggleScalePositionLock: () -> Unit = {},
    isZPositionLocked: Boolean = true,
    onToggleZPositionLock: () -> Unit = {},
    isRotatePositionLocked: Boolean = false,
    onToggleRotatePositionLock: () -> Unit = {}
) {
    val palette = studioPalette()
    var activeMode by remember { mutableStateOf(TransformPadMode.MOVE) }
    var inputMode by remember { mutableStateOf(TransformInputMode.DRAG) }
    var moveSubAxis by remember { mutableStateOf(MoveSubAxis.XY) }
    var isScaleLinked by remember { mutableStateOf(true) }
    var isDraggingPad by remember { mutableStateOf(false) }
    var lastTouchPos by remember { mutableStateOf<Offset?>(null) }

    if (selectedClip == null) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(Color.Transparent)
                .padding(20.dp)
                .testTag("move_transform_empty_state"),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MoveTransformCrossGlyph(
                    color = palette.accentPrimary.copy(alpha = 0.7f),
                    modifier = Modifier.size(34.dp)
                )
                Text(
                    text = "Select a layer on the timeline to slide, rotate, scale, or transform it",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textSecondary,
                    textAlign = TextAlign.Center
                )
                Button(
                    onClick = onOpenTimeline,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.accentPrimary,
                        contentColor = palette.onAccentPrimary
                    ),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("Open Timeline", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            }
        }
        return
    }

    val evaluated = KeyframeEvaluator.evaluateClipTransform(selectedClip, currentTimeMs)
    val latestEvaluated by rememberUpdatedState(evaluated)
    val latestMode by rememberUpdatedState(activeMode)
    val latestMoveSubAxis by rememberUpdatedState(moveSubAxis)
    val latestScaleLinked by rememberUpdatedState(isScaleLinked)
    val latestOnSetMoveValues by rememberUpdatedState(onSetMoveValues)
    val latestOnSetRotationValue by rememberUpdatedState(onSetRotationValue)
    val latestOnSetScaleValues by rememberUpdatedState(onSetScaleValues)
    val latestOnSetSkewValues by rememberUpdatedState(onSetSkewValues)
    val latestAdjustMoveDelta by rememberUpdatedState(onAdjustMoveDelta)
    val latestAdjustRotationDelta by rememberUpdatedState(onAdjustRotationDelta)
    val latestAdjustScaleFactor by rememberUpdatedState(onAdjustScaleFactor)
    val latestAdjustSkewDelta by rememberUpdatedState(onAdjustSkewDelta)
    val workingTransform = remember(selectedClip.id) { WorkingTransformHolder(evaluated) }
    SideEffect {
        if (!isDraggingPad) {
            workingTransform.value = evaluated
        }
    }

    val applyMoveDelta: (Float, Float, Float?) -> Unit = { dx, dy, dz ->
        val adjust = latestAdjustMoveDelta
        if (adjust != null) {
            adjust(dx, dy, dz)
        } else {
            val cur = workingTransform.value
            val lockXy = isZPositionLocked && dz != null && abs(dz) > 0.001f
            val nextX = if (lockXy) cur.positionX else AnimatableProperty.POSITION_X.sanitizeValue(cur.positionX + dx)
            val nextY = if (lockXy) cur.positionY else AnimatableProperty.POSITION_Y.sanitizeValue(cur.positionY + dy)
            val nextZ = dz?.let { AnimatableProperty.POSITION_Z.sanitizeValue(cur.positionZ + it) }
            workingTransform.value = cur.copy(
                positionX = nextX,
                positionY = nextY,
                positionZ = nextZ ?: cur.positionZ
            )
            latestOnSetMoveValues(nextX, nextY, nextZ)
        }
    }

    val applyRotationDelta: (Float) -> Unit = { deltaDeg ->
        val adjust = latestAdjustRotationDelta
        if (adjust != null) {
            adjust(deltaDeg)
        } else {
            val cur = workingTransform.value
            val nextRot = AnimatableProperty.ROTATION.sanitizeValue(cur.rotation + deltaDeg)
            workingTransform.value = cur.copy(rotation = nextRot)
            latestOnSetRotationValue(nextRot)
        }
    }

    val applyScaleFactor: (Float, Float, Boolean) -> Unit = { factorX, factorY, linked ->
        val adjust = latestAdjustScaleFactor
        if (adjust != null) {
            adjust(factorX, factorY, linked)
        } else {
            val cur = workingTransform.value
            val nextSx = AnimatableProperty.SCALE.sanitizeValue(cur.scaleX * factorX)
            val nextSy = if (linked) {
                nextSx
            } else {
                AnimatableProperty.SCALE_Y.sanitizeValue(cur.scaleY * factorY)
            }
            workingTransform.value = cur.copy(scaleX = nextSx, scaleY = nextSy)
            latestOnSetScaleValues(nextSx, nextSy)
        }
    }

    val applySkewDelta: (Float, Float) -> Unit = { dSkewX, dSkewY ->
        val adjust = latestAdjustSkewDelta
        if (adjust != null) {
            adjust(dSkewX, dSkewY)
        } else {
            val cur = workingTransform.value
            val nextSkewX = AnimatableProperty.SKEW_X.sanitizeValue(cur.skewX + dSkewX)
            val nextSkewY = AnimatableProperty.SKEW_Y.sanitizeValue(cur.skewY + dSkewY)
            workingTransform.value = cur.copy(skewX = nextSkewX, skewY = nextSkewY)
            latestOnSetSkewValues(nextSkewX, nextSkewY)
        }
    }

    val hasKeyframeAtPlayhead = remember(selectedClip, currentTimeMs, activeMode) {
        when (activeMode) {
            TransformPadMode.MOVE -> {
                selectedClip.hasKeyframeAt(AnimatableProperty.POSITION_X, currentTimeMs) ||
                    selectedClip.hasKeyframeAt(AnimatableProperty.POSITION_Y, currentTimeMs) ||
                    selectedClip.hasKeyframeAt(AnimatableProperty.POSITION_Z, currentTimeMs)
            }
            TransformPadMode.ROTATE -> selectedClip.hasKeyframeAt(AnimatableProperty.ROTATION, currentTimeMs)
            TransformPadMode.SCALE -> {
                selectedClip.hasKeyframeAt(AnimatableProperty.SCALE, currentTimeMs) ||
                    selectedClip.hasKeyframeAt(AnimatableProperty.SCALE_Y, currentTimeMs)
            }
            TransformPadMode.SKEW -> {
                selectedClip.hasKeyframeAt(AnimatableProperty.SKEW_X, currentTimeMs) ||
                    selectedClip.hasKeyframeAt(AnimatableProperty.SKEW_Y, currentTimeMs)
            }
        }
    }

    Row(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Transparent)
            .testTag("move_transform_panel")
    ) {
        // Left Area: [Slider | Drag | Movement] Mode Bar + Active Body + Bottom Actions
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
        ) {
            // Top [Slider] [Drag] [Movement] Input Mode Switcher
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(palette.surface.copy(alpha = 0.92f))
                    .padding(horizontal = 10.dp, vertical = 5.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TransformInputMode.entries.forEach { mode ->
                    val isSel = inputMode == mode
                    Surface(
                        color = if (isSel) palette.accentContainer else palette.surfaceVariant,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, if (isSel) palette.accentPrimary else palette.border),
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(role = Role.Tab) { inputMode = mode }
                            .testTag("transform_input_${mode.name.lowercase()}")
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = mode.label,
                                color = if (isSel) palette.accentPrimary else palette.textSecondary,
                                fontSize = 11.sp,
                                fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
            HorizontalDivider(color = palette.divider, thickness = 1.dp)

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                when (inputMode) {
                    TransformInputMode.SLIDER -> {
                        TransformSliderModeContent(
                            activeMode = activeMode,
                            transform = evaluated,
                            isScaleLinked = isScaleLinked,
                            onToggleScaleLinked = {
                                val nextLinked = !isScaleLinked
                                isScaleLinked = nextLinked
                                if (nextLinked) {
                                    onSetScaleValues(evaluated.scaleX, evaluated.scaleX)
                                }
                            },
                            isScalePositionLocked = isScalePositionLocked,
                            onToggleScalePositionLock = onToggleScalePositionLock,
                            isZPositionLocked = isZPositionLocked,
                            onToggleZPositionLock = onToggleZPositionLock,
                            isRotatePositionLocked = isRotatePositionLocked,
                            onToggleRotatePositionLock = onToggleRotatePositionLock,
                            onSetMoveValues = onSetMoveValues,
                            onSetRotationValue = onSetRotationValue,
                            onSetScaleValues = onSetScaleValues,
                            onSetSkewValues = onSetSkewValues,
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    TransformInputMode.MOVEMENT -> {
                        TransformMovementModeContent(
                            activeMode = activeMode,
                            transform = evaluated,
                            isScaleLinked = isScaleLinked,
                            onToggleScaleLinked = {
                                val nextLinked = !isScaleLinked
                                isScaleLinked = nextLinked
                                if (nextLinked) {
                                    onSetScaleValues(evaluated.scaleX, evaluated.scaleX)
                                }
                            },
                            isScalePositionLocked = isScalePositionLocked,
                            onToggleScalePositionLock = onToggleScalePositionLock,
                            isZPositionLocked = isZPositionLocked,
                            onToggleZPositionLock = onToggleZPositionLock,
                            isRotatePositionLocked = isRotatePositionLocked,
                            onToggleRotatePositionLock = onToggleRotatePositionLock,
                            onApplyMoveDelta = { dx, dy, dz -> applyMoveDelta(dx, dy, dz) },
                            onResetMoveXY = { onSetMoveValues(0f, 0f, null) },
                            onApplyRotationDelta = { dDeg -> applyRotationDelta(dDeg) },
                            onResetRotation = { onSetRotationValue(0f) },
                            onApplyScaleFactor = { fx, fy, linked -> applyScaleFactor(fx, fy, linked) },
                            onResetScale = { onSetScaleValues(1.0f, 1.0f) },
                            onApplySkewDelta = { dsx, dsy -> applySkewDelta(dsx, dsy) },
                            onResetSkew = { onSetSkewValues(0f, 0f) },
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    TransformInputMode.DRAG -> {
                        // Bracketed Touch Slide Pad + Numeric Readout Pills
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(start = 10.dp, end = 8.dp, top = 6.dp, bottom = 4.dp)
                                .drawBehind {
                                    drawCornerBracketsAndGuide(
                                        bracketColor = if (isDraggingPad) palette.accentPrimary else palette.textMuted.copy(alpha = 0.55f),
                                        guideColor = palette.divider.copy(alpha = 0.55f),
                                        accentGlow = palette.accentPrimary,
                                        touchPos = if (isDraggingPad) lastTouchPos else null,
                                        activeMode = activeMode,
                                        transform = latestEvaluated
                                    )
                                }
                                .pointerInput(selectedClip.id) {
                                    detectDragGestures(
                                        onDragStart = { startOffset ->
                                            workingTransform.value = latestEvaluated
                                            isDraggingPad = true
                                            lastTouchPos = startOffset
                                        },
                                        onDragEnd = {
                                            isDraggingPad = false
                                            lastTouchPos = null
                                        },
                                        onDragCancel = {
                                            isDraggingPad = false
                                            lastTouchPos = null
                                        },
                                        onDrag = { change, dragAmount ->
                                            change.consume()
                                            lastTouchPos = change.position
                                            when (latestMode) {
                                                TransformPadMode.MOVE -> {
                                                    if (latestMoveSubAxis == MoveSubAxis.Z) {
                                                        val deltaZ = (dragAmount.x - dragAmount.y) * 0.85f
                                                        applyMoveDelta(0f, 0f, deltaZ)
                                                    } else {
                                                        applyMoveDelta(dragAmount.x, dragAmount.y, null)
                                                    }
                                                }
                                                TransformPadMode.ROTATE -> {
                                                    val deltaDeg = dragAmount.x * 0.45f - dragAmount.y * 0.18f
                                                    applyRotationDelta(deltaDeg)
                                                }
                                                TransformPadMode.SCALE -> {
                                                    if (latestScaleLinked) {
                                                        val factor = exp((dragAmount.x - dragAmount.y) * 0.0042f)
                                                        applyScaleFactor(factor, factor, true)
                                                    } else {
                                                        val fx = exp(dragAmount.x * 0.005f)
                                                        val fy = exp(-dragAmount.y * 0.005f)
                                                        applyScaleFactor(fx, fy, false)
                                                    }
                                                }
                                                TransformPadMode.SKEW -> {
                                                    applySkewDelta(dragAmount.x * 0.18f, -dragAmount.y * 0.18f)
                                                }
                                            }
                                        }
                                    )
                                }
                                .testTag("move_transform_slide_pad")
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .align(Alignment.TopCenter)
                                    .padding(top = 6.dp, start = 10.dp, end = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                when (activeMode) {
                                    TransformPadMode.MOVE -> {
                                        MoveReadoutBar(
                                            posX = evaluated.positionX,
                                            posY = evaluated.positionY,
                                            posZ = evaluated.positionZ,
                                            activeSubAxis = moveSubAxis,
                                            isZPositionLocked = isZPositionLocked,
                                            onToggleZPositionLock = onToggleZPositionLock,
                                            onSelectSubAxis = { axis ->
                                                moveSubAxis = axis
                                            },
                                            onScrubZ = { deltaZ ->
                                                applyMoveDelta(0f, 0f, deltaZ)
                                            }
                                        )
                                    }
                                    TransformPadMode.ROTATE -> {
                                        RotateReadoutBar(
                                            rotationDeg = evaluated.rotation,
                                            isPositionLocked = isRotatePositionLocked,
                                            onTogglePositionLock = onToggleRotatePositionLock,
                                            onStepRotation = { delta ->
                                                applyRotationDelta(delta)
                                            },
                                            onScrubRotation = { delta ->
                                                applyRotationDelta(delta)
                                            }
                                        )
                                    }
                                    TransformPadMode.SCALE -> {
                                        ScaleReadoutBar(
                                            scaleX = evaluated.scaleX,
                                            scaleY = evaluated.scaleY,
                                            isLinked = isScaleLinked,
                                            isPositionLocked = isScalePositionLocked,
                                            onToggleLinked = {
                                                val nextLinked = !isScaleLinked
                                                isScaleLinked = nextLinked
                                                if (nextLinked) {
                                                    onSetScaleValues(evaluated.scaleX, evaluated.scaleX)
                                                }
                                            },
                                            onTogglePositionLock = onToggleScalePositionLock,
                                            onScrubScaleX = { dx ->
                                                val fx = exp(dx * 0.005f)
                                                applyScaleFactor(fx, if (latestScaleLinked) fx else 1f, latestScaleLinked)
                                            },
                                            onScrubScaleY = { dx ->
                                                val fy = exp(dx * 0.005f)
                                                applyScaleFactor(if (latestScaleLinked) fy else 1f, fy, latestScaleLinked)
                                            }
                                        )
                                    }
                                    TransformPadMode.SKEW -> {
                                        SkewReadoutBar(
                                            skewX = evaluated.skewX,
                                            skewY = evaluated.skewY,
                                            onScrubSkewX = { dx ->
                                                applySkewDelta(dx * 0.2f, 0f)
                                            },
                                            onScrubSkewY = { dx ->
                                                applySkewDelta(0f, dx * 0.2f)
                                            }
                                        )
                                    }
                                }
                            }

                            val centerHint = when (activeMode) {
                                TransformPadMode.MOVE -> if (moveSubAxis == MoveSubAxis.Z) {
                                    if (isZPositionLocked) "Slide here to adjust Z depth (XY locked)"
                                    else "Slide here to adjust layer depth (Z)"
                                } else {
                                    "Slide here to move the layer"
                                }
                                TransformPadMode.ROTATE -> if (isRotatePositionLocked) {
                                    "Slide to rotate (position locked)"
                                } else {
                                    "Slide here to rotate the layer"
                                }
                                TransformPadMode.SCALE -> when {
                                    isScalePositionLocked && isScaleLinked -> "Slide to scale (position locked)"
                                    isScaleLinked -> "Slide here to scale the layer"
                                    else -> "Slide horizontally (X) or vertically (Y) to stretch"
                                }
                                TransformPadMode.SKEW -> "Slide here to transform & skew the layer"
                            }
                            Text(
                                text = centerHint,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontStyle = FontStyle.Italic,
                                    letterSpacing = 0.3.sp
                                ),
                                color = if (isDraggingPad) palette.accentPrimary.copy(alpha = 0.9f) else palette.textMuted.copy(alpha = 0.78f),
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .align(Alignment.Center)
                                    .padding(horizontal = 24.dp)
                            )
                        }
                    }
                }
            }

            // Bottom Layer Tag + Keyframe + Reset Controls (always accessible across Slider/Drag/Movement)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = palette.surface.copy(alpha = 0.86f),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, palette.border.copy(alpha = 0.7f)),
                    modifier = Modifier.weight(1f, fill = false)
                ) {
                    Text(
                        text = "${selectedClip.title} • ${activeMode.label}",
                        color = palette.textSecondary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                    )
                }

                Spacer(modifier = Modifier.width(6.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = if (hasKeyframeAtPlayhead) palette.accentContainer else palette.surfaceVariant,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(
                            1.dp,
                            if (hasKeyframeAtPlayhead) palette.accentPrimary else palette.border
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(role = Role.Button) { onToggleKeyframe(activeMode) }
                            .testTag("transform_keyframe_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Diamond,
                                contentDescription = if (hasKeyframeAtPlayhead) "Remove keyframe" else "Add keyframe",
                                tint = if (hasKeyframeAtPlayhead) palette.accentPrimary else palette.textSecondary,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = if (hasKeyframeAtPlayhead) "Keyed" else "Key",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (hasKeyframeAtPlayhead) palette.accentPrimary else palette.textSecondary
                            )
                        }
                    }

                    Surface(
                        color = palette.surfaceVariant,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, palette.border),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(role = Role.Button) { onResetMode(activeMode) }
                            .testTag("transform_reset_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "Reset ${activeMode.label}",
                                tint = palette.textSecondary,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = "Reset",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = palette.textSecondary
                            )
                        }
                    }
                }
            }
        }

        VerticalDivider(color = palette.border, thickness = 1.dp)

        // Right Vertical 4-Icon Mode Rail (Move, Rotate, Scale, Transform/Skew)
        Column(
            modifier = Modifier
                .width(66.dp)
                .fillMaxHeight()
                .background(palette.surface)
                .padding(vertical = 8.dp, horizontal = 6.dp),
            verticalArrangement = Arrangement.SpaceEvenly,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            TransformPadMode.entries.forEach { mode ->
                val isSelected = mode == activeMode
                val iconTint by animateColorAsState(
                    targetValue = if (isSelected) palette.accentPrimary else palette.dockForeground.copy(alpha = 0.78f),
                    label = "TransformRailTint_${mode.name}"
                )
                Surface(
                    color = if (isSelected) palette.accentContainer.copy(alpha = 0.72f) else Color.Transparent,
                    shape = RoundedCornerShape(12.dp),
                    border = if (isSelected) BorderStroke(1.dp, palette.accentPrimary.copy(alpha = 0.55f)) else null,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(50.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(role = Role.Tab) { activeMode = mode }
                        .semantics { contentDescription = "${mode.label} mode" }
                        .testTag("transform_mode_${mode.name.lowercase()}")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        when (mode) {
                            TransformPadMode.MOVE -> MoveTransformCrossGlyph(
                                color = iconTint,
                                modifier = Modifier.size(26.dp)
                            )
                            TransformPadMode.ROTATE -> RotateArrowsGlyph(
                                color = iconTint,
                                modifier = Modifier.size(26.dp)
                            )
                            TransformPadMode.SCALE -> ScaleDiagonalGlyph(
                                color = iconTint,
                                modifier = Modifier.size(24.dp)
                            )
                            TransformPadMode.SKEW -> SkewParallelogramGlyph(
                                color = iconTint,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MoveReadoutBar(
    posX: Float,
    posY: Float,
    posZ: Float,
    activeSubAxis: MoveSubAxis,
    isZPositionLocked: Boolean,
    onToggleZPositionLock: () -> Unit,
    onSelectSubAxis: (MoveSubAxis) -> Unit,
    onScrubZ: (Float) -> Unit
) {
    val palette = studioPalette()
    val xyActive = activeSubAxis == MoveSubAxis.XY
    val zActive = activeSubAxis == MoveSubAxis.Z
    val latestOnScrubZ by rememberUpdatedState(onScrubZ)

    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Top
    ) {
        // Dual pill [ x , y ]
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Surface(
                color = if (xyActive) palette.surfaceVariant else palette.surface,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(
                    1.dp,
                    if (xyActive) palette.accentPrimary.copy(alpha = 0.55f) else palette.border
                ),
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { onSelectSubAxis(MoveSubAxis.XY) }
                    .testTag("move_xy_pill")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = String.format(Locale.US, "%.2f", posX),
                        color = if (xyActive) palette.accentPrimary else palette.textPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = FontFamily.Monospace
                    )
                    Text(
                        text = String.format(Locale.US, "%.2f", posY),
                        color = if (xyActive) palette.accentPrimary else palette.textPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }
            Spacer(modifier = Modifier.height(3.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(38.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("x", color = if (xyActive) palette.accentPrimary else palette.textMuted, fontSize = 11.sp, fontStyle = FontStyle.Italic)
                Text("y", color = if (xyActive) palette.accentPrimary else palette.textMuted, fontSize = 11.sp, fontStyle = FontStyle.Italic)
            }
        }

        // Single pill [ z ] (always interactive)
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Surface(
                color = if (zActive) palette.surfaceVariant else palette.surface,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(
                    1.dp,
                    if (zActive) palette.accentPrimary.copy(alpha = 0.55f) else palette.border
                ),
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .clickable {
                        onSelectSubAxis(if (zActive) MoveSubAxis.XY else MoveSubAxis.Z)
                    }
                    .pointerInput(Unit) {
                        detectHorizontalDragGestures { change, dragAmount ->
                            change.consume()
                            latestOnScrubZ(dragAmount)
                        }
                    }
                    .testTag("move_z_pill")
            ) {
                Text(
                    text = String.format(Locale.US, "%.2f", posZ),
                    color = if (zActive) palette.accentPrimary else palette.textPrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = FontFamily.Monospace,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = "z",
                color = if (zActive) palette.accentPrimary else palette.textMuted,
                fontSize = 10.sp,
                fontStyle = FontStyle.Italic
            )
        }

        // Lock XY position during Z layer depth adjustment
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Surface(
                color = if (isZPositionLocked) palette.accentContainer else palette.surfaceVariant,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(
                    1.dp,
                    if (isZPositionLocked) palette.accentPrimary else palette.border
                ),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(role = Role.Switch) { onToggleZPositionLock() }
                    .testTag("move_z_lock_toggle")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(
                        imageVector = if (isZPositionLocked) Icons.Default.Lock else Icons.Default.LockOpen,
                        contentDescription = if (isZPositionLocked) "Unlock XY position during Z depth" else "Lock XY position during Z depth",
                        tint = if (isZPositionLocked) palette.accentPrimary else palette.textSecondary,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "XY",
                        color = if (isZPositionLocked) palette.accentPrimary else palette.textSecondary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = if (isZPositionLocked) "locked" else "free",
                color = if (isZPositionLocked) palette.accentPrimary else palette.textMuted,
                fontSize = 10.sp,
                fontStyle = FontStyle.Italic
            )
        }
    }
}

@Composable
private fun RotateReadoutBar(
    rotationDeg: Float,
    isPositionLocked: Boolean,
    onTogglePositionLock: () -> Unit,
    onStepRotation: (Float) -> Unit,
    onScrubRotation: (Float) -> Unit
) {
    val palette = studioPalette()
    val latestOnScrubRotation by rememberUpdatedState(onScrubRotation)
    Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.Top
    ) {
        Surface(
            color = palette.surfaceVariant,
            shape = RoundedCornerShape(8.dp),
            border = BorderStroke(1.dp, palette.border),
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .clip(RoundedCornerShape(8.dp))
                .clickable { onStepRotation(-45f) }
        ) {
            Text(
                text = "-45°",
                color = palette.textSecondary,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
            )
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Surface(
                color = palette.surfaceVariant,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, palette.accentPrimary.copy(alpha = 0.55f)),
                modifier = Modifier
                    .pointerInput(Unit) {
                        detectHorizontalDragGestures { change, dragAmount ->
                            change.consume()
                            latestOnScrubRotation(dragAmount * 0.45f)
                        }
                    }
                    .testTag("rotate_angle_pill")
            ) {
                Text(
                    text = String.format(Locale.US, "%.1f°", rotationDeg),
                    color = palette.accentPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = FontFamily.Monospace,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                )
            }
            Spacer(modifier = Modifier.height(3.dp))
            Text("angle", color = palette.accentPrimary, fontSize = 11.sp, fontStyle = FontStyle.Italic)
        }

        Surface(
            color = palette.surfaceVariant,
            shape = RoundedCornerShape(8.dp),
            border = BorderStroke(1.dp, palette.border),
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .clip(RoundedCornerShape(8.dp))
                .clickable { onStepRotation(45f) }
        ) {
            Text(
                text = "+45°",
                color = palette.textSecondary,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
            )
        }

        // Lock position during rotation toggle button
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Surface(
                color = if (isPositionLocked) palette.accentContainer else palette.surfaceVariant,
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, if (isPositionLocked) palette.accentPrimary else palette.border),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(role = Role.Switch) { onTogglePositionLock() }
                    .testTag("rotate_position_lock_toggle")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(
                        imageVector = if (isPositionLocked) Icons.Default.Lock else Icons.Default.LockOpen,
                        contentDescription = if (isPositionLocked) "Position Locked During Rotation" else "Lock Position During Rotation",
                        tint = if (isPositionLocked) palette.accentPrimary else palette.textSecondary,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "Pos",
                        color = if (isPositionLocked) palette.accentPrimary else palette.textSecondary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = if (isPositionLocked) "locked" else "free",
                color = if (isPositionLocked) palette.accentPrimary else palette.textMuted,
                fontSize = 10.sp,
                fontStyle = FontStyle.Italic
            )
        }
    }
}

@Composable
private fun ScaleReadoutBar(
    scaleX: Float,
    scaleY: Float,
    isLinked: Boolean,
    isPositionLocked: Boolean,
    onToggleLinked: () -> Unit,
    onTogglePositionLock: () -> Unit,
    onScrubScaleX: (Float) -> Unit,
    onScrubScaleY: (Float) -> Unit
) {
    val palette = studioPalette()
    val latestOnScrubScaleX by rememberUpdatedState(onScrubScaleX)
    val latestOnScrubScaleY by rememberUpdatedState(onScrubScaleY)
    Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.Top
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Surface(
                color = palette.surfaceVariant,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, palette.accentPrimary.copy(alpha = 0.55f)),
                modifier = Modifier
                    .pointerInput(isLinked) {
                        detectHorizontalDragGestures { change, dragAmount ->
                            change.consume()
                            latestOnScrubScaleX(dragAmount)
                        }
                    }
                    .testTag("scale_x_pill")
            ) {
                Text(
                    text = String.format(Locale.US, "%.2fx", scaleX),
                    color = palette.accentPrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = FontFamily.Monospace,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
            Spacer(modifier = Modifier.height(3.dp))
            Text("x", color = palette.accentPrimary, fontSize = 11.sp, fontStyle = FontStyle.Italic)
        }

        Surface(
            color = if (isLinked) palette.accentContainer else palette.surfaceVariant,
            shape = RoundedCornerShape(8.dp),
            border = BorderStroke(1.dp, if (isLinked) palette.accentPrimary else palette.border),
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .clip(RoundedCornerShape(8.dp))
                .clickable(role = Role.Switch) { onToggleLinked() }
                .testTag("scale_link_toggle")
        ) {
            Icon(
                imageVector = if (isLinked) Icons.Default.Link else Icons.Default.LinkOff,
                contentDescription = if (isLinked) "Uniform scale locked" else "Independent X and Y scale",
                tint = if (isLinked) palette.accentPrimary else palette.textSecondary,
                modifier = Modifier
                    .padding(7.dp)
                    .size(16.dp)
            )
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Surface(
                color = palette.surfaceVariant,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, palette.accentPrimary.copy(alpha = 0.55f)),
                modifier = Modifier
                    .pointerInput(isLinked) {
                        detectHorizontalDragGestures { change, dragAmount ->
                            change.consume()
                            latestOnScrubScaleY(dragAmount)
                        }
                    }
                    .testTag("scale_y_pill")
            ) {
                Text(
                    text = String.format(Locale.US, "%.2fx", scaleY),
                    color = palette.accentPrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = FontFamily.Monospace,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
            Spacer(modifier = Modifier.height(3.dp))
            Text("y", color = palette.accentPrimary, fontSize = 11.sp, fontStyle = FontStyle.Italic)
        }

        // Lock position during scaling toggle button
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Surface(
                color = if (isPositionLocked) palette.accentContainer else palette.surfaceVariant,
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, if (isPositionLocked) palette.accentPrimary else palette.border),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(role = Role.Switch) { onTogglePositionLock() }
                    .testTag("scale_position_lock_toggle")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(
                        imageVector = if (isPositionLocked) Icons.Default.Lock else Icons.Default.LockOpen,
                        contentDescription = if (isPositionLocked) "Position Locked During Scaling" else "Lock Position During Scaling",
                        tint = if (isPositionLocked) palette.accentPrimary else palette.textSecondary,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "Pos",
                        color = if (isPositionLocked) palette.accentPrimary else palette.textSecondary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = if (isPositionLocked) "locked" else "free",
                color = if (isPositionLocked) palette.accentPrimary else palette.textMuted,
                fontSize = 10.sp,
                fontStyle = FontStyle.Italic
            )
        }
    }
}

@Composable
private fun SkewReadoutBar(
    skewX: Float,
    skewY: Float,
    onScrubSkewX: (Float) -> Unit,
    onScrubSkewY: (Float) -> Unit
) {
    val palette = studioPalette()
    val latestOnScrubSkewX by rememberUpdatedState(onScrubSkewX)
    val latestOnScrubSkewY by rememberUpdatedState(onScrubSkewY)
    Row(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Top
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Surface(
                color = palette.surfaceVariant,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, palette.accentPrimary.copy(alpha = 0.55f)),
                modifier = Modifier
                    .pointerInput(Unit) {
                        detectHorizontalDragGestures { change, dragAmount ->
                            change.consume()
                            latestOnScrubSkewX(dragAmount)
                        }
                    }
                    .testTag("skew_x_pill")
            ) {
                Text(
                    text = String.format(Locale.US, "%.1f°", skewX),
                    color = palette.accentPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = FontFamily.Monospace,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                )
            }
            Spacer(modifier = Modifier.height(3.dp))
            Text("skew x", color = palette.accentPrimary, fontSize = 11.sp, fontStyle = FontStyle.Italic)
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Surface(
                color = palette.surfaceVariant,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, palette.accentPrimary.copy(alpha = 0.55f)),
                modifier = Modifier
                    .pointerInput(Unit) {
                        detectHorizontalDragGestures { change, dragAmount ->
                            change.consume()
                            latestOnScrubSkewY(dragAmount)
                        }
                    }
                    .testTag("skew_y_pill")
            ) {
                Text(
                    text = String.format(Locale.US, "%.1f°", skewY),
                    color = palette.accentPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = FontFamily.Monospace,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                )
            }
            Spacer(modifier = Modifier.height(3.dp))
            Text("skew y", color = palette.accentPrimary, fontSize = 11.sp, fontStyle = FontStyle.Italic)
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawCornerBracketsAndGuide(
    bracketColor: Color,
    guideColor: Color,
    accentGlow: Color,
    touchPos: Offset?,
    activeMode: TransformPadMode,
    transform: TransformState
) {
    val w = size.width
    val h = size.height
    val arm = 18.dp.toPx()
    val strokeW = 2.dp.toPx()
    val inset = 2.dp.toPx()

    // Top-left bracket
    drawLine(bracketColor, Offset(inset, inset), Offset(inset + arm, inset), strokeWidth = strokeW, cap = StrokeCap.Round)
    drawLine(bracketColor, Offset(inset, inset), Offset(inset, inset + arm), strokeWidth = strokeW, cap = StrokeCap.Round)
    // Top-right bracket
    drawLine(bracketColor, Offset(w - inset, inset), Offset(w - inset - arm, inset), strokeWidth = strokeW, cap = StrokeCap.Round)
    drawLine(bracketColor, Offset(w - inset, inset), Offset(w - inset, inset + arm), strokeWidth = strokeW, cap = StrokeCap.Round)
    // Bottom-left bracket
    drawLine(bracketColor, Offset(inset, h - inset), Offset(inset + arm, h - inset), strokeWidth = strokeW, cap = StrokeCap.Round)
    drawLine(bracketColor, Offset(inset, h - inset), Offset(inset, h - inset - arm), strokeWidth = strokeW, cap = StrokeCap.Round)
    // Bottom-right bracket
    drawLine(bracketColor, Offset(w - inset, h - inset), Offset(w - inset - arm, h - inset), strokeWidth = strokeW, cap = StrokeCap.Round)
    drawLine(bracketColor, Offset(w - inset, h - inset), Offset(w - inset, h - inset - arm), strokeWidth = strokeW, cap = StrokeCap.Round)

    // Subtle center mode visual guide behind hint text
    val cx = w * 0.5f
    val cy = h * 0.52f
    when (activeMode) {
        TransformPadMode.MOVE -> {
            val dash = PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 5.dp.toPx()), 0f)
            drawLine(guideColor, Offset(w * 0.16f, cy), Offset(w * 0.84f, cy), strokeWidth = 1.dp.toPx(), pathEffect = dash)
            drawLine(guideColor, Offset(cx, h * 0.28f), Offset(cx, h * 0.78f), strokeWidth = 1.dp.toPx(), pathEffect = dash)
        }
        TransformPadMode.ROTATE -> {
            val r = minOf(w, h) * 0.24f
            drawCircle(color = guideColor, radius = r, center = Offset(cx, cy), style = Stroke(1.2.dp.toPx()))
            val rad = Math.toRadians(transform.rotation.toDouble() - 90.0)
            val hx = cx + (cos(rad) * r).toFloat()
            val hy = cy + (sin(rad) * r).toFloat()
            drawLine(accentGlow.copy(alpha = 0.5f), Offset(cx, cy), Offset(hx, hy), strokeWidth = 1.8.dp.toPx(), cap = StrokeCap.Round)
            drawCircle(accentGlow.copy(alpha = 0.7f), 4.dp.toPx(), Offset(hx, hy))
        }
        TransformPadMode.SCALE -> {
            val boxW = (minOf(w, h) * 0.22f * transform.scaleX.coerceIn(0.4f, 1.8f))
            val boxH = (minOf(w, h) * 0.22f * transform.scaleY.coerceIn(0.4f, 1.8f))
            drawRect(
                color = accentGlow.copy(alpha = 0.22f),
                topLeft = Offset(cx - boxW, cy - boxH),
                size = Size(boxW * 2f, boxH * 2f),
                style = Stroke(1.4.dp.toPx())
            )
        }
        TransformPadMode.SKEW -> {
            val hw = minOf(w, h) * 0.20f
            val hh = minOf(w, h) * 0.14f
            val sx = tan(Math.toRadians(transform.skewX.toDouble())).toFloat() * hh
            val sy = tan(Math.toRadians(transform.skewY.toDouble())).toFloat() * hw
            val p = Path().apply {
                moveTo(cx - hw - sx, cy - hh - sy)
                lineTo(cx + hw - sx, cy - hh + sy)
                lineTo(cx + hw + sx, cy + hh + sy)
                lineTo(cx - hw + sx, cy + hh - sy)
                close()
            }
            drawPath(p, color = accentGlow.copy(alpha = 0.26f), style = Stroke(1.5.dp.toPx()))
        }
    }

    if (touchPos != null) {
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(accentGlow.copy(alpha = 0.16f), Color.Transparent),
                center = touchPos,
                radius = 72.dp.toPx()
            ),
            radius = 72.dp.toPx(),
            center = touchPos
        )
    }
}

@Composable
internal fun MoveTransformCrossGlyph(
    color: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val sw = 2.dp.toPx()
        val head = w * 0.14f
        val m = w * 0.12f

        // Vertical axis
        drawLine(color, Offset(w * 0.5f, m), Offset(w * 0.5f, h - m), strokeWidth = sw, cap = StrokeCap.Round)
        // Top arrow
        drawLine(color, Offset(w * 0.5f - head, m + head), Offset(w * 0.5f, m), strokeWidth = sw, cap = StrokeCap.Round)
        drawLine(color, Offset(w * 0.5f + head, m + head), Offset(w * 0.5f, m), strokeWidth = sw, cap = StrokeCap.Round)
        // Bottom arrow
        drawLine(color, Offset(w * 0.5f - head, h - m - head), Offset(w * 0.5f, h - m), strokeWidth = sw, cap = StrokeCap.Round)
        drawLine(color, Offset(w * 0.5f + head, h - m - head), Offset(w * 0.5f, h - m), strokeWidth = sw, cap = StrokeCap.Round)

        // Horizontal axis
        drawLine(color, Offset(m, h * 0.5f), Offset(w - m, h * 0.5f), strokeWidth = sw, cap = StrokeCap.Round)
        // Left arrow
        drawLine(color, Offset(m + head, h * 0.5f - head), Offset(m, h * 0.5f), strokeWidth = sw, cap = StrokeCap.Round)
        drawLine(color, Offset(m + head, h * 0.5f + head), Offset(m, h * 0.5f), strokeWidth = sw, cap = StrokeCap.Round)
        // Right arrow
        drawLine(color, Offset(w - m - head, h * 0.5f - head), Offset(w - m, h * 0.5f), strokeWidth = sw, cap = StrokeCap.Round)
        drawLine(color, Offset(w - m - head, h * 0.5f + head), Offset(w - m, h * 0.5f), strokeWidth = sw, cap = StrokeCap.Round)
    }
}

@Composable
private fun RotateArrowsGlyph(
    color: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        val cx = w * 0.5f
        val cy = h * 0.5f
        val r = w * 0.36f
        val boxS = w * 0.24f

        // Center square
        drawRect(
            color = color,
            topLeft = Offset(cx - boxS * 0.5f, cy - boxS * 0.5f),
            size = Size(boxS, boxS),
            style = stroke
        )
        // Top curved arc with left arrow tip
        drawArc(
            color = color,
            startAngle = 215f,
            sweepAngle = 125f,
            useCenter = false,
            topLeft = Offset(cx - r, cy - r),
            size = Size(r * 2f, r * 2f),
            style = stroke
        )
        drawLine(color, Offset(cx - r * 0.85f, cy - r * 0.55f), Offset(cx - r * 0.65f, cy - r * 0.88f), strokeWidth = stroke.width, cap = StrokeCap.Round)
        drawLine(color, Offset(cx - r * 0.85f, cy - r * 0.55f), Offset(cx - r * 0.48f, cy - r * 0.42f), strokeWidth = stroke.width, cap = StrokeCap.Round)

        // Bottom curved arc with right arrow tip
        drawArc(
            color = color,
            startAngle = 35f,
            sweepAngle = 125f,
            useCenter = false,
            topLeft = Offset(cx - r, cy - r),
            size = Size(r * 2f, r * 2f),
            style = stroke
        )
        drawLine(color, Offset(cx + r * 0.85f, cy + r * 0.55f), Offset(cx + r * 0.65f, cy + r * 0.88f), strokeWidth = stroke.width, cap = StrokeCap.Round)
        drawLine(color, Offset(cx + r * 0.85f, cy + r * 0.55f), Offset(cx + r * 0.48f, cy + r * 0.42f), strokeWidth = stroke.width, cap = StrokeCap.Round)
    }
}

@Composable
private fun ScaleDiagonalGlyph(
    color: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        val m = w * 0.14f

        // Outer frame
        drawRect(
            color = color,
            topLeft = Offset(m, m),
            size = Size(w - m * 2f, h - m * 2f),
            style = stroke
        )
        // Small inner corner box (bottom-left)
        drawRect(
            color = color,
            topLeft = Offset(m, h * 0.50f),
            size = Size(w * 0.36f, h * 0.50f - m),
            style = stroke
        )
        // Diagonal arrow from inner corner to upper-right
        val sx = w * 0.36f
        val sy = h * 0.64f
        val ex = w * 0.74f
        val ey = h * 0.26f
        drawLine(color, Offset(sx, sy), Offset(ex, ey), strokeWidth = stroke.width, cap = StrokeCap.Round)
        drawLine(color, Offset(ex - w * 0.18f, ey), Offset(ex, ey), strokeWidth = stroke.width, cap = StrokeCap.Round)
        drawLine(color, Offset(ex, ey + h * 0.18f), Offset(ex, ey), strokeWidth = stroke.width, cap = StrokeCap.Round)
    }
}

@Composable
private fun SkewParallelogramGlyph(
    color: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        val path = Path().apply {
            moveTo(w * 0.28f, h * 0.22f)
            lineTo(w * 0.86f, h * 0.22f)
            lineTo(w * 0.72f, h * 0.78f)
            lineTo(w * 0.14f, h * 0.78f)
            close()
        }
        drawPath(path, color = color, style = stroke)
    }
}
