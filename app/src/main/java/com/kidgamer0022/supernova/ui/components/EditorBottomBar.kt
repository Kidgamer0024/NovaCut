package com.kidgamer0022.supernova.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.EmojiEmotions
import androidx.compose.material.icons.filled.Hd
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.LinkOff
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Title
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kidgamer0022.supernova.R
import com.kidgamer0022.supernova.ui.theme.studioPalette
import com.kidgamer0022.supernova.ui.theme.studioUiConfig

enum class EditorDockOption(
    val tag: String,
    val clipSelectedOnly: Boolean = false,
    val alwaysShown: Boolean = false
) {
    // Shared always-visible dock button
    ADD("add", alwaysShown = true),

    // Default dock (when no clip is selected) - AI Auto Captions placed last
    EDIT("edit"),
    EFFECTS("effects"),
    FILTERS("filters"),
    CAPTIONS("captions"),

    // Dedicated Simple Mode top-level creation actions
    TEXT("text"),
    AUDIO("audio"),
    STICKERS("stickers"),

    // Clip-selected dock (when a clip is selected on the timeline) - standard tools first, AI tools last
    LAYOUT("layout", clipSelectedOnly = true),
    SPLIT_PARTS("split_parts", clipSelectedOnly = true),
    CLIP_SPLIT("clip_split", clipSelectedOnly = true),
    CLIP_TRANSFORM("clip_transform", clipSelectedOnly = true),
    CLIP_LAYER_UP("clip_layer_up", clipSelectedOnly = true),
    CLIP_VOLUME("clip_volume", clipSelectedOnly = true),
    CLIP_ANIMATIONS("clip_animations", clipSelectedOnly = true),
    CLIP_EFFECTS("clip_effects", clipSelectedOnly = true),
    CLIP_DELETE("clip_delete", clipSelectedOnly = true),
    CLIP_SPEED("clip_speed", clipSelectedOnly = true),
    CLIP_BEATS("clip_beats", clipSelectedOnly = true),
    CLIP_CROP("clip_crop", clipSelectedOnly = true),
    CLIP_DUPLICATE("clip_duplicate", clipSelectedOnly = true),
    CLIP_REPLACE("clip_replace", clipSelectedOnly = true),
    CLIP_FREEZE("clip_freeze", clipSelectedOnly = true),
    CLIP_REVERSE("clip_reverse", clipSelectedOnly = true),
    LINK("link", clipSelectedOnly = true),
    CLIP_UNLINK("clip_unlink", clipSelectedOnly = true),

    // AI-assisted features placed last on the bottom row
    REMOVE_BG("remove_bg", clipSelectedOnly = true),
    UPSCALE("upscale", clipSelectedOnly = true),
    COLORIZE("colorize", clipSelectedOnly = true),
    DEPTH_CLOUD("depth_cloud", clipSelectedOnly = true);

    companion object {
        private val standardDefaultOrder = listOf(
            ADD,
            EDIT,
            EFFECTS,
            FILTERS,
            CAPTIONS
        )

        private val standardClipSelectedOrder = listOf(
            ADD,
            LAYOUT,
            SPLIT_PARTS,
            CLIP_SPLIT,
            CLIP_TRANSFORM,
            CLIP_LAYER_UP,
            CLIP_VOLUME,
            CLIP_ANIMATIONS,
            CLIP_EFFECTS,
            CLIP_DELETE,
            CLIP_SPEED,
            CLIP_BEATS,
            CLIP_CROP,
            CLIP_DUPLICATE,
            CLIP_REPLACE,
            CLIP_FREEZE,
            CLIP_REVERSE,
            LINK,
            CLIP_UNLINK,
            REMOVE_BG,
            UPSCALE,
            COLORIZE,
            DEPTH_CLOUD
        )

        private val simpleDefaultOrder = listOf(
            ADD,
            TEXT,
            AUDIO,
            STICKERS,
            FILTERS,
            EFFECTS,
            CAPTIONS
        )

        private val simpleClipSelectedOrder = listOf(
            ADD,
            CLIP_SPLIT,
            CLIP_TRANSFORM,
            CLIP_VOLUME,
            CLIP_SPEED,
            FILTERS,
            CLIP_CROP,
            CLIP_DELETE,
            REMOVE_BG
        )

        fun forSelectionState(
            hasSelectedClip: Boolean,
            isSimpleMode: Boolean = false
        ): List<EditorDockOption> {
            if (isSimpleMode) {
                return if (hasSelectedClip) simpleClipSelectedOrder else simpleDefaultOrder
            }
            return if (hasSelectedClip) standardClipSelectedOrder else standardDefaultOrder
        }
    }
}

