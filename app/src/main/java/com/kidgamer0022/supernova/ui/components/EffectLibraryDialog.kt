package com.kidgamer0022.supernova.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kidgamer0022.supernova.data.EffectCatalog
import com.kidgamer0022.supernova.model.EffectKernel
import com.kidgamer0022.supernova.model.EffectPreset
import com.kidgamer0022.supernova.model.VideoEffect
import com.kidgamer0022.supernova.ui.theme.studioPalette
import com.kidgamer0022.supernova.ui.theme.studioUiConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

internal fun kernelBadgeLabel(kernel: EffectKernel): String = when (kernel) {
    EffectKernel.DEPTH_3D_EXTRUDE -> "3D"
    EffectKernel.COPY_BACKGROUND, EffectKernel.KALEIDOSCOPE, EffectKernel.MIRROR_SPLIT -> "MIRROR"
    EffectKernel.GLOW, EffectKernel.ORTON_DIFFUSION, EffectKernel.HALATION_RING,
    EffectKernel.GAUSSIAN_BLUR, EffectKernel.FROSTED_GLASS, EffectKernel.TILT_SHIFT,
    EffectKernel.RADIAL_BLUR, EffectKernel.MOTION_BLUR, EffectKernel.CHROMATIC_ABERRATION,
    EffectKernel.PRISM_SHIFT, EffectKernel.ANAMORPHIC_FLARE, EffectKernel.LIGHT_LEAK,
    EffectKernel.FILM_BURN, EffectKernel.LIGHT_SWEEP, EffectKernel.STARBURST,
    EffectKernel.SPOTLIGHT_BEAM, EffectKernel.PRISM_BEAM -> "OPTICAL"
    EffectKernel.DUOTONE_GRADE, EffectKernel.THERMAL_HEAT, EffectKernel.NIGHT_VISION,
    EffectKernel.SOLARIZE_INVERT, EffectKernel.SHARPEN_CLARITY, EffectKernel.COLOR_PULSE,
    EffectKernel.VIGNETTE, EffectKernel.STROBE_FLASH -> "COLOR"
    EffectKernel.CAMERA_SHAKE, EffectKernel.ZOOM_PULSE, EffectKernel.WAVE_WARP,
    EffectKernel.WATER_RIPPLE, EffectKernel.VORTEX_SWIRL, EffectKernel.LENS_DISTORTION,
    EffectKernel.SPEED_LINES -> "MOTION"
    EffectKernel.GLITCH_BLOCK, EffectKernel.VHS_TRACKING, EffectKernel.VHS_CHROMA_SHIFT,
    EffectKernel.HOLOGRAM_SCAN, EffectKernel.SCANLINES, EffectKernel.CRT_CURVATURE -> "GLITCH"
    EffectKernel.FILM_GRAIN, EffectKernel.OLD_FILM_SCRATCH, EffectKernel.HALFTONE,
    EffectKernel.COMIC_INK_DOTS, EffectKernel.PIXELATE, EffectKernel.HEX_PIXELATE,
    EffectKernel.SKETCH_CONTOUR -> "RETRO"
    EffectKernel.AMBIENT_BACKDROP, EffectKernel.BOKEH_BACKDROP, EffectKernel.GRID_MATRIX,
    EffectKernel.PLASMA_WAVE, EffectKernel.AURORA_RIBBONS, EffectKernel.TUNNEL_RINGS,
    EffectKernel.STARFIELD_WARP, EffectKernel.LIQUID_MESH, EffectKernel.RADIAL_CHECKER -> "BG"
    else -> "VFX"
}

