package com.kidgamer0022.supernova.engine

import android.content.Context
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import android.os.Build
import android.webkit.MimeTypeMap
import com.kidgamer0022.supernova.model.ClipItem
import com.kidgamer0022.supernova.model.ClipType
import com.kidgamer0022.supernova.model.Project
import com.kidgamer0022.supernova.model.TrackType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.Locale
import kotlin.math.min

data class ExtractedAudioPayload(
    val bytes: ByteArray,
    val mimeType: String,
    val sourceLabel: String,
    val clipStartTimeMs: Long,
    val durationMs: Long
)

object AudioExtractor {
    private const val TARGET_SAMPLE_RATE = 16_000
    private const val MAX_INLINE_AUDIO_BYTES = 14 * 1024 * 1024 // Safe margin under 20 MB Gemini limit
    private const val MAX_DIRECT_AUDIO_BYTES = 12 * 1024 * 1024
    private const val MAX_DECODE_MS = 360_000L

    private val DIRECT_AUDIO_MIMES = mapOf(
        "mp3" to "audio/mpeg",
        "wav" to "audio/wav",
        "m4a" to "audio/mp4",
        "aac" to "audio/aac",
        "ogg" to "audio/ogg",
        "flac" to "audio/flac"
    )

    suspend fun extractProjectAudioForAi(
        context: Context,
        project: Project,
        preferredClipId: String? = null
    ): ExtractedAudioPayload = withContext(Dispatchers.IO) {
        val candidates = collectAudibleCandidates(project, preferredClipId)
        if (candidates.isEmpty()) {
            throw IllegalStateException(
                "Add an audio clip or video with sound first to detect speech for Auto Captions."
            )
        }

        val appCtx = context.applicationContext ?: context
        var lastFailure: Throwable? = null

        for (clip in candidates) {
            val uriStr = clip.mediaUri ?: continue
            val attempt = runCatching {
                extractClipAudio(appCtx, clip, uriStr)
            }
            attempt.getOrNull()?.let { return@withContext it }
            lastFailure = attempt.exceptionOrNull()
        }

        val detail = lastFailure?.message?.takeIf { it.isNotBlank() }
        throw IllegalStateException(
            detail ?: "Selected clips contain no decodable audio track for AI caption detection."
        )
    }

    private fun collectAudibleCandidates(
        project: Project,
        preferredClipId: String?
    ): List<ClipItem> {
        val allAudio = project.tracks
            .filter { !it.isMuted && it.type == TrackType.AUDIO }
            .flatMap { it.clips }
            .filter { !it.mediaUri.isNullOrBlank() && it.volume > 0.01f }
            .sortedBy { it.startTimeMs }

        val audibleVideo = project.tracks
            .filter { !it.isMuted && (it.type == TrackType.MAIN_VIDEO || it.type == TrackType.OVERLAY) }
            .flatMap { it.clips }
            .filter {
                it.type == ClipType.VIDEO_SAMPLE &&
                    !it.mediaUri.isNullOrBlank() &&
                    it.volume > 0.05f
            }
            .sortedBy { it.startTimeMs }

        val ordered = mutableListOf<ClipItem>()
        val preferred = preferredClipId?.let { id ->
            (allAudio + audibleVideo).firstOrNull { it.id == id }
        }
        if (preferred != null) ordered += preferred
        allAudio.forEach { if (it.id != preferred?.id) ordered += it }
        audibleVideo.forEach { if (it.id != preferred?.id) ordered += it }
        return ordered
    }

    private fun extractClipAudio(
        context: Context,
        clip: ClipItem,
        uriStr: String
    ): ExtractedAudioPayload {
        val parsedUri = Uri.parse(uriStr)

        // 1. Fast path for compact audio-only clips (avoid unnecessary re-encoding)
        if (clip.type == ClipType.AUDIO) {
            val direct = tryReadDirectCompactAudio(context, parsedUri, clip)
            if (direct != null) return direct
        }

        // 2. Decode any video/audio stream to compact 16 kHz mono 16-bit WAV
        val pcmSamples = decodeToMono16kPcm(context, parsedUri)
        if (pcmSamples.isEmpty()) {
            throw IllegalStateException("'${clip.title}' has no decodable audio track.")
        }

        val maxPcmBytes = MAX_INLINE_AUDIO_BYTES - 44
        val rawByteLen = min(pcmSamples.size * 2, maxPcmBytes) and -2
        val wavBytes = encodeWav16kMono(pcmSamples, rawByteLen / 2)
        return ExtractedAudioPayload(
            bytes = wavBytes,
            mimeType = "audio/wav",
            sourceLabel = clip.title,
            clipStartTimeMs = clip.startTimeMs,
            durationMs = ((rawByteLen / 2) * 1000L) / TARGET_SAMPLE_RATE
        )
    }

