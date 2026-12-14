package com.kidgamer0022.supernova.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kidgamer0022.supernova.ui.theme.studioPalette
import java.util.Locale

private val STUDIO_3D_COLOR_SWATCHES = listOf(
    0xFFFFFFFFL,
    0xFF00E5FFL,
    0xFF10E878L,
    0xFFD580FFL,
    0xFFFFB020L,
    0xFFFF4D6DL,
    0xFF38BDF8L,
    0xFFF1F5F9L,
    0xFF1E293BL,
    0xFFFFD600L,
    0xFFFF2E93L,
    0xFF2DD4BFL,
    0xFFFF6D00L,
    0xFF6366F1L,
    0xFFA3E635L
)

private val STUDIO_3D_EDGE_SWATCHES = listOf(
    0x00000000L, // Auto
    0xFFFFFFFFL,
    0xFF00E5FFL,
    0xFFFF4D6DL,
    0xFFFFD600L,
    0xFF10E878L,
    0xFFD580FFL,
    0xFF0F172AL
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun Color3DPickerSection(
    materialColorHex: Long,
    onMaterialColorChange: (Long) -> Unit,
    edgeColorHex: Long = 0L,
    onEdgeColorChange: ((Long) -> Unit)? = null,
    testTagPrefix: String = "color3d",
    expandedByDefault: Boolean = false
) {
    val palette = studioPalette()
    var showHsvSliders by remember { mutableStateOf(expandedByDefault) }
    val hsv = remember(materialColorHex) {
        val out = FloatArray(3)
        android.graphics.Color.colorToHSV(materialColorHex.toInt(), out)
        out
    }
    val hexLabel = remember(materialColorHex) {
        String.format(Locale.US, "#%06X", (materialColorHex and 0xFFFFFFL))
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(Color(materialColorHex))
                        .border(1.5.dp, palette.textPrimary, CircleShape)
                )
                Text(
                    text = "Color  $hexLabel",
                    color = palette.textPrimary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Surface(
                color = if (showHsvSliders) palette.accentContainer else palette.surfaceVariant,
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, if (showHsvSliders) palette.accentPrimary else palette.border),
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { showHsvSliders = !showHsvSliders }
                    .testTag("${testTagPrefix}_hsv_toggle")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Palette,
                        contentDescription = "Custom Color Wheel",
                        tint = if (showHsvSliders) palette.onAccentContainer else palette.accentPrimary,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = if (showHsvSliders) "Hide Mixer" else "Custom Color",
                        color = if (showHsvSliders) palette.onAccentContainer else palette.textPrimary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Expanded Palette Swatches
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(7.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            STUDIO_3D_COLOR_SWATCHES.forEach { hex ->
                val selected = (hex and 0xFFFFFFL) == (materialColorHex and 0xFFFFFFL)
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(Color(hex))
                        .border(
                            width = if (selected) 2.5.dp else 1.dp,
                            color = if (selected) palette.accentPrimary else palette.border,
                            shape = CircleShape
                        )
                        .clickable { onMaterialColorChange(hex) }
                        .testTag("${testTagPrefix}_swatch_${String.format(Locale.US, "%06x", hex and 0xFFFFFFL)}")
                )
            }
        }

        if (showHsvSliders) {
            Surface(
                color = palette.darkBg.copy(alpha = 0.55f),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, palette.border),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("${testTagPrefix}_hsv_panel")
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    // Rainbow Hue Gradient Strip
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        Color.Red,
                                        Color.Yellow,
                                        Color.Green,
                                        Color.Cyan,
                                        Color.Blue,
                                        Color.Magenta,
                                        Color.Red
                                    )
                                )
                            )
                    )
                    HsvSliderRow(
                        label = "Hue",
                        value = hsv[0],
                        range = 0f..360f,
                        display = "${hsv[0].toInt()}°",
                        accent = Color(hsvToColorHex(hsv[0], 1f, 1f)),
                        testTag = "${testTagPrefix}_hue_slider"
                    ) { newHue ->
                        onMaterialColorChange(
                            hsvToColorHex(
                                newHue,
                                hsv[1].coerceAtLeast(0.18f),
                                hsv[2].coerceAtLeast(0.25f)
                            )
                        )
                    }
                    HsvSliderRow(
                        label = "Sat",
                        value = hsv[1],
                        range = 0f..1f,
                        display = "${(hsv[1] * 100).toInt()}%",
                        accent = palette.accentPrimary,
                        testTag = "${testTagPrefix}_sat_slider"
                    ) { newSat ->
                        onMaterialColorChange(hsvToColorHex(hsv[0], newSat, hsv[2].coerceAtLeast(0.10f)))
                    }
                    HsvSliderRow(
                        label = "Bright",
                        value = hsv[2],
                        range = 0.05f..1f,
                        display = "${(hsv[2] * 100).toInt()}%",
                        accent = palette.accentPrimary,
                        testTag = "${testTagPrefix}_val_slider"
                    ) { newVal ->
                        onMaterialColorChange(hsvToColorHex(hsv[0], hsv[1], newVal))
                    }
                }
            }
        }

        if (onEdgeColorChange != null) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Text(
                    text = "Edge",
                    color = palette.textMuted,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.width(34.dp)
                )
                STUDIO_3D_EDGE_SWATCHES.forEach { eHex ->
                    val selected = edgeColorHex == eHex
                    if (eHex == 0L) {
                        Surface(
                            color = if (selected) palette.accentContainer else palette.surfaceVariant,
                            shape = RoundedCornerShape(6.dp),
                            border = BorderStroke(1.dp, if (selected) palette.accentPrimary else palette.border),
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable { onEdgeColorChange(0L) }
                                .testTag("${testTagPrefix}_edge_auto")
                        ) {
                            Text(
                                text = "Auto",
                                color = if (selected) palette.onAccentContainer else palette.textSecondary,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                            )
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .size(20.dp)
                                .clip(CircleShape)
                                .background(Color(eHex))
                                .border(
                                    width = if (selected) 2.2.dp else 1.dp,
                                    color = if (selected) palette.accentPrimary else palette.border,
                                    shape = CircleShape
                                )
                                .clickable { onEdgeColorChange(eHex) }
                                .testTag("${testTagPrefix}_edge_${String.format(Locale.US, "%06x", eHex and 0xFFFFFFL)}")
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HsvSliderRow(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    display: String,
    accent: Color,
    testTag: String,
    onValueChange: (Float) -> Unit
) {
    val palette = studioPalette()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(30.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = label,
            color = palette.textSecondary,
            fontSize = 10.sp,
            modifier = Modifier.width(38.dp)
        )
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onValueChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = accent,
                activeTrackColor = accent,
                inactiveTrackColor = palette.border
            ),
            modifier = Modifier
                .weight(1f)
                .testTag(testTag)
        )
        Spacer(modifier = Modifier.width(2.dp))
        Text(
            text = display,
            color = palette.accentPrimary,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.width(34.dp)
        )
    }
}
