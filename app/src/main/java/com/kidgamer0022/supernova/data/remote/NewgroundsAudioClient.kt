package com.kidgamer0022.supernova.data.remote

import android.content.Context
import android.net.Uri
import android.text.Html
import com.kidgamer0022.supernova.data.DeviceMediaScanner
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.net.URLEncoder
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.abs

data class NewgroundsTrack(
    val id: String,
    val title: String,
    val artist: String,
    val genre: String,
    val durationSec: Int,
    val listensLabel: String,
    val listenUrl: String,
    val audioUrl: String? = null,
    val accentColorHex: Long = 0xFFFFB020L
)

class NewgroundsAudioClient(
    private val httpClient: OkHttpClient = defaultClient()
) {
    suspend fun browseOrSearch(query: String): Result<List<NewgroundsTrack>> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanQuery = query.trim()
            val urlsToTry = if (cleanQuery.isEmpty()) {
                listOf(
                    "https://www.newgrounds.com/audio/browse",
                    "https://www.newgrounds.com/audio"
                )
            } else {
                val encoded = URLEncoder.encode(cleanQuery, "UTF-8")
                listOf(
                    "https://www.newgrounds.com/search/conduct/audio?terms=$encoded",
                    "https://www.newgrounds.com/audio/browse?terms=$encoded"
                )
            }

            var lastError: Throwable? = null
            for (url in urlsToTry) {
                val htmlAttempt = runCatching { fetchText(url) }
                val html = htmlAttempt.getOrNull()
                if (html != null) {
                    val parsed = parseTracksFromHtml(html)
                    if (parsed.isNotEmpty()) {
                        return@runCatching parsed
                    }
                } else {
                    lastError = htmlAttempt.exceptionOrNull()
                }
            }
            if (lastError != null) throw lastError
            emptyList()
        }
    }

    suspend fun resolveAudioStreamUrl(listenUrl: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val normalizedUrl = if (listenUrl.startsWith("http")) {
                listenUrl
            } else {
                "https://www.newgrounds.com/${listenUrl.trimStart('/')}"
            }
            val html = fetchText(normalizedUrl)
            extractAudioUrlFromListenHtml(html)
                ?: throw IllegalStateException("Could not find downloadable audio stream on Newgrounds page.")
        }
    }

    suspend fun downloadTrack(
        context: Context,
        track: NewgroundsTrack,
        onProgress: (Float) -> Unit = {}
    ): Result<Pair<File, String>> = withContext(Dispatchers.IO) {
        runCatching {
            onProgress(0.05f)
            val streamUrl = track.audioUrl?.takeIf { it.startsWith("http") }
                ?: resolveAudioStreamUrl(track.listenUrl).getOrThrow()

            val dir = File(context.applicationContext.filesDir, "newgrounds_audio").apply { mkdirs() }
            val ext = streamUrl.substringBefore('?').substringAfterLast('.', "mp3")
                .lowercase(Locale.US)
                .takeIf { it in setOf("mp3", "m4a", "wav", "ogg", "aac") }
                ?: "mp3"
            val safeName = track.title
                .replace(Regex("[^a-zA-Z0-9._\\- ]"), "_")
                .trim()
                .ifBlank { "ng_${track.id}" }
                .take(48)
            val outFile = File(dir, "ng_${track.id}_${safeName.replace(' ', '_')}.$ext")
            val tmpFile = File(dir, "${outFile.name}.tmp")

            val req = Request.Builder()
                .url(streamUrl)
                .header("User-Agent", USER_AGENT)
                .header("Referer", track.listenUrl)
                .get()
                .build()

            httpClient.newCall(req).execute().use { response ->
                if (!response.isSuccessful) {
                    throw IllegalStateException("Newgrounds audio download failed (HTTP ${response.code}).")
                }
                val body = response.body ?: throw IllegalStateException("Empty Newgrounds audio stream.")
                val total = body.contentLength()
                body.byteStream().use { input ->
                    FileOutputStream(tmpFile).use { fos ->
                        val buf = ByteArray(16 * 1024)
                        var copied = 0L
                        while (true) {
                            val read = input.read(buf)
                            if (read <= 0) break
                            fos.write(buf, 0, read)
                            copied += read
                            if (total > 0L) {
                                onProgress((copied.toFloat() / total.toFloat()).coerceIn(0.1f, 0.96f))
                            } else {
                                onProgress(0.6f)
                            }
                        }
                        fos.flush()
                    }
                }
            }

            if (outFile.exists()) outFile.delete()
            if (!tmpFile.renameTo(outFile)) {
                tmpFile.copyTo(outFile, overwrite = true)
                tmpFile.delete()
            }

            val mime = when (ext) {
                "wav" -> "audio/wav"
                "m4a" -> "audio/mp4"
                "ogg" -> "audio/ogg"
                "aac" -> "audio/aac"
                else -> "audio/mpeg"
            }
            DeviceMediaScanner.registerExternalFileInStudioLibrary(
                context = context.applicationContext,
                file = outFile,
                mimeType = mime,
                title = "${track.title} - ${track.artist}"
            )
            onProgress(1f)
            outFile to Uri.fromFile(outFile).toString()
        }
    }

    private fun fetchText(url: String): String {
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", USER_AGENT)
            .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
            .get()
            .build()
        httpClient.newCall(req).execute().use { response ->
            if (!response.isSuccessful) {
                throw IllegalStateException("Newgrounds request failed with HTTP ${response.code}.")
            }
            return response.body?.string().orEmpty()
        }
    }

    companion object {
        private const val USER_AGENT =
            "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36"

        private val CARD_ACCENTS = listOf(
            0xFFFFB020L,
            0xFFFF6D00L,
            0xFF00E5FFL,
            0xFF10E878L,
            0xFFD580FFL,
            0xFFFF4D6DL
        )

        private val LISTEN_ANCHOR_REGEX = Regex(
            pattern = """<a\s+[^>]*href=["']((?:https?://www\.newgrounds\.com)?/audio/listen/(\d+))["'][^>]*>(.*?)</a>""",
            options = setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)
        )

        private val NG_AUDIO_URL_REGEX = Regex(
            pattern = """https?:\\?/\\?/audio\.ngfiles\.com\\?/[^"'\s<>\\]+?\.(?:mp3|m4a|wav|ogg|aac)(?:\?[^"'\s<>\\]*)?""",
            options = setOf(RegexOption.IGNORE_CASE)
        )

        private val BY_ARTIST_REGEX = Regex(
            pattern = """by\s*<a[^>]*>([^<]{1,64})</a>|class=["'][^"']*detail-description[^"']*["'][^>]*>([^<]{1,80})<""",
            options = setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)
        )

        private val AUTHOR_DATA_REGEX = Regex(
            pattern = """data-author=["']([^"']+)["']""",
            options = setOf(RegexOption.IGNORE_CASE)
        )

        internal fun parseTracksFromHtml(html: String): List<NewgroundsTrack> {
            if (html.isBlank()) return emptyList()
            val results = linkedMapOf<String, NewgroundsTrack>()
            val matches = LISTEN_ANCHOR_REGEX.findAll(html).toList()

            for (match in matches) {
                val rawHref = match.groupValues[1]
                val trackId = match.groupValues[2]
                if (trackId.isBlank()) continue
                val innerHtml = match.groupValues[3]
                val cleanTitle = stripHtml(innerHtml)
                    .lineSequence()
                    .map { it.trim() }
                    .firstOrNull { it.isNotBlank() && !it.startsWith("Listen", ignoreCase = true) }
                    .orEmpty()
                if (cleanTitle.length < 2) continue

                val contextWindowStart = (match.range.first - 200).coerceAtLeast(0)
                val contextWindowEnd = (match.range.last + 420).coerceAtMost(html.length)
                val snippet = html.substring(contextWindowStart, contextWindowEnd)

                val artist = AUTHOR_DATA_REGEX.find(snippet)?.groupValues?.getOrNull(1)?.let(::stripHtml)
                    ?: BY_ARTIST_REGEX.find(snippet)?.let { m ->
                        stripHtml(m.groupValues[1].ifBlank { m.groupValues[2] })
                    }?.takeIf { it.isNotBlank() }
                    ?: "Newgrounds Creator"

                val genreMatch = Regex("""(?:genre|tag)[^"']*["'][^>]*>([^<]{2,32})<""", RegexOption.IGNORE_CASE)
                    .find(snippet)?.groupValues?.getOrNull(1)?.let(::stripHtml)
                    ?: "Audio Portal"

                val durSec = Regex("""(\d{1,2}):(\d{2})""").find(snippet)?.let { durM ->
                    val mins = durM.groupValues[1].toIntOrNull() ?: 0
                    val secs = durM.groupValues[2].toIntOrNull() ?: 0
                    (mins * 60 + secs).coerceIn(5, 3600)
                } ?: 120

                val listenUrl = if (rawHref.startsWith("http")) {
                    rawHref
                } else {
                    "https://www.newgrounds.com$rawHref"
                }

                if (!results.containsKey(trackId)) {
                    results[trackId] = NewgroundsTrack(
                        id = trackId,
                        title = cleanTitle.take(96),
                        artist = artist.take(64),
                        genre = genreMatch.take(32),
                        durationSec = durSec,
                        listensLabel = "Newgrounds #$trackId",
                        listenUrl = listenUrl,
                        audioUrl = null,
                        accentColorHex = CARD_ACCENTS[abs(trackId.hashCode()) % CARD_ACCENTS.size]
                    )
                } else if (results[trackId]?.artist == "Newgrounds Creator" && artist != "Newgrounds Creator") {
                    results[trackId] = results[trackId]!!.copy(artist = artist.take(64))
                }
                if (results.size >= 30) break
            }
            return results.values.toList()
        }

        internal fun extractAudioUrlFromListenHtml(html: String): String? {
            if (html.isBlank()) return null
            val unescaped = html.replace("\\/", "/")
            val match = NG_AUDIO_URL_REGEX.find(unescaped) ?: return null
            return match.value.replace("\\", "")
        }

        private fun stripHtml(raw: String): String {
            val noTags = raw.replace(Regex("<[^>]+>"), " ")
            return Html.fromHtml(noTags, Html.FROM_HTML_MODE_COMPACT)
                .toString()
                .replace(Regex("\\s+"), " ")
                .trim()
        }

        private fun defaultClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(45, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()
    }
}
