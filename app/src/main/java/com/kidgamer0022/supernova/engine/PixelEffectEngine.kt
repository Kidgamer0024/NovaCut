package com.kidgamer0022.supernova.engine

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.os.Build
import android.util.LruCache
import com.kidgamer0022.supernova.model.EffectKernel
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Shared bitmap & geometry pixel-processing engine powering both the live monitor preview
 * ([VideoMonitorCanvas]) and final export ([VideoExporter]) with guaranteed 1:1 visual parity.
 *
 * Implements:
 * - Real 16x16 vertex UV mesh deformation via [Canvas.drawBitmapMesh] (Wave Warp, Water Ripple,
 *   Lens Distortion, CRT Curvature, Vortex Swirl)
 * - True nearest-neighbor mosaic pixelation (Pixelate & Hex Mosaic base)
 * - Creamy multi-step bilinear pyramid Gaussian blur & optical bloom
 * - Real luminance Sobel edge-detection passes (Neon Edges & Sketch Contour)
 */
object PixelEffectEngine {

    const val MESH_COLS = 16
    const val MESH_ROWS = 16
    private const val VERT_FLOAT_COUNT = (MESH_COLS + 1) * (MESH_ROWS + 1) * 2

    private val threadVertBuffer = object : ThreadLocal<FloatArray>() {
        override fun initialValue(): FloatArray = FloatArray(VERT_FLOAT_COUNT)
    }

    private val edgeCache = object : LruCache<String, Bitmap>(14) {}
    private val mosaicCache = object : LruCache<String, Bitmap>(10) {}
    private val blurCache = object : LruCache<String, Bitmap>(10) {}

    /**
     * Populates a flat vertex array of length [(MESH_COLS + 1) * (MESH_ROWS + 1) * 2]
     * inside [destLeft, destTop, destRight, destBottom] using the active [meshSpec].
     * Exposed internally for unit testing mesh deformation accuracy.
     */
    fun buildMeshVertices(
        destLeft: Float,
        destTop: Float,
        destRight: Float,
        destBottom: Float,
        meshSpec: MeshWarpSpec,
        outVerts: FloatArray = FloatArray(VERT_FLOAT_COUNT)
    ): FloatArray {
        val w = (destRight - destLeft).coerceAtLeast(1f)
        val h = (destBottom - destTop).coerceAtLeast(1f)
        val cx = (destLeft + destRight) * 0.5f
        val cy = (destTop + destBottom) * 0.5f
        val halfW = w * 0.5f
        val halfH = h * 0.5f

        val waveAmpX = if (meshSpec.verticalWave) w * meshSpec.waveAmpFrac else 0f
        val waveAmpY = if (meshSpec.verticalWave) 0f else h * meshSpec.waveAmpFrac
        val rippleAmp = min(w, h) * meshSpec.rippleAmpFrac
        val lensK = meshSpec.lensStrength
        val twistMaxRad = Math.toRadians(meshSpec.vortexTwistDeg.toDouble()).toFloat()

        var idx = 0
        for (row in 0..MESH_ROWS) {
            val v = row.toFloat() / MESH_ROWS.toFloat()
            val ny = (v - 0.5f) * 2f // -1..1
            for (col in 0..MESH_COLS) {
                val u = col.toFloat() / MESH_COLS.toFloat()
                val nx = (u - 0.5f) * 2f // -1..1

                var x = destLeft + u * w
                var y = destTop + v * h

                // 1. Traveling Wave Warp (sinusoidal mesh undulation)
                if (abs(meshSpec.waveAmpFrac) > 0.0005f) {
                    val edgeWeight = (1f - 0.12f * (nx * nx + ny * ny)).coerceIn(0.45f, 1f)
                    if (meshSpec.verticalWave) {
                        val arg = (v * meshSpec.waveFreq * PI.toFloat()) + meshSpec.wavePhase
                        x += sin(arg) * waveAmpX * edgeWeight
                        y += cos(arg * 0.8f) * h * meshSpec.waveAmpFrac * 0.25f * edgeWeight
                    } else {
                        val arg = (u * meshSpec.waveFreq * PI.toFloat()) + meshSpec.wavePhase
                        y += sin(arg) * waveAmpY * edgeWeight
                        x += cos(arg * 0.8f) * w * meshSpec.waveAmpFrac * 0.25f * edgeWeight
                    }
                }

                // 2. Concentric Water Ripple Refraction
                if (abs(meshSpec.rippleAmpFrac) > 0.0005f) {
                    val r = hypot(nx, ny).coerceAtLeast(0.0001f)
                    val decay = exp(-r * 1.15f)
                    val wave = sin(r * meshSpec.rippleFreq * 11f - meshSpec.ripplePhase * 4.2f)
                    val disp = wave * rippleAmp * decay * (1f - exp(-r * 4.5f))
                    x += (nx / r) * disp
                    y += (ny / r) * disp
                }

                // 3. Radial Lens Distortion & CRT Tube Bulge
                if (abs(lensK) > 0.001f) {
                    val r2 = (nx * nx + ny * ny) * 0.5f // 0 at center, 1 at corners
                    val factor = if (lensK >= 0f) {
                        // Barrel dome: center pushes outward slightly while corners curve in smoothly
                        val edgeClamp = (1f + lensK * (0.42f - r2 * 0.36f)).coerceIn(0.68f, 1.38f)
                        edgeClamp
                    } else {
                        // Pincushion squeeze
                        (1f + lensK * (0.28f - r2 * 0.32f)).coerceIn(0.65f, 1.35f)
                    }
                    x = cx + (x - cx) * factor
                    y = cy + (y - cy) * factor
                }

                // 4. Radial Vortex Swirl (center rotates more than perimeter)
                if (abs(twistMaxRad) > 0.002f) {
                    val r = hypot(nx, ny)
                    if (r < 1.18f && r > 0.001f) {
                        val falloff = ((1.18f - r) / 1.18f).coerceIn(0f, 1f)
                        val theta = twistMaxRad * falloff * falloff
                        val cosT = cos(theta)
                        val sinT = sin(theta)
                        val dx = x - cx
                        val dy = y - cy
                        // Respect aspect ratio while rotating around center
                        val rx = dx * cosT - (dy * (halfW / halfH)) * sinT
                        val ry = (dx * (halfH / halfW)) * sinT + dy * cosT
                        x = cx + rx
                        y = cy + ry
                    }
                }

                outVerts[idx++] = x
                outVerts[idx++] = y
            }
        }
        return outVerts
    }