@Composable
fun EffectLibraryDialog(
    favoriteIds: Set<String>,
    onToggleFavorite: (String) -> Unit,
    onSelectEffect: (EffectPreset) -> Unit,
    onDismiss: () -> Unit,
    initialCategory: String = "All",
    activeEffects: List<VideoEffect> = emptyList(),
    onUpdateEffect: (VideoEffect) -> Unit = {},
    onDeleteEffect: (String) -> Unit = {},
    selectedClipTitle: String? = null,
    clipDurationMs: Long = 5000L,
    clipPlayheadOffsetMs: Long = 0L,
    onMoveEffectOrder: ((String, Boolean) -> Unit)? = null,
    onMoveEffectWindow: ((String, Long, Long?) -> Unit)? = null
) {
    val palette = studioPalette()
    val uiConfig = studioUiConfig()
    val strokeWidth = uiConfig.uiStyle.borderWidthDp.dp
    val isFullCatalogLoaded by EffectCatalog.isFullCatalogLoaded.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) {
        EffectCatalog.preloadAsync()
    }

    val categories = EffectCatalog.categories
    val resolvedInitialCat = if (categories.contains(initialCategory)) initialCategory else "All"
    var selectedCategory by remember(resolvedInitialCat) { mutableStateOf(resolvedInitialCat) }
    var favoritesOnly by remember { mutableStateOf(false) }
    var showAppliedOnly by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }

    val totalCount = remember(isFullCatalogLoaded) {
        EffectCatalog.countForCategory("All")
    }
    val activeAccent = Color(EffectCatalog.accentHexForCategory(selectedCategory))

    val filteredPresets by produceState(
        initialValue = EffectCatalog.filterPresets(
            category = selectedCategory,
            query = searchQuery,
            favoritesOnly = favoritesOnly,
            favoriteIds = favoriteIds
        ),
        selectedCategory,
        favoritesOnly,
        searchQuery,
        favoriteIds,
        isFullCatalogLoaded
    ) {
        value = withContext(Dispatchers.Default) {
            EffectCatalog.filterPresets(
                category = selectedCategory,
                query = searchQuery,
                favoritesOnly = favoritesOnly,
                favoriteIds = favoriteIds
            )
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.88f)
                .clip(uiConfig.cardShape)
                .testTag("effect_library_dialog"),
            color = palette.darkBg,
            shape = uiConfig.cardShape,
            border = BorderStroke(strokeWidth, palette.border)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(palette.surface)
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = palette.accentPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                        Column {
                            Text(
                                text = "Effects Library",
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.textPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            val targetNote = selectedClipTitle?.let { " • Clip: $it" } ?: ""
                            Text(
                                text = if (showAppliedOnly) {
                                    "${activeEffects.size} applied$targetNote"
                                } else {
                                    "$totalCount effects • ${filteredPresets.size} shown$targetNote"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.accentPrimary,
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(36.dp)
                            .testTag("fx_library_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close Effects Library",
                            tint = palette.textSecondary
                        )
                    }
                }

                // Search Bar
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = {
                        searchQuery = it
                        if (showAppliedOnly && it.isNotBlank()) showAppliedOnly = false
                    },
                    placeholder = {
                        Text(
                            text = "Search $totalCount+ FX (Teal-Orange, Bloom, VHS, Nebula, Glitch...)",
                            fontSize = 12.sp,
                            color = palette.textMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    leadingIcon = {
                        Icon(Icons.Default.Search, contentDescription = null, tint = palette.accentPrimary, modifier = Modifier.size(18.dp))
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Default.Close, contentDescription = "Clear search", tint = palette.textSecondary, modifier = Modifier.size(16.dp))
                            }
                        }
                    },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = palette.accentPrimary,
                        unfocusedBorderColor = palette.border,
                        focusedTextColor = palette.textPrimary,
                        unfocusedTextColor = palette.textPrimary,
                        focusedContainerColor = palette.surfaceVariant,
                        unfocusedContainerColor = palette.surfaceVariant
                    ),
                    shape = uiConfig.buttonShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                        .testTag("fx_library_search_input")
                )

                // Functional Category Tabs
                val selectedCatIndex = categories.indexOf(selectedCategory).coerceAtLeast(0)
                ScrollableTabRow(
                    selectedTabIndex = selectedCatIndex,
                    containerColor = palette.surface,
                    contentColor = activeAccent,
                    edgePadding = 10.dp,
                    indicator = { positions ->
                        TabRowDefaults.SecondaryIndicator(
                            modifier = Modifier.tabIndicatorOffset(positions[selectedCatIndex]),
                            color = activeAccent,
                            height = 2.5.dp
                        )
                    },
                    divider = {}
                ) {
                    categories.forEach { cat ->
                        val count = remember(cat, isFullCatalogLoaded) { EffectCatalog.countForCategory(cat) }
                        val isSelected = !showAppliedOnly && cat == selectedCategory
                        val catAccent = Color(EffectCatalog.accentHexForCategory(cat))
                        Tab(
                            selected = isSelected,
                            onClick = {
                                showAppliedOnly = false
                                favoritesOnly = false
                                selectedCategory = cat
                            },
                            modifier = Modifier.testTag("fx_cat_${cat.lowercase().replace(" ", "_").replace("&", "and")}"),
                            text = {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Text(
                                        text = cat,
                                        color = if (isSelected) catAccent else palette.textSecondary,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        fontSize = 12.sp
                                    )
                                    Surface(
                                        color = catAccent.copy(alpha = if (isSelected) 0.25f else 0.12f),
                                        shape = uiConfig.chipShape
                                    ) {
                                        Text(
                                            text = "$count",
                                            color = catAccent,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                        )
                                    }
                                }
                            }
                        )
                    }
                }

                // Utility Filter Row: Favorites + Applied Clip FX
                LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    item {
                        Surface(
                            color = if (favoritesOnly && !showAppliedOnly) palette.accentTertiary.copy(alpha = 0.22f) else palette.surfaceVariant,
                            shape = uiConfig.chipShape,
                            border = BorderStroke(strokeWidth, if (favoritesOnly && !showAppliedOnly) palette.accentTertiary else palette.border),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(uiConfig.chipShape)
                                .clickable {
                                    showAppliedOnly = false
                                    favoritesOnly = !favoritesOnly
                                }
                                .testTag("fx_favorites_filter")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Star,
                                    contentDescription = "Favorites filter",
                                    tint = palette.accentTertiary,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = "Favorites (${favoriteIds.size})",
                                    color = if (favoritesOnly && !showAppliedOnly) palette.accentTertiary else palette.textSecondary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }

                    item {
                        Surface(
                            color = if (showAppliedOnly) palette.accentContainer else palette.surfaceVariant,
                            shape = uiConfig.chipShape,
                            border = BorderStroke(strokeWidth, if (showAppliedOnly) palette.accentPrimary else palette.border),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(uiConfig.chipShape)
                                .clickable { showAppliedOnly = !showAppliedOnly }
                                .testTag("fx_applied_filter")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Tune,
                                    contentDescription = "Applied effects options",
                                    tint = palette.accentPrimary,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = "Options (${activeEffects.size})",
                                    color = if (showAppliedOnly) palette.onAccentContainer else palette.textSecondary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                }

                // Body: Either Applied Clip Effects Controls or Preset Browser Grid
                if (showAppliedOnly) {
                    if (activeEffects.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Tune,
                                    contentDescription = null,
                                    tint = palette.textMuted,
                                    modifier = Modifier.size(36.dp)
                                )
                                Text(
                                    text = "No effects applied to this clip yet",
                                    color = palette.textPrimary,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 14.sp
                                )
                                Text(
                                    text = "Browse the catalog to stack 1 or more effects",
                                    color = palette.textMuted,
                                    fontSize = 11.sp
                                )
                                Button(
                                    onClick = { showAppliedOnly = false },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = palette.accentPrimary,
                                        contentColor = palette.onAccentPrimary
                                    ),
                                    shape = uiConfig.buttonShape,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("fx_add_another_button")
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Browse & Add Effects", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                }
                            }
                        }
                    } else {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                        ) {
                            Button(
                                onClick = { showAppliedOnly = false },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = palette.accentContainer,
                                    contentColor = palette.onAccentContainer
                                ),
                                border = BorderStroke(strokeWidth, palette.accentPrimary),
                                shape = uiConfig.buttonShape,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 4.dp)
                                    .minimumInteractiveComponentSize()
                                    .testTag("fx_add_another_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Add,
                                    contentDescription = "Add another effect",
                                    tint = palette.accentPrimary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Add Another Effect (${activeEffects.size} stacked)",
                                    color = palette.accentPrimary,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                )
                            }
                            LazyColumn(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                                    .testTag("fx_applied_list"),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                itemsIndexed(activeEffects, key = { _, fx -> fx.id }) { idx, fx ->
                                    EffectCard(
                                        effect = fx,
                                        onUpdate = onUpdateEffect,
                                        onDelete = { onDeleteEffect(fx.id) },
                                        canMoveUp = idx > 0,
                                        canMoveDown = idx < activeEffects.lastIndex,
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
                } else if (filteredPresets.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = null,
                                tint = palette.textMuted,
                                modifier = Modifier.size(36.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "No matching effects found",
                                color = palette.textPrimary,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp
                            )
                            Text(
                                text = "Try clearing the search term or switching categories",
                                color = palette.textMuted,
                                fontSize = 11.sp
                            )
                        }
                    }
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 156.dp),
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .testTag("fx_library_grid"),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(filteredPresets, key = { it.id }) { preset ->
                            val appliedCount = activeEffects.count {
                                it.presetId == preset.id || it.effectiveName == preset.name
                            }
                            EffectPresetCard(
                                preset = preset,
                                isFavorite = favoriteIds.contains(preset.id),
                                appliedCount = appliedCount,
                                onToggleFavorite = { onToggleFavorite(preset.id) },
                                onClick = {
                                    onSelectEffect(preset)
                                    showAppliedOnly = true
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EffectPresetCard(
    preset: EffectPreset,
    isFavorite: Boolean,
    appliedCount: Int = 0,
    onToggleFavorite: () -> Unit,
    onClick: () -> Unit
) {
    val palette = studioPalette()
    val uiConfig = studioUiConfig()
    val strokeWidth = uiConfig.uiStyle.borderWidthDp.dp
    val categoryColor = Color(EffectCatalog.accentHexForCategory(preset.category))
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(uiConfig.cardShape)
            .clickable(onClick = onClick)
            .testTag("fx_preset_${preset.id}"),
        color = palette.cardBg,
        shape = uiConfig.cardShape,
        border = BorderStroke(strokeWidth, if (appliedCount > 0) palette.accentPrimary.copy(alpha = 0.72f) else categoryColor.copy(alpha = 0.36f))
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    val kernelTag = remember(preset.kernel) { kernelBadgeLabel(preset.kernel) }
                    Surface(
                        color = categoryColor.copy(alpha = 0.18f),
                        shape = uiConfig.chipShape
                    ) {
                        Text(
                            text = kernelTag,
                            color = categoryColor,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    if (appliedCount > 0) {
                        Surface(
                            color = palette.accentContainer,
                            shape = uiConfig.chipShape,
                            border = BorderStroke(1.dp, palette.accentPrimary.copy(alpha = 0.6f))
                        ) {
                            Text(
                                text = "Added ×$appliedCount",
                                color = palette.accentPrimary,
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                            )
                        }
                    }
                }

                IconButton(
                    onClick = onToggleFavorite,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Default.Star else Icons.Outlined.StarOutline,
                        contentDescription = if (isFavorite) "Remove favorite" else "Favorite effect",
                        tint = if (isFavorite) palette.accentTertiary else palette.textMuted,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Cinema-grade live miniature scene preview transformed & graded per effect kernel
            EffectLivePreviewCanvas(
                preset = preset,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(86.dp)
                    .clip(uiConfig.buttonShape)
                    .clipToBounds()
                    .testTag("fx_live_preview_${preset.id}")
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = preset.name,
                color = palette.textPrimary,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                lineHeight = 15.sp
            )

            Spacer(modifier = Modifier.height(3.dp))

            Text(
                text = preset.description,
                color = palette.textSecondary,
                fontSize = 10.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                lineHeight = 13.sp
            )

            Spacer(modifier = Modifier.height(5.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color(preset.defaultColorHex))
                    )
                    if (preset.supportsSecondaryColor) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(Color(preset.defaultSecondaryColorHex))
                        )
                    }
                    Text(
                        text = preset.paramALabel,
                        color = palette.textMuted,
                        fontSize = 9.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = "${(preset.defaultIntensity * 100).toInt()}%",
                    color = categoryColor,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun EffectLivePreviewCanvas(
    preset: EffectPreset,
    modifier: Modifier = Modifier
) {
    val primary = Color(preset.defaultColorHex)
    val secondary = if (preset.supportsSecondaryColor) Color(preset.defaultSecondaryColorHex) else primary.copy(alpha = 0.72f)
    EffectLivePreviewCanvas(
        kernel = preset.kernel,
        primary = primary,
        secondary = secondary,
        speed = preset.defaultSpeed,
        idSeed = preset.id,
        animate = true,
        intensity = preset.defaultIntensity,
        paramA = preset.defaultParamA,
        paramB = preset.defaultParamB,
        paramC = preset.defaultParamC,
        variantEnabled = preset.defaultVariantEnabled,
        modifier = modifier
    )
}

@Composable
internal fun EffectLivePreviewCanvas(
    kernel: EffectKernel,
    primary: Color,
    secondary: Color,
    speed: Float = 1.0f,
    idSeed: String = "fx",
    animate: Boolean = true,
    intensity: Float = 0.8f,
    paramA: Float = 0.5f,
    paramB: Float = 0.5f,
    paramC: Float = 0.5f,
    variantEnabled: Boolean = false,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "fx_preview_$idSeed")
    val durationMs = (2400f / speed.coerceIn(0.4f, 2.5f)).toInt().coerceIn(900, 3500)
    val animPhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = durationMs, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "fx_phase"
    )
    val phase = if (animate) animPhase else 0.32f
    val fxStrength = intensity.coerceIn(0.15f, 1.0f)

    Canvas(modifier = modifier.background(Color(0xFF0A0E17))) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val cy = h / 2f
        val rad = (phase * 2f * PI).toFloat()

        when (kernel) {
            EffectKernel.CAMERA_SHAKE -> {
                val ampScale = (0.45f + paramA * 0.95f) * fxStrength
                val ampX = w * 0.055f * ampScale
                val ampY = h * 0.06f * ampScale
                val dx = (sin(rad * 3f) * 0.62f + cos(rad * 7f) * 0.38f) * ampX
                val dy = (cos(rad * 4f) * 0.62f + sin(rad * 5f) * 0.38f) * ampY
                val tilt = sin(rad * 3f) * (if (variantEnabled) 7.2f else 3.8f) * ampScale
                withTransform({
                    translate(left = dx * 0.45f, top = dy * 0.45f)
                    rotate(degrees = tilt * 0.6f, pivot = Offset(cx, cy))
                    scale(1.18f, 1.18f, pivot = Offset(cx, cy))
                }) {
                    drawSampleScene(w, h, alpha = 0.25f * fxStrength)
                }
                withTransform({
                    translate(left = dx, top = dy)
                    rotate(degrees = tilt, pivot = Offset(cx, cy))
                    scale(1.18f, 1.18f, pivot = Offset(cx, cy))
                }) {
                    drawSampleScene(w, h)
                }
                // Subtle shutter impact flash at peak shake
                val shakeMag = (kotlin.math.abs(sin(rad * 3f))).coerceIn(0f, 1f)
                if (shakeMag > 0.85f) {
                    drawRect(Color.White.copy(alpha = (shakeMag - 0.85f) * 1.1f * fxStrength), blendMode = BlendMode.Screen)
                }
            }

            EffectKernel.ZOOM_PULSE -> {
                val pulse = ((sin(rad * 2f) + 1f) * 0.5f)
                val beat = pulse * pulse
                val zScale = 1.0f + beat * (0.14f + paramA * 0.26f) * fxStrength
                withTransform({ scale(zScale * 1.05f, zScale * 1.05f, pivot = Offset(cx, cy)) }) {
                    drawSampleScene(w, h, alpha = 0.28f * beat * fxStrength)
                }
                withTransform({ scale(zScale, zScale, pivot = Offset(cx, cy)) }) {
                    drawSampleScene(w, h)
                }
                drawCircle(
                    color = primary.copy(alpha = (1f - pulse) * 0.52f * fxStrength),
                    radius = h * (0.22f + pulse * 0.58f),
                    center = Offset(cx, cy),
                    style = Stroke(width = 1.8.dp.toPx())
                )
            }

            EffectKernel.VORTEX_SWIRL -> {
                val dir = if (variantEnabled) -1f else 1f
                val twist = dir * sin(rad) * (8f + paramA * 18f) * fxStrength
                withTransform({
                    rotate(degrees = twist * 1.4f, pivot = Offset(cx, cy))
                    scale(1.26f, 1.26f, pivot = Offset(cx, cy))
                }) {
                    drawSampleScene(w, h, alpha = 0.35f * fxStrength)
                }
                withTransform({
                    rotate(degrees = twist, pivot = Offset(cx, cy))
                    scale(1.22f, 1.22f, pivot = Offset(cx, cy))
                }) {
                    drawSampleScene(w, h)
                }
                val armCount = (4 + (paramA * 3f).toInt()).coerceIn(4, 7)
                for (i in 0 until armCount) {
                    val rArc = h * (0.12f + i * 0.10f)
                    drawArc(
                        color = (if (i % 2 == 0) primary else secondary).copy(alpha = (0.56f - i * 0.06f).coerceAtLeast(0.15f) * fxStrength),
                        startAngle = dir * phase * 360f + i * 48f,
                        sweepAngle = 110f + paramC * 45f,
                        useCenter = false,
                        topLeft = Offset(cx - rArc, cy - rArc),
                        size = Size(rArc * 2f, rArc * 2f),
                        style = Stroke(width = (1.6f - i * 0.15f).coerceAtLeast(0.8f).dp.toPx(), cap = StrokeCap.Round),
                        blendMode = BlendMode.Screen
                    )
                }
            }

            EffectKernel.WAVE_WARP -> {
                val freq = 2f + paramA * 6f
                val ampFrac = (0.018f + (0.025f + paramC * 0.055f) * fxStrength)
                val bands = 24
                if (variantEnabled) {
                    // Vertical traveling wave ribbons
                    for (b in 0 until bands) {
                        val tNorm = b / bands.toFloat()
                        val left = tNorm * w
                        val right = ((b + 1) / bands.toFloat()) * w
                        val dy = sin(rad * 2f + tNorm * freq * PI.toFloat()) * h * ampFrac
                        clipRect(left = left, right = right + 1f) {
                            withTransform({
                                translate(left = 0f, top = dy)
                                scale(1.04f, 1.14f, pivot = Offset(cx, cy))
                            }) {
                                drawSampleScene(w, h)
                            }
                        }
                    }
                    // Caustic refraction crest highlight
                    val waveLine = Path()
                    for (s in 0..24) {
                        val t = s / 24f
                        val x = t * w
                        val y = cy + sin(rad * 2f + t * freq * PI.toFloat()) * h * ampFrac
                        if (s == 0) waveLine.moveTo(x, y) else waveLine.lineTo(x, y)
                    }
                    drawPath(
                        waveLine,
                        brush = Brush.horizontalGradient(listOf(Color.Transparent, primary.copy(alpha = 0.34f * fxStrength), Color.White.copy(alpha = 0.28f * fxStrength), Color.Transparent)),
                        style = Stroke(width = 1.4.dp.toPx(), cap = StrokeCap.Round),
                        blendMode = BlendMode.Screen
                    )
                } else {
                    // Horizontal traveling wave strips
                    for (b in 0 until bands) {
                        val tNorm = b / bands.toFloat()
                        val top = tNorm * h
                        val bot = ((b + 1) / bands.toFloat()) * h
                        val dx = sin(rad * 2f + tNorm * freq * PI.toFloat()) * w * ampFrac
                        clipRect(top = top, bottom = bot + 1f) {
                            withTransform({
                                translate(left = dx, top = 0f)
                                scale(1.16f, 1.04f, pivot = Offset(cx, cy))
                            }) {
                                drawSampleScene(w, h)
                            }
                        }
                    }
                    val waveLine = Path()
                    for (s in 0..24) {
                        val t = s / 24f
                        val y = t * h
                        val x = cx + sin(rad * 2f + t * freq * PI.toFloat()) * w * ampFrac
                        if (s == 0) waveLine.moveTo(x, y) else waveLine.lineTo(x, y)
                    }
                    drawPath(
                        waveLine,
                        brush = Brush.verticalGradient(listOf(Color.Transparent, primary.copy(alpha = 0.34f * fxStrength), Color.White.copy(alpha = 0.28f * fxStrength), Color.Transparent)),
                        style = Stroke(width = 1.4.dp.toPx(), cap = StrokeCap.Round),
                        blendMode = BlendMode.Screen
                    )
                }
            }

            EffectKernel.WATER_RIPPLE -> {
                val centerY = h * 0.70f
                val rippleFreq = 8f + paramA * 10f
                val amp = (1.5f + paramC * 4.5f) * fxStrength
                val strips = 16
                for (s in 0 until strips) {
                    val top = (s / strips.toFloat()) * h
                    val bot = ((s + 1) / strips.toFloat()) * h
                    val yMid = (top + bot) * 0.5f
                    val distNorm = kotlin.math.abs(yMid - centerY) / h
                    val falloff = kotlin.math.exp(-distNorm * 2.2f)
                    val dx = sin(distNorm * rippleFreq * PI.toFloat() - rad * 2.2f) * amp * falloff * (w * 0.012f)
                    clipRect(top = top, bottom = bot + 1f) {
                        withTransform({
                            translate(left = dx, top = 0f)
                            scale(1.06f, 1.02f, pivot = Offset(cx, centerY))
                        }) {
                            drawSampleScene(w, h)
                        }
                    }
                }
                val ringCount = (3 + (paramA * 4f).toInt()).coerceIn(3, 7)
                val centers = if (variantEnabled) {
                    listOf(Offset(w * 0.36f, h * 0.68f), Offset(w * 0.66f, h * 0.74f))
                } else {
                    listOf(Offset(cx, centerY))
                }
                centers.forEachIndexed { cIdx, cPt ->
                    val ringTint = if (cIdx == 0) primary else secondary
                    for (ring in 0 until ringCount) {
                        val t = ((phase * 1.15f + ring / ringCount.toFloat()) % 1f)
                        val rX = t * w * (if (variantEnabled) 0.36f else 0.52f)
                        val rY = t * h * (if (variantEnabled) 0.18f else 0.26f)
                        val fade = (1f - t) * (0.45f + 0.35f * fxStrength)
                        drawOval(
                            color = ringTint.copy(alpha = fade.coerceIn(0f, 0.85f)),
                            topLeft = Offset(cPt.x - rX, cPt.y - rY),
                            size = Size(rX * 2f, rY * 2f),
                            style = Stroke(width = ((1.2f + paramC * 1.4f) * (1f - t * 0.45f)).dp.toPx()),
                            blendMode = BlendMode.Screen
                        )
                        drawOval(
                            color = Color.White.copy(alpha = (fade * 0.55f).coerceIn(0f, 0.65f)),
                            topLeft = Offset(cPt.x - rX * 0.96f, cPt.y - rY * 0.96f),
                            size = Size(rX * 1.92f, rY * 1.92f),
                            style = Stroke(width = 0.8.dp.toPx()),
                            blendMode = BlendMode.Screen
                        )
                    }
                }
            }

            EffectKernel.GAUSSIAN_BLUR, EffectKernel.FROSTED_GLASS, EffectKernel.TILT_SHIFT -> {
                val blurFactor = (0.45f + paramA * 0.95f) * fxStrength
                val rInner = (1.8f * blurFactor).dp.toPx()
                val rOuter = (3.9f * blurFactor).dp.toPx()
                drawSampleScene(w, h, alpha = 0.24f)
                for (i in 0 until 6) {
                    val a = (i / 6f) * 2f * PI.toFloat()
                    withTransform({ translate(left = cos(a) * rInner, top = sin(a) * rInner) }) {
                        drawSampleScene(w, h, alpha = 0.16f)
                    }
                    withTransform({ translate(left = cos(a + 0.52f) * rOuter, top = sin(a + 0.52f) * rOuter) }) {
                        drawSampleScene(w, h, alpha = 0.12f)
                    }
                }
                if (kernel == EffectKernel.TILT_SHIFT) {
                    val centerFrac = paramB.coerceIn(0.20f, 0.80f)
                    val halfBand = (0.28f - paramA * 0.14f).coerceIn(0.10f, 0.26f)
                    val bandTop = ((centerFrac - halfBand).coerceIn(0f, 1f)) * h
                    val bandBot = ((centerFrac + halfBand).coerceIn(0f, 1f)) * h
                    clipRect(top = bandTop, bottom = bandBot) {
                        drawSampleScene(w, h, alpha = 1f)
                    }
                    drawLine(
                        brush = Brush.horizontalGradient(listOf(Color.Transparent, primary.copy(alpha = 0.65f * fxStrength), Color.Transparent)),
                        start = Offset(0f, bandTop),
                        end = Offset(w, bandTop),
                        strokeWidth = 1.dp.toPx()
                    )
                    drawLine(
                        brush = Brush.horizontalGradient(listOf(Color.Transparent, primary.copy(alpha = 0.65f * fxStrength), Color.Transparent)),
                        start = Offset(0f, bandBot),
                        end = Offset(w, bandBot),
                        strokeWidth = 1.dp.toPx()
                    )
                } else if (kernel == EffectKernel.FROSTED_GLASS) {
                    val frostAlpha = (0.12f + paramC * 0.22f) * fxStrength
                    drawRect(
                        brush = Brush.linearGradient(
                            listOf(Color.White.copy(alpha = frostAlpha * 1.1f), primary.copy(alpha = frostAlpha * 0.5f), Color.White.copy(alpha = frostAlpha * 0.85f))
                        ),
                        blendMode = BlendMode.Screen
                    )
                    for (s in 0..3) {
                        val sx = (s * 0.28f + 0.08f) * w
                        drawLine(Color.White.copy(alpha = 0.16f * fxStrength), Offset(sx, 0f), Offset(sx - w * 0.12f, h), strokeWidth = 4.dp.toPx(), blendMode = BlendMode.Screen)
                    }
                }
            }

            EffectKernel.GLOW, EffectKernel.ORTON_DIFFUSION -> {
                drawSampleScene(w, h)
                val pulse = 0.78f + 0.22f * sin(rad)
                val glowRad = h * (0.65f + paramA * 0.52f)
                val glowAlpha = (0.35f + fxStrength * 0.65f) * pulse
                // Soft wide cinema bloom wash
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.White.copy(alpha = (0.58f * glowAlpha).coerceIn(0f, 0.90f)),
                            primary.copy(alpha = (0.46f * glowAlpha).coerceIn(0f, 0.85f)),
                            secondary.copy(alpha = (0.24f * glowAlpha).coerceIn(0f, 0.65f)),
                            Color.Transparent
                        ),
                        center = Offset(w * 0.72f, h * 0.30f),
                        radius = glowRad
                    ),
                    radius = glowRad,
                    center = Offset(w * 0.72f, h * 0.30f),
                    blendMode = BlendMode.Screen
                )
                if (kernel == EffectKernel.ORTON_DIFFUSION) {
                    val r = (1.6f + paramC * 2.4f).dp.toPx()
                    for (i in 0..3) {
                        val a = i * (PI.toFloat() / 2f)
                        withTransform({ translate(cos(a) * r, sin(a) * r) }) {
                            drawSampleScene(w, h, alpha = 0.15f * fxStrength)
                        }
                    }
                }
            }

            EffectKernel.MOTION_BLUR -> {
                val smear = (1.8f + paramA * 3.4f).dp.toPx() * fxStrength * (0.65f + 0.35f * kotlin.math.abs(sin(rad)))
                val taps = listOf(-3f to 0.10f, -2f to 0.16f, -1f to 0.24f, 0f to 0.42f, 1f to 0.24f, 2f to 0.16f, 3f to 0.10f)
                taps.forEach { (off, alpha) ->
                    withTransform({ translate(left = off * smear, top = 0f) }) {
                        drawSampleScene(w, h, alpha = alpha)
                    }
                }
            }

            EffectKernel.RADIAL_BLUR -> {
                drawSampleScene(w, h, alpha = 0.65f)
                val zoomStep = (0.035f + paramA * 0.065f) * fxStrength
                for (step in 1..4) {
                    val s = 1f + step * zoomStep
                    withTransform({ scale(s, s, pivot = Offset(cx, cy)) }) {
                        drawSampleScene(w, h, alpha = (0.24f / step * 1.6f) * fxStrength)
                    }
                }
            }

            EffectKernel.CHROMATIC_ABERRATION, EffectKernel.PRISM_SHIFT -> {
                val shift = ((1.6f + paramA * 3.6f) + kotlin.math.abs(sin(rad)) * 3.2f * paramA).dp.toPx() * fxStrength
                val dy = if (kernel == EffectKernel.PRISM_SHIFT) sin(rad * 1.5f) * (1.2f + paramA * 2.4f).dp.toPx() * fxStrength else 0f
                drawRect(Color(0xFF04060D))
                withTransform({ translate(left = -shift, top = -dy) }) {
                    drawSampleScene(
                        w = w, h = h,
                        skyTop = Color(0xFF6A081E), skyMid = Color(0xFFD61E4A), sunColor = Color(0xFFFF3B6B),
                        farRidge = Color(0xFF8E102C), nearPeak = Color(0xFF3E0512), lakeTint = Color(0xFF680B20),
                        alpha = 0.68f
                    )
                }
                drawSampleScene(
                    w = w, h = h,
                    skyTop = Color(0xFF083A28), skyMid = Color(0xFF14B86E), sunColor = Color(0xFF80FFBA),
                    farRidge = Color(0xFF0F5E3F), nearPeak = Color(0xFF052418), lakeTint = Color(0xFF0C4A33),
                    alpha = 0.60f
                )
                withTransform({ translate(left = shift, top = dy) }) {
                    drawSampleScene(
                        w = w, h = h,
                        skyTop = Color(0xFF043458), skyMid = Color(0xFF0AAEE0), sunColor = Color(0xFF00F0FF),
                        farRidge = Color(0xFF085B82), nearPeak = Color(0xFF031F36), lakeTint = Color(0xFF064262),
                        alpha = 0.68f
                    )
                }
                drawSampleScene(w, h, alpha = 0.42f)
            }

            EffectKernel.GLITCH_BLOCK -> {
                drawSampleScene(w, h)
                val glitchScale = (0.45f + paramA * 0.95f) * fxStrength
                val bands = listOf(0.18f to 0.14f, 0.46f to 0.11f, 0.72f to 0.13f)
                bands.forEachIndexed { idx, (topFrac, hFrac) ->
                    val yTop = ((topFrac + phase * (0.4f + idx * 0.25f)) % 0.85f) * h
                    val sliceH = h * hFrac
                    val shift = sin(rad * (5f + idx * 2f) + idx * 1.7f) * w * 0.12f * glitchScale
                    clipRect(top = yTop, bottom = yTop + sliceH) {
                        withTransform({ translate(left = shift, top = 0f) }) {
                            drawSampleScene(w, h, sunColor = if (idx % 2 == 0) primary else secondary)
                        }
                    }
                    drawRect(
                        color = (if (idx % 2 == 0) Color(0xFF00F0FF) else Color(0xFFFF2E63)).copy(alpha = 0.36f * fxStrength),
                        topLeft = Offset(0f, yTop),
                        size = Size(w, 1.8.dp.toPx()),
                        blendMode = BlendMode.Screen
                    )
                }
            }

            EffectKernel.VHS_TRACKING -> {
                drawSampleScene(w, h)
                val bandY = ((phase * (0.65f + paramA * 0.65f)) % 0.88f) * h
                val bandH = h * (0.12f + paramC * 0.14f) * (0.6f + fxStrength * 0.5f)
                drawRect(Color.Black.copy(alpha = 0.42f * fxStrength), topLeft = Offset(0f, bandY), size = Size(w, bandH))
                val streaks = (4 + (paramA * 6f).toInt()).coerceIn(4, 10)
                for (s in 0..streaks) {
                    val sy = bandY + (s / streaks.toFloat()) * bandH
                    val sx = sin(rad * 11f + s * 2.7f) * w * (0.08f + paramA * 0.12f)
                    drawLine(
                        color = Color.White.copy(alpha = 0.62f * fxStrength),
                        start = Offset(sx, sy),
                        end = Offset(w + sx, sy),
                        strokeWidth = (0.8f + paramC * 0.8f).dp.toPx()
                    )
                }
                drawLine(primary.copy(alpha = 0.52f * fxStrength), Offset(0f, bandY + bandH), Offset(w, bandY + bandH), strokeWidth = 1.4.dp.toPx(), blendMode = BlendMode.Screen)
            }

            EffectKernel.VHS_CHROMA_SHIFT -> {
                drawSampleScene(w, h)
                val bars = (3 + (paramA * 4f).toInt()).coerceIn(3, 7)
                for (b in 0 until bars) {
                    val y = ((b / bars.toFloat() + phase * 0.5f) % 1f) * h
                    val shift = sin(rad * 6f + b * 2f) * w * (0.05f + paramA * 0.08f) * fxStrength
                    val thickness = (2f + paramC * 2.5f).dp.toPx()
                    drawRect(primary.copy(alpha = 0.34f * fxStrength), topLeft = Offset(shift, y), size = Size(w, thickness), blendMode = BlendMode.Screen)
                    drawRect(secondary.copy(alpha = 0.28f * fxStrength), topLeft = Offset(-shift, y + 2.dp.toPx()), size = Size(w, thickness * 0.85f), blendMode = BlendMode.Screen)
                }
            }

            EffectKernel.NIGHT_VISION -> {
                drawSampleScene(w, h, alpha = (1f - fxStrength * 0.8f).coerceAtLeast(0f))
                drawSampleScene(
                    w = w, h = h,
                    skyTop = Color(0xFF031407), skyMid = Color(0xFF0D441B), sunColor = Color(0xFF78FF96),
                    farRidge = Color(0xFF145C26), nearPeak = Color(0xFF041C0A), lakeTint = Color(0xFF0C3817),
                    alpha = fxStrength
                )
                val lines = (6 + (paramA * 8f).toInt()).coerceIn(6, 14)
                for (row in 0..lines) {
                    val y = (row / lines.toFloat()) * h
                    drawLine(Color(0xFF39FF6E).copy(alpha = 0.18f * fxStrength), Offset(0f, y), Offset(w, y), strokeWidth = 0.7.dp.toPx())
                }
                val rScope = w * (0.64f - paramC * 0.20f)
                drawRect(
                    brush = Brush.radialGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.82f * fxStrength)), center = Offset(cx, cy), radius = rScope)
                )
            }

            EffectKernel.THERMAL_HEAT -> {
                drawSampleScene(w, h, alpha = (1f - fxStrength * 0.85f).coerceAtLeast(0f))
                drawSampleScene(
                    w = w, h = h,
                    skyTop = Color(0xFF1C094C), skyMid = Color(0xFF9C126E), sunColor = Color(0xFFFFF466),
                    farRidge = Color(0xFFFF5E1A), nearPeak = Color(0xFF280B5E), lakeTint = Color(0xFF561078),
                    alpha = fxStrength
                )
                val heatR = h * (0.42f + paramA * 0.28f)
                drawCircle(
                    brush = Brush.radialGradient(listOf(Color(0xFFFFFF99).copy(alpha = 0.52f * fxStrength), Color(0xFFFF4D00).copy(alpha = 0.30f * fxStrength), Color.Transparent), center = Offset(w * 0.72f, h * 0.30f), radius = heatR),
                    radius = heatR, center = Offset(w * 0.72f, h * 0.30f), blendMode = BlendMode.Screen
                )
            }

            EffectKernel.DUOTONE_GRADE -> {
                drawSampleScene(w, h, alpha = (1f - fxStrength).coerceAtLeast(0f))
                drawSampleScene(
                    w = w, h = h,
                    skyTop = secondary, skyMid = primary.copy(alpha = 0.78f + paramA * 0.20f), sunColor = Color.White,
                    farRidge = primary.copy(alpha = 0.50f), nearPeak = secondary.copy(alpha = 0.92f), lakeTint = secondary,
                    alpha = fxStrength
                )
            }

            EffectKernel.SOLARIZE_INVERT -> {
                drawSampleScene(w, h, alpha = (1f - fxStrength).coerceAtLeast(0f))
                drawSampleScene(
                    w = w, h = h,
                    skyTop = Color(0xFFE0C8A4), skyMid = Color(0xFF24CFD4), sunColor = Color(0xFF14182B),
                    farRidge = Color(0xFFE8984E), nearPeak = Color(0xFFF2EFE8), lakeTint = Color(0xFF8AA8C9),
                    alpha = fxStrength
                )
            }

            EffectKernel.SHARPEN_CLARITY -> {
                drawSampleScene(
                    w = w, h = h,
                    skyTop = Color(0xFF0A2044), skyMid = Color(0xFF2872AD), sunColor = Color(0xFFFFF8D6),
                    farRidge = Color(0xFF2A517D), nearPeak = Color(0xFF0B1424), lakeTint = Color(0xFF19426D)
                )
                drawLine(Color.White.copy(alpha = 0.52f), Offset(0f, h * 0.64f), Offset(w, h * 0.64f), strokeWidth = 1.dp.toPx())
            }

            EffectKernel.OLD_FILM_SCRATCH -> {
                drawSampleScene(w, h, alpha = (1f - fxStrength * 0.8f).coerceAtLeast(0f))
                drawSampleScene(
                    w = w, h = h,
                    skyTop = Color(0xFF3A2A1A), skyMid = Color(0xFF8F6740), sunColor = Color(0xFFFFDCAA),
                    farRidge = Color(0xFF563C26), nearPeak = Color(0xFF20140B), lakeTint = Color(0xFF473120),
                    alpha = fxStrength
                )
                val scratches = (2 + (paramA * 4f).toInt()).coerceIn(2, 6)
                for (i in 0 until scratches) {
                    val sx = ((phase * (1.1f + i * 0.35f) + i * 0.27f) % 1f) * w
                    drawLine(Color(0xFFFFEAC4).copy(alpha = 0.54f * fxStrength), Offset(sx, 0f), Offset(sx + 1.dp.toPx(), h), strokeWidth = 0.9.dp.toPx())
                }
                val specks = (4 + (paramA * 6f).toInt()).coerceIn(4, 10)
                for (d in 0 until specks) {
                    val dx = (((d * 47 + (phase * 11f).toInt() * 19) % 100) / 100f) * w
                    val dy = (((d * 73 + (phase * 7f).toInt() * 29) % 100) / 100f) * h
                    drawCircle(Color(0xFF1A0E06).copy(alpha = 0.55f * fxStrength), radius = (0.9f + paramC * 0.7f).dp.toPx(), center = Offset(dx, dy))
                }
            }

            EffectKernel.FILM_BURN -> {
                drawSampleScene(
                    w = w, h = h,
                    skyTop = Color(0xFF3A1D12), skyMid = Color(0xFF9C4720), sunColor = Color(0xFFFFD8A0),
                    farRidge = Color(0xFF5E2B18), nearPeak = Color(0xFF24110A), lakeTint = Color(0xFF4E2618)
                )
                val pulse = (0.78f + 0.22f * sin(rad * 2f)) * fxStrength
                val burnR = h * (0.68f + paramA * 0.45f)
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(Color(0xFFFFF4C4).copy(alpha = (0.82f * pulse).coerceIn(0f, 0.95f)), Color(0xFFFF6D1A).copy(alpha = (0.64f * pulse).coerceIn(0f, 0.88f)), Color(0xFFAA1408).copy(alpha = 0.28f * fxStrength), Color.Transparent),
                        center = Offset(w * 0.14f, h * 0.22f), radius = burnR
                    ),
                    radius = burnR, center = Offset(w * 0.14f, h * 0.22f), blendMode = BlendMode.Screen
                )
            }

            EffectKernel.FILM_GRAIN -> {
                drawSampleScene(
                    w = w, h = h,
                    skyTop = Color(0xFF222A3D), skyMid = Color(0xFF56627E), sunColor = Color(0xFFFFD9A0),
                    farRidge = Color(0xFF353E54), nearPeak = Color(0xFF161A26), lakeTint = Color(0xFF283044)
                )
                val bucket = (phase * 14f).toInt()
                val grainCount = (28 + (paramA * 48f).toInt()).coerceIn(28, 76)
                val dotR = (0.65f + paramC * 0.65f).dp.toPx()
                for (i in 0..grainCount) {
                    val hx = sin(i * 12.9898f + bucket * 78.233f) * 43758.5453f
                    val hy = sin(i * 93.9898f + bucket * 19.133f) * 24634.6345f
                    val gx = (hx - kotlin.math.floor(hx)) * w
                    val gy = (hy - kotlin.math.floor(hy)) * h
                    drawCircle(
                        color = (if (i % 2 == 0) Color.White else Color.Black).copy(alpha = 0.28f * fxStrength),
                        radius = dotR, center = Offset(gx, gy)
                    )
                }
            }

            EffectKernel.STROBE_FLASH, EffectKernel.COLOR_PULSE -> {
                val pulse = ((sin(rad * (2.2f + paramA * 1.8f)) + 1f) * 0.5f)
                drawSampleScene(w, h)
                drawRect(primary.copy(alpha = pulse * 0.44f * fxStrength), blendMode = BlendMode.Screen)
                drawCircle(
                    brush = Brush.radialGradient(listOf(Color.White.copy(alpha = pulse * 0.38f * fxStrength), Color.Transparent), center = Offset(cx, cy), radius = w * (0.45f + paramC * 0.35f)),
                    radius = w * (0.45f + paramC * 0.35f), center = Offset(cx, cy), blendMode = BlendMode.Screen
                )
            }

            EffectKernel.SCANLINES -> {
                drawSampleScene(w, h)
                val step = (2.4f + (1f - paramA) * 3.2f).dp.toPx()
                var y = (phase * step * 2f) % step
                while (y < h) {
                    drawLine(Color.Black.copy(alpha = 0.42f * fxStrength), Offset(0f, y), Offset(w, y), strokeWidth = 1.dp.toPx())
                    y += step
                }
                val sweepY = (phase % 1f) * h
                val beamH = (10f + paramC * 16f).dp.toPx()
                drawRect(
                    brush = Brush.verticalGradient(listOf(Color.Transparent, primary.copy(alpha = 0.42f * fxStrength), Color.Transparent), startY = sweepY - beamH * 0.5f, endY = sweepY + beamH * 0.5f),
                    topLeft = Offset(0f, sweepY - beamH * 0.5f), size = Size(w, beamH), blendMode = BlendMode.Screen
                )
            }

            EffectKernel.CRT_CURVATURE -> {
                val zoomScale = 1.04f + paramA * 0.14f * fxStrength
                withTransform({ scale(zoomScale, zoomScale, pivot = Offset(cx, cy)) }) {
                    drawSampleScene(w, h)
                }
                // Curved CRT barrel phosphor lines bowing cleanly outward
                val curveAmt = (3f + paramA * 9f).dp.toPx() * fxStrength
                for (i in 1..7) {
                    val yNorm = i / 8f
                    val y = yNorm * h
                    val bend = (yNorm - 0.5f) * curveAmt
                    val scanPath = Path().apply {
                        moveTo(0f, y - bend * 0.5f)
                        quadraticTo(cx, y + bend, w, y - bend * 0.5f)
                    }
                    drawPath(scanPath, color = primary.copy(alpha = 0.22f * fxStrength), style = Stroke(width = 0.9.dp.toPx()), blendMode = BlendMode.Screen)
                }
                val cornerPx = (10f + paramA * 12f).dp.toPx()
                drawRoundRect(
                    color = Color.Black.copy(alpha = 0.78f * fxStrength),
                    topLeft = Offset(-2.dp.toPx(), -2.dp.toPx()),
                    size = Size(w + 4.dp.toPx(), h + 4.dp.toPx()),
                    cornerRadius = CornerRadius(cornerPx),
                    style = Stroke(width = (6f + paramC * 5f).dp.toPx())
                )
                drawRoundRect(
                    color = primary.copy(alpha = 0.48f * fxStrength),
                    topLeft = Offset(2.5.dp.toPx(), 2.5.dp.toPx()),
                    size = Size(w - 5.dp.toPx(), h - 5.dp.toPx()),
                    cornerRadius = CornerRadius(cornerPx * 0.86f),
                    style = Stroke(width = 1.2.dp.toPx()),
                    blendMode = BlendMode.Screen
                )
            }

            EffectKernel.HOLOGRAM_SCAN -> {
                drawSampleScene(
                    w = w, h = h,
                    skyTop = Color(0xFF041428), skyMid = primary.copy(alpha = 0.38f), sunColor = primary,
                    farRidge = primary.copy(alpha = 0.28f), nearPeak = Color(0xFF041222), lakeTint = secondary.copy(alpha = 0.30f)
                )
                val lineCount = (5 + (paramA * 6f).toInt()).coerceIn(5, 11)
                for (i in 0 until lineCount) {
                    val y = (((i / lineCount.toFloat()) + phase * 0.6f) % 1f) * h
                    drawLine((if (i % 2 == 0) primary else secondary).copy(alpha = 0.36f * fxStrength), Offset(0f, y), Offset(w, y), strokeWidth = 1.dp.toPx(), blendMode = BlendMode.Screen)
                }
                val sweepY = (phase % 1f) * h
                drawLine(Color.White.copy(alpha = 0.88f * fxStrength), Offset(0f, sweepY), Offset(w, sweepY), strokeWidth = (1.5f + paramC * 1.5f).dp.toPx(), blendMode = BlendMode.Screen)
            }

            EffectKernel.GRID_MATRIX -> {
                drawRect(Brush.verticalGradient(listOf(Color(0xFF080E1E), secondary.copy(alpha = 0.28f * fxStrength), Color(0xFF060A14))))
                val horizon = h * 0.46f
                val cols = (3 + (paramA * 4f).toInt()).coerceIn(3, 7)
                for (col in -cols..cols) {
                    drawLine(primary.copy(alpha = 0.48f * fxStrength), Offset(cx + col * w * 0.04f, horizon), Offset(cx + col * w * 0.24f, h), strokeWidth = 0.9.dp.toPx())
                }
                for (row in 0..5) {
                    val t = ((row / 5f + phase * 0.8f) % 1f)
                    val y = horizon + t * t * (h - horizon)
                    drawLine(primary.copy(alpha = (0.24f + t * 0.56f) * fxStrength), Offset(0f, y), Offset(w, y), strokeWidth = (0.7f + t * 0.9f).dp.toPx())
                }
                drawCircle(brush = Brush.radialGradient(listOf(secondary.copy(alpha = 0.65f * fxStrength), Color.Transparent), center = Offset(cx, horizon), radius = h * 0.36f), radius = h * 0.36f, center = Offset(cx, horizon), blendMode = BlendMode.Screen)
            }

            EffectKernel.SKETCH_CONTOUR -> {
                drawSampleScene(w, h, alpha = (1f - fxStrength * 0.88f).coerceAtLeast(0.12f))
                drawRect(Color(0xFFF2EDE2).copy(alpha = 0.92f * fxStrength))
                val farLine = Path().apply {
                    moveTo(0f, h * 0.46f); lineTo(w * 0.18f, h * 0.33f); lineTo(w * 0.38f, h * 0.48f); lineTo(w * 0.56f, h * 0.38f); lineTo(w * 0.78f, h * 0.42f); lineTo(w, h * 0.49f)
                }
                val nearLine = Path().apply {
                    moveTo(0f, h * 0.63f); lineTo(w * 0.14f, h * 0.49f); lineTo(w * 0.32f, h * 0.56f); lineTo(w * 0.58f, h * 0.32f); lineTo(w * 0.84f, h * 0.52f); lineTo(w, h * 0.44f)
                }
                val inkAlpha = (0.45f + fxStrength * 0.55f).coerceIn(0f, 1f)
                val inkW = (1.1f + paramC * 1.1f).dp.toPx()
                drawPath(farLine, color = primary.copy(alpha = 0.45f * inkAlpha), style = Stroke(width = inkW * 0.75f, cap = StrokeCap.Round))
                drawPath(nearLine, color = primary.copy(alpha = inkAlpha), style = Stroke(width = inkW, cap = StrokeCap.Round))
                drawLine(primary.copy(alpha = 0.75f * inkAlpha), Offset(0f, h * 0.63f), Offset(w, h * 0.63f), strokeWidth = inkW * 0.8f)
                val hatchCount = (5 + (paramA * 6f).toInt()).coerceIn(5, 11)
                for (k in 0..hatchCount) {
                    val sx = k * w / hatchCount.toFloat()
                    drawLine(primary.copy(alpha = 0.24f * inkAlpha), Offset(sx, h * 0.64f), Offset(sx - 9.dp.toPx(), h), strokeWidth = 0.9.dp.toPx())
                    if (variantEnabled) {
                        drawLine(secondary.copy(alpha = 0.18f * inkAlpha), Offset(sx - 9.dp.toPx(), h * 0.64f), Offset(sx, h), strokeWidth = 0.8.dp.toPx())
                    }
                }
                drawCircle(primary.copy(alpha = inkAlpha), radius = h * 0.11f, center = Offset(w * 0.72f, h * 0.30f), style = Stroke(width = inkW * 0.85f))
            }

            EffectKernel.NEON_EDGES -> {
                drawSampleScene(w, h, alpha = (1f - fxStrength * 0.90f).coerceAtLeast(0.10f))
                drawRect(Color(0xFF060812).copy(alpha = 0.92f * fxStrength))
                val pulse = 0.82f + 0.18f * sin(rad * 2f)
                val haloScale = (0.7f + paramC * 0.8f) * fxStrength
                val farLine = Path().apply {
                    moveTo(0f, h * 0.46f); lineTo(w * 0.18f, h * 0.33f); lineTo(w * 0.38f, h * 0.48f); lineTo(w * 0.56f, h * 0.38f); lineTo(w * 0.78f, h * 0.42f); lineTo(w, h * 0.49f)
                }
                val nearLine = Path().apply {
                    moveTo(0f, h * 0.63f); lineTo(w * 0.14f, h * 0.49f); lineTo(w * 0.32f, h * 0.56f); lineTo(w * 0.58f, h * 0.32f); lineTo(w * 0.84f, h * 0.52f); lineTo(w, h * 0.44f)
                }
                val sunPt = Offset(w * 0.72f, h * 0.30f)
                val sunR = h * 0.12f
                // Multi-pass glowing neon contour lines
                drawPath(farLine, color = secondary.copy(alpha = 0.42f * pulse * fxStrength), style = Stroke(width = 4.5.dp.toPx() * haloScale, cap = StrokeCap.Round), blendMode = BlendMode.Screen)
                drawPath(farLine, color = Color.White.copy(alpha = 0.72f * pulse * fxStrength), style = Stroke(width = 1.dp.toPx()), blendMode = BlendMode.Screen)
                drawPath(nearLine, color = primary.copy(alpha = 0.38f * pulse * fxStrength), style = Stroke(width = 7.dp.toPx() * haloScale, cap = StrokeCap.Round), blendMode = BlendMode.Screen)
                drawPath(nearLine, color = secondary.copy(alpha = 0.65f * pulse * fxStrength), style = Stroke(width = 3.dp.toPx() * haloScale, cap = StrokeCap.Round), blendMode = BlendMode.Screen)
                drawPath(nearLine, color = Color.White.copy(alpha = 0.94f * pulse * fxStrength), style = Stroke(width = 1.2.dp.toPx()), blendMode = BlendMode.Screen)
                drawLine(primary.copy(alpha = 0.55f * pulse * fxStrength), Offset(0f, h * 0.63f), Offset(w, h * 0.63f), strokeWidth = 2.dp.toPx(), blendMode = BlendMode.Screen)
                drawCircle(primary.copy(alpha = 0.36f * pulse * fxStrength), radius = sunR, center = sunPt, style = Stroke(width = 5.dp.toPx() * haloScale), blendMode = BlendMode.Screen)
                drawCircle(Color.White.copy(alpha = 0.92f * fxStrength), radius = sunR, center = sunPt, style = Stroke(width = 1.1.dp.toPx()), blendMode = BlendMode.Screen)
            }

            EffectKernel.HALFTONE, EffectKernel.COMIC_INK_DOTS -> {
                drawSampleScene(w, h, alpha = if (kernel == EffectKernel.COMIC_INK_DOTS) 0.72f else 0.92f)
                val step = (5.5f + (1f - paramA) * 6f).dp.toPx()
                val maxD = kotlin.math.hypot(cx, cy).coerceAtLeast(1f)
                var row = 0
                var py = step * 0.5f
                while (py < h) {
                    val xOff = if (row % 2 == 1) step * 0.5f else 0f
                    var px = step * 0.5f + xOff
                    while (px < w) {
                        val edge = (kotlin.math.hypot(px - cx, py - cy) / maxD).coerceIn(0f, 1f)
                        val dotR = step * (0.12f + edge * (0.20f + paramC * 0.14f))
                        drawCircle(
                            color = (if (row % 2 == 0) primary else secondary).copy(alpha = (if (kernel == EffectKernel.COMIC_INK_DOTS) 0.66f else 0.46f) * fxStrength),
                            radius = dotR, center = Offset(px, py)
                        )
                        px += step
                    }
                    row++
                    py += step
                }
            }

            EffectKernel.PIXELATE -> {
                // Blend crisp sampled mosaic tiles over scene dynamically scaled by paramA & fxStrength
                drawSampleScene(w, h, alpha = (1f - fxStrength).coerceAtLeast(0f))
                val cell = (4.5f + (1f - paramA) * 10.5f).dp.toPx().coerceAtLeast(3.5f)
                val cols = (w / cell).toInt().coerceAtLeast(1) + 1
                val rows = (h / cell).toInt().coerceAtLeast(1) + 1
                val seamGap = if (variantEnabled) 1.dp.toPx() else 0.25f
                for (r in 0 until rows) {
                    val yFrac = (r + 0.5f) / rows.coerceAtLeast(1)
                    for (c in 0 until cols) {
                        val xFrac = (c + 0.5f) / cols.coerceAtLeast(1)
                        val sunDist = kotlin.math.hypot(xFrac - 0.72f, (yFrac - 0.30f) * (h / w.coerceAtLeast(1f)))
                        val farH = when {
                            xFrac < 0.18f -> 0.46f - (xFrac / 0.18f) * 0.13f
                            xFrac < 0.38f -> 0.33f + ((xFrac - 0.18f) / 0.20f) * 0.15f
                            xFrac < 0.56f -> 0.48f - ((xFrac - 0.38f) / 0.18f) * 0.10f
                            else -> 0.38f + ((xFrac - 0.56f) / 0.44f) * 0.11f
                        }
                        val nearH = when {
                            xFrac < 0.32f -> 0.56f - xFrac * 0.2f
                            xFrac < 0.58f -> 0.56f - ((xFrac - 0.32f) / 0.26f) * 0.24f
                            xFrac < 0.84f -> 0.32f + ((xFrac - 0.58f) / 0.26f) * 0.20f
                            else -> 0.52f - ((xFrac - 0.84f) / 0.16f) * 0.08f
                        }
                        val tileColor = when {
                            sunDist < 0.11f -> Color.White
                            sunDist < 0.20f -> Color(0xFFFFC178)
                            yFrac > 0.63f -> if (kotlin.math.abs(xFrac - 0.72f) < 0.10f && ((r + c) % 2 == 0)) Color(0xFFFFC178).copy(alpha = 0.72f) else Color(0xFF1A3154)
                            yFrac > nearH -> Color(0xFF0F1829)
                            yFrac > farH -> Color(0xFF283E63)
                            else -> Color(0xFF0E1B3E).copy(alpha = 0.92f).let { sky ->
                                Color(
                                    red = (sky.red + yFrac * 0.25f).coerceAtMost(1f),
                                    green = (sky.green + yFrac * 0.30f).coerceAtMost(1f),
                                    blue = (sky.blue + yFrac * 0.35f).coerceAtMost(1f)
                                )
                            }
                        }
                        drawRect(
                            color = tileColor.copy(alpha = fxStrength),
                            topLeft = Offset(c * cell, r * cell),
                            size = Size((cell - seamGap).coerceAtLeast(1f), (cell - seamGap).coerceAtLeast(1f))
                        )
                    }
                }
            }

            EffectKernel.HEX_PIXELATE -> {
                drawSampleScene(w, h, alpha = 0.75f)
                val rHex = (6f + (1f - paramA) * 7f).dp.toPx()
                val dxStep = rHex * 1.65f
                val dyStep = rHex * 1.45f
                val rowCount = (h / dyStep).toInt() + 1
                val colCount = (w / dxStep).toInt() + 1
                for (r in 0..rowCount) {
                    val xOff = if (r % 2 == 1) dxStep * 0.5f else 0f
                    for (c in 0..colCount) {
                        val hx = c * dxStep + xOff
                        val cyCell = r * dyStep
                        val wave = 0.5f + 0.5f * sin(rad + r * 0.7f + c * 0.5f)
                        val p = Path().apply {
                            for (k in 0 until 6) {
                                val a = (PI / 3.0 * k + PI / 6.0).toFloat()
                                val vx = hx + cos(a) * rHex * (0.76f + (1f - paramC) * 0.14f)
                                val vy = cyCell + sin(a) * rHex * (0.76f + (1f - paramC) * 0.14f)
                                if (k == 0) moveTo(vx, vy) else lineTo(vx, vy)
                            }
                            close()
                        }
                        drawPath(
                            p,
                            color = (if ((r + c) % 2 == 0) primary else secondary).copy(alpha = (0.24f + wave * 0.42f) * fxStrength),
                            style = if (variantEnabled) Fill else Stroke(width = 1.dp.toPx()),
                            blendMode = BlendMode.Screen
                        )
                    }
                }
            }

            EffectKernel.ANAMORPHIC_FLARE -> {
                drawSampleScene(w, h)
                val fy = h * (0.34f + sin(rad) * 0.06f)
                val flareH = (12f + paramC * 12f).dp.toPx() * fxStrength
                drawRect(
                    brush = Brush.horizontalGradient(listOf(Color.Transparent, secondary.copy(alpha = 0.32f * fxStrength), primary.copy(alpha = 0.56f * fxStrength), secondary.copy(alpha = 0.32f * fxStrength), Color.Transparent)),
                    topLeft = Offset(0f, fy - flareH * 0.5f), size = Size(w, flareH), blendMode = BlendMode.Screen
                )
                drawRect(
                    brush = Brush.horizontalGradient(listOf(Color.Transparent, primary.copy(alpha = 0.72f * fxStrength), Color.White.copy(alpha = 0.96f * fxStrength), primary.copy(alpha = 0.72f * fxStrength), Color.Transparent)),
                    topLeft = Offset(0f, fy - 2.dp.toPx()), size = Size(w, 4.dp.toPx()), blendMode = BlendMode.Screen
                )
                drawCircle(brush = Brush.radialGradient(listOf(Color.White.copy(alpha = fxStrength), primary.copy(alpha = 0.55f * fxStrength), Color.Transparent), center = Offset(w * 0.72f, fy), radius = h * 0.34f), radius = h * 0.34f, center = Offset(w * 0.72f, fy), blendMode = BlendMode.Screen)
                drawCircle(secondary.copy(alpha = 0.30f * fxStrength), radius = h * 0.11f, center = Offset(w * 0.26f, fy), blendMode = BlendMode.Screen)
            }

            EffectKernel.STARBURST -> {
                drawSampleScene(w, h)
                val sx = w * 0.72f; val sy = h * 0.30f
                val rStar = h * (0.28f + paramC * 0.20f) * fxStrength
                val rayCount = (4 + (paramA * 4f).toInt()).coerceIn(4, 8)
                drawCircle(brush = Brush.radialGradient(listOf(Color.White.copy(alpha = 0.85f * fxStrength), primary.copy(alpha = 0.45f * fxStrength), Color.Transparent), center = Offset(sx, sy), radius = h * 0.34f), radius = h * 0.34f, center = Offset(sx, sy), blendMode = BlendMode.Screen)
                for (i in 0 until rayCount) {
                    val a = (i / rayCount.toFloat()) * 2f * PI.toFloat() + rad * 0.5f
                    drawLine(
                        color = (if (i % 2 == 0) Color.White else primary).copy(alpha = 0.88f * fxStrength),
                        start = Offset(sx - cos(a) * rStar, sy - sin(a) * rStar),
                        end = Offset(sx + cos(a) * rStar, sy + sin(a) * rStar),
                        strokeWidth = 1.6.dp.toPx(), cap = StrokeCap.Round, blendMode = BlendMode.Screen
                    )
                }
            }

            EffectKernel.SPARKLE_GLITTER -> {
                drawSampleScene(w, h)
                val pts = listOf(0.18f to 0.24f, 0.38f to 0.48f, 0.58f to 0.20f, 0.74f to 0.34f, 0.86f to 0.62f, 0.26f to 0.74f, 0.62f to 0.76f)
                val visiblePts = pts.take((3 + (paramA * 4f).toInt()).coerceIn(3, pts.size))
                visiblePts.forEachIndexed { idx, (fx, fy) ->
                    val tw = ((sin(rad * 3f + idx * 1.3f) + 1f) * 0.5f) * fxStrength
                    val sr = h * (0.06f + tw * (0.10f + paramC * 0.08f))
                    val px = fx * w; val py = fy * h
                    val c = if (idx % 2 == 0) primary else secondary
                    drawCircle(brush = Brush.radialGradient(listOf(Color.White.copy(alpha = 0.72f * tw), c.copy(alpha = 0.38f * tw), Color.Transparent), center = Offset(px, py), radius = sr * 1.4f), radius = sr * 1.4f, center = Offset(px, py), blendMode = BlendMode.Screen)
                    drawLine(Color.White.copy(alpha = 0.92f * tw), Offset(px - sr, py), Offset(px + sr, py), strokeWidth = 1.1.dp.toPx(), blendMode = BlendMode.Screen)
                    drawLine(c.copy(alpha = 0.88f * tw), Offset(px, py - sr), Offset(px, py + sr), strokeWidth = 1.1.dp.toPx(), blendMode = BlendMode.Screen)
                }
            }

            EffectKernel.LIGHT_SWEEP -> {
                drawSampleScene(w, h)
                val beamX = (phase * 1.45f - 0.22f) * w
                val beamW = (14f + paramC * 18f).dp.toPx()
                drawLine(brush = Brush.horizontalGradient(listOf(Color.Transparent, primary.copy(alpha = 0.36f * fxStrength), Color.White.copy(alpha = 0.72f * fxStrength), secondary.copy(alpha = 0.28f * fxStrength), Color.Transparent), startX = beamX - w * 0.18f, endX = beamX + w * 0.18f), start = Offset(beamX - w * 0.10f, -6f), end = Offset(beamX + w * 0.10f, h + 6f), strokeWidth = beamW, blendMode = BlendMode.Screen)
            }

            EffectKernel.PRISM_BEAM -> {
                drawSampleScene(w, h)
                val colors = listOf(Color(0xFFFF3366), Color(0xFFFFB833), Color(0xFF00F0FF), Color(0xFF9D4EDD))
                colors.forEachIndexed { idx, col ->
                    val bx = w * (0.28f + idx * 0.12f) + sin(rad + idx) * 6.dp.toPx()
                    drawLine(col.copy(alpha = 0.36f * fxStrength), Offset(bx - w * 0.16f, -4f), Offset(bx + w * 0.16f, h + 4f), strokeWidth = (7f + paramC * 7f).dp.toPx(), blendMode = BlendMode.Screen)
                }
            }

            EffectKernel.SPOTLIGHT_BEAM -> {
                drawSampleScene(w, h, alpha = 0.55f)
                val sway = sin(rad) * w * 0.14f
                val spread = w * (0.22f + paramA * 0.24f)
                val cone = Path().apply {
                    moveTo(cx + sway - 8.dp.toPx(), 0f); lineTo(cx + sway + 8.dp.toPx(), 0f)
                    lineTo(cx + sway + spread, h); lineTo(cx + sway - spread, h); close()
                }
                drawPath(cone, brush = Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.55f * fxStrength), primary.copy(alpha = 0.36f * fxStrength), Color.Transparent)), blendMode = BlendMode.Screen)
            }

            EffectKernel.LIGHT_LEAK -> {
                drawSampleScene(w, h)
                val drift = sin(rad) * w * 0.08f
                val r1 = h * (0.65f + paramA * 0.42f)
                drawCircle(brush = Brush.radialGradient(listOf(Color(0xFFFFF0B8).copy(alpha = 0.65f * fxStrength), primary.copy(alpha = 0.48f * fxStrength), Color.Transparent), center = Offset(w * 0.12f + drift, h * 0.24f), radius = r1), radius = r1, center = Offset(w * 0.12f + drift, h * 0.24f), blendMode = BlendMode.Screen)
                drawCircle(brush = Brush.radialGradient(listOf(secondary.copy(alpha = 0.38f * fxStrength), Color.Transparent), center = Offset(w * 0.88f - drift, h * 0.78f), radius = h * 0.70f), radius = h * 0.70f, center = Offset(w * 0.88f - drift, h * 0.78f), blendMode = BlendMode.Screen)
            }

            EffectKernel.BOKEH_BACKDROP -> {
                drawSampleScene(w, h, alpha = 0.72f)
                val allOrbs = listOf(0.18f to 0.30f, 0.42f to 0.65f, 0.68f to 0.28f, 0.82f to 0.62f, 0.32f to 0.22f, 0.56f to 0.46f, 0.14f to 0.72f, 0.78f to 0.22f)
                val orbs = allOrbs.take((3 + (paramA * 5f).toInt()).coerceIn(3, allOrbs.size))
                orbs.forEachIndexed { idx, (fx, fy) ->
                    val ox = fx * w + sin(rad + idx * 1.4f) * 4.dp.toPx()
                    val oy = fy * h + cos(rad + idx * 1.1f) * 3.dp.toPx()
                    val or = h * (0.09f + (idx % 3) * 0.05f) * (0.75f + fxStrength * 0.45f)
                    val col = if (idx % 2 == 0) primary else secondary
                    drawCircle(col.copy(alpha = 0.30f * fxStrength), radius = or, center = Offset(ox, oy), blendMode = BlendMode.Screen)
                    drawCircle(Color.White.copy(alpha = 0.42f * fxStrength), radius = or, center = Offset(ox, oy), style = Stroke(width = 1.dp.toPx()), blendMode = BlendMode.Screen)
                }
            }

            EffectKernel.AMBIENT_BACKDROP -> {
                drawSampleScene(w, h, alpha = 0.62f)
                val sx = cx + sin(rad) * w * 0.16f
                drawCircle(brush = Brush.radialGradient(listOf(primary.copy(alpha = 0.60f * fxStrength), secondary.copy(alpha = 0.30f * fxStrength), Color.Transparent), center = Offset(sx, cy), radius = w * 0.62f), radius = w * 0.62f, center = Offset(sx, cy), blendMode = BlendMode.Screen)
            }

            EffectKernel.HALATION_RING -> {
                drawSampleScene(w, h)
                val r = h * (0.20f + paramA * 0.20f + 0.03f * sin(rad * 2f))
                drawCircle(color = primary.copy(alpha = 0.34f * fxStrength), radius = r, center = Offset(cx, cy), style = Stroke(width = (6f + paramC * 8f).dp.toPx()), blendMode = BlendMode.Screen)
                drawCircle(color = secondary.copy(alpha = 0.54f * fxStrength), radius = r, center = Offset(cx, cy), style = Stroke(width = 4.dp.toPx()), blendMode = BlendMode.Screen)
                drawCircle(color = Color.White.copy(alpha = 0.80f * fxStrength), radius = r, center = Offset(cx, cy), style = Stroke(width = 1.2.dp.toPx()), blendMode = BlendMode.Screen)
            }

            EffectKernel.FOG_MIST -> {
                drawSampleScene(w, h)
                for (layer in 0..2) {
                    val drift = sin(rad + layer * 1.8f) * w * 0.12f
                    val baseY = h * (0.52f + layer * 0.14f)
                    val path = Path().apply {
                        moveTo(-w * 0.15f + drift, h)
                        lineTo(-w * 0.15f + drift, baseY)
                        cubicTo(w * 0.25f + drift, baseY - 12.dp.toPx(), w * 0.65f + drift, baseY + 10.dp.toPx(), w * 1.15f + drift, baseY - 4.dp.toPx())
                        lineTo(w * 1.15f + drift, h); close()
                    }
                    drawPath(path, brush = Brush.verticalGradient(listOf(primary.copy(alpha = (0.24f + layer * 0.12f) * fxStrength), Color.White.copy(alpha = 0.30f * fxStrength)), startY = baseY - 10.dp.toPx(), endY = h))
                }
            }

            EffectKernel.LENS_DISTORTION -> {
                // Real optical barrel bulge vs pincushion pinch preview + spherical refraction lattice & chromatic rim
                val lensSign = if (variantEnabled) -1f else 1f
                val lensAmt = (0.14f + paramA * 0.24f) * fxStrength
                val zoom = if (variantEnabled) 1f - lensAmt * 0.25f else 1f + lensAmt * 0.65f
                withTransform({ scale(zoom, zoom, pivot = Offset(cx, cy)) }) {
                    drawSampleScene(w, h)
                }
                // Curved spherized/pincushion longitude & latitude optical reference arcs
                val bow = lensSign * (5f + paramA * 12f).dp.toPx() * fxStrength
                for (k in listOf(-0.28f, 0.28f)) {
                    val yBase = cy + k * h
                    val hArc = Path().apply {
                        moveTo(0f, yBase - bow * 0.5f * k)
                        quadraticTo(cx, yBase + bow * k * 1.4f, w, yBase - bow * 0.5f * k)
                    }
                    drawPath(hArc, color = primary.copy(alpha = 0.24f * fxStrength), style = Stroke(width = 1.dp.toPx()), blendMode = BlendMode.Screen)
                    val xBase = cx + k * w
                    val vArc = Path().apply {
                        moveTo(xBase - bow * 0.5f * k, 0f)
                        quadraticTo(xBase + bow * k * 1.4f, cy, xBase - bow * 0.5f * k, h)
                    }
                    drawPath(vArc, color = secondary.copy(alpha = 0.24f * fxStrength), style = Stroke(width = 1.dp.toPx()), blendMode = BlendMode.Screen)
                }
                val maxR = maxOf(w, h) * 0.68f
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(Color.Transparent, Color.Transparent, Color.Black.copy(alpha = (0.36f + paramC * 0.30f) * fxStrength)),
                        center = Offset(cx, cy), radius = maxR
                    )
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colorStops = arrayOf(0.60f to Color.Transparent, 0.84f to primary.copy(alpha = 0.22f * fxStrength), 0.95f to secondary.copy(alpha = 0.24f * fxStrength), 1f to Color.Transparent),
                        center = Offset(cx, cy), radius = maxR
                    ),
                    radius = maxR, center = Offset(cx, cy), blendMode = BlendMode.Screen
                )
            }

            EffectKernel.VIGNETTE, EffectKernel.CINEMA_BARS, EffectKernel.SHADOW_DROP, EffectKernel.EDGE_FEATHER -> {
                drawSampleScene(w, h)
                when (kernel) {
                    EffectKernel.CINEMA_BARS -> {
                        val barFrac = (0.09f + paramA * 0.14f) * fxStrength.coerceAtLeast(0.4f)
                        drawRect(Color.Black, topLeft = Offset.Zero, size = Size(w, h * barFrac))
                        drawRect(Color.Black, topLeft = Offset(0f, h * (1f - barFrac)), size = Size(w, h * barFrac))
                    }
                    EffectKernel.SHADOW_DROP -> {
                        drawRoundRect(Color.Black.copy(alpha = 0.55f * fxStrength), topLeft = Offset(10.dp.toPx(), 10.dp.toPx()), size = Size(w - 18.dp.toPx(), h - 18.dp.toPx()), cornerRadius = CornerRadius(6.dp.toPx()))
                        drawRoundRect(primary.copy(alpha = 0.65f * fxStrength), topLeft = Offset(6.dp.toPx(), 6.dp.toPx()), size = Size(w - 14.dp.toPx(), h - 14.dp.toPx()), cornerRadius = CornerRadius(6.dp.toPx()), style = Stroke(width = 1.6.dp.toPx()))
                    }
                    else -> {
                        val vigAlpha = (0.45f + fxStrength * 0.45f).coerceIn(0f, 0.95f)
                        val vigR = w * (0.72f - paramA * 0.24f)
                        drawRect(
                            brush = Brush.radialGradient(
                                colors = listOf(Color.Transparent, Color.Black.copy(alpha = vigAlpha)),
                                center = Offset(cx, cy), radius = vigR
                            )
                        )
                    }
                }
            }

            EffectKernel.PARTICLE_SPARK -> {
                drawSampleScene(w, h, alpha = 0.82f)
                val count = (10 + (paramA * 10f).toInt()).coerceIn(10, 20)
                for (i in 0 until count) {
                    val px = (((i * 0.29f) + sin(rad + i) * 0.04f) % 1f) * w
                    val py = (1f - ((i * 0.19f + phase * (0.5f + (i % 3) * 0.2f)) % 1f)) * h
                    val col = if (i % 2 == 0) primary else Color(0xFFFFE596)
                    drawCircle(col.copy(alpha = 0.36f * fxStrength), radius = (3f + paramC * 2.5f).dp.toPx(), center = Offset(px, py), blendMode = BlendMode.Screen)
                    drawCircle(Color.White.copy(alpha = 0.92f * fxStrength), radius = 1.3.dp.toPx(), center = Offset(px, py))
                }
            }

            EffectKernel.CONFETTI_FALL -> {
                drawSampleScene(w, h, alpha = 0.82f)
                val colors = listOf(Color(0xFFFF4D6D), Color(0xFF00E5FF), Color(0xFFFFD166), Color(0xFF10E878), primary)
                val count = (10 + (paramA * 10f).toInt()).coerceIn(10, 20)
                for (i in 0 until count) {
                    val px = (((i * 0.31f) + sin(rad * 2f + i) * 0.04f) % 1f) * w
                    val py = (((i * 0.23f) + phase * 0.8f) % 1f) * h
                    withTransform({ rotate(degrees = (phase * 360f + i * 39f) % 360f, pivot = Offset(px, py)) }) {
                        drawRect(colors[i % colors.size].copy(alpha = fxStrength), topLeft = Offset(px - 2.5.dp.toPx(), py - 1.5.dp.toPx()), size = Size(5.dp.toPx(), 3.dp.toPx()))
                    }
                }
            }

            EffectKernel.RAINDROPS -> {
                drawSampleScene(w, h, alpha = 0.78f)
                val count = (10 + (paramA * 12f).toInt()).coerceIn(10, 22)
                for (i in 0 until count) {
                    val px = (((i * 0.37f) + phase * 0.25f) % 1f) * w
                    val py = (((i * 0.21f) + phase * 1.15f) % 1f) * h
                    val len = (6f + paramC * 8f + (i % 3) * 3f).dp.toPx()
                    drawLine(Color.White.copy(alpha = (0.42f + (i % 2) * 0.28f) * fxStrength), Offset(px, py), Offset(px - 3.dp.toPx(), py + len), strokeWidth = (0.9f + (i % 2) * 0.5f).dp.toPx(), cap = StrokeCap.Round)
                }
            }

            EffectKernel.STARFIELD_WARP -> {
                drawRect(Color(0xFF050814))
                val maxR = kotlin.math.hypot(cx, cy)
                val count = (14 + (paramA * 16f).toInt()).coerceIn(14, 30)
                val streak = 0.09f + paramC * 0.14f
                for (i in 0 until count) {
                    val a = i * 2.39996f
                    val p = ((phase * (0.65f + (i % 4) * 0.18f) + i * 0.11f) % 1f)
                    val r0 = p * maxR
                    val r1 = (p + streak) * maxR
                    val col = if (i % 3 == 0) primary else if (i % 3 == 1) secondary else Color.White
                    drawLine(col.copy(alpha = p * fxStrength), Offset(cx + cos(a) * r0, cy + sin(a) * r0), Offset(cx + cos(a) * r1, cy + sin(a) * r1), strokeWidth = (0.8f + p * 1.6f).dp.toPx(), cap = StrokeCap.Round, blendMode = BlendMode.Screen)
                }
            }

            EffectKernel.SPEED_LINES -> {
                drawSampleScene(w, h)
                val outerR = kotlin.math.hypot(cx, cy) * 1.1f
                val lineCount = (12 + (paramA * 12f).toInt()).coerceIn(10, 24)
                val baseInnerFrac = (0.42f - paramB * 0.22f).coerceIn(0.16f, 0.44f)
                for (i in 0 until lineCount) {
                    val a = (i / lineCount.toFloat()) * 2f * PI.toFloat() + sin(rad * 4f + i) * 0.04f
                    val innerR = minOf(w, h) * (baseInnerFrac + 0.08f * cos(rad * 6f + i * 2f))
                    drawLine((if (i % 2 == 0) Color.White else primary).copy(alpha = 0.72f * fxStrength), Offset(cx + cos(a) * innerR, cy + sin(a) * innerR), Offset(cx + cos(a) * outerR, cy + sin(a) * outerR), strokeWidth = (1.0f + (i % 2) * 0.9f).dp.toPx(), cap = StrokeCap.Round, blendMode = BlendMode.Screen)
                }
            }

            EffectKernel.MIRROR_SPLIT -> {
                val quad = paramA > 0.72f
                val vertical = variantEnabled
                if (quad) {
                    clipRect(right = cx, bottom = cy) { drawSampleScene(w, h) }
                    clipRect(left = cx, bottom = cy) {
                        withTransform({ scale(-1f, 1f, pivot = Offset(cx, cy)) }) { drawSampleScene(w, h) }
                    }
                    clipRect(right = cx, top = cy) {
                        withTransform({ scale(1f, -1f, pivot = Offset(cx, cy)) }) { drawSampleScene(w, h) }
                    }
                    clipRect(left = cx, top = cy) {
                        withTransform({ scale(-1f, -1f, pivot = Offset(cx, cy)) }) { drawSampleScene(w, h) }
                    }
                    drawLine(primary.copy(alpha = 0.75f * fxStrength), Offset(cx, 0f), Offset(cx, h), strokeWidth = 1.1.dp.toPx(), blendMode = BlendMode.Screen)
                    drawLine(primary.copy(alpha = 0.75f * fxStrength), Offset(0f, cy), Offset(w, cy), strokeWidth = 1.1.dp.toPx(), blendMode = BlendMode.Screen)
                } else if (vertical) {
                    clipRect(bottom = cy) { drawSampleScene(w, h) }
                    clipRect(top = cy) {
                        withTransform({ scale(1f, -1f, pivot = Offset(cx, cy)) }) { drawSampleScene(w, h) }
                    }
                    drawLine(Color.White.copy(alpha = 0.65f * fxStrength), Offset(0f, cy), Offset(w, cy), strokeWidth = 1.1.dp.toPx(), blendMode = BlendMode.Screen)
                } else {
                    clipRect(right = cx) { drawSampleScene(w, h) }
                    clipRect(left = cx) {
                        withTransform({ scale(-1f, 1f, pivot = Offset(cx, cy)) }) { drawSampleScene(w, h) }
                    }
                    drawLine(Color.White.copy(alpha = 0.65f * fxStrength), Offset(cx, 0f), Offset(cx, h), strokeWidth = 1.1.dp.toPx(), blendMode = BlendMode.Screen)
                }
            }

            EffectKernel.KALEIDOSCOPE -> {
                drawRect(Color(0xFF060A16))
                val folds = (4 + (paramA * 6f).toInt()).coerceIn(4, 10)
                val wedgeDeg = 360f / folds
                val rotOffset = phase * 60f
                for (s in 0 until folds) {
                    withTransform({
                        rotate(degrees = s * wedgeDeg + rotOffset, pivot = Offset(cx, cy))
                        scale(if (s % 2 == 0) 0.76f else -0.76f, 0.76f, pivot = Offset(cx, cy))
                    }) {
                        drawSampleScene(w, h, alpha = (2.1f / folds).coerceIn(0.24f, 0.50f))
                    }
                    val a = Math.toRadians((s * wedgeDeg + rotOffset).toDouble()).toFloat()
                    drawLine(primary.copy(alpha = 0.45f * fxStrength), Offset(cx, cy), Offset(cx + cos(a) * w, cy + sin(a) * w), strokeWidth = 0.8.dp.toPx(), blendMode = BlendMode.Screen)
                }
            }

            EffectKernel.PLASMA_WAVE -> {
                drawRect(Color(0xFF090C1C))
                val blobR = h * (0.55f + paramC * 0.34f)
                for (i in 0..4) {
                    val ox = cx + sin(rad + i * 1.3f) * w * (0.24f + paramA * 0.14f)
                    val oy = cy + cos(rad * 1.2f + i * 1.1f) * h * (0.20f + paramA * 0.12f)
                    val col = if (i % 2 == 0) primary else secondary
                    drawCircle(brush = Brush.radialGradient(listOf(col.copy(alpha = 0.72f * fxStrength), Color.Transparent), center = Offset(ox, oy), radius = blobR), radius = blobR, center = Offset(ox, oy), blendMode = BlendMode.Screen)
                }
            }

            EffectKernel.AURORA_RIBBONS -> {
                drawRect(Brush.verticalGradient(listOf(Color(0xFF050A1B), Color(0xFF0B1932))))
                val ribW = (11f + paramC * 12f).dp.toPx()
                for (i in 0..2) {
                    val yBase = h * (0.28f + i * 0.19f)
                    val path = Path().apply {
                        moveTo(0f, yBase)
                        cubicTo(w * 0.30f, yBase + sin(rad + i * 1.4f) * 18.dp.toPx(), w * 0.70f, yBase - cos(rad + i * 1.1f) * 18.dp.toPx(), w, yBase)
                    }
                    val col = if (i % 2 == 0) primary else secondary
                    drawPath(path, brush = Brush.horizontalGradient(listOf(Color.Transparent, col.copy(alpha = 0.78f * fxStrength), secondary.copy(alpha = 0.65f * fxStrength), Color.Transparent)), style = Stroke(width = ribW, cap = StrokeCap.Round), blendMode = BlendMode.Screen)
                }
            }

            EffectKernel.TUNNEL_RINGS -> {
                drawRect(Color(0xFF060918))
                val maxR = kotlin.math.hypot(cx, cy) * 1.15f
                val count = (5 + (paramA * 5f).toInt()).coerceIn(5, 10)
                for (i in 0 until count) {
                    val t = ((i / count.toFloat() + phase * 0.9f) % 1f)
                    val r = (t * t * maxR).coerceAtLeast(2f)
                    drawCircle(color = (if (i % 2 == 0) primary else secondary).copy(alpha = (1f - t * 0.45f) * 0.88f * fxStrength), radius = r, center = Offset(cx, cy), style = Stroke(width = (0.9f + t * (1.8f + paramC * 2.2f)).dp.toPx()), blendMode = BlendMode.Screen)
                }
            }

            EffectKernel.LIQUID_MESH -> {
                drawRect(Color(0xFF0A0D1E))
                val blobR = h * (0.44f + paramC * 0.28f)
                for (i in 0..3) {
                    val a = rad + i * (PI.toFloat() / 2f)
                    val bx = cx + cos(a) * w * (0.18f + paramA * 0.12f)
                    val by = cy + sin(a * 1.3f) * h * (0.16f + paramA * 0.12f)
                    val col = if (i % 2 == 0) primary else secondary
                    drawCircle(brush = Brush.radialGradient(listOf(Color.White.copy(alpha = 0.35f * fxStrength), col.copy(alpha = 0.72f * fxStrength), Color.Transparent), center = Offset(bx, by), radius = blobR), radius = blobR, center = Offset(bx, by), blendMode = BlendMode.Screen)
                }
            }

            EffectKernel.RADIAL_CHECKER -> {
                drawRect(Color(0xFF090D1B))
                val cSize = (7f + (1f - paramA) * 9f).dp.toPx()
                val shift = (phase * cSize * 2f)
                val rows = (h / cSize).toInt() + 2
                val cols = (w / cSize).toInt() + 2
                for (r in -1..rows) {
                    for (c in -1..cols) {
                        if ((r + c) % 2 == 0) {
                            drawRect(primary.copy(alpha = 0.50f * fxStrength), topLeft = Offset(c * cSize + shift - cSize, r * cSize), size = Size(cSize, cSize))
                        }
                    }
                }
            }

            EffectKernel.AUDIO_SPECTRUM -> {
                drawSampleScene(w, h, alpha = 0.52f)
                val bars = (8 + (paramA * 8f).toInt()).coerceIn(8, 16)
                val step = w * 0.82f / bars
                val startX = w * 0.09f
                for (i in 0 until bars) {
                    val lvl = 0.25f + 0.75f * kotlin.math.abs(sin(rad * 3f + i * 0.65f))
                    val bh = lvl * h * (0.36f + paramC * 0.32f) * fxStrength
                    val bx = startX + i * step
                    drawRoundRect(
                        brush = Brush.verticalGradient(listOf(Color.White, primary, secondary), startY = h * 0.84f - bh, endY = h * 0.84f),
                        topLeft = Offset(bx + 1.dp.toPx(), h * 0.84f - bh),
                        size = Size((step - 2.dp.toPx()).coerceAtLeast(2f), bh),
                        cornerRadius = CornerRadius(2.dp.toPx())
                    )
                }
            }

            EffectKernel.VIEWFINDER_HUD -> {
                drawSampleScene(w, h)
                val pad = 7.dp.toPx(); val arm = (7f + paramA * 8f).dp.toPx()
                val hudC = primary.copy(alpha = (0.45f + 0.55f * fxStrength).coerceIn(0f, 1f))
                val sw = (1.1f + paramC * 1.1f).dp.toPx()
                drawLine(hudC, Offset(pad, pad), Offset(pad + arm, pad), sw)
                drawLine(hudC, Offset(pad, pad), Offset(pad, pad + arm), sw)
                drawLine(hudC, Offset(w - pad, pad), Offset(w - pad - arm, pad), sw)
                drawLine(hudC, Offset(w - pad, pad), Offset(w - pad, pad + arm), sw)
                drawLine(hudC, Offset(pad, h - pad), Offset(pad + arm, h - pad), sw)
                drawLine(hudC, Offset(pad, h - pad), Offset(pad, h - pad - arm), sw)
                drawLine(hudC, Offset(w - pad, h - pad), Offset(w - pad - arm, h - pad), sw)
                drawLine(hudC, Offset(w - pad, h - pad), Offset(w - pad, h - pad - arm), sw)
                if (sin(rad * 3f) > -0.2f) {
                    drawCircle(Color(0xFFFF3B5C), radius = 3.dp.toPx(), center = Offset(w - pad - 6.dp.toPx(), pad + 6.dp.toPx()))
                }
            }

            EffectKernel.TARGET_RETICLE -> {
                drawSampleScene(w, h, alpha = 0.78f)
                val r = h * (0.22f + paramA * 0.18f)
                for (q in 0..3) {
                    drawArc(primary.copy(alpha = fxStrength), startAngle = phase * 180f + q * 90f + 12f, sweepAngle = 54f, useCenter = false, topLeft = Offset(cx - r, cy - r), size = Size(r * 2f, r * 2f), style = Stroke(width = (1.2f + paramC * 1.1f).dp.toPx()))
                }
                drawCircle(secondary.copy(alpha = fxStrength), radius = 2.dp.toPx(), center = Offset(cx, cy))
            }

            EffectKernel.DEPTH_3D_EXTRUDE -> {
                drawRect(Color(0xFF070B18))
                val cardW = w * 0.56f; val cardH = h * 0.64f
                val bx = cx - cardW * 0.5f; val by = cy - cardH * 0.5f
                val ox = sin(rad * 0.9f) * w * (0.04f + paramA * 0.08f) * fxStrength
                val oy = cos(rad * 0.9f) * h * (0.04f + paramA * 0.07f) * fxStrength
                // Cast shadow
                drawRoundRect(Color.Black.copy(alpha = 0.5f * fxStrength), topLeft = Offset(bx + ox * 1.4f, by + oy * 1.4f + 4.dp.toPx()), size = Size(cardW, cardH), cornerRadius = CornerRadius(5.dp.toPx()))
                // Multi-slice 3D stack
                for (layer in 7 downTo 1) {
                    val f = layer / 7f
                    val lx = bx + ox * f * 0.9f; val ly = by + oy * f * 0.9f
                    drawRoundRect(
                        color = secondary.copy(alpha = (0.22f + (1f - f) * 0.36f) * fxStrength),
                        topLeft = Offset(lx, ly), size = Size(cardW, cardH), cornerRadius = CornerRadius(4.dp.toPx())
                    )
                }
                // Front face miniature scene
                clipRect(left = bx, top = by, right = bx + cardW, bottom = by + cardH) {
                    withTransform({ translate(bx, by); scale(cardW / w, cardH / h, pivot = Offset.Zero) }) {
                        drawSampleScene(w, h)
                    }
                }
                drawRoundRect(primary.copy(alpha = 0.9f), topLeft = Offset(bx, by), size = Size(cardW, cardH), cornerRadius = CornerRadius(4.dp.toPx()), style = Stroke(width = 1.6.dp.toPx()))
            }

            EffectKernel.COPY_BACKGROUND -> {
                drawRect(Color(0xFF070B18))
                val cardW = w * 0.40f; val cardH = h * 0.64f
                val drift = sin(rad * 0.9f) * w * 0.05f
                val spread = (0.18f + paramA * 0.16f) * w
                val pairCount = (1 + (paramC * 2f).toInt()).coerceIn(1, 3)
                for (pIdx in pairCount downTo 1) {
                    val frac = pIdx.toFloat()
                    val pairOffsets = listOf(-(spread * frac * 0.58f + drift), (spread * frac * 0.58f + drift))
                    val cAlpha = ((0.52f / frac) * fxStrength).coerceIn(0.16f, 0.72f)
                    pairOffsets.forEachIndexed { sideIdx, ox ->
                        val lx = cx + ox - cardW * 0.44f
                        val ly = cy - cardH * 0.44f
                        val cw = cardW * 0.88f; val ch = cardH * 0.88f
                        clipRect(left = lx, top = ly, right = lx + cw, bottom = ly + ch) {
                            withTransform({
                                if (variantEnabled) {
                                    translate(lx + cw, ly + ch)
                                    scale(-cw / w, -ch / h, pivot = Offset.Zero)
                                } else {
                                    translate(lx + cw, ly)
                                    scale(-cw / w, ch / h, pivot = Offset.Zero)
                                }
                            }) {
                                drawSampleScene(w, h, alpha = cAlpha)
                            }
                        }
                        drawRoundRect((if (sideIdx == 0) primary else secondary).copy(alpha = 0.70f * fxStrength), topLeft = Offset(lx, ly), size = Size(cw, ch), cornerRadius = CornerRadius(4.dp.toPx()), style = Stroke(width = 1.1.dp.toPx()))
                    }
                }
                val hx = cx - cardW * 0.5f; val hy = cy - cardH * 0.5f
                clipRect(left = hx, top = hy, right = hx + cardW, bottom = hy + cardH) {
                    withTransform({ translate(hx, hy); scale(cardW / w, cardH / h, pivot = Offset.Zero) }) {
                        drawSampleScene(w, h)
                    }
                }
                drawRoundRect(Color.White.copy(alpha = 0.92f), topLeft = Offset(hx, hy), size = Size(cardW, cardH), cornerRadius = CornerRadius(4.dp.toPx()), style = Stroke(width = 1.6.dp.toPx()))
            }
        }
    }
}

