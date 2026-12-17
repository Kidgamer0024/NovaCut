package com.kidgamer0022.supernova.ui.components

import android.graphics.Bitmap
import android.util.LruCache
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Gif
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.kidgamer0022.supernova.data.remote.GiphyClient
import com.kidgamer0022.supernova.data.remote.GiphyMediaItem
import com.kidgamer0022.supernova.engine.DecodedGifSequence
import com.kidgamer0022.supernova.engine.GifFrameDecoder
import com.kidgamer0022.supernova.ui.theme.studioPalette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

private object GiphyPreviewCache {
    private val bytesCache = object : LruCache<String, ByteArray>(16 * 1024 * 1024) {
        override fun sizeOf(key: String, value: ByteArray): Int = value.size.coerceAtLeast(1024)
    }
    private val client = GiphyClient()

    suspend fun loadSequence(url: String): DecodedGifSequence? {
        GifFrameDecoder.getCachedSequence(url, 220)?.let { return it }
        val bytes = bytesCache.get(url) ?: withContext(Dispatchers.IO) {
            client.fetchPreviewGifBytes(url)?.also { downloaded ->
                if (downloaded.size < 4 * 1024 * 1024) {
                    bytesCache.put(url, downloaded)
                }
            }
        } ?: return null
        return withContext(Dispatchers.Default) {
            GifFrameDecoder.getOrDecodeSequence(url, bytes, 220)
        }
    }
}

@Composable
fun GiphyMediaBrowserGrid(
    isSticker: Boolean,
    items: List<GiphyMediaItem>,
    isLoading: Boolean,
    errorMessage: String?,
    downloadingIds: Set<String>,
    isKeyConfigured: Boolean,
    onSearch: (String) -> Unit,
    onSelectMedia: (GiphyMediaItem) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = studioPalette()
    var query by remember(isSticker) { mutableStateOf("") }
    val quickTags = remember {
        listOf("Trending", "Reaction", "Fire", "Neon", "Glitch", "Dance", "Sparkle")
    }

    LaunchedEffect(isSticker, isKeyConfigured) {
        if (isKeyConfigured && items.isEmpty() && !isLoading) {
            onSearch("")
        }
    }

    val tagPrefix = if (isSticker) "giphy_stickers" else "giphy_gifs"

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(10.dp)
            .testTag("${tagPrefix}_browser"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Search Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = {
                    Text(
                        text = if (isSticker) "Search Giphy stickers..." else "Search Giphy GIFs...",
                        fontSize = 11.sp,
                        color = palette.textMuted
                    )
                },
                singleLine = true,
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = {
                            query = ""
                            onSearch("")
                        }) {
                            Icon(Icons.Default.Close, contentDescription = "Clear Search", tint = palette.textSecondary)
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
                    .weight(1f)
                    .testTag("${tagPrefix}_search_input")
            )
            Button(
                onClick = { onSearch(query) },
                enabled = !isLoading,
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.accentPrimary,
                    contentColor = palette.onAccentPrimary
                ),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("${tagPrefix}_search_button")
            ) {
                Icon(Icons.Default.Search, contentDescription = "Search Giphy", modifier = Modifier.size(18.dp))
            }
        }

        // Quick Trending Chips
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(quickTags) { tag ->
                val targetQuery = if (tag == "Trending") "" else tag
                val sel = query.equals(targetQuery, ignoreCase = true)
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (sel) palette.accentContainer else palette.cardBg,
                    border = BorderStroke(1.dp, if (sel) palette.accentPrimary else palette.border),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable {
                            query = targetQuery
                            onSearch(targetQuery)
                        }
                ) {
                    Text(
                        text = tag,
                        color = if (sel) palette.onAccentContainer else palette.textSecondary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
        }

        if (!isKeyConfigured) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = palette.cardBg,
                border = BorderStroke(1.dp, palette.accentTertiary.copy(alpha = 0.6f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("${tagPrefix}_missing_key_banner")
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Default.Key, contentDescription = "API Key Needed", tint = palette.accentTertiary, modifier = Modifier.size(20.dp))
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = "Giphy API Key Required",
                            color = palette.textPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = GiphyClient.MISSING_KEY_MESSAGE,
                            color = palette.textSecondary,
                            fontSize = 10.sp
                        )
                    }
                }
            }
        }

        if (!errorMessage.isNullOrBlank() && isKeyConfigured) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = palette.danger.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, palette.danger.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = errorMessage,
                        color = palette.textPrimary,
                        fontSize = 10.sp,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = { onSearch(query) }) {
                        Icon(Icons.Default.Refresh, contentDescription = "Retry Giphy", tint = palette.accentPrimary)
                    }
                }
            }
        }

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when {
                isLoading && items.isEmpty() -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CircularProgressIndicator(color = palette.accentPrimary, modifier = Modifier.size(24.dp))
                            Text("Loading Giphy...", color = palette.textMuted, fontSize = 11.sp)
                        }
                    }
                }
                items.isEmpty() -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Default.Gif, contentDescription = null, tint = palette.textMuted, modifier = Modifier.size(32.dp))
                            Text(
                                text = if (isKeyConfigured) "Search or tap Trending to browse Giphy" else "Configure GIPHY_API_KEY in Secrets to browse",
                                color = palette.textMuted,
                                fontSize = 11.sp
                            )
                        }
                    }
                }
                else -> {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(3),
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("${tagPrefix}_grid"),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(items, key = { it.id }) { media ->
                            val isDownloading = downloadingIds.contains(media.id)
                            GiphyAnimatedTile(
                                item = media,
                                isDownloading = isDownloading,
                                onClick = { if (!isDownloading) onSelectMedia(media) },
                                modifier = Modifier.testTag("${tagPrefix}_item_${media.id}")
                            )
                        }
                    }
                }
            }
        }

        // Required Giphy attribution notice
        Text(
            text = "Powered by GIPHY",
            color = palette.textMuted,
            fontSize = 9.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.align(Alignment.End)
        )
    }
}