    /**
     * Draws [bitmap] into [destRect] applying real pixel effects from [modulation]:
     * - Pixelate nearest-neighbor mosaic sampling
     * - Pyramid bilinear blur (when [blurRadiusOverridePx] > 0)
     * - 16x16 vertex mesh deformation (`drawBitmapMesh`)
     */
    fun drawProcessedBitmap(
        canvas: Canvas,
        bitmap: Bitmap,
        destRect: RectF,
        alpha: Float,
        colorFilter: ColorFilter?,
        modulation: EffectClipModulation,
        blurRadiusOverridePx: Float = 0f,
        pixelateBlockOverridePx: Float = 0f
    ) {
        if (bitmap.isRecycled || bitmap.width <= 0 || bitmap.height <= 0) return
        val destW = destRect.width()
        val destH = destRect.height()
        if (destW <= 1f || destH <= 1f) return

        val clampedAlpha = (alpha * 255f).roundToInt().coerceIn(0, 255)
        if (clampedAlpha <= 0) return

        val blockPx = max(pixelateBlockOverridePx, modulation.pixelateBlockPx)
        val effBlurPx = blurRadiusOverridePx
        val useNearestFilter = blockPx >= 2.5f && effBlurPx <= 0.5f

        val workingBmp = when {
            blockPx >= 2.5f -> getMosaicBitmap(bitmap, destW, destH, blockPx)
            effBlurPx >= 1.5f -> getPyramidBlurBitmap(bitmap, effBlurPx)
            else -> bitmap
        }

        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.alpha = clampedAlpha
            this.colorFilter = colorFilter
            this.isFilterBitmap = !useNearestFilter
        }

