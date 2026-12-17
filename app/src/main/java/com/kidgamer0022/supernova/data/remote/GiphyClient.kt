package com.kidgamer0022.supernova.data.remote

import android.content.Context
import android.net.Uri
import com.kidgamer0022.supernova.BuildConfig
import com.kidgamer0022.supernova.data.DeviceMediaScanner
import com.kidgamer0022.supernova.engine.GifFrameDecoder
import com.squareup.moshi.Json
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit

data class GiphyMediaItem(
    val id: String,
    val title: String,
    val isSticker: Boolean,
    val previewGifUrl: String,
    val fullGifUrl: String,
    val stillUrl: String,
    val width: Int = 240,
    val height: Int = 240,
    val username: String = ""
)

data class GiphyResponseDto(
    @Json(name = "data") val data: List<GiphyGifDto> = emptyList()
)

data class GiphyGifDto(
    @Json(name = "id") val id: String = "",
    @Json(name = "title") val title: String = "",
    @Json(name = "username") val username: String = "",
    @Json(name = "images") val images: GiphyImagesDto? = null
)

data class GiphyImagesDto(
    @Json(name = "original") val original: GiphyImageVariantDto? = null,
    @Json(name = "fixed_width") val fixedWidth: GiphyImageVariantDto? = null,
    @Json(name = "fixed_width_small") val fixedWidthSmall: GiphyImageVariantDto? = null,
    @Json(name = "fixed_width_still") val fixedWidthStill: GiphyImageVariantDto? = null,
    @Json(name = "downsized") val downsized: GiphyImageVariantDto? = null
)

data class GiphyImageVariantDto(
    @Json(name = "url") val url: String? = null,
    @Json(name = "width") val width: String? = null,
    @Json(name = "height") val height: String? = null
)

interface GiphyApiService {
    @GET("v1/gifs/trending")
    suspend fun trendingGifs(
        @Query("api_key") apiKey: String,
        @Query("limit") limit: Int = 24,
        @Query("offset") offset: Int = 0,
        @Query("rating") rating: String = "pg-13"
    ): Response<GiphyResponseDto>

    @GET("v1/gifs/search")
    suspend fun searchGifs(
        @Query("api_key") apiKey: String,
        @Query("q") query: String,
        @Query("limit") limit: Int = 24,
        @Query("offset") offset: Int = 0,
        @Query("rating") rating: String = "pg-13"
    ): Response<GiphyResponseDto>

    @GET("v1/stickers/trending")
    suspend fun trendingStickers(
        @Query("api_key") apiKey: String,
        @Query("limit") limit: Int = 24,
        @Query("offset") offset: Int = 0,
        @Query("rating") rating: String = "pg-13"
    ): Response<GiphyResponseDto>

    @GET("v1/stickers/search")
    suspend fun searchStickers(
        @Query("api_key") apiKey: String,
        @Query("q") query: String,
        @Query("limit") limit: Int = 24,
        @Query("offset") offset: Int = 0,
        @Query("rating") rating: String = "pg-13"
    ): Response<GiphyResponseDto>
}

data class DownloadedGiphyAsset(
    val uriString: String,
    val file: File,
    val durationMs: Long
)

