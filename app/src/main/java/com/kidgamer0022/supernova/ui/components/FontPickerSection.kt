package com.kidgamer0022.supernova.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.kidgamer0022.supernova.model.TextFontChoice
import com.kidgamer0022.supernova.ui.theme.studioPalette

private val FONT_CATEGORIES = listOf("All", "Sans", "Display", "Serif", "Mono", "Script")

@Composable
fun FontPickerSection(
    selectedFont: TextFontChoice,
    onSelectFont: (TextFontChoice) -> Unit,
    modifier: Modifier = Modifier,
    title: String = "Typography",
    tagPrefix: String = "text_font",
    compact: Boolean = false
) {
    val palette = studioPalette()
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("All") }
    var showGalleryDialog by remember { mutableStateOf(false) }

    val allFonts = remember { TextFontChoice.entries }
    val filteredFonts = remember(searchQuery, selectedCategory, selectedFont) {
        val q = searchQuery.trim().lowercase()
        val matches = allFonts.filter { f ->
            val catOk = selectedCategory == "All" || f.category == selectedCategory
            val qOk = q.isEmpty() ||
                f.displayName.lowercase().contains(q) ||
                f.category.lowercase().contains(q) ||
                f.fontKey.contains(q)
            catOk && qOk
        }
        if (matches.contains(selectedFont) || q.isNotEmpty() || selectedCategory != "All") {
            matches
        } else {
            listOf(selectedFont) + matches
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("${tagPrefix}_picker_section"),
        verticalArrangement = Arrangement.spacedBy(if (compact) 5.dp else 7.dp)
    ) {
        // Header Row: Title + Total Count + Browse All button
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = "$title (${filteredFonts.size}/${allFonts.size})",
                    color = palette.textSecondary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Surface(
                    color = palette.accentContainer,
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(
                        text = selectedFont.displayName,
                        color = palette.onAccentContainer,
                        fontFamily = TextStyleRegistry.composeFontFamily(selectedFont),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }

            Surface(
                color = palette.surfaceVariant,
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, palette.border),
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { showGalleryDialog = true }
                    .testTag("${tagPrefix}_browse_all_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.GridView,
                        contentDescription = "Browse all fonts",
                        tint = palette.accentPrimary,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = "All ${allFonts.size}",
                        color = palette.textPrimary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Compact Search Bar
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Search ${allFonts.size} fonts...", fontSize = 11.sp) },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = null,
                    tint = palette.textMuted,
                    modifier = Modifier.size(15.dp)
                )
            },
            trailingIcon = if (searchQuery.isNotEmpty()) {
                {
                    IconButton(
                        onClick = { searchQuery = "" },
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Clear search",
                            tint = palette.textSecondary,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            } else null,
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = palette.accentPrimary,
                unfocusedBorderColor = palette.border,
                focusedTextColor = palette.textPrimary,
                unfocusedTextColor = palette.textPrimary
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("${tagPrefix}_search_input")
        )

        // Category Pills
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(FONT_CATEGORIES, key = { it }) { cat ->
                val active = selectedCategory == cat
                Surface(
                    color = if (active) palette.accentContainer else palette.surfaceVariant,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, if (active) palette.accentPrimary else palette.border),
                    modifier = Modifier
                        .height(30.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { selectedCategory = cat }
                        .testTag("${tagPrefix}_cat_${cat.lowercase()}")
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = cat,
                            color = if (active) palette.onAccentContainer else palette.textSecondary,
                            fontSize = 10.sp,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                }
            }
        }

        // Horizontal Virtualized Font Chips
        if (filteredFonts.isEmpty()) {
            Text(
                text = "No matching fonts",
                color = palette.textMuted,
                fontSize = 11.sp,
                modifier = Modifier.padding(vertical = 6.dp)
            )
        } else {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(filteredFonts, key = { it.name }) { font ->
                    val active = font == selectedFont
                    Surface(
                        color = if (active) palette.accentContainer else palette.surfaceVariant,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, if (active) palette.accentPrimary else palette.border),
                        modifier = Modifier
                            .height(if (compact) 38.dp else 42.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onSelectFont(font) }
                            .testTag("${tagPrefix}_${font.fontKey}")
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = font.displayName,
                                color = if (active) palette.onAccentContainer else palette.textPrimary,
                                fontSize = if (compact) 11.sp else 12.sp,
                                fontFamily = TextStyleRegistry.composeFontFamily(font),
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                                maxLines = 1
                            )
                            Text(
                                text = font.category,
                                color = if (active) palette.onAccentContainer.copy(alpha = 0.78f) else palette.textMuted,
                                fontSize = 8.sp,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }

    if (showGalleryDialog) {
        FontGalleryDialog(
            allFonts = allFonts,
            selectedFont = selectedFont,
            tagPrefix = tagPrefix,
            onSelectFont = {
                onSelectFont(it)
                showGalleryDialog = false
            },
            onDismiss = { showGalleryDialog = false }
        )
    }
}

@Composable
private fun FontGalleryDialog(
    allFonts: List<TextFontChoice>,
    selectedFont: TextFontChoice,
    tagPrefix: String,
    onSelectFont: (TextFontChoice) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = studioPalette()
    var query by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("All") }
    val filtered = remember(query, category) {
        val q = query.trim().lowercase()
        allFonts.filter { f ->
            (category == "All" || f.category == category) &&
                (q.isEmpty() || f.displayName.lowercase().contains(q) || f.category.lowercase().contains(q))
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = palette.cardBg,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, palette.border),
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .heightIn(max = 560.dp)
                .testTag("${tagPrefix}_gallery_dialog")
        ) {
            Column(
                modifier = Modifier
                    .background(palette.darkBg.copy(alpha = 0.45f))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Font Library (${allFonts.size} Fonts)",
                        color = palette.textPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close font library", tint = palette.textSecondary)
                    }
                }

                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Search fonts by name or style...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = palette.accentPrimary,
                        unfocusedBorderColor = palette.border,
                        focusedTextColor = palette.textPrimary,
                        unfocusedTextColor = palette.textPrimary
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(FONT_CATEGORIES, key = { it }) { cat ->
                        val active = category == cat
                        Surface(
                            color = if (active) palette.accentContainer else palette.surfaceVariant,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, if (active) palette.accentPrimary else palette.border),
                            modifier = Modifier
                                .height(34.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { category = cat }
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = cat,
                                    color = if (active) palette.onAccentContainer else palette.textSecondary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .heightIn(min = 200.dp, max = 380.dp)
                ) {
                    items(filtered, key = { it.name }) { font ->
                        val active = font == selectedFont
                        Surface(
                            color = if (active) palette.accentContainer else palette.cardBg,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, if (active) palette.accentPrimary else palette.border),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onSelectFont(font) }
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(
                                    text = font.displayName,
                                    color = if (active) palette.onAccentContainer else palette.textPrimary,
                                    fontFamily = TextStyleRegistry.composeFontFamily(font),
                                    fontSize = 14.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Aa Bb 123",
                                        color = if (active) palette.onAccentContainer.copy(alpha = 0.85f) else palette.textSecondary,
                                        fontFamily = TextStyleRegistry.composeFontFamily(font),
                                        fontSize = 11.sp
                                    )
                                    Text(
                                        text = font.category,
                                        color = if (active) palette.onAccentContainer else palette.accentPrimary,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(2.dp))
            }
        }
    }
}