        val meshSpec = modulation.meshWarp
        if (meshSpec != null && meshSpec.isActive) {
            val verts = threadVertBuffer.get() ?: FloatArray(VERT_FLOAT_COUNT)
            buildMeshVertices(
                destLeft = destRect.left,
                destTop = destRect.top,
                destRight = destRect.right,
                destBottom = destRect.bottom,
                meshSpec = meshSpec,
                outVerts = verts
            )
            canvas.drawBitmapMesh(
                workingBmp,
                MESH_COLS,
                MESH_ROWS,
                verts,
                0,
                null,
                0,
                paint
            )
        } else {
            canvas.drawBitmap(workingBmp, null, destRect, paint)
        }
    }

    /**
     * Draws a creamy, zero-stepping blurred pass of [bitmap] using multi-step bilinear downsampling.
     * Supports optional [blendModeScreen] for optical highlight bloom / Orton / Halation passes
     * and optional [meshSpec] so blurred/bloom passes follow active warp geometry.
     */
    fun drawPyramidBlurPass(
        canvas: Canvas,
        bitmap: Bitmap,
        destRect: RectF,
        radiusPx: Float,
        alpha: Float,
        colorFilter: ColorFilter?,
        blendModeScreen: Boolean = false,
        meshSpec: MeshWarpSpec? = null
    ) {
        if (bitmap.isRecycled || bitmap.width <= 0 || bitmap.height <= 0) return
        val blurred = getPyramidBlurBitmap(bitmap, radiusPx.coerceAtLeast(1.5f))
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            this.alpha = (alpha * 255f).roundToInt().coerceIn(0, 255)
            this.colorFilter = colorFilter
            if (blendModeScreen) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    this.blendMode = android.graphics.BlendMode.SCREEN
                } else {
                    @Suppress("DEPRECATION")
                    this.xfermode = android.graphics.PorterDuffXfermode(android.graphics.PorterDuff.Mode.SCREEN)
                }
            }
        }
        drawBitmapMaybeMeshed(canvas, blurred, destRect, paint, meshSpec)
    }

    /**
     * Renders real luminance Sobel edge contours extracted from [bitmap] for
     * [EffectKernel.NEON_EDGES] (additive glowing neon contour lines) or
     * [EffectKernel.SKETCH_CONTOUR] (ink-on-paper contour lines).
     */
    fun drawEdgeDetectPass(
        canvas: Canvas,
        bitmap: Bitmap,
        destRect: RectF,
        edgeSpec: EdgeGlowSpec,
        baseAlpha: Float,
        meshSpec: MeshWarpSpec? = null
    ) {
        if (bitmap.isRecycled || bitmap.width <= 4 || bitmap.height <= 4) return
        if (edgeSpec.intensity <= 0.01f || baseAlpha <= 0.01f) return

        val edgeBmp = getOrBuildEdgeBitmap(bitmap, edgeSpec) ?: return
        val isNeon = edgeSpec.mode == EffectKernel.NEON_EDGES

        if (isNeon) {
            // Soft outer neon tube halo using pyramid blur + Screen blend
            val haloBmp = getPyramidBlurBitmap(edgeBmp, (3f + edgeSpec.detail * 7f))
            val haloPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
                alpha = (baseAlpha * edgeSpec.intensity * 215f).roundToInt().coerceIn(0, 245)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    blendMode = android.graphics.BlendMode.SCREEN
                } else {
                    @Suppress("DEPRECATION")
                    xfermode = android.graphics.PorterDuffXfermode(android.graphics.PorterDuff.Mode.SCREEN)
                }
            }
            drawBitmapMaybeMeshed(canvas, haloBmp, destRect, haloPaint, meshSpec)

            // Crisp bright neon contour core
            val corePaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
                alpha = (baseAlpha * edgeSpec.intensity * 245f).roundToInt().coerceIn(0, 255)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    blendMode = android.graphics.BlendMode.SCREEN
                } else {
                    @Suppress("DEPRECATION")
                    xfermode = android.graphics.PorterDuffXfermode(android.graphics.PorterDuff.Mode.SCREEN)
                }
            }
            drawBitmapMaybeMeshed(canvas, edgeBmp, destRect, corePaint, meshSpec)
        } else {
            // SKETCH_CONTOUR: overlay crisp ink contours onto warm paper / desaturated base
            val inkPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
                alpha = (baseAlpha * (0.55f + edgeSpec.intensity * 0.45f) * 255f).roundToInt().coerceIn(0, 255)
            }
            drawBitmapMaybeMeshed(canvas, edgeBmp, destRect, inkPaint, meshSpec)
        }
    }

    private fun drawBitmapMaybeMeshed(
        canvas: Canvas,
        bmp: Bitmap,
        destRect: RectF,
        paint: Paint,
        meshSpec: MeshWarpSpec?
    ) {
        if (meshSpec != null && meshSpec.isActive) {
            val verts = threadVertBuffer.get() ?: FloatArray(VERT_FLOAT_COUNT)
            buildMeshVertices(
                destLeft = destRect.left,
                destTop = destRect.top,
                destRight = destRect.right,
                destBottom = destRect.bottom,
                meshSpec = meshSpec,
                outVerts = verts
            )
            canvas.drawBitmapMesh(bmp, MESH_COLS, MESH_ROWS, verts, 0, null, 0, paint)
        } else {
            canvas.drawBitmap(bmp, null, destRect, paint)
        }
    }

    /**
     * Produces a cached downsampled mosaic bitmap for crisp nearest-neighbor pixelation.
     */
    private fun getMosaicBitmap(src: Bitmap, destW: Float, destH: Float, blockPx: Float): Bitmap {
        val cols = (destW / blockPx.coerceAtLeast(2f)).roundToInt().coerceIn(4, 180)
        val aspect = destH / destW.coerceAtLeast(1f)
        val rows = (cols * aspect).roundToInt().coerceIn(4, 180)
        val key = "${System.identityHashCode(src)}_${src.width}x${src.height}_${cols}x$rows"
        mosaicCache.get(key)?.let { cached ->
            if (!cached.isRecycled) return cached
        }
        val scaled = Bitmap.createScaledBitmap(src, cols, rows, true)
        mosaicCache.put(key, scaled)
        return scaled
    }

    /**
     * Multi-step bilinear pyramid downscale for smooth, artifact-free optical Gaussian blur.
     */
    private fun getPyramidBlurBitmap(src: Bitmap, radiusPx: Float): Bitmap {
        val factor = (1f + radiusPx * 0.34f).coerceIn(1.5f, 22f)
        val targetW = (src.width / factor).roundToInt().coerceIn(12, max(12, src.width))
        val targetH = (src.height / factor).roundToInt().coerceIn(12, max(12, src.height))
        val key = "${System.identityHashCode(src)}_${src.width}x${src.height}_b_${targetW}x$targetH"
        blurCache.get(key)?.let { cached ->
            if (!cached.isRecycled) return cached
        }

        // Progressive 0.5x pyramid steps prevent blocky bilinear aliasing at high blur radii
        var curr = src
        var cw = src.width
        var ch = src.height
        val intermediates = mutableListOf<Bitmap>()
        while (cw / 2 >= targetW && ch / 2 >= targetH && cw > 24 && ch > 24) {
            val nw = (cw / 2).coerceAtLeast(targetW)
            val nh = (ch / 2).coerceAtLeast(targetH)
            val next = Bitmap.createScaledBitmap(curr, nw, nh, true)
            if (curr !== src) intermediates.add(curr)
            curr = next
            cw = nw
            ch = nh
        }
        val finalBmp = if (cw != targetW || ch != targetH) {
            val scaled = Bitmap.createScaledBitmap(curr, targetW, targetH, true)
            if (curr !== src) intermediates.add(curr)
            scaled
        } else {
            curr
        }
        // Give hardware/Canvas one step back up to keep soft creamy interpolation
        val smoothReturn = if (finalBmp.width < 96 && src.width >= 120) {
            val upW = (finalBmp.width * 2).coerceAtMost(src.width)
            val upH = (finalBmp.height * 2).coerceAtMost(src.height)
            val up = Bitmap.createScaledBitmap(finalBmp, upW, upH, true)
            if (finalBmp !== src) intermediates.add(finalBmp)
            up
        } else {
            finalBmp
        }
        intermediates.forEach { if (!it.isRecycled) it.recycle() }
        if (smoothReturn !== src) {
            blurCache.put(key, smoothReturn)
        }
        return smoothReturn
    }

    /**
     * Runs a fast 3x3 Sobel luminance gradient detector on a downscaled ~160px buffer
     * to extract true subject contours for Neon Edges & Sketch Contour.
     */
    fun getOrBuildEdgeBitmap(src: Bitmap, spec: EdgeGlowSpec): Bitmap? {
        val quantDetail = (spec.detail * 10f).roundToInt()
        val key = "${System.identityHashCode(src)}_${spec.mode.name}_${spec.colorHex}_${spec.secondaryColorHex}_$quantDetail"
        edgeCache.get(key)?.let { cached ->
            if (!cached.isRecycled) return cached
        }

        val maxDim = 160
        val scale = (maxDim.toFloat() / max(src.width, src.height).coerceAtLeast(1)).coerceAtMost(1f)
        val w = (src.width * scale).roundToInt().coerceIn(24, maxDim)
        val h = (src.height * scale).roundToInt().coerceIn(24, maxDim)

        val small = if (src.width == w && src.height == h && src.config == Bitmap.Config.ARGB_8888) {
            src
        } else {
            val tmp = Bitmap.createScaledBitmap(src, w, h, true)
            if (tmp.config == Bitmap.Config.ARGB_8888) tmp else tmp.copy(Bitmap.Config.ARGB_8888, false).also {
                if (tmp !== src) tmp.recycle()
            }
        }

        val total = w * h
        val pixels = IntArray(total)
        small.getPixels(pixels, 0, w, 0, 0, w, h)
        if (small !== src && !small.isRecycled) small.recycle()

        val lum = IntArray(total)
        for (i in 0 until total) {
            val p = pixels[i]
            val r = (p shr 16) and 0xFF
            val g = (p shr 8) and 0xFF
            val b = p and 0xFF
            lum[i] = (r * 77 + g * 150 + b * 29) shr 8
        }

        val outPixels = IntArray(total)
        val isNeon = spec.mode == EffectKernel.NEON_EDGES
        if (!isNeon) {
            outPixels.fill(Color.rgb(242, 237, 226))
        }
        val pInt = spec.colorHex.toInt()
        val sInt = spec.secondaryColorHex.toInt()
        val pR = Color.red(pInt); val pG = Color.green(pInt); val pB = Color.blue(pInt)
        val sR = Color.red(sInt); val sG = Color.green(sInt); val sB = Color.blue(sInt)

        val threshold = (42 - spec.detail * 26f).roundToInt().coerceIn(10, 48)
        val gain = 1.45f + spec.detail * 1.45f

        for (y in 1 until (h - 1)) {
            val rowOff = y * w
            for (x in 1 until (w - 1)) {
                val tl = lum[rowOff - w + x - 1]
                val tc = lum[rowOff - w + x]
                val tr = lum[rowOff - w + x + 1]
                val ml = lum[rowOff + x - 1]
                val mr = lum[rowOff + x + 1]
                val bl = lum[rowOff + w + x - 1]
                val bc = lum[rowOff + w + x]
                val br = lum[rowOff + w + x + 1]

                val gx = -tl + tr - 2 * ml + 2 * mr - bl + br
                val gy = -tl - 2 * tc - tr + bl + 2 * bc + br
                val mag = ((abs(gx) + abs(gy)) * gain).roundToInt()

                if (isNeon) {
                    if (mag > threshold) {
                        val norm = ((mag - threshold) / 220f).coerceIn(0f, 1f)
                        val diagMix = ((x + y).toFloat() / (w + h).toFloat()).coerceIn(0f, 1f)
                        val baseR = (pR * (1f - diagMix) + sR * diagMix)
                        val baseG = (pG * (1f - diagMix) + sG * diagMix)
                        val baseB = (pB * (1f - diagMix) + sB * diagMix)
                        // Hot white core on high-energy edges
                        val coreBoost = (norm * norm * 0.62f)
                        val rOut = (baseR + (255f - baseR) * coreBoost).roundToInt().coerceIn(0, 255)
                        val gOut = (baseG + (255f - baseG) * coreBoost).roundToInt().coerceIn(0, 255)
                        val bOut = (baseB + (255f - baseB) * coreBoost).roundToInt().coerceIn(0, 255)
                        val aOut = (norm * 255f).roundToInt().coerceIn(0, 255)
                        outPixels[rowOff + x] = Color.argb(aOut, rOut, gOut, bOut)
                    } else {
                        outPixels[rowOff + x] = Color.TRANSPARENT
                    }
                } else {
                    // SKETCH_CONTOUR: warm cream paper with dark charcoal/tinted contour strokes
                    val edgeStrength = if (mag > threshold) ((mag - threshold) / 210f).coerceIn(0f, 1f) else 0f
                    val srcL = (lum[rowOff + x] / 255f)
                    val tone = (0.94f - edgeStrength * 0.88f - (1f - srcL) * 0.16f).coerceIn(0.06f, 0.96f)
                    val rOut = (tone * 246f * (1f - edgeStrength * 0.5f) + pR * edgeStrength * 0.25f).roundToInt().coerceIn(0, 255)
                    val gOut = (tone * 241f * (1f - edgeStrength * 0.5f) + pG * edgeStrength * 0.25f).roundToInt().coerceIn(0, 255)
                    val bOut = (tone * 230f * (1f - edgeStrength * 0.5f) + pB * edgeStrength * 0.25f).roundToInt().coerceIn(0, 255)
                    outPixels[rowOff + x] = Color.argb(255, rOut, gOut, bOut)
                }
            }
        }

        val edgeBmp = Bitmap.createBitmap(outPixels, w, h, Bitmap.Config.ARGB_8888)
        edgeCache.put(key, edgeBmp)
        return edgeBmp
    }
}
