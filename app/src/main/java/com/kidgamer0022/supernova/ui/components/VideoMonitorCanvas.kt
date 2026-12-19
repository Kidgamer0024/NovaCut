package com.kidgamer0022.supernova.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroidSize
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateRotation
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asAndroidColorFilter
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import com.kidgamer0022.supernova.engine.PixelEffectEngine
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.kidgamer0022.supernova.data.DeviceMediaScanner
import com.kidgamer0022.supernova.engine.EffectClipModulation
import com.kidgamer0022.supernova.engine.LightRenderer
import com.kidgamer0022.supernova.engine.EffectCompositor
import com.kidgamer0022.supernova.engine.EffectRenderer
import com.kidgamer0022.supernova.engine.KeyframeEvaluator
import com.kidgamer0022.supernova.engine.MaskCompositor
import com.kidgamer0022.supernova.engine.Mesh3DParser
import com.kidgamer0022.supernova.engine.Mesh3DRenderer.drawModel3D
import com.kidgamer0022.supernova.engine.MotionBlurPassSpec
import com.kidgamer0022.supernova.engine.gpu.GLTextureView
import com.kidgamer0022.supernova.engine.gpu.GpuTexturePool
import com.kidgamer0022.supernova.engine.gpu.GpuTimelineRenderer
import com.kidgamer0022.supernova.engine.gpu.HardwareBackend
import com.kidgamer0022.supernova.engine.gpu.HardwareRenderPipeline
import com.kidgamer0022.supernova.engine.gpu.PipelineTelemetry
import com.kidgamer0022.supernova.engine.gpu.PreviewRenderScale
import com.kidgamer0022.supernova.model.CameraMotionPreset
import com.kidgamer0022.supernova.model.ClipBlendMode
import com.kidgamer0022.supernova.model.ClipItem
import com.kidgamer0022.supernova.model.ClipType
import com.kidgamer0022.supernova.model.EffectKernel
import com.kidgamer0022.supernova.model.LightConfig
import com.kidgamer0022.supernova.model.LightType
import com.kidgamer0022.supernova.model.MaskShapeType
import com.kidgamer0022.supernova.model.NullConfig
import com.kidgamer0022.supernova.model.NullMarkerStyle
import com.kidgamer0022.supernova.model.Project
import com.kidgamer0022.supernova.model.ProxyStatus
import com.kidgamer0022.supernova.model.StickerConfig
import com.kidgamer0022.supernova.model.TransformState
import com.kidgamer0022.supernova.ui.theme.studioPalette
import com.kidgamer0022.supernova.ui.theme.studioUiConfig
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.tan

