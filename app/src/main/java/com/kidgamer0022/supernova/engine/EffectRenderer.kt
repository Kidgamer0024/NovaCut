package com.kidgamer0022.supernova.engine

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import com.kidgamer0022.supernova.model.EffectKernel
import com.kidgamer0022.supernova.model.VideoEffect
import com.kidgamer0022.supernova.ui.theme.KeyframeViolet
import com.kidgamer0022.supernova.ui.theme.MotionCyan
import com.kidgamer0022.supernova.ui.theme.PlayheadAmber
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Renders live visual effect overlays for any applied [VideoEffect] kernel
 * inside [VideoMonitorCanvas]. Supports animated phase progression during playback.
 */
object EffectRenderer {

    fun DrawScope.drawEffectOverlay(
        effect: VideoEffect,
        canvasW: Float,
        canvasH: Float,
        currentTimeMs: Long
    ) {
        if (!effect.isEnabled || effect.intensity <= 0.01f) return
        val intensity = effect.intensity.coerceIn(0f, 1f)
        val timePhase = (currentTimeMs / 1000f) * effect.speed + effect.paramB * 6.28f
        val detail = effect.paramA.coerceIn(0.05f, 1f)
        val softness = effect.paramC.coerceIn(0f, 1f)
        val fxColor = Color(effect.colorHex)
        val secondaryFxColor = if (effect.supportsSecondaryColor && effect.secondaryColorHex != 0L) {
            Color(effect.secondaryColorHex)
        } else {
            fxColor
        }
        val altMode = effect.variantEnabled

        when (effect.effectiveKernel) {
            EffectKernel.SCANLINES -> {
                val spacing = (12f - detail * 7.5f).coerceAtLeast(3.5f).dp.toPx()
                val offset = ((timePhase * 12f) % spacing)
                var ly = -canvasH / 2f + offset
                while (ly < canvasH / 2f) {
                    drawLine(
                        color = fxColor.copy(alpha = intensity * 0.34f),
                        start = Offset(-canvasW / 2f, ly),
                        end = Offset(canvasW / 2f, ly),
                        strokeWidth = 1.6f
                    )
                    ly += spacing
                }
                // Rolling CRT refresh phosphor bar
                val sweepY = -canvasH / 2f + (((timePhase * 0.28f) % 1f) * canvasH)
                val sweepH = (18f + softness * 34f).dp.toPx()
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color.Transparent, fxColor.copy(alpha = 0.26f * intensity), Color.Transparent),
                        startY = sweepY - sweepH * 0.5f,
                        endY = sweepY + sweepH * 0.5f
                    ),
                    topLeft = Offset(-canvasW / 2f, sweepY - sweepH * 0.5f),
                    size = Size(canvasW, sweepH),
                    blendMode = BlendMode.Screen
                )
            }

            EffectKernel.CHROMATIC_ABERRATION, EffectKernel.PRISM_SHIFT -> {
                // Real channel dispersion is rendered by EffectCompositor on the clip; add only subtle prism edge dispersion shimmer
                if (altMode || effect.effectiveKernel == EffectKernel.PRISM_SHIFT) {
                    val cornerR = maxOf(canvasW, canvasH) * 0.72f
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.Transparent,
                                fxColor.copy(alpha = 0.08f * intensity),
                                secondaryFxColor.copy(alpha = 0.14f * intensity)
                            ),
                            center = Offset.Zero,
                            radius = cornerR
                        ),
                        topLeft = Offset(-canvasW / 2f, -canvasH / 2f),
                        size = Size(canvasW, canvasH)
                    )
                }
            }

            EffectKernel.GLOW -> {
                val radius = canvasW * (0.45f + detail * 0.40f)
                val pulse = 0.85f + 0.15f * sin(timePhase)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.18f * intensity * pulse),
                            fxColor.copy(alpha = 0.14f * intensity * pulse),
                            Color.Transparent
                        ),
                        center = Offset.Zero,
                        radius = radius
                    ),
                    radius = radius,
                    center = Offset.Zero
                )
            }

            EffectKernel.LIGHT_SWEEP -> {
                val sweepProgress = ((timePhase * 0.45f) % 1.45f) - 0.22f
                val sweepX = -canvasW / 2f + sweepProgress * canvasW
                val barW = canvasW * (0.16f + detail * 0.24f)
                rotate(degrees = 22f, pivot = Offset.Zero) {
                    // Wide atmospheric wash
                    drawRect(
                        brush = Brush.horizontalGradient(
                            colors = listOf(
                                Color.Transparent,
                                secondaryFxColor.copy(alpha = 0.18f * intensity),
                                fxColor.copy(alpha = 0.30f * intensity),
                                secondaryFxColor.copy(alpha = 0.18f * intensity),
                                Color.Transparent
                            ),
                            startX = sweepX - barW * 0.85f,
                            endX = sweepX + barW * 0.85f
                        ),
                        topLeft = Offset(sweepX - barW * 0.85f, -canvasH),
                        size = Size(barW * 1.70f, canvasH * 2f),
                        blendMode = BlendMode.Screen
                    )
                    // Sharp specular core streak
                    drawRect(
                        brush = Brush.horizontalGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.White.copy(alpha = 0.56f * intensity),
                                fxColor.copy(alpha = 0.36f * intensity),
                                Color.Transparent
                            ),
                            startX = sweepX - barW * 0.32f,
                            endX = sweepX + barW * 0.32f
                        ),
                        topLeft = Offset(sweepX - barW * 0.32f, -canvasH),
                        size = Size(barW * 0.64f, canvasH * 2f),
                        blendMode = BlendMode.Screen
                    )
                }
            }

            EffectKernel.MOTION_BLUR -> {
                // Directional multi-pass smear is applied directly to clip pixels in EffectCompositor; add crisp subtle air-stream wisps only in Alt Mode
                if (altMode) {
                    val streaks = (4 + (detail * 5).toInt()).coerceAtMost(9)
                    for (i in 0 until streaks) {
                        val yOff = (-canvasH * 0.36f) + (i / streaks.toFloat()) * (canvasH * 0.72f)
                        val dx = sin(timePhase * 2f + i) * 14.dp.toPx() * intensity
                        drawLine(
                            brush = Brush.horizontalGradient(
                                colors = listOf(Color.Transparent, fxColor.copy(alpha = 0.16f * intensity), Color.Transparent)
                            ),
                            start = Offset(-canvasW * 0.44f + dx, yOff),
                            end = Offset(canvasW * 0.44f + dx, yOff),
                            strokeWidth = 1.5.dp.toPx()
                        )
                    }
                }
            }

            EffectKernel.GAUSSIAN_BLUR -> {
                // Clip blur is handled optically via EffectCompositor multi-tap sampling; add gentle atmospheric edge soften when Alt Mode is active
                if (altMode) {
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(Color.Transparent, fxColor.copy(alpha = 0.10f * intensity)),
                            center = Offset.Zero,
                            radius = maxOf(canvasW, canvasH) * 0.68f
                        ),
                        topLeft = Offset(-canvasW / 2f, -canvasH / 2f),
                        size = Size(canvasW, canvasH)
                    )
                }
            }

            EffectKernel.RADIAL_BLUR -> {
                // Clip radial zoom trails are rendered by EffectCompositor; add subtle focal sheen at center
                if (altMode) {
                    val r = maxOf(canvasW, canvasH) * 0.58f
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(Color.Transparent, fxColor.copy(alpha = 0.14f * intensity)),
                            center = Offset.Zero,
                            radius = r
                        ),
                        topLeft = Offset(-canvasW / 2f, -canvasH / 2f),
                        size = Size(canvasW, canvasH)
                    )
                }
            }

            EffectKernel.AMBIENT_BACKDROP -> {
                val radius = maxOf(canvasW, canvasH) * (0.48f + detail * 0.35f)
                val shiftX = sin(timePhase * 0.6f) * canvasW * 0.08f
                val shiftY = cos(timePhase * 0.5f) * canvasH * 0.08f
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            fxColor.copy(alpha = 0.32f * intensity),
                            fxColor.copy(alpha = 0.10f * intensity),
                            Color.Transparent
                        ),
                        center = Offset(shiftX, shiftY),
                        radius = radius
                    ),
                    topLeft = Offset(-canvasW / 2f, -canvasH / 2f),
                    size = Size(canvasW, canvasH)
                )
            }

            EffectKernel.BOKEH_BACKDROP -> {
                val orbCount = (8 + (detail * 12).toInt()).coerceIn(8, 20)
                for (i in 0 until orbCount) {
                    val ox = sin(i * 1.618f + timePhase * 0.4f) * canvasW * 0.40f
                    val oy = cos(i * 2.13f + timePhase * 0.35f) * canvasH * 0.40f
                    val rad = (14f + (i % 4) * 11f + detail * 16f).dp.toPx()
                    val orbColor = if (i % 2 == 0) fxColor else secondaryFxColor
                    val breathe = 0.78f + 0.22f * sin(timePhase * 1.4f + i)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                orbColor.copy(alpha = (0.16f + (i % 3) * 0.05f) * intensity * breathe),
                                orbColor.copy(alpha = 0.08f * intensity * breathe),
                                Color.Transparent
                            ),
                            center = Offset(ox, oy),
                            radius = rad * 1.15f
                        ),
                        radius = rad * 1.15f,
                        center = Offset(ox, oy),
                        blendMode = BlendMode.Screen
                    )
                    // Optical aperture ring edge
                    drawCircle(
                        color = orbColor.copy(alpha = 0.28f * intensity * breathe),
                        radius = rad * 0.92f,
                        center = Offset(ox, oy),
                        style = Stroke(width = 1.4.dp.toPx()),
                        blendMode = BlendMode.Screen
                    )
                }
            }

            EffectKernel.GRID_MATRIX -> {
                val horizonY = if (altMode) -canvasH * 0.08f else 0f
                val floorH = canvasH / 2f - horizonY
                val cols = (6 + (detail * 8).toInt()).coerceIn(6, 14)
                val rows = (6 + (detail * 6).toInt()).coerceIn(6, 12)
                val scroll = (timePhase * 0.42f) % 1f
                // Glowing horizon sun haze
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            secondaryFxColor.copy(alpha = 0.36f * intensity),
                            fxColor.copy(alpha = 0.16f * intensity),
                            Color.Transparent
                        ),
                        center = Offset(0f, horizonY),
                        radius = maxOf(canvasW, canvasH) * 0.34f
                    ),
                    radius = maxOf(canvasW, canvasH) * 0.34f,
                    center = Offset(0f, horizonY),
                    blendMode = BlendMode.Screen
                )
                // Perspective floor grid lines
                for (c in -cols / 2..cols / 2) {
                    val topX = c * (canvasW * 0.045f)
                    val botX = c * (canvasW * 0.24f)
                    drawLine(
                        color = fxColor.copy(alpha = (0.28f + softness * 0.18f) * intensity),
                        start = Offset(topX, horizonY),
                        end = Offset(botX, canvasH / 2f),
                        strokeWidth = 1.2.dp.toPx(),
                        blendMode = BlendMode.Screen
                    )
                }
                for (r in 0 until rows) {
                    val t = ((r / rows.toFloat()) + scroll) % 1f
                    val y = horizonY + t * t * floorH
                    val rowCol = if (r % 2 == 0) fxColor else secondaryFxColor
                    drawLine(
                        color = rowCol.copy(alpha = (0.14f + t * 0.42f) * intensity),
                        start = Offset(-canvasW / 2f, y),
                        end = Offset(canvasW / 2f, y),
                        strokeWidth = (0.8f + t * 1.6f).dp.toPx(),
                        blendMode = BlendMode.Screen
                    )
                }
                // Crisp horizon line
                drawLine(
                    brush = Brush.horizontalGradient(
                        colors = listOf(Color.Transparent, Color.White.copy(alpha = 0.55f * intensity), fxColor.copy(alpha = 0.48f * intensity), Color.Transparent),
                        startX = -canvasW / 2f,
                        endX = canvasW / 2f
                    ),
                    start = Offset(-canvasW / 2f, horizonY),
                    end = Offset(canvasW / 2f, horizonY),
                    strokeWidth = 1.8.dp.toPx(),
                    blendMode = BlendMode.Screen
                )
            }

            EffectKernel.WAVE_WARP -> {
                val waves = 6
                val amp = (12f + softness * 14f).dp.toPx() * intensity
                val freq = 2f + detail * 4f
                for (w in 0 until waves) {
                    val baseY = -canvasH * 0.36f + (w / (waves - 1f)) * (canvasH * 0.72f)
                    val path = Path()
                    val steps = 28
                    for (s in 0..steps) {
                        val t = s / steps.toFloat()
                        val x = -canvasW / 2f + t * canvasW
                        val y = baseY + sin(t * freq * PI.toFloat() + timePhase + w * 0.9f) * amp
                        if (s == 0) path.moveTo(x, y) else path.lineTo(x, y)
                    }
                    val waveCol = if (w % 2 == 0) fxColor else secondaryFxColor
                    drawPath(
                        path = path,
                        brush = Brush.horizontalGradient(
                            colors = listOf(
                                Color.Transparent,
                                waveCol.copy(alpha = 0.34f * intensity),
                                Color.White.copy(alpha = 0.24f * intensity),
                                waveCol.copy(alpha = 0.34f * intensity),
                                Color.Transparent
                            ),
                            startX = -canvasW / 2f,
                            endX = canvasW / 2f
                        ),
                        style = Stroke(width = (1.6f + (w % 2) * 1.1f).dp.toPx(), cap = StrokeCap.Round),
                        blendMode = BlendMode.Screen
                    )
                }
            }

            EffectKernel.CAMERA_SHAKE -> {
                // Camera shake moves/rotates/crops the actual clip in EffectCompositor; no cheesy wireframe box on top.
            }

            EffectKernel.FILM_GRAIN -> {
                val count = (65 + (detail * 115).toInt()).coerceIn(50, 180)
                val bucket = (currentTimeMs / 42L).toInt()
                val grainScale = (0.65f + softness * 0.75f).dp.toPx()
                for (i in 0 until count) {
                    val hx = sin(i * 12.9898f + bucket * 78.233f) * 43758.5453f
                    val hy = sin(i * 93.9898f + bucket * 19.133f) * 24634.6345f
                    val gx = ((hx - kotlin.math.floor(hx)) - 0.5f) * canvasW
                    val gy = ((hy - kotlin.math.floor(hy)) - 0.5f) * canvasH
                    val isDarkGrain = (i % 3 == 0)
                    val grainCol = if (isDarkGrain) Color.Black else fxColor
                    val gAlpha = ((0.12f + (i % 4) * 0.04f) * intensity).coerceIn(0f, 0.34f)
                    drawCircle(
                        color = grainCol.copy(alpha = gAlpha),
                        radius = grainScale * (0.45f + (i % 3) * 0.28f),
                        center = Offset(gx, gy)
                    )
                }
            }

            EffectKernel.LENS_DISTORTION -> {
                val maxR = maxOf(canvasW, canvasH) * if (altMode) 0.60f else 0.66f
                // Optical lens corner falloff complementing real barrel/pincushion mesh warp
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.Transparent,
                            Color.Black.copy(alpha = (0.24f + softness * 0.18f) * intensity),
                            Color.Black.copy(alpha = (0.42f + softness * 0.22f) * intensity)
                        ),
                        center = Offset.Zero,
                        radius = maxR
                    ),
                    topLeft = Offset(-canvasW / 2f, -canvasH / 2f),
                    size = Size(canvasW, canvasH)
                )
                // Delicate chromatic optical rim refraction
                drawCircle(
                    brush = Brush.radialGradient(
                        colorStops = arrayOf(
                            0.62f to Color.Transparent,
                            0.84f to fxColor.copy(alpha = 0.12f * intensity),
                            0.94f to secondaryFxColor.copy(alpha = 0.16f * intensity),
                            1.00f to Color.Transparent
                        ),
                        center = Offset.Zero,
                        radius = maxR
                    ),
                    radius = maxR,
                    center = Offset.Zero,
                    blendMode = BlendMode.Screen
                )
            }

            EffectKernel.VIGNETTE -> {
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.Transparent,
                            fxColor.copy(alpha = 0.65f * intensity)
                        ),
                        center = Offset.Zero,
                        radius = maxOf(canvasW, canvasH) * (0.65f - detail * 0.18f)
                    ),
                    topLeft = Offset(-canvasW / 2f, -canvasH / 2f),
                    size = Size(canvasW, canvasH)
                )
            }

            EffectKernel.PIXELATE, EffectKernel.HALFTONE -> {
                if (effect.effectiveKernel == EffectKernel.PIXELATE) {
                    // Real nearest-neighbor pixelation runs in PixelEffectEngine; only add subtle LCD subpixel seams in altMode.
                    if (altMode) {
                        val step = (20f - detail * 10f).coerceAtLeast(8f).dp.toPx()
                        val seamAlpha = (0.10f * intensity).coerceIn(0f, 0.16f)
                        var gx = -canvasW * 0.48f
                        while (gx <= canvasW * 0.48f) {
                            drawLine(
                                color = fxColor.copy(alpha = seamAlpha),
                                start = Offset(gx, -canvasH / 2f),
                                end = Offset(gx, canvasH / 2f),
                                strokeWidth = 0.8f
                            )
                            gx += step
                        }
                        var gy = -canvasH * 0.48f
                        while (gy <= canvasH * 0.48f) {
                            drawLine(
                                color = fxColor.copy(alpha = seamAlpha),
                                start = Offset(-canvasW / 2f, gy),
                                end = Offset(canvasW / 2f, gy),
                                strokeWidth = 0.8f
                            )
                            gy += step
                        }
                    }
                } else {
                    val step = (22f - detail * 11f).coerceAtLeast(9f).dp.toPx()
                    val maxD = kotlin.math.hypot(canvasW * 0.5f, canvasH * 0.5f).coerceAtLeast(1f)
                    var row = 0
                    var gy = -canvasH * 0.44f
                    while (gy <= canvasH * 0.44f) {
                        val xOff = if (row % 2 == 1) step * 0.5f else 0f
                        var gx = -canvasW * 0.44f + xOff
                        while (gx <= canvasW * 0.44f) {
                            val radial = (kotlin.math.hypot(gx, gy) / maxD).coerceIn(0f, 1f)
                            val dotR = step * (0.12f + radial * 0.22f)
                            drawCircle(
                                color = (if (row % 2 == 0) fxColor else secondaryFxColor).copy(alpha = (0.16f + radial * 0.12f) * intensity),
                                radius = dotR,
                                center = Offset(gx, gy)
                            )
                            gx += step
                        }
                        row++
                        gy += step
                    }
                }
            }

            EffectKernel.KALEIDOSCOPE, EffectKernel.MIRROR_SPLIT -> {
                // Real pixel reflections and seam glows are rendered by EffectCompositor + VideoMonitorCanvas / VideoExporter.
                if (effect.effectiveKernel == EffectKernel.KALEIDOSCOPE && softness > 0.1f) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.16f * intensity * softness),
                                fxColor.copy(alpha = 0.14f * intensity * softness),
                                Color.Transparent
                            ),
                            center = Offset.Zero,
                            radius = minOf(canvasW, canvasH) * 0.24f
                        ),
                        radius = minOf(canvasW, canvasH) * 0.24f,
                        center = Offset.Zero,
                        blendMode = BlendMode.Screen
                    )
                }
            }

            EffectKernel.COLOR_PULSE -> {
                val hue = ((timePhase * 60f) % 360f).let { if (it < 0f) it + 360f else it }
                val compHue = (hue + 145f) % 360f
                val tintA = Color.hsv(hue, 0.88f, 1f)
                val tintB = Color.hsv(compHue, 0.82f, 1f)
                val breathe = 0.72f + 0.28f * sin(timePhase * 2.4f)
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            tintA.copy(alpha = 0.22f * intensity * breathe),
                            fxColor.copy(alpha = 0.14f * intensity),
                            tintB.copy(alpha = 0.20f * intensity * breathe)
                        ),
                        start = Offset(-canvasW / 2f, -canvasH / 2f),
                        end = Offset(canvasW / 2f, canvasH / 2f)
                    ),
                    topLeft = Offset(-canvasW / 2f, -canvasH / 2f),
                    size = Size(canvasW, canvasH),
                    blendMode = BlendMode.Screen
                )
            }

            EffectKernel.NEON_EDGES -> {
                // Real Sobel glowing edges are rendered on the clip itself; only add subtle ambient neon corner bloom when softness > 0.25f.
                if (softness > 0.25f) {
                    val pulse = 0.80f + 0.20f * sin(timePhase * 2.4f)
                    val cornerBloom = ((softness - 0.25f) / 0.75f).coerceIn(0f, 1f)
                    val glowAlpha = (0.14f + 0.10f * cornerBloom) * intensity * pulse
                    val rCorner = maxOf(canvasW, canvasH) * 0.48f
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                fxColor.copy(alpha = glowAlpha),
                                secondaryFxColor.copy(alpha = glowAlpha * 0.45f),
                                Color.Transparent
                            ),
                            center = Offset(-canvasW * 0.36f, -canvasH * 0.36f),
                            radius = rCorner
                        ),
                        radius = rCorner,
                        center = Offset(-canvasW * 0.36f, -canvasH * 0.36f),
                        blendMode = BlendMode.Screen
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                secondaryFxColor.copy(alpha = glowAlpha),
                                fxColor.copy(alpha = glowAlpha * 0.45f),
                                Color.Transparent
                            ),
                            center = Offset(canvasW * 0.36f, canvasH * 0.36f),
                            radius = rCorner
                        ),
                        radius = rCorner,
                        center = Offset(canvasW * 0.36f, canvasH * 0.36f),
                        blendMode = BlendMode.Screen
                    )
                }
            }

            EffectKernel.STARBURST -> {
                val rays = if (altMode) 8 else 6
                val r = maxOf(canvasW, canvasH) * (0.28f + detail * 0.30f)
                val coreR = (10f + softness * 16f).dp.toPx()
                // Soft bloom halo behind diffraction spikes
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.65f * intensity),
                            fxColor.copy(alpha = 0.35f * intensity),
                            Color.Transparent
                        ),
                        center = Offset.Zero,
                        radius = coreR * 2.4f
                    ),
                    radius = coreR * 2.4f,
                    center = Offset.Zero
                )
                for (i in 0 until rays) {
                    val a = (i / rays.toFloat()) * 2f * PI.toFloat() + timePhase * 0.45f
                    val halfW = (2.2f + softness * 3.5f).dp.toPx()
                    val tipX = cos(a) * r
                    val tipY = sin(a) * r
                    val perpX = -sin(a) * halfW
                    val perpY = cos(a) * halfW
                    val spike = Path().apply {
                        moveTo(tipX, tipY)
                        lineTo(perpX, perpY)
                        lineTo(-tipX, -tipY)
                        lineTo(-perpX, -perpY)
                        close()
                    }
                    drawPath(
                        path = spike,
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.72f * intensity),
                                (if (i % 2 == 0) fxColor else secondaryFxColor).copy(alpha = 0.36f * intensity),
                                Color.Transparent
                            ),
                            center = Offset.Zero,
                            radius = r
                        )
                    )
                }
            }

            EffectKernel.GLITCH_BLOCK -> {
                val bands = 7
                for (b in 0 until bands) {
                    val y = (-canvasH * 0.45f) + ((b * 0.145f + (timePhase * 0.32f) % 0.145f) * canvasH)
                    val xShift = sin(timePhase * 7f + b * 2.3f) * 32.dp.toPx() * intensity
                    val bandH = (6f + (b % 3) * 4f + detail * 10f).dp.toPx()
                    val bandW = canvasW * (0.45f + (b % 3) * 0.16f)
                    drawRect(
                        color = (if (b % 2 == 0) fxColor else Color(0xFFFF2E63)).copy(alpha = 0.28f * intensity),
                        topLeft = Offset(-bandW * 0.5f + xShift, y),
                        size = Size(bandW, bandH),
                        blendMode = BlendMode.Screen
                    )
                    // Opposing ghost slice
                    drawRect(
                        color = (if (b % 2 == 0) Color(0xFF00F0FF) else secondaryFxColor).copy(alpha = 0.20f * intensity),
                        topLeft = Offset(-bandW * 0.5f - xShift * 0.6f, y + 2.dp.toPx()),
                        size = Size(bandW, bandH * 0.45f),
                        blendMode = BlendMode.Screen
                    )
                }
            }

            EffectKernel.PARTICLE_SPARK -> {
                val count = (18 + (detail * 24).toInt()).coerceIn(16, 42)
                for (p in 0 until count) {
                    val speedMul = 0.55f + (p % 4) * 0.18f
                    val px = sin(p * 1.9f + timePhase * 0.7f * speedMul) * canvasW * 0.45f
                    val py = (0.5f - ((p * 0.17f + timePhase * 0.28f * speedMul) % 1f)) * canvasH
                    val twinkle = 0.45f + 0.55f * kotlin.math.abs(sin(timePhase * 4.5f + p * 1.7f))
                    val col = if (p % 3 == 0) Color.White else if (p % 2 == 0) fxColor else secondaryFxColor
                    val rCore = (1.6f + (p % 3) * 0.9f).dp.toPx()
                    // Soft radial ember halo
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(col.copy(alpha = 0.48f * twinkle * intensity), Color.Transparent),
                            center = Offset(px, py),
                            radius = rCore * 3.4f
                        ),
                        radius = rCore * 3.4f,
                        center = Offset(px, py),
                        blendMode = BlendMode.Screen
                    )
                    // Hot white spark core
                    drawCircle(
                        color = Color.White.copy(alpha = (0.90f * twinkle * intensity).coerceAtMost(0.95f)),
                        radius = rCore,
                        center = Offset(px, py)
                    )
                }
            }

            EffectKernel.VHS_TRACKING -> {
                val bandY = -canvasH * 0.46f + (((timePhase * 0.36f) % 1f) * canvasH * 0.92f)
                val bandH = (18f + detail * 32f).dp.toPx()
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.40f * intensity), Color.Transparent),
                        startY = bandY - 8.dp.toPx(),
                        endY = bandY + bandH + 8.dp.toPx()
                    ),
                    topLeft = Offset(-canvasW / 2f, bandY - 8.dp.toPx()),
                    size = Size(canvasW, bandH + 16.dp.toPx())
                )
                for (s in 0 until 12) {
                    val sy = bandY + (s / 11f) * bandH
                    val sx = sin(timePhase * 13f + s * 3.1f) * 32.dp.toPx() * intensity
                    drawLine(
                        color = (if (s % 3 == 0) fxColor else Color.White).copy(alpha = (0.28f + (s % 2) * 0.24f) * intensity),
                        start = Offset(-canvasW * 0.48f + sx, sy),
                        end = Offset(canvasW * 0.48f + sx, sy),
                        strokeWidth = (1.1f + (s % 2) * 0.8f).dp.toPx(),
                        blendMode = BlendMode.Screen
                    )
                }
            }

            EffectKernel.LIGHT_LEAK -> {
                val pulse = 0.78f + 0.22f * sin(timePhase * 1.3f)
                val driftX = sin(timePhase * 0.65f) * canvasW * 0.14f
                val driftY = cos(timePhase * 0.48f) * canvasH * 0.10f
                val centerA = Offset(-canvasW * 0.36f + driftX, -canvasH * 0.28f + driftY)
                val radA = maxOf(canvasW, canvasH) * (0.68f + detail * 0.40f)
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFFFFF0B8).copy(alpha = 0.52f * intensity * pulse),
                            fxColor.copy(alpha = 0.40f * intensity * pulse),
                            secondaryFxColor.copy(alpha = 0.20f * intensity * pulse),
                            Color.Transparent
                        ),
                        center = centerA,
                        radius = radA
                    ),
                    topLeft = Offset(-canvasW / 2f, -canvasH / 2f),
                    size = Size(canvasW, canvasH)
                )
                val centerB = Offset(canvasW * 0.40f - driftX * 0.7f, canvasH * 0.30f - driftY * 0.6f)
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFFFFB270).copy(alpha = 0.34f * intensity * pulse),
                            secondaryFxColor.copy(alpha = 0.28f * intensity * pulse),
                            Color.Transparent
                        ),
                        center = centerB,
                        radius = radA * 0.78f
                    ),
                    topLeft = Offset(-canvasW / 2f, -canvasH / 2f),
                    size = Size(canvasW, canvasH)
                )
                // Edge sprocket burn wash
                drawRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            fxColor.copy(alpha = 0.22f * intensity * pulse),
                            Color.Transparent,
                            secondaryFxColor.copy(alpha = 0.14f * intensity * pulse)
                        ),
                        startX = -canvasW / 2f,
                        endX = canvasW / 2f
                    ),
                    topLeft = Offset(-canvasW / 2f, -canvasH / 2f),
                    size = Size(canvasW, canvasH)
                )
            }

            EffectKernel.ANAMORPHIC_FLARE -> {
                val flareX = cos(timePhase * 0.42f) * canvasW * 0.10f
                val flareY = sin(timePhase * 0.62f) * canvasH * 0.08f
                val breath = 0.82f + 0.18f * sin(timePhase * 2.1f)
                val wideBarH = (26f + detail * 44f).dp.toPx()
                val midBarH = (10f + detail * 16f).dp.toPx()
                val coreBarH = (3f + softness * 5f).dp.toPx()
                // Wide atmospheric streak
                drawRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            Color.Transparent,
                            secondaryFxColor.copy(alpha = 0.26f * intensity * breath),
                            fxColor.copy(alpha = 0.46f * intensity * breath),
                            secondaryFxColor.copy(alpha = 0.26f * intensity * breath),
                            Color.Transparent
                        ),
                        startX = -canvasW / 2f,
                        endX = canvasW / 2f
                    ),
                    topLeft = Offset(-canvasW / 2f, flareY - wideBarH / 2f),
                    size = Size(canvasW, wideBarH)
                )
                // Mid chromatic streak
                drawRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            Color.Transparent,
                            fxColor.copy(alpha = 0.58f * intensity * breath),
                            Color.White.copy(alpha = 0.88f * intensity * breath),
                            fxColor.copy(alpha = 0.58f * intensity * breath),
                            Color.Transparent
                        ),
                        startX = -canvasW / 2f,
                        endX = canvasW / 2f
                    ),
                    topLeft = Offset(-canvasW / 2f, flareY - midBarH / 2f),
                    size = Size(canvasW, midBarH)
                )
                // Crisp razor core streak
                drawRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.White.copy(alpha = 0.94f * intensity * breath),
                            Color.Transparent
                        ),
                        startX = -canvasW * 0.46f,
                        endX = canvasW * 0.46f
                    ),
                    topLeft = Offset(-canvasW * 0.46f, flareY - coreBarH / 2f),
                    size = Size(canvasW * 0.92f, coreBarH)
                )
                // Radial hotspot + ghost bokeh iris orbs
                val coreR = (16f + detail * 24f).dp.toPx() * breath
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.88f * intensity),
                            fxColor.copy(alpha = 0.48f * intensity),
                            Color.Transparent
                        ),
                        center = Offset(flareX, flareY),
                        radius = coreR * 2.2f
                    ),
                    radius = coreR * 2.2f,
                    center = Offset(flareX, flareY)
                )
                drawCircle(
                    color = secondaryFxColor.copy(alpha = 0.24f * intensity),
                    radius = (12f + softness * 16f).dp.toPx(),
                    center = Offset(-flareX * 1.4f + canvasW * 0.16f, -flareY * 1.2f)
                )
            }

            EffectKernel.TILT_SHIFT -> {
                // True sharp focal strip over 20-tap bokeh blur is rendered by VideoMonitorCanvas / VideoExporter.
                // Add very gentle atmospheric blur-zone depth tint aligned to the exact focal plane.
                val centerFrac = (0.22f + effect.paramB * 0.56f).coerceIn(0.20f, 0.80f)
                val halfBand = (0.11f + (1f - detail) * 0.16f).coerceIn(0.08f, 0.30f)
                val topEnd = -canvasH / 2f + (centerFrac - halfBand).coerceIn(0.05f, 0.85f) * canvasH
                val botStart = -canvasH / 2f + (centerFrac + halfBand).coerceIn(0.15f, 0.95f) * canvasH
                if (topEnd > -canvasH / 2f) {
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(fxColor.copy(alpha = 0.18f * intensity), Color.Transparent),
                            startY = -canvasH / 2f,
                            endY = topEnd
                        ),
                        topLeft = Offset(-canvasW / 2f, -canvasH / 2f),
                        size = Size(canvasW, topEnd + canvasH / 2f)
                    )
                }
                if (botStart < canvasH / 2f) {
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(Color.Transparent, fxColor.copy(alpha = 0.18f * intensity)),
                            startY = botStart,
                            endY = canvasH / 2f
                        ),
                        topLeft = Offset(-canvasW / 2f, botStart),
                        size = Size(canvasW, canvasH / 2f - botStart)
                    )
                }
                if (altMode) {
                    drawLine(
                        brush = Brush.horizontalGradient(listOf(Color.Transparent, Color.White.copy(alpha = 0.34f * intensity), Color.Transparent), -canvasW / 2f, canvasW / 2f),
                        start = Offset(-canvasW / 2f, topEnd),
                        end = Offset(canvasW / 2f, topEnd),
                        strokeWidth = 1.dp.toPx()
                    )
                    drawLine(
                        brush = Brush.horizontalGradient(listOf(Color.Transparent, Color.White.copy(alpha = 0.34f * intensity), Color.Transparent), -canvasW / 2f, canvasW / 2f),
                        start = Offset(-canvasW / 2f, botStart),
                        end = Offset(canvasW / 2f, botStart),
                        strokeWidth = 1.dp.toPx()
                    )
                }
            }

            EffectKernel.SPEED_LINES -> {
                val lines = (18 + (detail * 24).toInt()).coerceIn(16, 42)
                val innerR = minOf(canvasW, canvasH) * (0.24f + effect.paramB * 0.16f)
                val outerR = kotlin.math.hypot(canvasW, canvasH) * 0.62f
                for (i in 0 until lines) {
                    val a = (i / lines.toFloat()) * 2f * PI.toFloat() + sin(timePhase * 6f + i * 1.3f) * 0.035f
                    val jitter = 0.80f + 0.24f * cos(timePhase * 9f + i * 2.1f)
                    val r0 = innerR * jitter
                    val perpW = (1.6f + (i % 3) * 1.5f + softness * 2.4f).dp.toPx()
                    val tx = cos(a); val ty = sin(a)
                    val px = -ty * perpW; val py = tx * perpW
                    val wedge = Path().apply {
                        moveTo(tx * r0, ty * r0)
                        lineTo(tx * outerR + px, ty * outerR + py)
                        lineTo(tx * outerR - px, ty * outerR - py)
                        close()
                    }
                    val lineCol = if (i % 3 == 0) Color.White else if (i % 2 == 0) fxColor else secondaryFxColor
                    drawPath(
                        path = wedge,
                        color = lineCol.copy(alpha = (0.34f + (i % 2) * 0.16f) * intensity),
                        blendMode = BlendMode.Screen
                    )
                }
            }

            EffectKernel.STROBE_FLASH -> {
                val wave = ((sin(timePhase * 6f) + 1f) * 0.5f)
                val flashAlpha = if (wave > (1f - detail * 0.5f)) intensity * 0.26f else 0f
                if (flashAlpha > 0.01f) {
                    drawRect(
                        color = fxColor.copy(alpha = flashAlpha),
                        topLeft = Offset(-canvasW / 2f, -canvasH / 2f),
                        size = Size(canvasW, canvasH)
                    )
                }
            }

            EffectKernel.DUOTONE_GRADE -> {
                // Graded directly via ColorMatrix in EffectCompositor; subtle contrast vignette edge
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(Color.Transparent, secondaryFxColor.copy(alpha = 0.14f * intensity)),
                        center = Offset.Zero,
                        radius = maxOf(canvasW, canvasH) * 0.74f
                    ),
                    topLeft = Offset(-canvasW / 2f, -canvasH / 2f),
                    size = Size(canvasW, canvasH)
                )
            }

            EffectKernel.SHARPEN_CLARITY -> {
                // Clarity & micro-contrast are applied directly to clip pixels via EffectCompositor ColorMatrix.
            }

            EffectKernel.RAINDROPS -> {
                val drops = (24 + (detail * 32).toInt()).coerceIn(20, 56)
                val slant = (effect.paramB - 0.5f) * 32.dp.toPx()
                for (i in 0 until drops) {
                    val depth = 0.45f + (i % 3) * 0.28f
                    val rx = (((i * 53) % 100) / 100f - 0.5f) * canvasW
                    val ry = (((i * 37 + (timePhase * (78f + depth * 65f)).toInt()) % 100) / 100f - 0.5f) * canvasH
                    val len = (12f + depth * 18f).dp.toPx()
                    drawLine(
                        brush = Brush.linearGradient(
                            colors = listOf(Color.Transparent, fxColor.copy(alpha = (0.28f + depth * 0.32f) * intensity)),
                            start = Offset(rx, ry),
                            end = Offset(rx + slant * depth, ry + len)
                        ),
                        start = Offset(rx, ry),
                        end = Offset(rx + slant * depth, ry + len),
                        strokeWidth = (0.9f + depth * 1.1f).dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
            }

            EffectKernel.CONFETTI_FALL -> {
                val pieces = (22 + (detail * 24).toInt()).coerceIn(18, 46)
                val palette = listOf(Color(0xFFFF4D6D), Color(0xFF00E5FF), Color(0xFFFFD166), Color(0xFF10E878), fxColor, secondaryFxColor)
                for (i in 0 until pieces) {
                    val depth = 0.55f + (i % 3) * 0.25f
                    val cx = (((i * 61) % 100) / 100f - 0.5f) * canvasW + sin(timePhase * (1.8f + depth) + i) * 14.dp.toPx()
                    val cy = (((i * 29 + (timePhase * (36f + depth * 28f)).toInt()) % 100) / 100f - 0.5f) * canvasH
                    val flutter = (0.35f + 0.65f * kotlin.math.abs(cos(timePhase * 4.2f + i * 1.3f)))
                    val baseCol = palette[i % palette.size]
                    val pw = (6.5f * depth * flutter).dp.toPx().coerceAtLeast(1.8f)
                    val ph = (4.2f * depth).dp.toPx()
                    rotate(degrees = (timePhase * 95f * depth + i * 37f) % 360f, pivot = Offset(cx, cy)) {
                        drawRoundRect(
                            color = baseCol.copy(alpha = (0.76f + 0.16f * flutter) * intensity),
                            topLeft = Offset(cx - pw * 0.5f, cy - ph * 0.5f),
                            size = Size(pw, ph),
                            cornerRadius = CornerRadius(1.dp.toPx())
                        )
                        if (flutter > 0.85f && i % 2 == 0) {
                            drawCircle(Color.White.copy(alpha = 0.72f * intensity), radius = 1.4.dp.toPx(), center = Offset(cx, cy), blendMode = BlendMode.Screen)
                        }
                    }
                }
            }

            EffectKernel.SHADOW_DROP -> {
                val depth = (7f + detail * 14f).dp.toPx()
                for (step in 1..6) {
                    val frac = step / 6f
                    val spread = depth * frac * 0.55f
                    drawRoundRect(
                        color = Color.Black.copy(alpha = (0.32f / (step * 0.78f)) * intensity),
                        topLeft = Offset(-canvasW * 0.47f + depth * 0.35f - spread, -canvasH * 0.47f + depth * 0.52f - spread),
                        size = Size(canvasW * 0.94f + spread * 2f, canvasH * 0.94f + spread * 2f),
                        cornerRadius = CornerRadius((10f + step * 3.2f).dp.toPx()),
                        style = Stroke(width = (2.4f + step * 2.6f).dp.toPx())
                    )
                }
                drawRoundRect(
                    color = fxColor.copy(alpha = 0.28f * intensity),
                    topLeft = Offset(-canvasW * 0.48f, -canvasH * 0.48f),
                    size = Size(canvasW * 0.96f, canvasH * 0.96f),
                    cornerRadius = CornerRadius(12.dp.toPx()),
                    style = Stroke(width = 1.3.dp.toPx()),
                    blendMode = BlendMode.Screen
                )
            }

            EffectKernel.CINEMA_BARS -> {
                val barH = canvasH * (0.08f + detail * 0.12f) * intensity
                drawRect(
                    color = fxColor.copy(alpha = 0.96f),
                    topLeft = Offset(-canvasW / 2f, -canvasH / 2f),
                    size = Size(canvasW, barH)
                )
                drawRect(
                    color = fxColor.copy(alpha = 0.96f),
                    topLeft = Offset(-canvasW / 2f, canvasH / 2f - barH),
                    size = Size(canvasW, barH)
                )
            }

            EffectKernel.VIEWFINDER_HUD -> {
                val padX = canvasW * 0.41f
                val padY = canvasH * 0.41f
                val arm = (16f + detail * 16f).dp.toPx()
                val hudStroke = 2.dp.toPx()
                val col = fxColor.copy(alpha = 0.82f * intensity)
                if (altMode) {
                    val guideCol = fxColor.copy(alpha = 0.22f * intensity)
                    drawLine(guideCol, Offset(-canvasW / 6f, -padY), Offset(-canvasW / 6f, padY), 0.9.dp.toPx())
                    drawLine(guideCol, Offset(canvasW / 6f, -padY), Offset(canvasW / 6f, padY), 0.9.dp.toPx())
                    drawLine(guideCol, Offset(-padX, -canvasH / 6f), Offset(padX, -canvasH / 6f), 0.9.dp.toPx())
                    drawLine(guideCol, Offset(-padX, canvasH / 6f), Offset(padX, canvasH / 6f), 0.9.dp.toPx())
                }
                // Cinema corner brackets
                drawLine(col, Offset(-padX, -padY), Offset(-padX + arm, -padY), hudStroke, cap = StrokeCap.Round)
                drawLine(col, Offset(-padX, -padY), Offset(-padX, -padY + arm), hudStroke, cap = StrokeCap.Round)
                drawLine(col, Offset(padX, -padY), Offset(padX - arm, -padY), hudStroke, cap = StrokeCap.Round)
                drawLine(col, Offset(padX, -padY), Offset(padX, -padY + arm), hudStroke, cap = StrokeCap.Round)
                drawLine(col, Offset(-padX, padY), Offset(-padX + arm, padY), hudStroke, cap = StrokeCap.Round)
                drawLine(col, Offset(-padX, padY), Offset(-padX, padY - arm), hudStroke, cap = StrokeCap.Round)
                drawLine(col, Offset(padX, padY), Offset(padX - arm, padY), hudStroke, cap = StrokeCap.Round)
                drawLine(col, Offset(padX, padY), Offset(padX, padY - arm), hudStroke, cap = StrokeCap.Round)
                // Edge exposure ticks
                for (t in -2..2) {
                    val ty = t * canvasH * 0.08f
                    val tw = if (t == 0) 8.dp.toPx() else 4.dp.toPx()
                    drawLine(secondaryFxColor.copy(alpha = 0.48f * intensity), Offset(padX - tw, ty), Offset(padX, ty), 1.2.dp.toPx())
                    drawLine(secondaryFxColor.copy(alpha = 0.48f * intensity), Offset(-padX, ty), Offset(-padX + tw, ty), 1.2.dp.toPx())
                }
                // Center crosshair
                drawLine(col, Offset(-9.dp.toPx(), 0f), Offset(9.dp.toPx(), 0f), 1.3.dp.toPx())
                drawLine(col, Offset(0f, -9.dp.toPx()), Offset(0f, 9.dp.toPx(), ), 1.3.dp.toPx())
                // Blinking REC dot with soft glow halo
                if (sin(timePhase * 3.5f) > -0.2f) {
                    val recPos = Offset(padX - 12.dp.toPx(), -padY + 12.dp.toPx())
                    drawCircle(
                        brush = Brush.radialGradient(listOf(Color(0xFFFF3B5C).copy(alpha = 0.65f * intensity), Color.Transparent), recPos, 11.dp.toPx()),
                        radius = 11.dp.toPx(),
                        center = recPos,
                        blendMode = BlendMode.Screen
                    )
                    drawCircle(Color(0xFFFF3B5C).copy(alpha = 0.94f * intensity), radius = 4.6.dp.toPx(), center = recPos)
                }
            }

            EffectKernel.THERMAL_HEAT -> {
                // False-color thermal palette is applied via ColorMatrix in EffectCompositor; add subtle IR sensor edge falloff
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.Transparent,
                            fxColor.copy(alpha = 0.10f * intensity),
                            Color(0xFF2E1065).copy(alpha = 0.24f * intensity)
                        ),
                        center = Offset.Zero,
                        radius = maxOf(canvasW, canvasH) * 0.68f
                    ),
                    topLeft = Offset(-canvasW / 2f, -canvasH / 2f),
                    size = Size(canvasW, canvasH)
                )
            }

            EffectKernel.NIGHT_VISION -> {
                // Green phosphor boost applied via ColorMatrix; add authentic binocular NVG scope vignette + micro scanlines
                val spacing = 6.dp.toPx()
                var ly = -canvasH / 2f
                while (ly < canvasH / 2f) {
                    drawLine(
                        color = fxColor.copy(alpha = 0.08f * intensity),
                        start = Offset(-canvasW / 2f, ly),
                        end = Offset(canvasW / 2f, ly),
                        strokeWidth = 1f
                    )
                    ly += spacing
                }
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.Transparent,
                            Color.Black.copy(alpha = 0.75f * intensity)
                        ),
                        center = Offset.Zero,
                        radius = minOf(canvasW, canvasH) * 0.56f
                    ),
                    topLeft = Offset(-canvasW / 2f, -canvasH / 2f),
                    size = Size(canvasW, canvasH)
                )
            }

            EffectKernel.OLD_FILM_SCRATCH -> {
                val scratches = (3 + (detail * 5).toInt()).coerceIn(2, 8)
                val bucket = (currentTimeMs / 65L).toInt()
                for (i in 0 until scratches) {
                    val jitter = sin(bucket * 17.3f + i * 11.7f)
                    val sx = ((sin(timePhase * 3.2f + i * 2.1f) * 0.44f)) * canvasW
                    val tilt = jitter * 5.dp.toPx()
                    val alpha = ((0.18f + kotlin.math.abs(jitter) * 0.28f) * intensity).coerceIn(0f, 0.58f)
                    drawLine(
                        color = fxColor.copy(alpha = alpha),
                        start = Offset(sx, -canvasH / 2f),
                        end = Offset(sx + tilt, canvasH / 2f),
                        strokeWidth = (0.8f + (i % 2) * 0.7f).dp.toPx()
                    )
                }
                // Wandering emulsion dust specks
                val specks = (5 + (softness * 9).toInt()).coerceIn(4, 14)
                for (d in 0 until specks) {
                    val hx = sin(d * 31.7f + bucket * 57.1f) * 43758.5453f
                    val hy = cos(d * 71.3f + bucket * 19.9f) * 24634.6345f
                    val dx = ((hx - kotlin.math.floor(hx)) - 0.5f) * canvasW
                    val dy = ((hy - kotlin.math.floor(hy)) - 0.5f) * canvasH
                    drawCircle(
                        color = (if (d % 3 == 0) Color(0xFFFFEAC4) else Color(0xFF1A0E06)).copy(alpha = 0.46f * intensity),
                        radius = (1.0f + (d % 3) * 0.7f).dp.toPx(),
                        center = Offset(dx, dy)
                    )
                }
                // Soft projector gate vignette flicker
                val flick = 0.76f + 0.24f * sin(timePhase * 15.7f)
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(Color.Transparent, Color(0xFF1A0F05).copy(alpha = 0.34f * intensity * flick)),
                        center = Offset.Zero,
                        radius = maxOf(canvasW, canvasH) * 0.66f
                    ),
                    topLeft = Offset(-canvasW / 2f, -canvasH / 2f),
                    size = Size(canvasW, canvasH)
                )
            }

            EffectKernel.SKETCH_CONTOUR -> {
                // Real Sobel ink contours on paper are rendered in PixelEffectEngine; add light natural diagonal paper-tooth pencil shading.
                val framePadX = canvasW * 0.48f
                val framePadY = canvasH * 0.48f
                for (i in -4..4) {
                    val jitter = sin(i * 4.7f + detail * 6f) * 5.dp.toPx()
                    drawLine(
                        color = fxColor.copy(alpha = 0.08f * intensity),
                        start = Offset(-framePadX, i * canvasH * 0.11f + jitter),
                        end = Offset(framePadX, i * canvasH * 0.11f + 14.dp.toPx() - jitter),
                        strokeWidth = 0.9.dp.toPx()
                    )
                }
                if (altMode) {
                    for (i in -3..3) {
                        drawLine(
                            color = secondaryFxColor.copy(alpha = 0.07f * intensity),
                            start = Offset(i * canvasW * 0.14f, -framePadY),
                            end = Offset(i * canvasW * 0.14f - 16.dp.toPx(), framePadY),
                            strokeWidth = 0.8.dp.toPx()
                        )
                    }
                }
            }

            EffectKernel.CRT_CURVATURE -> {
                val cornerBase = (18f + detail * 24f).dp.toPx()
                // Soft outer glass curvature vignette
                drawRoundRect(
                    color = Color.Black.copy(alpha = 0.62f * intensity),
                    topLeft = Offset(-canvasW * 0.50f, -canvasH * 0.50f),
                    size = Size(canvasW, canvasH),
                    cornerRadius = CornerRadius(cornerBase),
                    style = Stroke(width = 14.dp.toPx())
                )
                drawRoundRect(
                    color = Color.Black.copy(alpha = 0.34f * intensity),
                    topLeft = Offset(-canvasW * 0.48f, -canvasH * 0.48f),
                    size = Size(canvasW * 0.96f, canvasH * 0.96f),
                    cornerRadius = CornerRadius(cornerBase * 0.88f),
                    style = Stroke(width = 6.dp.toPx())
                )
                // RGB phosphor rim sheen
                drawRoundRect(
                    color = fxColor.copy(alpha = 0.30f * intensity),
                    topLeft = Offset(-canvasW * 0.47f, -canvasH * 0.47f),
                    size = Size(canvasW * 0.94f, canvasH * 0.94f),
                    cornerRadius = CornerRadius(cornerBase * 0.82f),
                    style = Stroke(width = 1.6.dp.toPx()),
                    blendMode = BlendMode.Screen
                )
                // Subtle diagonal tube glass reflection
                drawLine(
                    brush = Brush.linearGradient(
                        colors = listOf(Color.White.copy(alpha = 0.16f * intensity), Color.Transparent),
                        start = Offset(-canvasW * 0.40f, -canvasH * 0.44f),
                        end = Offset(-canvasW * 0.12f, -canvasH * 0.16f)
                    ),
                    start = Offset(-canvasW * 0.40f, -canvasH * 0.44f),
                    end = Offset(-canvasW * 0.12f, -canvasH * 0.16f),
                    strokeWidth = 10.dp.toPx(),
                    cap = StrokeCap.Round,
                    blendMode = BlendMode.Screen
                )
            }

            EffectKernel.AUDIO_SPECTRUM -> {
                val barCount = 20
                val totalW = canvasW * 0.80f
                val step = totalW / barCount
                val baseLineY = canvasH * 0.38f
                for (i in 0 until barCount) {
                    val norm = 0.22f + 0.78f * kotlin.math.abs(sin(timePhase * 3.8f + i * 0.62f))
                    val barH = norm * canvasH * (0.14f + detail * 0.22f) * intensity
                    val bx = -totalW / 2f + i * step
                    val bw = (step - 3.dp.toPx()).coerceAtLeast(2f)
                    // Main rounded gradient bar
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(Color.White.copy(alpha = 0.92f), fxColor.copy(alpha = 0.88f * intensity), secondaryFxColor.copy(alpha = 0.76f * intensity)),
                            startY = baseLineY - barH,
                            endY = baseLineY
                        ),
                        topLeft = Offset(bx + 1.5.dp.toPx(), baseLineY - barH),
                        size = Size(bw, barH),
                        cornerRadius = CornerRadius(3.dp.toPx())
                    )
                    // Subtle mirrored floor reflection
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(secondaryFxColor.copy(alpha = 0.26f * intensity), Color.Transparent),
                            startY = baseLineY + 2.dp.toPx(),
                            endY = baseLineY + barH * 0.38f
                        ),
                        topLeft = Offset(bx + 1.5.dp.toPx(), baseLineY + 2.dp.toPx()),
                        size = Size(bw, barH * 0.38f),
                        cornerRadius = CornerRadius(2.dp.toPx())
                    )
                }
            }

            EffectKernel.SPOTLIGHT_BEAM -> {
                val swayX = sin(timePhase * 0.8f) * canvasW * 0.16f
                val spread = canvasW * (0.30f + detail * 0.22f)
                val beam = Path().apply {
                    moveTo(swayX - 22.dp.toPx(), -canvasH / 2f)
                    lineTo(swayX + 22.dp.toPx(), -canvasH / 2f)
                    lineTo(spread + swayX, canvasH / 2f)
                    lineTo(-spread + swayX, canvasH / 2f)
                    close()
                }
                drawPath(
                    path = beam,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.42f * intensity),
                            fxColor.copy(alpha = 0.34f * intensity),
                            Color.Transparent
                        )
                    ),
                    blendMode = BlendMode.Screen
                )
                // Inner core shaft
                val innerBeam = Path().apply {
                    moveTo(swayX - 8.dp.toPx(), -canvasH / 2f)
                    lineTo(swayX + 8.dp.toPx(), -canvasH / 2f)
                    lineTo(spread * 0.45f + swayX, canvasH / 2f)
                    lineTo(-spread * 0.45f + swayX, canvasH / 2f)
                    close()
                }
                drawPath(
                    path = innerBeam,
                    brush = Brush.verticalGradient(
                        colors = listOf(Color.White.copy(alpha = 0.28f * intensity), Color.Transparent)
                    ),
                    blendMode = BlendMode.Screen
                )
                // Floating dust motes inside the light shaft
                for (m in 0 until 8) {
                    val mx = swayX + sin(timePhase * 1.1f + m * 2.1f) * spread * 0.35f
                    val my = -canvasH * 0.30f + ((m * 0.12f + timePhase * 0.08f) % 0.72f) * canvasH
                    drawCircle(Color.White.copy(alpha = 0.36f * intensity), radius = 1.6.dp.toPx(), center = Offset(mx, my), blendMode = BlendMode.Screen)
                }
            }

            EffectKernel.EDGE_FEATHER -> {
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.Transparent,
                            fxColor.copy(alpha = 0.75f * intensity)
                        ),
                        center = Offset.Zero,
                        radius = maxOf(canvasW, canvasH) * (0.62f - detail * 0.18f)
                    ),
                    topLeft = Offset(-canvasW / 2f, -canvasH / 2f),
                    size = Size(canvasW, canvasH)
                )
            }

            EffectKernel.ZOOM_PULSE -> {
                // Clip scale & beat-peak optical split are handled directly by EffectCompositor.
            }

            EffectKernel.SOLARIZE_INVERT -> {
                // Curve inversion handled directly via EffectCompositor ColorMatrix; keep edge vignette minimal
                if (altMode) {
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(Color.Transparent, fxColor.copy(alpha = 0.14f * intensity)),
                            center = Offset.Zero,
                            radius = maxOf(canvasW, canvasH) * 0.68f
                        ),
                        topLeft = Offset(-canvasW / 2f, -canvasH / 2f),
                        size = Size(canvasW, canvasH)
                    )
                }
            }

            EffectKernel.FROSTED_GLASS -> {
                // Multi-tap frost blur runs on clip pixels; overlay soft ice crystal frost diffusion glaze
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            fxColor.copy(alpha = 0.10f * intensity),
                            Color.White.copy(alpha = 0.18f * intensity)
                        ),
                        center = Offset.Zero,
                        radius = maxOf(canvasW, canvasH) * 0.68f
                    ),
                    topLeft = Offset(-canvasW / 2f, -canvasH / 2f),
                    size = Size(canvasW, canvasH)
                )
            }

            EffectKernel.FOG_MIST -> {
                for (layer in 0 until 3) {
                    val drift = sin(timePhase * (0.45f + layer * 0.18f) + layer * 1.9f) * canvasW * 0.14f
                    val baseY = canvasH * (0.04f + layer * 0.14f)
                    val fogPath = Path().apply {
                        moveTo(-canvasW * 0.65f + drift, canvasH * 0.55f)
                        lineTo(-canvasW * 0.65f + drift, baseY)
                        cubicTo(
                            -canvasW * 0.15f + drift, baseY - 38.dp.toPx(),
                            canvasW * 0.25f + drift, baseY + 32.dp.toPx(),
                            canvasW * 0.65f + drift, baseY - 14.dp.toPx()
                        )
                        lineTo(canvasW * 0.65f + drift, canvasH * 0.55f)
                        close()
                    }
                    drawPath(
                        path = fogPath,
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                fxColor.copy(alpha = (0.18f + layer * 0.10f) * intensity),
                                secondaryFxColor.copy(alpha = (0.28f + layer * 0.08f) * intensity)
                            ),
                            startY = baseY - 30.dp.toPx(),
                            endY = canvasH * 0.52f
                        )
                    )
                }
            }

            EffectKernel.PLASMA_WAVE -> {
                val bands = 6
                for (i in 0 until bands) {
                    val phase = timePhase * (1.0f + i * 0.15f) + i * 1.1f
                    val cy = sin(phase) * canvasH * (0.22f + detail * 0.16f)
                    val cx = cos(phase * 0.7f) * canvasW * 0.22f
                    val orbCol = if (i % 2 == 0) fxColor else secondaryFxColor
                    val rOrb = maxOf(canvasW, canvasH) * (0.42f + detail * 0.18f)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color.White.copy(alpha = (0.16f * intensity).coerceIn(0f, 0.4f)),
                                orbCol.copy(alpha = (0.38f * intensity).coerceIn(0f, 0.85f)),
                                Color.Transparent
                            ),
                            center = Offset(cx, cy),
                            radius = rOrb
                        ),
                        center = Offset(cx, cy),
                        radius = rOrb,
                        blendMode = BlendMode.Screen
                    )
                }
            }

            EffectKernel.AURORA_RIBBONS -> {
                val ribbonCount = 4
                for (i in 0 until ribbonCount) {
                    val yBase = -canvasH * 0.26f + i * canvasH * 0.15f
                    val swayA = sin(timePhase * 0.85f + i * 1.3f) * canvasH * 0.11f
                    val swayB = cos(timePhase * 0.72f + i * 1.7f) * canvasH * 0.11f
                    val ribbonPath = Path().apply {
                        moveTo(-canvasW * 0.55f, yBase)
                        cubicTo(
                            -canvasW * 0.18f, yBase + swayA,
                            canvasW * 0.18f, yBase - swayB,
                            canvasW * 0.55f, yBase + swayA * 0.4f
                        )
                    }
                    val colA = if (i % 2 == 0) fxColor else secondaryFxColor
                    val colB = if (i % 2 == 0) secondaryFxColor else fxColor
                    drawPath(
                        path = ribbonPath,
                        brush = Brush.horizontalGradient(
                            colors = listOf(
                                Color.Transparent,
                                colA.copy(alpha = 0.42f * intensity),
                                colB.copy(alpha = 0.36f * intensity),
                                Color.Transparent
                            ),
                            startX = -canvasW * 0.55f,
                            endX = canvasW * 0.55f
                        ),
                        style = Stroke(width = (canvasH * (0.14f + detail * 0.12f)), cap = StrokeCap.Round),
                        blendMode = BlendMode.Screen
                    )
                }
            }

            EffectKernel.TUNNEL_RINGS -> {
                val ringCount = (7 + (detail * 9).toInt()).coerceIn(6, 16)
                val maxR = maxOf(canvasW, canvasH) * 0.68f
                val drift = (timePhase * 0.35f) % 1f
                for (i in 0 until ringCount) {
                    val frac = ((i / ringCount.toFloat()) + drift) % 1f
                    val radius = (frac * frac * maxR).coerceAtLeast(4f)
                    val ringAlpha = (0.64f * (1f - frac * 0.55f) * intensity).coerceIn(0f, 1f)
                    val ringCol = if (i % 2 == 0) fxColor else secondaryFxColor
                    drawCircle(
                        color = ringCol.copy(alpha = ringAlpha),
                        radius = radius,
                        center = Offset(
                            sin(timePhase + i * 0.4f) * canvasW * 0.04f,
                            cos(timePhase + i * 0.4f) * canvasH * 0.04f
                        ),
                        style = Stroke(width = (1.6f + frac * 5.2f).dp.toPx()),
                        blendMode = BlendMode.Screen
                    )
                }
            }

            EffectKernel.STARFIELD_WARP -> {
                val stars = (24 + (detail * 32).toInt()).coerceIn(20, 56)
                val maxR = maxOf(canvasW, canvasH) * 0.68f
                for (i in 0 until stars) {
                    val angle = i * 2.39996f
                    val speedNorm = 0.45f + (i % 5) * 0.16f
                    val progress = ((timePhase * 0.48f * speedNorm + i * 0.13f) % 1f)
                    val r0 = progress * maxR
                    val r1 = ((progress + 0.10f + effect.paramB * 0.10f) * maxR)
                    val col = if (i % 3 == 0) secondaryFxColor else fxColor
                    val tip = Offset(cos(angle) * r1, sin(angle) * r1)
                    drawLine(
                        color = col.copy(alpha = (0.82f * progress * intensity).coerceIn(0f, 1f)),
                        start = Offset(cos(angle) * r0, sin(angle) * r0),
                        end = tip,
                        strokeWidth = (1.2f + progress * 2.4f).dp.toPx(),
                        cap = StrokeCap.Round,
                        blendMode = BlendMode.Screen
                    )
                    // Hot white star head
                    drawCircle(
                        color = Color.White.copy(alpha = (0.88f * progress * intensity).coerceIn(0f, 1f)),
                        radius = (0.8f + progress * 1.4f).dp.toPx(),
                        center = tip
                    )
                }
            }

            EffectKernel.LIQUID_MESH -> {
                val blobs = 5
                val radius = minOf(canvasW, canvasH) * (0.36f + detail * 0.24f)
                for (i in 0 until blobs) {
                    val angle = timePhase * (0.72f + i * 0.10f) + i * (2f * PI.toFloat() / blobs)
                    val bx = cos(angle) * canvasW * 0.24f
                    val by = sin(angle * 1.3f) * canvasH * 0.22f
                    val blobCol = if (i % 2 == 0) fxColor else secondaryFxColor
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.22f * intensity),
                                blobCol.copy(alpha = 0.48f * intensity),
                                Color.Transparent
                            ),
                            center = Offset(bx, by),
                            radius = radius
                        ),
                        center = Offset(bx, by),
                        radius = radius,
                        blendMode = BlendMode.Screen
                    )
                }
            }

            EffectKernel.RADIAL_CHECKER -> {
                val cellSize = (28f + (1f - detail) * 44f).dp.toPx().coerceAtLeast(16f)
                val shiftX = (timePhase * 34f) % (cellSize * 2f)
                val shiftY = (timePhase * 22f) % (cellSize * 2f)
                val cols = ((canvasW / cellSize).toInt() + 4).coerceAtMost(24)
                val rows = ((canvasH / cellSize).toInt() + 4).coerceAtMost(24)
                val startX = -canvasW / 2f - cellSize * 2f + shiftX
                val startY = -canvasH / 2f - cellSize * 2f + shiftY
                for (r in 0 until rows) {
                    for (c in 0 until cols) {
                        if ((r + c) % 2 == 0) {
                            drawRect(
                                color = fxColor.copy(alpha = 0.22f * intensity),
                                topLeft = Offset(startX + c * cellSize, startY + r * cellSize),
                                size = Size(cellSize, cellSize)
                            )
                        }
                    }
                }
            }

            EffectKernel.HOLOGRAM_SCAN -> {
                val bandCount = (7 + (detail * 10).toInt()).coerceIn(6, 17)
                val barThick = (1.5f + softness * 4.5f).dp.toPx()
                val drift = ((timePhase * 0.55f) % 1f)
                for (i in 0 until bandCount) {
                    val frac = ((i / bandCount.toFloat()) + drift) % 1f
                    val flicker = 0.45f + 0.55f * kotlin.math.abs(sin(timePhase * 4.2f + i * 1.3f))
                    val lineCol = if (i % 2 == 0) fxColor else secondaryFxColor
                    if (!altMode) {
                        val yPos = -canvasH / 2f + frac * canvasH
                        drawLine(
                            color = lineCol.copy(alpha = (0.38f * flicker * intensity).coerceIn(0f, 0.9f)),
                            start = Offset(-canvasW / 2f, yPos),
                            end = Offset(canvasW / 2f, yPos),
                            strokeWidth = barThick,
                            blendMode = BlendMode.Screen
                        )
                    } else {
                        val xPos = -canvasW / 2f + frac * canvasW
                        drawLine(
                            color = lineCol.copy(alpha = (0.36f * flicker * intensity).coerceIn(0f, 0.9f)),
                            start = Offset(xPos, -canvasH / 2f),
                            end = Offset(xPos, canvasH / 2f),
                            strokeWidth = barThick,
                            blendMode = BlendMode.Screen
                        )
                    }
                }
                // Bright rolling projection beam bar
                val sweepPos = -canvasH / 2f + ((timePhase * 0.42f) % 1f) * canvasH
                val beamH = (18f + softness * 24f).dp.toPx()
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color.Transparent, fxColor.copy(alpha = 0.34f * intensity), Color.White.copy(alpha = 0.52f * intensity), Color.Transparent),
                        startY = sweepPos - beamH * 0.5f,
                        endY = sweepPos + beamH * 0.5f
                    ),
                    topLeft = Offset(-canvasW / 2f, sweepPos - beamH * 0.5f),
                    size = Size(canvasW, beamH),
                    blendMode = BlendMode.Screen
                )
            }

            EffectKernel.WATER_RIPPLE -> {
                val ripples = (4 + (detail * 6).toInt()).coerceIn(3, 10)
                val maxR = minOf(canvasW, canvasH) * 0.58f
                val phaseLoop = (timePhase * 0.45f) % 1f
                val strokeW = (1.6f + softness * 4.2f).dp.toPx()
                val centers = if (altMode) {
                    listOf(
                        Offset(-canvasW * 0.14f, -canvasH * 0.08f),
                        Offset(canvasW * 0.14f, canvasH * 0.08f)
                    )
                } else {
                    listOf(Offset.Zero)
                }
                centers.forEachIndexed { cIdx, centerPt ->
                    val ringTint = if (cIdx == 0) fxColor else secondaryFxColor
                    for (i in 0 until ripples) {
                        val frac = ((i / ripples.toFloat()) + phaseLoop) % 1f
                        val r = (frac * maxR).coerceAtLeast(4f)
                        val fade = (1f - frac) * 0.58f * intensity
                        drawCircle(
                            color = ringTint.copy(alpha = fade.coerceIn(0f, 0.85f)),
                            radius = r,
                            center = centerPt,
                            style = Stroke(width = strokeW * (1.2f - frac * 0.55f).coerceAtLeast(0.5f)),
                            blendMode = BlendMode.Screen
                        )
                        drawCircle(
                            color = Color.White.copy(alpha = (fade * 0.55f).coerceIn(0f, 0.65f)),
                            radius = (r * 0.96f).coerceAtLeast(2f),
                            center = centerPt,
                            style = Stroke(width = (strokeW * 0.35f).coerceAtLeast(0.8f)),
                            blendMode = BlendMode.Screen
                        )
                    }
                }
            }

            EffectKernel.HEX_PIXELATE -> {
                val cellR = (14f + (1f - detail) * 28f).dp.toPx().coerceAtLeast(10f)
                val dxStep = cellR * 1.65f
                val dyStep = cellR * 1.45f
                val cols = ((canvasW / dxStep).toInt() + 2).coerceAtMost(18)
                val rows = ((canvasH / dyStep).toInt() + 2).coerceAtMost(18)
                val startX = -canvasW / 2f
                val startY = -canvasH / 2f
                for (r in 0 until rows) {
                    val xOffset = if (r % 2 == 1) dxStep * 0.5f else 0f
                    for (c in 0 until cols) {
                        val cx = startX + c * dxStep + xOffset
                        val cy = startY + r * dyStep
                        val wave = 0.5f + 0.5f * sin(timePhase + r * 0.7f + c * 0.5f)
                        val cellColor = if ((r + c) % 2 == 0) fxColor else secondaryFxColor
                        val hexPath = Path().apply {
                            for (k in 0 until 6) {
                                val a = (PI / 3.0 * k + PI / 6.0).toFloat()
                                val px = cx + cos(a) * cellR * (0.72f + (1f - softness) * 0.18f)
                                val py = cy + sin(a) * cellR * (0.72f + (1f - softness) * 0.18f)
                                if (k == 0) moveTo(px, py) else lineTo(px, py)
                            }
                            close()
                        }
                        if (altMode) {
                            drawPath(
                                path = hexPath,
                                color = cellColor.copy(alpha = (0.14f + 0.22f * wave) * intensity),
                                blendMode = BlendMode.Screen
                            )
                        } else {
                            drawPath(
                                path = hexPath,
                                color = cellColor.copy(alpha = (0.24f + 0.28f * wave) * intensity),
                                style = Stroke(width = (1.1f + softness * 1.6f).dp.toPx()),
                                blendMode = BlendMode.Screen
                            )
                        }
                    }
                }
            }

            EffectKernel.HALATION_RING -> {
                val baseR = minOf(canvasW, canvasH) * (0.28f + detail * 0.20f)
                val feather = (18f + softness * 42f).dp.toPx()
                val pulse = 0.85f + 0.15f * sin(timePhase * 1.6f)
                // Wide feathered emulsion aura
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.Transparent,
                            fxColor.copy(alpha = 0.46f * intensity * pulse),
                            secondaryFxColor.copy(alpha = 0.28f * intensity * pulse),
                            Color.Transparent
                        ),
                        center = Offset.Zero,
                        radius = baseR + feather * 1.35f
                    ),
                    radius = baseR + feather * 1.35f,
                    center = Offset.Zero
                )
                // Soft outer diffused ring
                drawCircle(
                    color = fxColor.copy(alpha = 0.30f * intensity * pulse),
                    radius = baseR * 1.04f,
                    center = Offset.Zero,
                    style = Stroke(width = (8f + softness * 10f).dp.toPx())
                )
                // Crisp inner optical ring
                drawCircle(
                    color = Color.White.copy(alpha = 0.52f * intensity * pulse),
                    radius = baseR,
                    center = Offset.Zero,
                    style = Stroke(width = (1.5f + softness * 2.5f).dp.toPx())
                )
                if (altMode) {
                    drawCircle(
                        color = secondaryFxColor.copy(alpha = 0.36f * intensity * pulse),
                        radius = baseR * 0.68f,
                        center = Offset.Zero,
                        style = Stroke(width = 1.6.dp.toPx())
                    )
                }
            }

            EffectKernel.SPARKLE_GLITTER -> {
                val count = (16 + (detail * 24).toInt()).coerceIn(14, 40)
                val flareSize = (8f + softness * 16f).dp.toPx()
                for (i in 0 until count) {
                    val normX = sin(i * 12.9898f) * 0.45f
                    val normY = cos(i * 78.233f) * 0.45f
                    val sx = normX * canvasW
                    val sy = normY * canvasH
                    val twinkle = (kotlin.math.abs(sin(timePhase * 2.4f + i * 0.9f)) * 0.8f +
                        kotlin.math.abs(cos(timePhase * 4.1f + i * 1.7f)) * 0.2f).coerceIn(0f, 1f)
                    val sLen = flareSize * (0.35f + 0.92f * twinkle)
                    val tint = if (i % 3 == 0) secondaryFxColor else fxColor
                    val alpha = (0.94f * twinkle * intensity).coerceIn(0f, 1f)
                    if (alpha < 0.04f) continue

                    // Soft radial diffraction halo
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color.White.copy(alpha = alpha * 0.65f), tint.copy(alpha = alpha * 0.42f), Color.Transparent),
                            center = Offset(sx, sy),
                            radius = sLen * 1.15f
                        ),
                        radius = sLen * 1.15f,
                        center = Offset(sx, sy)
                    )
                    // Primary tapered 4-point star
                    val armW = sLen * (if (altMode) 0.20f else 0.12f)
                    val star = Path().apply {
                        moveTo(sx, sy - sLen)
                        lineTo(sx + armW, sy - armW)
                        lineTo(sx + sLen, sy)
                        lineTo(sx + armW, sy + armW)
                        lineTo(sx, sy + sLen)
                        lineTo(sx - armW, sy + armW)
                        lineTo(sx - sLen, sy)
                        lineTo(sx - armW, sy - armW)
                        close()
                    }
                    drawPath(path = star, color = tint.copy(alpha = alpha * 0.92f))
                    // Subtle diagonal diffraction spikes for bright glints
                    if (twinkle > 0.55f) {
                        val dLen = sLen * 0.58f
                        drawLine(Color.White.copy(alpha = alpha * 0.62f), Offset(sx - dLen * 0.7f, sy - dLen * 0.7f), Offset(sx + dLen * 0.7f, sy + dLen * 0.7f), strokeWidth = 1.dp.toPx())
                        drawLine(Color.White.copy(alpha = alpha * 0.62f), Offset(sx + dLen * 0.7f, sy - dLen * 0.7f), Offset(sx - dLen * 0.7f, sy + dLen * 0.7f), strokeWidth = 1.dp.toPx())
                    }
                    drawCircle(
                        color = Color.White.copy(alpha = alpha * 0.95f),
                        radius = (1.6f + softness * 1.9f).dp.toPx() * twinkle,
                        center = Offset(sx, sy)
                    )
                }
            }

            EffectKernel.VHS_CHROMA_SHIFT -> {
                val bands = (5 + (detail * 7).toInt()).coerceIn(4, 12)
                val bandH = (canvasH * (0.025f + softness * 0.045f)).coerceAtLeast(4f)
                for (i in 0 until bands) {
                    val yFrac = ((i * 0.19f + timePhase * 0.22f) % 1f) - 0.5f
                    val yPos = yFrac * canvasH
                    val shift = sin(timePhase * 6f + i * 2.1f) * 18.dp.toPx() * intensity
                    drawRect(
                        color = fxColor.copy(alpha = 0.30f * intensity),
                        topLeft = Offset(-canvasW / 2f + shift, yPos),
                        size = Size(canvasW, bandH),
                        blendMode = BlendMode.Screen
                    )
                    drawRect(
                        color = secondaryFxColor.copy(alpha = 0.26f * intensity),
                        topLeft = Offset(-canvasW / 2f - shift, yPos + bandH * 0.38f),
                        size = Size(canvasW, bandH * 0.65f),
                        blendMode = BlendMode.Screen
                    )
                }
                val jitterY = (sin(timePhase * 11f) * 0.42f) * canvasH
                drawRect(
                    color = Color.White.copy(alpha = (if (altMode) 0.42f else 0.24f) * intensity),
                    topLeft = Offset(-canvasW / 2f, jitterY),
                    size = Size(canvasW, 2.5.dp.toPx()),
                    blendMode = BlendMode.Screen
                )
            }

            EffectKernel.TARGET_RETICLE -> {
                val rOuter = minOf(canvasW, canvasH) * (0.24f + detail * 0.18f)
                val rInner = rOuter * 0.66f
                val rotDeg = if (altMode) timePhase * 32f else timePhase * 8f
                val strokeW = (1.6f + softness * 1.8f).dp.toPx()
                // Center optical lock halo
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(fxColor.copy(alpha = 0.30f * intensity), Color.Transparent),
                        center = Offset.Zero,
                        radius = rInner * 0.65f
                    ),
                    radius = rInner * 0.65f,
                    center = Offset.Zero,
                    blendMode = BlendMode.Screen
                )
                rotate(degrees = rotDeg, pivot = Offset.Zero) {
                    for (q in 0 until 4) {
                        drawArc(
                            color = fxColor.copy(alpha = 0.72f * intensity),
                            startAngle = q * 90f + 12f,
                            sweepAngle = 52f + softness * 16f,
                            useCenter = false,
                            topLeft = Offset(-rOuter, -rOuter),
                            size = Size(rOuter * 2f, rOuter * 2f),
                            style = Stroke(width = strokeW, cap = StrokeCap.Round),
                            blendMode = BlendMode.Screen
                        )
                    }
                    val tick = 10.dp.toPx()
                    drawLine(secondaryFxColor.copy(alpha = 0.78f * intensity), Offset(-rOuter - tick, 0f), Offset(-rOuter + tick, 0f), strokeW, cap = StrokeCap.Round)
                    drawLine(secondaryFxColor.copy(alpha = 0.78f * intensity), Offset(rOuter - tick, 0f), Offset(rOuter + tick, 0f), strokeW, cap = StrokeCap.Round)
                    drawLine(secondaryFxColor.copy(alpha = 0.78f * intensity), Offset(0f, -rOuter - tick), Offset(0f, -rOuter + tick), strokeW, cap = StrokeCap.Round)
                    drawLine(secondaryFxColor.copy(alpha = 0.78f * intensity), Offset(0f, rOuter - tick), Offset(0f, rOuter + tick), strokeW, cap = StrokeCap.Round)
                }
                rotate(degrees = -rotDeg * 1.4f, pivot = Offset.Zero) {
                    for (q in 0 until 4) {
                        drawArc(
                            color = secondaryFxColor.copy(alpha = 0.56f * intensity),
                            startAngle = q * 90f + 26f,
                            sweepAngle = 36f,
                            useCenter = false,
                            topLeft = Offset(-rInner, -rInner),
                            size = Size(rInner * 2f, rInner * 2f),
                            style = Stroke(width = (strokeW * 0.7f).coerceAtLeast(1f), cap = StrokeCap.Round),
                            blendMode = BlendMode.Screen
                        )
                    }
                }
                drawCircle(Color.White.copy(alpha = 0.90f * intensity), radius = 2.6.dp.toPx(), center = Offset.Zero)
            }

            EffectKernel.FILM_BURN -> {
                val pulse = 0.75f + 0.25f * sin(timePhase * 1.6f)
                val anchorX = if (altMode) canvasW * 0.40f else -canvasW * 0.40f
                val anchorY = if (altMode) canvasH * 0.34f else -canvasH * 0.34f
                val rad = maxOf(canvasW, canvasH) * (0.52f + detail * 0.36f + softness * 0.16f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFFFFF6CC).copy(alpha = (0.72f * intensity * pulse).coerceIn(0f, 0.92f)),
                            secondaryFxColor.copy(alpha = (0.54f * intensity * pulse).coerceIn(0f, 0.85f)),
                            fxColor.copy(alpha = (0.34f * intensity * pulse).coerceIn(0f, 0.72f)),
                            Color.Transparent
                        ),
                        center = Offset(anchorX, anchorY),
                        radius = rad
                    ),
                    radius = rad,
                    center = Offset(anchorX, anchorY),
                    blendMode = BlendMode.Screen
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            fxColor.copy(alpha = (0.38f * intensity * pulse).coerceIn(0f, 0.72f)),
                            Color.Transparent
                        ),
                        center = Offset(-anchorX * 0.65f, -anchorY * 0.5f),
                        radius = rad * 0.65f
                    ),
                    radius = rad * 0.65f,
                    center = Offset(-anchorX * 0.65f, -anchorY * 0.5f),
                    blendMode = BlendMode.Screen
                )
            }

            EffectKernel.ORTON_DIFFUSION -> {
                val glowR = maxOf(canvasW, canvasH) * (0.48f + softness * 0.34f)
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.White.copy(alpha = (0.20f + detail * 0.10f) * intensity),
                            fxColor.copy(alpha = (0.26f + detail * 0.12f) * intensity),
                            secondaryFxColor.copy(alpha = 0.16f * intensity),
                            Color.Transparent
                        ),
                        center = Offset.Zero,
                        radius = glowR
                    ),
                    topLeft = Offset(-canvasW / 2f, -canvasH / 2f),
                    size = Size(canvasW, canvasH),
                    blendMode = BlendMode.Screen
                )
                if (altMode) {
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.32f * intensity)),
                            center = Offset.Zero,
                            radius = glowR * 1.1f
                        ),
                        topLeft = Offset(-canvasW / 2f, -canvasH / 2f),
                        size = Size(canvasW, canvasH)
                    )
                }
            }

            EffectKernel.VORTEX_SWIRL -> {
                val arms = (6 + (detail * 7).toInt()).coerceIn(5, 13)
                val dir = if (altMode) -1f else 1f
                val baseRot = dir * timePhase * 46f
                val maxR = minOf(canvasW, canvasH) * 0.50f
                val strokeW = (2.0f + softness * 3.2f).dp.toPx()
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color.White.copy(alpha = 0.28f * intensity), fxColor.copy(alpha = 0.18f * intensity), Color.Transparent),
                        center = Offset.Zero,
                        radius = maxR * 0.36f
                    ),
                    radius = maxR * 0.36f,
                    center = Offset.Zero,
                    blendMode = BlendMode.Screen
                )
                for (i in 0 until arms) {
                    val frac = (i + 1) / arms.toFloat()
                    val r = maxR * frac
                    val tint = if (i % 2 == 0) fxColor else secondaryFxColor
                    drawArc(
                        color = tint.copy(alpha = (0.52f * (1.1f - frac * 0.4f) * intensity).coerceIn(0f, 0.90f)),
                        startAngle = baseRot + i * 32f,
                        sweepAngle = 120f + softness * 95f,
                        useCenter = false,
                        topLeft = Offset(-r, -r),
                        size = Size(r * 2f, r * 2f),
                        style = Stroke(width = strokeW * (1.25f - frac * 0.45f).coerceAtLeast(0.6f), cap = StrokeCap.Round),
                        blendMode = BlendMode.Screen
                    )
                }
            }

            EffectKernel.COMIC_INK_DOTS -> {
                val step = (20f + (1f - detail) * 26f).dp.toPx().coerceAtLeast(14f)
                val cols = ((canvasW / step).toInt() + 1).coerceAtMost(20)
                val rows = ((canvasH / step).toInt() + 1).coerceAtMost(20)
                val startX = -canvasW / 2f + step * 0.5f
                val startY = -canvasH / 2f + step * 0.5f
                val maxDist = kotlin.math.hypot(canvasW * 0.5f, canvasH * 0.5f).coerceAtLeast(1f)
                for (r in 0 until rows) {
                    for (c in 0 until cols) {
                        val px = startX + c * step
                        val py = startY + r * step
                        val edgeFactor = (kotlin.math.hypot(px, py) / maxDist).coerceIn(0f, 1f)
                        val weight = if (altMode) (1f - edgeFactor) else edgeFactor
                        val dotR = step * (0.12f + weight * (0.28f + softness * 0.12f)) * intensity
                        val dotTint = if ((r + c) % 2 == 0) fxColor else secondaryFxColor
                        drawCircle(
                            color = dotTint.copy(alpha = (0.42f * weight * intensity).coerceIn(0f, 0.85f)),
                            radius = dotR.coerceAtLeast(1f),
                            center = Offset(px, py)
                        )
                    }
                }
            }

            EffectKernel.PRISM_BEAM -> {
                val spectral = listOf(Color(0xFFFF3366), Color(0xFFFFB833), Color(0xFF00F0FF), Color(0xFF9D4EDD), fxColor, secondaryFxColor)
                val beamCount = (4 + (detail * 3).toInt()).coerceIn(4, 7)
                val beamW = canvasW * (0.09f + softness * 0.13f)
                val baseDeg = if (altMode) -28f else 28f
                for (i in 0 until beamCount) {
                    val angle = baseDeg + (i - beamCount / 2f) * (if (altMode) 11f else 5.5f) + sin(timePhase + i) * 4f
                    val xOff = (i - beamCount / 2f) * beamW * 0.78f
                    val tint = spectral[i % spectral.size]
                    rotate(degrees = angle, pivot = Offset.Zero) {
                        drawRect(
                            brush = Brush.horizontalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    tint.copy(alpha = 0.34f * intensity),
                                    Color.White.copy(alpha = 0.24f * intensity),
                                    Color.Transparent
                                ),
                                startX = xOff - beamW / 2f,
                                endX = xOff + beamW / 2f
                            ),
                            topLeft = Offset(xOff - beamW / 2f, -canvasH),
                            size = Size(beamW, canvasH * 2f),
                            blendMode = BlendMode.Screen
                        )
                    }
                }
            }
            EffectKernel.DEPTH_3D_EXTRUDE -> {
                // Rendered geometrically via multi-slice 3D perspective extrusion in drawModulatedClipLayerContent / VideoExporter
            }
            EffectKernel.COPY_BACKGROUND -> {
                // Rendered directly behind the clip as synchronized mirrored copies in drawModulatedClipLayerContent / VideoExporter
            }
        }
    }
}
