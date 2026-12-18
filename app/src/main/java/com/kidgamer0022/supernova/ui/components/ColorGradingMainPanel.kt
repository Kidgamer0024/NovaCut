package com.kidgamer0022.supernova.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ColorLens
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.LinearScale
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kidgamer0022.supernova.engine.KeyframeEvaluator
import com.kidgamer0022.supernova.model.AnimatableProperty
import com.kidgamer0022.supernova.model.ClipItem
import com.kidgamer0022.supernova.model.ColorGradingSettings
import com.kidgamer0022.supernova.model.LutPreset
import com.kidgamer0022.supernova.ui.theme.studioPalette
import kotlin.math.roundToInt

enum class GradingSubTab(val label: String) {
    WHEELS("3-Way Wheels"),
    PRIMARIES("Primaries"),
    CURVES("RGB Curves"),
    HSL("HSL Selective"),
    LUTS("Cinematic LUTs")
}

@Composable
fun ColorGradingMainPanel(
    settings: ColorGradingSettings,
    onUpdateSettings: (ColorGradingSettings) -> Unit,
    modifier: Modifier = Modifier,
    onOpenAiColorist: (() -> Unit)? = null,
    selectedClip: ClipItem? = null,
    currentTimeMs: Long = 0L,
    onToggleKeyframe: ((AnimatableProperty) -> Unit)? = null
) {
    val palette = studioPalette()
    var subTab by remember { mutableStateOf(GradingSubTab.WHEELS) }
    val liveSettings = remember(settings, selectedClip, currentTimeMs) {
        selectedClip?.let { KeyframeEvaluator.evaluateColorGrading(it, settings, currentTimeMs) } ?: settings
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(Color.Transparent)
    ) {
        // Sub-tabs row
        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (onOpenAiColorist != null) {
                item {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(palette.accentSecondary.copy(alpha = 0.2f))
                            .border(1.dp, palette.accentSecondary, RoundedCornerShape(8.dp))
                            .clickable { onOpenAiColorist() }
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                            .testTag("open_ai_colorist_button")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = "AI Colorist",
                                tint = palette.accentSecondary,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = "AI Match",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.accentSecondary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp
                            )
                        }
                    }
                }
            }
            items(GradingSubTab.values()) { tab ->
                val isSelected = tab == subTab
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (isSelected) palette.accentContainer else palette.surfaceVariant)
                        .border(
                            1.dp,
                            if (isSelected) palette.accentPrimary else palette.border,
                            RoundedCornerShape(8.dp)
                        )
                        .clickable { subTab = tab }
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = tab.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isSelected) palette.onAccentContainer else palette.textSecondary,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                        fontSize = 11.sp
                    )
                }
            }
            item {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(palette.surfaceVariant)
                        .border(1.dp, palette.border, RoundedCornerShape(8.dp))
                        .clickable { onUpdateSettings(ColorGradingSettings()) }
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                        .testTag("color_grading_reset_button")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Reset Color Grading",
                            tint = palette.textSecondary,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = "Reset",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textSecondary,
                            fontWeight = FontWeight.Medium,
                            fontSize = 11.sp
                        )
                    }
                }
            }
        }

        // Direct Opacity slider in Color Grading panel with Keyframe Diamond
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp)
                .height(36.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = "Opacity",
                style = MaterialTheme.typography.labelSmall,
                color = palette.textSecondary,
                fontSize = 11.sp
            )
            Slider(
                value = liveSettings.opacity.coerceIn(0f, 1f),
                onValueChange = { onUpdateSettings(liveSettings.copy(opacity = it.coerceIn(0f, 1f))) },
                valueRange = 0f..1f,
                colors = SliderDefaults.colors(
                    thumbColor = palette.accentPrimary,
                    activeTrackColor = palette.accentPrimary,
                    inactiveTrackColor = palette.border
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("color_grading_opacity_slider")
            )
            Text(
                text = "${(liveSettings.opacity.coerceIn(0f, 1f) * 100f).roundToInt()}%",
                style = MaterialTheme.typography.labelSmall,
                color = palette.accentPrimary,
                fontSize = 11.sp
            )
            GradingKeyframeDiamondButton(
                property = AnimatableProperty.GRADE_OPACITY,
                selectedClip = selectedClip,
                currentTimeMs = currentTimeMs,
                onToggleKeyframe = onToggleKeyframe
            )
        }

        // Tab Content
        when (subTab) {
            GradingSubTab.WHEELS -> {
                ColorWheelsEditor(
                    lift = liveSettings.lift,
                    gamma = liveSettings.gamma,
                    gain = liveSettings.gain,
                    offset = liveSettings.offset,
                    onUpdateLift = { onUpdateSettings(liveSettings.copy(lift = it)) },
                    onUpdateGamma = { onUpdateSettings(liveSettings.copy(gamma = it)) },
                    onUpdateGain = { onUpdateSettings(liveSettings.copy(gain = it)) },
                    onUpdateOffset = { onUpdateSettings(liveSettings.copy(offset = it)) }
                )
            }
            GradingSubTab.PRIMARIES -> {
                PrimariesSlidersView(
                    settings = liveSettings,
                    onUpdateSettings = onUpdateSettings,
                    selectedClip = selectedClip,
                    currentTimeMs = currentTimeMs,
                    onToggleKeyframe = onToggleKeyframe
                )
            }
            GradingSubTab.CURVES -> {
                ColorCurvesEditor(
                    masterCurve = liveSettings.masterCurve,
                    redCurve = liveSettings.redCurve,
                    greenCurve = liveSettings.greenCurve,
                    blueCurve = liveSettings.blueCurve,
                    onUpdateCurve = { channel, curve ->
                        val updated = when (channel) {
                            CurveChannel.MASTER -> liveSettings.copy(masterCurve = curve)
                            CurveChannel.RED -> liveSettings.copy(redCurve = curve)
                            CurveChannel.GREEN -> liveSettings.copy(greenCurve = curve)
                            CurveChannel.BLUE -> liveSettings.copy(blueCurve = curve)
                        }
                        onUpdateSettings(updated)
                    }
                )
            }
            GradingSubTab.HSL -> {
                HslSecondaryEditor(
                    adjustments = liveSettings.hslAdjustments,
                    onUpdateAdjustment = { band, adj ->
                        val updatedMap = liveSettings.hslAdjustments.toMutableMap()
                        updatedMap[band] = adj
                        onUpdateSettings(liveSettings.copy(hslAdjustments = updatedMap))
                    }
                )
            }
            GradingSubTab.LUTS -> {
                LutPresetsView(
                    activePreset = liveSettings.lutPreset,
                    intensity = liveSettings.lutIntensity,
                    onSelectPreset = { preset -> onUpdateSettings(liveSettings.copy(lutPreset = preset)) },
                    onUpdateIntensity = { intensity -> onUpdateSettings(liveSettings.copy(lutIntensity = intensity)) },
                    selectedClip = selectedClip,
                    currentTimeMs = currentTimeMs,
                    onToggleKeyframe = onToggleKeyframe
                )
            }
        }
    }
}

