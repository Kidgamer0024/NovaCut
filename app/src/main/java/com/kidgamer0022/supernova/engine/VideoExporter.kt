package com.kidgamer0022.supernova.engine

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapShader
import android.graphics.Camera
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.ImageDecoder
import android.graphics.LightingColorFilter
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.media.MediaMuxer
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Log
import androidx.compose.ui.graphics.asAndroidPath
import androidx.core.content.FileProvider
import com.kidgamer0022.supernova.data.DeviceMediaScanner
import com.kidgamer0022.supernova.model.AspectRatio
import com.kidgamer0022.supernova.model.ClipBlendMode
import com.kidgamer0022.supernova.model.ClipItem
import com.kidgamer0022.supernova.model.ClipType
import com.kidgamer0022.supernova.model.EffectKernel
import com.kidgamer0022.supernova.model.ExportResolution
import com.kidgamer0022.supernova.model.FrameRate
import com.kidgamer0022.supernova.model.LightConfig
import com.kidgamer0022.supernova.model.LightType
import com.kidgamer0022.supernova.model.Model3DConfig
import com.kidgamer0022.supernova.model.Project
import com.kidgamer0022.supernova.model.RenderMode3D
import com.kidgamer0022.supernova.model.ShapeType
import com.kidgamer0022.supernova.model.StickerConfig
import com.kidgamer0022.supernova.model.TrackType
import com.kidgamer0022.supernova.model.TransitionType
import com.kidgamer0022.supernova.model.Vec3
import com.kidgamer0022.supernova.model.VideoEffect
import com.kidgamer0022.supernova.ui.components.StickerRenderer
import com.kidgamer0022.supernova.ui.components.TextStyleRegistry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

data class ExportedVideoResult(
    val localFile: File,
    val shareUri: Uri,
    val galleryUri: Uri?,
    val displayLocation: String,
    val width: Int,
    val height: Int,
    val fileSizeBytes: Long,
    val totalFrames: Int
)

object VideoExporter {
    private const val TAG = "VideoExporter"
    private const val MIME_AVC = MediaFormat.MIMETYPE_VIDEO_AVC

    fun computeExportDimensions(
        aspectRatio: AspectRatio,
        resolution: ExportResolution
    ): Pair<Int, Int> {
        val ratio = aspectRatio.ratioFloat.coerceAtLeast(0.1f)
        val shortEdge = when (resolution) {
            ExportResolution.HD_720P -> 720
            ExportResolution.FHD_1080P -> 1080
            ExportResolution.UHD_4K -> 2160
        }
        val (rawW, rawH) = if (ratio >= 1f) {
            val h = shortEdge
            val w = (shortEdge * ratio).roundToInt()
            w to h
        } else {
            val w = shortEdge
            val h = (shortEdge / ratio).roundToInt()
            w to h
        }
        val evenW = (rawW / 2) * 2
        val evenH = (rawH / 2) * 2
        return evenW.coerceAtLeast(320) to evenH.coerceAtLeast(320)
    }

    fun sanitizeFileName(rawTitle: String): String {
        val cleaned = rawTitle.trim().replace(Regex("[^a-zA-Z0-9._-]+"), "_")
            .trim('_', '-', '.')
        return cleaned.ifBlank { "NovaCut_Export" }.take(64)
    }

    suspend fun exportProjectToMp4(
        context: Context,
        project: Project,
        resolution: ExportResolution,
        frameRate: FrameRate,
        bitrateMbpsOverride: Float? = null,
        onProgress: (progress: Float, currentFrame: Int, totalFrames: Int) -> Unit
    ): ExportedVideoResult = withContext(Dispatchers.IO) {
        val appContext = context.applicationContext
        val exportsDir = File(appContext.cacheDir, "exports").apply { mkdirs() }
        val safeName = sanitizeFileName(project.title)
        val fileName = "${safeName}_${System.currentTimeMillis()}.mp4"
        val outFile = File(exportsDir, fileName)

        val durationMs = project.durationMs.coerceAtLeast(1000L)
        val fps = frameRate.fps.coerceIn(15, 60)
        val totalFrames = max(1, ((durationMs / 1000f) * fps).roundToInt())
        val effectiveBitrate = (bitrateMbpsOverride ?: resolution.bitrateMbps).coerceIn(2f, 60f)

        val bitmapCache = preloadClipBitmaps(appContext, project)
        val retrieverCache = preloadVideoRetrievers(appContext, project)
        val gifCache = preloadGifSequences(appContext, project)

        try {
            val (targetW, targetH) = computeExportDimensions(project.aspectRatio, resolution)
            val encodeDimensions = try {
                encodeFramesToFile(
                    context = appContext,
                    project = project,
                    bitmapCache = bitmapCache,
                    retrieverCache = retrieverCache,
                    gifCache = gifCache,
                    outFile = outFile,
                    width = targetW,
                    height = targetH,
                    fps = fps,
                    bitrateMbps = effectiveBitrate,
                    totalFrames = totalFrames,
                    onProgress = onProgress
                )
                targetW to targetH
            } catch (primaryError: Exception) {
                if (resolution == ExportResolution.UHD_4K) {
                    Log.w(TAG, "4K encoder failed (${primaryError.message}), falling back to 1080p", primaryError)
                    outFile.delete()
                    val (fallbackW, fallbackH) = computeExportDimensions(project.aspectRatio, ExportResolution.FHD_1080P)
                    encodeFramesToFile(
                        context = appContext,
                        project = project,
                        bitmapCache = bitmapCache,
                        retrieverCache = retrieverCache,
                        gifCache = gifCache,
                        outFile = outFile,
                        width = fallbackW,
                        height = fallbackH,
                        fps = fps,
                        bitrateMbps = bitrateMbpsOverride ?: ExportResolution.FHD_1080P.bitrateMbps,
                        totalFrames = totalFrames,
                        onProgress = onProgress
                    )
                    fallbackW to fallbackH
                } else {
                    throw primaryError
                }
            }

            val galleryResult = saveToMediaStoreGallery(appContext, outFile, "${safeName}.mp4")
            val shareUri = galleryResult.first ?: FileProvider.getUriForFile(
                appContext,
                "${appContext.packageName}.fileprovider",
                outFile
            )

            ExportedVideoResult(
                localFile = outFile,
                shareUri = shareUri,
                galleryUri = galleryResult.first,
                displayLocation = galleryResult.second,
                width = encodeDimensions.first,
                height = encodeDimensions.second,
                fileSizeBytes = outFile.length(),
                totalFrames = totalFrames
            )
        } finally {
            bitmapCache.values.forEach { bmp ->
                if (!bmp.isRecycled) bmp.recycle()
            }
            retrieverCache.values.forEach { ret ->
                runCatching { ret.release() }
            }
        }
    }

    private suspend fun encodeFramesToFile(
        context: Context,
        project: Project,
        bitmapCache: Map<String, Bitmap>,
        retrieverCache: Map<String, MediaMetadataRetriever>,
        gifCache: Map<String, DecodedGifSequence>,
        outFile: File,
        width: Int,
        height: Int,
        fps: Int,
        bitrateMbps: Float,
        totalFrames: Int,
        onProgress: (Float, Int, Int) -> Unit
    ) {
        val format = MediaFormat.createVideoFormat(MIME_AVC, width, height).apply {
            setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface)
            setInteger(MediaFormat.KEY_BIT_RATE, (bitrateMbps * 1_000_000f).roundToInt().coerceAtLeast(1_500_000))
            setInteger(MediaFormat.KEY_FRAME_RATE, fps)
            setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
        }

        val codec = MediaCodec.createEncoderByType(MIME_AVC)
        codec.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
        val inputSurface = codec.createInputSurface()
        codec.start()

