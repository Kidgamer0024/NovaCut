package com.kidgamer0022.supernova.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FilterVintage
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.kidgamer0022.supernova.model.ColorGradingSettings
import com.kidgamer0022.supernova.model.LutPreset
import com.kidgamer0022.supernova.ui.theme.studioPalette
import com.kidgamer0022.supernova.ui.theme.studioUiConfig

data class OpticalFilterPreset(
    val id: String,
    val name: String,
    val subtitle: String,
    val swatchPrimaryHex: Long,
    val swatchSecondaryHex: Long,
    val settings: ColorGradingSettings
)

object OpticalFilterCatalog {
    val presets: List<OpticalFilterPreset> = listOf(
        OpticalFilterPreset(
            id = "original",
            name = "Original",
            subtitle = "Neutral ungraded optical pass",
            swatchPrimaryHex = 0xFF708090,
            swatchSecondaryHex = 0xFF2B3240,
            settings = ColorGradingSettings()
        ),
        OpticalFilterPreset(
            id = "teal_orange",
            name = "Teal & Orange",
            subtitle = "Warm skin tones with cool cinema shadows",
            swatchPrimaryHex = 0xFFFF8C42,
            swatchSecondaryHex = 0xFF00A8C6,
            settings = ColorGradingSettings(
                lutPreset = LutPreset.TEAL_AND_ORANGE,
                contrast = 1.14f,
                saturation = 1.12f,
                temperature = 14f,
                shadows = -8f
            )
        ),
        OpticalFilterPreset(
            id = "kodak_portra",
            name = "Kodak Portra",
            subtitle = "Natural warm highlights & velvety contrast",
            swatchPrimaryHex = 0xFFFFB27E,
            swatchSecondaryHex = 0xFF6B4C3B,
            settings = ColorGradingSettings(
                lutPreset = LutPreset.KODACHROME,
                exposure = 0.12f,
                contrast = 1.06f,
                temperature = 18f,
                tint = 6f,
                saturation = 1.08f
            )
        ),
        OpticalFilterPreset(
            id = "fuji_chrome",
            name = "Fuji Chrome",
            subtitle = "Crisp muted greens with classic film rolloff",
            swatchPrimaryHex = 0xFF4DB6AC,
            swatchSecondaryHex = 0xFF263238,
            settings = ColorGradingSettings(
                lutPreset = LutPreset.FUJI_ETERNA,
                contrast = 1.12f,
                saturation = 0.92f,
                temperature = -8f,
                highlights = -12f
            )
        ),
        OpticalFilterPreset(
            id = "noir_bw",
            name = "Noir Monochrome",
            subtitle = "Deep silver-halide blacks & bright speculars",
            swatchPrimaryHex = 0xFFE5E7EB,
            swatchSecondaryHex = 0xFF111827,
            settings = ColorGradingSettings(
                lutPreset = LutPreset.BLEACH_BYPASS,
                saturation = 0.0f,
                contrast = 1.42f,
                shadows = -18f,
                vignette = 28f
            )
        ),
        OpticalFilterPreset(
            id = "bleach_bypass",
            name = "Bleach Bypass",
            subtitle = "Gritty desaturated action contrast",
            swatchPrimaryHex = 0xFFB0BEC5,
            swatchSecondaryHex = 0xFF37474F,
            settings = ColorGradingSettings(
                lutPreset = LutPreset.BLEACH_BYPASS,
                contrast = 1.32f,
                saturation = 0.62f,
                vignette = 18f
            )
        ),
        OpticalFilterPreset(
            id = "golden_hour",
            name = "Golden Hour",
            subtitle = "Amber sunset warmth & bronze glow",
            swatchPrimaryHex = 0xFFFFB300,
            swatchSecondaryHex = 0xFF8D4E1D,
            settings = ColorGradingSettings(
                lutPreset = LutPreset.GOLDEN_HOUR,
                exposure = 0.16f,
                temperature = 36f,
                saturation = 1.18f,
                contrast = 1.08f
            )
        ),
        OpticalFilterPreset(
            id = "cyber_cobalt",
            name = "Cobalt Night",
            subtitle = "Cool moonlight blues & crisp street neon",
            swatchPrimaryHex = 0xFF38BDF8,
            swatchSecondaryHex = 0xFF1E1B4B,
            settings = ColorGradingSettings(
                lutPreset = LutPreset.CYBER_NEON,
                temperature = -32f,
                tint = 14f,
                contrast = 1.18f,
                saturation = 1.24f,
                vignette = 16f
            )
        ),
        OpticalFilterPreset(
            id = "pastel_fade",
            name = "Pastel FilmFade",
            subtitle = "Lifted matte shadows & airy daylight tones",
            swatchPrimaryHex = 0xFFF9A8D4,
            swatchSecondaryHex = 0xFF93C5FD,
            settings = ColorGradingSettings(
                lutPreset = LutPreset.FUJI_ETERNA,
                exposure = 0.22f,
                contrast = 0.86f,
                shadows = 26f,
                saturation = 0.88f
            )
        ),
        OpticalFilterPreset(
            id = "warm_sepia",
            name = "Vintage Sepia",
            subtitle = "Warm archival print & soft edge falloff",
            swatchPrimaryHex = 0xFFD99B52,
            swatchSecondaryHex = 0xFF4A321F,
            settings = ColorGradingSettings(
                lutPreset = LutPreset.BLACK_AND_GOLD,
                temperature = 44f,
                saturation = 0.42f,
                contrast = 1.10f,
                vignette = 24f
            )
        ),
        OpticalFilterPreset(
            id = "crisp_daylight",
            name = "Crisp Daylight",
            subtitle = "Balanced clean pop with vivid color clarity",
            swatchPrimaryHex = 0xFF34D399,
            swatchSecondaryHex = 0xFF0284C7,
            settings = ColorGradingSettings(
                lutPreset = LutPreset.NONE,
                exposure = 0.10f,
                contrast = 1.12f,
                saturation = 1.18f,
                sharpness = 25f
            )
        ),
        OpticalFilterPreset(
            id = "moody_emerald",
            name = "Moody Emerald",
            subtitle = "Forest shadow tint & restrained highlights",
            swatchPrimaryHex = 0xFF10B981,
            swatchSecondaryHex = 0xFF064E3B,
            settings = ColorGradingSettings(
                lutPreset = LutPreset.FUJI_ETERNA,
                temperature = -14f,
                tint = -24f,
                contrast = 1.20f,
                saturation = 0.96f,
                vignette = 22f
            )
        )
    )