class GiphyClient(
    private val httpClient: OkHttpClient = defaultHttpClient(),
    private val apiKeyProvider: () -> String = { BuildConfig.GIPHY_API_KEY }
) {
    private val moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val apiService: GiphyApiService = Retrofit.Builder()
        .baseUrl(BASE_URL)
        .client(httpClient)
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()
        .create(GiphyApiService::class.java)

    fun isApiKeyConfigured(): Boolean {
        val k = apiKeyProvider().trim()
        return k.isNotEmpty() &&
            k != "GIPHY_API_KEY_DEFAULT_VALUE" &&
            k != "YOUR_GIPHY_API_KEY"
    }

    suspend fun fetchGifs(query: String, limit: Int = 24): Result<List<GiphyMediaItem>> =
        fetchInternal(query = query, isSticker = false, limit = limit)

    suspend fun fetchStickers(query: String, limit: Int = 24): Result<List<GiphyMediaItem>> =
        fetchInternal(query = query, isSticker = true, limit = limit)

    private suspend fun fetchInternal(
        query: String,
        isSticker: Boolean,
        limit: Int
    ): Result<List<GiphyMediaItem>> = withContext(Dispatchers.IO) {
        runCatching {
            if (!isApiKeyConfigured()) {
                throw IllegalStateException(MISSING_KEY_MESSAGE)
            }
            val apiKey = apiKeyProvider().trim()
            val cleanQuery = query.trim()
            val response = when {
                isSticker && cleanQuery.isEmpty() -> apiService.trendingStickers(apiKey = apiKey, limit = limit)
                isSticker -> apiService.searchStickers(apiKey = apiKey, query = cleanQuery, limit = limit)
                cleanQuery.isEmpty() -> apiService.trendingGifs(apiKey = apiKey, limit = limit)
                else -> apiService.searchGifs(apiKey = apiKey, query = cleanQuery, limit = limit)
            }
            if (!response.isSuccessful) {
                val msg = when (response.code()) {
                    401, 403 -> "Giphy API rejected the key (HTTP ${response.code()}). Verify GIPHY_API_KEY in AI Studio Secrets."
                    429 -> "Giphy API rate limit reached (HTTP 429). Please retry in a moment."
                    else -> "Giphy request failed (HTTP ${response.code()})."
                }
                throw IllegalStateException(msg)
            }
            val body = response.body() ?: return@runCatching emptyList()
            mapDtosToItems(body.data, isSticker)
        }
    }

    suspend fun fetchPreviewGifBytes(url: String): ByteArray? = withContext(Dispatchers.IO) {
        runCatching {
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", USER_AGENT)
                .build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use null
                resp.body?.bytes()
            }
        }.getOrNull()
    }

    suspend fun downloadGifToLibrary(
        context: Context,
        item: GiphyMediaItem,
        onProgress: (Float) -> Unit = {}
    ): Result<DownloadedGiphyAsset> = withContext(Dispatchers.IO) {
        runCatching {
            onProgress(0.1f)
            val appCtx = context.applicationContext
            val dir = File(appCtx.filesDir, "giphy_media").apply { mkdirs() }
            val prefix = if (item.isSticker) "stk" else "gif"
            val safeId = item.id.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").ifBlank { "item" }
            val outFile = File(dir, "giphy_${prefix}_$safeId.gif")

            if (!outFile.exists() || outFile.length() < 64L) {
                val urlToFetch = item.fullGifUrl.ifBlank { item.previewGifUrl }
                require(urlToFetch.startsWith("http")) { "Invalid Giphy media URL." }
                val req = Request.Builder()
                    .url(urlToFetch)
                    .header("User-Agent", USER_AGENT)
                    .build()
                httpClient.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) {
                        throw IllegalStateException("Failed to download GIF (HTTP ${resp.code})")
                    }
                    val body = resp.body ?: throw IllegalStateException("Empty Giphy download body")
                    val total = body.contentLength()
                    body.byteStream().use { input ->
                        FileOutputStream(outFile).use { output ->
                            val buf = ByteArray(8192)
                            var copied = 0L
                            while (true) {
                                val read = input.read(buf)
                                if (read <= 0) break
                                output.write(buf, 0, read)
                                copied += read
                                if (total > 0L) {
                                    onProgress((0.1f + 0.85f * (copied.toFloat() / total.toFloat())).coerceIn(0.1f, 0.95f))
                                }
                            }
                            output.flush()
                        }
                    }
                }
            }

            onProgress(0.96f)
            val parsedMeta = runCatching {
                GifFrameDecoder.parseMetadata(outFile.readBytes())
            }.getOrNull()
            val clipDurMs = ((parsedMeta?.totalDurationMs ?: 3000L).coerceAtLeast(1500L))
                .coerceAtMost(12_000L)

            val registeredUri = DeviceMediaScanner.registerExternalFileInStudioLibrary(
                context = appCtx,
                file = outFile,
                mimeType = "image/gif",
                title = item.title.ifBlank { if (item.isSticker) "Giphy Sticker" else "Giphy GIF" }
            ).toString()

            onProgress(1.0f)
            DownloadedGiphyAsset(
                uriString = registeredUri,
                file = outFile,
                durationMs = clipDurMs
            )
        }
    }

    companion object {
        const val BASE_URL = "https://api.giphy.com/"
        const val USER_AGENT = "SupernovaVideoEditor/1.0 (Android)"
        const val MISSING_KEY_MESSAGE =
            "Giphy library requires GIPHY_API_KEY in AI Studio Secrets panel."

        fun mapDtosToItems(dtos: List<GiphyGifDto>, isSticker: Boolean): List<GiphyMediaItem> {
            return dtos.mapNotNull { dto ->
                if (dto.id.isBlank()) return@mapNotNull null
                val imgs = dto.images ?: return@mapNotNull null
                val preview = imgs.fixedWidthSmall?.url
                    ?: imgs.fixedWidth?.url
                    ?: imgs.downsized?.url
                    ?: imgs.original?.url
                    ?: return@mapNotNull null
                val full = imgs.fixedWidth?.url
                    ?: imgs.downsized?.url
                    ?: imgs.original?.url
                    ?: preview
                val still = imgs.fixedWidthStill?.url ?: preview
                val w = (imgs.fixedWidth?.width ?: imgs.original?.width)?.toIntOrNull() ?: 240
                val h = (imgs.fixedWidth?.height ?: imgs.original?.height)?.toIntOrNull() ?: 240
                GiphyMediaItem(
                    id = dto.id,
                    title = dto.title.ifBlank { if (isSticker) "Giphy Sticker" else "Giphy GIF" },
                    isSticker = isSticker,
                    previewGifUrl = preview,
                    fullGifUrl = full,
                    stillUrl = still,
                    width = w,
                    height = h,
                    username = dto.username
                )
            }
        }

        private fun defaultHttpClient(): OkHttpClient {
            return OkHttpClient.Builder()
                .connectTimeout(12, TimeUnit.SECONDS)
                .readTimeout(18, TimeUnit.SECONDS)
                .followRedirects(true)
                .build()
        }
    }
}
