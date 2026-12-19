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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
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
                        .padding(vertical = 8.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        Surface(
                            color = if (favoritesOnly && !showAppliedOnly) palette.accentTertiary.copy(alpha = 0.22f) else palette.surfaceVariant,
                            shape = uiConfig.chipShape,
                            border = BorderStroke(strokeWidth, if (favoritesOnly && !showAppliedOnly) palette.accentTertiary else palette.border),
                            modifier = Modifier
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
                                    contentDescription = null,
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
                                    contentDescription = null,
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
                    Surface(
                        color = categoryColor.copy(alpha = 0.18f),
                        shape = uiConfig.chipShape
                    ) {
                        Text(
                            text = preset.category.uppercase(),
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

            // CapCut-style live miniature scene preview transformed & graded per effect kernel
            EffectLivePreviewCanvas(
                preset = preset,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp)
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

    Canvas(modifier = modifier.background(Color(0xFF0A0E17))) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val cy = h / 2f
        val rad = (phase * 2f * PI).toFloat()

        when (kernel) {
            EffectKernel.CAMERA_SHAKE -> {
                val ampX = w * 0.045f
                val ampY = h * 0.055f
                val dx = (sin(rad * 3f) * 0.65f + cos(rad * 7f) * 0.35f) * ampX
                val dy = (cos(rad * 4f) * 0.65f + sin(rad * 5f) * 0.35f) * ampY
                val tilt = sin(rad * 3f) * 3.5f
                withTransform({
                    translate(left = dx, top = dy)
                    rotate(degrees = tilt, pivot = Offset(cx, cy))
                    scale(1.16f, 1.16f, pivot = Offset(cx, cy))
                }) {
                    drawSampleScene(w, h)
                }
            }

            EffectKernel.ZOOM_PULSE -> {
                val pulse = ((sin(rad * 2f) + 1f) * 0.5f)
                val zScale = 1.0f + pulse * 0.24f
                withTransform({
                    scale(zScale, zScale, pivot = Offset(cx, cy))
                }) {
                    drawSampleScene(w, h)
                }
                drawCircle(
                    color = primary.copy(alpha = (1f - pulse) * 0.35f),
                    radius = h * (0.25f + pulse * 0.5f),
                    center = Offset(cx, cy),
                    style = Stroke(width = 1.6.dp.toPx())
                )
            }

            EffectKernel.VORTEX_SWIRL -> {
                val twist = sin(rad) * 14f
                withTransform({
                    rotate(degrees = twist, pivot = Offset(cx, cy))
                    scale(1.22f, 1.22f, pivot = Offset(cx, cy))
                }) {
                    drawSampleScene(w, h)
                }
                for (ring in 1..2) {
                    drawCircle(
                        color = primary.copy(alpha = 0.32f),
                        radius = h * ring * 0.24f,
                        center = Offset(cx, cy),
                        style = Stroke(width = 1.3.dp.toPx())
                    )
                }
            }

            EffectKernel.WAVE_WARP, EffectKernel.WATER_RIPPLE -> {
                val stretch = sin(rad * 2f) * 0.06f
                withTransform({
                    scale(1.06f + stretch, 1.06f - stretch, pivot = Offset(cx, cy))
                }) {
                    drawSampleScene(w, h)
                }
                val ringT = (phase * 1.1f) % 1f
                drawCircle(
                    color = primary.copy(alpha = (1f - ringT) * 0.55f),
                    radius = ringT * h * 0.72f,
                    center = Offset(cx, cy * 1.2f),
                    style = Stroke(width = 1.5.dp.toPx())
                )
            }

            EffectKernel.GAUSSIAN_BLUR, EffectKernel.FROSTED_GLASS, EffectKernel.TILT_SHIFT -> {
                val r = 2.6.dp.toPx()
                val blurOffsets = listOf(
                    Offset(-r, 0f), Offset(r, 0f), Offset(0f, -r), Offset(0f, r)
                )
                blurOffsets.forEach { off ->
                    withTransform({ translate(left = off.x, top = off.y) }) {
                        drawSampleScene(w, h, alpha = 0.28f)
                    }
                }
                if (kernel == EffectKernel.TILT_SHIFT) {
                    clipRect(top = h * 0.28f, bottom = h * 0.72f) {
                        drawSampleScene(w, h, alpha = 0.92f)
                    }
                } else if (kernel == EffectKernel.FROSTED_GLASS) {
                    drawRect(Color.White.copy(alpha = 0.14f))
                }
            }

            EffectKernel.GLOW, EffectKernel.ORTON_DIFFUSION -> {
                drawSampleScene(w, h)
                val pulse = 0.75f + 0.25f * sin(rad)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.42f * pulse),
                            primary.copy(alpha = 0.34f * pulse),
                            Color.Transparent
                        ),
                        center = Offset(w * 0.72f, h * 0.32f),
                        radius = h * 0.75f
                    ),
                    radius = h * 0.75f,
                    center = Offset(w * 0.72f, h * 0.32f),
                    blendMode = BlendMode.Screen
                )
            }

            EffectKernel.MOTION_BLUR -> {
                val smear = 3.5.dp.toPx() * (0.6f + 0.4f * kotlin.math.abs(sin(rad)))
                for (tap in -2..2) {
                    withTransform({ translate(left = tap * smear, top = 0f) }) {
                        drawSampleScene(w, h, alpha = if (tap == 0) 0.55f else 0.22f)
                    }
                }
            }

            EffectKernel.RADIAL_BLUR -> {
                drawSampleScene(w, h, alpha = 0.75f)
                for (step in 1..2) {
                    val s = 1f + step * 0.08f
                    withTransform({ scale(s, s, pivot = Offset(cx, cy)) }) {
                        drawSampleScene(w, h, alpha = 0.22f)
                    }
                }
            }

            EffectKernel.CHROMATIC_ABERRATION, EffectKernel.PRISM_SHIFT -> {
                val shift = (2.5f + kotlin.math.abs(sin(rad)) * 3.5f).dp.toPx()
                drawSampleScene(w, h, alpha = 0.85f)
                withTransform({ translate(left = -shift, top = 0f) }) {
                    drawSampleScene(
                        w = w,
                        h = h,
                        skyTop = Color(0xFF4A071A),
                        skyMid = Color(0xFF8C1432),
                        sunColor = Color(0xFFFF3366),
                        farRidge = Color(0xFF5A0A22),
                        nearPeak = Color(0xFF28040E),
                        lakeTint = Color(0xFF420A1A),
                        alpha = 0.42f
                    )
                }
                withTransform({ translate(left = shift, top = 0f) }) {
                    drawSampleScene(
                        w = w,
                        h = h,
                        skyTop = Color(0xFF043A4A),
                        skyMid = Color(0xFF0E7C94),
                        sunColor = Color(0xFF00F0FF),
                        farRidge = Color(0xFF084B5A),
                        nearPeak = Color(0xFF031F28),
                        lakeTint = Color(0xFF063240),
                        alpha = 0.42f
                    )
                }
            }

            EffectKernel.GLITCH_BLOCK, EffectKernel.VHS_TRACKING, EffectKernel.VHS_CHROMA_SHIFT -> {
                drawSampleScene(w, h)
                val sliceTop = ((phase * 1.3f) % 0.72f) * h
                val sliceH = h * 0.16f
                val sliceShift = sin(rad * 5f) * w * 0.09f
                clipRect(top = sliceTop, bottom = sliceTop + sliceH) {
                    withTransform({ translate(left = sliceShift, top = 0f) }) {
                        drawSampleScene(w, h, sunColor = primary, nearPeak = secondary)
                    }
                }
                drawRect(
                    color = primary.copy(alpha = 0.25f),
                    topLeft = Offset(0f, sliceTop),
                    size = Size(w, 2.dp.toPx())
                )
            }

            EffectKernel.NIGHT_VISION -> {
                drawSampleScene(
                    w = w,
                    h = h,
                    skyTop = Color(0xFF041409),
                    skyMid = Color(0xFF0B3516),
                    sunColor = Color(0xFF66FF88),
                    farRidge = Color(0xFF10491E),
                    nearPeak = Color(0xFF051C0B),
                    lakeTint = Color(0xFF0A2C13)
                )
                for (row in 0..7) {
                    val y = (row / 7f) * h
                    drawLine(Color(0xFF39FF6E).copy(alpha = 0.18f), Offset(0f, y), Offset(w, y), strokeWidth = 0.8.dp.toPx())
                }
            }

            EffectKernel.THERMAL_HEAT -> {
                drawSampleScene(
                    w = w,
                    h = h,
                    skyTop = Color(0xFF1D0D4C),
                    skyMid = Color(0xFF8E146B),
                    sunColor = Color(0xFFFFEE55),
                    farRidge = Color(0xFFFF5E1A),
                    nearPeak = Color(0xFF280B5A),
                    lakeTint = Color(0xFF4B126E)
                )
            }

            EffectKernel.DUOTONE_GRADE -> {
                drawSampleScene(
                    w = w,
                    h = h,
                    skyTop = secondary,
                    skyMid = primary.copy(alpha = 0.72f),
                    sunColor = Color.White,
                    farRidge = primary.copy(alpha = 0.45f),
                    nearPeak = secondary.copy(alpha = 0.9f),
                    lakeTint = secondary
                )
            }

            EffectKernel.SOLARIZE_INVERT -> {
                drawSampleScene(
                    w = w,
                    h = h,
                    skyTop = Color(0xFFD9C5A8),
                    skyMid = Color(0xFF32C5C9),
                    sunColor = Color(0xFF181A28),
                    farRidge = Color(0xFFE69D58),
                    nearPeak = Color(0xFFECE9E2),
                    lakeTint = Color(0xFF8AA8C9)
                )
            }

            EffectKernel.SHARPEN_CLARITY -> {
                drawSampleScene(
                    w = w,
                    h = h,
                    skyTop = Color(0xFF0F264A),
                    skyMid = Color(0xFF266294),
                    sunColor = Color(0xFFFFF4C8),
                    farRidge = Color(0xFF2B4A6E),
                    nearPeak = Color(0xFF0E1728),
                    lakeTint = Color(0xFF1C3F64)
                )
                drawLine(Color.White.copy(alpha = 0.45f), Offset(w * 0.12f, h * 0.62f), Offset(w * 0.88f, h * 0.62f), strokeWidth = 1.2.dp.toPx())
            }

            EffectKernel.OLD_FILM_SCRATCH, EffectKernel.FILM_BURN, EffectKernel.FILM_GRAIN -> {
                drawSampleScene(
                    w = w,
                    h = h,
                    skyTop = Color(0xFF3B2B1C),
                    skyMid = Color(0xFF8B633B),
                    sunColor = Color(0xFFFFD8A0),
                    farRidge = Color(0xFF563C26),
                    nearPeak = Color(0xFF24170E),
                    lakeTint = Color(0xFF473120)
                )
                val scratchX = ((phase * 1.4f) % 1f) * w
                drawLine(Color(0xFFFFE5B8).copy(alpha = 0.45f), Offset(scratchX, 0f), Offset(scratchX, h), strokeWidth = 1.dp.toPx())
                if (kernel == EffectKernel.FILM_BURN) {
                    drawCircle(
                        brush = Brush.radialGradient(listOf(Color(0xFFFF7B22).copy(alpha = 0.55f), Color.Transparent), center = Offset(w * 0.12f, h * 0.18f), radius = h * 0.7f),
                        radius = h * 0.7f,
                        center = Offset(w * 0.12f, h * 0.18f)
                    )
                }
            }

            EffectKernel.STROBE_FLASH, EffectKernel.COLOR_PULSE -> {
                val pulse = ((sin(rad * 2.5f) + 1f) * 0.5f)
                drawSampleScene(w, h)
                drawRect(primary.copy(alpha = pulse * 0.34f), blendMode = BlendMode.Screen)
            }

            EffectKernel.SCANLINES, EffectKernel.CRT_CURVATURE, EffectKernel.HOLOGRAM_SCAN, EffectKernel.GRID_MATRIX -> {
                drawSampleScene(w, h, sunColor = primary, farRidge = primary.copy(alpha = 0.45f))
                for (yIdx in 0..7) {
                    val y = (yIdx / 7f) * h
                    drawLine(primary.copy(alpha = 0.30f), Offset(0f, y), Offset(w, y), strokeWidth = 1.dp.toPx())
                }
                val sweepY = (phase % 1f) * h
                drawLine(Color.White.copy(alpha = 0.75f), Offset(0f, sweepY), Offset(w, sweepY), strokeWidth = 1.8.dp.toPx())
            }

            EffectKernel.SKETCH_CONTOUR, EffectKernel.NEON_EDGES -> {
                drawRect(Color(0xFF0A0F1A))
                val outline = Path().apply {
                    moveTo(0f, h * 0.65f)
                    lineTo(w * 0.25f, h * 0.40f)
                    lineTo(w * 0.46f, h * 0.58f)
                    lineTo(w * 0.70f, h * 0.32f)
                    lineTo(w, h * 0.64f)
                }
                drawPath(outline, color = primary, style = Stroke(width = 2.dp.toPx()))
                drawCircle(secondary.copy(alpha = 0.85f), radius = h * 0.12f, center = Offset(w * 0.74f, h * 0.26f), style = Stroke(width = 1.8.dp.toPx()))
            }

            EffectKernel.HALFTONE, EffectKernel.COMIC_INK_DOTS, EffectKernel.PIXELATE, EffectKernel.HEX_PIXELATE -> {
                drawSampleScene(w, h)
                val step = 10.dp.toPx()
                var px = step * 0.5f
                while (px < w) {
                    var py = step * 0.5f
                    while (py < h) {
                        drawCircle(primary.copy(alpha = 0.35f), radius = 1.6.dp.toPx(), center = Offset(px, py))
                        py += step
                    }
                    px += step
                }
            }

            EffectKernel.STARBURST, EffectKernel.SPARKLE_GLITTER, EffectKernel.LIGHT_SWEEP, EffectKernel.ANAMORPHIC_FLARE, EffectKernel.PRISM_BEAM, EffectKernel.SPOTLIGHT_BEAM -> {
                drawSampleScene(w, h)
                val beamX = (phase * 1.25f - 0.12f) * w
                drawLine(
                    brush = Brush.verticalGradient(listOf(Color.Transparent, primary.copy(alpha = 0.62f), Color.Transparent)),
                    start = Offset(beamX - w * 0.12f, 0f),
                    end = Offset(beamX + w * 0.12f, h),
                    strokeWidth = 9.dp.toPx(),
                    blendMode = BlendMode.Screen
                )
                val sx = w * 0.72f
                val sy = h * 0.30f
                val rStar = h * (0.18f + 0.08f * kotlin.math.abs(sin(rad)))
                drawLine(Color.White.copy(alpha = 0.9f), Offset(sx - rStar, sy), Offset(sx + rStar, sy), strokeWidth = 1.6.dp.toPx())
                drawLine(primary.copy(alpha = 0.85f), Offset(sx, sy - rStar), Offset(sx, sy + rStar), strokeWidth = 1.6.dp.toPx())
            }

            EffectKernel.LIGHT_LEAK, EffectKernel.BOKEH_BACKDROP, EffectKernel.AMBIENT_BACKDROP, EffectKernel.HALATION_RING, EffectKernel.FOG_MIST -> {
                drawSampleScene(w, h)
                drawCircle(
                    brush = Brush.radialGradient(listOf(primary.copy(alpha = 0.52f), Color.Transparent), center = Offset(w * 0.16f, h * 0.25f), radius = h * 0.65f),
                    radius = h * 0.65f,
                    center = Offset(w * 0.16f, h * 0.25f),
                    blendMode = BlendMode.Screen
                )
                drawCircle(secondary.copy(alpha = 0.26f), radius = h * 0.18f, center = Offset(w * 0.80f, h * 0.42f))
            }

            EffectKernel.VIGNETTE, EffectKernel.CINEMA_BARS, EffectKernel.SHADOW_DROP, EffectKernel.EDGE_FEATHER, EffectKernel.LENS_DISTORTION -> {
                drawSampleScene(w, h)
                if (kernel == EffectKernel.CINEMA_BARS) {
                    drawRect(Color.Black, topLeft = Offset.Zero, size = Size(w, h * 0.16f))
                    drawRect(Color.Black, topLeft = Offset(0f, h * 0.84f), size = Size(w, h * 0.16f))
                } else {
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.68f)),
                            center = Offset(cx, cy),
                            radius = w * 0.62f
                        )
                    )
                }
            }

            EffectKernel.PARTICLE_SPARK, EffectKernel.CONFETTI_FALL, EffectKernel.RAINDROPS, EffectKernel.STARFIELD_WARP, EffectKernel.SPEED_LINES -> {
                drawSampleScene(w, h)
                for (i in 0..8) {
                    val px = (((i * 0.37f) + phase * 0.4f) % 1f) * w
                    val py = (((i * 0.23f) + phase * 0.75f) % 1f) * h
                    if (kernel == EffectKernel.RAINDROPS || kernel == EffectKernel.SPEED_LINES) {
                        drawLine(primary.copy(alpha = 0.72f), Offset(px, py), Offset(px - 4.dp.toPx(), py + 7.dp.toPx()), strokeWidth = 1.3.dp.toPx())
                    } else {
                        drawCircle(if (i % 2 == 0) primary else secondary, radius = 2.dp.toPx(), center = Offset(px, py))
                    }
                }
            }

            EffectKernel.MIRROR_SPLIT, EffectKernel.KALEIDOSCOPE -> {
                clipRect(right = cx) {
                    drawSampleScene(w, h)
                }
                clipRect(left = cx) {
                    withTransform({ scale(-1f, 1f, pivot = Offset(cx, cy)) }) {
                        drawSampleScene(w, h)
                    }
                }
                drawLine(Color.White.copy(alpha = 0.55f), Offset(cx, 0f), Offset(cx, h), strokeWidth = 1.dp.toPx())
            }

            EffectKernel.PLASMA_WAVE, EffectKernel.AURORA_RIBBONS, EffectKernel.TUNNEL_RINGS, EffectKernel.LIQUID_MESH, EffectKernel.RADIAL_CHECKER -> {
                drawRect(Brush.linearGradient(listOf(Color(0xFF0E1424), secondary.copy(alpha = 0.35f), Color(0xFF090D16))))
                val wavePath = Path()
                val steps = 18
                for (i in 0..steps) {
                    val x = (i / steps.toFloat()) * w
                    val y = cy + sin((i / steps.toFloat()) * 4f * PI.toFloat() + rad) * (h * 0.25f)
                    if (i == 0) wavePath.moveTo(x, y) else wavePath.lineTo(x, y)
                }
                drawPath(wavePath, brush = Brush.horizontalGradient(listOf(primary, secondary, primary)), style = Stroke(width = 3.dp.toPx()))
            }

            EffectKernel.DEPTH_3D_EXTRUDE -> {
                drawRect(Color(0xFF0B1020))
                val cardW = w * 0.56f
                val cardH = h * 0.58f
                val baseX = cx - cardW * 0.5f
                val baseY = cy - cardH * 0.5f
                val shiftX = sin(rad * 0.8f) * w * 0.06f
                val shiftY = cos(rad * 0.8f) * h * 0.05f
                for (layer in 5 downTo 1) {
                    val frac = layer / 5f
                    drawRect(
                        color = secondary.copy(alpha = 0.18f + (1f - frac) * 0.25f),
                        topLeft = Offset(baseX + shiftX * layer * 0.45f, baseY + shiftY * layer * 0.45f),
                        size = Size(cardW, cardH)
                    )
                }
                drawRect(
                    brush = Brush.linearGradient(listOf(primary.copy(alpha = 0.45f), secondary.copy(alpha = 0.35f))),
                    topLeft = Offset(baseX, baseY),
                    size = Size(cardW, cardH)
                )
                drawRect(
                    color = primary,
                    topLeft = Offset(baseX, baseY),
                    size = Size(cardW, cardH),
                    style = Stroke(width = 1.8.dp.toPx())
                )
            }

            EffectKernel.COPY_BACKGROUND -> {
                drawRect(Color(0xFF0A0F1D))
                val cardW = w * 0.38f
                val cardH = h * 0.56f
                val drift = sin(rad * 0.9f) * w * 0.04f
                val offsets = listOf(-w * 0.24f - drift, w * 0.24f + drift)
                for ((idx, ox) in offsets.withIndex()) {
                    val mColor = if (idx == 0) primary else secondary
                    drawRect(
                        color = mColor.copy(alpha = 0.26f),
                        topLeft = Offset(cx + ox - cardW * 0.44f, cy - cardH * 0.44f),
                        size = Size(cardW * 0.88f, cardH * 0.88f)
                    )
                    drawRect(
                        color = mColor.copy(alpha = 0.62f),
                        topLeft = Offset(cx + ox - cardW * 0.44f, cy - cardH * 0.44f),
                        size = Size(cardW * 0.88f, cardH * 0.88f),
                        style = Stroke(width = 1.3.dp.toPx())
                    )
                }
                drawSampleScene(w, h)
                drawRect(
                    color = Color.White.copy(alpha = 0.85f),
                    topLeft = Offset(cx - cardW * 0.5f, cy - cardH * 0.5f),
                    size = Size(cardW, cardH),
                    style = Stroke(width = 1.8.dp.toPx())
                )
            }

            else -> {
                drawSampleScene(w, h)
                drawRect(primary.copy(alpha = 0.20f))
                drawRect(
                    color = primary.copy(alpha = 0.75f),
                    topLeft = Offset(6.dp.toPx(), 6.dp.toPx()),
                    size = Size(w - 12.dp.toPx(), h - 12.dp.toPx()),
                    style = Stroke(width = 1.dp.toPx())
                )
            }
        }
    }
}