private fun DrawScope.drawSampleScene(
    w: Float,
    h: Float,
    skyTop: Color = Color(0xFF0E1B3E),
    skyMid: Color = Color(0xFF4B5C8A),
    sunColor: Color = Color(0xFFFFC178),
    farRidge: Color = Color(0xFF283E63),
    nearPeak: Color = Color(0xFF0F1829),
    lakeTint: Color = Color(0xFF1A3154),
    alpha: Float = 1f
) {
    val horizonY = h * 0.63f
    val sunCenter = Offset(w * 0.72f, h * 0.30f)

    // Multi-stop twilight sky gradient
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(
                skyTop.copy(alpha = alpha),
                skyMid.copy(alpha = alpha),
                sunColor.copy(alpha = 0.42f * alpha)
            ),
            startY = 0f,
            endY = horizonY
        ),
        topLeft = Offset.Zero,
        size = Size(w, horizonY)
    )

    // Subtle twilight stars
    if (alpha > 0.4f) {
        val starCoords = listOf(0.12f to 0.14f, 0.28f to 0.22f, 0.46f to 0.10f, 0.60f to 0.18f, 0.88f to 0.15f)
        starCoords.forEach { (sx, sy) ->
            drawCircle(Color.White.copy(alpha = 0.48f * alpha), radius = 0.8.dp.toPx(), center = Offset(w * sx, h * sy))
        }
    }

    // Soft atmospheric sun corona & bright core
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.90f * alpha),
                sunColor.copy(alpha = 0.65f * alpha),
                sunColor.copy(alpha = 0.18f * alpha),
                Color.Transparent
            ),
            center = sunCenter,
            radius = h * 0.38f
        ),
        radius = h * 0.38f,
        center = sunCenter
    )
    drawCircle(
        color = Color.White.copy(alpha = 0.92f * alpha),
        radius = h * 0.10f,
        center = sunCenter
    )

    // Far hazy mountain ridge
    val farPath = Path().apply {
        moveTo(0f, horizonY)
        lineTo(0f, h * 0.46f)
        lineTo(w * 0.18f, h * 0.33f)
        lineTo(w * 0.38f, h * 0.48f)
        lineTo(w * 0.56f, h * 0.38f)
        lineTo(w * 0.78f, h * 0.42f)
        lineTo(w, h * 0.49f)
        lineTo(w, horizonY)
        close()
    }
    drawPath(farPath, color = farRidge.copy(alpha = 0.82f * alpha))

    // Hero mountain peak with sunlit rim & shadowed slope
    val nearPath = Path().apply {
        moveTo(0f, horizonY)
        lineTo(w * 0.14f, h * 0.49f)
        lineTo(w * 0.32f, h * 0.56f)
        lineTo(w * 0.58f, h * 0.32f)
        lineTo(w * 0.84f, h * 0.52f)
        lineTo(w, h * 0.44f)
        lineTo(w, horizonY)
        close()
    }
    drawPath(nearPath, color = nearPeak.copy(alpha = alpha))

    val sunlitFacet = Path().apply {
        moveTo(w * 0.58f, h * 0.32f)
        lineTo(w * 0.84f, h * 0.52f)
        lineTo(w * 0.62f, horizonY)
        close()
    }
    drawPath(sunlitFacet, color = sunColor.copy(alpha = 0.24f * alpha))

    // Mirror reflection lake
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(lakeTint.copy(alpha = alpha), nearPeak.copy(alpha = alpha)),
            startY = horizonY,
            endY = h
        ),
        topLeft = Offset(0f, horizonY),
        size = Size(w, h - horizonY)
    )

    // Shimmering sun reflection ripples on the lake
    for (r in 0..3) {
        val ry = horizonY + h * (0.06f + r * 0.08f)
        val halfW = w * (0.14f - r * 0.025f)
        drawLine(
            color = sunColor.copy(alpha = (0.58f - r * 0.10f) * alpha),
            start = Offset(w * 0.72f - halfW, ry),
            end = Offset(w * 0.72f + halfW, ry),
            strokeWidth = (1.6f - r * 0.25f).dp.toPx(),
            cap = StrokeCap.Round
        )
    }
}