@Composable
fun VideoMonitorCanvas(
    project: Project,
    currentTimeMs: Long = 0L,
    currentTimeMsFlow: StateFlow<Long>? = null,
    selectedClipId: String?,
    isPlaying: Boolean,
    showScopes: Boolean,
    onTogglePlay: () -> Unit,
    onStepFrame: (Boolean) -> Unit,
    onToggleScopes: () -> Unit,
    onUpdateClipTransform: (String, Float, Float, Float, Float) -> Unit,
    useProxies: Boolean = false,
    ramPreviewEnabled: Boolean = false,
    renderPipeline: HardwareRenderPipeline? = null,
    hardwareAccelerationEnabled: Boolean = true,
    previewRenderScale: PreviewRenderScale = PreviewRenderScale.FULL,
    playbackSpeed: Float = 1.0f,
    pipelineTelemetry: PipelineTelemetry? = null,
    cachedTransformLookup: ((String) -> TransformState?)? = null,
    ramTransformLookup: ((Long, String) -> TransformState?)? = null,
    onCyclePreviewScale: () -> Unit = {},
    showOverlayHud: Boolean = true,
    showSafeGrid: Boolean = false,
    isScalePositionLocked: Boolean = false,
    isRotatePositionLocked: Boolean = false,
    modifier: Modifier = Modifier
) {
    val palette = studioPalette()
    val context = LocalContext.current
    val textMeasurer = rememberTextMeasurer()
    val activePipeline = renderPipeline ?: remember { HardwareRenderPipeline() }
    val observedBackend by activePipeline.backend.collectAsState()
    val activeBackend = pipelineTelemetry?.backend ?: observedBackend

    val latestFallbackMs by rememberUpdatedState(currentTimeMs)
    val latestUseProxies by rememberUpdatedState(useProxies)
    val currentTimeMsProvider: () -> Long = remember(currentTimeMsFlow) {
        { currentTimeMsFlow?.value ?: latestFallbackMs }
    }
    val lookupTransform: ((Long, String) -> TransformState?)? = remember(
        ramPreviewEnabled,
        ramTransformLookup,
        cachedTransformLookup
    ) {
        if (!ramPreviewEnabled) {
            null
        } else {
            ramTransformLookup ?: cachedTransformLookup?.let { legacy ->
                { _, clipId -> legacy(clipId) }
            }
        }
    }

    val latestProject by rememberUpdatedState(project)
    val latestSelectedClipId by rememberUpdatedState(selectedClipId)
    val latestIsPlaying by rememberUpdatedState(isPlaying)
    val latestPlaybackSpeed by rememberUpdatedState(playbackSpeed)
    val latestLookupTransform by rememberUpdatedState(lookupTransform)
    val latestOnUpdateClipTransform by rememberUpdatedState(onUpdateClipTransform)
    val latestIsScalePositionLocked by rememberUpdatedState(isScalePositionLocked)
    val latestIsRotatePositionLocked by rememberUpdatedState(isRotatePositionLocked)

    // Bounded TextLayoutResult cache to avoid redundant text measurement at 60fps
    val textLayoutCache = remember { mutableMapOf<String, TextLayoutResult>() }

    // Interactive Pinch-to-Zoom & Pan viewport state (1.0x .. 5.0x)
    var viewportZoom by remember { mutableFloatStateOf(1f) }
    var viewportPan by remember { mutableStateOf(Offset.Zero) }
    var isInspectZoomMode by remember { mutableStateOf(false) }

    val resourceAssetIds = remember(project) {
        project.tracks
            .asSequence()
            .flatMap { it.clips.asSequence() }
            .mapNotNull { it.assetResId }
            .distinct()
            .toList()
    }

    // Resolution-capped drawables via HardwareRenderPipeline (never rebuild on transform-only drags)
    val clipBitmaps = remember(resourceAssetIds, previewRenderScale) {
        val map = mutableMapOf<Int, ImageBitmap>()
        resourceAssetIds.forEach { resId ->
            activePipeline.decodeResourceScaled(context, resId, previewRenderScale)?.let { bmp ->
                map[resId] = bmp
            }
        }
        map
    }

    // Background texture/GIF preloader (runs strictly on IO without cancelling on transform edits)
    var frameRevision by remember { mutableIntStateOf(0) }
    var glPair by remember { mutableStateOf<Pair<GLTextureView, GpuTimelineRenderer>?>(null) }
    var lastGlBasePassEnabled by remember { mutableStateOf<Boolean?>(null) }

    val mediaPreloadSignature = remember(project) {
        buildString {
            project.tracks.forEach { tr ->
                append(tr.id).append(':').append(tr.isVisible).append('|')
                if (tr.isVisible) {
                    tr.clips.forEach { c ->
                        append(c.id).append(':')
                            .append(c.type.ordinal).append(':')
                            .append(c.zOrder).append(':')
                            .append(c.startTimeMs).append(':')
                            .append(c.durationMs).append(':')
                            .append(c.speed).append(':')
                            .append(c.isReversed).append(':')
                            .append(c.mediaUri.orEmpty()).append(':')
                            .append(c.proxyUri.orEmpty()).append(':')
                            .append(c.proxyStatus.ordinal).append(':')
                            .append(c.model3dConfig?.imageUri.orEmpty()).append(';')
                    }
                }
            }
        }
    }

    val hasPreloadableMedia = remember(mediaPreloadSignature) {
        project.tracks.any { track ->
            track.isVisible && track.clips.any { c ->
                !c.mediaUri.isNullOrBlank() || !c.model3dConfig?.imageUri.isNullOrBlank()
            }
        }
    }

    // Synchronously push transform/project changes to GL on UI commit (never cancelled by LaunchedEffect)
    SideEffect {
        val pair = glPair
        if (pair != null && hardwareAccelerationEnabled) {
            val (glView, renderer) = pair
            val tMs = currentTimeMsProvider()
            val curPlan = activePipeline.buildFramePlan(
                project = project,
                currentTimeMs = tMs,
                selectedClipId = selectedClipId,
                cachedTransformLookup = if (lookupTransform != null) { cid -> lookupTransform(tMs, cid) } else null
            )
            val composeOwnsBasePass = canComposeRenderBasePass(
                isPlaying = isPlaying,
                framePlan = curPlan,
                activePipeline = activePipeline,
                useProxies = useProxies,
                previewScale = previewRenderScale,
                clipBitmaps = clipBitmaps
            )
            val needsGlBasePass = !composeOwnsBasePass
            renderer.submitLiveScene(
                project = project,
                selectedClipId = selectedClipId,
                isPlaying = isPlaying,
                playbackSpeed = playbackSpeed,
                cachedTransformLookup = lookupTransform,
                renderGlBasePass = needsGlBasePass
            )
            if (needsGlBasePass || lastGlBasePassEnabled != false) {
                glView.requestRenderIfIdle()
            }
            lastGlBasePassEnabled = needsGlBasePass
        } else {
            lastGlBasePassEnabled = null
        }
    }

    LaunchedEffect(
        activePipeline,
        mediaPreloadSignature,
        previewRenderScale,
        hardwareAccelerationEnabled,
        useProxies,
        isPlaying,
        hasPreloadableMedia,
        glPair
    ) {
        val preloadAt: suspend (Long) -> Unit = { tMs ->
            val proj = latestProject
            val selId = latestSelectedClipId
            val lookup = latestLookupTransform
            val plan = activePipeline.buildFramePlan(
                project = proj,
                currentTimeMs = tMs,
                selectedClipId = selId,
                cachedTransformLookup = if (lookup != null) { cid -> lookup(tMs, cid) } else null
            )
            if (hasPreloadableMedia) {
                val loaded = activePipeline.preloadFramesForPlan(
                    context = context,
                    plan = plan,
                    useProxies = latestUseProxies,
                    isPlaying = latestIsPlaying
                )
                if (loaded > 0) {
                    glPair?.first?.requestRenderIfIdle()
                    frameRevision++
                }
            }
        }

        if (isPlaying) {
            preloadAt(currentTimeMsProvider())
            if (hasPreloadableMedia) {
                // Warm-decode any animated GIFs in the project on IO once so VSync GL never pops blank
                kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    val scale = activePipeline.previewRenderScale.value
                    val proj = latestProject
                    for (track in proj.tracks) {
                        if (!track.isVisible) continue
                        for (clip in track.clips) {
                            val u = if (latestUseProxies && clip.proxyStatus == ProxyStatus.READY && !clip.proxyUri.isNullOrBlank()) {
                                clip.proxyUri
                            } else {
                                clip.mediaUri
                            }
                            if (!u.isNullOrBlank() && DeviceMediaScanner.isGifUri(context, u)) {
                                GpuTexturePool.decodeOrFetchPreviewFrame(
                                    context = context.applicationContext,
                                    uriString = u,
                                    isVideoHint = false,
                                    sourceTimeMs = 0L,
                                    previewScale = scale
                                )
                            }
                        }
                    }
                }
                glPair?.first?.requestRenderIfIdle()
                // Periodically preload newly entered non-OES clips without triggering Compose recomposition
                while (true) {
                    delay(120L)
                    val tNow = currentTimeMsProvider()
                    val proj = latestProject
                    val selId = latestSelectedClipId
                    val lookup = latestLookupTransform
                    val planNow = activePipeline.buildFramePlan(
                        project = proj,
                        currentTimeMs = tNow,
                        selectedClipId = selId,
                        cachedTransformLookup = if (lookup != null) { cid -> lookup(tNow, cid) } else null
                    )
                    val loaded = activePipeline.preloadFramesForPlan(
                        context = context,
                        plan = planNow,
                        useProxies = latestUseProxies,
                        isPlaying = true
                    )
                    if (loaded > 0) {
                        glPair?.first?.requestRenderIfIdle()
                        frameRevision++
                    }
                }
            }
        } else {
            if (currentTimeMsFlow != null) {
                currentTimeMsFlow.collect { tMs ->
                    val proj = latestProject
                    val selId = latestSelectedClipId
                    val lookup = latestLookupTransform
                    val plan = activePipeline.buildFramePlan(
                        project = proj,
                        currentTimeMs = tMs,
                        selectedClipId = selId,
                        cachedTransformLookup = if (lookup != null) { cid -> lookup(tMs, cid) } else null
                    )
                    val composeOwnsBasePass = canComposeRenderBasePass(
                        isPlaying = false,
                        framePlan = plan,
                        activePipeline = activePipeline,
                        useProxies = latestUseProxies,
                        previewScale = previewRenderScale,
                        clipBitmaps = clipBitmaps
                    )
                    val needsGlBasePass = !composeOwnsBasePass
                    glPair?.let { (glView, renderer) ->
                        renderer.submitFramePlan(
                            plan = plan,
                            isPlaying = false,
                            playbackSpeed = latestPlaybackSpeed,
                            project = proj,
                            selectedClipId = selId,
                            cachedTransformLookup = lookup,
                            renderGlBasePass = needsGlBasePass
                        )
                        if (needsGlBasePass || lastGlBasePassEnabled != false) {
                            glView.requestRenderIfIdle()
                        }
                        lastGlBasePassEnabled = needsGlBasePass
                    }
                    if (hasPreloadableMedia) {
                        val loaded = activePipeline.preloadFramesForPlan(
                            context = context,
                            plan = plan,
                            useProxies = latestUseProxies,
                            isPlaying = false
                        )
                        if (loaded > 0) {
                            val composeOwnsAfterLoad = canComposeRenderBasePass(
                                isPlaying = false,
                                framePlan = plan,
                                activePipeline = activePipeline,
                                useProxies = latestUseProxies,
                                previewScale = previewRenderScale,
                                clipBitmaps = clipBitmaps
                            )
                            val needsGlAfterLoad = !composeOwnsAfterLoad
                            glPair?.let { (glView, renderer) ->
                                renderer.submitFramePlan(
                                    plan = plan,
                                    isPlaying = false,
                                    playbackSpeed = latestPlaybackSpeed,
                                    project = proj,
                                    selectedClipId = selId,
                                    cachedTransformLookup = lookup,
                                    renderGlBasePass = needsGlAfterLoad
                                )
                                glView.requestRenderIfIdle()
                                lastGlBasePassEnabled = needsGlAfterLoad
                            }
                            frameRevision++
                        }
                    }
                }
            } else {
                preloadAt(currentTimeMs)
            }
        }
    }

    val uiConfig = studioUiConfig()
    val monitorOuterBg = if (uiConfig.backgroundImageUri != null) {
        Color.Transparent
    } else {
        palette.darkBg.copy(alpha = uiConfig.uiStyle.surfaceAlpha)
    }
    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .clip(uiConfig.buttonShape)
            .background(monitorOuterBg)
            .border(uiConfig.uiStyle.borderWidthDp.dp, palette.border, uiConfig.buttonShape)
            .clipToBounds(),
        contentAlignment = Alignment.Center
    ) {
        val containerAspectRatio = maxWidth / maxHeight
        val projectRatio = project.aspectRatio.ratioFloat

        Box(
            modifier = Modifier
                .aspectRatio(projectRatio, matchHeightConstraintsFirst = (projectRatio < containerAspectRatio))
                .graphicsLayer {
                    scaleX = viewportZoom
                    scaleY = viewportZoom
                    translationX = viewportPan.x
                    translationY = viewportPan.y
                }
                .clip(RoundedCornerShape(4.dp))
                .background(Color.Black)
                .pointerInput(selectedClipId, isInspectZoomMode) {
                    awaitEachGesture {
                        var rotationAcc = 0f
                        var zoomAcc = 1f
                        var panAcc = Offset.Zero
                        var pastTouchSlop = false
                        var usedMultiTouch = false
                        val touchSlop = viewConfiguration.touchSlop

                        awaitFirstDown(requireUnconsumed = false)
                        do {
                            val event = awaitPointerEvent()
                            val canceled = event.changes.any { it.isConsumed }
                            if (!canceled) {
                                if (event.changes.count { it.pressed } >= 2) {
                                    usedMultiTouch = true
                                }
                                val zoomChange = event.calculateZoom()
                                val rotationChange = event.calculateRotation()
                                val panChange = event.calculatePan()

                                if (!pastTouchSlop) {
                                    zoomAcc *= zoomChange
                                    rotationAcc += rotationChange
                                    panAcc += panChange

                                    val centroidSize = event.calculateCentroidSize(useCurrent = false)
                                    val zoomMotion = abs(1 - zoomAcc) * centroidSize
                                    val rotationMotion = abs(rotationAcc * PI.toFloat() * centroidSize / 180f)
                                    val panMotion = panAcc.getDistance()

                                    if (zoomMotion > touchSlop ||
                                        rotationMotion > touchSlop ||
                                        panMotion > touchSlop
                                    ) {
                                        pastTouchSlop = true
                                    }
                                }

                                if (pastTouchSlop) {
                                    if (rotationChange != 0f || zoomChange != 1f || panChange != Offset.Zero) {
                                        if (isInspectZoomMode || selectedClipId == null) {
                                            val nextZoom = (viewportZoom * zoomChange).coerceIn(1f, 5f)
                                            viewportZoom = nextZoom
                                            viewportPan = if (nextZoom > 1.02f) {
                                                viewportPan + panChange
                                            } else {
                                                Offset.Zero
                                            }
                                        } else {
                                            val suppressPan =
                                                (latestIsScalePositionLocked && (usedMultiTouch || abs(zoomChange - 1f) > 0.0001f)) ||
                                                    (latestIsRotatePositionLocked && (usedMultiTouch || abs(rotationChange) > 0.001f))
                                            val (localDx, localDy) = if (suppressPan) {
                                                0f to 0f
                                            } else {
                                                mapViewportPanToClipLocalDelta(
                                                    project = latestProject,
                                                    clipId = selectedClipId,
                                                    currentTimeMs = currentTimeMsProvider(),
                                                    panX = panChange.x,
                                                    panY = panChange.y
                                                )
                                            }
                                            latestOnUpdateClipTransform(
                                                selectedClipId,
                                                localDx,
                                                localDy,
                                                zoomChange,
                                                rotationChange
                                            )
                                        }
                                    }
                                    event.changes.forEach {
                                        if (it.positionChanged()) {
                                            it.consume()
                                        }
                                    }
                                }
                            }
                        } while (!canceled && event.changes.any { it.pressed })
                    }
                }
                .testTag("video_monitor_viewport")
        ) {
            // 0. Cached transparency checkerboard & safety margins behind GL & Compose layers
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .drawWithCache {
                        val canvasW = size.width
                        val canvasH = size.height
                        val checkSize = 12.dp.toPx()
                        val cols = (canvasW / checkSize).toInt() + 1
                        val rows = (canvasH / checkSize).toInt() + 1
                        val lightCheckerPath = Path().apply {
                            for (r in 0 until rows) {
                                for (c in 0 until cols) {
                                    if (((r + c) % 2) == 0) {
                                        addRect(
                                            Rect(
                                                c * checkSize,
                                                r * checkSize,
                                                (c + 1) * checkSize,
                                                (r + 1) * checkSize
                                            )
                                        )
                                    }
                                }
                            }
                        }
                        onDrawBehind {
                            drawRect(color = Color(0xFF0A0A0A))
                            drawPath(lightCheckerPath, color = Color(0xFF141414))
                            drawRect(
                                color = Color(0x15FFFFFF),
                                topLeft = Offset(canvasW * 0.05f, canvasH * 0.05f),
                                size = Size(canvasW * 0.90f, canvasH * 0.90f),
                                style = Stroke(width = 1f)
                            )
                            drawRect(
                                color = Color(0x10FFFFFF),
                                topLeft = Offset(canvasW * 0.10f, canvasH * 0.10f),
                                size = Size(canvasW * 0.80f, canvasH * 0.80f),
                                style = Stroke(width = 1f)
                            )
                        }
                    }
            )

            LaunchedEffect(glPair, isPlaying, hardwareAccelerationEnabled) {
                glPair?.first?.setContinuousRender(isPlaying && hardwareAccelerationEnabled)
            }
            if (hardwareAccelerationEnabled) {
                AndroidView(
                    factory = { ctx ->
                        val glView = GLTextureView(ctx)
                        val renderer = GpuTimelineRenderer(
                            context = ctx,
                            pipeline = activePipeline,
                            useProxiesProvider = { latestUseProxies },
                            onRequestRender = { glView.requestRenderIfIdle() },
                            currentTimeMsProvider = currentTimeMsProvider
                        ).also { r ->
                            val tMs = currentTimeMsProvider()
                            val initPlan = activePipeline.buildFramePlan(
                                project = project,
                                currentTimeMs = tMs,
                                selectedClipId = selectedClipId,
                                cachedTransformLookup = if (lookupTransform != null) { cid -> lookupTransform(tMs, cid) } else null
                            )
                            val composeOwnsBasePass = canComposeRenderBasePass(
                                isPlaying = isPlaying,
                                framePlan = initPlan,
                                activePipeline = activePipeline,
                                useProxies = useProxies,
                                previewScale = previewRenderScale,
                                clipBitmaps = clipBitmaps
                            )
                            r.submitFramePlan(
                                plan = initPlan,
                                isPlaying = isPlaying,
                                playbackSpeed = playbackSpeed,
                                project = project,
                                selectedClipId = selectedClipId,
                                cachedTransformLookup = lookupTransform,
                                renderGlBasePass = !composeOwnsBasePass
                            )
                        }
                        glView.setRenderer(renderer)
                        glView.setContinuousRender(isPlaying)
                        glPair = glView to renderer
                        glView
                    },
                    update = { _ ->
                        // Synchronous live scene sync handled via SideEffect + Choreographer VSync
                    },
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("gpu_gl_surface_view")
                )
            }
            DisposableEffect(hardwareAccelerationEnabled) {
                onDispose {
                    glPair?.let { (glView, renderer) ->
                        glView.setContinuousRender(false)
                        glView.queueEvent { renderer.releaseOnGlThread() }
                        glView.shutdown()
                    }
                    glPair = null
                }
            }

            // Isolated Compose overlay Canvas (zero recomposition & zero Main-Thread GL-layer work during playback)
            val canvasTimeState = remember(currentTimeMsFlow) {
                mutableLongStateOf(currentTimeMsProvider())
            }
            val hasComposeOnlyLayers = remember(project) {
                var needsCompose = false
                for (track in project.tracks) {
                    if (!track.isVisible) continue
                    for (clip in track.clips) {
                        if (clip.type == ClipType.CAMERA) continue
                        val isGlType = clip.type == ClipType.VIDEO_SAMPLE ||
                            clip.type == ClipType.COLOR_BG
                        if (!isGlType || clip.masks.isNotEmpty() || clip.effects.any { it.isEnabled } || clip.motionBlur.enabled) {
                            needsCompose = true
                            break
                        }
                    }
                    if (needsCompose) break
                }
                needsCompose
            }
            val allGlCompatible = remember(project, selectedClipId, hardwareAccelerationEnabled, activeBackend, isPlaying, hasComposeOnlyLayers) {
                hardwareAccelerationEnabled &&
                    activeBackend == HardwareBackend.GLES20_GPU &&
                    isPlaying &&
                    !hasComposeOnlyLayers &&
                    selectedClipId == null
            }
            val selectedClipObj = remember(project, selectedClipId) {
                selectedClipId?.let { project.findClip(it) }
            }
            val selectionHudStaticDuringPlay = remember(project, selectedClipObj, hardwareAccelerationEnabled, activeBackend, isPlaying, hasComposeOnlyLayers) {
                if (!hardwareAccelerationEnabled || activeBackend != HardwareBackend.GLES20_GPU || !isPlaying || hasComposeOnlyLayers || selectedClipObj == null) {
                    false
                } else if (selectedClipObj.type == ClipType.CAMERA) {
                    false
                } else {
                    val camStatic = project.tracks.none { tr ->
                        tr.isVisible && tr.clips.any {
                            it.type == ClipType.CAMERA && (
                                it.keyframeTracks.isNotEmpty() ||
                                    it.parentClipId != null ||
                                    (it.cameraConfig?.motionPreset ?: CameraMotionPreset.STATIC) != CameraMotionPreset.STATIC ||
                                    (it.cameraConfig?.handheldShake ?: 0f) > 0.001f
                                )
                        }
                    }
                    camStatic &&
                        selectedClipObj.keyframeTracks.isEmpty() &&
                        selectedClipObj.parentClipId == null &&
                        (selectedClipObj.inTransition == null || selectedClipObj.inTransition.type == com.kidgamer0022.supernova.model.TransitionType.NONE)
                }
            }

            if (currentTimeMsFlow != null) {
                LaunchedEffect(currentTimeMsFlow, allGlCompatible, selectionHudStaticDuringPlay) {
                    if (!allGlCompatible && !selectionHudStaticDuringPlay) {
                        currentTimeMsFlow.collect { canvasTimeState.longValue = it }
                    }
                }
            } else {
                canvasTimeState.longValue = currentTimeMs
            }

            if (!allGlCompatible) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    @Suppress("UNUSED_VARIABLE")
                    val rev = frameRevision
                    val drawTimeMs = if (selectionHudStaticDuringPlay) {
                        selectedClipObj?.startTimeMs ?: 0L
                    } else {
                        canvasTimeState.longValue
                    }
                    val framePlan = activePipeline.buildFramePlan(
                        project = project,
                        currentTimeMs = drawTimeMs,
                        selectedClipId = selectedClipId,
                        cachedTransformLookup = if (lookupTransform != null) { cid -> lookupTransform(drawTimeMs, cid) } else null
                    )
                    val canvasW = size.width
                    val canvasH = size.height

                    val composeOwnsBasePass = canComposeRenderBasePass(
                        isPlaying = isPlaying,
                        framePlan = framePlan,
                        activePipeline = activePipeline,
                        useProxies = useProxies,
                        previewScale = previewRenderScale,
                        clipBitmaps = clipBitmaps
                    )
                    val glHandlesBasePass = !composeOwnsBasePass &&
                        hardwareAccelerationEnabled &&
                        activeBackend == HardwareBackend.GLES20_GPU &&
                        framePlan.layers.any { it.isRenderableByGlBasePass }

                    val activeCamera = framePlan.activeCamera

                    fun DrawScope.renderScenePass() {
                        for (layer in framePlan.layers) {
                            val clip = layer.clip
                            val transform = layer.worldTransform
                            val isSelected = layer.isSelected
                            val clipColorFilter = layer.colorFilter
                            val wipeFraction = layer.wipeFraction
                            val effScaleX = layer.effectiveScaleX
                            val effScaleY = layer.effectiveScaleY

                            val centerX = canvasW / 2f + transform.positionX + layer.transitionOffsetXRatio * canvasW
                            val centerY = canvasH / 2f + transform.positionY + layer.transitionOffsetYRatio * canvasH

                            // Draw visual parent link line when parent exists
                            val parentId = clip.parentClipId
                            if (parentId != null) {
                                val parentClip = project.findClip(parentId)
                                val showLine = (parentClip?.nullConfig?.showLinkLines != false) || isSelected || parentId == selectedClipId
                                if (parentClip != null && showLine) {
                                    val parentT = KeyframeEvaluator.evaluateClipWorldTransform(parentClip, project, drawTimeMs)
                                    val px = canvasW / 2f + parentT.positionX
                                    val py = canvasH / 2f + parentT.positionY
                                    drawLine(
                                        color = Color(parentClip.nullConfig?.markerColorHex ?: 0xFFFFFFFF).copy(alpha = 0.65f),
                                        start = Offset(px, py),
                                        end = Offset(centerX, centerY),
                                        strokeWidth = 1.6.dp.toPx(),
                                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                                    )
                                }
                            }

                            val boundsSize = computeClipBounds(
                                clip = clip,
                                currentTimeMs = drawTimeMs,
                                sourceTimeMs = layer.sourceTimeMs,
                                canvasW = canvasW,
                                canvasH = canvasH,
                                clipBitmaps = clipBitmaps,
                                activePipeline = activePipeline,
                                previewScale = previewRenderScale,
                                textMeasurer = textMeasurer,
                                textLayoutCache = textLayoutCache,
                                useProxies = useProxies
                            )
                            val bw = boundsSize.width.coerceAtLeast(16f)
                            val bh = boundsSize.height.coerceAtLeast(16f)

                            val clipLocalMs = (drawTimeMs - clip.startTimeMs).coerceAtLeast(0L)
                            val fxMod = EffectCompositor.evaluateClipModulation(
                                effects = clip.effects,
                                clipLocalMs = clipLocalMs,
                                globalTimeMs = drawTimeMs,
                                canvasW = bw,
                                canvasH = bh,
                                scaleRef = (minOf(canvasW, canvasH) / 420f).coerceAtLeast(0.25f)
                            )
                            val finalClipColorFilter = if (fxMod.combinedColorMatrix != null) {
                                val combinedMat = EffectCompositor.combineColorMatrices(
                                    layer.colorMatrixValues,
                                    fxMod.combinedColorMatrix
                                ) ?: fxMod.combinedColorMatrix
                                ColorFilter.colorMatrix(ColorMatrix(combinedMat))
                            } else {
                                clipColorFilter
                            }

                            val modCenterX = centerX + fxMod.offsetX
                            val modCenterY = centerY + fxMod.offsetY
                            val modScaleX = effScaleX * fxMod.scaleXMult
                            val modScaleY = effScaleY * fxMod.scaleYMult
                            val modRotation = transform.rotation + fxMod.rotationDeg
                            val modSkewX = transform.skewX + fxMod.skewXDeg

                            val effectiveTransform = transform.copy(
                                opacity = layer.effectiveAlpha
                            )
                            val resolvedBlend = resolveComposeBlendMode(clip)
                            val preferredUri = if (useProxies && !clip.proxyUri.isNullOrBlank()) clip.proxyUri else clip.mediaUri
                            val glTextureReady = if (clip.type == ClipType.VIDEO_SAMPLE && !preferredUri.isNullOrBlank()) {
                                activePipeline.isOesActive(preferredUri) ||
                                    com.kidgamer0022.supernova.engine.GifFrameDecoder.getCachedSequence(preferredUri, previewRenderScale.maxEdgePx) != null ||
                                    GpuTexturePool.getCachedPreviewFrame(
                                        uriString = preferredUri,
                                        timeBucketMs = 0L,
                                        maxEdgePx = previewRenderScale.maxEdgePx
                                    ) != null
                            } else {
                                true
                            }
                            val skipDrawBecauseGlRendered = glHandlesBasePass && layer.isRenderableByGlBasePass && glTextureReady

                            // Motion Blur directional ghost passes (Compose pass only when not handled by GL)
                            if (!skipDrawBecauseGlRendered && clip.motionBlur.enabled && (abs(layer.motionBlurVelDx) > 0.4f || abs(layer.motionBlurVelDy) > 0.4f)) {
                                val steps = 3
                                for (step in 1..steps) {
                                    val frac = step.toFloat() / steps.toFloat()
                                    val ghostAlpha = (effectiveTransform.opacity * clip.motionBlur.intensity * 0.24f / step).coerceIn(0f, 0.5f)
                                    val ghostT = effectiveTransform.copy(opacity = ghostAlpha)
                                    translate(
                                        left = modCenterX - layer.motionBlurVelDx * frac * clip.motionBlur.intensity + transform.pivotX,
                                        top = modCenterY - layer.motionBlurVelDy * frac * clip.motionBlur.intensity + transform.pivotY
                                    ) {
                                        rotate(degrees = modRotation, pivot = Offset.Zero) {
                                            val hasSkew = abs(modSkewX) > 0.01f || abs(transform.skewY) > 0.01f
                                            if (hasSkew) {
                                                drawContext.canvas.nativeCanvas.save()
                                                drawContext.canvas.nativeCanvas.skew(
                                                    tan(Math.toRadians(modSkewX.toDouble())).toFloat(),
                                                    tan(Math.toRadians(transform.skewY.toDouble())).toFloat()
                                                )
                                            }
                                            try {
                                                scale(scaleX = modScaleX, scaleY = modScaleY, pivot = Offset.Zero) {
                                                    translate(left = -transform.pivotX, top = -transform.pivotY) {
                                                        clipRect(-bw / 2f, -bh / 2f, -bw / 2f + bw * wipeFraction, bh / 2f) {
                                                            drawClipLayerContent(
                                                                context = context,
                                                                clip = clip,
                                                                currentTimeMs = drawTimeMs,
                                                                sourceTimeMs = layer.sourceTimeMs,
                                                                canvasW = canvasW,
                                                                canvasH = canvasH,
                                                                clipBitmaps = clipBitmaps,
                                                                activePipeline = activePipeline,
                                                                previewScale = previewRenderScale,
                                                                clipColorFilter = finalClipColorFilter,
                                                                transform = ghostT,
                                                                textMeasurer = textMeasurer,
                                                                textLayoutCache = textLayoutCache,
                                                                useProxies = useProxies
                                                            )
                                                        }
                                                    }
                                                }
                                            } finally {
                                                if (hasSkew) {
                                                    drawContext.canvas.nativeCanvas.restore()
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            // Main layer render with Pivot-anchored rotation/skew/scale + BlendMode layer
                            translate(
                                left = modCenterX + transform.pivotX,
                                top = modCenterY + transform.pivotY
                            ) {
                                rotate(degrees = modRotation, pivot = Offset.Zero) {
                                    val hasSkew = abs(modSkewX) > 0.01f || abs(transform.skewY) > 0.01f
                                    if (hasSkew) {
                                        drawContext.canvas.nativeCanvas.save()
                                        drawContext.canvas.nativeCanvas.skew(
                                            tan(Math.toRadians(modSkewX.toDouble())).toFloat(),
                                            tan(Math.toRadians(transform.skewY.toDouble())).toFloat()
                                        )
                                    }
                                    try {
                                    scale(scaleX = modScaleX, scaleY = modScaleY, pivot = Offset.Zero) {
                                        translate(left = -transform.pivotX, top = -transform.pivotY) {
                                            if (!skipDrawBecauseGlRendered) {
                                                val layerPaint = if (resolvedBlend != BlendMode.SrcOver) {
                                                    Paint().apply { blendMode = resolvedBlend }
                                                } else null
                                                val layerBoundMult = if (fxMod.copyBackground != null) 3.5f else 1f
                                                if (layerPaint != null) {
                                                    drawContext.canvas.saveLayer(
                                                        Rect(-bw * layerBoundMult, -bh * layerBoundMult, bw * layerBoundMult, bh * layerBoundMult),
                                                        layerPaint
                                                    )
                                                }
                                                try {
                                                    val allowExpandOutsideClip = wipeFraction >= 0.999f &&
                                                        (fxMod.copyBackground != null || fxMod.depth3d != null)
                                                    val enabledMask = clip.masks.firstOrNull { it.isEnabled }
                                                    if (enabledMask != null) {
                                                        val evaluatedMask = MaskCompositor.evaluateMask(
                                                            mask = enabledMask,
                                                            currentTimeMs = drawTimeMs,
                                                            clipStartTimeMs = clip.startTimeMs,
                                                            clipWidth = bw,
                                                            clipHeight = bh
                                                        )
                                                        val transformedMaskPath = Path().apply {
                                                            addPath(evaluatedMask.path)
                                                            val maskMatrix = androidx.compose.ui.graphics.Matrix()
                                                            maskMatrix.translate(evaluatedMask.positionX, evaluatedMask.positionY)
                                                            maskMatrix.rotateZ(evaluatedMask.rotation)
                                                            transform(maskMatrix)
                                                        }
                                                        val maskedTransform = effectiveTransform.copy(
                                                            opacity = (effectiveTransform.opacity * evaluatedMask.opacity).coerceIn(0f, 1f)
                                                        )

                                                        clipPath(transformedMaskPath) {
                                                            if (allowExpandOutsideClip) {
                                                                drawModulatedClipLayerContent(
                                                                    context = context,
                                                                    clip = clip,
                                                                    currentTimeMs = drawTimeMs,
                                                                    sourceTimeMs = layer.sourceTimeMs,
                                                                    canvasW = canvasW,
                                                                    canvasH = canvasH,
                                                                    clipBoundW = bw,
                                                                    clipBoundH = bh,
                                                                    clipBitmaps = clipBitmaps,
                                                                    activePipeline = activePipeline,
                                                                    previewScale = previewRenderScale,
                                                                    clipColorFilter = finalClipColorFilter,
                                                                    modulation = fxMod,
                                                                    transform = maskedTransform,
                                                                    textMeasurer = textMeasurer,
                                                                    textLayoutCache = textLayoutCache,
                                                                    useProxies = useProxies
                                                                )
                                                                clipRect(-bw / 2f, -bh / 2f, -bw / 2f + bw * wipeFraction, bh / 2f) {
                                                                    clip.effects.filter { it.isActiveAt(clipLocalMs) }.forEach { fx ->
                                                                        EffectRenderer.run {
                                                                            drawEffectOverlay(
                                                                                effect = fx,
                                                                                canvasW = bw,
                                                                                canvasH = bh,
                                                                                currentTimeMs = drawTimeMs
                                                                            )
                                                                        }
                                                                    }
                                                                }
                                                            } else {
                                                                clipRect(-bw / 2f, -bh / 2f, -bw / 2f + bw * wipeFraction, bh / 2f) {
                                                                    drawModulatedClipLayerContent(
                                                                        context = context,
                                                                        clip = clip,
                                                                        currentTimeMs = drawTimeMs,
                                                                        sourceTimeMs = layer.sourceTimeMs,
                                                                        canvasW = canvasW,
                                                                        canvasH = canvasH,
                                                                        clipBoundW = bw,
                                                                        clipBoundH = bh,
                                                                        clipBitmaps = clipBitmaps,
                                                                        activePipeline = activePipeline,
                                                                        previewScale = previewRenderScale,
                                                                        clipColorFilter = finalClipColorFilter,
                                                                        modulation = fxMod,
                                                                        transform = maskedTransform,
                                                                        textMeasurer = textMeasurer,
                                                                        textLayoutCache = textLayoutCache,
                                                                        useProxies = useProxies
                                                                    )
                                                                    clip.effects.filter { it.isActiveAt(clipLocalMs) }.forEach { fx ->
                                                                        EffectRenderer.run {
                                                                            drawEffectOverlay(
                                                                                effect = fx,
                                                                                canvasW = bw,
                                                                                canvasH = bh,
                                                                                currentTimeMs = drawTimeMs
                                                                            )
                                                                        }
                                                                    }
                                                                }
                                                            }
                                                        }

                                                        if (evaluatedMask.borderWidthPx > 0.5f) {
                                                            drawPath(
                                                                path = transformedMaskPath,
                                                                color = Color(evaluatedMask.borderColorHex).copy(alpha = evaluatedMask.opacity.coerceIn(0f, 1f)),
                                                                style = Stroke(width = evaluatedMask.borderWidthPx)
                                                            )
                                                        }

                                                        if (isSelected) {
                                                            drawPath(
                                                                path = transformedMaskPath,
                                                                color = palette.accentSecondary,
                                                                style = Stroke(
                                                                    width = 2.dp.toPx(),
                                                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)
                                                                )
                                                            )
                                                            if (enabledMask.shapeType == MaskShapeType.FREEFORM_POLYGON) {
                                                                enabledMask.vertices.forEach { v ->
                                                                    val pt = Offset(
                                                                        v.x * evaluatedMask.scaleX + evaluatedMask.positionX,
                                                                        v.y * evaluatedMask.scaleY + evaluatedMask.positionY
                                                                    )
                                                                    drawCircle(Color.White, 5.dp.toPx(), pt)
                                                                    drawCircle(palette.accentSecondary, 5.dp.toPx(), pt, style = Stroke(2.dp.toPx()))
                                                                }
                                                            }
                                                        }
                                                    } else if (allowExpandOutsideClip) {
                                                        drawModulatedClipLayerContent(
                                                            context = context,
                                                            clip = clip,
                                                            currentTimeMs = drawTimeMs,
                                                            sourceTimeMs = layer.sourceTimeMs,
                                                            canvasW = canvasW,
                                                            canvasH = canvasH,
                                                            clipBoundW = bw,
                                                            clipBoundH = bh,
                                                            clipBitmaps = clipBitmaps,
                                                            activePipeline = activePipeline,
                                                            previewScale = previewRenderScale,
                                                            clipColorFilter = finalClipColorFilter,
                                                            modulation = fxMod,
                                                            transform = effectiveTransform,
                                                            textMeasurer = textMeasurer,
                                                            textLayoutCache = textLayoutCache,
                                                            useProxies = useProxies
                                                        )
                                                        clipRect(-bw / 2f, -bh / 2f, -bw / 2f + bw * wipeFraction, bh / 2f) {
                                                            clip.effects.filter { it.isActiveAt(clipLocalMs) }.forEach { fx ->
                                                                EffectRenderer.run {
                                                                    drawEffectOverlay(
                                                                        effect = fx,
                                                                        canvasW = bw,
                                                                        canvasH = bh,
                                                                        currentTimeMs = drawTimeMs
                                                                    )
                                                                }
                                                            }
                                                        }
                                                    } else {
                                                        clipRect(-bw / 2f, -bh / 2f, -bw / 2f + bw * wipeFraction, bh / 2f) {
                                                            drawModulatedClipLayerContent(
                                                                context = context,
                                                                clip = clip,
                                                                currentTimeMs = drawTimeMs,
                                                                sourceTimeMs = layer.sourceTimeMs,
                                                                canvasW = canvasW,
                                                                canvasH = canvasH,
                                                                clipBoundW = bw,
                                                                clipBoundH = bh,
                                                                clipBitmaps = clipBitmaps,
                                                                activePipeline = activePipeline,
                                                                previewScale = previewRenderScale,
                                                                clipColorFilter = finalClipColorFilter,
                                                                modulation = fxMod,
                                                                transform = effectiveTransform,
                                                                textMeasurer = textMeasurer,
                                                                textLayoutCache = textLayoutCache,
                                                                useProxies = useProxies
                                                            )
                                                            clip.effects.filter { it.isActiveAt(clipLocalMs) }.forEach { fx ->
                                                                EffectRenderer.run {
                                                                    drawEffectOverlay(
                                                                        effect = fx,
                                                                        canvasW = bw,
                                                                        canvasH = bh,
                                                                        currentTimeMs = drawTimeMs
                                                                    )
                                                                }
                                                            }
                                                        }
                                                    }
                                                } finally {
                                                    if (layerPaint != null) {
                                                        drawContext.canvas.restore()
                                                    }
                                                }
                                            }

                                            // Selection Bounding Box & Pivot Reticle (always rendered on Compose HUD overlay)
                                            if (isSelected) {
                                                val bboxW = when (clip.type) {
                                                    ClipType.SHAPE, ClipType.STICKER -> 150.dp.toPx()
                                                    ClipType.MODEL_3D -> 185.dp.toPx()
                                                    ClipType.NULL_OBJECT, ClipType.LIGHT -> 74.dp.toPx()
                                                    else -> bw.coerceAtMost(canvasW * 0.92f)
                                                }
                                                val bboxH = when (clip.type) {
                                                    ClipType.SHAPE, ClipType.STICKER -> 150.dp.toPx()
                                                    ClipType.MODEL_3D -> 185.dp.toPx()
                                                    ClipType.NULL_OBJECT, ClipType.LIGHT -> 74.dp.toPx()
                                                    else -> bh.coerceAtMost(canvasH * 0.85f)
                                                }
                                                val halfBw = bboxW / 2f
                                                val halfBh = bboxH / 2f

                                                drawRect(
                                                    color = palette.accentPrimary,
                                                    topLeft = Offset(-halfBw, -halfBh),
                                                    size = Size(bboxW, bboxH),
                                                    style = Stroke(width = 2.dp.toPx())
                                                )

                                                val handleR = 6.dp.toPx()
                                                drawCircle(Color.White, handleR, Offset(-halfBw, -halfBh))
                                                drawCircle(palette.accentPrimary, handleR, Offset(-halfBw, -halfBh), style = Stroke(2f))
                                                drawCircle(Color.White, handleR, Offset(halfBw, -halfBh))
                                                drawCircle(palette.accentPrimary, handleR, Offset(halfBw, -halfBh), style = Stroke(2f))
                                                drawCircle(Color.White, handleR, Offset(-halfBw, halfBh))
                                                drawCircle(palette.accentPrimary, handleR, Offset(-halfBw, halfBh), style = Stroke(2f))
                                                drawCircle(Color.White, handleR, Offset(halfBw, halfBh))
                                                drawCircle(palette.accentPrimary, handleR, Offset(halfBw, halfBh), style = Stroke(2f))

                                                val rotHandleY = -halfBh - 28.dp.toPx()
                                                drawLine(
                                                    color = palette.accentPrimary,
                                                    start = Offset(0f, -halfBh),
                                                    end = Offset(0f, rotHandleY),
                                                    strokeWidth = 2f
                                                )
                                                drawCircle(Color.White, handleR + 2f, Offset(0f, rotHandleY))
                                                drawCircle(palette.accentTertiary, handleR + 2f, Offset(0f, rotHandleY), style = Stroke(2f))

                                                // Draw Pivot Point Target Reticle at (pivotX, pivotY)
                                                val piv = Offset(transform.pivotX, transform.pivotY)
                                                drawCircle(palette.accentTertiary.copy(alpha = 0.25f), 11.dp.toPx(), piv)
                                                drawCircle(palette.accentTertiary, 7.dp.toPx(), piv, style = Stroke(2.dp.toPx()))
                                                drawLine(palette.accentTertiary, piv + Offset(-11.dp.toPx(), 0f), piv + Offset(11.dp.toPx(), 0f), strokeWidth = 2f)
                                                drawLine(palette.accentTertiary, piv + Offset(0f, -11.dp.toPx()), piv + Offset(0f, 11.dp.toPx()), strokeWidth = 2f)
                                            }
                                        }
                                    }
                                    } finally {
                                        if (hasSkew) {
                                            drawContext.canvas.nativeCanvas.restore()
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (activeCamera.isActive) {
                        translate(left = canvasW / 2f, top = canvasH / 2f) {
                            rotate(degrees = -activeCamera.rollDegrees, pivot = Offset.Zero) {
                                scale(scaleX = activeCamera.zoom, scaleY = activeCamera.zoom, pivot = Offset.Zero) {
                                    translate(left = -canvasW / 2f - activeCamera.panX, top = -canvasH / 2f - activeCamera.panY) {
                                        renderScenePass()
                                    }
                                }
                            }
                        }
                        if (activeCamera.vignette > 0.01f) {
                            drawRect(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        Color.Black.copy(alpha = (0.72f * activeCamera.vignette).coerceIn(0f, 0.9f))
                                    ),
                                    center = Offset(canvasW / 2f, canvasH / 2f),
                                    radius = maxOf(canvasW, canvasH) * 0.65f
                                ),
                                topLeft = Offset.Zero,
                                size = Size(canvasW, canvasH)
                            )
                        }
                        val camSelected = activeCamera.activeCameraClipId == selectedClipId
                        if (camSelected || !isPlaying) {
                            val inset = 14.dp.toPx()
                            val arm = 18.dp.toPx()
                            val hudColor = palette.accentPrimary.copy(alpha = if (camSelected) 0.9f else 0.35f)
                            drawLine(hudColor, Offset(inset, inset), Offset(inset + arm, inset), strokeWidth = 2.dp.toPx())
                            drawLine(hudColor, Offset(inset, inset), Offset(inset, inset + arm), strokeWidth = 2.dp.toPx())
                            drawLine(hudColor, Offset(canvasW - inset, inset), Offset(canvasW - inset - arm, inset), strokeWidth = 2.dp.toPx())
                            drawLine(hudColor, Offset(canvasW - inset, inset), Offset(canvasW - inset, inset + arm), strokeWidth = 2.dp.toPx())
                            drawLine(hudColor, Offset(inset, canvasH - inset), Offset(inset + arm, canvasH - inset), strokeWidth = 2.dp.toPx())
                            drawLine(hudColor, Offset(inset, canvasH - inset), Offset(inset, canvasH - inset - arm), strokeWidth = 2.dp.toPx())
                            drawLine(hudColor, Offset(canvasW - inset, canvasH - inset), Offset(canvasW - inset - arm, canvasH - inset), strokeWidth = 2.dp.toPx())
                            drawLine(hudColor, Offset(canvasW - inset, canvasH - inset), Offset(canvasW - inset, canvasH - inset - arm), strokeWidth = 2.dp.toPx())
                            if (camSelected) {
                                drawRect(
                                    color = hudColor.copy(alpha = 0.42f),
                                    topLeft = Offset(canvasW * 0.08f, canvasH * 0.08f),
                                    size = Size(canvasW * 0.84f, canvasH * 0.84f),
                                    style = Stroke(
                                        width = 1.dp.toPx(),
                                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                                    )
                                )
                                val cx = canvasW / 2f
                                val cy = canvasH / 2f
                                val reticleArm = 10.dp.toPx()
                                drawLine(hudColor, Offset(cx - reticleArm, cy), Offset(cx + reticleArm, cy), strokeWidth = 1.4.dp.toPx())
                                drawLine(hudColor, Offset(cx, cy - reticleArm), Offset(cx, cy + reticleArm), strokeWidth = 1.4.dp.toPx())
                                drawCircle(
                                    color = hudColor,
                                    radius = 3.5.dp.toPx(),
                                    center = Offset(inset + 8.dp.toPx(), inset + 8.dp.toPx())
                                )
                            }
                        }
                    } else {
                        renderScenePass()
                    }

                    if (showSafeGrid) {
                        val gridColor = Color.White.copy(alpha = 0.24f)
                        val thirdW = canvasW / 3f
                        val thirdH = canvasH / 3f
                        drawLine(gridColor, Offset(thirdW, 0f), Offset(thirdW, canvasH), strokeWidth = 1.dp.toPx())
                        drawLine(gridColor, Offset(thirdW * 2f, 0f), Offset(thirdW * 2f, canvasH), strokeWidth = 1.dp.toPx())
                        drawLine(gridColor, Offset(0f, thirdH), Offset(canvasW, thirdH), strokeWidth = 1.dp.toPx())
                        drawLine(gridColor, Offset(0f, thirdH * 2f), Offset(canvasW, thirdH * 2f), strokeWidth = 1.dp.toPx())
                        val cx = canvasW / 2f
                        val cy = canvasH / 2f
                        val arm = 10.dp.toPx()
                        drawLine(palette.accentPrimary.copy(alpha = 0.7f), Offset(cx - arm, cy), Offset(cx + arm, cy), strokeWidth = 1.5.dp.toPx())
                        drawLine(palette.accentPrimary.copy(alpha = 0.7f), Offset(cx, cy - arm), Offset(cx, cy + arm), strokeWidth = 1.5.dp.toPx())
                        drawRect(
                            color = palette.accentPrimary.copy(alpha = 0.28f),
                            topLeft = Offset(canvasW * 0.05f, canvasH * 0.05f),
                            size = Size(canvasW * 0.90f, canvasH * 0.90f),
                            style = Stroke(width = 1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f))
                        )
                    }
                }
            }
        }

        if (showOverlayHud) {
        // Overlay HUD Controls (Metadata, HW Pipeline Pill, Zoom Toggle/Reset, Scopes, Step Back/Forward)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(10.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Surface(
                        color = if (hardwareAccelerationEnabled) palette.accentPrimary.copy(alpha = 0.16f) else palette.darkBg.copy(alpha = 0.88f),
                        shape = RoundedCornerShape(6.dp),
                        border = BorderStroke(
                            1.dp,
                            if (hardwareAccelerationEnabled) palette.accentPrimary.copy(alpha = 0.55f) else palette.border
                        ),
                        modifier = Modifier
                            .clickable { onCyclePreviewScale() }
                            .testTag("canvas_hw_pipeline_pill")
                    ) {
                        Text(
                            text = if (hardwareAccelerationEnabled) "GPU • ${previewRenderScale.label}" else "CPU • ${previewRenderScale.label}",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (hardwareAccelerationEnabled) palette.accentPrimary else palette.textSecondary,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // Canvas Pinch-to-Zoom Inspect Toggle & Reset
                    Surface(
                        color = if (isInspectZoomMode || viewportZoom > 1.02f) palette.accentPrimary.copy(alpha = 0.22f) else palette.darkBg.copy(alpha = 0.88f),
                        shape = RoundedCornerShape(6.dp),
                        border = BorderStroke(
                            1.dp,
                            if (isInspectZoomMode || viewportZoom > 1.02f) palette.accentPrimary else palette.border
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .clickable { isInspectZoomMode = !isInspectZoomMode }
                                .padding(horizontal = 7.dp, vertical = 4.dp)
                                .testTag("canvas_zoom_toggle_button"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.ZoomIn,
                                contentDescription = "Toggle Canvas Pinch Zoom",
                                tint = if (isInspectZoomMode || viewportZoom > 1.02f) palette.accentPrimary else palette.textSecondary,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = String.format(Locale.US, "%.1fx", viewportZoom),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isInspectZoomMode || viewportZoom > 1.02f) palette.accentPrimary else palette.textSecondary,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    if (viewportZoom > 1.02f || viewportPan != Offset.Zero) {
                        Surface(
                            color = palette.darkBg.copy(alpha = 0.9f),
                            shape = RoundedCornerShape(6.dp),
                            border = BorderStroke(1.dp, palette.accentPrimary.copy(alpha = 0.6f))
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "Reset Canvas Zoom",
                                tint = palette.accentPrimary,
                                modifier = Modifier
                                    .clickable {
                                        viewportZoom = 1f
                                        viewportPan = Offset.Zero
                                    }
                                    .padding(4.dp)
                                    .size(14.dp)
                                    .testTag("canvas_zoom_reset_button")
                            )
                        }
                    }

                    Surface(
                        color = if (showScopes) palette.accentPrimary.copy(alpha = 0.22f) else palette.darkBg.copy(alpha = 0.88f),
                        shape = RoundedCornerShape(6.dp),
                        border = BorderStroke(1.dp, if (showScopes) palette.accentPrimary else palette.border)
                    ) {
                        Row(
                            modifier = Modifier
                                .clickable { onToggleScopes() }
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Analytics,
                                contentDescription = "Toggle Pro Scopes",
                                tint = if (showScopes) palette.accentPrimary else palette.textSecondary,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "Scopes",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (showScopes) palette.accentPrimary else palette.textSecondary,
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

private fun canComposeRenderBasePass(
    isPlaying: Boolean,
    framePlan: com.kidgamer0022.supernova.engine.gpu.RenderFramePlan,
    activePipeline: HardwareRenderPipeline,
    useProxies: Boolean,
    previewScale: PreviewRenderScale,
    clipBitmaps: Map<Int, ImageBitmap>
): Boolean {
    if (isPlaying) return false
    for (layer in framePlan.layers) {
        if (!layer.isRenderableByGlBasePass) continue
        val clip = layer.clip
        if (clip.type == ClipType.VIDEO_SAMPLE && (!clip.mediaUri.isNullOrBlank() || clip.assetResId != null)) {
            val bmp = activePipeline.getFrameImageBitmapForClip(
                clip = clip,
                sourceTimeMs = layer.sourceTimeMs,
                useProxies = useProxies,
                previewScale = previewScale,
                resourceBitmaps = clipBitmaps
            )
            if (bmp == null) return false
        }
    }
    return true
}

internal fun mapViewportPanToClipLocalDelta(
    project: Project,
    clipId: String,
    currentTimeMs: Long,
    panX: Float,
    panY: Float
): Pair<Float, Float> {
    var dx = panX
    var dy = panY

    val cam = KeyframeEvaluator.evaluateActiveCameraTransform(project, currentTimeMs)
    if (cam.isActive) {
        val invZoom = 1f / cam.zoom.coerceAtLeast(0.05f)
        dx *= invZoom
        dy *= invZoom
        if (abs(cam.rollDegrees) > 0.01f) {
            val rad = Math.toRadians(cam.rollDegrees.toDouble())
            val cosR = cos(rad).toFloat()
            val sinR = sin(rad).toFloat()
            val rx = dx * cosR - dy * sinR
            val ry = dx * sinR + dy * cosR
            dx = rx
            dy = ry
        }
    }

    val clip = project.findClip(clipId) ?: return dx to dy
    val chain = mutableListOf<ClipItem>()
    val visited = mutableSetOf(clip.id)
    var cursorParentId = clip.parentClipId
    while (!cursorParentId.isNullOrBlank() && chain.size < 16) {
        if (!visited.add(cursorParentId)) break
        val parent = project.findClip(cursorParentId) ?: break
        chain.add(parent)
        cursorParentId = parent.parentClipId
    }
    for (i in chain.indices.reversed()) {
        val parent = chain[i]
        val pt = KeyframeEvaluator.evaluateClipTransform(parent, currentTimeMs)
        val nullCfg = parent.nullConfig ?: NullConfig()
        val w = nullCfg.influence.coerceIn(0f, 2f)
        val pRot = if (nullCfg.inheritRotation) pt.rotation * w else 0f
        if (abs(pRot) > 0.01f) {
            val rad = Math.toRadians(-pRot.toDouble())
            val cosR = cos(rad).toFloat()
            val sinR = sin(rad).toFloat()
            val rx = dx * cosR - dy * sinR
            val ry = dx * sinR + dy * cosR
            dx = rx
            dy = ry
        }
        val pScaleX = if (nullCfg.inheritScale) (1f + (pt.scaleX - 1f) * w) else 1f
        val pScaleY = if (nullCfg.inheritScale) (1f + (pt.scaleY - 1f) * w) else 1f
        dx /= if (abs(pScaleX) < 0.01f) 0.01f else pScaleX
        dy /= if (abs(pScaleY) < 0.01f) 0.01f else pScaleY
    }
    return dx to dy
}

private fun resolveComposeBlendMode(clip: ClipItem): BlendMode {
    if (clip.blendMode == ClipBlendMode.NORMAL) {
        return if (clip.type == ClipType.LIGHT && clip.lightConfig?.blendAdd == true) {
            BlendMode.Plus
        } else {
            BlendMode.SrcOver
        }
    }
    return when (clip.blendMode) {
        ClipBlendMode.NORMAL -> BlendMode.SrcOver
        ClipBlendMode.MULTIPLY -> BlendMode.Multiply
        ClipBlendMode.SCREEN -> BlendMode.Screen
        ClipBlendMode.OVERLAY -> BlendMode.Overlay
        ClipBlendMode.SOFT_LIGHT -> BlendMode.Softlight
        ClipBlendMode.ADD -> BlendMode.Plus
        ClipBlendMode.DARKEN -> BlendMode.Darken
        ClipBlendMode.LIGHTEN -> BlendMode.Lighten
    }
}

private fun DrawScope.computeClipBounds(
    clip: ClipItem,
    currentTimeMs: Long,
    sourceTimeMs: Long,
    canvasW: Float,
    canvasH: Float,
    clipBitmaps: Map<Int, ImageBitmap>,
    activePipeline: HardwareRenderPipeline,
    previewScale: PreviewRenderScale,
    textMeasurer: TextMeasurer,
    textLayoutCache: MutableMap<String, TextLayoutResult>,
    useProxies: Boolean = false
): Size {
    return when (clip.type) {
        ClipType.VIDEO_SAMPLE -> {
            val preferredUri = if (useProxies && !clip.proxyUri.isNullOrBlank()) clip.proxyUri else clip.mediaUri
            val ratio = if (!preferredUri.isNullOrBlank()) {
                val vidMeta = com.kidgamer0022.supernova.engine.gpu.SequentialVideoDecoder.getCachedMetadata(preferredUri)
                if (vidMeta != null && vidMeta.displayHeight > 0) {
                    vidMeta.displayWidth.toFloat() / vidMeta.displayHeight.toFloat()
                } else {
                    val gifSeq = com.kidgamer0022.supernova.engine.GifFrameDecoder.getCachedSequence(preferredUri, previewScale.maxEdgePx)
                    if (gifSeq != null && gifSeq.height > 0) {
                        gifSeq.width.toFloat() / gifSeq.height.toFloat()
                    } else null
                }
            } else null
            val resolvedRatio = ratio ?: activePipeline.getFrameImageBitmapForClip(
                clip = clip,
                sourceTimeMs = sourceTimeMs,
                useProxies = useProxies,
                previewScale = previewScale,
                resourceBitmaps = clipBitmaps
            )?.let { bmp -> bmp.width.toFloat() / bmp.height.toFloat().coerceAtLeast(1f) }
            if (resolvedRatio != null) {
                val canvasRatio = canvasW / canvasH.coerceAtLeast(1f)
                val dstW: Float
                val dstH: Float
                if (resolvedRatio > canvasRatio) {
                    dstW = canvasW
                    dstH = canvasW / resolvedRatio
                } else {
                    dstH = canvasH
                    dstW = canvasH * resolvedRatio
                }
                Size(dstW, dstH)
            } else {
                Size(canvasW, canvasH)
            }
        }
        ClipType.SHAPE -> {
            val s = 160.dp.toPx()
            Size(s, s)
        }
        ClipType.STICKER -> {
            val s = 156.dp.toPx()
            Size(s, s)
        }
        ClipType.MODEL_3D -> {
            val s = minOf(canvasW, canvasH) * 0.78f
            Size(s, s)
        }
        ClipType.TEXT -> {
            val tc = clip.textConfig
            if (tc != null && tc.text.isNotBlank()) {
                val relTime = (currentTimeMs - clip.startTimeMs).coerceIn(0L, clip.durationMs)
                val anim = TextStyleRegistry.evaluateAnimatedText(tc, relTime, clip.durationMs)
                val visible = anim.visibleText.ifEmpty { " " }
                val spacing = tc.letterSpacing + anim.letterSpacingDelta
                val cacheKey = "fill|$visible|${tc.fontSizeSp}|${tc.isBold}|${tc.fontChoice.name}|$spacing|${tc.textColor}"
                if (textLayoutCache.size > 96) textLayoutCache.clear()
                val layout = textLayoutCache.getOrPut(cacheKey) {
                    textMeasurer.measure(
                        text = visible,
                        style = TextStyle(
                            fontSize = tc.fontSizeSp.sp,
                            fontWeight = if (tc.isBold) FontWeight.Bold else FontWeight.Normal,
                            fontFamily = TextStyleRegistry.composeFontFamily(tc.fontChoice),
                            letterSpacing = spacing.sp,
                            color = Color(tc.textColor)
                        )
                    )
                }
                Size(
                    width = (layout.size.width * anim.scaleMultiplier + 56.dp.toPx()).coerceAtLeast(120.dp.toPx()),
                    height = (layout.size.height * anim.scaleMultiplier + 40.dp.toPx()).coerceAtLeast(64.dp.toPx())
                )
            } else {
                Size(canvasW * 0.7f, canvasH * 0.25f)
            }
        }
        ClipType.NULL_OBJECT -> {
            val s = 84.dp.toPx()
            Size(s, s)
        }
        ClipType.LIGHT -> Size(canvasW, canvasH)
        else -> Size(canvasW, canvasH)
    }
}

private fun DrawScope.drawModulatedClipLayerContent(
    context: android.content.Context,
    clip: ClipItem,
    currentTimeMs: Long,
    sourceTimeMs: Long,
    canvasW: Float,
    canvasH: Float,
    clipBoundW: Float,
    clipBoundH: Float,
    clipBitmaps: Map<Int, ImageBitmap>,
    activePipeline: HardwareRenderPipeline,
    previewScale: PreviewRenderScale,
    clipColorFilter: ColorFilter,
    modulation: EffectClipModulation,
    transform: TransformState,
    textMeasurer: TextMeasurer,
    textLayoutCache: MutableMap<String, TextLayoutResult>,
    useProxies: Boolean = false
) {
    val baseOpacity = transform.opacity.coerceIn(0f, 1f)
    if (baseOpacity <= 0.005f) return

    // For non-bitmap clips (SHAPE, STICKER, TEXT), apply the effect ColorMatrix via layer Paint
    val needsVectorColorLayer = modulation.combinedColorMatrix != null &&
        clip.type != ClipType.VIDEO_SAMPLE &&
        clip.type != ClipType.COLOR_BG &&
        clip.type != ClipType.MODEL_3D
    val vectorColorPaint = if (needsVectorColorLayer) {
        Paint().apply {
            colorFilter = ColorFilter.colorMatrix(ColorMatrix(modulation.combinedColorMatrix!!))
        }
    } else null
    val layerSpanMult = if (modulation.copyBackground != null) 3.5f else 1f
    if (vectorColorPaint != null) {
        drawContext.canvas.saveLayer(
            Rect(-clipBoundW * layerSpanMult, -clipBoundH * layerSpanMult, clipBoundW * layerSpanMult, clipBoundH * layerSpanMult),
            vectorColorPaint
        )
    }

    try {
        val d3d = modulation.depth3d
        fun DrawScope.drawSliceRaw(
            subAlpha: Float,
            overrideFilter: ColorFilter = clipColorFilter,
            overrideMatrix: FloatArray? = null,
            blurRadiusOverridePx: Float = 0f,
            applyEdgePass: Boolean = true
        ) {
            val needsSliceVectorLayer = overrideMatrix != null &&
                clip.type != ClipType.VIDEO_SAMPLE &&
                clip.type != ClipType.COLOR_BG &&
                clip.type != ClipType.MODEL_3D
            if (needsSliceVectorLayer && overrideMatrix != null) {
                val layerPaint = Paint().apply {
                    colorFilter = ColorFilter.colorMatrix(ColorMatrix(overrideMatrix))
                }
                drawContext.canvas.saveLayer(
                    Rect(-clipBoundW * layerSpanMult, -clipBoundH * layerSpanMult, clipBoundW * layerSpanMult, clipBoundH * layerSpanMult),
                    layerPaint
                )
                try {
                    drawClipLayerContent(
                        context = context,
                        clip = clip,
                        currentTimeMs = currentTimeMs,
                        sourceTimeMs = sourceTimeMs,
                        canvasW = canvasW,
                        canvasH = canvasH,
                        clipBitmaps = clipBitmaps,
                        activePipeline = activePipeline,
                        previewScale = previewScale,
                        clipColorFilter = overrideFilter,
                        transform = transform.copy(opacity = subAlpha),
                        textMeasurer = textMeasurer,
                        textLayoutCache = textLayoutCache,
                        useProxies = useProxies,
                        modulation = modulation,
                        blurRadiusOverridePx = blurRadiusOverridePx,
                        applyEdgePass = applyEdgePass
                    )
                } finally {
                    drawContext.canvas.restore()
                }
            } else {
                drawClipLayerContent(
                    context = context,
                    clip = clip,
                    currentTimeMs = currentTimeMs,
                    sourceTimeMs = sourceTimeMs,
                    canvasW = canvasW,
                    canvasH = canvasH,
                    clipBitmaps = clipBitmaps,
                    activePipeline = activePipeline,
                    previewScale = previewScale,
                    clipColorFilter = overrideFilter,
                    transform = transform.copy(opacity = subAlpha),
                    textMeasurer = textMeasurer,
                    textLayoutCache = textLayoutCache,
                    useProxies = useProxies,
                    modulation = modulation,
                    blurRadiusOverridePx = blurRadiusOverridePx,
                    applyEdgePass = applyEdgePass
                )
            }
        }

        fun DrawScope.drawWithDepthIfActive(
            subAlpha: Float,
            overrideFilter: ColorFilter = clipColorFilter,
            overrideMatrix: FloatArray? = null,
            blurRadiusOverridePx: Float = 0f,
            applyEdgePass: Boolean = true
        ) {
            if (d3d == null) {
                drawSliceRaw(subAlpha, overrideFilter, overrideMatrix, blurRadiusOverridePx, applyEdgePass)
                return
            }

            val cam3d = android.graphics.Camera()
            val mat3d = android.graphics.Matrix()
            val camDistInches = -(max(clipBoundW, clipBoundH).coerceAtLeast(120f) / 72f) *
                (2.6f - d3d.perspective * 1.85f).coerceIn(0.65f, 3.0f)
            val depthPx = min(clipBoundW, clipBoundH) * 0.16f * d3d.extrusion
            val sliceCount = d3d.slices.coerceIn(3, 28)

            val sideR = ((d3d.sideColorHex shr 16) and 0xFF) / 255f
            val sideG = ((d3d.sideColorHex shr 8) and 0xFF) / 255f
            val sideB = (d3d.sideColorHex and 0xFF) / 255f

            val rimR = ((d3d.primaryColorHex shr 16) and 0xFF) / 255f
            val rimG = ((d3d.primaryColorHex shr 8) and 0xFF) / 255f
            val rimB = (d3d.primaryColorHex and 0xFF) / 255f

            val baseCm = overrideMatrix ?: modulation.combinedColorMatrix

            fun concat3dAtZ(zPx: Float, extraTx: Float = 0f, extraTy: Float = 0f) {
                cam3d.save()
                cam3d.setLocation(0f, 0f, camDistInches)
                cam3d.rotateX(d3d.tiltXDeg)
                cam3d.rotateY(d3d.tiltYDeg)
                cam3d.translate(extraTx, -extraTy, zPx)
                cam3d.getMatrix(mat3d)
                cam3d.restore()
                drawContext.canvas.nativeCanvas.concat(mat3d)
            }

            // 1. Cast Drop Shadow behind extruded 3D object
            if (d3d.shadowStrength > 0.02f) {
                val shadowMat = floatArrayOf(
                    0f, 0f, 0f, 0f, 0f,
                    0f, 0f, 0f, 0f, 0f,
                    0f, 0f, 0f, 0f, 0f,
                    0f, 0f, 0f, 1f, 0f
                )
                val shadowFilter = ColorFilter.colorMatrix(ColorMatrix(shadowMat))
                val shAlpha = (subAlpha * d3d.shadowStrength * 0.42f).coerceIn(0f, 0.72f)
                drawContext.canvas.nativeCanvas.save()
                concat3dAtZ(depthPx + 18f, extraTx = d3d.tiltYDeg * 0.35f, extraTy = 12f)
                drawSliceRaw(shAlpha, shadowFilter, shadowMat)
                drawContext.canvas.nativeCanvas.restore()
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
                val sliceCm = EffectCompositor.combineColorMatrices(baseCm, sideCm) ?: sideCm
                val sliceFilter = ColorFilter.colorMatrix(ColorMatrix(sliceCm))
                val sliceAlpha = (subAlpha * (0.88f - 0.25f * frac)).coerceIn(0.15f, 1f)
                drawContext.canvas.nativeCanvas.save()
                concat3dAtZ(zPx)
                drawSliceRaw(sliceAlpha, sliceFilter, sliceCm)
                drawContext.canvas.nativeCanvas.restore()
            }

            // 3. Rim Edge Specular Glow just behind front face
            if (d3d.rimLight > 0.04f) {
                val rimMat = floatArrayOf(
                    0.35f, 0f, 0f, 0f, rimR * 210f * d3d.rimLight,
                    0f, 0.35f, 0f, 0f, rimG * 210f * d3d.rimLight,
                    0f, 0f, 0.35f, 0f, rimB * 210f * d3d.rimLight,
                    0f, 0f, 0f, 1f, 0f
                )
                val rimFilter = ColorFilter.colorMatrix(ColorMatrix(rimMat))
                val rimAlpha = (subAlpha * d3d.rimLight * 0.65f).coerceIn(0f, 0.85f)
                drawContext.canvas.nativeCanvas.save()
                concat3dAtZ(1.5f)
                scale(scaleX = 1.018f, scaleY = 1.018f, pivot = Offset.Zero) {
                    drawSliceRaw(rimAlpha, rimFilter, rimMat)
                }
                drawContext.canvas.nativeCanvas.restore()
            }

            // 4. Front Hero Face
            drawContext.canvas.nativeCanvas.save()
            concat3dAtZ(0f)
            drawSliceRaw(subAlpha, overrideFilter, overrideMatrix)
            if (d3d.wireBevel) {
                drawRect(
                    color = Color(d3d.primaryColorHex).copy(alpha = (subAlpha * 0.84f).coerceIn(0f, 1f)),
                    topLeft = Offset(-clipBoundW / 2f, -clipBoundH / 2f),
                    size = Size(clipBoundW, clipBoundH),
                    style = Stroke(width = 2.2.dp.toPx())
                )
            }
            drawContext.canvas.nativeCanvas.restore()
        }

        val isBitmapMedia = clip.type == ClipType.VIDEO_SAMPLE
        val hasBlur = modulation.blurPassRadiusPx > 0.6f
        val hasBloom = modulation.bloomIntensity > 0.01f
        val motionPasses = if (modulation.motionBlurPasses.isNotEmpty()) {
            modulation.motionBlurPasses
        } else if (modulation.motionBlurDistancePx > 0.6f) {
            listOf(MotionBlurPassSpec(modulation.motionBlurAngleRad, modulation.motionBlurDistancePx))
        } else {
            emptyList()
        }
        val hasMotion = motionPasses.isNotEmpty()
        val hasRadial = modulation.radialBlurZoomStrength > 0.005f
        val hasRgbSplit = modulation.rgbSplitPx > 0.5f

        val useBitmapPyramidBlur = hasBlur && isBitmapMedia && modulation.blurKernelMode != null
        val coreBlurRadiusPx = if (useBitmapPyramidBlur) modulation.blurPassRadiusPx else 0f
        val coreAlpha = when {
            useBitmapPyramidBlur -> baseOpacity
            hasBlur -> (baseOpacity * 0.28f).coerceIn(0.08f, 0.65f)
            hasMotion || hasRadial -> (baseOpacity * 0.56f).coerceIn(0.18f, 0.85f)
            hasRgbSplit && modulation.rgbSplitPx > 3.5f -> (baseOpacity * 0.72f).coerceIn(0.32f, 0.92f)
            else -> baseOpacity
        }

        // 0. Copy Background synchronized mirror echoes rendered behind the object
        modulation.copyBackground?.let { copyBg ->
            for (inst in copyBg.instances.asReversed()) {
                val mirrorAlpha = (baseOpacity * inst.alphaMultiplier).coerceIn(0.02f, 0.98f)
                val mirrorCm = EffectCompositor.createCopyBgTintMatrix(
                    baseCm = modulation.combinedColorMatrix,
                    primaryHex = copyBg.primaryColorHex,
                    secondaryHex = copyBg.secondaryColorHex,
                    tintMix = copyBg.tintMix,
                    mirrorIndex = inst.mirrorIndex
                )
                val mirrorFilter = if (mirrorCm != null) {
                    ColorFilter.colorMatrix(ColorMatrix(mirrorCm))
                } else {
                    clipColorFilter
                }
                translate(left = inst.offsetX, top = inst.offsetY) {
                    rotate(degrees = inst.rotationDeg, pivot = Offset.Zero) {
                        scale(scaleX = inst.scaleX, scaleY = inst.scaleY, pivot = Offset.Zero) {
                            drawWithDepthIfActive(mirrorAlpha, mirrorFilter, mirrorCm, coreBlurRadiusPx)
                        }
                    }
                }
            }
        }

        // 1. Core clip pass (with real Mirror Split / Kaleidoscope pixel reflections when active)
        val mirror = modulation.mirrorSpec
        if (mirror != null && mirror.intensity > 0.01f) {
            val halfW = clipBoundW / 2f
            val halfH = clipBoundH / 2f
            val seamColor = Color(mirror.seamColorHex).copy(alpha = (0.55f * mirror.seamGlow).coerceIn(0f, 0.72f))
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
                    clipPath(wedgePath) {
                        rotate(degrees = mirror.rotationDeg * 0.35f + i * wedgeDeg, pivot = Offset.Zero) {
                            scale(
                                scaleX = if (i % 2 == 0) 1f else -1f,
                                scaleY = if (mirror.vertical && (i / 2) % 2 == 1) -1f else 1f,
                                pivot = Offset.Zero
                            ) {
                                drawWithDepthIfActive(coreAlpha, clipColorFilter, blurRadiusOverridePx = coreBlurRadiusPx)
                            }
                        }
                    }
                    if (mirror.seamGlow > 0.04f) {
                        drawLine(
                            color = seamColor,
                            start = Offset.Zero,
                            end = Offset((cos(a0) * rad).toFloat(), (sin(a0) * rad).toFloat()),
                            strokeWidth = 1.2.dp.toPx(),
                            blendMode = BlendMode.Screen
                        )
                    }
                }
            } else if (mirror.quadSplit) {
                clipRect(-halfW, -halfH, 0f, 0f) {
                    drawWithDepthIfActive(coreAlpha, clipColorFilter, blurRadiusOverridePx = coreBlurRadiusPx)
                }
                clipRect(0f, -halfH, halfW, 0f) {
                    scale(scaleX = -1f, scaleY = 1f, pivot = Offset.Zero) {
                        drawWithDepthIfActive(coreAlpha, clipColorFilter, blurRadiusOverridePx = coreBlurRadiusPx)
                    }
                }
                clipRect(-halfW, 0f, 0f, halfH) {
                    scale(scaleX = 1f, scaleY = -1f, pivot = Offset.Zero) {
                        drawWithDepthIfActive(coreAlpha, clipColorFilter, blurRadiusOverridePx = coreBlurRadiusPx)
                    }
                }
                clipRect(0f, 0f, halfW, halfH) {
                    scale(scaleX = -1f, scaleY = -1f, pivot = Offset.Zero) {
                        drawWithDepthIfActive(coreAlpha, clipColorFilter, blurRadiusOverridePx = coreBlurRadiusPx)
                    }
                }
                if (mirror.seamGlow > 0.04f) {
                    drawLine(seamColor, Offset(0f, -halfH), Offset(0f, halfH), strokeWidth = 1.2.dp.toPx(), blendMode = BlendMode.Screen)
                    drawLine(seamColor, Offset(-halfW, 0f), Offset(halfW, 0f), strokeWidth = 1.2.dp.toPx(), blendMode = BlendMode.Screen)
                }
            } else if (mirror.vertical) {
                clipRect(-halfW, -halfH, halfW, 0f) {
                    drawWithDepthIfActive(coreAlpha, clipColorFilter, blurRadiusOverridePx = coreBlurRadiusPx)
                }
                clipRect(-halfW, 0f, halfW, halfH) {
                    scale(scaleX = 1f, scaleY = -1f, pivot = Offset.Zero) {
                        drawWithDepthIfActive(coreAlpha, clipColorFilter, blurRadiusOverridePx = coreBlurRadiusPx)
                    }
                }
                if (mirror.seamGlow > 0.04f) {
                    drawLine(seamColor, Offset(-halfW, 0f), Offset(halfW, 0f), strokeWidth = 1.4.dp.toPx(), blendMode = BlendMode.Screen)
                }
            } else {
                clipRect(-halfW, -halfH, 0f, halfH) {
                    drawWithDepthIfActive(coreAlpha, clipColorFilter, blurRadiusOverridePx = coreBlurRadiusPx)
                }
                clipRect(0f, -halfH, halfW, halfH) {
                    scale(scaleX = -1f, scaleY = 1f, pivot = Offset.Zero) {
                        drawWithDepthIfActive(coreAlpha, clipColorFilter, blurRadiusOverridePx = coreBlurRadiusPx)
                    }
                }
                if (mirror.seamGlow > 0.04f) {
                    drawLine(seamColor, Offset(0f, -halfH), Offset(0f, halfH), strokeWidth = 1.4.dp.toPx(), blendMode = BlendMode.Screen)
                }
            }
        } else {
            drawWithDepthIfActive(coreAlpha, clipColorFilter, blurRadiusOverridePx = coreBlurRadiusPx)
        }

        // 2. Gaussian / Frosted Glass / Tilt-Shift Blur (creamy Pyramid Blur on bitmaps, 20-tap bokeh on vectors)
        if (hasBlur) {
            if (!useBitmapPyramidBlur) {
                val rOuter = modulation.blurPassRadiusPx
                val rMid = rOuter * 0.62f
                val rInner = rOuter * 0.30f
                val tapAlphaInner = (baseOpacity * 0.13f).coerceIn(0.025f, 0.22f)
                val tapAlphaMid = (baseOpacity * 0.085f).coerceIn(0.02f, 0.15f)
                val tapAlphaOuter = (baseOpacity * 0.055f).coerceIn(0.015f, 0.11f)
                for (k in 0 until 4) {
                    val ang = k * (PI / 2.0) + 0.39
                    translate(left = (cos(ang) * rInner).toFloat(), top = (sin(ang) * rInner).toFloat()) {
                        drawWithDepthIfActive(tapAlphaInner, clipColorFilter)
                    }
                }
                for (k in 0 until 8) {
                    val ang = k * (PI / 4.0) + 0.20
                    translate(left = (cos(ang) * rMid).toFloat(), top = (sin(ang) * rMid).toFloat()) {
                        drawWithDepthIfActive(tapAlphaMid, clipColorFilter)
                    }
                }
                for (k in 0 until 8) {
                    val ang = k * (PI / 4.0)
                    translate(left = (cos(ang) * rOuter).toFloat(), top = (sin(ang) * rOuter).toFloat()) {
                        drawWithDepthIfActive(tapAlphaOuter, clipColorFilter)
                    }
                }
            }

            // Crisp miniature focal band for Tilt-Shift with feathered transition shoulders
            if (modulation.blurKernelMode == EffectKernel.TILT_SHIFT) {
                val centerFrac = modulation.tiltShiftCenterFrac.coerceIn(0.18f, 0.82f)
                val halfBand = modulation.tiltShiftHalfBandFrac.coerceIn(0.07f, 0.32f)
                val feather = (halfBand * 0.42f).coerceIn(0.03f, 0.10f)
                val softTop = (-clipBoundH / 2f + (centerFrac - halfBand - feather).coerceIn(0f, 1f) * clipBoundH)
                val sharpTop = (-clipBoundH / 2f + (centerFrac - halfBand).coerceIn(0f, 1f) * clipBoundH)
                val sharpBot = (-clipBoundH / 2f + (centerFrac + halfBand).coerceIn(0f, 1f) * clipBoundH)
                val softBot = (-clipBoundH / 2f + (centerFrac + halfBand + feather).coerceIn(0f, 1f) * clipBoundH)
                val shoulderBlur = if (useBitmapPyramidBlur) modulation.blurPassRadiusPx * 0.42f else 0f
                val shoulderAlpha = if (useBitmapPyramidBlur) baseOpacity else (baseOpacity * 0.52f).coerceIn(0.15f, 0.72f)
                if (sharpTop > softTop + 1f) {
                    clipRect(-clipBoundW / 2f, softTop, clipBoundW / 2f, sharpTop) {
                        drawWithDepthIfActive(shoulderAlpha, clipColorFilter, blurRadiusOverridePx = shoulderBlur)
                    }
                }
                if (sharpBot > sharpTop + 1f) {
                    clipRect(-clipBoundW / 2f, sharpTop, clipBoundW / 2f, sharpBot) {
                        drawWithDepthIfActive(baseOpacity, clipColorFilter, blurRadiusOverridePx = 0f)
                    }
                }
                if (softBot > sharpBot + 1f) {
                    clipRect(-clipBoundW / 2f, sharpBot, clipBoundW / 2f, softBot) {
                        drawWithDepthIfActive(shoulderAlpha, clipColorFilter, blurRadiusOverridePx = shoulderBlur)
                    }
                }
            } else if (modulation.blurKernelMode == EffectKernel.FROSTED_GLASS && modulation.frostedGlassSheen > 0.01f) {
                val sheenAlpha = modulation.frostedGlassSheen.coerceIn(0f, 0.36f)
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.White.copy(alpha = sheenAlpha * 0.9f),
                            Color.White.copy(alpha = sheenAlpha * 0.25f),
                            Color(0xFFD8F3FF).copy(alpha = sheenAlpha * 0.65f)
                        ),
                        start = Offset(-clipBoundW / 2f, -clipBoundH / 2f),
                        end = Offset(clipBoundW / 2f, clipBoundH / 2f)
                    ),
                    topLeft = Offset(-clipBoundW / 2f, -clipBoundH / 2f),
                    size = Size(clipBoundW, clipBoundH),
                    blendMode = BlendMode.Screen
                )
            }
        }

        // 3. Color-Tinted Cinema Bloom / Glow / Halation (creamy Pyramid Bloom on bitmaps, 14-tap on vectors)
        if (hasBloom) {
            val bloomCm = EffectCompositor.createTintedBloomMatrix(
                baseCm = modulation.combinedColorMatrix,
                tintHex = modulation.bloomColorHex,
                tintMix = modulation.bloomTintMix
            )
            val bloomFilter = if (bloomCm != null) ColorFilter.colorMatrix(ColorMatrix(bloomCm)) else clipColorFilter
            val srcBmp = if (isBitmapMedia && d3d == null) {
                activePipeline.getFrameImageBitmapForClip(
                    clip = clip,
                    sourceTimeMs = sourceTimeMs,
                    useProxies = useProxies,
                    previewScale = previewScale,
                    resourceBitmaps = clipBitmaps
                )
            } else null
            if (srcBmp != null) {
                val androidBmp = srcBmp.asAndroidBitmap()
                val bmpRatio = androidBmp.width.toFloat() / androidBmp.height.toFloat().coerceAtLeast(1f)
                val canvasRatio = canvasW / canvasH.coerceAtLeast(1f)
                val dstW: Float
                val dstH: Float
                if (bmpRatio > canvasRatio) {
                    dstW = canvasW; dstH = canvasW / bmpRatio
                } else {
                    dstH = canvasH; dstW = canvasH * bmpRatio
                }
                val dstRect = android.graphics.RectF(-dstW / 2f, -dstH / 2f, dstW / 2f, dstH / 2f)
                val androidBloomCf = bloomFilter.asAndroidColorFilter()
                val rBase = modulation.bloomRadiusPx.coerceAtLeast(3f)
                PixelEffectEngine.drawPyramidBlurPass(
                    canvas = drawContext.canvas.nativeCanvas,
                    bitmap = androidBmp,
                    destRect = dstRect,
                    radiusPx = rBase * 1.15f,
                    alpha = (baseOpacity * modulation.bloomIntensity * 0.58f).coerceIn(0.04f, 0.72f),
                    colorFilter = androidBloomCf,
                    blendModeScreen = true,
                    meshSpec = modulation.meshWarp
                )
                PixelEffectEngine.drawPyramidBlurPass(
                    canvas = drawContext.canvas.nativeCanvas,
                    bitmap = androidBmp,
                    destRect = dstRect,
                    radiusPx = rBase * 2.5f,
                    alpha = (baseOpacity * modulation.bloomIntensity * 0.38f).coerceIn(0.03f, 0.52f),
                    colorFilter = androidBloomCf,
                    blendModeScreen = true,
                    meshSpec = modulation.meshWarp
                )
            } else {
                val bloomPaint = Paint().apply {
                    blendMode = BlendMode.Screen
                }
                drawContext.canvas.saveLayer(
                    Rect(-clipBoundW * 1.45f, -clipBoundH * 1.45f, clipBoundW * 1.45f, clipBoundH * 1.45f),
                    bloomPaint
                )
                try {
                    val rInner = modulation.bloomRadiusPx.coerceAtLeast(3f)
                    val rOuter = rInner * 1.85f
                    val tapInner = (baseOpacity * modulation.bloomIntensity * 0.145f).coerceIn(0.025f, 0.24f)
                    val tapOuter = (baseOpacity * modulation.bloomIntensity * 0.085f).coerceIn(0.015f, 0.16f)
                    for (k in 0 until 6) {
                        val ang = k * (PI / 3.0)
                        translate(
                            left = (cos(ang) * rInner).toFloat(),
                            top = (sin(ang) * rInner).toFloat()
                        ) {
                            drawWithDepthIfActive(tapInner, bloomFilter, bloomCm, applyEdgePass = false)
                        }
                    }
                    for (k in 0 until 8) {
                        val ang = k * (PI / 4.0) + (PI / 8.0)
                        translate(
                            left = (cos(ang) * rOuter).toFloat(),
                            top = (sin(ang) * rOuter).toFloat()
                        ) {
                            drawWithDepthIfActive(tapOuter, bloomFilter, bloomCm, applyEdgePass = false)
                        }
                    }
                } finally {
                    drawContext.canvas.restore()
                }
            }
        }

        // 4. 8-Tap Velocity-Weighted Shutter Motion Blur (stacked passes with bell-curve falloff)
        if (hasMotion) {
            val weights = floatArrayOf(-1.0f, -0.72f, -0.45f, -0.20f, 0.20f, 0.45f, 0.72f, 1.0f)
            val alphas = floatArrayOf(0.075f, 0.105f, 0.14f, 0.175f, 0.175f, 0.14f, 0.105f, 0.075f)
            val passCountFactor = if (motionPasses.size > 1) 1f + (motionPasses.size - 1) * 0.45f else 1f
            for (pass in motionPasses) {
                val dirX = cos(pass.angleRad)
                val dirY = sin(pass.angleRad)
                for (idx in weights.indices) {
                    val ghostAlpha = (baseOpacity * (alphas[idx] / passCountFactor)).coerceIn(0.02f, 0.30f)
                    translate(
                        left = dirX * pass.distancePx * weights[idx],
                        top = dirY * pass.distancePx * weights[idx]
                    ) {
                        drawWithDepthIfActive(ghostAlpha, clipColorFilter)
                    }
                }
            }
        }

        // 5. 6-Step Progressive Radial Zoom Blur passes
        if (hasRadial) {
            val strength = modulation.radialBlurZoomStrength
            for (step in 1..6) {
                val t = step / 6f
                val s = 1f + t * strength * 2.8f
                val alphaStep = (baseOpacity * 0.20f * (1f - t * 0.65f)).coerceIn(0.02f, 0.24f)
                scale(scaleX = s, scaleY = s, pivot = Offset.Zero) {
                    drawWithDepthIfActive(alphaStep, clipColorFilter)
                }
            }
        }

        // 6. True 3-Channel Spectral Chromatic Aberration / Color-Matched RGB Dispersion Passes
        if (hasRgbSplit) {
            val dx = cos(modulation.rgbSplitAngleRad) * modulation.rgbSplitPx
            val dy = sin(modulation.rgbSplitAngleRad) * modulation.rgbSplitPx * 0.45f
            val screenPaint = Paint().apply { blendMode = BlendMode.Screen }
            drawContext.canvas.saveLayer(
                Rect(-clipBoundW * 1.25f, -clipBoundH * 1.25f, clipBoundW * 1.25f, clipBoundH * 1.25f),
                screenPaint
            )
            try {
                if (modulation.rgbSplitTriChannel) {
                    val channelAlpha = (baseOpacity * 0.42f).coerceIn(0.10f, 0.56f)
                    val redMat = EffectCompositor.createChannelIsolationMatrix(1f, 0.06f, 0.06f)
                    val greenMat = EffectCompositor.createChannelIsolationMatrix(0.06f, 1f, 0.14f)
                    val blueMat = EffectCompositor.createChannelIsolationMatrix(0.10f, 0.28f, 1f)
                    val redFilter = ColorFilter.colorMatrix(ColorMatrix(redMat))
                    val greenFilter = ColorFilter.colorMatrix(ColorMatrix(greenMat))
                    val blueFilter = ColorFilter.colorMatrix(ColorMatrix(blueMat))
                    translate(left = -dx, top = -dy) {
                        drawWithDepthIfActive(channelAlpha, redFilter, redMat)
                    }
                    translate(left = dx * 0.15f, top = -dy * 0.35f) {
                        drawWithDepthIfActive(channelAlpha * 0.72f, greenFilter, greenMat)
                    }
                    translate(left = dx, top = dy) {
                        drawWithDepthIfActive(channelAlpha, blueFilter, blueMat)
                    }
                } else {
                    val channelAlpha = (baseOpacity * 0.48f).coerceIn(0.12f, 0.65f)
                    val redMat = EffectCompositor.createChannelIsolationMatrix(1f, 0.08f, 0.08f)
                    val cyanMat = EffectCompositor.createChannelIsolationMatrix(0.08f, 0.88f, 1f)
                    val redFilter = ColorFilter.colorMatrix(ColorMatrix(redMat))
                    val cyanFilter = ColorFilter.colorMatrix(ColorMatrix(cyanMat))
                    translate(left = -dx, top = -dy) {
                        drawWithDepthIfActive(channelAlpha, redFilter, redMat)
                    }
                    translate(left = dx, top = dy) {
                        drawWithDepthIfActive(channelAlpha, cyanFilter, cyanMat)
                    }
                }
            } finally {
                drawContext.canvas.restore()
            }
        }

        // 7. Horizontal Glitch & VHS Tear Bands (physically shifting slices with subtle RGB fringe)
        if (modulation.glitchSlices.isNotEmpty()) {
            val fringeMat = EffectCompositor.createChannelIsolationMatrix(1f, 0.18f, 0.48f)
            val fringeFilter = ColorFilter.colorMatrix(ColorMatrix(fringeMat))
            for (slice in modulation.glitchSlices) {
                val topY = -clipBoundH / 2f + slice.topFraction * clipBoundH
                val botY = -clipBoundH / 2f + slice.bottomFraction * clipBoundH
                if (botY > topY + 1f) {
                    clipRect(-clipBoundW / 2f, topY, clipBoundW / 2f, botY) {
                        translate(left = slice.shiftPx * 1.18f, top = 0f) {
                            drawWithDepthIfActive((baseOpacity * 0.35f).coerceIn(0.08f, 0.45f), fringeFilter, fringeMat)
                        }
                        translate(left = slice.shiftPx, top = 0f) {
                            drawWithDepthIfActive(baseOpacity, clipColorFilter)
                        }
                    }
                }
            }
        }
    } finally {
        if (vectorColorPaint != null) {
            drawContext.canvas.restore()
        }
    }
}

private fun DrawScope.drawClipLayerContent(
    context: android.content.Context,
    clip: ClipItem,
    currentTimeMs: Long,
    sourceTimeMs: Long,
    canvasW: Float,
    canvasH: Float,
    clipBitmaps: Map<Int, ImageBitmap>,
    activePipeline: HardwareRenderPipeline,
    previewScale: PreviewRenderScale,
    clipColorFilter: ColorFilter,
    transform: TransformState,
    textMeasurer: TextMeasurer,
    textLayoutCache: MutableMap<String, TextLayoutResult>,
    useProxies: Boolean = false,
    modulation: EffectClipModulation? = null,
    blurRadiusOverridePx: Float = 0f,
    applyEdgePass: Boolean = true
) {
    when (clip.type) {
        ClipType.VIDEO_SAMPLE -> {
            val bmp = activePipeline.getFrameImageBitmapForClip(
                clip = clip,
                sourceTimeMs = sourceTimeMs,
                useProxies = useProxies,
                previewScale = previewScale,
                resourceBitmaps = clipBitmaps
            )
            if (bmp != null) {
                val bmpRatio = bmp.width.toFloat() / bmp.height.toFloat().coerceAtLeast(1f)
                val canvasRatio = canvasW / canvasH.coerceAtLeast(1f)
                val dstW: Float
                val dstH: Float
                if (bmpRatio > canvasRatio) {
                    dstW = canvasW
                    dstH = canvasW / bmpRatio
                } else {
                    dstH = canvasH
                    dstW = canvasH * bmpRatio
                }
                val dstTopLeft = Offset(-dstW / 2f, -dstH / 2f)

                val mod = modulation
                val needsPixelEngine = mod != null && (
                    mod.pixelateBlockPx >= 2.5f ||
                        mod.meshWarp?.isActive == true ||
                        blurRadiusOverridePx >= 1.5f ||
                        (applyEdgePass && mod.edgeGlow != null)
                    )
                if (needsPixelEngine) {
                    val androidBmp = bmp.asAndroidBitmap()
                    val dstRect = android.graphics.RectF(-dstW / 2f, -dstH / 2f, dstW / 2f, dstH / 2f)
                    val nativeC = drawContext.canvas.nativeCanvas
                    val androidCf = clipColorFilter.asAndroidColorFilter()
                    PixelEffectEngine.drawProcessedBitmap(
                        canvas = nativeC,
                        bitmap = androidBmp,
                        destRect = dstRect,
                        alpha = transform.opacity,
                        colorFilter = androidCf,
                        modulation = mod!!,
                        blurRadiusOverridePx = blurRadiusOverridePx
                    )
                    if (applyEdgePass && mod.edgeGlow != null) {
                        PixelEffectEngine.drawEdgeDetectPass(
                            canvas = nativeC,
                            bitmap = androidBmp,
                            destRect = dstRect,
                            edgeSpec = mod.edgeGlow,
                            baseAlpha = transform.opacity,
                            meshSpec = mod.meshWarp
                        )
                    }
                } else {
                    drawImage(
                        image = bmp,
                        dstOffset = androidx.compose.ui.unit.IntOffset(dstTopLeft.x.toInt(), dstTopLeft.y.toInt()),
                        dstSize = androidx.compose.ui.unit.IntSize(dstW.toInt().coerceAtLeast(1), dstH.toInt().coerceAtLeast(1)),
                        colorFilter = clipColorFilter,
                        alpha = transform.opacity
                    )
                }
            } else if (clip.mediaUri == null && clip.assetResId == null) {
                drawRoundRect(
                    color = Color(clip.colorHex),
                    topLeft = Offset(-canvasW / 2f, -canvasH / 2f),
                    size = Size(canvasW, canvasH),
                    colorFilter = clipColorFilter,
                    alpha = transform.opacity
                )
            }
        }
        ClipType.COLOR_BG -> {
            drawRoundRect(
                color = Color(clip.colorHex),
                topLeft = Offset(-canvasW / 2f, -canvasH / 2f),
                size = Size(canvasW, canvasH),
                colorFilter = clipColorFilter,
                alpha = transform.opacity
            )
        }
        ClipType.SHAPE -> {
            val shape = clip.shapeConfig
            if (shape != null) {
                val shapeSize = 140.dp.toPx()
                drawVectorShapeGeometry(
                    type = shape.type,
                    shapeSize = shapeSize,
                    fillColor = Color(shape.fillColor),
                    strokeColor = Color(shape.strokeColor),
                    strokeWidth = shape.strokeWidth,
                    cornerRadius = shape.cornerRadius,
                    alpha = transform.opacity
                )
            }
        }
        ClipType.STICKER -> {
            val st = clip.stickerConfig ?: StickerConfig()
            StickerRenderer.run {
                drawStickerGraphic(
                    config = st,
                    sizePx = 128.dp.toPx(),
                    alpha = transform.opacity,
                    center = Offset.Zero
                )
            }
        }
        ClipType.MODEL_3D -> {
            val evaluated3D = KeyframeEvaluator.evaluateModel3D(clip, currentTimeMs)
            if (evaluated3D != null) {
                val mesh = Mesh3DParser.getOrBuildMesh(context, evaluated3D, evaluated3D.extrusionDepth)
                val planeBmp = (evaluated3D.imageUri ?: clip.mediaUri)?.let {
                    activePipeline.getCachedTextureImageBitmap(it, previewScale)
                }
                drawModel3D(
                    mesh = mesh,
                    config = evaluated3D,
                    viewportSize = minOf(canvasW, canvasH) * 0.72f,
                    alpha = transform.opacity,
                    planeImageBitmap = planeBmp,
                    colorFilter = clipColorFilter
                )
            }
        }
        ClipType.TEXT -> {
            val textConfig = clip.textConfig
            if (textConfig != null) {
                val relTime = (currentTimeMs - clip.startTimeMs).coerceIn(0L, clip.durationMs)
                val anim = TextStyleRegistry.evaluateAnimatedText(textConfig, relTime, clip.durationMs)
                val finalAlpha = (transform.opacity * anim.alphaMultiplier).coerceIn(0f, 1f)
                val fontFamily = TextStyleRegistry.composeFontFamily(textConfig.fontChoice)
                val spacingFloat = textConfig.letterSpacing + anim.letterSpacingDelta
                val spacing = spacingFloat.sp
                val weight = if (textConfig.isBold) FontWeight.Bold else FontWeight.Normal

                if (textLayoutCache.size > 96) textLayoutCache.clear()
                val visible = anim.visibleText
                val baseKey = "$visible|${textConfig.fontSizeSp}|${textConfig.isBold}|${textConfig.fontChoice.name}|$spacingFloat"
                val textLayout = textLayoutCache.getOrPut("fill|$baseKey|${textConfig.textColor}") {
                    textMeasurer.measure(
                        text = visible,
                        style = TextStyle(
                            fontSize = textConfig.fontSizeSp.sp,
                            fontWeight = weight,
                            fontFamily = fontFamily,
                            letterSpacing = spacing,
                            color = Color(textConfig.textColor)
                        )
                    )
                }

                val textOffset = Offset(-textLayout.size.width / 2f, -textLayout.size.height / 2f)
                translate(left = anim.offsetX + anim.glitchXShift, top = anim.offsetY) {
                    scale(scaleX = anim.scaleMultiplier, scaleY = anim.scaleMultiplier, pivot = Offset.Zero) {
                        if (textConfig.hasBackgroundPill) {
                            drawRoundRect(
                                color = Color(textConfig.backgroundColor).copy(
                                    alpha = Color(textConfig.backgroundColor).alpha * finalAlpha
                                ),
                                topLeft = textOffset.copy(x = textOffset.x - 16f, y = textOffset.y - 10f),
                                size = Size(textLayout.size.width + 32f, textLayout.size.height + 20f),
                                cornerRadius = CornerRadius(textConfig.backgroundCornerRadius.dp.toPx())
                            )
                        }
                        if (textConfig.shadowEnabled) {
                            val shadowLayout = textLayoutCache.getOrPut("shadow|$baseKey") {
                                textMeasurer.measure(
                                    text = visible,
                                    style = TextStyle(
                                        fontSize = textConfig.fontSizeSp.sp,
                                        fontWeight = weight,
                                        fontFamily = fontFamily,
                                        letterSpacing = spacing,
                                        color = Color.Black.copy(alpha = 0.65f)
                                    )
                                )
                            }
                            drawText(
                                textLayoutResult = shadowLayout,
                                topLeft = textOffset + Offset(3.dp.toPx(), 3.dp.toPx()),
                                alpha = finalAlpha
                            )
                        }
                        if (textConfig.strokeWidth > 0f) {
                            val strokeLayout = textLayoutCache.getOrPut("stroke|$baseKey|${textConfig.strokeWidth}|${textConfig.strokeColor}") {
                                textMeasurer.measure(
                                    text = visible,
                                    style = TextStyle(
                                        fontSize = textConfig.fontSizeSp.sp,
                                        fontWeight = weight,
                                        fontFamily = fontFamily,
                                        letterSpacing = spacing,
                                        color = Color(textConfig.strokeColor),
                                        drawStyle = Stroke(width = textConfig.strokeWidth * 2f)
                                    )
                                )
                            }
                            drawText(
                                textLayoutResult = strokeLayout,
                                topLeft = textOffset,
                                alpha = finalAlpha
                            )
                        }
                        drawText(
                            textLayoutResult = textLayout,
                            topLeft = textOffset,
                            alpha = finalAlpha
                        )
                    }
                }
            }
        }
        ClipType.LIGHT -> {
            val lc = clip.lightConfig ?: LightConfig()
            val localMs = (currentTimeMs - clip.startTimeMs).coerceAtLeast(0L)
            LightRenderer.run {
                drawLightCompose(
                    config = lc,
                    canvasW = canvasW,
                    canvasH = canvasH,
                    clipDurationMs = clip.durationMs,
                    clipLocalTimeMs = localMs,
                    opacityMultiplier = transform.opacity,
                    densityScale = density
                )
            }
        }
        ClipType.ADJUSTMENT -> {
            drawRect(
                color = Color(clip.colorHex).copy(alpha = 0.08f * transform.opacity),
                topLeft = Offset(-canvasW / 2f, -canvasH / 2f),
                size = Size(canvasW, canvasH)
            )
        }
        ClipType.NULL_OBJECT -> {
            val nc = clip.nullConfig ?: NullConfig()
            if (nc.showGuide) {
                val col = Color(nc.markerColorHex).copy(alpha = 0.85f * transform.opacity)
                val r = 20.dp.toPx()
                val ax = nc.anchorOffsetX
                val ay = nc.anchorOffsetY
                when (nc.markerStyle) {
                    NullMarkerStyle.CROSSHAIR -> {
                        drawCircle(col, r, Offset(ax, ay), style = Stroke(2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)))
                        drawLine(col, Offset(ax - r * 1.4f, ay), Offset(ax + r * 1.4f, ay), strokeWidth = 2f)
                        drawLine(col, Offset(ax, ay - r * 1.4f), Offset(ax, ay + r * 1.4f), strokeWidth = 2f)
                    }
                    NullMarkerStyle.BOX -> {
                        drawRect(col, Offset(ax - r, ay - r), Size(r * 2f, r * 2f), style = Stroke(2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 6f), 0f)))
                        drawCircle(col, 3.dp.toPx(), Offset(ax, ay))
                    }
                    NullMarkerStyle.CIRCLE -> {
                        drawCircle(col, r, Offset(ax, ay), style = Stroke(2.2.dp.toPx()))
                        drawCircle(col, r * 0.45f, Offset(ax, ay), style = Stroke(1.5.dp.toPx()))
                    }
                    NullMarkerStyle.DIAMOND -> {
                        val diamond = Path().apply {
                            moveTo(ax, ay - r)
                            lineTo(ax + r, ay)
                            lineTo(ax, ay + r)
                            lineTo(ax - r, ay)
                            close()
                        }
                        drawPath(diamond, col, style = Stroke(2.dp.toPx()))
                    }
                }
            }
        }
        ClipType.CAMERA, ClipType.AUDIO -> Unit
    }
}