@Composable
internal fun GradingKeyframeDiamondButton(
    property: AnimatableProperty,
    selectedClip: ClipItem?,
    currentTimeMs: Long,
    onToggleKeyframe: ((AnimatableProperty) -> Unit)?
) {
    if (selectedClip == null || onToggleKeyframe == null) return
    val palette = studioPalette()
    val hasKeyAtPlayhead = selectedClip.hasKeyframeAt(property, currentTimeMs)
    val hasTrack = selectedClip.keyframeTracks[property]?.keyframes?.isNotEmpty() == true
    val tintColor = when {
        hasKeyAtPlayhead -> palette.accentPrimary
        hasTrack -> palette.accentSecondary
        else -> palette.textMuted.copy(alpha = 0.72f)
    }
    IconButton(
        onClick = { onToggleKeyframe(property) },
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag("color_grading_kf_${property.name.lowercase()}")
    ) {
        Icon(
            imageVector = Icons.Default.Diamond,
            contentDescription = if (hasKeyAtPlayhead) "Remove ${property.displayName} keyframe" else "Add ${property.displayName} keyframe",
            tint = tintColor,
            modifier = Modifier.size(15.dp)
        )
    }
}

@Composable
private fun PrimariesSlidersView(
    settings: ColorGradingSettings,
    onUpdateSettings: (ColorGradingSettings) -> Unit,
    selectedClip: ClipItem? = null,
    currentTimeMs: Long = 0L,
    onToggleKeyframe: ((AnimatableProperty) -> Unit)? = null
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxWidth()
            .height(230.dp)
            .padding(horizontal = 10.dp)
    ) {
        item {
            PrimarySliderRow(
                label = "Exposure",
                value = settings.exposure,
                valueRange = -2.0f..2.0f,
                formattedValue = String.format("%+.2f EV", settings.exposure),
                onValueChange = { onUpdateSettings(settings.copy(exposure = it)) },
                property = AnimatableProperty.GRADE_EXPOSURE,
                selectedClip = selectedClip,
                currentTimeMs = currentTimeMs,
                onToggleKeyframe = onToggleKeyframe
            )
        }
        item {
            PrimarySliderRow(
                label = "Contrast",
                value = settings.contrast,
                valueRange = 0.5f..2.0f,
                formattedValue = String.format("%.2f", settings.contrast),
                onValueChange = { onUpdateSettings(settings.copy(contrast = it)) },
                property = AnimatableProperty.GRADE_CONTRAST,
                selectedClip = selectedClip,
                currentTimeMs = currentTimeMs,
                onToggleKeyframe = onToggleKeyframe
            )
        }
        item {
            PrimarySliderRow(
                label = "Temp (Warm)",
                value = settings.temperature,
                valueRange = -100f..100f,
                formattedValue = "${settings.temperature.toInt()}",
                onValueChange = { onUpdateSettings(settings.copy(temperature = it)) },
                property = AnimatableProperty.GRADE_TEMPERATURE,
                selectedClip = selectedClip,
                currentTimeMs = currentTimeMs,
                onToggleKeyframe = onToggleKeyframe
            )
        }
        item {
            PrimarySliderRow(
                label = "Tint (Green/Mag)",
                value = settings.tint,
                valueRange = -100f..100f,
                formattedValue = "${settings.tint.toInt()}",
                onValueChange = { onUpdateSettings(settings.copy(tint = it)) },
                property = AnimatableProperty.GRADE_TINT,
                selectedClip = selectedClip,
                currentTimeMs = currentTimeMs,
                onToggleKeyframe = onToggleKeyframe
            )
        }
        item {
            PrimarySliderRow(
                label = "Shadows",
                value = settings.shadows,
                valueRange = -100f..100f,
                formattedValue = "${settings.shadows.toInt()}",
                onValueChange = { onUpdateSettings(settings.copy(shadows = it)) },
                property = AnimatableProperty.GRADE_SHADOWS,
                selectedClip = selectedClip,
                currentTimeMs = currentTimeMs,
                onToggleKeyframe = onToggleKeyframe
            )
        }
        item {
            PrimarySliderRow(
                label = "Saturation",
                value = settings.saturation,
                valueRange = 0.0f..2.0f,
                formattedValue = String.format("%.2f", settings.saturation),
                onValueChange = { onUpdateSettings(settings.copy(saturation = it)) },
                property = AnimatableProperty.GRADE_SATURATION,
                selectedClip = selectedClip,
                currentTimeMs = currentTimeMs,
                onToggleKeyframe = onToggleKeyframe
            )
        }
        item {
            PrimarySliderRow(
                label = "Vignette",
                value = settings.vignette,
                valueRange = 0f..100f,
                formattedValue = "${settings.vignette.toInt()}%",
                onValueChange = { onUpdateSettings(settings.copy(vignette = it)) },
                property = AnimatableProperty.GRADE_VIGNETTE,
                selectedClip = selectedClip,
                currentTimeMs = currentTimeMs,
                onToggleKeyframe = onToggleKeyframe
            )
        }
    }
}