private fun DrawScope.drawSampleScene(
    w: Float,
    h: Float,
    skyTop: Color = Color(0xFF1A2A52),
    skyMid: Color = Color(0xFF476996),
    sunColor: Color = Color(0xFFFFB86B),
    farRidge: Color = Color(0xFF283E5C),
    nearPeak: Color = Color(0xFF121C2C),
    lakeTint: Color = Color(0xFF1D324D),
    alpha: Float = 1f
) {
    val horizonY = h * 0.64f
    // Sunset / alpine sky
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(skyTop.copy(alpha = alpha), skyMid.copy(alpha = alpha)),
            startY = 0f,
            endY = horizonY
        ),
        topLeft = Offset.Zero,
        size = Size(w, horizonY)
    )
    // Glowing sun disc
    drawCircle(
        color = sunColor.copy(alpha = 0.92f * alpha),
        radius = h * 0.13f,
        center = Offset(w * 0.72f, h * 0.30f)
    )
    // Far ridge
    val farPath = Path().apply {
        moveTo(0f, horizonY)
        lineTo(0f, h * 0.44f)
        lineTo(w * 0.22f, h * 0.34f)
        lineTo(w * 0.48f, h * 0.50f)
        lineTo(w * 0.76f, h * 0.38f)
        lineTo(w, h * 0.48f)
        lineTo(w, horizonY)
        close()
    }
    drawPath(farPath, color = farRidge.copy(alpha = alpha))

    // Foreground mountain silhouette
    val nearPath = Path().apply {
        moveTo(0f, horizonY)
        lineTo(w * 0.12f, h * 0.48f)
        lineTo(w * 0.34f, h * 0.56f)
        lineTo(w * 0.62f, h * 0.36f)
        lineTo(w * 0.88f, h * 0.52f)
        lineTo(w, h * 0.44f)
        lineTo(w, horizonY)
        close()
    }
    drawPath(nearPath, color = nearPeak.copy(alpha = alpha))

    // Valley reflection lake
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(lakeTint.copy(alpha = alpha), nearPeak.copy(alpha = alpha)),
            startY = horizonY,
            endY = h
        ),
        topLeft = Offset(0f, horizonY),
        size = Size(w, h - horizonY)
    )
    drawLine(
        color = sunColor.copy(alpha = 0.35f * alpha),
        start = Offset(w * 0.58f, horizonY + h * 0.10f),
        end = Offset(w * 0.86f, horizonY + h * 0.10f),
        strokeWidth = 1.2.dp.toPx()
    )
}