    private fun tryReadDirectCompactAudio(
        context: Context,
        uri: Uri,
        clip: ClipItem
    ): ExtractedAudioPayload? {
        val resolverMime = runCatching { context.contentResolver.getType(uri) }.getOrNull().orEmpty()
        val ext = uri.toString().substringBefore('?').substringAfterLast('.', "").lowercase(Locale.US)
        val mime = when {
            resolverMime.startsWith("audio/") -> resolverMime
            ext in DIRECT_AUDIO_MIMES -> DIRECT_AUDIO_MIMES[ext]!!
            else -> MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext)
                ?.takeIf { it.startsWith("audio/") } ?: return null
        }

        val bytes = runCatching {
            val input = if (uri.scheme == "file" && !uri.path.isNullOrBlank()) {
                File(uri.path!!).inputStream()
            } else {
                context.contentResolver.openInputStream(uri)
            } ?: return null

            input.use { stream ->
                val out = ByteArrayOutputStream()
                val buf = ByteArray(16 * 1024)
                var total = 0
                while (true) {
                    val read = stream.read(buf)
                    if (read <= 0) break
                    total += read
                    if (total > MAX_DIRECT_AUDIO_BYTES) return null
                    out.write(buf, 0, read)
                }
                out.toByteArray()
            }
        }.getOrNull() ?: return null

