package com.kidgamer0022.supernova.ui.components

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.ColorLens
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.LinkOff
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kidgamer0022.supernova.data.EffectCatalog
import com.kidgamer0022.supernova.model.EffectKernel
import com.kidgamer0022.supernova.model.EffectType
import com.kidgamer0022.supernova.model.VideoEffect
import com.kidgamer0022.supernova.ui.theme.studioPalette
import com.kidgamer0022.supernova.ui.theme.studioUiConfig
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun EffectsStackEditor(
    effects: List<VideoEffect>,
    onAddEffect: (EffectType) -> Unit,
    onUpdateEffect: (VideoEffect) -> Unit,
    onDeleteEffect: (String) -> Unit,
    onOpenEffectLibrary: () -> Unit = {},
    clipDurationMs: Long = 5000L,
    clipPlayheadOffsetMs: Long = 0L,
    onMoveEffectOrder: ((String, Boolean) -> Unit)? = null,
    onMoveEffectWindow: ((String, Long, Long?) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val palette = studioPalette()
    val uiConfig = studioUiConfig()
    val strokeWidth = uiConfig.uiStyle.borderWidthDp.dp
    val totalCount = EffectCatalog.allPresets.size

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(palette.darkBg)
            .padding(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Applied Effects (${effects.size})",
                style = MaterialTheme.typography.labelMedium,
                color = palette.textPrimary,
                fontWeight = FontWeight.Bold
            )

            Surface(
                color = palette.accentPrimary.copy(alpha = 0.14f),
                shape = uiConfig.buttonShape,
                border = BorderStroke(strokeWidth, palette.accentPrimary),
                modifier = Modifier
                    .clip(uiConfig.buttonShape)
                    .clickable { onOpenEffectLibrary() }
                    .testTag("open_fx_library_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "Browse Effects",
                        tint = palette.accentPrimary,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "Browse FX ($totalCount+)",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.accentPrimary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        if (effects.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
                    .clip(uiConfig.cardShape)
                    .background(palette.surfaceVariant)
                    .clickable { onOpenEffectLibrary() },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "No effects applied to this clip yet.\nTap '+ Browse FX ($totalCount+)' to explore Animated Backgrounds, filters, blur, lighting, glitch & more.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary,
                    modifier = Modifier.padding(16.dp)
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                itemsIndexed(effects, key = { _, fx -> fx.id }) { idx, fx ->
                    EffectCard(
                        effect = fx,
                        onUpdate = onUpdateEffect,
                        onDelete = { onDeleteEffect(fx.id) },
                        canMoveUp = idx > 0,
                        canMoveDown = idx < effects.lastIndex,
                        onMoveOrder = onMoveEffectOrder?.let { mover -> { up -> mover(fx.id, up) } },
                        clipDurationMs = clipDurationMs,
                        clipPlayheadOffsetMs = clipPlayheadOffsetMs,
                        onMoveWindow = onMoveEffectWindow?.let { mover ->
                            { startMs, durMs -> mover(fx.id, startMs, durMs) }
                        }
                    )
                }
            }
        }
    }
}

fun hsvToColorHex(hue: Float, saturation: Float, value: Float): Long {
    val hsv = floatArrayOf(
        hue.coerceIn(0f, 360f),
        saturation.coerceIn(0f, 1f),
        value.coerceIn(0f, 1f)
    )
    val argb = android.graphics.Color.HSVToColor(255, hsv)
    return argb.toLong() and 0xFFFFFFFFL
}

fun colorHexToHsv(colorHex: Long): FloatArray {
    val hsv = FloatArray(3)
    android.graphics.Color.colorToHSV(colorHex.toInt(), hsv)
    return hsv
}

@Composable
internal fun EffectCard(
    effect: VideoEffect,
    onUpdate: (VideoEffect) -> Unit,
    onDelete: () -> Unit,
    canMoveUp: Boolean = false,
    canMoveDown: Boolean = false,
    onMoveOrder: ((Boolean) -> Unit)? = null,
    clipDurationMs: Long = 5000L,
    clipPlayheadOffsetMs: Long = 0L,
    onMoveWindow: ((Long, Long?) -> Unit)? = null
) {
    val palette = studioPalette()
    val uiConfig = studioUiConfig()
    val strokeWidth = uiConfig.uiStyle.borderWidthDp.dp
    val accent = if (effect.colorHex != 0L) {
        Color(effect.colorHex)
    } else {
        Color(EffectCatalog.accentHexForCategory(effect.effectiveCategory))
    }
    val secondaryAccent = if (effect.supportsSecondaryColor && effect.secondaryColorHex != 0L) {
        Color(effect.secondaryColorHex)
    } else {
        accent.copy(alpha = 0.72f)
    }
    val preset = remember(effect.presetId) { effect.presetId?.let { EffectCatalog.findById(it) } }
    var showCustomColor by remember(effect.id) { mutableStateOf(false) }
    var showSecondaryColor by remember(effect.id) { mutableStateOf(false) }
    var timingExpanded by remember(effect.id) { mutableStateOf(true) }
    var previewLinked by remember(effect.id) { mutableStateOf(true) }
    var previewPlaying by remember(effect.id) { mutableStateOf(true) }

    val fxColorSwatches = remember {
        listOf(
            0xFFF8FAFCL,
            0xFFE2E8F0L,
            0xFFCBD5E1L,
            0xFF94A3B8L,
            0xFF64748BL,
            0xFF475569L
        )
    }

    val hsv = remember(effect.colorHex) { colorHexToHsv(effect.colorHex) }
    val hexString = remember(effect.colorHex) {
        String.format(Locale.US, "#%06X", (effect.colorHex and 0xFFFFFFL).toInt())
    }
    val secondaryHsv = remember(effect.secondaryColorHex) { colorHexToHsv(effect.secondaryColorHex) }
    val secondaryHexString = remember(effect.secondaryColorHex) {
        String.format(Locale.US, "#%06X", (effect.secondaryColorHex and 0xFFFFFFL).toInt())
    }

    val resetToDefaults = {
        if (preset != null) {
            onUpdate(
                effect.copy(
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
                    copyBgTintMix = preset.defaultCopyBgTintMix,
                    motionCurve = "Ease In-Out",
                    playbackMode = "Loop"
                )
            )
        } else {
            onUpdate(
                effect.copy(
                    intensity = 0.6f,
                    speed = 1.0f,
                    paramA = 0.5f,
                    paramB = 0.5f,
                    paramC = 0.5f,
                    variantEnabled = false,
                    depthTiltX = 14f,
                    depthTiltY = -20f,
                    depthExtrusion = 0.60f,
                    depthSlices = 14,
                    depthPerspective = 0.50f,
                    depthRimLight = 0.60f,
                    depthShadowStrength = 0.55f,
                    depthAutoOrbit = false,
                    copyBgMirrorCount = 2,
                    copyBgLayoutMode = "Flip H",
                    copyBgSpread = 0.55f,
                    copyBgScaleStep = 0.90f,
                    copyBgAngleDeg = 0f,
                    copyBgOpacityDecay = 0.68f,
                    copyBgFlipAlternate = true,
                    copyBgTintMix = 0.24f,
                    motionCurve = "Ease In-Out",
                    playbackMode = "Loop"
                )
            )
        }
    }

    val previewPrimary = if (previewLinked) accent else Color(preset?.defaultColorHex ?: effect.colorHex)
    val previewSecondary = if (previewLinked) secondaryAccent else Color(preset?.defaultSecondaryColorHex ?: effect.secondaryColorHex)
    val previewSpeed = if (previewLinked) effect.speed else (preset?.defaultSpeed ?: 1.0f)
    val previewIntensity = if (previewLinked) effect.intensity else (preset?.defaultIntensity ?: 0.8f)
    val previewParamA = if (previewLinked) effect.paramA else (preset?.defaultParamA ?: 0.5f)
    val previewParamB = if (previewLinked) effect.paramB else (preset?.defaultParamB ?: 0.5f)
    val previewParamC = if (previewLinked) effect.paramC else (preset?.defaultParamC ?: 0.5f)
    val previewVariant = if (previewLinked) effect.variantEnabled else (preset?.defaultVariantEnabled ?: false)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("fx_option_card_${effect.id}"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Main Parameters & Preview Card
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .border(strokeWidth, palette.border, RoundedCornerShape(14.dp)),
            shape = RoundedCornerShape(14.dp),
            color = palette.surface
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Header: Thumbnail + Title & Subtitle + Enable/Reset/Delete
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = palette.darkBg,
                        border = BorderStroke(1.dp, palette.border),
                        modifier = Modifier
                            .width(108.dp)
                            .height(56.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onUpdate(effect.copy(isEnabled = !effect.isEnabled)) }
                    ) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            EffectLivePreviewCanvas(
                                kernel = effect.effectiveKernel,
                                primary = previewPrimary,
                                secondary = previewSecondary,
                                speed = previewSpeed,
                                idSeed = "hdr_${effect.id}",
                                animate = effect.isEnabled && previewPlaying,
                                intensity = previewIntensity,
                                paramA = previewParamA,
                                paramB = previewParamB,
                                paramC = previewParamC,
                                variantEnabled = previewVariant,
                                modifier = Modifier.fillMaxSize()
                            )
                            if (!effect.isEnabled) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(Color.Black.copy(alpha = 0.62f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "OFF",
                                        color = palette.textMuted,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = effect.effectiveName,
                                color = palette.textPrimary,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = if (effect.isEnabled) palette.accentContainer else palette.surfaceVariant,
                                border = BorderStroke(1.dp, if (effect.isEnabled) palette.accentPrimary.copy(alpha = 0.55f) else palette.border),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .clickable { onUpdate(effect.copy(isEnabled = !effect.isEnabled)) }
                                    .testTag("fx_enable_toggle_${effect.id}")
                            ) {
                                Text(
                                    text = if (effect.isEnabled) "ON" else "OFF",
                                    color = if (effect.isEnabled) palette.onAccentContainer else palette.textMuted,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        val kernelBadge = remember(effect.effectiveKernel) { kernelBadgeLabel(effect.effectiveKernel) }
                        Text(
                            text = "$kernelBadge • ${preset?.description ?: effect.effectiveCategory}",
                            color = palette.textMuted,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        Surface(
                            shape = CircleShape,
                            color = palette.surfaceVariant,
                            border = BorderStroke(1.dp, palette.border),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(34.dp)
                                .clip(CircleShape)
                                .clickable { resetToDefaults() }
                                .testTag("fx_reset_header_${effect.id}")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Refresh,
                                    contentDescription = "Reset Effect Parameters",
                                    tint = palette.textPrimary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }

                        Surface(
                            shape = CircleShape,
                            color = palette.surfaceVariant,
                            border = BorderStroke(1.dp, palette.border),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(34.dp)
                                .clip(CircleShape)
                                .clickable(onClick = onDelete)
                                .testTag("fx_delete_${effect.id}")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = "Remove Effect",
                                    tint = palette.textPrimary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }

                // Parameters (Left) + Preview Box (Right)
                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val wideEnough = maxWidth >= 310.dp

                    val slidersColumn: @Composable (Modifier) -> Unit = { colMod ->
                        Column(
                            modifier = colMod,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            EffectMockupSliderRow(
                                icon = Icons.Default.AutoAwesome,
                                label = "Mix",
                                value = effect.intensity,
                                range = 0f..1f,
                                accent = palette.textPrimary,
                                display = "${(effect.intensity * 100).toInt()}%",
                                onValueChange = { onUpdate(effect.copy(intensity = it)) }
                            )
                            EffectMockupSliderRow(
                                icon = Icons.Default.Speed,
                                label = "Speed",
                                value = effect.speed,
                                range = 0.1f..3.0f,
                                accent = palette.textPrimary,
                                display = String.format(Locale.US, "%.1fx", effect.speed),
                                onValueChange = { onUpdate(effect.copy(speed = it)) }
                            )
                            EffectMockupSliderRow(
                                icon = Icons.Default.Star,
                                label = effect.paramALabel,
                                value = effect.paramA,
                                range = 0f..1f,
                                accent = palette.textPrimary,
                                display = "${(effect.paramA * 100).toInt()}%",
                                onValueChange = { onUpdate(effect.copy(paramA = it)) }
                            )
                            EffectMockupSliderRow(
                                icon = Icons.Default.Tune,
                                label = effect.paramBLabel,
                                value = effect.paramB,
                                range = 0f..1f,
                                accent = palette.textPrimary,
                                display = "${(effect.paramB * 100).toInt()}%",
                                onValueChange = { onUpdate(effect.copy(paramB = it)) }
                            )
                            EffectMockupSliderRow(
                                icon = Icons.Default.Cloud,
                                label = effect.paramCLabel,
                                value = effect.paramC,
                                range = 0f..1f,
                                accent = palette.textPrimary,
                                display = "${(effect.paramC * 100).toInt()}%",
                                onValueChange = { onUpdate(effect.copy(paramC = it)) }
                            )
                        }
                    }

                    val previewPanel: @Composable (Modifier) -> Unit = { pMod ->
                        Row(
                            modifier = pMod,
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = palette.darkBg,
                                border = BorderStroke(1.dp, if (previewLinked) palette.accentPrimary.copy(alpha = 0.6f) else palette.border),
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .clickable { previewLinked = !previewLinked }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (previewLinked) Icons.Default.Link else Icons.Default.LinkOff,
                                        contentDescription = "Link sliders to preview",
                                        tint = if (previewLinked) palette.accentPrimary else palette.textMuted,
                                        modifier = Modifier.size(12.dp)
                                    )
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = palette.darkBg,
                                border = BorderStroke(1.dp, palette.border),
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(
                                    modifier = Modifier.padding(7.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "Preview",
                                        color = palette.textPrimary,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )

                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(74.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .border(1.dp, palette.border, RoundedCornerShape(8.dp))
                                            .clickable { previewPlaying = !previewPlaying },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        EffectLivePreviewCanvas(
                                            kernel = effect.effectiveKernel,
                                            primary = previewPrimary,
                                            secondary = previewSecondary,
                                            speed = previewSpeed,
                                            idSeed = "box_${effect.id}",
                                            animate = effect.isEnabled && previewPlaying,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                        Surface(
                                            shape = CircleShape,
                                            color = Color.White.copy(alpha = 0.24f),
                                            modifier = Modifier.size(30.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = if (previewPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                                    contentDescription = if (previewPlaying) "Pause preview" else "Play preview",
                                                    tint = Color.White,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    }

                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = palette.surfaceVariant,
                                        border = BorderStroke(1.dp, palette.border),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable { resetToDefaults() }
                                            .testTag("fx_reset_default_${effect.id}")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 5.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Refresh,
                                                contentDescription = null,
                                                tint = palette.textPrimary,
                                                modifier = Modifier.size(12.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = "Reset to Default",
                                                color = palette.textPrimary,
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (wideEnough) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            slidersColumn(Modifier.weight(1f))
                            previewPanel(Modifier.width(126.dp))
                        }
                    } else {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            slidersColumn(Modifier.fillMaxWidth())
                            previewPanel(Modifier.fillMaxWidth())
                        }
                    }
                }

                // Variant Mode Pill Row
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = palette.darkBg,
                    border = BorderStroke(1.dp, palette.border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.GridView,
                            contentDescription = null,
                            tint = palette.textSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = effect.variantLabel,
                            color = palette.textPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                        Text(
                            text = "Use alternate rendering mode for smoother effect",
                            color = palette.textMuted,
                            fontSize = 10.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Switch(
                            checked = effect.variantEnabled,
                            onCheckedChange = { onUpdate(effect.copy(variantEnabled = it)) },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = palette.accentPrimary,
                                checkedTrackColor = palette.accentPrimary.copy(alpha = 0.35f),
                                uncheckedThumbColor = palette.textMuted,
                                uncheckedTrackColor = palette.surfaceVariant
                            ),
                            modifier = Modifier
                                .size(width = 40.dp, height = 22.dp)
                                .testTag("fx_variant_switch_${effect.id}")
                        )
                    }
                }

                if (effect.effectiveKernel == EffectKernel.DEPTH_3D_EXTRUDE) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = palette.darkBg,
                        border = BorderStroke(1.dp, palette.accentPrimary.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("fx_3d_depth_controls_${effect.id}")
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
                                Text(
                                    text = "3D Depth & Perspective Controls",
                                    color = palette.accentPrimary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "Auto-Orbit",
                                        color = palette.textSecondary,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Switch(
                                        checked = effect.depthAutoOrbit,
                                        onCheckedChange = { onUpdate(effect.copy(depthAutoOrbit = it)) },
                                        colors = SwitchDefaults.colors(
                                            checkedThumbColor = palette.accentPrimary,
                                            checkedTrackColor = palette.accentPrimary.copy(alpha = 0.35f)
                                        ),
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("fx_3d_auto_orbit_${effect.id}")
                                    )
                                }
                            }

                            EffectMockupSliderRow(
                                icon = Icons.Default.Tune,
                                label = "Pitch (X)",
                                value = effect.depthTiltX,
                                range = -65f..65f,
                                accent = palette.accentPrimary,
                                display = "${effect.depthTiltX.roundToInt()}°",
                                onValueChange = { onUpdate(effect.copy(depthTiltX = it)) }
                            )
                            EffectMockupSliderRow(
                                icon = Icons.Default.Tune,
                                label = "Yaw (Y)",
                                value = effect.depthTiltY,
                                range = -65f..65f,
                                accent = palette.accentPrimary,
                                display = "${effect.depthTiltY.roundToInt()}°",
                                onValueChange = { onUpdate(effect.copy(depthTiltY = it)) }
                            )
                            EffectMockupSliderRow(
                                icon = Icons.Default.GridView,
                                label = "Extrusion",
                                value = effect.depthExtrusion,
                                range = 0.05f..1.50f,
                                accent = palette.accentPrimary,
                                display = String.format(Locale.US, "%.2fx", effect.depthExtrusion),
                                onValueChange = { onUpdate(effect.copy(depthExtrusion = it)) }
                            )
                            EffectMockupSliderRow(
                                icon = Icons.Default.GridView,
                                label = "Slices",
                                value = effect.depthSlices.toFloat(),
                                range = 4f..28f,
                                accent = palette.accentPrimary,
                                display = "${effect.depthSlices}",
                                onValueChange = { onUpdate(effect.copy(depthSlices = it.roundToInt().coerceIn(4, 28))) }
                            )
                            EffectMockupSliderRow(
                                icon = Icons.Default.AutoAwesome,
                                label = "FOV",
                                value = effect.depthPerspective,
                                range = 0.05f..1.0f,
                                accent = palette.accentPrimary,
                                display = "${(effect.depthPerspective * 100f).roundToInt()}%",
                                onValueChange = { onUpdate(effect.copy(depthPerspective = it)) }
                            )
                            EffectMockupSliderRow(
                                icon = Icons.Default.Star,
                                label = "Rim Glow",
                                value = effect.depthRimLight,
                                range = 0f..1f,
                                accent = palette.accentPrimary,
                                display = "${(effect.depthRimLight * 100f).roundToInt()}%",
                                onValueChange = { onUpdate(effect.copy(depthRimLight = it)) }
                            )
                            EffectMockupSliderRow(
                                icon = Icons.Default.Cloud,
                                label = "Shadow",
                                value = effect.depthShadowStrength,
                                range = 0f..1f,
                                accent = palette.accentPrimary,
                                display = "${(effect.depthShadowStrength * 100f).roundToInt()}%",
                                onValueChange = { onUpdate(effect.copy(depthShadowStrength = it)) }
                            )
                        }
                    }
                }

                if (effect.effectiveKernel == EffectKernel.COPY_BACKGROUND) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = palette.darkBg,
                        border = BorderStroke(1.dp, palette.accentPrimary.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("fx_copy_bg_controls_${effect.id}")
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Copy Background Mirror Controls",
                                color = palette.accentPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )

                            val layoutModes = listOf("Flip H", "Flip V", "Quad", "Radial", "Stack", "Tiled")
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                layoutModes.forEach { mode ->
                                    val isSel = effect.copyBgLayoutMode == mode
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (isSel) palette.accentPrimary else palette.surfaceVariant,
                                        border = BorderStroke(1.dp, if (isSel) palette.accentPrimary else palette.border),
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable { onUpdate(effect.copy(copyBgLayoutMode = mode)) }
                                            .testTag("fx_copy_bg_mode_${effect.id}_$mode")
                                    ) {
                                        Text(
                                            text = mode,
                                            color = if (isSel) palette.onAccentPrimary else palette.textPrimary,
                                            fontSize = 11.sp,
                                            fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal,
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                                        )
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.GridView,
                                        contentDescription = null,
                                        tint = palette.accentPrimary,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = "Mirrors (${effect.copyBgMirrorCount})",
                                        color = palette.textSecondary,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    IconButton(
                                        onClick = {
                                            val next = (effect.copyBgMirrorCount - 1).coerceAtLeast(1)
                                            onUpdate(effect.copy(copyBgMirrorCount = next))
                                        },
                                        modifier = Modifier
                                            .size(28.dp)
                                            .minimumInteractiveComponentSize()
                                            .testTag("fx_copy_bg_minus_${effect.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Remove,
                                            contentDescription = "Decrease Mirrors",
                                            tint = palette.textPrimary,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                    Surface(
                                        color = palette.surfaceVariant,
                                        shape = RoundedCornerShape(6.dp),
                                        modifier = Modifier.padding(horizontal = 2.dp)
                                    ) {
                                        Text(
                                            text = "${effect.copyBgMirrorCount}",
                                            color = palette.textPrimary,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            val next = (effect.copyBgMirrorCount + 1).coerceAtMost(12)
                                            onUpdate(effect.copy(copyBgMirrorCount = next))
                                        },
                                        modifier = Modifier
                                            .size(28.dp)
                                            .minimumInteractiveComponentSize()
                                            .testTag("fx_copy_bg_plus_${effect.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Add,
                                            contentDescription = "Increase Mirrors",
                                            tint = palette.textPrimary,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                            }

                            EffectMockupSliderRow(
                                icon = Icons.Default.Tune,
                                label = "Spread",
                                value = effect.copyBgSpread,
                                range = 0f..1.80f,
                                accent = palette.accentPrimary,
                                display = String.format(Locale.US, "%.2f", effect.copyBgSpread),
                                onValueChange = { onUpdate(effect.copy(copyBgSpread = it)) }
                            )

                            EffectMockupSliderRow(
                                icon = Icons.Default.AutoAwesome,
                                label = "Scale",
                                value = effect.copyBgScaleStep,
                                range = 0.25f..1.60f,
                                accent = palette.accentPrimary,
                                display = String.format(Locale.US, "%.2fx", effect.copyBgScaleStep),
                                onValueChange = { onUpdate(effect.copy(copyBgScaleStep = it)) }
                            )

                            EffectMockupSliderRow(
                                icon = Icons.Default.Tune,
                                label = "Angle",
                                value = effect.copyBgAngleDeg,
                                range = -180f..180f,
                                accent = palette.accentPrimary,
                                display = "${effect.copyBgAngleDeg.roundToInt()}°",
                                onValueChange = { onUpdate(effect.copy(copyBgAngleDeg = it)) }
                            )

                            EffectMockupSliderRow(
                                icon = Icons.Default.Star,
                                label = "Opacity",
                                value = effect.copyBgOpacityDecay,
                                range = 0.10f..1.0f,
                                accent = palette.accentPrimary,
                                display = "${(effect.copyBgOpacityDecay * 100f).roundToInt()}%",
                                onValueChange = { onUpdate(effect.copy(copyBgOpacityDecay = it)) }
                            )

                            EffectMockupSliderRow(
                                icon = Icons.Default.Palette,
                                label = "Backdrop Tint",
                                value = effect.copyBgTintMix,
                                range = 0f..1f,
                                accent = palette.accentPrimary,
                                display = "${(effect.copyBgTintMix * 100f).roundToInt()}%",
                                onValueChange = { onUpdate(effect.copy(copyBgTintMix = it)) }
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "Flip Alternate Mirrors",
                                        color = palette.textPrimary,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = if (effect.copyBgFlipAlternate) "Mirrored symmetry" else "Direct copies (clones)",
                                        color = palette.textMuted,
                                        fontSize = 10.sp
                                    )
                                }
                                Switch(
                                    checked = effect.copyBgFlipAlternate,
                                    onCheckedChange = { onUpdate(effect.copy(copyBgFlipAlternate = it)) },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = palette.accentPrimary,
                                        checkedTrackColor = palette.accentPrimary.copy(alpha = 0.35f)
                                    ),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("fx_copy_bg_flip_alt_${effect.id}")
                                )
                            }
                        }
                    }
                }
            }
        }

        // Move & Timing (Options) Panel
        Surface(
            color = palette.surface,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(strokeWidth, palette.border),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { timingExpanded = !timingExpanded },
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Movie,
                                contentDescription = null,
                                tint = palette.textPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Move & Timing (Options)",
                                color = palette.textPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            if (onMoveOrder != null) {
                                IconButton(
                                    onClick = { onMoveOrder(true) },
                                    enabled = canMoveUp,
                                    modifier = Modifier
                                        .size(28.dp)
                                        .testTag("fx_move_up_${effect.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.ArrowUpward,
                                        contentDescription = "Move Effect Up",
                                        tint = if (canMoveUp) palette.accentPrimary else palette.textMuted.copy(alpha = 0.3f),
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                                IconButton(
                                    onClick = { onMoveOrder(false) },
                                    enabled = canMoveDown,
                                    modifier = Modifier
                                        .size(28.dp)
                                        .testTag("fx_move_down_${effect.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.ArrowDownward,
                                        contentDescription = "Move Effect Down",
                                        tint = if (canMoveDown) palette.accentPrimary else palette.textMuted.copy(alpha = 0.3f),
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }
                            Icon(
                                imageVector = if (timingExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                contentDescription = if (timingExpanded) "Collapse Timing" else "Expand Timing",
                                tint = palette.textSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    AnimatedVisibility(visible = timingExpanded) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (onMoveWindow != null) {
                                val safeClipDur = clipDurationMs.coerceAtLeast(1000L)
                                val maxStart = maxOf((safeClipDur - 300L).coerceAtLeast(300L), 120_000L)
                                val startOffsetSec = (effect.startOffsetMs.coerceIn(0L, maxStart) / 1000f)

                                EffectMockupSliderRow(
                                    icon = Icons.Default.Schedule,
                                    label = "Start",
                                    value = effect.startOffsetMs.coerceIn(0L, maxStart).toFloat(),
                                    range = 0f..maxStart.toFloat(),
                                    accent = palette.textPrimary,
                                    display = String.format(Locale.US, "%.1fs", startOffsetSec),
                                    onValueChange = { newStart ->
                                        onMoveWindow(newStart.toLong(), effect.durationMs)
                                    },
                                    pillWidthDp = 76f
                                )

                                val customSpanActive = effect.durationMs != null
                                val currentSpan = effect.durationMs ?: safeClipDur
                                val spanMax = maxOf(safeClipDur - effect.startOffsetMs, currentSpan + 10_000L, 60_000L).coerceAtLeast(400L)

                                EffectMockupSliderRow(
                                    icon = Icons.Default.Schedule,
                                    label = "Length",
                                    value = if (customSpanActive) currentSpan.toFloat().coerceAtLeast(300f) else 0f,
                                    range = 0f..spanMax.toFloat(),
                                    accent = palette.textPrimary,
                                    display = if (customSpanActive) {
                                        String.format(Locale.US, "%.1fs", currentSpan / 1000f)
                                    } else {
                                        "∞ (Loop)"
                                    },
                                    onValueChange = { newDur ->
                                        val nextDur = if (newDur < 150f) null else newDur.toLong().coerceIn(300L, spanMax)
                                        onMoveWindow(effect.startOffsetMs, nextDur)
                                    },
                                    pillWidthDp = 76f,
                                    pillModifier = Modifier
                                        .clickable {
                                            val nextDur = if (customSpanActive) null else (safeClipDur - effect.startOffsetMs).coerceIn(500L, safeClipDur)
                                            onMoveWindow(effect.startOffsetMs, nextDur)
                                        }
                                        .testTag("fx_span_toggle_${effect.id}")
                                )
                            }

                            // Motion Curve selector chips
                            val motionCurves = listOf("Linear", "Ease In", "Ease Out", "Ease In-Out")
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Timeline,
                                    contentDescription = null,
                                    tint = palette.textSecondary,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "Motion Curve",
                                    color = palette.textSecondary,
                                    fontSize = 11.sp,
                                    modifier = Modifier.width(76.dp),
                                    maxLines = 1
                                )
                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    motionCurves.forEach { curve ->
                                        val selected = effect.motionCurve == curve
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = if (selected) palette.accentContainer.copy(alpha = 0.45f) else palette.darkBg,
                                            border = BorderStroke(
                                                1.dp,
                                                if (selected) palette.accentPrimary else palette.border
                                            ),
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .clickable { onUpdate(effect.copy(motionCurve = curve)) }
                                                .testTag("fx_curve_${effect.id}_${curve.lowercase().replace(" ", "_")}")
                                        ) {
                                            Text(
                                                text = curve,
                                                color = if (selected) palette.textPrimary else palette.textSecondary,
                                                fontSize = 10.sp,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }

                            // Playback Mode selector chips
                            val playbackModes = listOf(
                                "Loop" to Icons.Default.Repeat,
                                "Ping Pong" to Icons.Default.SwapHoriz,
                                "Once" to Icons.Default.PlayArrow
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.PlayArrow,
                                    contentDescription = null,
                                    tint = palette.textSecondary,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "Playback Mode",
                                    color = palette.textSecondary,
                                    fontSize = 11.sp,
                                    modifier = Modifier.width(76.dp),
                                    maxLines = 1
                                )
                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    playbackModes.forEach { (mode, iconVec) ->
                                        val selected = effect.playbackMode == mode
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = if (selected) palette.accentContainer.copy(alpha = 0.45f) else palette.darkBg,
                                            border = BorderStroke(
                                                1.dp,
                                                if (selected) palette.accentPrimary else palette.border
                                            ),
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .clickable { onUpdate(effect.copy(playbackMode = mode)) }
                                                .testTag("fx_playback_${effect.id}_${mode.lowercase().replace(" ", "_")}")
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Icon(
                                                    imageVector = iconVec,
                                                    contentDescription = null,
                                                    tint = if (selected) palette.textPrimary else palette.textSecondary,
                                                    modifier = Modifier.size(12.dp)
                                                )
                                                Text(
                                                    text = mode,
                                                    color = if (selected) palette.textPrimary else palette.textSecondary,
                                                    fontSize = 10.sp,
                                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            if (onMoveWindow != null) {
                                val safeClipDur = clipDurationMs.coerceAtLeast(1000L)
                                val maxStart = (safeClipDur - 300L).coerceAtLeast(300L)
                                Surface(
                                    color = palette.surfaceVariant,
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, palette.border),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable {
                                            val clampedTarget = clipPlayheadOffsetMs.coerceIn(0L, maxStart)
                                            onMoveWindow(clampedTarget, effect.durationMs)
                                        }
                                        .testTag("fx_move_playhead_${effect.id}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.MyLocation,
                                            contentDescription = "Move Effect to Playhead",
                                            tint = palette.textPrimary,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = "Move to Playhead",
                                            color = palette.textPrimary,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

        // Bottom Color Selector Card
        Surface(
            color = palette.surface,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(strokeWidth, palette.border),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Palette,
                        contentDescription = null,
                        tint = palette.textPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Color",
                        color = palette.textPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )

                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        fxColorSwatches.forEach { hex ->
                            val isSelectedColor = effect.colorHex == hex
                            Surface(
                                shape = CircleShape,
                                color = Color(hex),
                                border = if (isSelectedColor) {
                                    BorderStroke(2.dp, palette.accentPrimary)
                                } else {
                                    BorderStroke(1.dp, palette.border)
                                },
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .clickable { onUpdate(effect.copy(colorHex = hex)) }
                                    .testTag("fx_color_${effect.id}_${hex.toString(16)}")
                            ) {}
                        }
                        Surface(
                            shape = CircleShape,
                            color = palette.darkBg,
                            border = BorderStroke(1.dp, if (showCustomColor) palette.accentPrimary else palette.border),
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .clickable { showCustomColor = !showCustomColor }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Add,
                                    contentDescription = "Custom HSV Color",
                                    tint = palette.textPrimary,
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = palette.darkBg,
                        border = BorderStroke(1.dp, if (showCustomColor) palette.accentPrimary else palette.border),
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { showCustomColor = !showCustomColor }
                            .testTag("fx_custom_color_toggle_${effect.id}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .clip(CircleShape)
                                    .background(accent)
                                    .border(1.dp, palette.border, CircleShape)
                            )
                            Text(
                                text = hexString,
                                color = palette.textPrimary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Icon(
                                imageVector = if (showCustomColor) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                contentDescription = "Free Color Sliders",
                                tint = palette.textSecondary,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }

                if (showCustomColor) {
                    Surface(
                        color = palette.darkBg,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, palette.divider),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ColorLens,
                                    contentDescription = null,
                                    tint = accent,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "Free Color Adjust (HSV)",
                                    color = palette.textPrimary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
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
                            Spacer(modifier = Modifier.height(4.dp))
                            EffectMockupSliderRow(
                                icon = Icons.Default.ColorLens,
                                label = "Hue",
                                value = hsv[0],
                                range = 0f..360f,
                                accent = accent,
                                display = "${hsv[0].toInt()}°",
                                onValueChange = { newH ->
                                    onUpdate(effect.copy(colorHex = hsvToColorHex(newH, hsv[1].coerceAtLeast(0.15f), hsv[2].coerceAtLeast(0.25f))))
                                }
                            )
                            EffectMockupSliderRow(
                                icon = Icons.Default.Tune,
                                label = "Sat",
                                value = hsv[1],
                                range = 0f..1f,
                                accent = accent,
                                display = "${(hsv[1] * 100).toInt()}%",
                                onValueChange = { newS ->
                                    onUpdate(effect.copy(colorHex = hsvToColorHex(hsv[0], newS, hsv[2])))
                                }
                            )
                            EffectMockupSliderRow(
                                icon = Icons.Default.AutoAwesome,
                                label = "Bright",
                                value = hsv[2],
                                range = 0.05f..1f,
                                accent = accent,
                                display = "${(hsv[2] * 100).toInt()}%",
                                onValueChange = { newV ->
                                    onUpdate(effect.copy(colorHex = hsvToColorHex(hsv[0], hsv[1], newV)))
                                }
                            )
                        }
                    }
                }

                if (effect.supportsSecondaryColor) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        Text(
                            text = "Tint 2",
                            color = palette.textMuted,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.width(56.dp)
                        )
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            fxColorSwatches.forEach { hex ->
                                val isSelectedColor = effect.secondaryColorHex == hex
                                Surface(
                                    shape = CircleShape,
                                    color = Color(hex),
                                    border = if (isSelectedColor) BorderStroke(2.dp, palette.accentPrimary) else BorderStroke(1.dp, palette.border),
                                    modifier = Modifier
                                        .size(20.dp)
                                        .clip(CircleShape)
                                        .clickable { onUpdate(effect.copy(secondaryColorHex = hex)) }
                                        .testTag("fx_secondary_color_${effect.id}_${hex.toString(16)}")
                                ) {}
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = palette.darkBg,
                            border = BorderStroke(1.dp, if (showSecondaryColor) palette.accentPrimary else palette.border),
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { showSecondaryColor = !showSecondaryColor }
                                .testTag("fx_secondary_color_toggle_${effect.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(11.dp)
                                        .clip(CircleShape)
                                        .background(secondaryAccent)
                                        .border(1.dp, palette.border, CircleShape)
                                )
                                Text(
                                    text = secondaryHexString,
                                    color = palette.textPrimary,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Icon(
                                    imageVector = if (showSecondaryColor) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                    contentDescription = "Secondary Color Sliders",
                                    tint = palette.textSecondary,
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                        }
                    }

                    if (showSecondaryColor) {
                        Surface(
                            color = palette.darkBg,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, palette.divider),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(
                                    text = "Secondary Tint (HSV)",
                                    color = palette.textPrimary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                EffectMockupSliderRow(
                                    icon = Icons.Default.ColorLens,
                                    label = "Hue",
                                    value = secondaryHsv[0],
                                    range = 0f..360f,
                                    accent = secondaryAccent,
                                    display = "${secondaryHsv[0].toInt()}°",
                                    onValueChange = { newH ->
                                        onUpdate(effect.copy(secondaryColorHex = hsvToColorHex(newH, secondaryHsv[1].coerceAtLeast(0.15f), secondaryHsv[2].coerceAtLeast(0.25f))))
                                    }
                                )
                                EffectMockupSliderRow(
                                    icon = Icons.Default.Tune,
                                    label = "Sat",
                                    value = secondaryHsv[1],
                                    range = 0f..1f,
                                    accent = secondaryAccent,
                                    display = "${(secondaryHsv[1] * 100).toInt()}%",
                                    onValueChange = { newS ->
                                        onUpdate(effect.copy(secondaryColorHex = hsvToColorHex(secondaryHsv[0], newS, secondaryHsv[2])))
                                    }
                                )
                                EffectMockupSliderRow(
                                    icon = Icons.Default.AutoAwesome,
                                    label = "Bright",
                                    value = secondaryHsv[2],
                                    range = 0.05f..1f,
                                    accent = secondaryAccent,
                                    display = "${(secondaryHsv[2] * 100).toInt()}%",
                                    onValueChange = { newV ->
                                        onUpdate(effect.copy(secondaryColorHex = hsvToColorHex(secondaryHsv[0], secondaryHsv[1], newV)))
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EffectMockupSliderRow(
    icon: ImageVector,
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    accent: Color,
    display: String,
    onValueChange: (Float) -> Unit,
    pillWidthDp: Float = 48f,
    pillModifier: Modifier = Modifier
) {
    val palette = studioPalette()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 28.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = palette.textSecondary,
            modifier = Modifier.size(14.dp)
        )
        Text(
            text = label,
            color = palette.textSecondary,
            fontSize = 11.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.width(64.dp)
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
            modifier = Modifier.weight(1f)
        )
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = palette.darkBg,
            border = BorderStroke(1.dp, palette.border),
            modifier = pillModifier
                .width(pillWidthDp.dp)
                .height(24.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = display,
                    color = palette.textPrimary,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }
        }
    }
}
