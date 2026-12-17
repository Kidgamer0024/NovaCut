package com.kidgamer0022.supernova.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.WbIncandescent
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kidgamer0022.supernova.model.ClipBlendMode
import com.kidgamer0022.supernova.model.LightConfig
import com.kidgamer0022.supernova.model.LightType
import com.kidgamer0022.supernova.ui.theme.studioPalette
import java.util.Locale

@Composable
fun LightOptionsCard(
    lightConfig: LightConfig,
    blendMode: ClipBlendMode,
    onUpdateLightConfig: (LightConfig) -> Unit,
    onUpdateBlendMode: (ClipBlendMode) -> Unit,
    onOpenLightStudio: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val palette = studioPalette()
    val effectiveBlendMode = if (blendMode == ClipBlendMode.NORMAL && lightConfig.blendAdd) {
        ClipBlendMode.ADD
    } else {
        blendMode
    }

    Surface(
        color = palette.surfaceVariant,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, palette.border),
        modifier = modifier
            .fillMaxWidth()
            .testTag("light_options_card")
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.WbIncandescent,
                        contentDescription = null,
                        tint = Color(lightConfig.colorHex),
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Light Source Properties",
                        color = palette.textPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                }
                IconButton(
                    onClick = {
                        onUpdateLightConfig(LightConfig())
                        onUpdateBlendMode(ClipBlendMode.ADD)
                    },
                    modifier = Modifier
                        .testTag("light_reset_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.RestartAlt,
                        contentDescription = "Reset Light Options",
                        tint = palette.textSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Button(
                onClick = onOpenLightStudio,
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.accentPrimary,
                    contentColor = palette.onAccentPrimary
                ),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("open_light_studio_button")
            ) {
                Icon(Icons.Default.Tune, contentDescription = null, modifier = Modifier.size(16.dp))
                androidx.compose.foundation.layout.Spacer(modifier = Modifier.width(6.dp))
                Text("Open Light Studio (${lightConfig.presetStyle.label})", fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }

            // 1. Light Type Selector
            Text("Light Type", color = palette.textSecondary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(LightType.entries, key = { it.name }) { lType ->
                    val sel = lType == lightConfig.type
                    Surface(
                        color = if (sel) palette.accentPrimary else palette.cardBg,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, if (sel) palette.accentPrimary else palette.border),
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onUpdateLightConfig(lightConfig.copy(type = lType)) }
                            .testTag("light_type_${lType.name.lowercase()}")
                    ) {
                        Text(
                            text = lType.label,
                            color = if (sel) palette.onAccentPrimary else palette.textSecondary,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            }

            // 2. Light Color Swatches + Custom HSV Mixer
            Text("Light Color", color = palette.textSecondary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            Color3DPickerSection(
                materialColorHex = lightConfig.colorHex,
                onMaterialColorChange = { onUpdateLightConfig(lightConfig.copy(colorHex = it)) },
                testTagPrefix = "light_color"
            )

            // 3. Blending Type Selector (synchronized with blendAdd)
            Text("Blending Type", color = palette.textSecondary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(ClipBlendMode.entries, key = { it.name }) { mode ->
                    val sel = mode == effectiveBlendMode
                    Surface(
                        color = if (sel) palette.accentPrimary else palette.cardBg,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, if (sel) palette.accentPrimary else palette.border),
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable {
                                onUpdateBlendMode(mode)
                                onUpdateLightConfig(lightConfig.copy(blendAdd = (mode == ClipBlendMode.ADD)))
                            }
                            .testTag("light_blend_${mode.name.lowercase()}")
                    ) {
                        Text(
                            text = mode.label,
                            color = if (sel) palette.onAccentPrimary else palette.textSecondary,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                        )
                    }
                }
            }

            // 4. Photometric & Beam Sliders
            LightSliderRow(
                label = "Intensity",
                value = lightConfig.intensity,
                range = 0.05f..2.5f,
                display = "${(lightConfig.intensity * 100).toInt()}%",
                onValueChange = { onUpdateLightConfig(lightConfig.copy(intensity = it)) }
            )
            LightSliderRow(
                label = "Radius",
                value = lightConfig.radius,
                range = 40f..500f,
                display = "${lightConfig.radius.toInt()}px",
                onValueChange = { onUpdateLightConfig(lightConfig.copy(radius = it)) }
            )
            LightSliderRow(
                label = "Angle",
                value = lightConfig.angleDegrees,
                range = 0f..360f,
                display = "${lightConfig.angleDegrees.toInt()}°",
                onValueChange = { onUpdateLightConfig(lightConfig.copy(angleDegrees = it)) }
            )
            LightSliderRow(
                label = "Spread",
                value = lightConfig.coneSpreadDegrees,
                range = 15f..120f,
                display = "${lightConfig.coneSpreadDegrees.toInt()}°",
                onValueChange = { onUpdateLightConfig(lightConfig.copy(coneSpreadDegrees = it)) }
            )
            LightSliderRow(
                label = "Feather",
                value = lightConfig.feather,
                range = 0.1f..1f,
                display = "${(lightConfig.feather * 100).toInt()}%",
                onValueChange = { onUpdateLightConfig(lightConfig.copy(feather = it)) }
            )

            // 5. Pulse & Additive Glow Toggles
            LightSwitchRow(
                label = "Pulsing Light",
                checked = lightConfig.pulsing,
                testTag = "light_pulsing_switch"
            ) {
                onUpdateLightConfig(lightConfig.copy(pulsing = it))
            }
            if (lightConfig.pulsing) {
                LightSliderRow(
                    label = "Pulse Spd",
                    value = lightConfig.pulseSpeed,
                    range = 0.2f..4.0f,
                    display = String.format(Locale.US, "%.1fx", lightConfig.pulseSpeed),
                    onValueChange = { onUpdateLightConfig(lightConfig.copy(pulseSpeed = it)) }
                )
            }
            LightSwitchRow(
                label = "Additive Glow Blend",
                checked = effectiveBlendMode == ClipBlendMode.ADD,
                testTag = "light_blend_add_switch"
            ) { isAdd ->
                onUpdateLightConfig(lightConfig.copy(blendAdd = isAdd))
                onUpdateBlendMode(if (isAdd) ClipBlendMode.ADD else ClipBlendMode.NORMAL)
            }
        }
    }
}

@Composable
private fun LightSwitchRow(
    label: String,
    checked: Boolean,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    val palette = studioPalette()
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = palette.textSecondary, fontSize = 11.sp)
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = palette.onAccentPrimary,
                checkedTrackColor = palette.accentPrimary,
                uncheckedThumbColor = palette.textMuted,
                uncheckedTrackColor = palette.darkBg
            ),
            modifier = Modifier.testTag(testTag)
        )
    }
}

@Composable
private fun LightSliderRow(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    display: String,
    onValueChange: (Float) -> Unit
) {
    val palette = studioPalette()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(30.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = label,
            color = palette.textMuted,
            fontSize = 10.sp,
            modifier = Modifier.width(56.dp)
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
            text = display,
            color = palette.accentPrimary,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.width(42.dp)
        )
    }
}