        if (bytes.size < 256) return null
        return ExtractedAudioPayload(
            bytes = bytes,
            mimeType = mime,
            sourceLabel = clip.title,
            clipStartTimeMs = clip.startTimeMs,
            durationMs = clip.durationMs
        )
    }

    private fun decodeToMono16kPcm(context: Context, uri: Uri): ShortArray {
        val extractor = MediaExtractor()
        var codec: MediaCodec? = null
        try {
            if (uri.scheme == "file" && !uri.path.isNullOrBlank()) {
                extractor.setDataSource(uri.path!!)
            } else {
                extractor.setDataSource(context, uri, null)
            }

            var audioTrackIndex = -1
            var audioFormat: MediaFormat? = null
            for (i in 0 until extractor.trackCount) {
                val fmt = extractor.getTrackFormat(i)
                val mime = fmt.getString(MediaFormat.KEY_MIME).orEmpty()
                if (mime.startsWith("audio/")) {
                    audioTrackIndex = i
                    audioFormat = fmt
                    break
                }
            }
            if (audioTrackIndex < 0 || audioFormat == null) {
                return ShortArray(0)
            }

            extractor.selectTrack(audioTrackIndex)
            val mime = audioFormat.getString(MediaFormat.KEY_MIME)!!
            var srcSampleRate = audioFormat.getIntegerOrDefault(MediaFormat.KEY_SAMPLE_RATE, 44_100)
            var srcChannels = audioFormat.getIntegerOrDefault(MediaFormat.KEY_CHANNEL_COUNT, 1)

            codec = MediaCodec.createDecoderByType(mime)
            codec.configure(audioFormat, null, null, 0)
            codec.start()

            val bufferInfo = MediaCodec.BufferInfo()
            val maxOutSamples = (MAX_INLINE_AUDIO_BYTES - 44) / 2
            val outSamples = ArrayList<Short>(min(maxOutSamples, 320_000))
            var sawInputEos = false
            var sawOutputEos = false
            var resamplePhase = 0.0

            while (!sawOutputEos && outSamples.size < maxOutSamples) {
                if (!sawInputEos) {
                    val inIdx = codec.dequeueInputBuffer(10_000L)
                    if (inIdx >= 0) {
                        val inBuf = codec.getInputBuffer(inIdx)
                        val sampleSize = if (inBuf != null) extractor.readSampleData(inBuf, 0) else -1
                        val ptsUs = extractor.sampleTime
                        if (sampleSize < 0 || ptsUs > MAX_DECODE_MS * 1000L) {
                            codec.queueInputBuffer(inIdx, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                            sawInputEos = true
                        } else {
                            codec.queueInputBuffer(inIdx, 0, sampleSize, ptsUs, 0)
                            extractor.advance()
                        }
                    }
                }

                val outIdx = codec.dequeueOutputBuffer(bufferInfo, 10_000L)
                when {
                    outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                        val newFmt = codec.outputFormat
                        srcSampleRate = newFmt.getIntegerOrDefault(MediaFormat.KEY_SAMPLE_RATE, srcSampleRate)
                        srcChannels = newFmt.getIntegerOrDefault(MediaFormat.KEY_CHANNEL_COUNT, srcChannels)
                    }
                    outIdx >= 0 -> {
                        val outBuf = codec.getOutputBuffer(outIdx)
                        if (outBuf != null && bufferInfo.size > 0) {
                            outBuf.position(bufferInfo.offset)
                            outBuf.limit(bufferInfo.offset + bufferInfo.size)
                            val pcmEncoding = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                                runCatching {
                                    codec.outputFormat.getInteger(MediaFormat.KEY_PCM_ENCODING)
                                }.getOrDefault(android.media.AudioFormat.ENCODING_PCM_16BIT)
                            } else {
                                android.media.AudioFormat.ENCODING_PCM_16BIT
                            }

                            val monoFrame = extractMonoSamples(
                                buffer = outBuf,
                                byteCount = bufferInfo.size,
                                channels = srcChannels.coerceAtLeast(1),
                                isFloatPcm = pcmEncoding == android.media.AudioFormat.ENCODING_PCM_FLOAT
                            )
                            if (monoFrame.isNotEmpty()) {
                                val step = srcSampleRate.toDouble() / TARGET_SAMPLE_RATE.toDouble()
                                var pos = resamplePhase
                                while (pos < monoFrame.size && outSamples.size < maxOutSamples) {
                                    val i0 = pos.toInt().coerceIn(0, monoFrame.lastIndex)
                                    val i1 = min(i0 + 1, monoFrame.lastIndex)
                                    val frac = (pos - i0).toFloat()
                                    val interp = monoFrame[i0] + (monoFrame[i1] - monoFrame[i0]) * frac
                                    outSamples.add(interp.toInt().coerceIn(-32768, 32767).toShort())
                                    pos += step
                                }
                                resamplePhase = pos - monoFrame.size
                            }
                        }
                        codec.releaseOutputBuffer(outIdx, false)
                        if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                            sawOutputEos = true
                        }
                    }
                }
            }
            return outSamples.toShortArray()
        } finally {
            runCatching { codec?.stop() }
            runCatching { codec?.release() }
            runCatching { extractor.release() }
        }
    }

    private fun extractMonoSamples(
        buffer: ByteBuffer,
        byteCount: Int,
        channels: Int,
        isFloatPcm: Boolean
    ): FloatArray {
        val dup = buffer.slice().order(ByteOrder.LITTLE_ENDIAN)
        if (isFloatPcm) {
            val floatCount = byteCount / 4
            val frameCount = floatCount / channels
            val out = FloatArray(frameCount)
            for (f in 0 until frameCount) {
                var sum = 0f
                for (c in 0 until channels) {
                    sum += dup.float * 32767f
                }
                out[f] = (sum / channels).coerceIn(-32768f, 32767f)
            }
            return out
        }
        val shortCount = byteCount / 2
        val frameCount = shortCount / channels
        val out = FloatArray(frameCount)
        for (f in 0 until frameCount) {
            var sum = 0f
            for (c in 0 until channels) {
                sum += dup.short.toFloat()
            }
            out[f] = sum / channels
        }
        return out
    }

    private fun MediaFormat.getIntegerOrDefault(key: String, defaultVal: Int): Int {
        return if (containsKey(key)) getInteger(key) else defaultVal
    }

    internal fun encodeWav16kMono(samples: ShortArray, sampleCount: Int = samples.size): ByteArray {
        val count = min(sampleCount, samples.size).coerceAtLeast(0)
        val dataSize = count * 2
        val totalSize = 44 + dataSize
        val buf = ByteBuffer.allocate(totalSize).order(ByteOrder.LITTLE_ENDIAN)

        buf.put("RIFF".toByteArray(Charsets.US_ASCII))
        buf.putInt(36 + dataSize)
        buf.put("WAVE".toByteArray(Charsets.US_ASCII))
        buf.put("fmt ".toByteArray(Charsets.US_ASCII))
        buf.putInt(16) // PCM subchunk size
        buf.putShort(1) // PCM format
        buf.putShort(1) // Mono
        buf.putInt(TARGET_SAMPLE_RATE)
        buf.putInt(TARGET_SAMPLE_RATE * 2)
        buf.putShort(2) // Block align
        buf.putShort(16) // Bits per sample
        buf.put("data".toByteArray(Charsets.US_ASCII))
        buf.putInt(dataSize)
        for (i in 0 until count) {
            buf.putShort(samples[i])
        }
        return buf.array()
    }
}