@Composable
private fun GiphyAnimatedTile(
    item: GiphyMediaItem,
    isDownloading: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = studioPalette()
    var decodedSeq by remember(item.previewGifUrl) { mutableStateOf<DecodedGifSequence?>(null) }
    var animTimeMs by remember(item.previewGifUrl) { mutableLongStateOf(0L) }

    LaunchedEffect(item.previewGifUrl) {
        decodedSeq = GiphyPreviewCache.loadSequence(item.previewGifUrl)
    }

    LaunchedEffect(decodedSeq) {
        val seq = decodedSeq
        if (seq != null && seq.frames.size > 1) {
            val stepMs = seq.minFrameDelayMs.coerceIn(32L, 120L)
            while (true) {
                delay(stepMs)
                animTimeMs = (animTimeMs + stepMs) % seq.totalDurationMs.coerceAtLeast(100L)
            }
        }
    }

    val currentBitmap: Bitmap? = remember(decodedSeq, animTimeMs) {
        decodedSeq?.frameAt(animTimeMs)
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (item.isSticker) Color(0xFF141821) else Color(0xFF0A0D13),
        border = BorderStroke(1.dp, palette.border),
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            if (currentBitmap != null && !currentBitmap.isRecycled) {
                Image(
                    bitmap = currentBitmap.asImageBitmap(),
                    contentDescription = item.title,
                    contentScale = if (item.isSticker) ContentScale.Fit else ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(if (item.isSticker) 6.dp else 0.dp)
                )
            } else {
                AsyncImage(
                    model = item.stillUrl,
                    contentDescription = item.title,
                    contentScale = if (item.isSticker) ContentScale.Fit else ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(if (item.isSticker) 6.dp else 0.dp)
                )
            }

            if (isDownloading) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.62f)),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(
                        color = palette.accentPrimary,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Text(
                text = item.title,
                color = Color.White,
                fontSize = 9.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(Color.Black.copy(alpha = 0.52f))
                    .padding(horizontal = 4.dp, vertical = 2.dp)
            )
        }
    }
}
