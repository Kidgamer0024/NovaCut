package com.kidgamer0022.supernova.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Opacity
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Tonality
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.kidgamer0022.supernova.engine.LightRenderer
import com.kidgamer0022.supernova.model.ClipBlendMode
import com.kidgamer0022.supernova.model.LightCategory
import com.kidgamer0022.supernova.model.LightConfig
import com.kidgamer0022.supernova.model.LightEasingCurve
import com.kidgamer0022.supernova.model.LightPresetStyle
import com.kidgamer0022.supernova.model.LightTransitionAnim
import com.kidgamer0022.supernova.ui.theme.studioPalette
import kotlinx.coroutines.delay
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun LightPickerGridPane(
    onSelectPresetConfig: (LightConfig) -> Unit,
    onPickMyAsset: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = studioPalette()
    var selectedCategory by remember { mutableStateOf(LightCategory.ALL) }
    var searchVisible by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }

    val presets = remember(selectedCategory, searchQuery) {
        val catFiltered = if (selectedCategory == LightCategory.ALL) {
            LightPresetStyle.entries
        } else {
            LightPresetStyle.entries.filter { it.category == selectedCategory }
        }
        val q = searchQuery.trim()
        if (q.isEmpty()) catFiltered else catFiltered.filter { it.label.contains(q, ignoreCase = true) }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 10.dp, vertical = 8.dp)
            .testTag("light_picker_grid_pane"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Filter Pills Row: All, Lens, Glow, Beam, Flash, Others
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            items(LightCategory.entries, key = { it.name }) { cat ->
                val sel = cat == selectedCategory
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (sel) palette.textSecondary.copy(alpha = 0.42f) else palette.cardBg,
                    border = BorderStroke(1.dp, if (sel) palette.textPrimary.copy(alpha = 0.45f) else palette.border),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { selectedCategory = cat }
                        .testTag("light_filter_${cat.name.lowercase()}")
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = cat.label,
                            color = if (sel) Color.White else palette.textSecondary,
                            fontSize = 11.sp,
                            fontWeight = if (sel) FontWeight.SemiBold else FontWeight.Medium
                        )
                    }
                }
            }
        }

        if (searchVisible) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search light presets...", fontSize = 11.sp, color = palette.textMuted) },
                singleLine = true,
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Default.Close, contentDescription = "Clear search", tint = palette.textSecondary)
                        }
                    }
                },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = palette.accentPrimary,
                    unfocusedBorderColor = palette.border,
                    focusedTextColor = palette.textPrimary,
                    unfocusedTextColor = palette.textPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("light_search_input")
            )
        }

        // Responsive Grid of 20 Light Cards matching reference screenshot
        BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxWidth()) {
            val cols = if (maxWidth >= 520.dp) 5 else 4
            LazyVerticalGrid(
                columns = GridCells.Fixed(cols),
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("light_presets_grid"),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(vertical = 2.dp)
            ) {
                items(presets, key = { it.name }) { preset ->
                    val previewConfig = remember(preset) { preset.toDefaultConfig(colorHex = 0xFFFFFFFFL) }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0xFF0A0C10),
                        border = BorderStroke(1.dp, palette.border.copy(alpha = 0.7f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(0.92f)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onSelectPresetConfig(preset.toDefaultConfig(colorHex = 0xFFFFFFFFL)) }
                            .testTag("light_preset_${preset.name.lowercase()}")
                    ) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            Canvas(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(bottom = 18.dp)
                            ) {
                                clipRect {
                                    translate(left = size.width / 2f, top = size.height / 2f) {
                                        LightRenderer.run {
                                            drawLightCompose(
                                                config = previewConfig,
                                                canvasW = size.width,
                                                canvasH = size.height,
                                                clipDurationMs = 5000L,
                                                clipLocalTimeMs = 2500L,
                                                opacityMultiplier = 1f,
                                                densityScale = (size.minDimension / 240f).coerceIn(0.32f, 0.85f)
                                            )
                                        }
                                    }
                                }
                            }
                            Text(
                                text = preset.label,
                                color = Color.White.copy(alpha = 0.90f),
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .fillMaxWidth()
                                    .background(Color.Black.copy(alpha = 0.42f))
                                    .padding(horizontal = 4.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }

        // Bottom Bar: My Assets + Search toggle
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = palette.cardBg,
                border = BorderStroke(1.dp, palette.border),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(onClick = onPickMyAsset)
                    .testTag("light_my_assets_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.FolderOpen,
                        contentDescription = "My Assets",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "My Assets",
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (searchVisible) palette.accentContainer else palette.cardBg,
                border = BorderStroke(1.dp, if (searchVisible) palette.accentPrimary else palette.border),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { searchVisible = !searchVisible }
                    .testTag("light_search_button")
            ) {
                Box(
                    modifier = Modifier.padding(10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = "Search Lights",
                        tint = if (searchVisible) palette.accentPrimary else Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun LightStudioEditDialog(
    initialConfig: LightConfig,
    initialBlendMode: ClipBlendMode,
    onConfirm: (LightConfig, ClipBlendMode) -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.72f))
                .clickable(interactionSource = null, indication = null, onClick = onDismiss),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = Color(0xFF0B0D11),
                border = BorderStroke(1.dp, studioPalette().border),
                modifier = Modifier
                    .fillMaxWidth(0.95f)
                    .heightIn(min = 430.dp, max = 660.dp)
                    .clickable(interactionSource = null, indication = null, onClick = {})
                    .testTag("light_studio_dialog")
            ) {
                LightStudioEditPane(
                    initialConfig = initialConfig,
                    initialBlendMode = initialBlendMode,
                    onBack = onDismiss,
                    onConfirm = onConfirm
                )
            }
        }
    }
}

@Composable
fun LightStudioEditPane(
    initialConfig: LightConfig,
    initialBlendMode: ClipBlendMode,
    onBack: () -> Unit,
    onConfirm: (LightConfig, ClipBlendMode) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = studioPalette()
    var config by remember(initialConfig) { mutableStateOf(initialConfig) }
    var blendMode by remember(initialBlendMode, initialConfig) {
        mutableStateOf(
            if (initialBlendMode == ClipBlendMode.NORMAL && initialConfig.blendAdd) ClipBlendMode.SCREEN else initialBlendMode
        )
    }
    var basicTabSelected by remember { mutableStateOf(true) }
    var qualityLabel by remember { mutableStateOf("1080P") }
    var showQualityMenu by remember { mutableStateOf(false) }
    var showColorDialog by remember { mutableStateOf(false) }
    var showBlendMenu by remember { mutableStateOf(false) }
    var showInAnimMenu by remember { mutableStateOf(false) }
    var showOutAnimMenu by remember { mutableStateOf(false) }
    var showCurveDialog by remember { mutableStateOf(false) }
    var showFullscreenPreview by remember { mutableStateOf(false) }

    val previewDurationMs = 5000L
    var isPreviewPlaying by remember { mutableStateOf(true) }
    var previewTimeMs by remember { mutableFloatStateOf(0f) }

    BackHandler {
        when {
            showFullscreenPreview -> showFullscreenPreview = false
            showCurveDialog -> showCurveDialog = false
            showColorDialog -> showColorDialog = false
            else -> onBack()
        }
    }

    LaunchedEffect(isPreviewPlaying) {
        while (isPreviewPlaying) {
            delay(32L)
            previewTimeMs = (previewTimeMs + 32f) % previewDurationMs.toFloat()
        }
    }

    val lightPresetsColors = remember {
        listOf(
            0xFFFFFFFFL, 0xFFFFB020L, 0xFFFFD600L, 0xFFFF4D6DL,
            0xFF00E5FFL, 0xFF38BDF8L, 0xFFA855F7L, 0xFF10E878L
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF0B0D11))
            .padding(horizontal = 10.dp, vertical = 8.dp)
            .testTag("light_studio_edit_pane"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Header: <  ☀ Light > Edit      [↻ Reset]  [✓]
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("light_studio_back_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.ChevronLeft,
                        contentDescription = "Back",
                        tint = Color.White,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Icon(
                    imageVector = Icons.Default.WbSunny,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "Light  >  Edit",
                    color = Color.White,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xFF1A1D24),
                    border = BorderStroke(1.dp, Color(0xFF2B303A)),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable {
                            config = config.presetStyle.toDefaultConfig(colorHex = 0xFFFFFFFFL)
                            blendMode = ClipBlendMode.SCREEN
                        }
                        .testTag("light_studio_reset_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = "Reset", tint = Color.White, modifier = Modifier.size(15.dp))
                        Text("Reset", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                    }
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xFF3E444E),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable {
                            val synced = config.copy(
                                feather = config.falloff,
                                blendAdd = (blendMode == ClipBlendMode.ADD || blendMode == ClipBlendMode.SCREEN)
                            )
                            onConfirm(synced, blendMode)
                        }
                        .testTag("light_studio_confirm_button")
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Check, contentDescription = "Apply Light", tint = Color.White, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }

        // Scrollable Body matching Screenshot 2
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Top Split: Left Live Preview + Scrubber | Right Basic/Advanced Sliders
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // LEFT: Live Animated Light Preview + Playback Bar
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFF040507),
                        border = BorderStroke(1.dp, Color(0xFF232833)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(176.dp)
                    ) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                clipRect {
                                    translate(left = size.width / 2f, top = size.height / 2f) {
                                        LightRenderer.run {
                                            drawLightCompose(
                                                config = config,
                                                canvasW = size.width,
                                                canvasH = size.height,
                                                clipDurationMs = previewDurationMs,
                                                clipLocalTimeMs = previewTimeMs.toLong(),
                                                opacityMultiplier = 1f,
                                                densityScale = (size.minDimension / 240f).coerceIn(0.45f, 1.0f)
                                            )
                                        }
                                    }
                                }
                            }

                            // Top-left 1080P dropdown
                            Box(modifier = Modifier.align(Alignment.TopStart).padding(6.dp)) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = Color(0xFF1A1D24).copy(alpha = 0.85f),
                                    border = BorderStroke(1.dp, Color(0xFF313643)),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .clickable { showQualityMenu = true }
                                        .testTag("light_studio_quality_selector")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(qualityLabel, color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Medium)
                                        Icon(Icons.Default.ArrowDropDown, contentDescription = "Quality", tint = Color.White, modifier = Modifier.size(14.dp))
                                    }
                                }
                                DropdownMenu(expanded = showQualityMenu, onDismissRequest = { showQualityMenu = false }) {
                                    listOf("480P", "720P", "1080P").forEach { q ->
                                        DropdownMenuItem(
                                            text = { Text(q) },
                                            onClick = {
                                                qualityLabel = q
                                                showQualityMenu = false
                                            }
                                        )
                                    }
                                }
                            }

                            // Top-right Fullscreen Expand button
                            IconButton(
                                onClick = { showFullscreenPreview = true },
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .testTag("light_studio_expand_preview")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Fullscreen,
                                    contentDescription = "Expand Preview",
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    // Preview Play/Pause & 00:00 / 00:05 Scrubber
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        IconButton(
                            onClick = { isPreviewPlaying = !isPreviewPlaying },
                            modifier = Modifier.testTag("light_studio_play_pause")
                        ) {
                            Icon(
                                imageVector = if (isPreviewPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = if (isPreviewPlaying) "Pause Preview" else "Play Preview",
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        val sec = (previewTimeMs / 1000f).toInt().coerceIn(0, 5)
                        Text(
                            text = "00:0$sec / 00:05",
                            color = Color.White.copy(alpha = 0.85f),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Slider(
                            value = previewTimeMs,
                            onValueChange = {
                                isPreviewPlaying = false
                                previewTimeMs = it
                            },
                            valueRange = 0f..previewDurationMs.toFloat(),
                            colors = SliderDefaults.colors(
                                thumbColor = Color.White,
                                activeTrackColor = Color.White,
                                inactiveTrackColor = Color(0xFF2D323B)
                            ),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // RIGHT: Basic / Advanced Tabs & Sliders
                Column(
                    modifier = Modifier.weight(1.06f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFF14171D))
                            .border(1.dp, Color(0xFF262A34), RoundedCornerShape(10.dp))
                            .padding(2.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        StudioModeTabButton(
                            label = "Basic",
                            icon = Icons.Default.Settings,
                            selected = basicTabSelected,
                            onClick = { basicTabSelected = true },
                            testTag = "light_studio_tab_basic",
                            modifier = Modifier.weight(1f)
                        )
                        StudioModeTabButton(
                            label = "Advanced",
                            icon = Icons.Default.Palette,
                            selected = !basicTabSelected,
                            onClick = { basicTabSelected = false },
                            testTag = "light_studio_tab_advanced",
                            modifier = Modifier.weight(1f)
                        )
                    }

                    if (basicTabSelected) {
                        StudioLightSliderRow(
                            icon = Icons.Default.WbSunny,
                            label = "Intensity",
                            value = config.intensity,
                            range = 0.05f..2.0f,
                            display = "${(config.intensity * 100f).roundToInt()}%",
                            onValueChange = { config = config.copy(intensity = it) }
                        )
                        StudioLightSliderRow(
                            icon = Icons.Default.WaterDrop,
                            label = "Rays",
                            value = config.rays,
                            range = 0f..1.5f,
                            display = "${(config.rays * 100f).roundToInt()}%",
                            onValueChange = { config = config.copy(rays = it) }
                        )
                        StudioLightSliderRow(
                            icon = Icons.Default.LightMode,
                            label = "Glow",
                            value = config.glowAmount,
                            range = 0f..1.5f,
                            display = "${(config.glowAmount * 100f).roundToInt()}%",
                            onValueChange = { config = config.copy(glowAmount = it) }
                        )
                        StudioLightSliderRow(
                            icon = Icons.Default.CenterFocusStrong,
                            label = "Radius",
                            value = config.radius,
                            range = 40f..480f,
                            display = "${((config.radius / 460f) * 100f).roundToInt().coerceIn(5, 100)}%",
                            onValueChange = { config = config.copy(radius = it) }
                        )
                        StudioLightSliderRow(
                            icon = Icons.Default.Tonality,
                            label = "Falloff",
                            value = config.falloff,
                            range = 0.05f..1.0f,
                            display = "${(config.falloff * 100f).roundToInt()}%",
                            onValueChange = { config = config.copy(falloff = it, feather = it) }
                        )
                    } else {
                        StudioLightSliderRow(
                            icon = Icons.Default.Tune,
                            label = "Angle",
                            value = config.angleDegrees,
                            range = 0f..360f,
                            display = "${config.angleDegrees.roundToInt()}°",
                            onValueChange = { config = config.copy(angleDegrees = it) }
                        )
                        StudioLightSliderRow(
                            icon = Icons.Default.Tune,
                            label = "Spread",
                            value = config.coneSpreadDegrees,
                            range = 10f..120f,
                            display = "${config.coneSpreadDegrees.roundToInt()}°",
                            onValueChange = { config = config.copy(coneSpreadDegrees = it) }
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp, vertical = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Pulsing Loop", color = Color.White, fontSize = 11.sp)
                            Switch(
                                checked = config.pulsing,
                                onCheckedChange = { config = config.copy(pulsing = it) },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color.Black,
                                    checkedTrackColor = Color.White,
                                    uncheckedThumbColor = Color.Gray,
                                    uncheckedTrackColor = Color(0xFF1E222B)
                                ),
                                modifier = Modifier.testTag("light_studio_pulsing_switch")
                            )
                        }
                        if (config.pulsing) {
                            StudioLightSliderRow(
                                icon = Icons.Default.Timer,
                                label = "Pulse Speed",
                                value = config.pulseSpeed,
                                range = 0.2f..4.0f,
                                display = String.format(Locale.US, "%.1fx", config.pulseSpeed),
                                onValueChange = { config = config.copy(pulseSpeed = it) }
                            )
                        }
                    }
                }
            }

            // Middle Section: Color | Blend Mode | Blend Amount | 3x2 Position Grid
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = Color(0xFF121419),
                border = BorderStroke(1.dp, Color(0xFF232732)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Color
                    Column(
                        modifier = Modifier.weight(0.78f),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(Icons.Default.Palette, contentDescription = null, tint = Color.White, modifier = Modifier.size(13.dp))
                            Text("Color", color = Color.White, fontSize = 11.sp)
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Color(0xFF1B1E26),
                            border = BorderStroke(1.dp, Color(0xFF2D323E)),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { showColorDialog = true }
                                .testTag("light_studio_color_picker")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(18.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(Color(config.colorHex))
                                        .border(1.dp, Color.White.copy(alpha = 0.5f), RoundedCornerShape(4.dp))
                                )
                                Icon(Icons.Default.ArrowDropDown, contentDescription = "Pick Color", tint = Color.White, modifier = Modifier.size(16.dp))
                            }
                        }
                    }

                    // Blend Mode
                    Column(
                        modifier = Modifier.weight(1.05f),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(Icons.Default.Layers, contentDescription = null, tint = Color.White, modifier = Modifier.size(13.dp))
                            Text("Blend Mode", color = Color.White, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Box {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = Color(0xFF1B1E26),
                                border = BorderStroke(1.dp, Color(0xFF2D323E)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { showBlendMenu = true }
                                    .testTag("light_studio_blend_dropdown")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(blendMode.label, color = Color.White, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Icon(Icons.Default.ArrowDropDown, contentDescription = "Blend Mode", tint = Color.White, modifier = Modifier.size(16.dp))
                                }
                            }
                            DropdownMenu(expanded = showBlendMenu, onDismissRequest = { showBlendMenu = false }) {
                                ClipBlendMode.entries.forEach { mode ->
                                    DropdownMenuItem(
                                        text = { Text(mode.label) },
                                        onClick = {
                                            blendMode = mode
                                            config = config.copy(blendAdd = (mode == ClipBlendMode.ADD || mode == ClipBlendMode.SCREEN))
                                            showBlendMenu = false
                                        }
                                    )
                                }
                            }
                        }
                    }

                    // Blend Amount
                    Column(
                        modifier = Modifier.weight(1.25f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(Icons.Default.Opacity, contentDescription = null, tint = Color.White, modifier = Modifier.size(13.dp))
                            Text("Blend Amount", color = Color.White, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Slider(
                                value = config.blendAmount,
                                onValueChange = { config = config.copy(blendAmount = it) },
                                valueRange = 0f..1f,
                                colors = SliderDefaults.colors(
                                    thumbColor = Color.White,
                                    activeTrackColor = Color.White,
                                    inactiveTrackColor = Color(0xFF2D323B)
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("light_studio_blend_amount_slider")
                            )
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = Color(0xFF1B1E26),
                                border = BorderStroke(1.dp, Color(0xFF2D323E))
                            ) {
                                Text(
                                    text = "${(config.blendAmount * 100f).roundToInt()}%",
                                    color = Color.White,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }

                    // 3x2 Position Grid (Index 0..5, default 1 = Center)
                    Column(
                        horizontalAlignment = Alignment.Start,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(Icons.Default.CenterFocusStrong, contentDescription = null, tint = Color.White, modifier = Modifier.size(13.dp))
                            Text("Position", color = Color.White, fontSize = 11.sp)
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            for (rowIdx in 0..1) {
                                Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                    for (colIdx in 0..2) {
                                        val idx = rowIdx * 3 + colIdx
                                        val isSel = config.positionAnchorIndex == idx
                                        Surface(
                                            shape = RoundedCornerShape(4.dp),
                                            color = if (isSel) Color(0xFF6B7280) else Color(0xFF1B1E26),
                                            border = BorderStroke(1.dp, if (isSel) Color.White else Color(0xFF2F3542)),
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .size(22.dp)
                                                .clip(RoundedCornerShape(4.dp))
                                                .clickable { config = config.copy(positionAnchorIndex = idx) }
                                                .testTag("light_pos_anchor_$idx")
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(5.dp)
                                                        .background(
                                                            if (isSel) Color.White else Color.White.copy(alpha = 0.45f),
                                                            RoundedCornerShape(1.dp)
                                                        )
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

            // Bottom Animation Bar: Animation | In | Out | Duration | Curve >
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = Color(0xFF121419),
                border = BorderStroke(1.dp, Color(0xFF232732)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Default.Timer, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                        Text("Animation", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // In Dropdown
                        Column(modifier = Modifier.weight(0.9f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text("In", color = palette.textMuted, fontSize = 10.sp)
                            Box {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = Color(0xFF1B1E26),
                                    border = BorderStroke(1.dp, Color(0xFF2D323E)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { showInAnimMenu = true }
                                        .testTag("light_studio_in_anim")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(config.inAnimation.label, color = Color.White, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Icon(Icons.Default.ArrowDropDown, contentDescription = "In Animation", tint = Color.White, modifier = Modifier.size(14.dp))
                                    }
                                }
                                DropdownMenu(expanded = showInAnimMenu, onDismissRequest = { showInAnimMenu = false }) {
                                    LightTransitionAnim.entries.filter { it != LightTransitionAnim.FADE_OUT }.forEach { anim ->
                                        DropdownMenuItem(
                                            text = { Text(anim.label) },
                                            onClick = {
                                                config = config.copy(inAnimation = anim)
                                                showInAnimMenu = false
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        // Out Dropdown
                        Column(modifier = Modifier.weight(0.9f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text("Out", color = palette.textMuted, fontSize = 10.sp)
                            Box {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = Color(0xFF1B1E26),
                                    border = BorderStroke(1.dp, Color(0xFF2D323E)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { showOutAnimMenu = true }
                                        .testTag("light_studio_out_anim")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(config.outAnimation.label, color = Color.White, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Icon(Icons.Default.ArrowDropDown, contentDescription = "Out Animation", tint = Color.White, modifier = Modifier.size(14.dp))
                                    }
                                }
                                DropdownMenu(expanded = showOutAnimMenu, onDismissRequest = { showOutAnimMenu = false }) {
                                    LightTransitionAnim.entries.filter { it != LightTransitionAnim.FADE_IN }.forEach { anim ->
                                        DropdownMenuItem(
                                            text = { Text(anim.label) },
                                            onClick = {
                                                config = config.copy(outAnimation = anim)
                                                showOutAnimMenu = false
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        // Duration Slider
                        Column(modifier = Modifier.weight(1.25f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text("Duration", color = palette.textMuted, fontSize = 10.sp)
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Slider(
                                    value = config.animDurationSec,
                                    onValueChange = { config = config.copy(animDurationSec = it) },
                                    valueRange = 0.1f..3.0f,
                                    colors = SliderDefaults.colors(
                                        thumbColor = Color.White,
                                        activeTrackColor = Color.White,
                                        inactiveTrackColor = Color(0xFF2D323B)
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("light_studio_duration_slider")
                                )
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = Color(0xFF1B1E26),
                                    border = BorderStroke(1.dp, Color(0xFF2D323E))
                                ) {
                                    Text(
                                        text = String.format(Locale.US, "%.1fs", config.animDurationSec),
                                        color = Color.White,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }

                        // Curve > Mini Easing Graph
                        Column(
                            modifier = Modifier
                                .weight(0.95f)
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { showCurveDialog = true }
                                .testTag("light_anim_curve_button"),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Icon(Icons.Default.ShowChart, contentDescription = null, tint = Color.White, modifier = Modifier.size(12.dp))
                                    Text("Curve", color = Color.White, fontSize = 10.sp)
                                }
                                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Select Curve", tint = Color.White, modifier = Modifier.size(14.dp))
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = Color(0xFF0A0C10),
                                border = BorderStroke(1.dp, Color(0xFF2D323E)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(34.dp)
                            ) {
                                Canvas(modifier = Modifier.fillMaxSize().padding(6.dp)) {
                                    val path = Path()
                                    val steps = 20
                                    for (i in 0..steps) {
                                        val u = i / steps.toFloat()
                                        val v = config.curveType.evaluate(u).coerceIn(0f, 1.15f)
                                        val x = u * size.width
                                        val y = size.height - (v * size.height * 0.88f)
                                        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                                    }
                                    drawPath(
                                        path = path,
                                        color = Color.White,
                                        style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                                    )
                                    drawCircle(color = Color.White, radius = 3.dp.toPx(), center = Offset(0f, size.height))
                                    drawCircle(color = Color.White, radius = 3.dp.toPx(), center = Offset(size.width, size.height * 0.12f))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showColorDialog) {
        Dialog(onDismissRequest = { showColorDialog = false }) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = palette.cardBg,
                border = BorderStroke(1.dp, palette.border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Light Color", color = palette.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        IconButton(onClick = { showColorDialog = false }) {
                            Icon(Icons.Default.Close, contentDescription = "Close", tint = palette.textSecondary)
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        lightPresetsColors.forEach { hex ->
                            val sel = config.colorHex == hex
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Color(hex))
                                    .border(
                                        width = if (sel) 2.dp else 1.dp,
                                        color = if (sel) palette.accentPrimary else palette.border,
                                        shape = RoundedCornerShape(6.dp)
                                    )
                                    .clickable {
                                        config = config.copy(colorHex = hex)
                                        showColorDialog = false
                                    }
                            )
                        }
                    }
                    Color3DPickerSection(
                        materialColorHex = config.colorHex,
                        onMaterialColorChange = { config = config.copy(colorHex = it) },
                        testTagPrefix = "light_studio_hsv",
                        expandedByDefault = true
                    )
                }
            }
        }
    }

    if (showCurveDialog) {
        Dialog(onDismissRequest = { showCurveDialog = false }) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = palette.cardBg,
                border = BorderStroke(1.dp, palette.border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Animation Easing Curve", color = palette.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    LightEasingCurve.entries.forEach { curve ->
                        val sel = config.curveType == curve
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (sel) palette.accentContainer else palette.surfaceVariant,
                            border = BorderStroke(1.dp, if (sel) palette.accentPrimary else palette.border),
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    config = config.copy(curveType = curve)
                                    showCurveDialog = false
                                }
                                .testTag("light_curve_${curve.name.lowercase()}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = curve.label,
                                    color = if (sel) palette.onAccentContainer else palette.textPrimary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Canvas(modifier = Modifier.width(64.dp).height(24.dp)) {
                                    val path = Path()
                                    for (i in 0..16) {
                                        val u = i / 16f
                                        val v = curve.evaluate(u).coerceIn(0f, 1.15f)
                                        val x = u * size.width
                                        val y = size.height - v * size.height * 0.85f
                                        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                                    }
                                    drawPath(path, color = if (sel) palette.accentPrimary else Color.White, style = Stroke(2.dp.toPx()))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showFullscreenPreview) {
        Dialog(
            onDismissRequest = { showFullscreenPreview = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black)
                    .clickable { showFullscreenPreview = false }
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    clipRect {
                        translate(left = size.width / 2f, top = size.height / 2f) {
                            LightRenderer.run {
                                drawLightCompose(
                                    config = config,
                                    canvasW = size.width,
                                    canvasH = size.height,
                                    clipDurationMs = previewDurationMs,
                                    clipLocalTimeMs = previewTimeMs.toLong(),
                                    opacityMultiplier = 1f,
                                    densityScale = (size.minDimension / 300f).coerceIn(0.65f, 1.5f)
                                )
                            }
                        }
                    }
                }
                IconButton(
                    onClick = { showFullscreenPreview = false },
                    modifier = Modifier.align(Alignment.TopEnd).padding(16.dp)
                ) {
                    Icon(Icons.Default.FullscreenExit, contentDescription = "Exit Fullscreen", tint = Color.White)
                }
            }
        }
    }
}

@Composable
private fun StudioModeTabButton(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = if (selected) Color(0xFF282D37) else Color.Transparent,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = if (selected) Color.White else Color.Gray, modifier = Modifier.size(13.dp))
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = label,
                color = if (selected) Color.White else Color.Gray,
                fontSize = 11.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
            )
        }
    }
}

@Composable
private fun StudioLightSliderRow(
    icon: ImageVector,
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    display: String,
    onValueChange: (Float) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(icon, contentDescription = null, tint = Color.White.copy(alpha = 0.85f), modifier = Modifier.size(12.dp))
            Text(label, color = Color.White.copy(alpha = 0.9f), fontSize = 10.sp)
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(26.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Slider(
                value = value.coerceIn(range.start, range.endInclusive),
                onValueChange = onValueChange,
                valueRange = range,
                colors = SliderDefaults.colors(
                    thumbColor = Color.White,
                    activeTrackColor = Color.White,
                    inactiveTrackColor = Color(0xFF282C36)
                ),
                modifier = Modifier.weight(1f)
            )
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = Color(0xFF1A1D24),
                border = BorderStroke(1.dp, Color(0xFF2D323D))
            ) {
                Text(
                    text = display,
                    color = Color.White,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                )
            }
        }
    }
}
