package com.kidgamer0022.supernova.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kidgamer0022.supernova.engine.EffectRenderer
import com.kidgamer0022.supernova.model.ClipItem
import com.kidgamer0022.supernova.model.ClipType
import com.kidgamer0022.supernova.model.EffectKernel
import com.kidgamer0022.supernova.model.EffectType
import com.kidgamer0022.supernova.model.VideoEffect
import com.kidgamer0022.supernova.ui.theme.studioPalette
import kotlinx.coroutines.delay
import java.util.Locale

private data class AnimatedBgPreset(
    val id: String,
    val title: String,
    val subtitle: String,
    val kernel: EffectKernel,
    val baseColorHex: Long,
    val primaryColorHex: Long,
    val secondaryColorHex: Long
)

private val ANIMATED_BG_PRESETS = listOf(
    AnimatedBgPreset("plasma_wave", "Plasma Flow", "Organic nebula waves", EffectKernel.PLASMA_WAVE, 0xFF0A0E17L, 0xFF38BDF8L, 0xFFA855F7L),
    AnimatedBgPreset("aurora_ribbons", "Aurora Ribbons", "Polar light curtains", EffectKernel.AURORA_RIBBONS, 0xFF07111AL, 0xFF10E878L, 0xFF00E5FFL),
    AnimatedBgPreset("tunnel_rings", "Hyperspace Rings", "Concentric warp rings", EffectKernel.TUNNEL_RINGS, 0xFF090814L, 0xFFD580FFL, 0xFF38BDF8L),
    AnimatedBgPreset("starfield_warp", "Starfield Warp", "Light-speed star streaks", EffectKernel.STARFIELD_WARP, 0xFF05070DL, 0xFFFFFFFFL, 0xFF38BDF8L),
    AnimatedBgPreset("liquid_mesh", "Liquid Mesh", "Fluid gradient blobs", EffectKernel.LIQUID_MESH, 0xFF100A1CL, 0xFFFF4D6DL, 0xFFFFB020L),
    AnimatedBgPreset("radial_checker", "Motion Checker", "Retro kinetic grid", EffectKernel.RADIAL_CHECKER, 0xFF0F172AL, 0xFFFFD600L, 0xFF00E5FFL)
)