    fun scaleSettings(preset: OpticalFilterPreset, intensity: Float): ColorGradingSettings {
        val t = intensity.coerceIn(0f, 1f)
        if (preset.id == "original" || t <= 0.01f) return ColorGradingSettings()
        val base = preset.settings
        fun lerp(a: Float, b: Float): Float = a + (b - a) * t
        return base.copy(
            exposure = lerp(0f, base.exposure),
            contrast = lerp(1.0f, base.contrast),
            temperature = lerp(0f, base.temperature),
            tint = lerp(0f, base.tint),
            highlights = lerp(0f, base.highlights),
            shadows = lerp(0f, base.shadows),
            saturation = lerp(1.0f, base.saturation),
            vignette = lerp(0f, base.vignette),
            sharpness = lerp(0f, base.sharpness),
            lutIntensity = t
        )
    }
}

@Composable
fun OpticalFiltersDialog(
    currentSettings: ColorGradingSettings,
    targetClipTitle: String?,
    onApplyFilter: (ColorGradingSettings, String) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = studioPalette()
    val uiConfig = studioUiConfig()
    var selectedPreset by remember(currentSettings.lutPreset) {
        mutableStateOf(
            OpticalFilterCatalog.presets.firstOrNull {
                it.settings.lutPreset == currentSettings.lutPreset && it.id != "original"
            } ?: OpticalFilterCatalog.presets.first()
        )
    }
    var intensity by remember(currentSettings.lutIntensity) {
        mutableFloatStateOf(currentSettings.lutIntensity.coerceIn(0f, 1f))
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .heightIn(max = 640.dp)
                .clip(uiConfig.cardShape)
                .testTag("optical_filters_dialog"),
            color = palette.darkBg,
            shape = uiConfig.cardShape,
            border = BorderStroke(1.dp, palette.border)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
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
                            imageVector = Icons.Default.FilterVintage,
                            contentDescription = null,
                            tint = palette.accentPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                        Column {
                            Text(
                                text = "Optical Color Filters",
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.textPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = targetClipTitle?.let { "Target Clip: $it" } ?: "Master Project Look",
                                color = palette.accentPrimary,
                                fontSize = 11.sp
                            )
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("optical_filters_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close Filters",
                            tint = palette.textSecondary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Filter Strength Slider
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Strength",
                        color = palette.textSecondary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Slider(
                        value = intensity,
                        onValueChange = { intensity = it },
                        valueRange = 0f..1f,
                        colors = SliderDefaults.colors(
                            thumbColor = palette.accentPrimary,
                            activeTrackColor = palette.accentPrimary,
                            inactiveTrackColor = palette.border
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("optical_filter_strength_slider")
                    )
                    Text(
                        text = "${(intensity * 100).toInt()}%",
                        color = palette.accentPrimary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 140.dp),
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .heightIn(max = 360.dp)
                        .testTag("optical_filters_grid"),
                    contentPadding = PaddingValues(vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(OpticalFilterCatalog.presets, key = { it.id }) { preset ->
                        val isSelected = preset.id == selectedPreset.id
                        Surface(
                            color = if (isSelected) palette.accentContainer else palette.surfaceVariant,
                            shape = uiConfig.cardShape,
                            border = BorderStroke(
                                if (isSelected) 2.dp else 1.dp,
                                if (isSelected) palette.accentPrimary else palette.border
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(uiConfig.cardShape)
                                .clickable {
                                    selectedPreset = preset
                                    val scaled = OpticalFilterCatalog.scaleSettings(preset, intensity)
                                    onApplyFilter(scaled, preset.name)
                                }
                                .testTag("optical_filter_card_${preset.id}")
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(42.dp)
                                        .clip(uiConfig.buttonShape)
                                        .background(
                                            Brush.linearGradient(
                                                colors = listOf(
                                                    Color(preset.swatchPrimaryHex),
                                                    Color(preset.swatchSecondaryHex)
                                                )
                                            )
                                        )
                                        .border(1.dp, Color.White.copy(alpha = 0.18f), uiConfig.buttonShape)
                                ) {
                                    if (isSelected) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = "Selected Filter",
                                            tint = Color.White,
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .padding(4.dp)
                                                .size(16.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = preset.name,
                                    color = if (isSelected) palette.onAccentContainer else palette.textPrimary,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = preset.subtitle,
                                    color = palette.textMuted,
                                    fontSize = 10.sp,
                                    maxLines = 2,
                                    lineHeight = 12.sp,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            selectedPreset = OpticalFilterCatalog.presets.first()
                            intensity = 1.0f
                            onApplyFilter(ColorGradingSettings(), "Original")
                            onDismiss()
                        },
                        shape = uiConfig.buttonShape,
                        modifier = Modifier
                            .weight(1f)
                            .height(uiConfig.scaledDp(42f))
                            .testTag("optical_filters_reset_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.RestartAlt,
                            contentDescription = "Reset Filter",
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.size(4.dp))
                        Text("Reset", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }

                    Button(
                        onClick = {
                            val scaled = OpticalFilterCatalog.scaleSettings(selectedPreset, intensity)
                            onApplyFilter(scaled, selectedPreset.name)
                            onDismiss()
                        },
                        shape = uiConfig.buttonShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.accentPrimary,
                            contentColor = palette.onAccentPrimary
                        ),
                        modifier = Modifier
                            .weight(1.4f)
                            .height(uiConfig.scaledDp(42f))
                            .testTag("optical_filters_apply_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.size(4.dp))
                        Text("Apply ${selectedPreset.name}", fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                }
            }
        }
    }
}