@Composable
private fun PrimarySliderRow(
    label: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    formattedValue: String,
    onValueChange: (Float) -> Unit,
    property: AnimatableProperty? = null,
    selectedClip: ClipItem? = null,
    currentTimeMs: Long = 0L,
    onToggleKeyframe: ((AnimatableProperty) -> Unit)? = null
) {
    val palette = studioPalette()
    Row(
        modifier = Modifier.fillMaxWidth().height(38.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = palette.textSecondary,
            modifier = Modifier.size(width = 80.dp, height = 18.dp),
            fontSize = 11.sp
        )

        Slider(
            value = value.coerceIn(valueRange.start, valueRange.endInclusive),
            onValueChange = onValueChange,
            valueRange = valueRange,
            colors = SliderDefaults.colors(
                thumbColor = palette.accentPrimary,
                activeTrackColor = palette.accentPrimary,
                inactiveTrackColor = palette.border
            ),
            modifier = Modifier.weight(1f)
        )

        Text(
            text = formattedValue,
            style = MaterialTheme.typography.labelSmall,
            color = palette.accentPrimary,
            modifier = Modifier.size(width = 50.dp, height = 18.dp),
            fontSize = 11.sp
        )

        if (property != null) {
            GradingKeyframeDiamondButton(
                property = property,
                selectedClip = selectedClip,
                currentTimeMs = currentTimeMs,
                onToggleKeyframe = onToggleKeyframe
            )
        }
    }
}