@Composable
fun AnimatedBackgroundsMenu(
    currentTimeMs: Long,
    onAddAnimatedBgClip: (ClipItem) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = studioPalette()
    var selectedPreset by remember { mutableStateOf(ANIMATED_BG_PRESETS.first()) }
    var baseBgHex by remember(selectedPreset) { mutableLongStateOf(selectedPreset.baseColorHex) }
    var primaryFxHex by remember(selectedPreset) { mutableLongStateOf(selectedPreset.primaryColorHex) }
    var secondaryFxHex by remember(selectedPreset) { mutableLongStateOf(selectedPreset.secondaryColorHex) }
    var speed by remember { mutableFloatStateOf(1.0f) }
    var intensity by remember { mutableFloatStateOf(0.85f) }
    var detail by remember { mutableFloatStateOf(0.65f) }
    var durationSec by remember { mutableFloatStateOf(6f) }
    var previewTimeMs by remember { mutableLongStateOf(0L) }

    LaunchedEffect(Unit) {
        while (true) {
            delay(32L)
            previewTimeMs += 32L
        }
    }

    val activeEffect = remember(selectedPreset, primaryFxHex, secondaryFxHex, speed, intensity, detail) {
        VideoEffect(
            type = EffectType.GLOW,
            customName = selectedPreset.title,
            category = "Animated Backgrounds",
            kernel = selectedPreset.kernel,
            intensity = intensity,
            speed = speed,
            paramA = detail,
            paramB = 0.5f,
            colorHex = primaryFxHex,
            secondaryColorHex = secondaryFxHex,
            supportsSecondaryColor = true,
            paramALabel = "Detail",
            paramBLabel = "Flow"
        )
    }

    val swatchChoices = remember {
        listOf(
            0xFF0A0E17L, 0xFF100A1CL, 0xFF00E5FFL, 0xFF38BDF8L,
            0xFFA855F7L, 0xFF10E878L, 0xFFFF4D6DL, 0xFFFFB020L, 0xFFFFFFFFL
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(10.dp)
            .testTag("animated_backgrounds_menu"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Live Animated Preview Stage
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = Color(baseBgHex),
            border = BorderStroke(1.dp, palette.accentPrimary.copy(alpha = 0.5f)),
            modifier = Modifier
                .fillMaxWidth()
                .height(116.dp)
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    clipRect {
                        drawRect(color = Color(baseBgHex))
                        translate(left = size.width / 2f, top = size.height / 2f) {
                            EffectRenderer.run {
                                drawEffectOverlay(
                                    effect = activeEffect,
                                    canvasW = size.width,
                                    canvasH = size.height,
                                    currentTimeMs = previewTimeMs
                                )
                            }
                        }
                    }
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color.Black.copy(alpha = 0.55f),
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(8.dp)
                ) {
                    Text(
                        text = "${selectedPreset.title} • ${selectedPreset.subtitle}",
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
        }

        // Pattern Gallery Selector
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            items(ANIMATED_BG_PRESETS, key = { it.id }) { preset ->
                val sel = preset.id == selectedPreset.id
                val previewFx = remember(preset) {
                    VideoEffect(
                        type = EffectType.GLOW,
                        kernel = preset.kernel,
                        intensity = 0.9f,
                        speed = 1.0f,
                        paramA = 0.65f,
                        colorHex = preset.primaryColorHex,
                        secondaryColorHex = preset.secondaryColorHex,
                        supportsSecondaryColor = true
                    )
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(preset.baseColorHex),
                    border = BorderStroke(if (sel) 2.dp else 1.dp, if (sel) palette.accentPrimary else palette.border),
                    modifier = Modifier
                        .width(98.dp)
                        .height(74.dp)
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { selectedPreset = preset }
                        .testTag("anim_bg_preset_${preset.id}")
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            clipRect {
                                translate(left = size.width / 2f, top = size.height / 2f) {
                                    EffectRenderer.run {
                                        drawEffectOverlay(
                                            effect = previewFx,
                                            canvasW = size.width,
                                            canvasH = size.height,
                                            currentTimeMs = previewTimeMs
                                        )
                                    }
                                }
                            }
                        }
                        Text(
                            text = preset.title,
                            color = Color.White,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .background(Color.Black.copy(alpha = 0.56f))
                                .padding(horizontal = 6.dp, vertical = 3.dp)
                        )
                    }
                }
            }
        }

        // Primary & Secondary Colors
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = palette.cardBg,
            border = BorderStroke(1.dp, palette.border),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Palette", color = palette.textSecondary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Primary", color = palette.textMuted, fontSize = 10.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        swatchChoices.drop(2).forEach { hex ->
                            val sel = primaryFxHex == hex
                            Box(
                                modifier = Modifier
                                    .size(20.dp)
                                    .clip(CircleShape)
                                    .background(Color(hex))
                                    .border(if (sel) 2.dp else 1.dp, if (sel) Color.White else palette.border, CircleShape)
                                    .clickable { primaryFxHex = hex }
                            )
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Base BG", color = palette.textMuted, fontSize = 10.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(0xFF0A0E17L, 0xFF07111AL, 0xFF100A1CL, 0xFF0F172AL, 0xFF000000L).forEach { hex ->
                            val sel = baseBgHex == hex
                            Box(
                                modifier = Modifier
                                    .size(20.dp)
                                    .clip(CircleShape)
                                    .background(Color(hex))
                                    .border(if (sel) 2.dp else 1.dp, if (sel) palette.accentPrimary else palette.border, CircleShape)
                                    .clickable { baseBgHex = hex }
                            )
                        }
                    }
                }
            }
        }

        // Motion Sliders
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = palette.cardBg,
            border = BorderStroke(1.dp, palette.border),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                AnimBgSliderRow("Speed", speed, 0.2f..3.0f, String.format(Locale.US, "%.1fx", speed)) { speed = it }
                AnimBgSliderRow("Intensity", intensity, 0.1f..1.0f, "${(intensity * 100).toInt()}%") { intensity = it }
                AnimBgSliderRow("Detail", detail, 0.1f..1.0f, "${(detail * 100).toInt()}%") { detail = it }

                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Duration", color = palette.textMuted, fontSize = 10.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(3f, 5f, 8f, 12f).forEach { sec ->
                            val sel = durationSec == sec
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (sel) palette.accentPrimary else palette.surfaceVariant,
                                border = BorderStroke(1.dp, if (sel) palette.accentPrimary else palette.border),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { durationSec = sec }
                            ) {
                                Text(
                                    text = "${sec.toInt()}s",
                                    color = if (sel) palette.onAccentPrimary else palette.textSecondary,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        Button(
            onClick = {
                onAddAnimatedBgClip(
                    ClipItem(
                        title = selectedPreset.title,
                        type = ClipType.COLOR_BG,
                        colorHex = baseBgHex,
                        startTimeMs = currentTimeMs.coerceAtLeast(0L),
                        durationMs = (durationSec * 1000L).toLong().coerceIn(1000L, 60_000L),
                        effects = listOf(activeEffect)
                    )
                )
            },
            colors = ButtonDefaults.buttonColors(
                containerColor = palette.accentPrimary,
                contentColor = palette.onAccentPrimary
            ),
            shape = RoundedCornerShape(12.dp),
            contentPadding = PaddingValues(vertical = 12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("confirm_animated_bg_button")
        ) {
            Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Add Animated Background", fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun AnimBgSliderRow(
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
            .height(28.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(label, color = palette.textMuted, fontSize = 10.sp, modifier = Modifier.width(56.dp))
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
        Text(display, color = palette.accentPrimary, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.width(40.dp))
    }
}