        val muxer = MediaMuxer(outFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
        var trackIndex = -1
        var muxerStarted = false
        val bufferInfo = MediaCodec.BufferInfo()
        val frameDurationUs = 1_000_000L / fps
        var lastPtsUs = -frameDurationUs
        var encodedFrameIndex = 0L

        var fallbackBitmap: Bitmap? = null
        var fallbackCanvas: Canvas? = null
        val surfaceBlitPaint = Paint(Paint.FILTER_BITMAP_FLAG)
        var useHardwareSurfaceCanvas = android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.M

        fun drainEncoder(endOfStream: Boolean) {
            if (endOfStream) {
                codec.signalEndOfInputStream()
            }
            val timeoutUs = if (endOfStream) 10_000L else 0L
            while (true) {
                val outputIndex = codec.dequeueOutputBuffer(bufferInfo, timeoutUs)
                when {
                    outputIndex == MediaCodec.INFO_TRY_AGAIN_LATER -> {
                        if (!endOfStream) break
                    }
                    outputIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                        if (!muxerStarted) {
                            trackIndex = muxer.addTrack(codec.outputFormat)
                            muxer.start()
                            muxerStarted = true
                        }
                    }
                    outputIndex >= 0 -> {
                        val encodedData = codec.getOutputBuffer(outputIndex)
                        if (encodedData != null) {
                            if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) != 0) {
                                bufferInfo.size = 0
                            }
                            if (bufferInfo.size > 0 && muxerStarted) {
                                encodedData.position(bufferInfo.offset)
                                encodedData.limit(bufferInfo.offset + bufferInfo.size)
                                val pts = encodedFrameIndex * frameDurationUs
                                bufferInfo.presentationTimeUs = if (pts <= lastPtsUs) lastPtsUs + frameDurationUs else pts
                                lastPtsUs = bufferInfo.presentationTimeUs
                                encodedFrameIndex++
                                muxer.writeSampleData(trackIndex, encodedData, bufferInfo)
                            }
                        }
                        codec.releaseOutputBuffer(outputIndex, false)
                        if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                            break
                        }
                    }
                }
            }
        }

        try {
            val renderContext = currentCoroutineContext()
            for (frameIdx in 0 until totalFrames) {
                renderContext.ensureActive()
                val timeMs = ((frameIdx.toLong() * 1000L) / fps).coerceAtMost(project.durationMs)

                var renderedOnHardwareCanvas = false
                if (useHardwareSurfaceCanvas) {
                    val hwCanvas = runCatching { inputSurface.lockHardwareCanvas() }.getOrNull()
                    if (hwCanvas != null) {
                        try {
                            renderProjectFrame(context, hwCanvas, project, bitmapCache, retrieverCache, gifCache, timeMs, width, height)
                            renderedOnHardwareCanvas = true
                        } finally {
                            inputSurface.unlockCanvasAndPost(hwCanvas)
                        }
                    } else {
                        useHardwareSurfaceCanvas = false
                    }
                }

                if (!renderedOnHardwareCanvas) {
                    val bmp = fallbackBitmap ?: Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).also {
                        fallbackBitmap = it
                        fallbackCanvas = Canvas(it)
                    }
                    val fCanvas = fallbackCanvas!!
                    renderProjectFrame(context, fCanvas, project, bitmapCache, retrieverCache, gifCache, timeMs, width, height)
                    val surfaceCanvas = inputSurface.lockCanvas(null)
                    try {
                        surfaceCanvas.drawBitmap(bmp, 0f, 0f, surfaceBlitPaint)
                    } finally {
                        inputSurface.unlockCanvasAndPost(surfaceCanvas)
                    }
                }
                drainEncoder(endOfStream = false)

                val progress = (frameIdx + 1).toFloat() / totalFrames.toFloat()
                onProgress(progress, frameIdx + 1, totalFrames)
            }
            drainEncoder(endOfStream = true)
        } finally {
            fallbackBitmap?.let { if (!it.isRecycled) it.recycle() }
            runCatching { codec.stop() }
            runCatching { codec.release() }
            runCatching { inputSurface.release() }
            if (muxerStarted) {
                runCatching { muxer.stop() }
            }
            runCatching { muxer.release() }
        }
    }

    private fun renderProjectFrame(
        context: Context,
        canvas: Canvas,
        project: Project,
        bitmapCache: Map<String, Bitmap>,
        retrieverCache: Map<String, MediaMetadataRetriever>,
        gifCache: Map<String, DecodedGifSequence>,
        timeMs: Long,
        canvasW: Int,
        canvasH: Int
    ) {
        canvas.drawColor(Color.parseColor("#0A0A0F"))

        val activeClips = project.orderedVisualLayers(includeAudioTracks = false)
            .asSequence()
            .filter { it.track.isVisible && timeMs in it.clip.startTimeMs..it.clip.endTimeMs }
            .map { it.clip }
            .toList()

        val scaleRef = min(canvasW, canvasH) / 420f
        val activeCamera = KeyframeEvaluator.evaluateActiveCameraTransform(project, timeMs)
        if (activeCamera.isActive) {
            canvas.save()
            canvas.translate(canvasW / 2f, canvasH / 2f)
            canvas.rotate(-activeCamera.rollDegrees)
            canvas.scale(activeCamera.zoom, activeCamera.zoom)
            canvas.translate(-canvasW / 2f - activeCamera.panX * scaleRef, -canvasH / 2f - activeCamera.panY * scaleRef)
        }

        for (clip in activeClips) {
            if (clip.type == ClipType.AUDIO || clip.type == ClipType.NULL_OBJECT || clip.type == ClipType.CAMERA) continue
            val transform = KeyframeEvaluator.evaluateClipWorldTransform(clip, project, timeMs)
            val baseOpacity = transform.opacity.coerceIn(0f, 1f)
            if (baseOpacity <= 0.01f) continue

            val activeTr = KeyframeEvaluator.evaluateInTransition(clip, timeMs)
            val trType = activeTr?.first ?: TransitionType.NONE
            val trProg = activeTr?.second ?: 1f

            val trAlpha = when (trType) {
                TransitionType.CROSS_FADE -> trProg
                TransitionType.WHIP_PAN -> (trProg * 1.4f).coerceIn(0.25f, 1f)
                else -> 1f
            }
            val trOffsetX = when (trType) {
                TransitionType.SLIDE_LEFT -> (1f - trProg) * canvasW
                TransitionType.SLIDE_RIGHT -> -(1f - trProg) * canvasW
                TransitionType.WHIP_PAN -> (1f - trProg) * canvasW * 1.2f
                else -> 0f
            }
            val trOffsetY = when (trType) {
                TransitionType.SLIDE_UP -> (1f - trProg) * canvasH
                else -> 0f
            }
            val trScale = when (trType) {
                TransitionType.ZOOM_IN -> 0.45f + 0.55f * trProg
                TransitionType.ZOOM_OUT -> 1.55f - 0.55f * trProg
                else -> 1f
            }
            val wipeFraction = if (trType == TransitionType.WIPE_RIGHT) {
                trProg.coerceIn(0.02f, 1f)
            } else 1f

            val clipLocalMs = (timeMs - clip.startTimeMs).coerceAtLeast(0L)
            val (clipBoundW, clipBoundH) = when (clip.type) {
                ClipType.SHAPE, ClipType.STICKER -> (160f * scaleRef) to (160f * scaleRef)
                ClipType.MODEL_3D -> (min(canvasW, canvasH) * 0.72f) to (min(canvasW, canvasH) * 0.72f)
                ClipType.TEXT -> (canvasW * 0.78f) to (canvasH * 0.28f)
                else -> canvasW.toFloat() to canvasH.toFloat()
            }
            val fxMod = EffectCompositor.evaluateClipModulation(
                effects = clip.effects,
                clipLocalMs = clipLocalMs,
                globalTimeMs = timeMs,
                canvasW = clipBoundW,
                canvasH = clipBoundH,
                scaleRef = scaleRef
            )

            val cx = canvasW / 2f + transform.positionX * scaleRef + trOffsetX + fxMod.offsetX
            val cy = canvasH / 2f + transform.positionY * scaleRef + trOffsetY + fxMod.offsetY
            val pivX = transform.pivotX * scaleRef
            val pivY = transform.pivotY * scaleRef
            val zScale = KeyframeEvaluator.perspectiveScaleForZ(transform.positionZ)
            val sx = transform.scaleX * trScale * zScale * (if (transform.flipX) -1f else 1f) * fxMod.scaleXMult
            val sy = transform.scaleY * trScale * zScale * (if (transform.flipY) -1f else 1f) * fxMod.scaleYMult
            val rot = transform.rotation + fxMod.rotationDeg
            val skewTanX = kotlin.math.tan(Math.toRadians((transform.skewX + fxMod.skewXDeg).toDouble())).toFloat()
            val skewTanY = kotlin.math.tan(Math.toRadians(transform.skewY.toDouble())).toFloat()
            val clipGrading = KeyframeEvaluator.evaluateColorGrading(
                clip = clip,
                masterFallback = project.masterColorGrading,
                currentTimeMs = timeMs
            )
            val opacity = (baseOpacity * trAlpha * clipGrading.opacity.coerceIn(0f, 1f)).coerceIn(0f, 1f)

            val baseCm = ColorGradingCompositor.createColorMatrix(clipGrading).values
            val combinedCm = EffectCompositor.combineColorMatrices(baseCm, fxMod.combinedColorMatrix) ?: baseCm
            val colorFilter = ColorMatrixColorFilter(ColorMatrix(combinedCm))

            val enabledMask = clip.masks.firstOrNull { it.isEnabled }
            val evaluatedMask = enabledMask?.let { mask ->
                MaskCompositor.evaluateMask(
                    mask = mask,
                    currentTimeMs = timeMs,
                    clipStartTimeMs = clip.startTimeMs,
                    clipWidth = clipBoundW,
                    clipHeight = clipBoundH
                )
            }

            var transientRetrieverBmp: Bitmap? = null
            val resolvedClipVideoBmp: Bitmap? = if (clip.type == ClipType.VIDEO_SAMPLE) {
                val videoRet = retrieverCache[clip.id]
                val gifSeq = gifCache[clip.id]
                val srcTimeMs = KeyframeEvaluator.mapTimelineToSourceTimeMs(clip, timeMs)
                val gifFrame = gifSeq?.frameAt(srcTimeMs)
                val dynamicSequential = if (gifFrame == null && videoRet != null && !clip.mediaUri.isNullOrBlank()) {
                    com.kidgamer0022.supernova.engine.gpu.SequentialVideoDecoder.decodeFrameSequential(
                        context = context,
                        uriString = clip.mediaUri,
                        sourceTimeMs = srcTimeMs,
                        maxEdgePx = maxOf(canvasW, canvasH)
                    )
                } else null
                if (gifFrame == null && dynamicSequential == null && videoRet != null) {
                    val clipDurMs = runCatching {
                        videoRet.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull()
                    }.getOrNull() ?: 0L
                    val clampedSrc = if (clipDurMs > 40L) srcTimeMs.coerceIn(0L, clipDurMs - 25L) else srcTimeMs.coerceAtLeast(0L)
                    val timeUs = clampedSrc * 1000L
                    transientRetrieverBmp = runCatching {
                        videoRet.getFrameAtTime(timeUs, MediaMetadataRetriever.OPTION_CLOSEST)
                            ?: videoRet.getFrameAtTime(timeUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                    }.getOrNull()
                }
                gifFrame ?: dynamicSequential ?: transientRetrieverBmp ?: bitmapCache[clip.id]
            } else null

            fun drawClipRaw(
                subOpacity: Float,
                overrideFilter: ColorMatrixColorFilter = colorFilter,
                blurRadiusOverridePx: Float = 0f,
                applyEdgePass: Boolean = true
            ) {
                when (clip.type) {
                    ClipType.VIDEO_SAMPLE -> {
                        val bmp = resolvedClipVideoBmp
                        if (bmp != null && !bmp.isRecycled) {
                            val bmpRatio = bmp.width.toFloat() / bmp.height.toFloat().coerceAtLeast(1f)
                            val canvasRatio = canvasW.toFloat() / canvasH.toFloat().coerceAtLeast(1f)
                            val drawW: Float
                            val drawH: Float
                            if (bmpRatio > canvasRatio) {
                                drawW = canvasW.toFloat()
                                drawH = drawW / bmpRatio
                            } else {
                                drawH = canvasH.toFloat()
                                drawW = drawH * bmpRatio
                            }
                            val dst = RectF(-drawW / 2f, -drawH / 2f, drawW / 2f, drawH / 2f)
                            val needsPixelEngine = fxMod.pixelateBlockPx >= 2.5f ||
                                fxMod.meshWarp?.isActive == true ||
                                blurRadiusOverridePx >= 1.5f ||
                                (applyEdgePass && fxMod.edgeGlow != null)
                            if (needsPixelEngine) {
                                PixelEffectEngine.drawProcessedBitmap(
                                    canvas = canvas,
                                    bitmap = bmp,
                                    destRect = dst,
                                    alpha = subOpacity,
                                    colorFilter = overrideFilter,
                                    modulation = fxMod,
                                    blurRadiusOverridePx = blurRadiusOverridePx
                                )
                                if (applyEdgePass && fxMod.edgeGlow != null) {
                                    PixelEffectEngine.drawEdgeDetectPass(
                                        canvas = canvas,
                                        bitmap = bmp,
                                        destRect = dst,
                                        edgeSpec = fxMod.edgeGlow,
                                        baseAlpha = subOpacity,
                                        meshSpec = fxMod.meshWarp
                                    )
                                }
                            } else {
                                val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
                                    alpha = (subOpacity * 255).roundToInt().coerceIn(0, 255)
                                    this.colorFilter = overrideFilter
                                }
                                canvas.drawBitmap(bmp, null, dst, paint)
                            }
                        } else if (clip.mediaUri == null && clip.assetResId == null) {
                            val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                                color = clip.colorHex.toInt()
                                alpha = (subOpacity * 255).roundToInt().coerceIn(0, 255)
                                this.colorFilter = overrideFilter
                            }
                            canvas.drawRect(-canvasW / 2f, -canvasH / 2f, canvasW / 2f, canvasH / 2f, bgPaint)
                        }
                    }
                    ClipType.COLOR_BG -> {
                        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            color = clip.colorHex.toInt()
                            alpha = (subOpacity * 255).roundToInt().coerceIn(0, 255)
                            this.colorFilter = overrideFilter
                        }
                        canvas.drawRect(-canvasW / 2f, -canvasH / 2f, canvasW / 2f, canvasH / 2f, bgPaint)
                    }
                    ClipType.SHAPE -> {
                        val cfg = clip.shapeConfig
                        if (cfg != null) {
                            drawShapeToCanvas(
                                canvas = canvas,
                                type = cfg.type,
                                shapeSize = min(canvasW, canvasH) * 0.34f,
                                fillColor = cfg.fillColor.toInt(),
                                strokeColor = cfg.strokeColor.toInt(),
                                strokeWidth = cfg.strokeWidth * scaleRef,
                                alpha = subOpacity
                            )
                        }
                    }
                    ClipType.STICKER -> {
                        StickerRenderer.drawStickerToCanvas(
                            canvas = canvas,
                            config = clip.stickerConfig ?: StickerConfig(),
                            sizePx = min(canvasW, canvasH) * 0.32f,
                            alpha = subOpacity
                        )
                    }
                    ClipType.TEXT -> {
                        val tc = clip.textConfig
                        if (tc != null && tc.text.isNotBlank()) {
                            val anim = TextStyleRegistry.evaluateAnimatedText(
                                config = tc,
                                relTimeMs = (timeMs - clip.startTimeMs).coerceAtLeast(0L),
                                durationMs = clip.durationMs
                            )
                            val effOpacity = (subOpacity * anim.alphaMultiplier).coerceIn(0f, 1f)
                            val alphaInt = (effOpacity * 255).roundToInt().coerceIn(0, 255)
                            val textSizePx = tc.fontSizeSp * scaleRef * 1.45f * anim.scaleMultiplier
                            val tf = TextStyleRegistry.androidTypeface(context, tc.fontChoice, tc.isBold)

                            canvas.save()
                            canvas.translate(anim.offsetX * scaleRef + anim.glitchXShift * scaleRef, anim.offsetY * scaleRef)

                            val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                                style = Paint.Style.FILL
                                color = tc.textColor.toInt()
                                alpha = alphaInt
                                textSize = textSizePx
                                textAlign = Paint.Align.CENTER
                                typeface = tf
                                letterSpacing = (tc.letterSpacing + anim.letterSpacingDelta) * 0.04f
                                if (tc.shadowEnabled) {
                                    setShadowLayer(6f * scaleRef, 2f * scaleRef, 3f * scaleRef, Color.argb((effOpacity * 180).roundToInt(), 0, 0, 0))
                                }
                            }

                            if (tc.hasBackgroundPill && anim.visibleText.isNotEmpty()) {
                                val tw = fillPaint.measureText(anim.visibleText)
                                val padX = 18f * scaleRef
                                val padY = 10f * scaleRef
                                val boxH = textSizePx + padY * 2f
                                val pillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                                    color = tc.backgroundColor.toInt()
                                    alpha = (effOpacity * Color.alpha(tc.backgroundColor.toInt())).roundToInt().coerceIn(0, 255)
                                }
                                val rect = RectF(-tw / 2f - padX, -boxH / 2f, tw / 2f + padX, boxH / 2f)
                                canvas.drawRoundRect(rect, tc.backgroundCornerRadius * scaleRef, tc.backgroundCornerRadius * scaleRef, pillPaint)
                            }

                            val strokePaint = Paint(fillPaint).apply {
                                style = Paint.Style.STROKE
                                strokeWidth = tc.strokeWidth * scaleRef * 2f
                                color = tc.strokeColor.toInt()
                                clearShadowLayer()
                            }
                            val yOff = -(fillPaint.descent() + fillPaint.ascent()) / 2f
                            if (tc.strokeWidth > 0f) {
                                canvas.drawText(anim.visibleText, 0f, yOff, strokePaint)
                            }
                            canvas.drawText(anim.visibleText, 0f, yOff, fillPaint)
                            canvas.restore()
                        }
                    }
                    ClipType.MODEL_3D -> {
                        val eval3d = KeyframeEvaluator.evaluateModel3D(clip, timeMs) ?: clip.model3dConfig
                        if (eval3d != null) {
                            val texKey = "tex3d_${clip.id}"
                            drawModel3DToCanvas(
                                context = context,
                                canvas = canvas,
                                config = eval3d,
                                viewportDim = min(canvasW, canvasH) * 0.55f,
                                opacity = subOpacity,
                                textureBitmap = bitmapCache[texKey]
                            )
                        }
                    }
                    ClipType.LIGHT -> {
                        LightRenderer.drawLightAndroidCanvas(
                            canvas = canvas,
                            config = clip.lightConfig ?: LightConfig(),
                            canvasW = canvasW.toFloat(),
                            canvasH = canvasH.toFloat(),
                            scaleRef = scaleRef,
                            opacity = subOpacity,
                            clipDurationMs = clip.durationMs,
                            clipLocalTimeMs = (timeMs - clip.startTimeMs).coerceAtLeast(0L)
                        )
                    }
                    ClipType.ADJUSTMENT, ClipType.AUDIO, ClipType.NULL_OBJECT, ClipType.CAMERA -> {
                    }
                }
            }

            fun renderClipPass(passCx: Float, passCy: Float, passOpacity: Float, applyModulations: Boolean = true) {
                canvas.save()
                canvas.translate(passCx + pivX, passCy + pivY)
                canvas.rotate(rot)
                if (abs(skewTanX) > 0.0005f || abs(skewTanY) > 0.0005f) {
                    canvas.skew(skewTanX, skewTanY)
                }
                canvas.scale(sx, sy)
                canvas.translate(-pivX, -pivY)

                val layerBoundMult = if (fxMod.copyBackground != null) 3.5f else 1f
                val blendLayerPaint = createExportBlendPaint(clip)
                val blendLayerId = if (blendLayerPaint != null) {
                    canvas.saveLayer(-clipBoundW * layerBoundMult, -clipBoundH * layerBoundMult, clipBoundW * layerBoundMult, clipBoundH * layerBoundMult, blendLayerPaint)
                } else -1

                if (evaluatedMask != null) {
                    canvas.save()
                    canvas.translate(evaluatedMask.positionX * scaleRef, evaluatedMask.positionY * scaleRef)
                    canvas.rotate(evaluatedMask.rotation)
                    canvas.clipPath(evaluatedMask.path.asAndroidPath())
                    canvas.rotate(-evaluatedMask.rotation)
                    canvas.translate(-evaluatedMask.positionX * scaleRef, -evaluatedMask.positionY * scaleRef)
                }
                val allowExpandOutsideClip = wipeFraction >= 0.999f &&
                    (fxMod.copyBackground != null || fxMod.depth3d != null)
                canvas.save()
                if (!allowExpandOutsideClip) {
                    canvas.clipRect(-clipBoundW / 2f, -clipBoundH / 2f, -clipBoundW / 2f + clipBoundW * wipeFraction, clipBoundH / 2f)
                }

                val needsVectorLayer = fxMod.combinedColorMatrix != null &&
                    clip.type != ClipType.VIDEO_SAMPLE &&
                    clip.type != ClipType.COLOR_BG
                val vecColorLayerId = if (needsVectorLayer) {
                    val vecPaint = Paint().apply { this.colorFilter = colorFilter }
                    canvas.saveLayer(-clipBoundW * layerBoundMult, -clipBoundH * layerBoundMult, clipBoundW * layerBoundMult, clipBoundH * layerBoundMult, vecPaint)
                } else -1

                if (!applyModulations) {
                    drawClipRaw(passOpacity)
                } else {
                    val d3d = fxMod.depth3d
                    val cam3d = if (d3d != null) Camera() else null
                    val mat3d = if (d3d != null) Matrix() else null
                    val refDim3d = max(clipBoundW, clipBoundH).coerceAtLeast(120f)

                    fun drawWithDepthIfActive(
                        subAlpha: Float,
                        overrideFilter: ColorMatrixColorFilter = colorFilter,
                        blurRadiusOverridePx: Float = 0f,
                        applyEdgePass: Boolean = true
                    ) {
                        if (d3d == null || cam3d == null || mat3d == null) {
                            drawClipRaw(subAlpha, overrideFilter, blurRadiusOverridePx, applyEdgePass)
                            return
                        }
                        val camDistInches = -(refDim3d / 72f) * (2.6f - d3d.perspective * 1.85f).coerceIn(0.65f, 3.0f)
                        val depthPx = min(clipBoundW, clipBoundH) * 0.16f * d3d.extrusion
                        val sliceCount = d3d.slices.coerceIn(4, 28)
                        val sideR = ((d3d.sideColorHex shr 16) and 0xFFL) / 255f
                        val sideG = ((d3d.sideColorHex shr 8) and 0xFFL) / 255f
                        val sideB = (d3d.sideColorHex and 0xFFL) / 255f
                        val rimR = ((d3d.primaryColorHex shr 16) and 0xFFL) / 255f
                        val rimG = ((d3d.primaryColorHex shr 8) and 0xFFL) / 255f
                        val rimB = (d3d.primaryColorHex and 0xFFL) / 255f

                        fun concat3dAtZ(zPx: Float, extraTx: Float = 0f, extraTy: Float = 0f) {
                            cam3d.save()
                            cam3d.setLocation(0f, 0f, camDistInches)
                            cam3d.rotateX(d3d.tiltXDeg)
                            cam3d.rotateY(d3d.tiltYDeg)
                            cam3d.translate(extraTx, -extraTy, zPx)
                            cam3d.getMatrix(mat3d)
                            cam3d.restore()
                            canvas.concat(mat3d)
                        }

                        // 1. Cast Drop Shadow behind extruded 3D object
                        if (d3d.shadowStrength > 0.02f) {
                            val shadowMat = floatArrayOf(
                                0f, 0f, 0f, 0f, 0f,
                                0f, 0f, 0f, 0f, 0f,
                                0f, 0f, 0f, 0f, 0f,
                                0f, 0f, 0f, 1f, 0f
                            )
                            val shadowFilter = ColorMatrixColorFilter(ColorMatrix(shadowMat))
                            val shAlpha = (subAlpha * d3d.shadowStrength * 0.42f).coerceIn(0f, 0.72f)
                            canvas.save()
                            concat3dAtZ(depthPx + 18f * scaleRef, extraTx = d3d.tiltYDeg * 0.35f * scaleRef, extraTy = 12f * scaleRef)
                            drawClipRaw(shAlpha, shadowFilter)
                            canvas.restore()
                        }

                        // 2. Back-to-front solid extrusion slices
                        for (s in sliceCount downTo 1) {
                            val frac = s.toFloat() / sliceCount.toFloat()
                            val zPx = frac * depthPx
                            val shade = (1f - 0.52f * frac).coerceIn(0.24f, 1f)
                            val tintMix = (0.58f * frac).coerceIn(0f, 0.72f)
                            val rGain = shade * ((1f - tintMix) + sideR * tintMix * 1.15f)
                            val gGain = shade * ((1f - tintMix) + sideG * tintMix * 1.15f)
                            val bGain = shade * ((1f - tintMix) + sideB * tintMix * 1.15f)
                            val sideCm = floatArrayOf(
                                rGain, 0f, 0f, 0f, sideR * 42f * tintMix,
                                0f, gGain, 0f, 0f, sideG * 42f * tintMix,
                                0f, 0f, bGain, 0f, sideB * 42f * tintMix,
                                0f, 0f, 0f, 1f, 0f
                            )
                            val sliceCm = EffectCompositor.combineColorMatrices(combinedCm, sideCm) ?: sideCm
                            val sliceFilter = ColorMatrixColorFilter(ColorMatrix(sliceCm))
                            val sliceAlpha = (subAlpha * (0.88f - 0.25f * frac)).coerceIn(0.15f, 1f)
                            canvas.save()
                            concat3dAtZ(zPx)
                            drawClipRaw(sliceAlpha, sliceFilter)
                            canvas.restore()
                        }

                        // 3. Rim Edge Specular Glow just behind front face
                        if (d3d.rimLight > 0.04f) {
                            val rimMat = floatArrayOf(
                                0.35f, 0f, 0f, 0f, rimR * 210f * d3d.rimLight,
                                0f, 0.35f, 0f, 0f, rimG * 210f * d3d.rimLight,
                                0f, 0f, 0.35f, 0f, rimB * 210f * d3d.rimLight,
                                0f, 0f, 0f, 1f, 0f
                            )
                            val rimFilter = ColorMatrixColorFilter(ColorMatrix(rimMat))
                            val rimAlpha = (subAlpha * d3d.rimLight * 0.65f).coerceIn(0f, 0.85f)
                            canvas.save()
                            concat3dAtZ(1.5f * scaleRef)
                            canvas.scale(1.018f, 1.018f)
                            drawClipRaw(rimAlpha, rimFilter)
                            canvas.restore()
                        }

                        // 4. Front Hero Face
                        canvas.save()
                        concat3dAtZ(0f)
                        drawClipRaw(subAlpha, overrideFilter)
                        if (d3d.wireBevel) {
                            val wirePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                                style = Paint.Style.STROKE
                                strokeWidth = 2.2f * scaleRef
                                color = d3d.primaryColorHex.toInt()
                                alpha = (subAlpha * 215f).roundToInt().coerceIn(0, 255)
                            }
                            canvas.drawRect(-clipBoundW / 2f, -clipBoundH / 2f, clipBoundW / 2f, clipBoundH / 2f, wirePaint)
                        }
                        canvas.restore()
                    }

                    val isBitmapMedia = clip.type == ClipType.VIDEO_SAMPLE
                    val hasBlur = fxMod.blurPassRadiusPx > 0.6f
                    val hasBloom = fxMod.bloomIntensity > 0.01f
                    val motionPasses = if (fxMod.motionBlurPasses.isNotEmpty()) {
                        fxMod.motionBlurPasses
                    } else if (fxMod.motionBlurDistancePx > 0.6f) {
                        listOf(MotionBlurPassSpec(fxMod.motionBlurAngleRad, fxMod.motionBlurDistancePx))
                    } else {
                        emptyList()
                    }
                    val hasMotion = motionPasses.isNotEmpty()
                    val hasRadial = fxMod.radialBlurZoomStrength > 0.005f
                    val hasRgbSplit = fxMod.rgbSplitPx > 0.5f

                    val useBitmapPyramidBlur = hasBlur && isBitmapMedia && fxMod.blurKernelMode != null
                    val coreBlurRadiusPx = if (useBitmapPyramidBlur) fxMod.blurPassRadiusPx else 0f
                    val coreAlpha = when {
                        useBitmapPyramidBlur -> passOpacity
                        hasBlur -> (passOpacity * 0.28f).coerceIn(0.08f, 0.65f)
                        hasMotion || hasRadial -> (passOpacity * 0.56f).coerceIn(0.18f, 0.85f)
                        hasRgbSplit && fxMod.rgbSplitPx > 3.5f -> (passOpacity * 0.72f).coerceIn(0.32f, 0.92f)
                        else -> passOpacity
                    }

                    // 0. Copy Background synchronized mirror echoes behind object
                    fxMod.copyBackground?.let { copyBg ->
                        val isVectorType = clip.type != ClipType.VIDEO_SAMPLE &&
                            clip.type != ClipType.COLOR_BG &&
                            clip.type != ClipType.MODEL_3D
                        for (inst in copyBg.instances.asReversed()) {
                            val mirrorAlpha = (passOpacity * inst.alphaMultiplier).coerceIn(0.02f, 0.98f)
                            val mirrorCm = EffectCompositor.createCopyBgTintMatrix(
                                baseCm = combinedCm,
                                primaryHex = copyBg.primaryColorHex,
                                secondaryHex = copyBg.secondaryColorHex,
                                tintMix = copyBg.tintMix,
                                mirrorIndex = inst.mirrorIndex
                            )
                            val mirrorFilter = if (mirrorCm != null) {
                                ColorMatrixColorFilter(ColorMatrix(mirrorCm))
                            } else {
                                colorFilter
                            }
                            canvas.save()
                            canvas.translate(inst.offsetX, inst.offsetY)
                            canvas.rotate(inst.rotationDeg)
                            canvas.scale(inst.scaleX, inst.scaleY)
                            val vecMirrorLayer = if (isVectorType && mirrorCm != null) {
                                canvas.saveLayer(
                                    -clipBoundW * layerBoundMult,
                                    -clipBoundH * layerBoundMult,
                                    clipBoundW * layerBoundMult,
                                    clipBoundH * layerBoundMult,
                                    Paint().apply { this.colorFilter = mirrorFilter }
                                )
                            } else -1
                            drawWithDepthIfActive(mirrorAlpha, mirrorFilter, coreBlurRadiusPx)
                            if (vecMirrorLayer >= 0) {
                                canvas.restoreToCount(vecMirrorLayer)
                            }
                            canvas.restore()
                        }
                    }

                    val mirror = fxMod.mirrorSpec
                    if (mirror != null && mirror.intensity > 0.01f) {
                        val halfW = clipBoundW / 2f
                        val halfH = clipBoundH / 2f
                        val seamInt = mirror.seamColorHex.toInt()
                        val seamPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            color = Color.argb((0.55f * mirror.seamGlow * 255f).roundToInt().coerceIn(0, 184), Color.red(seamInt), Color.green(seamInt), Color.blue(seamInt))
                            strokeWidth = 1.4f * scaleRef
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                                blendMode = android.graphics.BlendMode.SCREEN
                            } else {
                                @Suppress("DEPRECATION")
                                xfermode = PorterDuffXfermode(PorterDuff.Mode.SCREEN)
                            }
                        }
                        if (mirror.isKaleidoscope) {
                            val folds = mirror.folds.coerceIn(4, 10)
                            val wedgeDeg = 360f / folds.toFloat()
                            val rad = kotlin.math.hypot(clipBoundW, clipBoundH) * 0.72f
                            val wedgePath = Path()
                            for (i in 0 until folds) {
                                val a0 = Math.toRadians((mirror.rotationDeg + i * wedgeDeg).toDouble())
                                val a1 = Math.toRadians((mirror.rotationDeg + (i + 1) * wedgeDeg + 0.6f).toDouble())
                                wedgePath.reset()
                                wedgePath.moveTo(0f, 0f)
                                wedgePath.lineTo((cos(a0) * rad).toFloat(), (sin(a0) * rad).toFloat())
                                wedgePath.lineTo((cos(a1) * rad).toFloat(), (sin(a1) * rad).toFloat())
                                wedgePath.close()
                                canvas.save()
                                canvas.clipPath(wedgePath)
                                canvas.rotate(mirror.rotationDeg * 0.35f + i * wedgeDeg)
                                canvas.scale(
                                    if (i % 2 == 0) 1f else -1f,
                                    if (mirror.vertical && (i / 2) % 2 == 1) -1f else 1f
                                )
                                drawWithDepthIfActive(coreAlpha, blurRadiusOverridePx = coreBlurRadiusPx)
                                canvas.restore()
                                if (mirror.seamGlow > 0.04f) {
                                    canvas.drawLine(0f, 0f, (cos(a0) * rad).toFloat(), (sin(a0) * rad).toFloat(), seamPaint)
                                }
                            }
                        } else if (mirror.quadSplit) {
                            canvas.save(); canvas.clipRect(-halfW, -halfH, 0f, 0f); drawWithDepthIfActive(coreAlpha, blurRadiusOverridePx = coreBlurRadiusPx); canvas.restore()
                            canvas.save(); canvas.clipRect(0f, -halfH, halfW, 0f); canvas.scale(-1f, 1f); drawWithDepthIfActive(coreAlpha, blurRadiusOverridePx = coreBlurRadiusPx); canvas.restore()
                            canvas.save(); canvas.clipRect(-halfW, 0f, 0f, halfH); canvas.scale(1f, -1f); drawWithDepthIfActive(coreAlpha, blurRadiusOverridePx = coreBlurRadiusPx); canvas.restore()
                            canvas.save(); canvas.clipRect(0f, 0f, halfW, halfH); canvas.scale(-1f, -1f); drawWithDepthIfActive(coreAlpha, blurRadiusOverridePx = coreBlurRadiusPx); canvas.restore()
                            if (mirror.seamGlow > 0.04f) {
                                canvas.drawLine(0f, -halfH, 0f, halfH, seamPaint)
                                canvas.drawLine(-halfW, 0f, halfW, 0f, seamPaint)
                            }
                        } else if (mirror.vertical) {
                            canvas.save(); canvas.clipRect(-halfW, -halfH, halfW, 0f); drawWithDepthIfActive(coreAlpha, blurRadiusOverridePx = coreBlurRadiusPx); canvas.restore()
                            canvas.save(); canvas.clipRect(-halfW, 0f, halfW, halfH); canvas.scale(1f, -1f); drawWithDepthIfActive(coreAlpha, blurRadiusOverridePx = coreBlurRadiusPx); canvas.restore()
                            if (mirror.seamGlow > 0.04f) canvas.drawLine(-halfW, 0f, halfW, 0f, seamPaint)
                        } else {
                            canvas.save(); canvas.clipRect(-halfW, -halfH, 0f, halfH); drawWithDepthIfActive(coreAlpha, blurRadiusOverridePx = coreBlurRadiusPx); canvas.restore()
                            canvas.save(); canvas.clipRect(0f, -halfH, halfW, halfH); canvas.scale(-1f, 1f); drawWithDepthIfActive(coreAlpha, blurRadiusOverridePx = coreBlurRadiusPx); canvas.restore()
                            if (mirror.seamGlow > 0.04f) canvas.drawLine(0f, -halfH, 0f, halfH, seamPaint)
                        }
                    } else {
                        drawWithDepthIfActive(coreAlpha, blurRadiusOverridePx = coreBlurRadiusPx)
                    }

                    if (hasBlur) {
                        if (!useBitmapPyramidBlur) {
                            val rOuter = fxMod.blurPassRadiusPx
                            val rMid = rOuter * 0.62f
                            val rInner = rOuter * 0.30f
                            val tapInner = (passOpacity * 0.13f).coerceIn(0.025f, 0.22f)
                            val tapMid = (passOpacity * 0.085f).coerceIn(0.02f, 0.15f)
                            val tapOuter = (passOpacity * 0.055f).coerceIn(0.015f, 0.11f)
                            for (k in 0 until 4) {
                                val ang = k * (PI / 2.0) + 0.39
                                canvas.save()
                                canvas.translate((cos(ang) * rInner).toFloat(), (sin(ang) * rInner).toFloat())
                                drawWithDepthIfActive(tapInner)
                                canvas.restore()
                            }
                            for (k in 0 until 8) {
                                val ang = k * (PI / 4.0) + 0.20
                                canvas.save()
                                canvas.translate((cos(ang) * rMid).toFloat(), (sin(ang) * rMid).toFloat())
                                drawWithDepthIfActive(tapMid)
                                canvas.restore()
                            }
                            for (k in 0 until 8) {
                                val ang = k * (PI / 4.0)
                                canvas.save()
                                canvas.translate((cos(ang) * rOuter).toFloat(), (sin(ang) * rOuter).toFloat())
                                drawWithDepthIfActive(tapOuter)
                                canvas.restore()
                            }
                        }

                        if (fxMod.blurKernelMode == EffectKernel.TILT_SHIFT) {
                            val centerFrac = fxMod.tiltShiftCenterFrac.coerceIn(0.18f, 0.82f)
                            val halfBand = fxMod.tiltShiftHalfBandFrac.coerceIn(0.07f, 0.32f)
                            val feather = (halfBand * 0.42f).coerceIn(0.03f, 0.10f)
                            val softTop = -clipBoundH / 2f + (centerFrac - halfBand - feather).coerceIn(0f, 1f) * clipBoundH
                            val sharpTop = -clipBoundH / 2f + (centerFrac - halfBand).coerceIn(0f, 1f) * clipBoundH
                            val sharpBot = -clipBoundH / 2f + (centerFrac + halfBand).coerceIn(0f, 1f) * clipBoundH
                            val softBot = -clipBoundH / 2f + (centerFrac + halfBand + feather).coerceIn(0f, 1f) * clipBoundH
                            val shoulderBlur = if (useBitmapPyramidBlur) fxMod.blurPassRadiusPx * 0.42f else 0f
                            val shoulderAlpha = if (useBitmapPyramidBlur) passOpacity else (passOpacity * 0.52f).coerceIn(0.15f, 0.72f)
                            if (sharpTop > softTop + 1f) {
                                canvas.save()
                                canvas.clipRect(-clipBoundW / 2f, softTop, clipBoundW / 2f, sharpTop)
                                drawWithDepthIfActive(shoulderAlpha, blurRadiusOverridePx = shoulderBlur)
                                canvas.restore()
                            }
                            if (sharpBot > sharpTop + 1f) {
                                canvas.save()
                                canvas.clipRect(-clipBoundW / 2f, sharpTop, clipBoundW / 2f, sharpBot)
                                drawWithDepthIfActive(passOpacity, blurRadiusOverridePx = 0f)
                                canvas.restore()
                            }
                            if (softBot > sharpBot + 1f) {
                                canvas.save()
                                canvas.clipRect(-clipBoundW / 2f, sharpBot, clipBoundW / 2f, softBot)
                                drawWithDepthIfActive(shoulderAlpha, blurRadiusOverridePx = shoulderBlur)
                                canvas.restore()
                            }
                        } else if (fxMod.blurKernelMode == EffectKernel.FROSTED_GLASS && fxMod.frostedGlassSheen > 0.01f) {
                            val sheenAlpha = (fxMod.frostedGlassSheen.coerceIn(0f, 0.36f) * 255f).roundToInt()
                            val sheenPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                                shader = LinearGradient(
                                    -clipBoundW / 2f, -clipBoundH / 2f, clipBoundW / 2f, clipBoundH / 2f,
                                    intArrayOf(
                                        Color.argb((sheenAlpha * 0.9f).roundToInt().coerceIn(0, 255), 255, 255, 255),
                                        Color.argb((sheenAlpha * 0.25f).roundToInt().coerceIn(0, 255), 255, 255, 255),
                                        Color.argb((sheenAlpha * 0.65f).roundToInt().coerceIn(0, 255), 216, 243, 255)
                                    ),
                                    null,
                                    Shader.TileMode.CLAMP
                                )
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                                    blendMode = android.graphics.BlendMode.SCREEN
                                } else {
                                    @Suppress("DEPRECATION")
                                    xfermode = PorterDuffXfermode(PorterDuff.Mode.SCREEN)
                                }
                            }
                            canvas.drawRect(-clipBoundW / 2f, -clipBoundH / 2f, clipBoundW / 2f, clipBoundH / 2f, sheenPaint)
                        }
                    }

                    if (hasBloom) {
                        val bloomCm = EffectCompositor.createTintedBloomMatrix(
                            baseCm = combinedCm,
                            tintHex = fxMod.bloomColorHex,
                            tintMix = fxMod.bloomTintMix
                        )
                        val bloomFilter = if (bloomCm != null) ColorMatrixColorFilter(ColorMatrix(bloomCm)) else colorFilter
                        val bloomBmp = if (isBitmapMedia && d3d == null) resolvedClipVideoBmp else null
                        if (bloomBmp != null && !bloomBmp.isRecycled) {
                            val bmpRatio = bloomBmp.width.toFloat() / bloomBmp.height.toFloat().coerceAtLeast(1f)
                            val canvasRatio = canvasW.toFloat() / canvasH.toFloat().coerceAtLeast(1f)
                            val drawW: Float
                            val drawH: Float
                            if (bmpRatio > canvasRatio) {
                                drawW = canvasW.toFloat(); drawH = drawW / bmpRatio
                            } else {
                                drawH = canvasH.toFloat(); drawW = drawH * bmpRatio
                            }
                            val dst = RectF(-drawW / 2f, -drawH / 2f, drawW / 2f, drawH / 2f)
                            val rBase = fxMod.bloomRadiusPx.coerceAtLeast(3f)
                            PixelEffectEngine.drawPyramidBlurPass(
                                canvas = canvas,
                                bitmap = bloomBmp,
                                destRect = dst,
                                radiusPx = rBase * 1.15f,
                                alpha = (passOpacity * fxMod.bloomIntensity * 0.58f).coerceIn(0.04f, 0.72f),
                                colorFilter = bloomFilter,
                                blendModeScreen = true,
                                meshSpec = fxMod.meshWarp
                            )
                            PixelEffectEngine.drawPyramidBlurPass(
                                canvas = canvas,
                                bitmap = bloomBmp,
                                destRect = dst,
                                radiusPx = rBase * 2.5f,
                                alpha = (passOpacity * fxMod.bloomIntensity * 0.38f).coerceIn(0.03f, 0.52f),
                                colorFilter = bloomFilter,
                                blendModeScreen = true,
                                meshSpec = fxMod.meshWarp
                            )
                        } else {
                            val bloomPaint = Paint().apply {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                                    blendMode = android.graphics.BlendMode.SCREEN
                                } else {
                                    @Suppress("DEPRECATION")
                                    xfermode = PorterDuffXfermode(PorterDuff.Mode.SCREEN)
                                }
                            }
                            val bloomLayerId = canvas.saveLayer(-clipBoundW * 1.45f, -clipBoundH * 1.45f, clipBoundW * 1.45f, clipBoundH * 1.45f, bloomPaint)
                            val rInner = fxMod.bloomRadiusPx.coerceAtLeast(3f)
                            val rOuter = rInner * 1.85f
                            val tapInner = (passOpacity * fxMod.bloomIntensity * 0.145f).coerceIn(0.025f, 0.24f)
                            val tapOuter = (passOpacity * fxMod.bloomIntensity * 0.085f).coerceIn(0.015f, 0.16f)
                            for (k in 0 until 6) {
                                val ang = k * (PI / 3.0)
                                canvas.save()
                                canvas.translate((cos(ang) * rInner).toFloat(), (sin(ang) * rInner).toFloat())
                                drawWithDepthIfActive(tapInner, bloomFilter, applyEdgePass = false)
                                canvas.restore()
                            }
                            for (k in 0 until 8) {
                                val ang = k * (PI / 4.0) + (PI / 8.0)
                                canvas.save()
                                canvas.translate((cos(ang) * rOuter).toFloat(), (sin(ang) * rOuter).toFloat())
                                drawWithDepthIfActive(tapOuter, bloomFilter, applyEdgePass = false)
                                canvas.restore()
                            }
                            canvas.restoreToCount(bloomLayerId)
                        }
                    }

                    if (hasMotion) {
                        val weights = floatArrayOf(-1.0f, -0.72f, -0.45f, -0.20f, 0.20f, 0.45f, 0.72f, 1.0f)
                        val alphas = floatArrayOf(0.075f, 0.105f, 0.14f, 0.175f, 0.175f, 0.14f, 0.105f, 0.075f)
                        val passCountFactor = if (motionPasses.size > 1) 1f + (motionPasses.size - 1) * 0.45f else 1f
                        for (mPass in motionPasses) {
                            val dirX = cos(mPass.angleRad)
                            val dirY = sin(mPass.angleRad)
                            for (idx in weights.indices) {
                                val ghostAlpha = (passOpacity * (alphas[idx] / passCountFactor)).coerceIn(0.02f, 0.30f)
                                canvas.save()
                                canvas.translate(dirX * mPass.distancePx * weights[idx], dirY * mPass.distancePx * weights[idx])
                                drawWithDepthIfActive(ghostAlpha)
                                canvas.restore()
                            }
                        }
                    }

                    if (hasRadial) {
                        val strength = fxMod.radialBlurZoomStrength
                        for (step in 1..6) {
                            val t = step / 6f
                            val s = 1f + t * strength * 2.8f
                            val alphaStep = (passOpacity * 0.20f * (1f - t * 0.65f)).coerceIn(0.02f, 0.24f)
                            canvas.save()
                            canvas.scale(s, s)
                            drawClipRaw(alphaStep)
                            canvas.restore()
                        }
                    }

                    if (hasRgbSplit) {
                        val dx = cos(fxMod.rgbSplitAngleRad) * fxMod.rgbSplitPx
                        val dy = sin(fxMod.rgbSplitAngleRad) * fxMod.rgbSplitPx * 0.45f
                        val screenPaint = Paint().apply {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                                blendMode = android.graphics.BlendMode.SCREEN
                            } else {
                                @Suppress("DEPRECATION")
                                xfermode = PorterDuffXfermode(PorterDuff.Mode.SCREEN)
                            }
                        }
                        val rgbLayerId = canvas.saveLayer(-clipBoundW * 1.25f, -clipBoundH * 1.25f, clipBoundW * 1.25f, clipBoundH * 1.25f, screenPaint)
                        if (fxMod.rgbSplitTriChannel) {
                            val chAlpha = (passOpacity * 0.42f).coerceIn(0.10f, 0.56f)
                            val redFilter = ColorMatrixColorFilter(ColorMatrix(EffectCompositor.createChannelIsolationMatrix(1f, 0.06f, 0.06f)))
                            val greenFilter = ColorMatrixColorFilter(ColorMatrix(EffectCompositor.createChannelIsolationMatrix(0.06f, 1f, 0.14f)))
                            val blueFilter = ColorMatrixColorFilter(ColorMatrix(EffectCompositor.createChannelIsolationMatrix(0.10f, 0.28f, 1f)))
                            canvas.save()
                            canvas.translate(-dx, -dy)
                            drawClipRaw(chAlpha, redFilter)
                            canvas.restore()
                            canvas.save()
                            canvas.translate(dx * 0.15f, -dy * 0.35f)
                            drawClipRaw(chAlpha * 0.72f, greenFilter)
                            canvas.restore()
                            canvas.save()
                            canvas.translate(dx, dy)
                            drawClipRaw(chAlpha, blueFilter)
                            canvas.restore()
                        } else {
                            val chAlpha = (passOpacity * 0.48f).coerceIn(0.12f, 0.65f)
                            val redFilter = ColorMatrixColorFilter(ColorMatrix(EffectCompositor.createChannelIsolationMatrix(1f, 0.08f, 0.08f)))
                            val cyanFilter = ColorMatrixColorFilter(ColorMatrix(EffectCompositor.createChannelIsolationMatrix(0.08f, 0.88f, 1f)))
                            canvas.save()
                            canvas.translate(-dx, -dy)
                            drawClipRaw(chAlpha, redFilter)
                            canvas.restore()
                            canvas.save()
                            canvas.translate(dx, dy)
                            drawClipRaw(chAlpha, cyanFilter)
                            canvas.restore()
                        }
                        canvas.restoreToCount(rgbLayerId)
                    }

                    if (fxMod.glitchSlices.isNotEmpty()) {
                        val fringeFilter = ColorMatrixColorFilter(ColorMatrix(EffectCompositor.createChannelIsolationMatrix(1f, 0.18f, 0.48f)))
                        for (slice in fxMod.glitchSlices) {
                            val topY = -clipBoundH / 2f + slice.topFraction * clipBoundH
                            val botY = -clipBoundH / 2f + slice.bottomFraction * clipBoundH
                            if (botY > topY + 1f) {
                                canvas.save()
                                canvas.clipRect(-clipBoundW / 2f, topY, clipBoundW / 2f, botY)
                                canvas.save()
                                canvas.translate(slice.shiftPx * 1.18f, 0f)
                                drawClipRaw((passOpacity * 0.35f).coerceIn(0.08f, 0.45f), fringeFilter)
                                canvas.restore()
                                canvas.translate(slice.shiftPx, 0f)
                                drawClipRaw(passOpacity)
                                canvas.restore()
                            }
                        }
                    }
                }

                if (vecColorLayerId >= 0) {
                    canvas.restoreToCount(vecColorLayerId)
                }

                val activeEffects = clip.effects.filter { it.isActiveAt(clipLocalMs) }
                if (applyModulations && activeEffects.isNotEmpty()) {
                    drawEffectOverlaysToCanvas(
                        canvas = canvas,
                        effects = activeEffects,
                        canvasW = clipBoundW,
                        canvasH = clipBoundH,
                        scaleRef = scaleRef,
                        timeMs = timeMs
                    )
                }
                canvas.restore()

                if (evaluatedMask != null) {
                    canvas.restore()
                    if (evaluatedMask.borderWidthPx > 0.2f) {
                        val bPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            style = Paint.Style.STROKE
                            strokeWidth = evaluatedMask.borderWidthPx * scaleRef
                            color = evaluatedMask.borderColorHex.toInt()
                        }
                        canvas.save()
                        canvas.translate(evaluatedMask.positionX * scaleRef, evaluatedMask.positionY * scaleRef)
                        canvas.rotate(evaluatedMask.rotation)
                        canvas.drawPath(evaluatedMask.path.asAndroidPath(), bPaint)
                        canvas.restore()
                    }
                }

                if (blendLayerId >= 0) {
                    canvas.restoreToCount(blendLayerId)
                }
                canvas.restore()
            }

            // Motion Blur directional velocity ghost passes
            val (velDx, velDy) = KeyframeEvaluator.evaluateClipVelocityDelta(clip, project, timeMs)
            if (clip.motionBlur.enabled && (abs(velDx) > 0.4f || abs(velDy) > 0.4f)) {
                val steps = 3
                for (step in 1..steps) {
                    val frac = step.toFloat() / steps.toFloat()
                    val ghostOpacity = (opacity * clip.motionBlur.intensity * 0.24f / step).coerceIn(0.02f, 0.5f)
                    renderClipPass(
                        passCx = cx - velDx * frac * clip.motionBlur.intensity * scaleRef,
                        passCy = cy - velDy * frac * clip.motionBlur.intensity * scaleRef,
                        passOpacity = ghostOpacity,
                        applyModulations = false
                    )
                }
            }

            renderClipPass(cx, cy, opacity)
            if (transientRetrieverBmp != null && transientRetrieverBmp !== bitmapCache[clip.id] && !transientRetrieverBmp.isRecycled) {
                transientRetrieverBmp.recycle()
            }
        }

        if (activeCamera.isActive) {
            canvas.restore()
            if (activeCamera.vignette > 0.01f) {
                val radius = max(canvasW, canvasH) * 0.65f
                val vigPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = RadialGradient(
                        canvasW / 2f,
                        canvasH / 2f,
                        radius,
                        Color.TRANSPARENT,
                        Color.argb((0.72f * activeCamera.vignette * 255f).roundToInt().coerceIn(0, 220), 0, 0, 0),
                        Shader.TileMode.CLAMP
                    )
                }
                canvas.drawRect(0f, 0f, canvasW.toFloat(), canvasH.toFloat(), vigPaint)
            }
        }
    }

    private fun createExportBlendPaint(clip: ClipItem): Paint? {
        val effMode = if (clip.blendMode == ClipBlendMode.NORMAL && clip.type == ClipType.LIGHT && clip.lightConfig?.blendAdd == true) {
            ClipBlendMode.ADD
        } else {
            clip.blendMode
        }
        if (effMode == ClipBlendMode.NORMAL) return null
        return Paint(Paint.ANTI_ALIAS_FLAG).apply {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                blendMode = when (effMode) {
                    ClipBlendMode.NORMAL -> android.graphics.BlendMode.SRC_OVER
                    ClipBlendMode.MULTIPLY -> android.graphics.BlendMode.MULTIPLY
                    ClipBlendMode.SCREEN -> android.graphics.BlendMode.SCREEN
                    ClipBlendMode.OVERLAY -> android.graphics.BlendMode.OVERLAY
                    ClipBlendMode.SOFT_LIGHT -> android.graphics.BlendMode.SOFT_LIGHT
                    ClipBlendMode.ADD -> android.graphics.BlendMode.PLUS
                    ClipBlendMode.DARKEN -> android.graphics.BlendMode.DARKEN
                    ClipBlendMode.LIGHTEN -> android.graphics.BlendMode.LIGHTEN
                }
            } else {
                @Suppress("DEPRECATION")
                xfermode = when (effMode) {
                    ClipBlendMode.MULTIPLY -> PorterDuffXfermode(PorterDuff.Mode.MULTIPLY)
                    ClipBlendMode.SCREEN -> PorterDuffXfermode(PorterDuff.Mode.SCREEN)
                    ClipBlendMode.OVERLAY, ClipBlendMode.SOFT_LIGHT -> PorterDuffXfermode(PorterDuff.Mode.OVERLAY)
                    ClipBlendMode.ADD -> PorterDuffXfermode(PorterDuff.Mode.ADD)
                    ClipBlendMode.DARKEN -> PorterDuffXfermode(PorterDuff.Mode.DARKEN)
                    ClipBlendMode.LIGHTEN -> PorterDuffXfermode(PorterDuff.Mode.LIGHTEN)
                    ClipBlendMode.NORMAL -> PorterDuffXfermode(PorterDuff.Mode.SRC_OVER)
                }
            }
        }
    }

    // Light rendering delegated to LightRenderer.drawLightAndroidCanvas for parity with live editor preview.

    private fun drawEffectOverlaysToCanvas(
        canvas: Canvas,
        effects: List<VideoEffect>,
        canvasW: Float,
        canvasH: Float,
        scaleRef: Float,
        timeMs: Long
    ) {
        fun applyScreenBlend(p: Paint) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                p.blendMode = android.graphics.BlendMode.SCREEN
            } else {
                @Suppress("DEPRECATION")
                p.xfermode = PorterDuffXfermode(PorterDuff.Mode.SCREEN)
            }
        }

        for (effect in effects) {
            if (!effect.isEnabled || effect.intensity <= 0.01f) continue
            val intensity = effect.intensity.coerceIn(0f, 1f)
            val timePhase = (timeMs / 1000f) * effect.speed + effect.paramB * 6.28f
            val detail = effect.paramA.coerceIn(0.05f, 1f)
            val softness = effect.paramC.coerceIn(0f, 1f)
            val fxInt = effect.colorHex.toInt()
            val fxR = Color.red(fxInt)
            val fxG = Color.green(fxInt)
            val fxB = Color.blue(fxInt)
            val secInt = if (effect.supportsSecondaryColor && effect.secondaryColorHex != 0L) {
                effect.secondaryColorHex.toInt()
            } else {
                fxInt
            }
            val secR = Color.red(secInt)
            val secG = Color.green(secInt)
            val secB = Color.blue(secInt)
            val altMode = effect.variantEnabled

            when (effect.effectiveKernel) {
                EffectKernel.SCANLINES -> {
                    val spacing = (12f - detail * 7.5f).coerceAtLeast(3.5f) * scaleRef
                    val offset = (timePhase * 12f) % spacing
                    val paint = Paint().apply {
                        color = Color.argb((intensity * 0.34f * 255).roundToInt().coerceIn(0, 255), fxR, fxG, fxB)
                        strokeWidth = 1.6f * scaleRef
                    }
                    var ly = -canvasH / 2f + offset
                    while (ly < canvasH / 2f) {
                        canvas.drawLine(-canvasW / 2f, ly, canvasW / 2f, ly, paint)
                        ly += spacing
                    }
                    val sweepY = -canvasH / 2f + (((timePhase * 0.28f) % 1f) * canvasH)
                    val sweepH = (18f + softness * 34f) * scaleRef
                    val barP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        shader = LinearGradient(
                            0f, sweepY - sweepH * 0.5f, 0f, sweepY + sweepH * 0.5f,
                            intArrayOf(Color.TRANSPARENT, Color.argb((0.26f * intensity * 255).roundToInt().coerceIn(0, 255), fxR, fxG, fxB), Color.TRANSPARENT),
                            null, Shader.TileMode.CLAMP
                        )
                    }
                    applyScreenBlend(barP)
                    canvas.drawRect(-canvasW / 2f, sweepY - sweepH * 0.5f, canvasW / 2f, sweepY + sweepH * 0.5f, barP)
                }
                EffectKernel.CHROMATIC_ABERRATION, EffectKernel.PRISM_SHIFT -> {
                    if (altMode || effect.effectiveKernel == EffectKernel.PRISM_SHIFT) {
                        val cornerR = (max(canvasW, canvasH) * 0.72f).coerceAtLeast(32f)
                        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            shader = RadialGradient(
                                0f, 0f, cornerR,
                                intArrayOf(
                                    Color.TRANSPARENT,
                                    Color.TRANSPARENT,
                                    Color.argb((0.08f * intensity * 255).roundToInt().coerceIn(0, 255), fxR, fxG, fxB),
                                    Color.argb((0.14f * intensity * 255).roundToInt().coerceIn(0, 255), secR, secG, secB)
                                ),
                                floatArrayOf(0f, 0.55f, 0.80f, 1f),
                                Shader.TileMode.CLAMP
                            )
                        }
                        canvas.drawRect(-canvasW / 2f, -canvasH / 2f, canvasW / 2f, canvasH / 2f, p)
                    }
                }
                EffectKernel.GLOW -> {
                    val radius = (canvasW * (0.45f + detail * 0.40f)).coerceAtLeast(16f)
                    val pulse = 0.85f + 0.15f * sin(timePhase)
                    val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        shader = RadialGradient(
                            0f, 0f, radius,
                            intArrayOf(
                                Color.argb((0.20f * intensity * pulse * 255).roundToInt().coerceIn(0, 255), 255, 255, 255),
                                Color.argb((0.16f * intensity * pulse * 255).roundToInt().coerceIn(0, 255), fxR, fxG, fxB),
                                Color.TRANSPARENT
                            ),
                            floatArrayOf(0f, 0.5f, 1f),
                            Shader.TileMode.CLAMP
                        )
                    }
                    canvas.drawCircle(0f, 0f, radius, glowPaint)
                }
                EffectKernel.VIGNETTE -> {
                    val radius = (max(canvasW, canvasH) * (0.65f - detail * 0.18f)).coerceAtLeast(32f)
                    val vigPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        shader = RadialGradient(
                            0f, 0f, radius,
                            intArrayOf(
                                Color.TRANSPARENT,
                                Color.argb((0.65f * intensity * 255).roundToInt().coerceIn(0, 255), fxR, fxG, fxB)
                            ),
                            floatArrayOf(0.45f, 1f),
                            Shader.TileMode.CLAMP
                        )
                    }
                    canvas.drawRect(-canvasW / 2f, -canvasH / 2f, canvasW / 2f, canvasH / 2f, vigPaint)
                }
                EffectKernel.COLOR_PULSE -> {
                    val hue = ((timePhase * 60f) % 360f).let { if (it < 0f) it + 360f else it }
                    val compHue = (hue + 145f) % 360f
                    val breathe = 0.72f + 0.28f * sin(timePhase * 2.4f)
                    val tintA = Color.HSVToColor((0.22f * intensity * breathe * 255).roundToInt().coerceIn(0, 255), floatArrayOf(hue, 0.88f, 1f))
                    val tintB = Color.HSVToColor((0.20f * intensity * breathe * 255).roundToInt().coerceIn(0, 255), floatArrayOf(compHue, 0.82f, 1f))
                    val p = Paint().apply {
                        shader = LinearGradient(
                            -canvasW / 2f, -canvasH / 2f, canvasW / 2f, canvasH / 2f,
                            intArrayOf(tintA, Color.argb((0.14f * intensity * 255).roundToInt().coerceIn(0, 255), fxR, fxG, fxB), tintB),
                            null, Shader.TileMode.CLAMP
                        )
                    }
                    applyScreenBlend(p)
                    canvas.drawRect(-canvasW / 2f, -canvasH / 2f, canvasW / 2f, canvasH / 2f, p)
                }
                EffectKernel.NEON_EDGES -> {
                    if (softness > 0.25f) {
                        val pulse = 0.80f + 0.20f * sin(timePhase * 2.4f)
                        val cornerBloom = ((softness - 0.25f) / 0.75f).coerceIn(0f, 1f)
                        val glowAlpha = (0.14f + 0.10f * cornerBloom) * intensity * pulse
                        val rCorner = (max(canvasW, canvasH) * 0.48f).coerceAtLeast(16f)
                        val p = Paint(Paint.ANTI_ALIAS_FLAG).also { applyScreenBlend(it) }
                        p.shader = RadialGradient(
                            -canvasW * 0.36f, -canvasH * 0.36f, rCorner,
                            intArrayOf(
                                Color.argb((glowAlpha * 255).roundToInt().coerceIn(0, 255), fxR, fxG, fxB),
                                Color.argb((glowAlpha * 0.45f * 255).roundToInt().coerceIn(0, 255), secR, secG, secB),
                                Color.TRANSPARENT
                            ),
                            floatArrayOf(0f, 0.55f, 1f),
                            Shader.TileMode.CLAMP
                        )
                        canvas.drawCircle(-canvasW * 0.36f, -canvasH * 0.36f, rCorner, p)
                        p.shader = RadialGradient(
                            canvasW * 0.36f, canvasH * 0.36f, rCorner,
                            intArrayOf(
                                Color.argb((glowAlpha * 255).roundToInt().coerceIn(0, 255), secR, secG, secB),
                                Color.argb((glowAlpha * 0.45f * 255).roundToInt().coerceIn(0, 255), fxR, fxG, fxB),
                                Color.TRANSPARENT
                            ),
                            floatArrayOf(0f, 0.55f, 1f),
                            Shader.TileMode.CLAMP
                        )
                        canvas.drawCircle(canvasW * 0.36f, canvasH * 0.36f, rCorner, p)
                    }
                }
                EffectKernel.PARTICLE_SPARK -> {
                    val count = (18 + (detail * 24).toInt()).coerceIn(16, 42)
                    val haloP = Paint(Paint.ANTI_ALIAS_FLAG).also { applyScreenBlend(it) }
                    val coreP = Paint(Paint.ANTI_ALIAS_FLAG)
                    for (idx in 0 until count) {
                        val speedMul = 0.55f + (idx % 4) * 0.18f
                        val px = sin(idx * 1.9f + timePhase * 0.7f * speedMul) * canvasW * 0.45f
                        val py = (0.5f - ((idx * 0.17f + timePhase * 0.28f * speedMul) % 1f)) * canvasH
                        val twinkle = 0.45f + 0.55f * abs(sin(timePhase * 4.5f + idx * 1.7f))
                        val rCore = (1.6f + (idx % 3) * 0.9f) * scaleRef
                        val cR = if (idx % 3 == 0) 255 else if (idx % 2 == 0) fxR else secR
                        val cG = if (idx % 3 == 0) 255 else if (idx % 2 == 0) fxG else secG
                        val cB = if (idx % 3 == 0) 255 else if (idx % 2 == 0) fxB else secB
                        val haloR = (rCore * 3.4f).coerceAtLeast(3f)
                        haloP.shader = RadialGradient(px, py, haloR, Color.argb((0.48f * twinkle * intensity * 255).roundToInt().coerceIn(0, 255), cR, cG, cB), Color.TRANSPARENT, Shader.TileMode.CLAMP)
                        canvas.drawCircle(px, py, haloR, haloP)
                        coreP.color = Color.argb((0.90f * twinkle * intensity * 255).roundToInt().coerceIn(0, 245), 255, 255, 255)
                        canvas.drawCircle(px, py, rCore, coreP)
                    }
                }
                EffectKernel.LIGHT_SWEEP -> {
                    val sweepProgress = ((timePhase * 0.45f) % 1.45f) - 0.22f
                    val sweepX = -canvasW / 2f + sweepProgress * canvasW
                    val barW = canvasW * (0.16f + detail * 0.24f)
                    canvas.save()
                    canvas.rotate(22f)
                    val pWide = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        shader = LinearGradient(
                            sweepX - barW * 0.85f, 0f, sweepX + barW * 0.85f, 0f,
                            intArrayOf(
                                Color.TRANSPARENT,
                                Color.argb((0.18f * intensity * 255).roundToInt().coerceIn(0, 255), secR, secG, secB),
                                Color.argb((0.30f * intensity * 255).roundToInt().coerceIn(0, 255), fxR, fxG, fxB),
                                Color.argb((0.18f * intensity * 255).roundToInt().coerceIn(0, 255), secR, secG, secB),
                                Color.TRANSPARENT
                            ),
                            null, Shader.TileMode.CLAMP
                        )
                    }
                    applyScreenBlend(pWide)
                    canvas.drawRect(sweepX - barW * 0.85f, -canvasH, sweepX + barW * 0.85f, canvasH, pWide)
                    val pCore = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        shader = LinearGradient(
                            sweepX - barW * 0.32f, 0f, sweepX + barW * 0.32f, 0f,
                            intArrayOf(
                                Color.TRANSPARENT,
                                Color.argb((0.56f * intensity * 255).roundToInt().coerceIn(0, 255), 255, 255, 255),
                                Color.argb((0.36f * intensity * 255).roundToInt().coerceIn(0, 255), fxR, fxG, fxB),
                                Color.TRANSPARENT
                            ),
                            null, Shader.TileMode.CLAMP
                        )
                    }
                    applyScreenBlend(pCore)
                    canvas.drawRect(sweepX - barW * 0.32f, -canvasH, sweepX + barW * 0.32f, canvasH, pCore)
                    canvas.restore()
                }
                EffectKernel.MOTION_BLUR -> {
                    if (altMode) {
                        val streaks = (4 + (detail * 5).toInt()).coerceAtMost(9)
                        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            strokeWidth = 1.5f * scaleRef
                        }
                        for (i in 0 until streaks) {
                            val yOff = (-canvasH * 0.36f) + (i / streaks.toFloat()) * (canvasH * 0.72f)
                            val dx = sin(timePhase * 2f + i) * 14f * scaleRef * intensity
                            p.shader = LinearGradient(
                                -canvasW * 0.44f + dx, yOff, canvasW * 0.44f + dx, yOff,
                                intArrayOf(Color.TRANSPARENT, Color.argb((0.16f * intensity * 255).roundToInt().coerceIn(0, 255), fxR, fxG, fxB), Color.TRANSPARENT),
                                null, Shader.TileMode.CLAMP
                            )
                            canvas.drawLine(-canvasW * 0.44f + dx, yOff, canvasW * 0.44f + dx, yOff, p)
                        }
                    }
                }
                EffectKernel.GAUSSIAN_BLUR -> {
                    if (altMode) {
                        val r = (max(canvasW, canvasH) * 0.68f).coerceAtLeast(32f)
                        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            shader = RadialGradient(
                                0f, 0f, r,
                                Color.TRANSPARENT,
                                Color.argb((0.10f * intensity * 255).roundToInt().coerceIn(0, 255), fxR, fxG, fxB),
                                Shader.TileMode.CLAMP
                            )
                        }
                        canvas.drawRect(-canvasW / 2f, -canvasH / 2f, canvasW / 2f, canvasH / 2f, p)
                    }
                }
                EffectKernel.RADIAL_BLUR -> {
                    if (altMode) {
                        val r = (max(canvasW, canvasH) * 0.58f).coerceAtLeast(32f)
                        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            shader = RadialGradient(
                                0f, 0f, r,
                                Color.TRANSPARENT,
                                Color.argb((0.14f * intensity * 255).roundToInt().coerceIn(0, 255), fxR, fxG, fxB),
                                Shader.TileMode.CLAMP
                            )
                        }
                        canvas.drawRect(-canvasW / 2f, -canvasH / 2f, canvasW / 2f, canvasH / 2f, p)
                    }
                }
                EffectKernel.AMBIENT_BACKDROP -> {
                    val radius = (max(canvasW, canvasH) * (0.48f + detail * 0.35f)).coerceAtLeast(32f)
                    val shiftX = sin(timePhase * 0.6f) * canvasW * 0.08f
                    val shiftY = cos(timePhase * 0.5f) * canvasH * 0.08f
                    val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        shader = RadialGradient(
                            shiftX, shiftY, radius,
                            intArrayOf(
                                Color.argb((0.32f * intensity * 255).roundToInt().coerceIn(0, 255), fxR, fxG, fxB),
                                Color.argb((0.10f * intensity * 255).roundToInt().coerceIn(0, 255), fxR, fxG, fxB),
                                Color.TRANSPARENT
                            ),
                            floatArrayOf(0f, 0.55f, 1f),
                            Shader.TileMode.CLAMP
                        )
                    }
                    canvas.drawRect(-canvasW / 2f, -canvasH / 2f, canvasW / 2f, canvasH / 2f, p)
                }
                EffectKernel.BOKEH_BACKDROP -> {
                    val orbCount = (8 + (detail * 12).toInt()).coerceIn(8, 20)
                    val fillP = Paint(Paint.ANTI_ALIAS_FLAG).also { applyScreenBlend(it) }
                    val ringP = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 1.4f * scaleRef }.also { applyScreenBlend(it) }
                    for (i in 0 until orbCount) {
                        val ox = sin(i * 1.618f + timePhase * 0.4f) * canvasW * 0.40f
                        val oy = cos(i * 2.13f + timePhase * 0.35f) * canvasH * 0.40f
                        val rad = (14f + (i % 4) * 11f + detail * 16f) * scaleRef
                        val breathe = 0.78f + 0.22f * sin(timePhase * 1.4f + i)
                        val rC = if (i % 2 == 0) fxR else secR
                        val gC = if (i % 2 == 0) fxG else secG
                        val bC = if (i % 2 == 0) fxB else secB
                        fillP.shader = RadialGradient(
                            ox, oy, rad * 1.15f,
                            intArrayOf(
                                Color.argb(((0.16f + (i % 3) * 0.05f) * intensity * breathe * 255).roundToInt().coerceIn(0, 255), rC, gC, bC),
                                Color.argb((0.08f * intensity * breathe * 255).roundToInt().coerceIn(0, 255), rC, gC, bC),
                                Color.TRANSPARENT
                            ),
                            floatArrayOf(0f, 0.65f, 1f), Shader.TileMode.CLAMP
                        )
                        canvas.drawCircle(ox, oy, rad * 1.15f, fillP)
                        ringP.color = Color.argb((0.28f * intensity * breathe * 255).roundToInt().coerceIn(0, 255), rC, gC, bC)
                        canvas.drawCircle(ox, oy, rad * 0.92f, ringP)
                    }
                }
                EffectKernel.GRID_MATRIX -> {
                    val horizonY = if (altMode) -canvasH * 0.08f else 0f
                    val floorH = canvasH / 2f - horizonY
                    val cols = (6 + (detail * 8).toInt()).coerceIn(6, 14)
                    val rows = (6 + (detail * 6).toInt()).coerceIn(6, 12)
                    val scroll = (timePhase * 0.42f) % 1f
                    val hazeR = (max(canvasW, canvasH) * 0.34f).coerceAtLeast(16f)
                    val hazeP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        shader = RadialGradient(
                            0f, horizonY, hazeR,
                            intArrayOf(
                                Color.argb((0.36f * intensity * 255).roundToInt().coerceIn(0, 255), secR, secG, secB),
                                Color.argb((0.16f * intensity * 255).roundToInt().coerceIn(0, 255), fxR, fxG, fxB),
                                Color.TRANSPARENT
                            ),
                            floatArrayOf(0f, 0.55f, 1f), Shader.TileMode.CLAMP
                        )
                    }
                    applyScreenBlend(hazeP)
                    canvas.drawCircle(0f, horizonY, hazeR, hazeP)
                    val p = Paint(Paint.ANTI_ALIAS_FLAG).also { applyScreenBlend(it) }
                    p.strokeWidth = 1.2f * scaleRef
                    p.color = Color.argb(((0.28f + softness * 0.18f) * intensity * 255).roundToInt().coerceIn(0, 255), fxR, fxG, fxB)
                    for (c in -cols / 2..cols / 2) {
                        canvas.drawLine(c * canvasW * 0.045f, horizonY, c * canvasW * 0.24f, canvasH / 2f, p)
                    }
                    for (r in 0 until rows) {
                        val t = ((r / rows.toFloat()) + scroll) % 1f
                        val y = horizonY + t * t * floorH
                        val rC = if (r % 2 == 0) fxR else secR
                        val gC = if (r % 2 == 0) fxG else secG
                        val bC = if (r % 2 == 0) fxB else secB
                        p.color = Color.argb(((0.14f + t * 0.42f) * intensity * 255).roundToInt().coerceIn(0, 255), rC, gC, bC)
                        p.strokeWidth = (0.8f + t * 1.6f) * scaleRef
                        canvas.drawLine(-canvasW / 2f, y, canvasW / 2f, y, p)
                    }
                    val hLineP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        strokeWidth = 1.8f * scaleRef
                        shader = LinearGradient(
                            -canvasW / 2f, horizonY, canvasW / 2f, horizonY,
                            intArrayOf(
                                Color.TRANSPARENT,
                                Color.argb((0.55f * intensity * 255).roundToInt().coerceIn(0, 255), 255, 255, 255),
                                Color.argb((0.48f * intensity * 255).roundToInt().coerceIn(0, 255), fxR, fxG, fxB),
                                Color.TRANSPARENT
                            ),
                            null, Shader.TileMode.CLAMP
                        )
                    }
                    applyScreenBlend(hLineP)
                    canvas.drawLine(-canvasW / 2f, horizonY, canvasW / 2f, horizonY, hLineP)
                }
                EffectKernel.WAVE_WARP -> {
                    val waves = 6
                    val amp = (12f + softness * 14f) * scaleRef * intensity
                    val freq = 2f + detail * 4f
                    val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        style = Paint.Style.STROKE
                        strokeCap = Paint.Cap.ROUND
                    }.also { applyScreenBlend(it) }
                    for (w in 0 until waves) {
                        val baseY = -canvasH * 0.36f + (w / (waves - 1f)) * (canvasH * 0.72f)
                        val path = Path()
                        for (s in 0..28) {
                            val t = s / 28f
                            val x = -canvasW / 2f + t * canvasW
                            val y = baseY + sin(t * freq * PI.toFloat() + timePhase + w * 0.9f) * amp
                            if (s == 0) path.moveTo(x, y) else path.lineTo(x, y)
                        }
                        val rC = if (w % 2 == 0) fxR else secR
                        val gC = if (w % 2 == 0) fxG else secG
                        val bC = if (w % 2 == 0) fxB else secB
                        p.strokeWidth = (1.6f + (w % 2) * 1.1f) * scaleRef
                        p.shader = LinearGradient(
                            -canvasW / 2f, 0f, canvasW / 2f, 0f,
                            intArrayOf(
                                Color.TRANSPARENT,
                                Color.argb((0.34f * intensity * 255).roundToInt().coerceIn(0, 255), rC, gC, bC),
                                Color.argb((0.24f * intensity * 255).roundToInt().coerceIn(0, 255), 255, 255, 255),
                                Color.argb((0.34f * intensity * 255).roundToInt().coerceIn(0, 255), rC, gC, bC),
                                Color.TRANSPARENT
                            ),
                            null, Shader.TileMode.CLAMP
                        )
                        canvas.drawPath(path, p)
                    }
                }
                EffectKernel.CAMERA_SHAKE -> {
                    // Handled directly via EffectCompositor clip transform + zoom crop.
                }
                EffectKernel.FILM_GRAIN -> {
                    val count = (65 + (detail * 115).toInt()).coerceIn(50, 180)
                    val bucket = (timeMs / 42L).toInt()
                    val grainScale = (0.65f + softness * 0.75f) * scaleRef
                    val p = Paint(Paint.ANTI_ALIAS_FLAG)
                    for (idx in 0 until count) {
                        val hx = sin(idx * 12.9898f + bucket * 78.233f) * 43758.5453f
                        val hy = sin(idx * 93.9898f + bucket * 19.133f) * 24634.6345f
                        val gx = ((hx - kotlin.math.floor(hx)) - 0.5f) * canvasW
                        val gy = ((hy - kotlin.math.floor(hy)) - 0.5f) * canvasH
                        val gAlpha = ((0.12f + (idx % 4) * 0.04f) * intensity * 255).roundToInt().coerceIn(0, 90)
                        p.color = if (idx % 3 == 0) Color.argb(gAlpha, 0, 0, 0) else Color.argb(gAlpha, fxR, fxG, fxB)
                        canvas.drawCircle(gx, gy, grainScale * (0.45f + (idx % 3) * 0.28f), p)
                    }
                }
                EffectKernel.LENS_DISTORTION -> {
                    val maxR = (max(canvasW, canvasH) * if (altMode) 0.60f else 0.66f).coerceAtLeast(32f)
                    val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        shader = RadialGradient(
                            0f, 0f, maxR,
                            intArrayOf(
                                Color.TRANSPARENT,
                                Color.TRANSPARENT,
                                Color.argb(((0.24f + softness * 0.18f) * intensity * 255).roundToInt().coerceIn(0, 255), 0, 0, 0),
                                Color.argb(((0.42f + softness * 0.22f) * intensity * 255).roundToInt().coerceIn(0, 255), 0, 0, 0)
                            ),
                            floatArrayOf(0f, 0.50f, 0.80f, 1f),
                            Shader.TileMode.CLAMP
                        )
                    }
                    canvas.drawRect(-canvasW / 2f, -canvasH / 2f, canvasW / 2f, canvasH / 2f, p)
                    val rimP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        shader = RadialGradient(
                            0f, 0f, maxR,
                            intArrayOf(
                                Color.TRANSPARENT,
                                Color.argb((0.12f * intensity * 255).roundToInt().coerceIn(0, 255), fxR, fxG, fxB),
                                Color.argb((0.16f * intensity * 255).roundToInt().coerceIn(0, 255), secR, secG, secB),
                                Color.TRANSPARENT
                            ),
                            floatArrayOf(0.62f, 0.84f, 0.94f, 1f),
                            Shader.TileMode.CLAMP
                        )
                    }.also { applyScreenBlend(it) }
                    canvas.drawCircle(0f, 0f, maxR, rimP)
                }
                EffectKernel.PIXELATE, EffectKernel.HALFTONE -> {
                    val isPix = effect.effectiveKernel == EffectKernel.PIXELATE
                    if (isPix) {
                        if (altMode) {
                            val step = (20f - detail * 10f).coerceAtLeast(8f) * scaleRef
                            val seamAlpha = (0.10f * intensity).coerceIn(0f, 0.16f)
                            val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                                strokeWidth = 0.8f * scaleRef
                                color = Color.argb((seamAlpha * 255).roundToInt().coerceIn(0, 255), fxR, fxG, fxB)
                            }
                            var gx = -canvasW * 0.48f
                            while (gx <= canvasW * 0.48f) {
                                canvas.drawLine(gx, -canvasH / 2f, gx, canvasH / 2f, p)
                                gx += step
                            }
                            var gy = -canvasH * 0.48f
                            while (gy <= canvasH * 0.48f) {
                                canvas.drawLine(-canvasW / 2f, gy, canvasW / 2f, gy, p)
                                gy += step
                            }
                        }
                    } else {
                        val step = (22f - detail * 11f).coerceAtLeast(9f) * scaleRef
                        val maxD = kotlin.math.hypot(canvasW * 0.5f, canvasH * 0.5f).coerceAtLeast(1f)
                        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
                        var row = 0
                        var gy = -canvasH * 0.44f
                        while (gy <= canvasH * 0.44f) {
                            val xOff = if (row % 2 == 1) step * 0.5f else 0f
                            var gx = -canvasW * 0.44f + xOff
                            val rC = if (row % 2 == 0) fxR else secR
                            val gC = if (row % 2 == 0) fxG else secG
                            val bC = if (row % 2 == 0) fxB else secB
                            while (gx <= canvasW * 0.44f) {
                                val radial = (kotlin.math.hypot(gx, gy) / maxD).coerceIn(0f, 1f)
                                val dotR = step * (0.12f + radial * 0.22f)
                                p.color = Color.argb(((0.16f + radial * 0.12f) * intensity * 255).roundToInt().coerceIn(0, 255), rC, gC, bC)
                                canvas.drawCircle(gx, gy, dotR, p)
                                gx += step
                            }
                            row++
                            gy += step
                        }
                    }
                }
                EffectKernel.KALEIDOSCOPE, EffectKernel.MIRROR_SPLIT -> {
                    if (effect.effectiveKernel == EffectKernel.KALEIDOSCOPE && softness > 0.1f) {
                        val r = (min(canvasW, canvasH) * 0.24f).coerceAtLeast(8f)
                        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            shader = RadialGradient(
                                0f, 0f, r,
                                intArrayOf(
                                    Color.argb((0.16f * intensity * softness * 255).roundToInt().coerceIn(0, 255), 255, 255, 255),
                                    Color.argb((0.14f * intensity * softness * 255).roundToInt().coerceIn(0, 255), fxR, fxG, fxB),
                                    Color.TRANSPARENT
                                ),
                                floatArrayOf(0f, 0.5f, 1f), Shader.TileMode.CLAMP
                            )
                        }
                        applyScreenBlend(p)
                        canvas.drawCircle(0f, 0f, r, p)
                    }
                }
                EffectKernel.STARBURST -> {
                    val rays = if (altMode) 8 else 6
                    val r = (max(canvasW, canvasH) * (0.28f + detail * 0.30f)).coerceAtLeast(16f)
                    val coreR = ((10f + softness * 16f) * scaleRef * 2.4f).coerceAtLeast(12f)
                    val haloP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        shader = RadialGradient(
                            0f, 0f, coreR,
                            intArrayOf(
                                Color.argb((0.65f * intensity * 255).roundToInt().coerceIn(0, 255), 255, 255, 255),
                                Color.argb((0.35f * intensity * 255).roundToInt().coerceIn(0, 255), fxR, fxG, fxB),
                                Color.TRANSPARENT
                            ),
                            floatArrayOf(0f, 0.45f, 1f),
                            Shader.TileMode.CLAMP
                        )
                    }
                    canvas.drawCircle(0f, 0f, coreR, haloP)
                    val spike = Path()
                    val spikeP = Paint(Paint.ANTI_ALIAS_FLAG)
                    for (i in 0 until rays) {
                        val a = (i / rays.toFloat()) * 2f * PI.toFloat() + timePhase * 0.45f
                        val halfW = (2.2f + softness * 3.5f) * scaleRef
                        val tipX = cos(a) * r
                        val tipY = sin(a) * r
                        val perpX = -sin(a) * halfW
                        val perpY = cos(a) * halfW
                        spike.reset()
                        spike.moveTo(tipX, tipY)
                        spike.lineTo(perpX, perpY)
                        spike.lineTo(-tipX, -tipY)
                        spike.lineTo(-perpX, -perpY)
                        spike.close()
                        val isEven = i % 2 == 0
                        spikeP.shader = RadialGradient(
                            0f, 0f, r,
                            intArrayOf(
                                Color.argb((0.72f * intensity * 255).roundToInt().coerceIn(0, 255), 255, 255, 255),
                                Color.argb((0.36f * intensity * 255).roundToInt().coerceIn(0, 255), if (isEven) fxR else secR, if (isEven) fxG else secG, if (isEven) fxB else secB),
                                Color.TRANSPARENT
                            ),
                            floatArrayOf(0f, 0.4f, 1f),
                            Shader.TileMode.CLAMP
                        )
                        canvas.drawPath(spike, spikeP)
                    }
                }
                EffectKernel.GLITCH_BLOCK -> {
                    val p = Paint(Paint.ANTI_ALIAS_FLAG).also { applyScreenBlend(it) }
                    for (b in 0 until 7) {
                        val y = (-canvasH * 0.45f) + ((b * 0.145f + (timePhase * 0.32f) % 0.145f) * canvasH)
                        val xShift = sin(timePhase * 7f + b * 2.3f) * 32f * scaleRef * intensity
                        val bandH = (6f + (b % 3) * 4f + detail * 10f) * scaleRef
                        val bandW = canvasW * (0.45f + (b % 3) * 0.16f)
                        val a1 = (0.28f * intensity * 255).roundToInt().coerceIn(0, 255)
                        p.color = if (b % 2 == 0) Color.argb(a1, fxR, fxG, fxB) else Color.argb(a1, 255, 46, 99)
                        canvas.drawRect(-bandW * 0.5f + xShift, y, bandW * 0.5f + xShift, y + bandH, p)
                        val a2 = (0.20f * intensity * 255).roundToInt().coerceIn(0, 255)
                        p.color = if (b % 2 == 0) Color.argb(a2, 0, 240, 255) else Color.argb(a2, secR, secG, secB)
                        canvas.drawRect(-bandW * 0.5f - xShift * 0.6f, y + 2f * scaleRef, bandW * 0.5f - xShift * 0.6f, y + 2f * scaleRef + bandH * 0.45f, p)
                    }
                }
                EffectKernel.VHS_TRACKING -> {
                    val bandY = -canvasH * 0.46f + (((timePhase * 0.36f) % 1f) * canvasH * 0.92f)
                    val bandH = (18f + detail * 32f) * scaleRef
                    val pBand = Paint().apply {
                        shader = LinearGradient(
                            0f, bandY - 8f * scaleRef, 0f, bandY + bandH + 8f * scaleRef,
                            intArrayOf(Color.TRANSPARENT, Color.argb((0.40f * intensity * 255).roundToInt().coerceIn(0, 255), 0, 0, 0), Color.TRANSPARENT),
                            null, Shader.TileMode.CLAMP
                        )
                    }
                    canvas.drawRect(-canvasW / 2f, bandY - 8f * scaleRef, canvasW / 2f, bandY + bandH + 8f * scaleRef, pBand)
                    val pSnow = Paint(Paint.ANTI_ALIAS_FLAG).also { applyScreenBlend(it) }
                    for (s in 0 until 12) {
                        val sy = bandY + (s / 11f) * bandH
                        val sx = sin(timePhase * 13f + s * 3.1f) * 32f * scaleRef * intensity
                        val alpha = ((0.28f + (s % 2) * 0.24f) * intensity * 255).roundToInt().coerceIn(0, 255)
                        pSnow.color = if (s % 3 == 0) Color.argb(alpha, fxR, fxG, fxB) else Color.argb(alpha, 255, 255, 255)
                        pSnow.strokeWidth = (1.1f + (s % 2) * 0.8f) * scaleRef
                        canvas.drawLine(-canvasW * 0.48f + sx, sy, canvasW * 0.48f + sx, sy, pSnow)
                    }
                }
                EffectKernel.LIGHT_LEAK -> {
                    val pulse = 0.78f + 0.22f * sin(timePhase * 1.3f)
                    val driftX = sin(timePhase * 0.65f) * canvasW * 0.14f
                    val driftY = cos(timePhase * 0.48f) * canvasH * 0.10f
                    val radA = (max(canvasW, canvasH) * (0.68f + detail * 0.40f)).coerceAtLeast(32f)
                    val pA = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        shader = RadialGradient(
                            -canvasW * 0.36f + driftX, -canvasH * 0.28f + driftY, radA,
                            intArrayOf(
                                Color.argb((0.52f * intensity * pulse * 255).roundToInt().coerceIn(0, 255), 255, 240, 184),
                                Color.argb((0.40f * intensity * pulse * 255).roundToInt().coerceIn(0, 255), fxR, fxG, fxB),
                                Color.argb((0.20f * intensity * pulse * 255).roundToInt().coerceIn(0, 255), secR, secG, secB),
                                Color.TRANSPARENT
                            ),
                            floatArrayOf(0f, 0.38f, 0.70f, 1f), Shader.TileMode.CLAMP
                        )
                    }
                    canvas.drawRect(-canvasW / 2f, -canvasH / 2f, canvasW / 2f, canvasH / 2f, pA)
                    val pB = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        shader = RadialGradient(
                            canvasW * 0.40f - driftX * 0.7f, canvasH * 0.30f - driftY * 0.6f, radA * 0.78f,
                            intArrayOf(
                                Color.argb((0.34f * intensity * pulse * 255).roundToInt().coerceIn(0, 255), 255, 178, 112),
                                Color.argb((0.28f * intensity * pulse * 255).roundToInt().coerceIn(0, 255), secR, secG, secB),
                                Color.TRANSPARENT
                            ),
                            floatArrayOf(0f, 0.55f, 1f), Shader.TileMode.CLAMP
                        )
                    }
                    canvas.drawRect(-canvasW / 2f, -canvasH / 2f, canvasW / 2f, canvasH / 2f, pB)
                    val pEdge = Paint().apply {
                        shader = LinearGradient(
                            -canvasW / 2f, 0f, canvasW / 2f, 0f,
                            intArrayOf(
                                Color.argb((0.22f * intensity * pulse * 255).roundToInt().coerceIn(0, 255), fxR, fxG, fxB),
                                Color.TRANSPARENT,
                                Color.argb((0.14f * intensity * pulse * 255).roundToInt().coerceIn(0, 255), secR, secG, secB)
                            ),
                            null, Shader.TileMode.CLAMP
                        )
                    }
                    canvas.drawRect(-canvasW / 2f, -canvasH / 2f, canvasW / 2f, canvasH / 2f, pEdge)
                }
                EffectKernel.ANAMORPHIC_FLARE -> {
                    val flareX = cos(timePhase * 0.42f) * canvasW * 0.10f
                    val flareY = sin(timePhase * 0.62f) * canvasH * 0.08f
                    val breath = 0.82f + 0.18f * sin(timePhase * 2.1f)
                    val wideBarH = (26f + detail * 44f) * scaleRef
                    val midBarH = (10f + detail * 16f) * scaleRef
                    val coreBarH = (3f + softness * 5f) * scaleRef
                    val pWide = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        shader = LinearGradient(
                            -canvasW / 2f, 0f, canvasW / 2f, 0f,
                            intArrayOf(
                                Color.TRANSPARENT,
                                Color.argb((0.26f * intensity * breath * 255).roundToInt().coerceIn(0, 255), secR, secG, secB),
                                Color.argb((0.46f * intensity * breath * 255).roundToInt().coerceIn(0, 255), fxR, fxG, fxB),
                                Color.argb((0.26f * intensity * breath * 255).roundToInt().coerceIn(0, 255), secR, secG, secB),
                                Color.TRANSPARENT
                            ), null, Shader.TileMode.CLAMP
                        )
                    }
                    canvas.drawRect(-canvasW / 2f, flareY - wideBarH / 2f, canvasW / 2f, flareY + wideBarH / 2f, pWide)
                    val pMid = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        shader = LinearGradient(
                            -canvasW / 2f, 0f, canvasW / 2f, 0f,
                            intArrayOf(
                                Color.TRANSPARENT,
                                Color.argb((0.58f * intensity * breath * 255).roundToInt().coerceIn(0, 255), fxR, fxG, fxB),
                                Color.argb((0.88f * intensity * breath * 255).roundToInt().coerceIn(0, 255), 255, 255, 255),
                                Color.argb((0.58f * intensity * breath * 255).roundToInt().coerceIn(0, 255), fxR, fxG, fxB),
                                Color.TRANSPARENT
                            ), null, Shader.TileMode.CLAMP
                        )
                    }
                    canvas.drawRect(-canvasW / 2f, flareY - midBarH / 2f, canvasW / 2f, flareY + midBarH / 2f, pMid)
                    val pCore = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        shader = LinearGradient(
                            -canvasW * 0.46f, 0f, canvasW * 0.46f, 0f,
                            intArrayOf(Color.TRANSPARENT, Color.argb((0.94f * intensity * breath * 255).roundToInt().coerceIn(0, 255), 255, 255, 255), Color.TRANSPARENT),
                            null, Shader.TileMode.CLAMP
                        )
                    }
                    canvas.drawRect(-canvasW * 0.46f, flareY - coreBarH / 2f, canvasW * 0.46f, flareY + coreBarH / 2f, pCore)
                    val coreR = ((16f + detail * 24f) * scaleRef * breath * 2.2f).coerceAtLeast(10f)
                    val hotspot = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        shader = RadialGradient(
                            flareX, flareY, coreR,
                            intArrayOf(
                                Color.argb((0.88f * intensity * 255).roundToInt().coerceIn(0, 255), 255, 255, 255),
                                Color.argb((0.48f * intensity * 255).roundToInt().coerceIn(0, 255), fxR, fxG, fxB),
                                Color.TRANSPARENT
                            ), floatArrayOf(0f, 0.45f, 1f), Shader.TileMode.CLAMP
                        )
                    }
                    canvas.drawCircle(flareX, flareY, coreR, hotspot)
                    val iris = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.argb((0.24f * intensity * 255).roundToInt().coerceIn(0, 255), secR, secG, secB)
                    }
                    canvas.drawCircle(-flareX * 1.4f + canvasW * 0.16f, -flareY * 1.2f, (12f + softness * 16f) * scaleRef, iris)
                }
                EffectKernel.TILT_SHIFT -> {
                    val centerFrac = (0.22f + effect.paramB * 0.56f).coerceIn(0.20f, 0.80f)
                    val halfBand = (0.11f + (1f - detail) * 0.16f).coerceIn(0.08f, 0.30f)
                    val topEnd = -canvasH / 2f + (centerFrac - halfBand).coerceIn(0.05f, 0.85f) * canvasH
                    val botStart = -canvasH / 2f + (centerFrac + halfBand).coerceIn(0.15f, 0.95f) * canvasH
                    val aInt = (0.18f * intensity * 255).roundToInt().coerceIn(0, 255)
                    if (topEnd > -canvasH / 2f) {
                        val topPaint = Paint().apply {
                            shader = LinearGradient(0f, -canvasH / 2f, 0f, topEnd, Color.argb(aInt, fxR, fxG, fxB), Color.TRANSPARENT, Shader.TileMode.CLAMP)
                        }
                        canvas.drawRect(-canvasW / 2f, -canvasH / 2f, canvasW / 2f, topEnd, topPaint)
                    }
                    if (botStart < canvasH / 2f) {
                        val botPaint = Paint().apply {
                            shader = LinearGradient(0f, botStart, 0f, canvasH / 2f, Color.TRANSPARENT, Color.argb(aInt, fxR, fxG, fxB), Shader.TileMode.CLAMP)
                        }
                        canvas.drawRect(-canvasW / 2f, botStart, canvasW / 2f, canvasH / 2f, botPaint)
                    }
                }
                EffectKernel.SPEED_LINES -> {
                    val lines = (18 + (detail * 24).toInt()).coerceIn(16, 42)
                    val innerR = min(canvasW, canvasH) * (0.24f + effect.paramB * 0.16f)
                    val outerR = kotlin.math.hypot(canvasW, canvasH) * 0.62f
                    val p = Paint(Paint.ANTI_ALIAS_FLAG).also { applyScreenBlend(it) }
                    val wedge = Path()
                    for (i in 0 until lines) {
                        val a = (i / lines.toFloat()) * 2f * PI.toFloat() + sin(timePhase * 6f + i * 1.3f) * 0.035f
                        val jitter = 0.80f + 0.24f * cos(timePhase * 9f + i * 2.1f)
                        val r0 = innerR * jitter
                        val perpW = (1.6f + (i % 3) * 1.5f + softness * 2.4f) * scaleRef
                        val tx = cos(a); val ty = sin(a)
                        val px = -ty * perpW; val py = tx * perpW
                        wedge.reset()
                        wedge.moveTo(tx * r0, ty * r0)
                        wedge.lineTo(tx * outerR + px, ty * outerR + py)
                        wedge.lineTo(tx * outerR - px, ty * outerR - py)
                        wedge.close()
                        val alpha = ((0.34f + (i % 2) * 0.16f) * intensity * 255).roundToInt().coerceIn(0, 255)
                        p.color = when {
                            i % 3 == 0 -> Color.argb(alpha, 255, 255, 255)
                            i % 2 == 0 -> Color.argb(alpha, fxR, fxG, fxB)
                            else -> Color.argb(alpha, secR, secG, secB)
                        }
                        canvas.drawPath(wedge, p)
                    }
                }
                EffectKernel.STROBE_FLASH -> {
                    val wave = ((sin(timePhase * 6f) + 1f) * 0.5f)
                    val flashAlpha = if (wave > (1f - detail * 0.5f)) intensity * 0.26f else 0f
                    if (flashAlpha > 0.01f) {
                        val p = Paint().apply {
                            color = Color.argb((flashAlpha * 255).roundToInt().coerceIn(0, 255), fxR, fxG, fxB)
                        }
                        canvas.drawRect(-canvasW / 2f, -canvasH / 2f, canvasW / 2f, canvasH / 2f, p)
                    }
                }
                EffectKernel.DUOTONE_GRADE -> {
                    val rad = (max(canvasW, canvasH) * 0.74f).coerceAtLeast(32f)
                    val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        shader = RadialGradient(
                            0f, 0f, rad,
                            Color.TRANSPARENT,
                            Color.argb((0.14f * intensity * 255).roundToInt().coerceIn(0, 255), secR, secG, secB),
                            Shader.TileMode.CLAMP
                        )
                    }
                    canvas.drawRect(-canvasW / 2f, -canvasH / 2f, canvasW / 2f, canvasH / 2f, p)
                }
                EffectKernel.SHARPEN_CLARITY -> {
                    // Applied directly to clip pixels via EffectCompositor ColorMatrix.
                }
                EffectKernel.RAINDROPS -> {
                    val drops = (24 + (detail * 32).toInt()).coerceIn(20, 56)
                    val slant = (effect.paramB - 0.5f) * 32f * scaleRef
                    val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { strokeCap = Paint.Cap.ROUND }
                    for (i in 0 until drops) {
                        val depth = 0.45f + (i % 3) * 0.28f
                        val rx = (((i * 53) % 100) / 100f - 0.5f) * canvasW
                        val ry = (((i * 37 + (timePhase * (78f + depth * 65f)).toInt()) % 100) / 100f - 0.5f) * canvasH
                        val len = (12f + depth * 18f) * scaleRef
                        p.strokeWidth = (0.9f + depth * 1.1f) * scaleRef
                        p.shader = LinearGradient(
                            rx, ry, rx + slant * depth, ry + len,
                            Color.TRANSPARENT, Color.argb(((0.28f + depth * 0.32f) * intensity * 255).roundToInt().coerceIn(0, 255), fxR, fxG, fxB),
                            Shader.TileMode.CLAMP
                        )
                        canvas.drawLine(rx, ry, rx + slant * depth, ry + len, p)
                    }
                }
                EffectKernel.CONFETTI_FALL -> {
                    val pieces = (22 + (detail * 24).toInt()).coerceIn(18, 46)
                    val palette = intArrayOf(
                        Color.rgb(255, 77, 109), Color.rgb(0, 229, 255),
                        Color.rgb(255, 209, 102), Color.rgb(16, 232, 120),
                        Color.rgb(fxR, fxG, fxB), Color.rgb(secR, secG, secB)
                    )
                    val p = Paint(Paint.ANTI_ALIAS_FLAG)
                    val glintP = Paint(Paint.ANTI_ALIAS_FLAG).also { applyScreenBlend(it) }
                    for (i in 0 until pieces) {
                        val depth = 0.55f + (i % 3) * 0.25f
                        val cx = (((i * 61) % 100) / 100f - 0.5f) * canvasW + sin(timePhase * (1.8f + depth) + i) * 14f * scaleRef
                        val cy = (((i * 29 + (timePhase * (36f + depth * 28f)).toInt()) % 100) / 100f - 0.5f) * canvasH
                        val flutter = 0.35f + 0.65f * abs(cos(timePhase * 4.2f + i * 1.3f))
                        val pw = (6.5f * depth * flutter * scaleRef).coerceAtLeast(1.8f * scaleRef)
                        val ph = 4.2f * depth * scaleRef
                        val base = palette[i % palette.size]
                        p.color = Color.argb(((0.76f + 0.16f * flutter) * intensity * 255).roundToInt().coerceIn(0, 255), Color.red(base), Color.green(base), Color.blue(base))
                        canvas.save()
                        canvas.rotate((timePhase * 95f * depth + i * 37f) % 360f, cx, cy)
                        canvas.drawRoundRect(RectF(cx - pw * 0.5f, cy - ph * 0.5f, cx + pw * 0.5f, cy + ph * 0.5f), 1f * scaleRef, 1f * scaleRef, p)
                        if (flutter > 0.85f && i % 2 == 0) {
                            glintP.color = Color.argb((0.72f * intensity * 255).roundToInt().coerceIn(0, 255), 255, 255, 255)
                            canvas.drawCircle(cx, cy, 1.4f * scaleRef, glintP)
                        }
                        canvas.restore()
                    }
                }
                EffectKernel.SHADOW_DROP -> {
                    val depth = (7f + detail * 14f) * scaleRef
                    val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
                    for (step in 1..6) {
                        val frac = step / 6f
                        val spread = depth * frac * 0.55f
                        p.color = Color.argb(((0.32f / (step * 0.78f)) * intensity * 255).roundToInt().coerceIn(0, 255), 0, 0, 0)
                        p.strokeWidth = (2.4f + step * 2.6f) * scaleRef
                        val rect = RectF(-canvasW * 0.47f + depth * 0.35f - spread, -canvasH * 0.47f + depth * 0.52f - spread, canvasW * 0.47f + depth * 0.35f + spread, canvasH * 0.47f + depth * 0.52f + spread)
                        canvas.drawRoundRect(rect, (10f + step * 3.2f) * scaleRef, (10f + step * 3.2f) * scaleRef, p)
                    }
                    applyScreenBlend(p)
                    p.strokeWidth = 1.3f * scaleRef
                    p.color = Color.argb((0.28f * intensity * 255).roundToInt().coerceIn(0, 255), fxR, fxG, fxB)
                    canvas.drawRoundRect(RectF(-canvasW * 0.48f, -canvasH * 0.48f, canvasW * 0.48f, canvasH * 0.48f), 12f * scaleRef, 12f * scaleRef, p)
                }
                EffectKernel.CINEMA_BARS -> {
                    val barH = canvasH * (0.08f + detail * 0.12f) * intensity
                    val p = Paint().apply {
                        color = Color.argb(245, fxR, fxG, fxB)
                    }
                    canvas.drawRect(-canvasW / 2f, -canvasH / 2f, canvasW / 2f, -canvasH / 2f + barH, p)
                    canvas.drawRect(-canvasW / 2f, canvasH / 2f - barH, canvasW / 2f, canvasH / 2f, p)
                }
                EffectKernel.VIEWFINDER_HUD -> {
                    val padX = canvasW * 0.41f
                    val padY = canvasH * 0.41f
                    val arm = (16f + detail * 16f) * scaleRef
                    val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        strokeWidth = 2f * scaleRef
                        strokeCap = Paint.Cap.ROUND
                        color = Color.argb((0.82f * intensity * 255).roundToInt().coerceIn(0, 255), fxR, fxG, fxB)
                    }
                    if (altMode) {
                        val guideP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            strokeWidth = 0.9f * scaleRef
                            color = Color.argb((0.22f * intensity * 255).roundToInt().coerceIn(0, 255), fxR, fxG, fxB)
                        }
                        canvas.drawLine(-canvasW / 6f, -padY, -canvasW / 6f, padY, guideP)
                        canvas.drawLine(canvasW / 6f, -padY, canvasW / 6f, padY, guideP)
                        canvas.drawLine(-padX, -canvasH / 6f, padX, -canvasH / 6f, guideP)
                        canvas.drawLine(-padX, canvasH / 6f, padX, canvasH / 6f, guideP)
                    }
                    canvas.drawLine(-padX, -padY, -padX + arm, -padY, p)
                    canvas.drawLine(-padX, -padY, -padX, -padY + arm, p)
                    canvas.drawLine(padX, -padY, padX - arm, -padY, p)
                    canvas.drawLine(padX, -padY, padX, -padY + arm, p)
                    canvas.drawLine(-padX, padY, -padX + arm, padY, p)
                    canvas.drawLine(-padX, padY, -padX, padY - arm, p)
                    canvas.drawLine(padX, padY, padX - arm, padY, p)
                    canvas.drawLine(padX, padY, padX, padY - arm, p)
                    val tickP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        strokeWidth = 1.2f * scaleRef
                        color = Color.argb((0.48f * intensity * 255).roundToInt().coerceIn(0, 255), secR, secG, secB)
                    }
                    for (t in -2..2) {
                        val ty = t * canvasH * 0.08f
                        val tw = (if (t == 0) 8f else 4f) * scaleRef
                        canvas.drawLine(padX - tw, ty, padX, ty, tickP)
                        canvas.drawLine(-padX, ty, -padX + tw, ty, tickP)
                    }
                    canvas.drawLine(-9f * scaleRef, 0f, 9f * scaleRef, 0f, p)
                    canvas.drawLine(0f, -9f * scaleRef, 0f, 9f * scaleRef, p)
                    if (sin(timePhase * 3.5f) > -0.2f) {
                        val recX = padX - 12f * scaleRef; val recY = -padY + 12f * scaleRef
                        val halo = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            shader = RadialGradient(recX, recY, 11f * scaleRef, Color.argb((0.65f * intensity * 255).roundToInt().coerceIn(0, 255), 255, 59, 92), Color.TRANSPARENT, Shader.TileMode.CLAMP)
                        }
                        applyScreenBlend(halo)
                        canvas.drawCircle(recX, recY, 11f * scaleRef, halo)
                        val rec = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            color = Color.argb((0.94f * intensity * 255).roundToInt().coerceIn(0, 255), 255, 59, 92)
                        }
                        canvas.drawCircle(recX, recY, 4.6f * scaleRef, rec)
                    }
                }
                EffectKernel.THERMAL_HEAT -> {
                    val radius = (max(canvasW, canvasH) * 0.68f).coerceAtLeast(32f)
                    val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        shader = RadialGradient(
                            0f, 0f, radius,
                            intArrayOf(
                                Color.TRANSPARENT,
                                Color.argb((0.10f * intensity * 255).roundToInt().coerceIn(0, 255), fxR, fxG, fxB),
                                Color.argb((0.24f * intensity * 255).roundToInt().coerceIn(0, 255), 46, 16, 101)
                            ),
                            floatArrayOf(0f, 0.58f, 1f),
                            Shader.TileMode.CLAMP
                        )
                    }
                    canvas.drawRect(-canvasW / 2f, -canvasH / 2f, canvasW / 2f, canvasH / 2f, p)
                }
                EffectKernel.NIGHT_VISION -> {
                    val scanP = Paint().apply {
                        color = Color.argb((0.08f * intensity * 255).roundToInt().coerceIn(0, 255), fxR, fxG, fxB)
                        strokeWidth = 1f
                    }
                    val spacing = (6f * scaleRef).coerceAtLeast(3f)
                    var ly = -canvasH / 2f
                    while (ly < canvasH / 2f) {
                        canvas.drawLine(-canvasW / 2f, ly, canvasW / 2f, ly, scanP)
                        ly += spacing
                    }
                    val scopeRad = (min(canvasW, canvasH) * 0.56f).coerceAtLeast(32f)
                    val pScope = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        shader = RadialGradient(
                            0f, 0f, scopeRad,
                            intArrayOf(
                                Color.TRANSPARENT,
                                Color.TRANSPARENT,
                                Color.argb((0.75f * intensity * 255).roundToInt().coerceIn(0, 255), 0, 0, 0)
                            ),
                            floatArrayOf(0f, 0.65f, 1f),
                            Shader.TileMode.CLAMP
                        )
                    }
                    canvas.drawRect(-canvasW / 2f, -canvasH / 2f, canvasW / 2f, canvasH / 2f, pScope)
                }
                EffectKernel.OLD_FILM_SCRATCH -> {
                    val scratches = (3 + (detail * 5).toInt()).coerceIn(2, 8)
                    val bucket = (timeMs / 65L).toInt()
                    val p = Paint(Paint.ANTI_ALIAS_FLAG)
                    for (i in 0 until scratches) {
                        val jitter = sin(bucket * 17.3f + i * 11.7f)
                        val sx = sin(timePhase * 3.2f + i * 2.1f) * canvasW * 0.44f
                        val tilt = jitter * 5f * scaleRef
                        val aInt = ((0.18f + abs(jitter) * 0.28f) * intensity * 255).roundToInt().coerceIn(0, 148)
                        p.strokeWidth = (0.8f + (i % 2) * 0.7f) * scaleRef
                        p.color = Color.argb(aInt, fxR, fxG, fxB)
                        canvas.drawLine(sx, -canvasH / 2f, sx + tilt, canvasH / 2f, p)
                    }
                    val specks = (5 + (softness * 9).toInt()).coerceIn(4, 14)
                    for (d in 0 until specks) {
                        val hx = sin(d * 31.7f + bucket * 57.1f) * 43758.5453f
                        val hy = cos(d * 71.3f + bucket * 19.9f) * 24634.6345f
                        val dx = ((hx - kotlin.math.floor(hx)) - 0.5f) * canvasW
                        val dy = ((hy - kotlin.math.floor(hy)) - 0.5f) * canvasH
                        val aInt = (0.46f * intensity * 255).roundToInt().coerceIn(0, 255)
                        p.color = if (d % 3 == 0) Color.argb(aInt, 255, 234, 196) else Color.argb(aInt, 26, 14, 6)
                        canvas.drawCircle(dx, dy, (1.0f + (d % 3) * 0.7f) * scaleRef, p)
                    }
                    val flick = 0.76f + 0.24f * sin(timePhase * 15.7f)
                    val vigR = (max(canvasW, canvasH) * 0.66f).coerceAtLeast(24f)
                    val vigP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        shader = RadialGradient(0f, 0f, vigR, Color.TRANSPARENT, Color.argb((0.34f * intensity * flick * 255).roundToInt().coerceIn(0, 255), 26, 15, 5), Shader.TileMode.CLAMP)
                    }
                    canvas.drawRect(-canvasW / 2f, -canvasH / 2f, canvasW / 2f, canvasH / 2f, vigP)
                }
                EffectKernel.SKETCH_CONTOUR -> {
                    val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        style = Paint.Style.STROKE
                        strokeWidth = 0.9f * scaleRef
                        color = Color.argb((0.08f * intensity * 255).roundToInt().coerceIn(0, 255), fxR, fxG, fxB)
                    }
                    for (i in -4..4) {
                        val jitter = sin(i * 4.7f + detail * 6f) * 5f * scaleRef
                        canvas.drawLine(-canvasW * 0.48f, i * canvasH * 0.11f + jitter, canvasW * 0.48f, i * canvasH * 0.11f + 14f * scaleRef - jitter, p)
                    }
                    if (altMode) {
                        p.strokeWidth = 0.8f * scaleRef
                        p.color = Color.argb((0.07f * intensity * 255).roundToInt().coerceIn(0, 255), secR, secG, secB)
                        for (i in -3..3) {
                            canvas.drawLine(i * canvasW * 0.14f, -canvasH * 0.48f, i * canvasW * 0.14f - 16f * scaleRef, canvasH * 0.48f, p)
                        }
                    }
                }
                EffectKernel.CRT_CURVATURE -> {
                    val r = (18f + detail * 24f) * scaleRef
                    val pOuter = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        style = Paint.Style.STROKE
                        strokeWidth = 14f * scaleRef
                        color = Color.argb((0.62f * intensity * 255).roundToInt().coerceIn(0, 255), 0, 0, 0)
                    }
                    canvas.drawRoundRect(RectF(-canvasW * 0.50f, -canvasH * 0.50f, canvasW * 0.50f, canvasH * 0.50f), r, r, pOuter)
                    pOuter.strokeWidth = 6f * scaleRef
                    pOuter.color = Color.argb((0.34f * intensity * 255).roundToInt().coerceIn(0, 255), 0, 0, 0)
                    canvas.drawRoundRect(RectF(-canvasW * 0.48f, -canvasH * 0.48f, canvasW * 0.48f, canvasH * 0.48f), r * 0.88f, r * 0.88f, pOuter)
                    val pInner = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        style = Paint.Style.STROKE
                        strokeWidth = 1.6f * scaleRef
                        color = Color.argb((0.30f * intensity * 255).roundToInt().coerceIn(0, 255), fxR, fxG, fxB)
                    }.also { applyScreenBlend(it) }
                    canvas.drawRoundRect(RectF(-canvasW * 0.47f, -canvasH * 0.47f, canvasW * 0.47f, canvasH * 0.47f), r * 0.82f, r * 0.82f, pInner)
                    val glintP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        strokeWidth = 10f * scaleRef
                        strokeCap = Paint.Cap.ROUND
                        shader = LinearGradient(-canvasW * 0.40f, -canvasH * 0.44f, -canvasW * 0.12f, -canvasH * 0.16f, Color.argb((0.16f * intensity * 255).roundToInt().coerceIn(0, 255), 255, 255, 255), Color.TRANSPARENT, Shader.TileMode.CLAMP)
                    }.also { applyScreenBlend(it) }
                    canvas.drawLine(-canvasW * 0.40f, -canvasH * 0.44f, -canvasW * 0.12f, -canvasH * 0.16f, glintP)
                }
                EffectKernel.AUDIO_SPECTRUM -> {
                    val barCount = 20
                    val totalW = canvasW * 0.80f
                    val step = totalW / barCount
                    val baseLineY = canvasH * 0.38f
                    val barP = Paint(Paint.ANTI_ALIAS_FLAG)
                    val reflP = Paint(Paint.ANTI_ALIAS_FLAG)
                    for (i in 0 until barCount) {
                        val norm = 0.22f + 0.78f * abs(sin(timePhase * 3.8f + i * 0.62f))
                        val barH = norm * canvasH * (0.14f + detail * 0.22f) * intensity
                        val bx = -totalW / 2f + i * step + 1.5f * scaleRef
                        val bw = (step - 3f * scaleRef).coerceAtLeast(2f)
                        barP.shader = LinearGradient(
                            0f, baseLineY - barH, 0f, baseLineY,
                            intArrayOf(
                                Color.argb(235, 255, 255, 255),
                                Color.argb((0.88f * intensity * 255).roundToInt().coerceIn(0, 255), fxR, fxG, fxB),
                                Color.argb((0.76f * intensity * 255).roundToInt().coerceIn(0, 255), secR, secG, secB)
                            ), null, Shader.TileMode.CLAMP
                        )
                        canvas.drawRoundRect(RectF(bx, baseLineY - barH, bx + bw, baseLineY), 3f * scaleRef, 3f * scaleRef, barP)
                        reflP.shader = LinearGradient(
                            0f, baseLineY + 2f * scaleRef, 0f, baseLineY + barH * 0.38f,
                            Color.argb((0.26f * intensity * 255).roundToInt().coerceIn(0, 255), secR, secG, secB), Color.TRANSPARENT, Shader.TileMode.CLAMP
                        )
                        canvas.drawRoundRect(RectF(bx, baseLineY + 2f * scaleRef, bx + bw, baseLineY + barH * 0.38f), 2f * scaleRef, 2f * scaleRef, reflP)
                    }
                }
                EffectKernel.SPOTLIGHT_BEAM -> {
                    val swayX = sin(timePhase * 0.8f) * canvasW * 0.16f
                    val spread = canvasW * (0.30f + detail * 0.22f)
                    val beam = Path().apply {
                        moveTo(swayX - 22f * scaleRef, -canvasH / 2f)
                        lineTo(swayX + 22f * scaleRef, -canvasH / 2f)
                        lineTo(spread + swayX, canvasH / 2f)
                        lineTo(-spread + swayX, canvasH / 2f)
                        close()
                    }
                    val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        shader = LinearGradient(
                            0f, -canvasH / 2f, 0f, canvasH / 2f,
                            intArrayOf(
                                Color.argb((0.42f * intensity * 255).roundToInt().coerceIn(0, 255), 255, 255, 255),
                                Color.argb((0.34f * intensity * 255).roundToInt().coerceIn(0, 255), fxR, fxG, fxB),
                                Color.TRANSPARENT
                            ), null, Shader.TileMode.CLAMP
                        )
                    }.also { applyScreenBlend(it) }
                    canvas.drawPath(beam, p)
                    val innerBeam = Path().apply {
                        moveTo(swayX - 8f * scaleRef, -canvasH / 2f)
                        lineTo(swayX + 8f * scaleRef, -canvasH / 2f)
                        lineTo(spread * 0.45f + swayX, canvasH / 2f)
                        lineTo(-spread * 0.45f + swayX, canvasH / 2f)
                        close()
                    }
                    val pInner = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        shader = LinearGradient(0f, -canvasH / 2f, 0f, canvasH / 2f, Color.argb((0.28f * intensity * 255).roundToInt().coerceIn(0, 255), 255, 255, 255), Color.TRANSPARENT, Shader.TileMode.CLAMP)
                    }.also { applyScreenBlend(it) }
                    canvas.drawPath(innerBeam, pInner)
                    val moteP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.argb((0.36f * intensity * 255).roundToInt().coerceIn(0, 255), 255, 255, 255)
                    }.also { applyScreenBlend(it) }
                    for (m in 0 until 8) {
                        val mx = swayX + sin(timePhase * 1.1f + m * 2.1f) * spread * 0.35f
                        val my = -canvasH * 0.30f + ((m * 0.12f + timePhase * 0.08f) % 0.72f) * canvasH
                        canvas.drawCircle(mx, my, 1.6f * scaleRef, moteP)
                    }
                }
                EffectKernel.EDGE_FEATHER -> {
                    val radius = (max(canvasW, canvasH) * (0.62f - detail * 0.18f)).coerceAtLeast(32f)
                    val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        shader = RadialGradient(
                            0f, 0f, radius,
                            Color.TRANSPARENT,
                            Color.argb((0.75f * intensity * 255).roundToInt().coerceIn(0, 255), fxR, fxG, fxB),
                            Shader.TileMode.CLAMP
                        )
                    }
                    canvas.drawRect(-canvasW / 2f, -canvasH / 2f, canvasW / 2f, canvasH / 2f, p)
                }
                EffectKernel.ZOOM_PULSE,
                EffectKernel.DEPTH_3D_EXTRUDE -> {
                    // Handled directly via EffectCompositor clip scale / 3D perspective extrusion.
                }
                EffectKernel.SOLARIZE_INVERT -> {
                    if (altMode) {
                        val r = (max(canvasW, canvasH) * 0.68f).coerceAtLeast(32f)
                        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            shader = RadialGradient(
                                0f, 0f, r,
                                Color.TRANSPARENT,
                                Color.argb((0.14f * intensity * 255).roundToInt().coerceIn(0, 255), fxR, fxG, fxB),
                                Shader.TileMode.CLAMP
                            )
                        }
                        canvas.drawRect(-canvasW / 2f, -canvasH / 2f, canvasW / 2f, canvasH / 2f, p)
                    }
                }
                EffectKernel.FROSTED_GLASS -> {
                    val r = (max(canvasW, canvasH) * 0.68f).coerceAtLeast(32f)
                    val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        shader = RadialGradient(
                            0f, 0f, r,
                            Color.argb((0.10f * intensity * 255).roundToInt().coerceIn(0, 255), fxR, fxG, fxB),
                            Color.argb((0.18f * intensity * 255).roundToInt().coerceIn(0, 255), 255, 255, 255),
                            Shader.TileMode.CLAMP
                        )
                    }
                    canvas.drawRect(-canvasW / 2f, -canvasH / 2f, canvasW / 2f, canvasH / 2f, p)
                }
                EffectKernel.FOG_MIST -> {
                    for (layer in 0 until 3) {
                        val drift = sin(timePhase * (0.45f + layer * 0.18f) + layer * 1.9f) * canvasW * 0.14f
                        val baseY = canvasH * (0.04f + layer * 0.14f)
                        val fogPath = Path().apply {
                            moveTo(-canvasW * 0.65f + drift, canvasH * 0.55f)
                            lineTo(-canvasW * 0.65f + drift, baseY)
                            cubicTo(
                                -canvasW * 0.15f + drift, baseY - 38f * scaleRef,
                                canvasW * 0.25f + drift, baseY + 32f * scaleRef,
                                canvasW * 0.65f + drift, baseY - 14f * scaleRef
                            )
                            lineTo(canvasW * 0.65f + drift, canvasH * 0.55f)
                            close()
                        }
                        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            shader = LinearGradient(
                                0f, baseY - 30f * scaleRef, 0f, canvasH * 0.52f,
                                Color.argb(((0.18f + layer * 0.10f) * intensity * 255).roundToInt().coerceIn(0, 255), fxR, fxG, fxB),
                                Color.argb(((0.28f + layer * 0.08f) * intensity * 255).roundToInt().coerceIn(0, 255), secR, secG, secB),
                                Shader.TileMode.CLAMP
                            )
                        }
                        canvas.drawPath(fogPath, p)
                    }
                }
                EffectKernel.PLASMA_WAVE -> {
                    val radius = (max(canvasW, canvasH) * (0.42f + detail * 0.18f)).coerceAtLeast(24f)
                    val p = Paint(Paint.ANTI_ALIAS_FLAG).also { applyScreenBlend(it) }
                    for (i in 0 until 6) {
                        val phase = timePhase * (1.0f + i * 0.15f) + i * 1.1f
                        val cy = sin(phase) * canvasH * (0.22f + detail * 0.16f)
                        val cx = cos(phase * 0.7f) * canvasW * 0.22f
                        val rC = if (i % 2 == 0) fxR else secR
                        val gC = if (i % 2 == 0) fxG else secG
                        val bC = if (i % 2 == 0) fxB else secB
                        p.shader = RadialGradient(
                            cx, cy, radius,
                            intArrayOf(
                                Color.argb((0.16f * intensity * 255).roundToInt().coerceIn(0, 102), 255, 255, 255),
                                Color.argb((0.38f * intensity * 255).roundToInt().coerceIn(0, 217), rC, gC, bC),
                                Color.TRANSPARENT
                            ),
                            floatArrayOf(0f, 0.50f, 1f), Shader.TileMode.CLAMP
                        )
                        canvas.drawCircle(cx, cy, radius, p)
                    }
                }
                EffectKernel.AURORA_RIBBONS -> {
                    val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        style = Paint.Style.STROKE
                        strokeCap = Paint.Cap.ROUND
                        strokeWidth = canvasH * (0.14f + detail * 0.12f)
                    }.also { applyScreenBlend(it) }
                    val ribbonPath = Path()
                    for (i in 0 until 4) {
                        val yBase = -canvasH * 0.26f + i * canvasH * 0.15f
                        val swayA = sin(timePhase * 0.85f + i * 1.3f) * canvasH * 0.11f
                        val swayB = cos(timePhase * 0.72f + i * 1.7f) * canvasH * 0.11f
                        ribbonPath.reset()
                        ribbonPath.moveTo(-canvasW * 0.55f, yBase)
                        ribbonPath.cubicTo(-canvasW * 0.18f, yBase + swayA, canvasW * 0.18f, yBase - swayB, canvasW * 0.55f, yBase + swayA * 0.4f)
                        val rA = if (i % 2 == 0) fxR else secR; val gA = if (i % 2 == 0) fxG else secG; val bA = if (i % 2 == 0) fxB else secB
                        val rB = if (i % 2 == 0) secR else fxR; val gB = if (i % 2 == 0) secG else fxG; val bB = if (i % 2 == 0) secB else fxB
                        p.shader = LinearGradient(
                            -canvasW * 0.55f, 0f, canvasW * 0.55f, 0f,
                            intArrayOf(
                                Color.TRANSPARENT,
                                Color.argb((0.42f * intensity * 255).roundToInt().coerceIn(0, 255), rA, gA, bA),
                                Color.argb((0.36f * intensity * 255).roundToInt().coerceIn(0, 255), rB, gB, bB),
                                Color.TRANSPARENT
                            ), null, Shader.TileMode.CLAMP
                        )
                        canvas.drawPath(ribbonPath, p)
                    }
                }
                EffectKernel.TUNNEL_RINGS -> {
                    val ringCount = (7 + (detail * 9).toInt()).coerceIn(6, 16)
                    val maxR = max(canvasW, canvasH) * 0.68f
                    val drift = (timePhase * 0.35f) % 1f
                    val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }.also { applyScreenBlend(it) }
                    for (i in 0 until ringCount) {
                        val frac = ((i / ringCount.toFloat()) + drift) % 1f
                        val radius = (frac * frac * maxR).coerceAtLeast(4f)
                        val aInt = (0.64f * (1f - frac * 0.55f) * intensity * 255f).roundToInt().coerceIn(0, 255)
                        p.color = if (i % 2 == 0) Color.argb(aInt, fxR, fxG, fxB) else Color.argb(aInt, secR, secG, secB)
                        p.strokeWidth = (1.6f + frac * 5.2f) * scaleRef
                        canvas.drawCircle(sin(timePhase + i * 0.4f) * canvasW * 0.04f, cos(timePhase + i * 0.4f) * canvasH * 0.04f, radius, p)
                    }
                }
                EffectKernel.STARFIELD_WARP -> {
                    val stars = (24 + (detail * 32).toInt()).coerceIn(20, 56)
                    val maxR = max(canvasW, canvasH) * 0.68f
                    val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { strokeCap = Paint.Cap.ROUND }.also { applyScreenBlend(it) }
                    val headP = Paint(Paint.ANTI_ALIAS_FLAG)
                    for (i in 0 until stars) {
                        val angle = i * 2.39996f
                        val speedNorm = 0.45f + (i % 5) * 0.16f
                        val progress = ((timePhase * 0.48f * speedNorm + i * 0.13f) % 1f)
                        val r0 = progress * maxR
                        val r1 = (progress + 0.10f + effect.paramB * 0.10f) * maxR
                        val aInt = (0.82f * progress * intensity * 255f).roundToInt().coerceIn(0, 255)
                        p.color = if (i % 3 == 0) Color.argb(aInt, secR, secG, secB) else Color.argb(aInt, fxR, fxG, fxB)
                        p.strokeWidth = (1.2f + progress * 2.4f) * scaleRef
                        val tx = cos(angle) * r1; val ty = sin(angle) * r1
                        canvas.drawLine(cos(angle) * r0, sin(angle) * r0, tx, ty, p)
                        headP.color = Color.argb((0.88f * progress * intensity * 255f).roundToInt().coerceIn(0, 255), 255, 255, 255)
                        canvas.drawCircle(tx, ty, (0.8f + progress * 1.4f) * scaleRef, headP)
                    }
                }
                EffectKernel.LIQUID_MESH -> {
                    val radius = (min(canvasW, canvasH) * (0.36f + detail * 0.24f)).coerceAtLeast(24f)
                    val p = Paint(Paint.ANTI_ALIAS_FLAG).also { applyScreenBlend(it) }
                    for (i in 0 until 5) {
                        val angle = timePhase * (0.72f + i * 0.10f) + i * (2f * PI.toFloat() / 5f)
                        val bx = cos(angle) * canvasW * 0.24f
                        val by = sin(angle * 1.3f) * canvasH * 0.22f
                        val rC = if (i % 2 == 0) fxR else secR; val gC = if (i % 2 == 0) fxG else secG; val bC = if (i % 2 == 0) fxB else secB
                        p.shader = RadialGradient(
                            bx, by, radius,
                            intArrayOf(
                                Color.argb((0.22f * intensity * 255).roundToInt().coerceIn(0, 255), 255, 255, 255),
                                Color.argb((0.48f * intensity * 255).roundToInt().coerceIn(0, 255), rC, gC, bC),
                                Color.TRANSPARENT
                            ),
                            floatArrayOf(0f, 0.45f, 1f), Shader.TileMode.CLAMP
                        )
                        canvas.drawCircle(bx, by, radius, p)
                    }
                }
                EffectKernel.RADIAL_CHECKER -> {
                    val cellSize = ((28f + (1f - detail) * 44f) * scaleRef).coerceAtLeast(16f)
                    val shiftX = (timePhase * 34f * scaleRef) % (cellSize * 2f)
                    val shiftY = (timePhase * 22f * scaleRef) % (cellSize * 2f)
                    val cols = ((canvasW / cellSize).toInt() + 4).coerceAtMost(24)
                    val rows = ((canvasH / cellSize).toInt() + 4).coerceAtMost(24)
                    val startX = -canvasW / 2f - cellSize * 2f + shiftX
                    val startY = -canvasH / 2f - cellSize * 2f + shiftY
                    val p = Paint().apply {
                        color = Color.argb((0.22f * intensity * 255).roundToInt().coerceIn(0, 255), fxR, fxG, fxB)
                    }
                    for (r in 0 until rows) {
                        for (c in 0 until cols) {
                            if ((r + c) % 2 == 0) {
                                canvas.drawRect(
                                    startX + c * cellSize,
                                    startY + r * cellSize,
                                    startX + (c + 1) * cellSize,
                                    startY + (r + 1) * cellSize,
                                    p
                                )
                            }
                        }
                    }
                }
                EffectKernel.HOLOGRAM_SCAN -> {
                    val bandCount = (7 + (detail * 10).toInt()).coerceIn(6, 17)
                    val barThick = (1.5f + softness * 4.5f) * scaleRef
                    val drift = (timePhase * 0.55f) % 1f
                    val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        strokeWidth = barThick
                    }.also { applyScreenBlend(it) }
                    for (i in 0 until bandCount) {
                        val frac = ((i / bandCount.toFloat()) + drift) % 1f
                        val isEven = i % 2 == 0
                        val rC = if (isEven) fxR else secR
                        val gC = if (isEven) fxG else secG
                        val bC = if (isEven) fxB else secB
                        if (!altMode) {
                            val yPos = -canvasH / 2f + frac * canvasH
                            val flicker = 0.45f + 0.55f * abs(sin(timePhase * 4.2f + i * 1.3f))
                            p.color = Color.argb((0.38f * flicker * intensity * 255).roundToInt().coerceIn(0, 230), rC, gC, bC)
                            canvas.drawLine(-canvasW / 2f, yPos, canvasW / 2f, yPos, p)
                        } else {
                            val xPos = -canvasW / 2f + frac * canvasW
                            val flicker = 0.45f + 0.55f * abs(sin(timePhase * 4.2f + i * 1.3f))
                            p.color = Color.argb((0.36f * flicker * intensity * 255).roundToInt().coerceIn(0, 230), rC, gC, bC)
                            canvas.drawLine(xPos, -canvasH / 2f, xPos, canvasH / 2f, p)
                        }
                    }
                    // Bright rolling projection beam bar
                    val sweepPos = -canvasH / 2f + ((timePhase * 0.42f) % 1f) * canvasH
                    val beamH = (18f + softness * 24f) * scaleRef
                    val sweepP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        shader = LinearGradient(
                            0f, sweepPos - beamH * 0.5f, 0f, sweepPos + beamH * 0.5f,
                            intArrayOf(
                                Color.TRANSPARENT,
                                Color.argb((0.34f * intensity * 255).roundToInt().coerceIn(0, 255), fxR, fxG, fxB),
                                Color.argb((0.52f * intensity * 255).roundToInt().coerceIn(0, 255), 255, 255, 255),
                                Color.TRANSPARENT
                            ),
                            null,
                            Shader.TileMode.CLAMP
                        )
                    }.also { applyScreenBlend(it) }
                    canvas.drawRect(-canvasW / 2f, sweepPos - beamH * 0.5f, canvasW / 2f, sweepPos + beamH * 0.5f, sweepP)
                }
                EffectKernel.WATER_RIPPLE -> {
                    val ripples = (4 + (detail * 6).toInt()).coerceIn(3, 10)
                    val maxR = min(canvasW, canvasH) * 0.58f
                    val phaseLoop = (timePhase * 0.45f) % 1f
                    val baseStroke = (1.6f + softness * 4.2f) * scaleRef
                    val centers = if (altMode) {
                        listOf((-canvasW * 0.14f) to (-canvasH * 0.08f), (canvasW * 0.14f) to (canvasH * 0.08f))
                    } else {
                        listOf(0f to 0f)
                    }
                    val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }.also { applyScreenBlend(it) }
                    val crestP = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }.also { applyScreenBlend(it) }
                    centers.forEachIndexed { cIdx, (cx, cy) ->
                        val rC = if (cIdx == 0) fxR else secR
                        val gC = if (cIdx == 0) fxG else secG
                        val bC = if (cIdx == 0) fxB else secB
                        for (i in 0 until ripples) {
                            val frac = ((i / ripples.toFloat()) + phaseLoop) % 1f
                            val r = (frac * maxR).coerceAtLeast(4f)
                            val fade = (1f - frac) * 0.58f * intensity
                            p.color = Color.argb((fade.coerceIn(0f, 0.85f) * 255).roundToInt(), rC, gC, bC)
                            p.strokeWidth = baseStroke * (1.2f - frac * 0.55f).coerceAtLeast(0.5f)
                            canvas.drawCircle(cx, cy, r, p)
                            crestP.color = Color.argb(((fade * 0.55f).coerceIn(0f, 0.65f) * 255).roundToInt(), 255, 255, 255)
                            crestP.strokeWidth = (baseStroke * 0.35f).coerceAtLeast(0.8f * scaleRef)
                            canvas.drawCircle(cx, cy, (r * 0.96f).coerceAtLeast(2f), crestP)
                        }
                    }
                }
                EffectKernel.HEX_PIXELATE -> {
                    val cellR = ((14f + (1f - detail) * 28f) * scaleRef).coerceAtLeast(10f)
                    val dxStep = cellR * 1.65f
                    val dyStep = cellR * 1.45f
                    val cols = ((canvasW / dxStep).toInt() + 2).coerceAtMost(18)
                    val rows = ((canvasH / dyStep).toInt() + 2).coerceAtMost(18)
                    val startX = -canvasW / 2f
                    val startY = -canvasH / 2f
                    val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        style = if (altMode) Paint.Style.FILL else Paint.Style.STROKE
                        strokeWidth = (1.1f + softness * 1.6f) * scaleRef
                    }.also { applyScreenBlend(it) }
                    val hexPath = Path()
                    for (r in 0 until rows) {
                        val xOffset = if (r % 2 == 1) dxStep * 0.5f else 0f
                        for (c in 0 until cols) {
                            val cx = startX + c * dxStep + xOffset
                            val cy = startY + r * dyStep
                            val wave = 0.5f + 0.5f * sin(timePhase + r * 0.7f + c * 0.5f)
                            val isEven = (r + c) % 2 == 0
                            val rC = if (isEven) fxR else secR
                            val gC = if (isEven) fxG else secG
                            val bC = if (isEven) fxB else secB
                            val alphaFrac = if (altMode) (0.14f + 0.22f * wave) else (0.24f + 0.28f * wave)
                            p.color = Color.argb((alphaFrac * intensity * 255).roundToInt().coerceIn(0, 255), rC, gC, bC)
                            hexPath.reset()
                            val hexRad = cellR * (0.72f + (1f - softness) * 0.18f)
                            for (k in 0 until 6) {
                                val a = (PI / 3.0 * k + PI / 6.0).toFloat()
                                val px = cx + cos(a) * hexRad
                                val py = cy + sin(a) * hexRad
                                if (k == 0) hexPath.moveTo(px, py) else hexPath.lineTo(px, py)
                            }
                            hexPath.close()
                            canvas.drawPath(hexPath, p)
                        }
                    }
                }
                EffectKernel.HALATION_RING -> {
                    val baseR = min(canvasW, canvasH) * (0.28f + detail * 0.20f)
                    val feather = (18f + softness * 42f) * scaleRef
                    val pulse = 0.85f + 0.15f * sin(timePhase * 1.6f)
                    val totalR = (baseR + feather * 1.35f).coerceAtLeast(12f)
                    val gradP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        shader = RadialGradient(
                            0f, 0f, totalR,
                            intArrayOf(
                                Color.TRANSPARENT,
                                Color.argb((0.46f * intensity * pulse * 255).roundToInt().coerceIn(0, 255), fxR, fxG, fxB),
                                Color.argb((0.28f * intensity * pulse * 255).roundToInt().coerceIn(0, 255), secR, secG, secB),
                                Color.TRANSPARENT
                            ),
                            floatArrayOf(0f, 0.52f, 0.78f, 1f),
                            Shader.TileMode.CLAMP
                        )
                    }.also { applyScreenBlend(it) }
                    canvas.drawCircle(0f, 0f, totalR, gradP)
                    val ringP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        style = Paint.Style.STROKE
                        strokeWidth = (8f + softness * 10f) * scaleRef
                        color = Color.argb((0.30f * intensity * pulse * 255).roundToInt().coerceIn(0, 255), fxR, fxG, fxB)
                    }.also { applyScreenBlend(it) }
                    canvas.drawCircle(0f, 0f, baseR * 1.04f, ringP)
                    ringP.strokeWidth = (1.5f + softness * 2.5f) * scaleRef
                    ringP.color = Color.argb((0.52f * intensity * pulse * 255).roundToInt().coerceIn(0, 255), 255, 255, 255)
                    canvas.drawCircle(0f, 0f, baseR, ringP)
                    if (altMode) {
                        ringP.strokeWidth = 1.6f * scaleRef
                        ringP.color = Color.argb((0.36f * intensity * pulse * 255).roundToInt().coerceIn(0, 255), secR, secG, secB)
                        canvas.drawCircle(0f, 0f, baseR * 0.68f, ringP)
                    }
                }
                EffectKernel.SPARKLE_GLITTER -> {
                    val count = (16 + (detail * 24).toInt()).coerceIn(14, 40)
                    val flareSize = (8f + softness * 16f) * scaleRef
                    val starP = Paint(Paint.ANTI_ALIAS_FLAG).also { applyScreenBlend(it) }
                    val haloP = Paint(Paint.ANTI_ALIAS_FLAG).also { applyScreenBlend(it) }
                    val spikeP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        strokeWidth = 1f * scaleRef
                        strokeCap = Paint.Cap.ROUND
                    }.also { applyScreenBlend(it) }
                    val coreP = Paint(Paint.ANTI_ALIAS_FLAG).also { applyScreenBlend(it) }
                    val starPath = Path()
                    for (i in 0 until count) {
                        val sx = sin(i * 12.9898f) * 0.45f * canvasW
                        val sy = cos(i * 78.233f) * 0.45f * canvasH
                        val twinkle = (abs(sin(timePhase * 2.4f + i * 0.9f)) * 0.8f +
                            abs(cos(timePhase * 4.1f + i * 1.7f)) * 0.2f).coerceIn(0f, 1f)
                        val sLen = flareSize * (0.35f + 0.92f * twinkle)
                        val isSec = i % 3 == 0
                        val rC = if (isSec) secR else fxR
                        val gC = if (isSec) secG else fxG
                        val bC = if (isSec) secB else fxB
                        val alpha = (0.94f * twinkle * intensity).coerceIn(0f, 1f)
                        if (alpha < 0.04f) continue

                        val haloR = (sLen * 1.15f).coerceAtLeast(4f)
                        haloP.shader = RadialGradient(
                            sx, sy, haloR,
                            intArrayOf(
                                Color.argb((alpha * 0.65f * 255).roundToInt().coerceIn(0, 255), 255, 255, 255),
                                Color.argb((alpha * 0.42f * 255).roundToInt().coerceIn(0, 255), rC, gC, bC),
                                Color.TRANSPARENT
                            ),
                            null,
                            Shader.TileMode.CLAMP
                        )
                        canvas.drawCircle(sx, sy, haloR, haloP)

                        val armW = sLen * (if (altMode) 0.20f else 0.12f)
                        starPath.reset()
                        starPath.moveTo(sx, sy - sLen)
                        starPath.lineTo(sx + armW, sy - armW)
                        starPath.lineTo(sx + sLen, sy)
                        starPath.lineTo(sx + armW, sy + armW)
                        starPath.lineTo(sx, sy + sLen)
                        starPath.lineTo(sx - armW, sy + armW)
                        starPath.lineTo(sx - sLen, sy)
                        starPath.lineTo(sx - armW, sy - armW)
                        starPath.close()
                        starP.color = Color.argb((alpha * 0.92f * 255).roundToInt().coerceIn(0, 255), rC, gC, bC)
                        canvas.drawPath(starPath, starP)

                        if (twinkle > 0.55f) {
                            val dLen = sLen * 0.58f
                            spikeP.color = Color.argb((alpha * 0.62f * 255).roundToInt().coerceIn(0, 255), 255, 255, 255)
                            canvas.drawLine(sx - dLen * 0.7f, sy - dLen * 0.7f, sx + dLen * 0.7f, sy + dLen * 0.7f, spikeP)
                            canvas.drawLine(sx + dLen * 0.7f, sy - dLen * 0.7f, sx - dLen * 0.7f, sy + dLen * 0.7f, spikeP)
                        }

                        coreP.color = Color.argb((alpha * 0.95f * 255).roundToInt().coerceIn(0, 255), 255, 255, 255)
                        canvas.drawCircle(sx, sy, (1.6f + softness * 1.9f) * scaleRef * twinkle, coreP)
                    }
                }
                EffectKernel.VHS_CHROMA_SHIFT -> {
                    val bands = (5 + (detail * 7).toInt()).coerceIn(4, 12)
                    val bandH = (canvasH * (0.025f + softness * 0.045f)).coerceAtLeast(4f)
                    val pA = Paint().apply {
                        color = Color.argb((0.30f * intensity * 255).roundToInt().coerceIn(0, 255), fxR, fxG, fxB)
                    }.also { applyScreenBlend(it) }
                    val pB = Paint().apply {
                        color = Color.argb((0.26f * intensity * 255).roundToInt().coerceIn(0, 255), secR, secG, secB)
                    }.also { applyScreenBlend(it) }
                    for (i in 0 until bands) {
                        val yFrac = ((i * 0.19f + timePhase * 0.22f) % 1f) - 0.5f
                        val yPos = yFrac * canvasH
                        val shift = sin(timePhase * 6f + i * 2.1f) * 18f * scaleRef * intensity
                        canvas.drawRect(-canvasW / 2f + shift, yPos, canvasW / 2f + shift, yPos + bandH, pA)
                        canvas.drawRect(-canvasW / 2f - shift, yPos + bandH * 0.38f, canvasW / 2f - shift, yPos + bandH * 1.03f, pB)
                    }
                    val jitterY = sin(timePhase * 11f) * 0.42f * canvasH
                    val pWhite = Paint().apply {
                        color = Color.argb(((if (altMode) 0.42f else 0.24f) * intensity * 255).roundToInt().coerceIn(0, 255), 255, 255, 255)
                    }.also { applyScreenBlend(it) }
                    canvas.drawRect(-canvasW / 2f, jitterY, canvasW / 2f, jitterY + 2.5f * scaleRef, pWhite)
                }
                EffectKernel.TARGET_RETICLE -> {
                    val rOuter = min(canvasW, canvasH) * (0.24f + detail * 0.18f)
                    val rInner = rOuter * 0.66f
                    val rotDeg = if (altMode) timePhase * 32f else timePhase * 8f
                    val strokeW = (1.6f + softness * 1.8f) * scaleRef
                    val glowP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        shader = RadialGradient(
                            0f, 0f, (rInner * 0.65f).coerceAtLeast(4f),
                            Color.argb((0.30f * intensity * 255).roundToInt().coerceIn(0, 255), fxR, fxG, fxB),
                            Color.TRANSPARENT,
                            Shader.TileMode.CLAMP
                        )
                    }.also { applyScreenBlend(it) }
                    canvas.drawCircle(0f, 0f, rInner * 0.65f, glowP)
                    val pArc = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        style = Paint.Style.STROKE
                        strokeCap = Paint.Cap.ROUND
                        this.strokeWidth = strokeW
                        color = Color.argb((0.72f * intensity * 255).roundToInt().coerceIn(0, 255), fxR, fxG, fxB)
                    }.also { applyScreenBlend(it) }
                    val pTick = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        style = Paint.Style.STROKE
                        strokeCap = Paint.Cap.ROUND
                        this.strokeWidth = strokeW
                        color = Color.argb((0.78f * intensity * 255).roundToInt().coerceIn(0, 255), secR, secG, secB)
                    }.also { applyScreenBlend(it) }
                    val rect = RectF(-rOuter, -rOuter, rOuter, rOuter)
                    canvas.save()
                    canvas.rotate(rotDeg)
                    for (q in 0 until 4) {
                        canvas.drawArc(rect, q * 90f + 12f, 52f + softness * 16f, false, pArc)
                    }
                    val tick = 10f * scaleRef
                    canvas.drawLine(-rOuter - tick, 0f, -rOuter + tick, 0f, pTick)
                    canvas.drawLine(rOuter - tick, 0f, rOuter + tick, 0f, pTick)
                    canvas.drawLine(0f, -rOuter - tick, 0f, -rOuter + tick, pTick)
                    canvas.drawLine(0f, rOuter - tick, 0f, rOuter + tick, pTick)
                    canvas.restore()
                    val innerRect = RectF(-rInner, -rInner, rInner, rInner)
                    val pInnerArc = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        style = Paint.Style.STROKE
                        strokeCap = Paint.Cap.ROUND
                        this.strokeWidth = (strokeW * 0.7f).coerceAtLeast(1f)
                        color = Color.argb((0.56f * intensity * 255).roundToInt().coerceIn(0, 255), secR, secG, secB)
                    }.also { applyScreenBlend(it) }
                    canvas.save()
                    canvas.rotate(-rotDeg * 1.4f)
                    for (q in 0 until 4) {
                        canvas.drawArc(innerRect, q * 90f + 26f, 36f, false, pInnerArc)
                    }
                    canvas.restore()
                    val centerP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.argb((0.90f * intensity * 255).roundToInt().coerceIn(0, 255), 255, 255, 255)
                    }
                    canvas.drawCircle(0f, 0f, 2.6f * scaleRef, centerP)
                }
                EffectKernel.FILM_BURN -> {
                    val pulse = 0.75f + 0.25f * sin(timePhase * 1.6f)
                    val anchorX = if (altMode) canvasW * 0.40f else -canvasW * 0.40f
                    val anchorY = if (altMode) canvasH * 0.34f else -canvasH * 0.34f
                    val rad = (max(canvasW, canvasH) * (0.52f + detail * 0.36f + softness * 0.16f)).coerceAtLeast(16f)
                    val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        shader = RadialGradient(
                            anchorX, anchorY, rad,
                            intArrayOf(
                                Color.argb((0.72f * intensity * pulse * 255).roundToInt().coerceIn(0, 235), 255, 246, 204),
                                Color.argb((0.54f * intensity * pulse * 255).roundToInt().coerceIn(0, 217), secR, secG, secB),
                                Color.argb((0.34f * intensity * pulse * 255).roundToInt().coerceIn(0, 184), fxR, fxG, fxB),
                                Color.TRANSPARENT
                            ),
                            floatArrayOf(0f, 0.32f, 0.65f, 1f),
                            Shader.TileMode.CLAMP
                        )
                    }.also { applyScreenBlend(it) }
                    canvas.drawCircle(anchorX, anchorY, rad, p)
                    val lobeX = -anchorX * 0.65f
                    val lobeY = -anchorY * 0.50f
                    val lobeR = (rad * 0.65f).coerceAtLeast(12f)
                    val lobeP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        shader = RadialGradient(
                            lobeX, lobeY, lobeR,
                            Color.argb((0.38f * intensity * pulse * 255).roundToInt().coerceIn(0, 184), fxR, fxG, fxB),
                            Color.TRANSPARENT,
                            Shader.TileMode.CLAMP
                        )
                    }.also { applyScreenBlend(it) }
                    canvas.drawCircle(lobeX, lobeY, lobeR, lobeP)
                }
                EffectKernel.ORTON_DIFFUSION -> {
                    val glowR = (max(canvasW, canvasH) * (0.48f + softness * 0.34f)).coerceAtLeast(16f)
                    val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        shader = RadialGradient(
                            0f, 0f, glowR,
                            intArrayOf(
                                Color.argb(((0.20f + detail * 0.10f) * intensity * 255).roundToInt().coerceIn(0, 255), 255, 255, 255),
                                Color.argb(((0.26f + detail * 0.12f) * intensity * 255).roundToInt().coerceIn(0, 255), fxR, fxG, fxB),
                                Color.argb((0.16f * intensity * 255).roundToInt().coerceIn(0, 255), secR, secG, secB),
                                Color.TRANSPARENT
                            ),
                            floatArrayOf(0f, 0.35f, 0.68f, 1f),
                            Shader.TileMode.CLAMP
                        )
                    }.also { applyScreenBlend(it) }
                    canvas.drawRect(-canvasW / 2f, -canvasH / 2f, canvasW / 2f, canvasH / 2f, p)
                    if (altMode) {
                        val vigP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            shader = RadialGradient(
                                0f, 0f, glowR * 1.1f,
                                Color.TRANSPARENT,
                                Color.argb((0.32f * intensity * 255).roundToInt().coerceIn(0, 255), 0, 0, 0),
                                Shader.TileMode.CLAMP
                            )
                        }
                        canvas.drawRect(-canvasW / 2f, -canvasH / 2f, canvasW / 2f, canvasH / 2f, vigP)
                    }
                }
                EffectKernel.VORTEX_SWIRL -> {
                    val arms = (6 + (detail * 7).toInt()).coerceIn(5, 13)
                    val dir = if (altMode) -1f else 1f
                    val baseRot = dir * timePhase * 46f
                    val maxR = min(canvasW, canvasH) * 0.50f
                    val coreR = (maxR * 0.36f).coerceAtLeast(8f)
                    val coreP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        shader = RadialGradient(
                            0f, 0f, coreR,
                            intArrayOf(
                                Color.argb((0.28f * intensity * 255).roundToInt().coerceIn(0, 255), 255, 255, 255),
                                Color.argb((0.18f * intensity * 255).roundToInt().coerceIn(0, 255), fxR, fxG, fxB),
                                Color.TRANSPARENT
                            ),
                            null,
                            Shader.TileMode.CLAMP
                        )
                    }.also { applyScreenBlend(it) }
                    canvas.drawCircle(0f, 0f, coreR, coreP)
                    val strokeW = (2.0f + softness * 3.2f) * scaleRef
                    val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        style = Paint.Style.STROKE
                        strokeCap = Paint.Cap.ROUND
                    }.also { applyScreenBlend(it) }
                    val rect = RectF()
                    for (i in 0 until arms) {
                        val frac = (i + 1) / arms.toFloat()
                        val r = maxR * frac
                        val isEven = i % 2 == 0
                        val rC = if (isEven) fxR else secR
                        val gC = if (isEven) fxG else secG
                        val bC = if (isEven) fxB else secB
                        p.color = Color.argb((0.52f * (1.1f - frac * 0.4f) * intensity * 255).roundToInt().coerceIn(0, 230), rC, gC, bC)
                        p.strokeWidth = strokeW * (1.25f - frac * 0.45f).coerceAtLeast(0.6f)
                        rect.set(-r, -r, r, r)
                        canvas.drawArc(rect, baseRot + i * 32f, 120f + softness * 95f, false, p)
                    }
                }
                EffectKernel.COMIC_INK_DOTS -> {
                    val step = ((20f + (1f - detail) * 26f) * scaleRef).coerceAtLeast(14f)
                    val cols = ((canvasW / step).toInt() + 1).coerceAtMost(20)
                    val rows = ((canvasH / step).toInt() + 1).coerceAtMost(20)
                    val startX = -canvasW / 2f + step * 0.5f
                    val startY = -canvasH / 2f + step * 0.5f
                    val maxDist = kotlin.math.hypot(canvasW * 0.5f, canvasH * 0.5f).coerceAtLeast(1f)
                    val p = Paint(Paint.ANTI_ALIAS_FLAG)
                    for (r in 0 until rows) {
                        for (c in 0 until cols) {
                            val px = startX + c * step
                            val py = startY + r * step
                            val edgeFactor = (kotlin.math.hypot(px, py) / maxDist).coerceIn(0f, 1f)
                            val weight = if (altMode) (1f - edgeFactor) else edgeFactor
                            val dotR = (step * (0.12f + weight * (0.28f + softness * 0.12f)) * intensity).coerceAtLeast(1f)
                            val isEven = (r + c) % 2 == 0
                            val rC = if (isEven) fxR else secR
                            val gC = if (isEven) fxG else secG
                            val bC = if (isEven) fxB else secB
                            p.color = Color.argb((0.42f * weight * intensity * 255).roundToInt().coerceIn(0, 255), rC, gC, bC)
                            canvas.drawCircle(px, py, dotR, p)
                        }
                    }
                }
                EffectKernel.PRISM_BEAM -> {
                    val spectralR = intArrayOf(255, 255, 0, 157, fxR, secR)
                    val spectralG = intArrayOf(51, 184, 240, 78, fxG, secG)
                    val spectralB = intArrayOf(102, 51, 255, 221, fxB, secB)
                    val beamCount = (4 + (detail * 3).toInt()).coerceIn(4, 7)
                    val beamW = (canvasW * (0.09f + softness * 0.13f)).coerceAtLeast(8f)
                    val baseDeg = if (altMode) -28f else 28f
                    for (i in 0 until beamCount) {
                        val angle = baseDeg + (i - beamCount / 2f) * (if (altMode) 11f else 5.5f) + sin(timePhase + i) * 4f
                        val xOff = (i - beamCount / 2f) * beamW * 0.78f
                        val si = i % spectralR.size
                        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            shader = LinearGradient(
                                xOff - beamW / 2f, 0f, xOff + beamW / 2f, 0f,
                                intArrayOf(
                                    Color.TRANSPARENT,
                                    Color.argb((0.34f * intensity * 255).roundToInt().coerceIn(0, 255), spectralR[si], spectralG[si], spectralB[si]),
                                    Color.argb((0.24f * intensity * 255).roundToInt().coerceIn(0, 255), 255, 255, 255),
                                    Color.TRANSPARENT
                                ),
                                floatArrayOf(0f, 0.35f, 0.65f, 1f),
                                Shader.TileMode.CLAMP
                            )
                        }.also { applyScreenBlend(it) }
                        canvas.save()
                        canvas.rotate(angle)
                        canvas.drawRect(xOff - beamW / 2f, -canvasH, xOff + beamW / 2f, canvasH, p)
                        canvas.restore()
                    }
                }
                EffectKernel.DEPTH_3D_EXTRUDE, EffectKernel.COPY_BACKGROUND -> {
                    // Rendered directly behind/around the clip inside renderClipPass
                }
            }
        }
    }

    private fun drawShapeToCanvas(
        canvas: Canvas,
        type: ShapeType,
        shapeSize: Float,
        fillColor: Int,
        strokeColor: Int,
        strokeWidth: Float,
        alpha: Float
    ) {
        val half = shapeSize / 2f
        val alphaInt = (alpha * 255).roundToInt().coerceIn(0, 255)
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = fillColor
            this.alpha = alphaInt
        }
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = strokeColor
            this.strokeWidth = strokeWidth
            this.alpha = alphaInt
        }

        when (type) {
            ShapeType.CIRCLE -> {
                canvas.drawCircle(0f, 0f, half, fillPaint)
                if (strokeWidth > 0f) canvas.drawCircle(0f, 0f, half, strokePaint)
            }
            ShapeType.SQUARE -> {
                canvas.drawRect(-half, -half, half, half, fillPaint)
                if (strokeWidth > 0f) canvas.drawRect(-half, -half, half, half, strokePaint)
            }
            ShapeType.ROUNDED -> {
                val rect = RectF(-half, -half, half, half)
                val r = shapeSize * 0.24f
                canvas.drawRoundRect(rect, r, r, fillPaint)
                if (strokeWidth > 0f) canvas.drawRoundRect(rect, r, r, strokePaint)
            }
            ShapeType.RECTANGLE -> {
                val rw = shapeSize * 0.59f
                val rh = shapeSize * 0.36f
                val rect = RectF(-rw, -rh, rw, rh)
                val r = rh * 0.2f
                canvas.drawRoundRect(rect, r, r, fillPaint)
                if (strokeWidth > 0f) canvas.drawRoundRect(rect, r, r, strokePaint)
            }
            else -> {
                val sides = when (type) {
                    ShapeType.TRIANGLE -> 3
                    ShapeType.PENTAGON -> 5
                    ShapeType.HEXAGON, ShapeType.POLYGON -> 6
                    ShapeType.OCTAGON -> 8
                    ShapeType.STAR -> 10
                    ShapeType.STAR_6 -> 12
                    ShapeType.DIAMOND, ShapeType.QUAD -> 4
                    else -> 6
                }
                val path = Path()
                for (i in 0 until sides) {
                    val angle = -PI / 2.0 + (2.0 * PI * i / sides)
                    val radius = if ((type == ShapeType.STAR || type == ShapeType.STAR_6) && i % 2 == 1) half * 0.45f else half
                    val px = (radius * cos(angle)).toFloat()
                    val py = (radius * sin(angle)).toFloat()
                    if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
                }
                path.close()
                canvas.drawPath(path, fillPaint)
                if (strokeWidth > 0f) canvas.drawPath(path, strokePaint)
            }
        }
    }

    private fun drawModel3DToCanvas(
        context: Context,
        canvas: Canvas,
        config: Model3DConfig,
        viewportDim: Float,
        opacity: Float,
        textureBitmap: Bitmap? = null
    ) {
        val mesh = Mesh3DParser.getOrBuildMesh(context, config, config.extrusionDepth)
        if (mesh.vertices.isEmpty() || mesh.faces.isEmpty()) return

        val rx = Math.toRadians(config.rotationX.toDouble())
        val ry = Math.toRadians(config.rotationY.toDouble())
        val rz = Math.toRadians(config.rotationZ.toDouble())
        val cx = cos(rx).toFloat(); val sx = sin(rx).toFloat()
        val cy = cos(ry).toFloat(); val sy = sin(ry).toFloat()
        val cz = cos(rz).toFloat(); val sz = sin(rz).toFloat()

        val lAz = Math.toRadians(config.lightAzimuthDeg.toDouble())
        val lEl = Math.toRadians(config.lightElevationDeg.toDouble())
        val lx = (cos(lEl) * sin(lAz)).toFloat()
        val ly = sin(lEl).toFloat()
        val lz = (cos(lEl) * cos(lAz)).toFloat()

        val fov = config.fovDegrees.coerceIn(25f, 110f)
        val camDist = 3.2f / kotlin.math.tan(Math.toRadians((fov / 2.0))).toFloat().coerceAtLeast(0.25f)
        val scaleProj = viewportDim * 0.36f * config.modelScale

        var minMx = Float.MAX_VALUE; var maxMx = -Float.MAX_VALUE
        var minMy = Float.MAX_VALUE; var maxMy = -Float.MAX_VALUE
        var minMz = Float.MAX_VALUE; var maxMz = -Float.MAX_VALUE
        for (v in mesh.vertices) {
            if (v.x < minMx) minMx = v.x; if (v.x > maxMx) maxMx = v.x
            if (v.y < minMy) minMy = v.y; if (v.y > maxMy) maxMy = v.y
            if (v.z < minMz) minMz = v.z; if (v.z > maxMz) maxMz = v.z
        }
        val spanX = (maxMx - minMx).coerceAtLeast(0.01f)
        val spanY = (maxMy - minMy).coerceAtLeast(0.01f)
        val spanZ = (maxMz - minMz).coerceAtLeast(0.01f)

        val sxAxis = config.scaleX.coerceIn(0.1f, 5.0f)
        val syAxis = config.scaleY.coerceIn(0.1f, 5.0f)
        val szAxis = config.scaleZ.coerceIn(0.1f, 5.0f)
        val transformed = Array(mesh.vertices.size) { idx ->
            val v = mesh.vertices[idx]
            val vx = v.x * sxAxis
            val vy = v.y * syAxis
            val vz = v.z * szAxis
            val y1 = vy * cx - vz * sx
            val z1 = vy * sx + vz * cx
            val x2 = vx * cy + z1 * sy
            val z2 = -vx * sy + z1 * cy
            val x3 = x2 * cz - y1 * sz
            val y3 = x2 * sz + y1 * cz
            floatArrayOf(x3 + config.posX, y3 - config.posY, z2 + config.depthZ)
        }

        val sortedFaces = mesh.faces.mapNotNull { face ->
            if (face.i0 !in transformed.indices || face.i1 !in transformed.indices || face.i2 !in transformed.indices) {
                null
            } else {
                val p0 = transformed[face.i0]
                val p1 = transformed[face.i1]
                val p2 = transformed[face.i2]
                val avgZ = (p0[2] + p1[2] + p2[2]) / 3f
                Triple(face, avgZ, arrayOf(p0, p1, p2))
            }
        }.sortedBy { it.second }

        val baseColor = config.materialColorHex.toInt()
        val baseR = Color.red(baseColor)
        val baseG = Color.green(baseColor)
        val baseB = Color.blue(baseColor)
        val edgeColorInt = if (config.edgeColorHex != 0L) config.edgeColorHex.toInt() else Color.WHITE
        val wirePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = edgeColorInt
            strokeWidth = (viewportDim * 0.006f).coerceAtLeast(1.2f)
            val wireAlpha = if (config.edgeColorHex != 0L) 0.72f else 0.45f
            alpha = ((opacity * wireAlpha) * 255).roundToInt().coerceIn(0, 255)
        }
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
        }

        val wireframeOnly = config.renderMode == RenderMode3D.WIREFRAME
        val isFlat = config.renderMode == RenderMode3D.SOLID
        val texMix = config.textureMix.coerceIn(0f, 1f)
        val useTex = textureBitmap != null && !textureBitmap.isRecycled && !wireframeOnly && texMix > 0.02f
        val shader = if (useTex) BitmapShader(textureBitmap!!, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP) else null
        val texPaint = if (shader != null) Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply { this.shader = shader } else null
        val texMatrix = Matrix()

        for ((face, _, tri) in sortedFaces) {
            val p0 = tri[0]; val p1 = tri[1]; val p2 = tri[2]
            val ux = p1[0] - p0[0]; val uy = p1[1] - p0[1]; val uz = p1[2] - p0[2]
            val vx = p2[0] - p0[0]; val vy = p2[1] - p0[1]; val vz = p2[2] - p0[2]
            val nx = uy * vz - uz * vy
            val ny = uz * vx - ux * vz
            val nz = ux * vy - uy * vx
            val nLen = sqrt(nx * nx + ny * ny + nz * nz).coerceAtLeast(1e-5f)
            val ndl = ((nx / nLen) * lx + (ny / nLen) * ly + (nz / nLen) * lz).coerceIn(-1f, 1f)
            val light = if (isFlat) {
                0.85f * face.tintFactor
            } else {
                (0.35f + max(0f, ndl) * 0.65f * (0.85f + config.metallic * 0.3f)).coerceIn(0.25f, 1.15f) * face.tintFactor
            }

            fun proj(p: FloatArray): Pair<Float, Float> {
                val denom = (camDist - p[2]).coerceAtLeast(0.4f)
                val persp = camDist / denom
                return (p[0] * scaleProj * persp) to (-p[1] * scaleProj * persp)
            }
            val (x0, y0) = proj(p0)
            val (x1, y1) = proj(p1)
            val (x2, y2) = proj(p2)

            val path = Path().apply {
                moveTo(x0, y0)
                lineTo(x1, y1)
                lineTo(x2, y2)
                close()
            }
            if (!wireframeOnly) {
                val baseAlpha = if (useTex) (1f - texMix * 0.85f).coerceAtLeast(0.08f) * opacity else opacity
                fillPaint.color = Color.argb(
                    (baseAlpha * 255).roundToInt().coerceIn(0, 255),
                    (baseR * light).roundToInt().coerceIn(0, 255),
                    (baseG * light).roundToInt().coerceIn(0, 255),
                    (baseB * light).roundToInt().coerceIn(0, 255)
                )
                canvas.drawPath(path, fillPaint)

                if (shader != null && texPaint != null && textureBitmap != null) {
                    val ma = mesh.vertices[face.i0]
                    val mb = mesh.vertices[face.i1]
                    val mc = mesh.vertices[face.i2]
                    val mux = mb.x - ma.x; val muy = mb.y - ma.y; val muz = mb.z - ma.z
                    val mvx = mc.x - ma.x; val mvy = mc.y - ma.y; val mvz = mc.z - ma.z
                    val mnx = abs(muy * mvz - muz * mvy)
                    val mny = abs(muz * mvx - mux * mvz)
                    val mnz = abs(mux * mvy - muy * mvx)
                    fun uvFor(v: Vec3): Pair<Float, Float> = when {
                        mnx >= mny && mnx >= mnz -> ((v.z - minMz) / spanZ) to ((v.y - minMy) / spanY)
                        mny >= mnx && mny >= mnz -> ((v.x - minMx) / spanX) to ((v.z - minMz) / spanZ)
                        else -> ((v.x - minMx) / spanX) to ((v.y - minMy) / spanY)
                    }
                    val tw = textureBitmap.width.toFloat().coerceAtLeast(2f)
                    val th = textureBitmap.height.toFloat().coerceAtLeast(2f)
                    val (u0, v0) = uvFor(ma); val (u1, v1) = uvFor(mb); val (u2, v2) = uvFor(mc)
                    val su0 = u0 * tw; val sv0 = v0 * th
                    val su1 = u1 * tw; val sv1 = v1 * th
                    val su2 = u2 * tw; val sv2 = v2 * th
                    val uvArea = abs((su1 - su0) * (sv2 - sv0) - (su2 - su0) * (sv1 - sv0))
                    val scrArea = abs((x1 - x0) * (y2 - y0) - (x2 - x0) * (y1 - y0))
                    if (uvArea > 1f && scrArea > 2f) {
                        texMatrix.reset()
                        val src = floatArrayOf(su0, sv0, su1, sv1, su2, sv2)
                        val dst = floatArrayOf(x0, y0, x1, y1, x2, y2)
                        if (texMatrix.setPolyToPoly(src, 0, dst, 0, 3)) {
                            shader.setLocalMatrix(texMatrix)
                            val lightC = (light * 235f).roundToInt().coerceIn(55, 255)
                            texPaint.colorFilter = LightingColorFilter(Color.rgb(lightC, lightC, lightC), 0)
                            texPaint.alpha = (texMix * opacity * 255f).roundToInt().coerceIn(0, 255)
                            canvas.drawPath(path, texPaint)
                        }
                    }
                }
            }
            if (wireframeOnly || config.showEdges) {
                canvas.drawPath(path, wirePaint)
            }
        }
    }

    private fun preloadClipBitmaps(context: Context, project: Project): Map<String, Bitmap> {
        val result = mutableMapOf<String, Bitmap>()
        for (track in project.tracks) {
            for (clip in track.clips) {
                if (clip.type == ClipType.VIDEO_SAMPLE) {
                    decodeClipBitmap(context, clip)?.let { result[clip.id] = it }
                } else if (clip.type == ClipType.MODEL_3D) {
                    val texUri = clip.model3dConfig?.imageUri
                    if (!texUri.isNullOrBlank()) {
                        decodeUriBitmapArgb8888(context, texUri, sampleSize = 2)?.let {
                            result["tex3d_${clip.id}"] = it
                        }
                    }
                }
            }
        }
        return result
    }

    private fun preloadVideoRetrievers(context: Context, project: Project): Map<String, MediaMetadataRetriever> {
        val map = mutableMapOf<String, MediaMetadataRetriever>()
        for (track in project.tracks) {
            for (clip in track.clips) {
                if (clip.type != ClipType.VIDEO_SAMPLE) continue
                val uriStr = clip.mediaUri ?: continue
                if (!DeviceMediaScanner.isVideoUri(context, uriStr, false)) continue
                runCatching {
                    val uri = Uri.parse(uriStr)
                    val ret = MediaMetadataRetriever()
                    if (uri.scheme == "file" && uri.path != null) ret.setDataSource(uri.path)
                    else ret.setDataSource(context, uri)
                    map[clip.id] = ret
                }
            }
        }
        return map
    }

    private fun preloadGifSequences(context: Context, project: Project): Map<String, DecodedGifSequence> {
        val map = mutableMapOf<String, DecodedGifSequence>()
        for (track in project.tracks) {
            for (clip in track.clips) {
                if (clip.type != ClipType.VIDEO_SAMPLE) continue
                val uriStr = clip.mediaUri ?: continue
                if (!DeviceMediaScanner.isGifUri(context, uriStr)) continue
                runCatching {
                    val uri = Uri.parse(uriStr)
                    val bytes = DeviceMediaScanner.openInputStreamForUri(context, uri)?.use { it.readBytes() }
                    if (bytes != null && bytes.isNotEmpty()) {
                        GifFrameDecoder.getOrDecodeSequence(uriStr, bytes, 1080)?.let { seq ->
                            map[clip.id] = seq
                        }
                    }
                }
            }
        }
        return map
    }

    private fun decodeUriBitmapArgb8888(context: Context, uriStr: String, sampleSize: Int = 2): Bitmap? {
        val uri = runCatching { Uri.parse(uriStr) }.getOrNull() ?: return null
        return runCatching {
            val raw = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val source = if (uri.scheme == "file" && uri.path != null) {
                    ImageDecoder.createSource(File(uri.path!!))
                } else {
                    ImageDecoder.createSource(context.contentResolver, uri)
                }
                ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                    decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                    if (sampleSize > 1) {
                        decoder.setTargetSize(
                            (info.size.width / sampleSize).coerceAtLeast(1),
                            (info.size.height / sampleSize).coerceAtLeast(1)
                        )
                    }
                }
            } else {
                val opts = DeviceMediaScanner.transparentBitmapOptions(sampleSize)
                val stream = if (uri.scheme == "file") {
                    FileInputStream(File(uri.path.orEmpty()))
                } else {
                    context.contentResolver.openInputStream(uri)
                }
                stream?.use { BitmapFactory.decodeStream(it, null, opts) }
            } ?: return null

            if (raw.config != Bitmap.Config.ARGB_8888) {
                raw.copy(Bitmap.Config.ARGB_8888, false)?.also {
                    it.setHasAlpha(true)
                    raw.recycle()
                } ?: raw
            } else {
                raw.apply { setHasAlpha(true) }
            }
        }.getOrNull()
    }

    private fun decodeClipBitmap(context: Context, clip: ClipItem): Bitmap? {
        clip.assetResId?.let { resId ->
            runCatching {
                val opts = DeviceMediaScanner.transparentBitmapOptions(2)
                return BitmapFactory.decodeResource(context.resources, resId, opts)
            }
        }
        val uriStr = clip.mediaUri ?: return null
        if (!DeviceMediaScanner.isVideoUri(context, uriStr, true)) {
            decodeUriBitmapArgb8888(context, uriStr, sampleSize = 1)?.let { return it }
        }
        val uri = runCatching { Uri.parse(uriStr) }.getOrNull() ?: return null
        val retriever = MediaMetadataRetriever()
        return try {
            if (uri.scheme == "file" && uri.path != null) {
                retriever.setDataSource(uri.path)
            } else {
                retriever.setDataSource(context, uri)
            }
            retriever.getFrameAtTime(0L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
        } catch (_: Exception) {
            decodeUriBitmapArgb8888(context, uriStr, sampleSize = 2)
        } finally {
            runCatching { retriever.release() }
        }
    }

    private fun saveToMediaStoreGallery(
        context: Context,
        sourceFile: File,
        displayName: String
    ): Pair<Uri?, String> {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Video.Media.DISPLAY_NAME, displayName)
                put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                put(MediaStore.Video.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MOVIES}/NovaCut")
                put(MediaStore.Video.Media.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val uri = runCatching {
                resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values)
            }.getOrNull()
            if (uri != null) {
                return try {
                    resolver.openOutputStream(uri)?.use { out ->
                        sourceFile.inputStream().use { inp -> inp.copyTo(out) }
                    }
                    values.clear()
                    values.put(MediaStore.Video.Media.IS_PENDING, 0)
                    resolver.update(uri, values, null, null)
                    uri to "Movies/NovaCut/$displayName"
                } catch (e: Exception) {
                    Log.w(TAG, "Failed writing video to MediaStore", e)
                    runCatching { resolver.delete(uri, null, null) }
                    null to sourceFile.absolutePath
                }
            }
        }
        return null to sourceFile.absolutePath
    }
}