@Composable
private fun LutPresetsView(
    activePreset: LutPreset,
    intensity: Float,
    onSelectPreset: (LutPreset) -> Unit,
    onUpdateIntensity: (Float) -> Unit,
    selectedClip: ClipItem? = null,
    currentTimeMs: Long = 0L,
    onToggleKeyframe: ((AnimatableProperty) -> Unit)? = null
) {
    val palette = studioPalette()
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(10.dp)
    ) {
        // Intensity Slider
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = "LUT Intensity",
                style = MaterialTheme.typography.labelSmall,
                color = palette.textSecondary,
                fontSize = 11.sp
            )
            Slider(
                value = intensity.coerceIn(0f, 1f),
                onValueChange = onUpdateIntensity,
                valueRange = 0.0f..1.0f,
                colors = SliderDefaults.colors(
                    thumbColor = palette.accentPrimary,
                    activeTrackColor = palette.accentPrimary,
                    inactiveTrackColor = palette.border
                ),
                modifier = Modifier.weight(1f).height(32.dp)
            )
            Text(
                text = "${(intensity * 100).toInt()}%",
                style = MaterialTheme.typography.labelSmall,
                color = palette.accentPrimary,
                fontSize = 11.sp
            )
            GradingKeyframeDiamondButton(
                property = AnimatableProperty.GRADE_LUT_INTENSITY,
                selectedClip = selectedClip,
                currentTimeMs = currentTimeMs,
                onToggleKeyframe = onToggleKeyframe
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        // LUT Preset Cards
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(LutPreset.values()) { preset ->
                val isSelected = preset == activePreset
                Surface(
                    modifier = Modifier
                        .size(width = 115.dp, height = 110.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .border(
                            width = if (isSelected) 2.dp else 1.dp,
                            color = if (isSelected) palette.accentPrimary else palette.border,
                            shape = RoundedCornerShape(8.dp)
                        )
                        .clickable { onSelectPreset(preset) },
                    color = palette.surfaceVariant
                ) {
                    Column(
                        modifier = Modifier.padding(8.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(38.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(Color(preset.previewColor))
                        )
                        Text(
                            text = preset.displayName,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isSelected) palette.accentPrimary else palette.textPrimary,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            fontSize = 11.sp
                        )
                        Text(
                            text = preset.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textMuted,
                            maxLines = 2,
                            fontSize = 9.sp
                        )
                    }
                }
            }
        }
    }
}