@Composable
fun EditorBottomBar(
    hasSelectedClip: Boolean = false,
    isSelectedClipLinked: Boolean,
    isSelectedClipReversed: Boolean = false,
    isTransformActive: Boolean = false,
    is4kUpscaled: Boolean,
    isAiProcessing: Boolean,
    isSimpleMode: Boolean = false,
    onOptionClick: (EditorDockOption) -> Unit,
    modifier: Modifier = Modifier
) {
    val options = EditorDockOption.forSelectionState(hasSelectedClip, isSimpleMode = isSimpleMode)
    val palette = studioPalette()
    val dockBackground = palette.dockBg
    val dockIconSlate = palette.dockForeground.copy(alpha = 0.78f)
    val dockAccent = palette.accentPrimary

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = dockBackground
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
        ) {
            HorizontalDivider(color = palette.divider, thickness = 1.dp)

            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("editor_bottom_dock"),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                items(options, key = { it.name }) { option ->
                    when (option) {
                        EditorDockOption.ADD -> {
                            AddDockItem(
                                label = stringResource(R.string.dock_add),
                                onClick = { onOptionClick(EditorDockOption.ADD) }
                            )
                        }
                        EditorDockOption.LINK -> {
                            val linkTint by animateColorAsState(
                                targetValue = if (isSelectedClipLinked) dockAccent else dockIconSlate,
                                label = "LinkTint"
                            )
                            StandardDockItem(
                                tag = option.tag,
                                label = stringResource(
                                    if (isSelectedClipLinked) R.string.dock_linked else R.string.dock_link
                                ),
                                icon = if (isSelectedClipLinked) Icons.Default.Link else Icons.Default.LinkOff,
                                tint = linkTint,
                                isActive = isSelectedClipLinked,
                                onClick = { onOptionClick(option) }
                            )
                        }
                        EditorDockOption.LAYOUT -> {
                            CustomGlyphDockItem(
                                tag = option.tag,
                                label = stringResource(R.string.dock_layout),
                                tint = dockIconSlate,
                                onClick = { onOptionClick(option) }
                            ) { glyphColor ->
                                LayoutMosaicGlyph(color = glyphColor, modifier = Modifier.size(22.dp))
                            }
                        }
                        EditorDockOption.REMOVE_BG -> {
                            StandardDockItem(
                                tag = option.tag,
                                label = stringResource(R.string.dock_remove_bg),
                                icon = Icons.Default.AutoFixHigh,
                                tint = dockIconSlate,
                                showBusySpinner = isAiProcessing,
                                onClick = { onOptionClick(option) }
                            )
                        }
                        EditorDockOption.SPLIT_PARTS -> {
                            CustomGlyphDockItem(
                                tag = option.tag,
                                label = stringResource(R.string.dock_split_parts),
                                tint = dockIconSlate,
                                onClick = { onOptionClick(option) }
                            ) { glyphColor ->
                                SplitPartsGlyph(color = glyphColor, modifier = Modifier.size(22.dp))
                            }
                        }
                        EditorDockOption.UPSCALE -> {
                            val upscaleTint by animateColorAsState(
                                targetValue = if (is4kUpscaled) dockAccent else dockIconSlate,
                                label = "UpscaleTint"
                            )
                            StandardDockItem(
                                tag = option.tag,
                                label = stringResource(R.string.dock_upscale),
                                icon = Icons.Default.Hd,
                                tint = upscaleTint,
                                isActive = is4kUpscaled,
                                onClick = { onOptionClick(option) }
                            )
                        }
                        EditorDockOption.COLORIZE -> {
                            StandardDockItem(
                                tag = option.tag,
                                label = stringResource(R.string.dock_colorize),
                                icon = Icons.Default.Palette,
                                tint = dockIconSlate,
                                onClick = { onOptionClick(option) }
                            )
                        }
                        EditorDockOption.DEPTH_CLOUD -> {
                            CustomGlyphDockItem(
                                tag = option.tag,
                                label = stringResource(R.string.dock_depth_cloud),
                                tint = if (isAiProcessing) dockAccent else dockIconSlate,
                                onClick = { onOptionClick(option) }
                            ) { glyphColor ->
                                DepthMountainsGlyph(color = glyphColor, modifier = Modifier.size(24.dp))
                            }
                        }
                        EditorDockOption.EDIT -> {
                            CustomGlyphDockItem(
                                tag = option.tag,
                                label = stringResource(R.string.dock_edit),
                                tint = dockIconSlate,
                                onClick = { onOptionClick(option) }
                            ) { glyphColor ->
                                EditScissorsGlyph(color = glyphColor, modifier = Modifier.size(22.dp))
                            }
                        }
                        EditorDockOption.EFFECTS -> {
                            CustomGlyphDockItem(
                                tag = option.tag,
                                label = stringResource(R.string.dock_effects),
                                tint = dockIconSlate,
                                onClick = { onOptionClick(option) }
                            ) { glyphColor ->
                                EffectsStarWandGlyph(color = glyphColor, modifier = Modifier.size(23.dp))
                            }
                        }
                        EditorDockOption.CAPTIONS -> {
                            CustomGlyphDockItem(
                                tag = option.tag,
                                label = stringResource(R.string.dock_captions),
                                tint = dockIconSlate,
                                onClick = { onOptionClick(option) }
                            ) { glyphColor ->
                                CaptionsBoxGlyph(color = glyphColor, modifier = Modifier.size(23.dp))
                            }
                        }
                        EditorDockOption.FILTERS -> {
                            CustomGlyphDockItem(
                                tag = option.tag,
                                label = stringResource(R.string.dock_filters),
                                tint = dockIconSlate,
                                onClick = { onOptionClick(option) }
                            ) { glyphColor ->
                                FiltersVennGlyph(color = glyphColor, modifier = Modifier.size(22.dp))
                            }
                        }
                        EditorDockOption.TEXT -> {
                            StandardDockItem(
                                tag = option.tag,
                                label = stringResource(R.string.dock_text),
                                icon = Icons.Default.Title,
                                tint = dockIconSlate,
                                onClick = { onOptionClick(option) }
                            )
                        }
                        EditorDockOption.AUDIO -> {
                            StandardDockItem(
                                tag = option.tag,
                                label = stringResource(R.string.dock_audio),
                                icon = Icons.Default.MusicNote,
                                tint = dockIconSlate,
                                onClick = { onOptionClick(option) }
                            )
                        }
                        EditorDockOption.STICKERS -> {
                            StandardDockItem(
                                tag = option.tag,
                                label = stringResource(R.string.dock_stickers),
                                icon = Icons.Default.EmojiEmotions,
                                tint = dockIconSlate,
                                onClick = { onOptionClick(option) }
                            )
                        }
                        EditorDockOption.CLIP_SPLIT -> {
                            CustomGlyphDockItem(
                                tag = option.tag,
                                label = stringResource(R.string.dock_clip_split),
                                tint = dockIconSlate,
                                onClick = { onOptionClick(option) }
                            ) { glyphColor ->
                                ClipSplitGlyph(color = glyphColor, modifier = Modifier.size(22.dp))
                            }
                        }
                        EditorDockOption.CLIP_TRANSFORM -> {
                            CustomGlyphDockItem(
                                tag = option.tag,
                                label = stringResource(R.string.dock_clip_transform),
                                tint = dockIconSlate,
                                isActive = isTransformActive,
                                onClick = { onOptionClick(option) }
                            ) { glyphColor ->
                                MoveTransformCrossGlyph(color = glyphColor, modifier = Modifier.size(22.dp))
                            }
                        }
                        EditorDockOption.CLIP_LAYER_UP -> {
                            CustomGlyphDockItem(
                                tag = option.tag,
                                label = stringResource(R.string.dock_clip_layer_up),
                                tint = dockIconSlate,
                                onClick = { onOptionClick(option) }
                            ) { glyphColor ->
                                ClipLayerUpGlyph(color = glyphColor, modifier = Modifier.size(22.dp))
                            }
                        }
                        EditorDockOption.CLIP_VOLUME -> {
                            CustomGlyphDockItem(
                                tag = option.tag,
                                label = stringResource(R.string.dock_clip_volume),
                                tint = dockIconSlate,
                                onClick = { onOptionClick(option) }
                            ) { glyphColor ->
                                ClipVolumeGlyph(color = glyphColor, modifier = Modifier.size(23.dp))
                            }
                        }
                        EditorDockOption.CLIP_ANIMATIONS -> {
                            CustomGlyphDockItem(
                                tag = option.tag,
                                label = stringResource(R.string.dock_clip_animations),
                                tint = dockIconSlate,
                                onClick = { onOptionClick(option) }
                            ) { glyphColor ->
                                ClipAnimationsGlyph(color = glyphColor, modifier = Modifier.size(22.dp))
                            }
                        }
                        EditorDockOption.CLIP_EFFECTS -> {
                            CustomGlyphDockItem(
                                tag = option.tag,
                                label = stringResource(R.string.dock_clip_effects),
                                tint = dockIconSlate,
                                onClick = { onOptionClick(option) }
                            ) { glyphColor ->
                                EffectsStarWandGlyph(color = glyphColor, modifier = Modifier.size(23.dp))
                            }
                        }
                        EditorDockOption.CLIP_DELETE -> {
                            CustomGlyphDockItem(
                                tag = option.tag,
                                label = stringResource(R.string.dock_clip_delete),
                                tint = dockIconSlate,
                                onClick = { onOptionClick(option) }
                            ) { glyphColor ->
                                ClipDeleteGlyph(color = glyphColor, modifier = Modifier.size(22.dp))
                            }
                        }
                        EditorDockOption.CLIP_SPEED -> {
                            CustomGlyphDockItem(
                                tag = option.tag,
                                label = stringResource(R.string.dock_clip_speed),
                                tint = dockIconSlate,
                                onClick = { onOptionClick(option) }
                            ) { glyphColor ->
                                ClipSpeedGlyph(color = glyphColor, modifier = Modifier.size(22.dp))
                            }
                        }
                        EditorDockOption.CLIP_BEATS -> {
                            CustomGlyphDockItem(
                                tag = option.tag,
                                label = stringResource(R.string.dock_clip_beats),
                                tint = dockIconSlate,
                                onClick = { onOptionClick(option) }
                            ) { glyphColor ->
                                ClipBeatsGlyph(color = glyphColor, modifier = Modifier.size(22.dp))
                            }
                        }
                        EditorDockOption.CLIP_CROP -> {
                            CustomGlyphDockItem(
                                tag = option.tag,
                                label = stringResource(R.string.dock_clip_crop),
                                tint = dockIconSlate,
                                onClick = { onOptionClick(option) }
                            ) { glyphColor ->
                                ClipCropGlyph(color = glyphColor, modifier = Modifier.size(22.dp))
                            }
                        }
                        EditorDockOption.CLIP_DUPLICATE -> {
                            CustomGlyphDockItem(
                                tag = option.tag,
                                label = stringResource(R.string.dock_clip_duplicate),
                                tint = dockIconSlate,
                                onClick = { onOptionClick(option) }
                            ) { glyphColor ->
                                ClipDuplicateGlyph(color = glyphColor, modifier = Modifier.size(22.dp))
                            }
                        }
                        EditorDockOption.CLIP_REPLACE -> {
                            CustomGlyphDockItem(
                                tag = option.tag,
                                label = stringResource(R.string.dock_clip_replace),
                                tint = dockIconSlate,
                                onClick = { onOptionClick(option) }
                            ) { glyphColor ->
                                ClipReplaceGlyph(color = glyphColor, modifier = Modifier.size(22.dp))
                            }
                        }
                        EditorDockOption.CLIP_FREEZE -> {
                            CustomGlyphDockItem(
                                tag = option.tag,
                                label = stringResource(R.string.dock_clip_freeze),
                                tint = dockIconSlate,
                                onClick = { onOptionClick(option) }
                            ) { glyphColor ->
                                ClipFreezeGlyph(color = glyphColor, modifier = Modifier.size(22.dp))
                            }
                        }
                        EditorDockOption.CLIP_REVERSE -> {
                            CustomGlyphDockItem(
                                tag = option.tag,
                                label = stringResource(R.string.dock_clip_reverse),
                                tint = dockIconSlate,
                                isActive = isSelectedClipReversed,
                                onClick = { onOptionClick(option) }
                            ) { glyphColor ->
                                ClipReverseGlyph(color = glyphColor, modifier = Modifier.size(22.dp))
                            }
                        }
                        EditorDockOption.CLIP_UNLINK -> {
                            CustomGlyphDockItem(
                                tag = option.tag,
                                label = stringResource(R.string.dock_clip_unlink),
                                tint = dockIconSlate,
                                onClick = { onOptionClick(option) }
                            ) { glyphColor ->
                                ClipUnlinkGlyph(
                                    color = glyphColor,
                                    backgroundColor = dockBackground,
                                    modifier = Modifier.size(23.dp)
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
private fun AddDockItem(
    label: String,
    onClick: () -> Unit
) {
    val palette = studioPalette()
    val uiConfig = studioUiConfig()
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .widthIn(min = uiConfig.scaledDp(52f))
            .clip(uiConfig.buttonShape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 2.dp)
            .semantics { contentDescription = label }
            .testTag("bottom_bar_add")
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(uiConfig.scaledDp(40f))
                .drawBehind {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                palette.accentPrimary.copy(alpha = 0.28f),
                                Color.Transparent
                            )
                        ),
                        radius = size.maxDimension * 0.72f
                    )
                }
                .clip(uiConfig.buttonShape)
                .background(palette.accentPrimary)
        ) {
            Icon(
                imageVector = Icons.Default.Add,
                contentDescription = null,
                tint = palette.onAccentPrimary,
                modifier = Modifier.size(24.dp)
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = palette.accentPrimary,
            fontWeight = FontWeight.SemiBold,
            fontSize = 11.sp,
            maxLines = 1
        )
    }
}

@Composable
private fun StandardDockItem(
    tag: String,
    label: String,
    icon: ImageVector,
    tint: Color,
    isActive: Boolean = false,
    showBusySpinner: Boolean = false,
    onClick: () -> Unit
) {
    val palette = studioPalette()
    CustomGlyphDockItem(
        tag = tag,
        label = label,
        tint = tint,
        isActive = isActive,
        onClick = onClick
    ) { glyphColor ->
        if (showBusySpinner) {
            CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                strokeWidth = 2.dp,
                color = palette.accentPrimary
            )
        } else {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = glyphColor,
                modifier = Modifier.size(23.dp)
            )
        }
    }
}

@Composable
private fun CustomGlyphDockItem(
    tag: String,
    label: String,
    tint: Color,
    isActive: Boolean = false,
    onClick: () -> Unit,
    glyph: @Composable (Color) -> Unit
) {
    val palette = studioPalette()
    val uiConfig = studioUiConfig()
    val labelColor = if (isActive) palette.accentPrimary else palette.dockForeground.copy(alpha = 0.78f)
    val effectiveTint = if (isActive) palette.accentPrimary else tint
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .widthIn(min = uiConfig.scaledDp(54f))
            .clip(uiConfig.buttonShape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 4.dp)
            .semantics { contentDescription = label }
            .testTag("bottom_bar_$tag")
    ) {
        Surface(
            color = if (isActive) palette.accentPrimary.copy(alpha = 0.14f) else Color.Transparent,
            shape = uiConfig.buttonShape,
            border = if (isActive) BorderStroke(1.dp, palette.accentPrimary.copy(alpha = 0.45f)) else null
        ) {
            Box(
                modifier = Modifier.size(uiConfig.scaledDp(34f)),
                contentAlignment = Alignment.Center
            ) {
                glyph(effectiveTint)
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = labelColor,
            fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Medium,
            fontSize = 11.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
