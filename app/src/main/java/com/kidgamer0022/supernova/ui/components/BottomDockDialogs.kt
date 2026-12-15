package com.kidgamer0022.supernova.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.Hd
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.ViewQuilt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.filled.ColorLens
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.ui.text.style.TextOverflow
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.VpnKey
import androidx.compose.material3.OutlinedButton
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import com.kidgamer0022.supernova.model.AspectRatio
import com.kidgamer0022.supernova.model.ClipItem
import com.kidgamer0022.supernova.model.ClipType
import com.kidgamer0022.supernova.model.ExportResolution
import com.kidgamer0022.supernova.ui.theme.studioPalette
import com.kidgamer0022.supernova.ui.theme.studioUiConfig
import com.kidgamer0022.supernova.util.activateOrGetManualDebugToken
import com.kidgamer0022.supernova.util.getManualDebugToken
import com.kidgamer0022.supernova.util.setManualDebugToken
import java.util.Locale
import java.util.UUID

private data class LayoutFramePreset(
    val label: String,
    val subtitle: String,
    val scale: Float,
    val offsetX: Float,
    val offsetY: Float
)

@Composable
fun LibraryHubDialog(
    mainVideoTrackId: String,
    currentTimeMs: Long,
    onOpenMarketplace: () -> Unit,
    onOpenMusicLibrary: () -> Unit,
    onOpenEffectLibrary: () -> Unit = {},
    onInsertStockClip: (ClipItem) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = studioPalette()
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .testTag("library_hub_dialog"),
            color = palette.darkBg,
            shape = RoundedCornerShape(18.dp),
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
                            imageVector = Icons.Default.CloudDownload,
                            contentDescription = null,
                            tint = palette.accentPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "Creator Asset Library",
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.textPrimary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = palette.textSecondary)
                    }
                }

                Text(
                    text = "Import templates, LUT presets, royalty-free tracks, or instant stock B-roll.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textMuted,
                    fontSize = 11.sp
                )

                Spacer(modifier = Modifier.height(12.dp))

                Surface(
                    color = palette.surfaceVariant,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, palette.accentSecondary.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable {
                            onDismiss()
                            onOpenMarketplace()
                        }
                        .testTag("library_open_marketplace_button")
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(Icons.Default.Storefront, contentDescription = null, tint = palette.accentSecondary)
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Templates & LUT Marketplace", color = palette.textPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            Text("Transitions, color packs, and community templates", color = palette.textSecondary, fontSize = 11.sp)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Surface(
                    color = palette.surfaceVariant,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, palette.accentPrimary.copy(alpha = 0.7f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable {
                            onDismiss()
                            onOpenEffectLibrary()
                        }
                        .testTag("library_open_fx_button")
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = palette.accentPrimary)
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Effects Library (${com.kidgamer0022.supernova.data.EffectCatalog.allPresets.size} FX)", color = palette.textPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            Text("Filters, blur, lighting, glitch, retro, motion & framing", color = palette.textSecondary, fontSize = 11.sp)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Surface(
                    color = palette.surfaceVariant,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, palette.accentTertiary.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable {
                            onDismiss()
                            onOpenMusicLibrary()
                        }
                        .testTag("library_open_music_button")
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(Icons.Default.MusicNote, contentDescription = null, tint = palette.accentTertiary)
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Music & Soundtracks", color = palette.textPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            Text("Preview & drop beat-synced audio stems onto timeline", color = palette.textSecondary, fontSize = 11.sp)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Surface(
                    color = palette.surfaceVariant,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, palette.accentPrimary.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable {
                            onInsertStockClip(
                                ClipItem(
                                    id = UUID.randomUUID().toString(),
                                    trackId = mainVideoTrackId,
                                    title = "Studio Backdrop B-Roll",
                                    type = ClipType.COLOR_BG,
                                    colorHex = 0xFF0A2E47,
                                    startTimeMs = currentTimeMs,
                                    durationMs = 3000L
                                )
                            )
                            onDismiss()
                        }
                        .testTag("library_insert_stock_button")
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(Icons.Default.Layers, contentDescription = null, tint = palette.accentPrimary)
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Insert Studio Stock Backdrop", color = palette.textPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            Text("Drops a 3.0s studio backdrop layer at playhead", color = palette.textSecondary, fontSize = 11.sp)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LayoutConfigDialog(
    currentAspectRatio: AspectRatio,
    selectedClipTitle: String?,
    onApplyLayout: (AspectRatio, String, Float, Float, Float) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = studioPalette()
    var chosenRatio by remember { mutableStateOf(currentAspectRatio) }
    val presets = remember {
        listOf(
            LayoutFramePreset("Full Frame", "100% centered canvas", 1.0f, 0f, 0f),
            LayoutFramePreset("Cinema Framing", "85% letterbox safe", 0.85f, 0f, 0f),
            LayoutFramePreset("Split Left", "Left column frame", 0.65f, -140f, 0f),
            LayoutFramePreset("Split Right", "Right column frame", 0.65f, 140f, 0f),
            LayoutFramePreset("PiP Corner", "45% floating inset", 0.45f, 150f, -180f)
        )
    }
    var chosenPreset by remember { mutableStateOf(presets.first()) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .testTag("layout_config_dialog"),
            color = palette.darkBg,
            shape = RoundedCornerShape(18.dp),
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
                        Icon(Icons.Default.AspectRatio, contentDescription = null, tint = palette.accentPrimary, modifier = Modifier.size(20.dp))
                        Text(
                            text = "Canvas Layout & Framing",
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.textPrimary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = palette.textSecondary)
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                Text("ASPECT RATIO", color = palette.accentPrimary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(6.dp))

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    AspectRatio.values().forEach { ratio ->
                        val isSel = chosenRatio == ratio
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (isSel) palette.accentPrimary.copy(alpha = 0.22f) else palette.surface,
                            border = BorderStroke(1.dp, if (isSel) palette.accentPrimary else palette.border),
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { chosenRatio = ratio }
                                .testTag("layout_ratio_${ratio.name.lowercase()}")
                        ) {
                            Text(
                                text = ratio.ratioText,
                                color = if (isSel) palette.accentPrimary else palette.textPrimary,
                                fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                                fontSize = 12.sp,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "CLIP FRAME PRESET (${selectedClipTitle ?: "Canvas"})",
                    color = palette.accentPrimary,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(6.dp))

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    presets.forEach { preset ->
                        val isSel = chosenPreset.label == preset.label
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (isSel) palette.accentSecondary.copy(alpha = 0.22f) else palette.surfaceVariant,
                            border = BorderStroke(1.dp, if (isSel) palette.accentSecondary else palette.border),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { chosenPreset = preset }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(preset.label, color = palette.textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                                Text(preset.subtitle, color = if (isSel) palette.accentSecondary else palette.textMuted, fontSize = 11.sp)
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                Button(
                    onClick = {
                        onApplyLayout(
                            chosenRatio,
                            chosenPreset.label,
                            chosenPreset.scale,
                            chosenPreset.offsetX,
                            chosenPreset.offsetY
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .testTag("apply_layout_button"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.accentPrimary,
                        contentColor = palette.onAccentPrimary
                    ),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("Apply Layout (${chosenRatio.ratioText})", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun SplitIntoPartsDialog(
    targetClipTitle: String?,
    targetClipDurationMs: Long?,
    onSplitAtPlayhead: () -> Unit,
    onSplitIntoParts: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = studioPalette()
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .testTag("split_parts_dialog"),
            color = palette.darkBg,
            shape = RoundedCornerShape(18.dp),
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
                        Icon(Icons.Default.ViewQuilt, contentDescription = null, tint = palette.accentPrimary, modifier = Modifier.size(20.dp))
                        Text(
                            text = "Split Into Parts",
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.textPrimary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = palette.textSecondary)
                    }
                }

                Text(
                    text = if (targetClipTitle != null && targetClipDurationMs != null) {
                        "Target: $targetClipTitle (${targetClipDurationMs / 1000f}s)"
                    } else {
                        "No clip selected on timeline"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textMuted,
                    fontSize = 11.sp
                )

                Spacer(modifier = Modifier.height(12.dp))

                Surface(
                    color = palette.surfaceVariant,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, palette.accentPrimary.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onSplitAtPlayhead() }
                        .testTag("split_at_playhead_option")
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Default.ContentCut, contentDescription = null, tint = palette.accentPrimary, modifier = Modifier.size(18.dp))
                        Column {
                            Text("Split at Playhead", color = palette.textPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            Text("Cut into 2 segments at the current timeline position", color = palette.textSecondary, fontSize = 11.sp)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                Text("EQUAL SEGMENT CUTS", color = palette.accentPrimary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(2, 3, 4).forEach { count ->
                        Surface(
                            color = palette.cardBg,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, palette.border),
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onSplitIntoParts(count) }
                                .testTag("split_${count}_parts_button")
                        ) {
                            Column(
                                modifier = Modifier.padding(vertical = 12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text("$count Parts", color = palette.textPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                if (targetClipDurationMs != null && targetClipDurationMs >= count * 200L) {
                                    val eachSec = (targetClipDurationMs / count) / 1000f
                                    Text(
                                        text = String.format(Locale.US, "%.1fs ea", eachSec),
                                        color = palette.accentPrimary,
                                        fontSize = 10.sp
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

@Composable
fun UpscaleResolutionDialog(
    currentResolution: ExportResolution,
    isProcessing: Boolean,
    statusMessage: String?,
    onApplyUpscale: (ExportResolution) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = studioPalette()
    var selectedRes by remember {
        mutableStateOf(
            if (currentResolution == ExportResolution.UHD_4K) ExportResolution.UHD_4K
            else ExportResolution.UHD_4K
        )
    }

    Dialog(onDismissRequest = { if (!isProcessing) onDismiss() }) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .testTag("upscale_resolution_dialog"),
            color = palette.darkBg,
            shape = RoundedCornerShape(18.dp),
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
                        Icon(Icons.Default.Hd, contentDescription = null, tint = palette.accentPrimary, modifier = Modifier.size(22.dp))
                        Text(
                            text = "HD / 4K Output Resolution",
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.textPrimary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    IconButton(onClick = onDismiss, enabled = !isProcessing, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = palette.textSecondary)
                    }
                }

                Text(
                    text = "Current output: ${currentResolution.label} (${currentResolution.width}x${currentResolution.height})",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textMuted,
                    fontSize = 11.sp
                )

                Spacer(modifier = Modifier.height(12.dp))

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ExportResolution.values().forEach { res ->
                        val isSel = selectedRes == res
                        Surface(
                            color = if (isSel) palette.accentPrimary.copy(alpha = 0.2f) else palette.surfaceVariant,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, if (isSel) palette.accentPrimary else palette.border),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable(enabled = !isProcessing) { selectedRes = res }
                                .testTag("upscale_res_${res.name.lowercase()}")
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(res.label, color = palette.textPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                    Text("${res.width} x ${res.height} • ${res.bitrateMbps} Mbps", color = palette.textSecondary, fontSize = 11.sp)
                                }
                                if (isSel) {
                                    Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = palette.accentPrimary, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }

                if (isProcessing) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = statusMessage ?: "Updating output resolution...",
                        color = palette.accentPrimary,
                        fontSize = 11.sp
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth().height(4.dp),
                        color = palette.accentPrimary,
                        trackColor = palette.border
                    )
                } else if (!statusMessage.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = statusMessage,
                        color = palette.danger,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    )
                    AppCheckDebugHelperCard(statusMessage = statusMessage)
                }

                Spacer(modifier = Modifier.height(14.dp))
                Button(
                    onClick = { onApplyUpscale(selectedRes) },
                    enabled = !isProcessing,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .testTag("run_upscale_button"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.accentPrimary,
                        contentColor = palette.onAccentPrimary
                    ),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.Default.Hd, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Upscale to ${selectedRes.label}", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiColorizeDialog(
    selectedClipTitle: String?,
    isProcessing: Boolean,
    statusMessage: String?,
    successFeedback: String?,
    onApplyColorGrade: (moodPrompt: String) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = studioPalette()
    val uiConfig = studioUiConfig()
    val strokeWidth = uiConfig.uiStyle.borderWidthDp.dp

    val moodPresets = listOf(
        "Cinematic Teal & Amber",
        "Golden Hour Warmth",
        "High-Contrast Noir",
        "Pastel Film",
        "Vivid Neon Night",
        "90s Analog VHS"
    )
    var selectedMood by remember { mutableStateOf(moodPresets.first()) }
    var customPrompt by remember { mutableStateOf("") }

    Dialog(onDismissRequest = { if (!isProcessing) onDismiss() }) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 520.dp)
                .clip(uiConfig.cardShape)
                .testTag("ai_colorize_dialog"),
            color = palette.surface.copy(alpha = 1f),
            shape = uiConfig.cardShape,
            border = BorderStroke(strokeWidth, palette.border)
        ) {
            Column(
                modifier = Modifier
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.ColorLens,
                            contentDescription = null,
                            tint = palette.accentPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                        Column {
                            Text(
                                text = "AI Colorize",
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.textPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = selectedClipTitle?.let { "Target: $it" } ?: "Target: Master Timeline",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textMuted,
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    IconButton(onClick = onDismiss, enabled = !isProcessing, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = palette.textSecondary)
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "LOOK PRESETS",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.accentPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp
                )
                Spacer(modifier = Modifier.height(6.dp))

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    moodPresets.forEach { preset ->
                        val isSel = selectedMood == preset && customPrompt.isBlank()
                        Surface(
                            shape = uiConfig.chipShape,
                            color = if (isSel) palette.accentContainer else palette.surfaceVariant,
                            border = BorderStroke(strokeWidth, if (isSel) palette.accentPrimary else palette.border),
                            modifier = Modifier
                                .clip(uiConfig.chipShape)
                                .clickable(enabled = !isProcessing) {
                                    selectedMood = preset
                                    customPrompt = ""
                                }
                        ) {
                            Text(
                                text = preset,
                                color = if (isSel) palette.onAccentContainer else palette.textPrimary,
                                fontSize = 11.sp,
                                fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "CUSTOM LOOK PROMPT (OPTIONAL)",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.accentPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp
                )
                Spacer(modifier = Modifier.height(4.dp))
                OutlinedTextField(
                    value = customPrompt,
                    onValueChange = { customPrompt = it },
                    enabled = !isProcessing,
                    placeholder = { Text("Describe the color mood you want", fontSize = 12.sp) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ai_colorize_prompt_input"),
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = palette.accentPrimary,
                        unfocusedBorderColor = palette.border,
                        focusedTextColor = palette.textPrimary,
                        unfocusedTextColor = palette.textPrimary
                    )
                )

                if (isProcessing) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = statusMessage ?: "Matching color grade...",
                        color = palette.accentPrimary,
                        fontSize = 11.sp
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth().height(4.dp),
                        color = palette.accentPrimary,
                        trackColor = palette.border
                    )
                } else if (!successFeedback.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = successFeedback,
                        color = palette.success,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    )
                } else if (!statusMessage.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = statusMessage,
                        color = palette.danger,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    )
                    AppCheckDebugHelperCard(statusMessage = statusMessage)
                }

                Spacer(modifier = Modifier.height(14.dp))
                Button(
                    onClick = {
                        val look = customPrompt.trim().ifBlank { selectedMood }
                        onApplyColorGrade(look)
                    },
                    enabled = !isProcessing,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(uiConfig.scaledDp(42f))
                        .testTag("apply_ai_colorize_button"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.accentPrimary,
                        contentColor = palette.onAccentPrimary
                    ),
                    shape = uiConfig.buttonShape
                ) {
                    Icon(Icons.Default.ColorLens, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Apply AI Colorize", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

internal fun isAppCheckFailureMessage(statusMessage: String?): Boolean {
    val msg = statusMessage.orEmpty()
    return msg.contains("app check", ignoreCase = true) ||
        msg.contains("appcheck", ignoreCase = true) ||
        msg.contains("attestation", ignoreCase = true) ||
        msg.contains("403", ignoreCase = true)
}

@Composable
internal fun AppCheckDebugHelperCard(
    statusMessage: String?,
    modifier: Modifier = Modifier
) {
    if (!isAppCheckFailureMessage(statusMessage)) return

    val context = LocalContext.current
    val palette = studioPalette()
    val uiConfig = studioUiConfig()
    var activeToken by remember { mutableStateOf(getManualDebugToken(context)) }
    var customTokenInput by remember { mutableStateOf("") }
    var statusNotice by remember { mutableStateOf<String?>(null) }

    Spacer(modifier = Modifier.height(10.dp))
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("app_check_debug_helper_card"),
        shape = uiConfig.cardShape,
        color = palette.surfaceVariant,
        border = BorderStroke(1.dp, palette.accentPrimary.copy(alpha = 0.55f))
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.VpnKey,
                    contentDescription = null,
                    tint = palette.accentPrimary,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = "Phone App Check Debug Setup",
                    color = palette.textPrimary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "In Firebase Console → Build → App Check → Apps → com.kidgamer0022.supernova → ⋮ → Manage debug tokens → Add debug token, either paste the UUID copied below OR tap \"Generate token\" in Firebase and paste it here.",
                color = palette.textSecondary,
                fontSize = 10.sp,
                lineHeight = 14.sp
            )
            if (!activeToken.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = palette.darkBg,
                    border = BorderStroke(1.dp, palette.border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = activeToken.orEmpty(),
                        color = palette.accentPrimary,
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace,
                        modifier = Modifier
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                            .testTag("app_check_debug_token_text")
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedButton(
                onClick = {
                    val token = activateOrGetManualDebugToken(context)
                    activeToken = token
                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                    cm?.setPrimaryClip(ClipData.newPlainText("Firebase App Check Debug Token", token))
                    statusNotice = "UUID copied! Paste it into Value in Firebase Console, Save, then tap Apply again."
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("copy_appcheck_debug_token_button"),
                border = BorderStroke(1.dp, palette.accentPrimary),
                shape = uiConfig.buttonShape
            ) {
                Icon(
                    imageVector = Icons.Default.ContentCopy,
                    contentDescription = "Copy App Check Debug Token",
                    tint = palette.accentPrimary,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (activeToken == null) "Generate & Copy UUID Token" else "Copy UUID Token",
                    color = palette.accentPrimary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                OutlinedTextField(
                    value = customTokenInput,
                    onValueChange = { customTokenInput = it },
                    singleLine = true,
                    placeholder = { Text("Or paste Firebase UUID", fontSize = 10.sp) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("paste_appcheck_debug_token_input"),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = palette.accentPrimary,
                        unfocusedBorderColor = palette.border,
                        focusedTextColor = palette.textPrimary,
                        unfocusedTextColor = palette.textPrimary
                    )
                )
                Button(
                    onClick = {
                        val saved = setManualDebugToken(context, customTokenInput)
                        if (saved != null) {
                            activeToken = saved
                            customTokenInput = ""
                            statusNotice = "Firebase UUID saved! Tap Apply again."
                        }
                    },
                    enabled = customTokenInput.isNotBlank(),
                    shape = uiConfig.buttonShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.accentPrimary,
                        contentColor = palette.onAccentPrimary
                    ),
                    modifier = Modifier.testTag("save_pasted_appcheck_token_button")
                ) {
                    Text("Save", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
            if (!statusNotice.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = statusNotice.orEmpty(),
                    color = palette.success,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}
