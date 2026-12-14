package com.kidgamer0022.supernova.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kidgamer0022.supernova.model.ClipBlendMode
import com.kidgamer0022.supernova.model.ShapeConfig
import com.kidgamer0022.supernova.model.ShapeType
import com.kidgamer0022.supernova.ui.theme.studioPalette
import java.util.Locale

@Composable
fun ShapeOptionsCard(
    shapeConfig: ShapeConfig,
    blendMode: ClipBlendMode,
    onUpdateShapeConfig: (ShapeConfig) -> Unit,
    onUpdateBlendMode: (ClipBlendMode) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = studioPalette()
    val hasFill = shapeConfig.fillColor != 0L
    val hasStroke = shapeConfig.strokeColor != 0L && shapeConfig.strokeWidth > 0f

    Surface(
        color = palette.surfaceVariant,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, palette.border),
        modifier = modifier
            .fillMaxWidth()
            .testTag("shape_options_card")
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            // Header + Live Mini Shape Preview + Reset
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
                            .size(30.dp)
                            .clip(RoundedCornerShape(6.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.size(26.dp)) {
                            translate(left = size.width / 2f, top = size.height / 2f) {
                                drawVectorShapeGeometry(
                                    type = shapeConfig.type,
                                    shapeSize = size.minDimension * 0.78f,
                                    fillColor = Color(shapeConfig.fillColor),
                                    strokeColor = Color(shapeConfig.strokeColor),
                                    strokeWidth = shapeConfig.strokeWidth.coerceAtMost(4f),
                                    cornerRadius = shapeConfig.cornerRadius * 0.35f
                                )
                            }
                        }
                    }
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Category,
                                contentDescription = null,
                                tint = palette.accentPrimary,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "Shape Properties",
                                color = palette.textPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                        }
                        Text(
                            text = shapeConfig.type.label,
                            color = palette.textMuted,
                            fontSize = 10.sp
                        )
                    }
                }
                IconButton(
                    onClick = {
                        onUpdateShapeConfig(ShapeConfig(type = shapeConfig.type))
                        onUpdateBlendMode(ClipBlendMode.NORMAL)
                    },
                    modifier = Modifier
                        .size(32.dp)
                        .testTag("shape_reset_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.RestartAlt,
                        contentDescription = "Reset Shape Colors",
                        tint = palette.textSecondary,
                        modifier = Modifier.size(17.dp)
                    )
                }
            }

            // Shape Type Picker
            Text("Geometry", color = palette.textSecondary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(ShapeType.entries, key = { it.name }) { sType ->
                    val active = sType == shapeConfig.type
                    Surface(
                        color = if (active) palette.accentContainer else palette.cardBg,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, if (active) palette.accentPrimary else palette.border),
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onUpdateShapeConfig(shapeConfig.copy(type = sType)) }
                            .testTag("shape_opt_type_${sType.name.lowercase()}")
                    ) {
                        Text(
                            text = sType.label,
                            color = if (active) palette.onAccentContainer else palette.textSecondary,
                            fontSize = 10.sp,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                        )
                    }
                }
            }

            // Fill Color Section
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Fill Color", color = palette.textSecondary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                Surface(
                    color = if (!hasFill) palette.accentContainer else palette.cardBg,
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(1.dp, if (!hasFill) palette.accentPrimary else palette.border),
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable {
                            onUpdateShapeConfig(
                                shapeConfig.copy(fillColor = if (hasFill) 0L else 0xFF00E5FFL)
                            )
                        }
                        .testTag("shape_no_fill_toggle")
                ) {
                    Text(
                        text = if (hasFill) "No Fill" else "Fill Off",
                        color = if (!hasFill) palette.onAccentContainer else palette.textSecondary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
            Color3DPickerSection(
                materialColorHex = if (hasFill) shapeConfig.fillColor else 0xFF00E5FFL,
                onMaterialColorChange = { onUpdateShapeConfig(shapeConfig.copy(fillColor = it)) },
                testTagPrefix = "shape_fill"
            )

            // Outline / Stroke Color Section
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Outline Color", color = palette.textSecondary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                Surface(
                    color = if (!hasStroke) palette.accentContainer else palette.cardBg,
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(1.dp, if (!hasStroke) palette.accentPrimary else palette.border),
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable {
                            if (hasStroke) {
                                onUpdateShapeConfig(shapeConfig.copy(strokeColor = 0L))
                            } else {
                                onUpdateShapeConfig(
                                    shapeConfig.copy(
                                        strokeColor = 0xFFFFFFFFL,
                                        strokeWidth = shapeConfig.strokeWidth.coerceAtLeast(3f)
                                    )
                                )
                            }
                        }
                        .testTag("shape_no_stroke_toggle")
                ) {
                    Text(
                        text = if (hasStroke) "Hide Outline" else "Outline Off",
                        color = if (!hasStroke) palette.onAccentContainer else palette.textSecondary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
            Color3DPickerSection(
                materialColorHex = if (shapeConfig.strokeColor != 0L) shapeConfig.strokeColor else 0xFFFFFFFFL,
                onMaterialColorChange = {
                    onUpdateShapeConfig(
                        shapeConfig.copy(
                            strokeColor = it,
                            strokeWidth = shapeConfig.strokeWidth.coerceAtLeast(2f)
                        )
                    )
                },
                testTagPrefix = "shape_stroke"
            )

            // Stroke Width & Corner Radius Sliders
            ShapeSliderRow(
                label = "Outline",
                value = shapeConfig.strokeWidth,
                range = 0f..24f,
                display = "${String.format(Locale.US, "%.1f", shapeConfig.strokeWidth)}px",
                testTag = "shape_stroke_width_slider",
                onValueChange = { onUpdateShapeConfig(shapeConfig.copy(strokeWidth = it)) }
            )
            ShapeSliderRow(
                label = "Corners",
                value = shapeConfig.cornerRadius,
                range = 0f..48f,
                display = "${shapeConfig.cornerRadius.toInt()}dp",
                testTag = "shape_corner_radius_slider",
                onValueChange = { onUpdateShapeConfig(shapeConfig.copy(cornerRadius = it)) }
            )

            // Blending Type
            Text("Blending Mode", color = palette.textSecondary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(ClipBlendMode.entries, key = { it.name }) { mode ->
                    val active = mode == blendMode
                    Surface(
                        color = if (active) palette.accentPrimary else palette.cardBg,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, if (active) palette.accentPrimary else palette.border),
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onUpdateBlendMode(mode) }
                            .testTag("shape_blend_${mode.name.lowercase()}")
                    ) {
                        Text(
                            text = mode.label,
                            color = if (active) palette.onAccentPrimary else palette.textSecondary,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ShapeSliderRow(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    display: String,
    testTag: String,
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
            modifier = Modifier
                .weight(1f)
                .testTag(testTag)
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
