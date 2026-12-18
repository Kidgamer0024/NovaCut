package com.kidgamer0022.supernova.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.LinkOff
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.RotateLeft
import androidx.compose.material.icons.filled.RotateRight
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kidgamer0022.supernova.model.TransformState
import com.kidgamer0022.supernova.ui.theme.studioPalette
import java.util.Locale
import kotlin.math.max
import kotlin.math.min

enum class TransformInputMode(val label: String) {
    SLIDER("Slider"),
    DRAG("Drag"),
    MOVEMENT("Movement")
}

@Composable
internal fun TransformSliderModeContent(
    activeMode: TransformPadMode,
    transform: TransformState,
    isScaleLinked: Boolean,
    onToggleScaleLinked: () -> Unit,
    isScalePositionLocked: Boolean,
    onToggleScalePositionLock: () -> Unit,
    isZPositionLocked: Boolean,
    onToggleZPositionLock: () -> Unit,
    isRotatePositionLocked: Boolean,
    onToggleRotatePositionLock: () -> Unit,
    onSetMoveValues: (posX: Float, posY: Float, posZ: Float?) -> Unit,
    onSetRotationValue: (degrees: Float) -> Unit,
    onSetScaleValues: (scaleX: Float, scaleY: Float) -> Unit,
    onSetSkewValues: (skewX: Float, skewY: Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = studioPalette()
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .testTag("transform_slider_mode_content"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        when (activeMode) {
            TransformPadMode.MOVE -> {
                val rangeX = min(-600f, transform.positionX - 250f)..max(600f, transform.positionX + 250f)
                val rangeY = min(-600f, transform.positionY - 250f)..max(600f, transform.positionY + 250f)
                val rangeZ = min(-500f, transform.positionZ - 200f)..max(500f, transform.positionZ + 200f)

                TransformAxisSliderRow(
                    label = "Pos X",
                    value = transform.positionX,
                    range = rangeX,
                    display = String.format(Locale.US, "%.1f", transform.positionX),
                    onValueChange = { nx ->
                        onSetMoveValues(nx, transform.positionY, null)
                    },
                    testTag = "slider_move_x"
                )
                TransformAxisSliderRow(
                    label = "Pos Y",
                    value = transform.positionY,
                    range = rangeY,
                    display = String.format(Locale.US, "%.1f", transform.positionY),
                    onValueChange = { ny ->
                        onSetMoveValues(transform.positionX, ny, null)
                    },
                    testTag = "slider_move_y"
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    TransformAxisSliderRow(
                        label = "Depth Z",
                        value = transform.positionZ,
                        range = rangeZ,
                        display = String.format(Locale.US, "%.1f", transform.positionZ),
                        enabled = true,
                        onValueChange = { nz ->
                            onSetMoveValues(transform.positionX, transform.positionY, nz)
                        },
                        testTag = "slider_move_z",
                        modifier = Modifier.weight(1f)
                    )
                    ZPositionLockChip(
                        isLocked = isZPositionLocked,
                        onToggle = onToggleZPositionLock,
                        testTag = "slider_z_lock_toggle"
                    )
                }
            }

            TransformPadMode.ROTATE -> {
                RotatePositionLockChip(
                    isLocked = isRotatePositionLocked,
                    onToggle = onToggleRotatePositionLock,
                    testTag = "rotate_position_lock_toggle",
                    modifier = Modifier.fillMaxWidth()
                )
                val rangeRot = min(-360f, transform.rotation - 180f)..max(360f, transform.rotation + 180f)
                TransformAxisSliderRow(
                    label = "Angle",
                    value = transform.rotation,
                    range = rangeRot,
                    display = String.format(Locale.US, "%.1f°", transform.rotation),
                    onValueChange = onSetRotationValue,
                    testTag = "slider_rotate_angle"
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(-90f, -45f, 0f, 45f, 90f).forEach { snapDeg ->
                        Surface(
                            color = palette.surfaceVariant,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, palette.border),
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    if (snapDeg == 0f) onSetRotationValue(0f)
                                    else onSetRotationValue(transform.rotation + snapDeg)
                                }
                        ) {
                            Box(
                                modifier = Modifier.padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (snapDeg == 0f) "0°" else if (snapDeg > 0f) "+${snapDeg.toInt()}°" else "${snapDeg.toInt()}°",
                                    color = palette.textPrimary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }

            TransformPadMode.SCALE -> {
                ScaleLockControlBar(
                    isScaleLinked = isScaleLinked,
                    onToggleScaleLinked = onToggleScaleLinked,
                    isScalePositionLocked = isScalePositionLocked,
                    onToggleScalePositionLock = onToggleScalePositionLock
                )
                val maxSx = max(4.0f, transform.scaleX + 1.0f)
                val maxSy = max(4.0f, transform.scaleY + 1.0f)
                TransformAxisSliderRow(
                    label = "Scale X",
                    value = transform.scaleX,
                    range = 0.05f..maxSx,
                    display = String.format(Locale.US, "%.2fx", transform.scaleX),
                    onValueChange = { sx ->
                        onSetScaleValues(sx, if (isScaleLinked) sx else transform.scaleY)
                    },
                    testTag = "slider_scale_x"
                )
                TransformAxisSliderRow(
                    label = "Scale Y",
                    value = transform.scaleY,
                    range = 0.05f..maxSy,
                    display = String.format(Locale.US, "%.2fx", transform.scaleY),
                    onValueChange = { sy ->
                        onSetScaleValues(if (isScaleLinked) sy else transform.scaleX, sy)
                    },
                    testTag = "slider_scale_y"
                )
            }

            TransformPadMode.SKEW -> {
                val rangeSx = min(-75f, transform.skewX - 15f)..max(75f, transform.skewX + 15f)
                val rangeSy = min(-75f, transform.skewY - 15f)..max(75f, transform.skewY + 15f)
                TransformAxisSliderRow(
                    label = "Skew X",
                    value = transform.skewX,
                    range = rangeSx,
                    display = String.format(Locale.US, "%.1f°", transform.skewX),
                    onValueChange = { sx -> onSetSkewValues(sx, transform.skewY) },
                    testTag = "slider_skew_x"
                )
                TransformAxisSliderRow(
                    label = "Skew Y",
                    value = transform.skewY,
                    range = rangeSy,
                    display = String.format(Locale.US, "%.1f°", transform.skewY),
                    onValueChange = { sy -> onSetSkewValues(transform.skewX, sy) },
                    testTag = "slider_skew_y"
                )
            }
        }
    }
}

@Composable
internal fun TransformMovementModeContent(
    activeMode: TransformPadMode,
    transform: TransformState,
    isScaleLinked: Boolean,
    onToggleScaleLinked: () -> Unit,
    isScalePositionLocked: Boolean,
    onToggleScalePositionLock: () -> Unit,
    isZPositionLocked: Boolean,
    onToggleZPositionLock: () -> Unit,
    isRotatePositionLocked: Boolean,
    onToggleRotatePositionLock: () -> Unit,
    onApplyMoveDelta: (dx: Float, dy: Float, dz: Float?) -> Unit,
    onResetMoveXY: () -> Unit,
    onApplyRotationDelta: (deltaDeg: Float) -> Unit,
    onResetRotation: () -> Unit,
    onApplyScaleFactor: (fx: Float, fy: Float, linked: Boolean) -> Unit,
    onResetScale: () -> Unit,
    onApplySkewDelta: (dSkewX: Float, dSkewY: Float) -> Unit,
    onResetSkew: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = studioPalette()
    var stepTier by remember { mutableIntStateOf(1) } // 0 = Fine, 1 = Med, 2 = Fast

    val moveStep = when (stepTier) {
        0 -> 1f
        1 -> 12f
        else -> 48f
    }
    val rotStep = when (stepTier) {
        0 -> 1f
        1 -> 5f
        else -> 15f
    }
    val scaleFactorStep = when (stepTier) {
        0 -> 1.02f
        1 -> 1.10f
        else -> 1.25f
    }
    val skewStep = when (stepTier) {
        0 -> 1f
        1 -> 4f
        else -> 10f
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .testTag("transform_movement_mode_content"),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Step granularity pills
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Step:",
                color = palette.textMuted,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold
            )
            val labels = when (activeMode) {
                TransformPadMode.MOVE -> listOf("1 px", "12 px", "48 px")
                TransformPadMode.ROTATE -> listOf("1°", "5°", "15°")
                TransformPadMode.SCALE -> listOf("2%", "10%", "25%")
                TransformPadMode.SKEW -> listOf("1°", "4°", "10°")
            }
            labels.forEachIndexed { idx, lbl ->
                val sel = stepTier == idx
                Surface(
                    color = if (sel) palette.accentContainer else palette.surfaceVariant,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, if (sel) palette.accentPrimary else palette.border),
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { stepTier = idx }
                        .testTag("movement_step_$idx")
                ) {
                    Box(
                        modifier = Modifier.padding(vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = lbl,
                            color = if (sel) palette.accentPrimary else palette.textSecondary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        when (activeMode) {
            TransformPadMode.MOVE -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // X/Y Directional D-Pad
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        MovementNudgeButton(
                            icon = Icons.Default.KeyboardArrowUp,
                            label = "Move Up",
                            onClick = { onApplyMoveDelta(0f, -moveStep, null) },
                            testTag = "move_nudge_up"
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            MovementNudgeButton(
                                icon = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                label = "Move Left",
                                onClick = { onApplyMoveDelta(-moveStep, 0f, null) },
                                testTag = "move_nudge_left"
                            )
                            MovementNudgeButton(
                                icon = Icons.Default.CenterFocusStrong,
                                label = "Center X/Y",
                                onClick = onResetMoveXY,
                                highlight = true,
                                testTag = "move_nudge_center"
                            )
                            MovementNudgeButton(
                                icon = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                label = "Move Right",
                                onClick = { onApplyMoveDelta(moveStep, 0f, null) },
                                testTag = "move_nudge_right"
                            )
                        }
                        MovementNudgeButton(
                            icon = Icons.Default.KeyboardArrowDown,
                            label = "Move Down",
                            onClick = { onApplyMoveDelta(0f, moveStep, null) },
                            testTag = "move_nudge_down"
                        )
                    }

                    // Z-Depth Nudge Column with XY Position Lock Switch
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ZPositionLockChip(
                            isLocked = isZPositionLocked,
                            onToggle = onToggleZPositionLock,
                            testTag = "movement_z_lock_toggle"
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            MovementTextChip(
                                text = "Z -",
                                enabled = true,
                                onClick = {
                                    onApplyMoveDelta(0f, 0f, -moveStep)
                                },
                                testTag = "move_nudge_z_minus"
                            )
                            MovementTextChip(
                                text = "Z +",
                                enabled = true,
                                onClick = {
                                    onApplyMoveDelta(0f, 0f, moveStep)
                                },
                                testTag = "move_nudge_z_plus"
                            )
                        }
                        Text(
                            text = if (isZPositionLocked) {
                                "Z: ${String.format(Locale.US, "%.1f", transform.positionZ)} (XY locked)"
                            } else {
                                "Z: ${String.format(Locale.US, "%.1f", transform.positionZ)}"
                            },
                            color = palette.accentPrimary,
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }
            }

            TransformPadMode.ROTATE -> {
                RotatePositionLockChip(
                    isLocked = isRotatePositionLocked,
                    onToggle = onToggleRotatePositionLock,
                    testTag = "rotate_position_lock_toggle",
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MovementNudgeButton(
                        icon = Icons.Default.RotateLeft,
                        label = "Rotate Counter-Clockwise",
                        onClick = { onApplyRotationDelta(-rotStep) },
                        testTag = "rotate_nudge_ccw",
                        modifier = Modifier.weight(1f)
                    )
                    Surface(
                        color = palette.surfaceVariant,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, palette.accentPrimary.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onResetRotation() }
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = String.format(Locale.US, "%.1f°", transform.rotation),
                                color = palette.accentPrimary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                            Text("Tap to 0°", color = palette.textMuted, fontSize = 9.sp)
                        }
                    }
                    MovementNudgeButton(
                        icon = Icons.Default.RotateRight,
                        label = "Rotate Clockwise",
                        onClick = { onApplyRotationDelta(rotStep) },
                        testTag = "rotate_nudge_cw",
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            TransformPadMode.SCALE -> {
                ScaleLockControlBar(
                    isScaleLinked = isScaleLinked,
                    onToggleScaleLinked = onToggleScaleLinked,
                    isScalePositionLocked = isScalePositionLocked,
                    onToggleScalePositionLock = onToggleScalePositionLock
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MovementNudgeButton(
                        icon = Icons.Default.Remove,
                        label = "Scale Down X",
                        onClick = {
                            val inv = 1f / scaleFactorStep
                            onApplyScaleFactor(inv, if (isScaleLinked) inv else 1f, isScaleLinked)
                        },
                        testTag = "scale_nudge_x_down",
                        modifier = Modifier.weight(1f)
                    )
                    Surface(
                        color = palette.surfaceVariant,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, palette.border),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onResetScale() }
                    ) {
                        Text(
                            text = if (isScaleLinked) {
                                String.format(Locale.US, "%.2fx", transform.scaleX)
                            } else {
                                String.format(Locale.US, "X %.2f • Y %.2f", transform.scaleX, transform.scaleY)
                            },
                            color = palette.accentPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp)
                        )
                    }
                    MovementNudgeButton(
                        icon = Icons.Default.Add,
                        label = "Scale Up X",
                        onClick = {
                            onApplyScaleFactor(scaleFactorStep, if (isScaleLinked) scaleFactorStep else 1f, isScaleLinked)
                        },
                        testTag = "scale_nudge_x_up",
                        modifier = Modifier.weight(1f)
                    )
                }
                if (!isScaleLinked) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        MovementTextChip(
                            text = "Y -",
                            enabled = true,
                            onClick = { onApplyScaleFactor(1f, 1f / scaleFactorStep, false) },
                            testTag = "scale_nudge_y_down",
                            modifier = Modifier.weight(1f)
                        )
                        MovementTextChip(
                            text = "Y +",
                            enabled = true,
                            onClick = { onApplyScaleFactor(1f, scaleFactorStep, false) },
                            testTag = "scale_nudge_y_up",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            TransformPadMode.SKEW -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MovementTextChip("Skew X -", true, { onApplySkewDelta(-skewStep, 0f) }, modifier = Modifier.weight(1f))
                    MovementTextChip("0°", true, onResetSkew)
                    MovementTextChip("Skew X +", true, { onApplySkewDelta(skewStep, 0f) }, modifier = Modifier.weight(1f))
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MovementTextChip("Skew Y -", true, { onApplySkewDelta(0f, -skewStep) }, modifier = Modifier.weight(1f))
                    Text(
                        text = String.format(Locale.US, "%.1f° / %.1f°", transform.skewX, transform.skewY),
                        color = palette.accentPrimary,
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace
                    )
                    MovementTextChip("Skew Y +", true, { onApplySkewDelta(0f, skewStep) }, modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
internal fun ScaleLockControlBar(
    isScaleLinked: Boolean,
    onToggleScaleLinked: () -> Unit,
    isScalePositionLocked: Boolean,
    onToggleScalePositionLock: () -> Unit
) {
    val palette = studioPalette()
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            color = if (isScaleLinked) palette.accentContainer else palette.surfaceVariant,
            shape = RoundedCornerShape(8.dp),
            border = BorderStroke(1.dp, if (isScaleLinked) palette.accentPrimary else palette.border),
            modifier = Modifier
                .weight(1f)
                .minimumInteractiveComponentSize()
                .clip(RoundedCornerShape(8.dp))
                .clickable(role = Role.Switch) { onToggleScaleLinked() }
                .testTag("scale_link_toggle")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = if (isScaleLinked) Icons.Default.Link else Icons.Default.LinkOff,
                    contentDescription = if (isScaleLinked) "Uniform Scale On" else "Independent Scale",
                    tint = if (isScaleLinked) palette.accentPrimary else palette.textSecondary,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (isScaleLinked) "Link X/Y On" else "Unlinked X/Y",
                    color = if (isScaleLinked) palette.accentPrimary else palette.textSecondary,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Surface(
            color = if (isScalePositionLocked) palette.accentContainer else palette.surfaceVariant,
            shape = RoundedCornerShape(8.dp),
            border = BorderStroke(1.dp, if (isScalePositionLocked) palette.accentPrimary else palette.border),
            modifier = Modifier
                .weight(1f)
                .minimumInteractiveComponentSize()
                .clip(RoundedCornerShape(8.dp))
                .clickable(role = Role.Switch) { onToggleScalePositionLock() }
                .testTag("scale_position_lock_toggle")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = if (isScalePositionLocked) Icons.Default.Lock else Icons.Default.LockOpen,
                    contentDescription = if (isScalePositionLocked) "Position Locked During Scale" else "Position Unlocked During Scale",
                    tint = if (isScalePositionLocked) palette.accentPrimary else palette.textSecondary,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (isScalePositionLocked) "Pos Locked" else "Lock Pos",
                    color = if (isScalePositionLocked) palette.accentPrimary else palette.textSecondary,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
internal fun ZPositionLockChip(
    isLocked: Boolean,
    onToggle: () -> Unit,
    testTag: String
) {
    val palette = studioPalette()
    Surface(
        color = if (isLocked) palette.accentContainer else palette.surfaceVariant,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, if (isLocked) palette.accentPrimary else palette.border),
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(10.dp))
            .clickable(role = Role.Switch) { onToggle() }
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = if (isLocked) Icons.Default.Lock else Icons.Default.LockOpen,
                contentDescription = if (isLocked) "Unlock XY position during Z depth" else "Lock XY position during Z depth",
                tint = if (isLocked) palette.accentPrimary else palette.textSecondary,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = if (isLocked) "XY Locked" else "Lock XY",
                color = if (isLocked) palette.accentPrimary else palette.textSecondary,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
internal fun RotatePositionLockChip(
    isLocked: Boolean,
    onToggle: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val palette = studioPalette()
    Surface(
        color = if (isLocked) palette.accentContainer else palette.surfaceVariant,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, if (isLocked) palette.accentPrimary else palette.border),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(8.dp))
            .clickable(role = Role.Switch) { onToggle() }
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = if (isLocked) Icons.Default.Lock else Icons.Default.LockOpen,
                contentDescription = if (isLocked) "Position Locked During Rotation" else "Lock Position During Rotation",
                tint = if (isLocked) palette.accentPrimary else palette.textSecondary,
                modifier = Modifier.size(15.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = if (isLocked) "Pos Locked When Rotating" else "Lock Movement When Rotating",
                color = if (isLocked) palette.accentPrimary else palette.textSecondary,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun TransformAxisSliderRow(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    display: String,
    onValueChange: (Float) -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val palette = studioPalette()
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(36.dp)
            .alpha(if (enabled) 1f else 0.5f),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = label,
            color = palette.textSecondary,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.width(54.dp)
        )
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = { if (enabled) onValueChange(it) },
            enabled = enabled,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = palette.accentPrimary,
                activeTrackColor = palette.accentPrimary,
                inactiveTrackColor = palette.border
            ),
            modifier = Modifier
                .weight(1f)
                .testTag(testTag)
        )
        Surface(
            color = palette.surfaceVariant,
            shape = RoundedCornerShape(6.dp),
            border = BorderStroke(1.dp, palette.border)
        ) {
            Text(
                text = display,
                color = if (enabled) palette.accentPrimary else palette.textMuted,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }
    }
}

@Composable
private fun MovementNudgeButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
    highlight: Boolean = false
) {
    val palette = studioPalette()
    Surface(
        color = if (highlight) palette.accentContainer else palette.surfaceVariant,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, if (highlight) palette.accentPrimary else palette.border),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .size(48.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .testTag(testTag)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (highlight) palette.accentPrimary else palette.textPrimary,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

@Composable
private fun MovementTextChip(
    text: String,
    enabled: Boolean,
    onClick: () -> Unit,
    testTag: String = "",
    modifier: Modifier = Modifier
) {
    val palette = studioPalette()
    Surface(
        color = if (enabled) palette.surfaceVariant else palette.surface,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, if (enabled) palette.border else palette.divider),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(10.dp))
            .alpha(if (enabled) 1f else 0.45f)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .let { if (testTag.isNotBlank()) it.testTag(testTag) else it }
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = text,
                color = if (enabled) palette.textPrimary else palette.textMuted,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
