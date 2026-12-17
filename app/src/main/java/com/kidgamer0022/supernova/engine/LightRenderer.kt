package com.kidgamer0022.supernova.engine

import android.graphics.Canvas as AndroidCanvas
import android.graphics.Color as AndroidColor
import android.graphics.LinearGradient
import android.graphics.Paint as AndroidPaint
import android.graphics.Path as AndroidPath
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.unit.dp
import com.kidgamer0022.supernova.model.LightConfig
import com.kidgamer0022.supernova.model.LightPresetStyle
import com.kidgamer0022.supernova.model.LightTransitionAnim
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.roundToLong
import kotlin.math.sin
import kotlin.math.tan

object LightRenderer {

    private data class LightAnimState(
        val alphaFactor: Float,
        val scaleFactor: Float,
        val sweepOffsetRatio: Float
    )

    fun anchorOffset(anchorIndex: Int, canvasW: Float, canvasH: Float): Offset = when (anchorIndex) {
        0 -> Offset(-0.28f * canvasW, -0.24f * canvasH)
        1 -> Offset.Zero
        2 -> Offset(0.28f * canvasW, -0.24f * canvasH)
        3 -> Offset(-0.28f * canvasW, 0.24f * canvasH)
        4 -> Offset(0f, 0.24f * canvasH)
        5 -> Offset(0.28f * canvasW, 0.24f * canvasH)
        else -> Offset.Zero
    }

    private fun evaluateAnimState(
        config: LightConfig,
        clipDurationMs: Long,
        clipLocalTimeMs: Long
    ): LightAnimState {
        val safeDur = clipDurationMs.coerceAtLeast(250L)
        val clampedLocal = clipLocalTimeMs.coerceIn(0L, safeDur)
        val transMs = (config.animDurationSec * 1000f).roundToLong()
            .coerceIn(60L, (safeDur / 2L).coerceAtLeast(80L))
        val timeSec = clampedLocal / 1000f

        var alphaMult = 1f
        var scaleMult = 1f
        var sweepRatio = 0f

        // In Transition
        if (config.inAnimation != LightTransitionAnim.NONE) {
            val rawIn = (clampedLocal.toFloat() / transMs.toFloat()).coerceIn(0f, 1f)
            val easedIn = config.curveType.evaluate(rawIn)
            when (config.inAnimation) {
                LightTransitionAnim.FADE_IN -> alphaMult *= easedIn.coerceIn(0f, 1f)
                LightTransitionAnim.ZOOM_BLOOM -> {
                    alphaMult *= easedIn.coerceIn(0f, 1f)
                    scaleMult *= (0.35f + 0.65f * easedIn).coerceIn(0.2f, 1.3f)
                }
                LightTransitionAnim.PULSE -> {
                    val pulse = 0.65f + 0.35f * sin(timeSec * config.pulseSpeed * 5f)
                    alphaMult *= (easedIn * pulse).coerceIn(0f, 1.2f)
                }
                LightTransitionAnim.FLICKER -> {
                    val flick = if (rawIn < 1f) {
                        0.35f + 0.65f * abs(sin(rawIn * 19f))
                    } else 1f
                    alphaMult *= (easedIn * flick).coerceIn(0f, 1f)
                }
                LightTransitionAnim.SWEEP -> {
                    alphaMult *= easedIn.coerceIn(0f, 1f)
                    sweepRatio += (1f - easedIn) * -0.45f
                }
                LightTransitionAnim.FADE_OUT, LightTransitionAnim.NONE -> Unit
            }
        }

        // Out Transition
        if (config.outAnimation != LightTransitionAnim.NONE) {
            val rem = (safeDur - clampedLocal).coerceAtLeast(0L)
            if (rem < transMs) {
                val rawOut = (rem.toFloat() / transMs.toFloat()).coerceIn(0f, 1f)
                val easedOut = config.curveType.evaluate(rawOut)
                when (config.outAnimation) {
                    LightTransitionAnim.FADE_OUT, LightTransitionAnim.FADE_IN -> {
                        alphaMult *= easedOut.coerceIn(0f, 1f)
                    }
                    LightTransitionAnim.ZOOM_BLOOM -> {
                        alphaMult *= easedOut.coerceIn(0f, 1f)
                        scaleMult *= (0.4f + 0.6f * easedOut).coerceIn(0.2f, 1.3f)
                    }
                    LightTransitionAnim.PULSE -> {
                        val pulse = 0.65f + 0.35f * sin(timeSec * config.pulseSpeed * 5f)
                        alphaMult *= (easedOut * pulse).coerceIn(0f, 1.2f)
                    }
                    LightTransitionAnim.FLICKER -> {
                        val flick = 0.35f + 0.65f * abs(sin((1f - rawOut) * 19f))
                        alphaMult *= (easedOut * flick).coerceIn(0f, 1f)
                    }
                    LightTransitionAnim.SWEEP -> {
                        alphaMult *= easedOut.coerceIn(0f, 1f)
                        sweepRatio += (1f - easedOut) * 0.45f
                    }
                    LightTransitionAnim.NONE -> Unit
                }
            }
        }

        if (config.pulsing) {
            val pulseWave = 0.72f + 0.28f * sin(timeSec * config.pulseSpeed * 4.0f)
            alphaMult *= pulseWave
        }

        alphaMult *= config.blendAmount.coerceIn(0f, 1f)
        return LightAnimState(
            alphaFactor = alphaMult.coerceIn(0f, 1.4f),
            scaleFactor = scaleMult.coerceIn(0.25f, 1.4f),
            sweepOffsetRatio = sweepRatio
        )
    }

    fun DrawScope.drawLightCompose(
        config: LightConfig,
        canvasW: Float,
        canvasH: Float,
        clipDurationMs: Long,
        clipLocalTimeMs: Long,
        opacityMultiplier: Float = 1f,
        densityScale: Float = 1f
    ) {
        val anim = evaluateAnimState(config, clipDurationMs, clipLocalTimeMs)
        val effAlpha = (config.intensity * anim.alphaFactor * opacityMultiplier).coerceIn(0f, 2f)
        if (effAlpha <= 0.005f) return

        val baseCol = Color(config.colorHex)
        val anchor = anchorOffset(config.positionAnchorIndex, canvasW, canvasH)
        val sweepShiftPx = anim.sweepOffsetRatio * canvasW
        val baseDim = minOf(canvasW, canvasH)
        val radiusPx = ((config.radius * 0.65f) * densityScale).coerceIn(18f, maxOf(canvasW, canvasH) * 1.4f)
        val glowNorm = config.glowAmount.coerceIn(0f, 1.5f)
        val raysNorm = config.rays.coerceIn(0f, 1.5f)
        val falloffNorm = config.falloff.coerceIn(0.08f, 1f)
        val featherStop = (0.14f + falloffNorm * 0.68f).coerceIn(0.14f, 0.88f)
        val timeSec = clipLocalTimeMs.coerceAtLeast(0L) / 1000f

        translate(left = anchor.x + sweepShiftPx, top = anchor.y) {
            scale(scale = anim.scaleFactor, pivot = Offset.Zero) {
                when (config.presetStyle) {
                    LightPresetStyle.LENS_FLARE, LightPresetStyle.STAR_LIGHT -> {
                        val isEightStar = config.presetStyle == LightPresetStyle.STAR_LIGHT
                        val haloR = radiusPx * (0.72f + glowNorm * 0.55f)
                        drawCircle(
                            brush = Brush.radialGradient(
                                0f to Color.White.copy(alpha = (0.90f * effAlpha).coerceIn(0f, 1f)),
                                0.22f to baseCol.copy(alpha = (0.68f * glowNorm * effAlpha).coerceIn(0f, 0.95f)),
                                featherStop to baseCol.copy(alpha = (0.24f * glowNorm * effAlpha).coerceIn(0f, 0.7f)),
                                1f to Color.Transparent,
                                center = Offset.Zero,
                                radius = haloR
                            ),
                            radius = haloR,
                            center = Offset.Zero
                        )
                        val spikeCount = if (isEightStar) 8 else 6
                        val spikeLen = radiusPx * (0.70f + raysNorm * 0.95f)
                        if (raysNorm > 0.03f) {
                            rotate(degrees = config.angleDegrees, pivot = Offset.Zero) {
                                // Main horizontal anamorphic streak for Lens Flare
                                if (!isEightStar) {
                                    drawRect(
                                        brush = Brush.horizontalGradient(
                                            colors = listOf(
                                                Color.Transparent,
                                                baseCol.copy(alpha = (0.52f * raysNorm * effAlpha).coerceIn(0f, 0.9f)),
                                                Color.White.copy(alpha = (0.85f * effAlpha).coerceIn(0f, 1f)),
                                                baseCol.copy(alpha = (0.52f * raysNorm * effAlpha).coerceIn(0f, 0.9f)),
                                                Color.Transparent
                                            ),
                                            startX = -spikeLen * 1.15f,
                                            endX = spikeLen * 1.15f
                                        ),
                                        topLeft = Offset(-spikeLen * 1.15f, -3.dp.toPx()),
                                        size = Size(spikeLen * 2.3f, 6.dp.toPx())
                                    )
                                }
                                for (i in 0 until spikeCount) {
                                    val ang = (i * (180f / spikeCount))
                                    val lenMult = if (i % 2 == 0) 1.0f else 0.74f
                                    val rad = Math.toRadians(ang.toDouble())
                                    val dx = (cos(rad) * spikeLen * lenMult).toFloat()
                                    val dy = (sin(rad) * spikeLen * lenMult).toFloat()
                                    drawLine(
                                        brush = Brush.linearGradient(
                                            colors = listOf(
                                                Color.Transparent,
                                                Color.White.copy(alpha = (0.78f * raysNorm * effAlpha).coerceIn(0f, 0.95f)),
                                                Color.Transparent
                                            ),
                                            start = Offset(-dx, -dy),
                                            end = Offset(dx, dy)
                                        ),
                                        start = Offset(-dx, -dy),
                                        end = Offset(dx, dy),
                                        strokeWidth = (1.6f + raysNorm * 1.8f).coerceAtLeast(1f) * densityScale,
                                        cap = StrokeCap.Round
                                    )
                                }
                            }
                        }
                    }

                    LightPresetStyle.GLOW -> {
                        val r = radiusPx * (0.75f + glowNorm * 0.65f)
                        drawCircle(
                            brush = Brush.radialGradient(
                                0f to Color.White.copy(alpha = (0.88f * effAlpha).coerceIn(0f, 1f)),
                                0.30f to baseCol.copy(alpha = (0.64f * glowNorm * effAlpha).coerceIn(0f, 0.92f)),
                                featherStop to baseCol.copy(alpha = (0.28f * effAlpha).coerceIn(0f, 0.65f)),
                                1f to Color.Transparent,
                                center = Offset.Zero,
                                radius = r
                            ),
                            radius = r,
                            center = Offset.Zero
                        )
                    }

                    LightPresetStyle.LIGHT_BEAM, LightPresetStyle.LIGHT_STREAKS -> {
                        val isMulti = config.presetStyle == LightPresetStyle.LIGHT_STREAKS
                        val count = if (isMulti) 7 else 3
                        val span = canvasW * 0.95f
                        rotate(degrees = config.angleDegrees, pivot = Offset.Zero) {
                            for (i in 0 until count) {
                                val normIdx = (i - (count - 1) / 2f)
                                val yOff = normIdx * (if (isMulti) baseDim * 0.085f else baseDim * 0.06f)
                                val thick = ((if (i == count / 2) 14f else 6f) * (0.5f + raysNorm * 0.8f) * densityScale).coerceAtLeast(2f)
                                val a = ((if (i == count / 2) 0.85f else 0.45f) * raysNorm * effAlpha).coerceIn(0f, 0.95f)
                                drawRect(
                                    brush = Brush.horizontalGradient(
                                        colors = listOf(
                                            Color.Transparent,
                                            baseCol.copy(alpha = a * 0.7f),
                                            Color.White.copy(alpha = a),
                                            baseCol.copy(alpha = a * 0.7f),
                                            Color.Transparent
                                        ),
                                        startX = -span * 0.55f,
                                        endX = span * 0.55f
                                    ),
                                    topLeft = Offset(-span * 0.55f, yOff - thick / 2f),
                                    size = Size(span * 1.1f, thick)
                                )
                            }
                            if (glowNorm > 0.1f) {
                                drawCircle(
                                    brush = Brush.radialGradient(
                                        colors = listOf(
                                            baseCol.copy(alpha = (0.38f * glowNorm * effAlpha).coerceIn(0f, 0.8f)),
                                            Color.Transparent
                                        ),
                                        center = Offset.Zero,
                                        radius = radiusPx * 0.7f
                                    ),
                                    radius = radiusPx * 0.7f,
                                    center = Offset.Zero
                                )
                            }
                        }
                    }

                    LightPresetStyle.LENS_FLARE_2 -> {
                        val rad = Math.toRadians((config.angleDegrees + 38f).toDouble())
                        val ux = cos(rad).toFloat()
                        val uy = sin(rad).toFloat()
                        val steps = floatArrayOf(-0.42f, -0.18f, 0f, 0.22f, 0.46f)
                        val sizes = floatArrayOf(0.24f, 0.16f, 0.42f, 0.18f, 0.28f)
                        steps.forEachIndexed { idx, s ->
                            val cx = ux * radiusPx * 1.4f * s
                            val cy = uy * radiusPx * 1.4f * s
                            val orbR = radiusPx * sizes[idx]
                            val orbCol = if (idx % 2 == 0) Color.White else baseCol
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        orbCol.copy(alpha = (0.62f * effAlpha).coerceIn(0f, 0.9f)),
                                        baseCol.copy(alpha = (0.28f * effAlpha).coerceIn(0f, 0.7f)),
                                        Color.Transparent
                                    ),
                                    center = Offset(cx, cy),
                                    radius = orbR
                                ),
                                radius = orbR,
                                center = Offset(cx, cy)
                            )
                        }
                    }

                    LightPresetStyle.SPOTLIGHT, LightPresetStyle.STAGE_LIGHT -> {
                        val isStage = config.presetStyle == LightPresetStyle.STAGE_LIGHT
                        val origin = if (isStage) Offset(canvasW * 0.14f, -canvasH * 0.34f) else Offset(0f, -canvasH * 0.34f)
                        val beamLen = maxOf(canvasW, canvasH) * (0.72f + falloffNorm * 0.25f)
                        val halfSpreadRad = Math.toRadians((config.coneSpreadDegrees * 0.45f).toDouble().coerceIn(8.0, 68.0))
                        val halfEndW = (beamLen * tan(halfSpreadRad)).toFloat()
                        val rotDeg = if (isStage) (config.angleDegrees.takeIf { it != 0f } ?: 122f) else 90f
                        translate(left = origin.x, top = origin.y) {
                            rotate(degrees = rotDeg, pivot = Offset.Zero) {
                                val beamPath = Path().apply {
                                    moveTo(0f, 0f)
                                    lineTo(beamLen, -halfEndW)
                                    lineTo(beamLen, halfEndW)
                                    close()
                                }
                                drawPath(
                                    path = beamPath,
                                    brush = Brush.linearGradient(
                                        0f to Color.White.copy(alpha = (0.78f * effAlpha).coerceIn(0f, 0.95f)),
                                        featherStop to baseCol.copy(alpha = (0.38f * glowNorm * effAlpha).coerceIn(0f, 0.85f)),
                                        1f to Color.Transparent,
                                        start = Offset.Zero,
                                        end = Offset(beamLen, 0f)
                                    )
                                )
                                drawCircle(
                                    color = Color.White.copy(alpha = (0.88f * effAlpha).coerceIn(0f, 1f)),
                                    radius = (10f * densityScale).coerceAtLeast(4f),
                                    center = Offset.Zero
                                )
                            }
                        }
                    }

                    LightPresetStyle.LIGHT_RAYS -> {
                        val rayCount = (5 + (raysNorm * 5).toInt()).coerceIn(4, 10)
                        val topY = -canvasH * 0.42f
                        val botY = canvasH * 0.42f
                        for (i in 0 until rayCount) {
                            val frac = if (rayCount == 1) 0f else (i / (rayCount - 1).toFloat()) * 2f - 1f
                            val topX = frac * canvasW * 0.14f
                            val botX = frac * canvasW * 0.48f
                            val rayW = (baseDim * (0.04f + 0.03f * ((i + 1) % 2))).coerceAtLeast(4f)
                            val p = Path().apply {
                                moveTo(topX - rayW * 0.35f, topY)
                                lineTo(topX + rayW * 0.35f, topY)
                                lineTo(botX + rayW, botY)
                                lineTo(botX - rayW, botY)
                                close()
                            }
                            drawPath(
                                path = p,
                                brush = Brush.verticalGradient(
                                    0f to Color.White.copy(alpha = (0.68f * raysNorm * effAlpha).coerceIn(0f, 0.9f)),
                                    featherStop to baseCol.copy(alpha = (0.30f * effAlpha).coerceIn(0f, 0.75f)),
                                    1f to Color.Transparent,
                                    startY = topY,
                                    endY = botY
                                )
                            )
                        }
                    }

                    LightPresetStyle.LIGHT_HAZE -> {
                        val clouds = listOf(
                            Offset(-canvasW * 0.16f, -canvasH * 0.06f) to 0.56f,
                            Offset(canvasW * 0.18f, canvasH * 0.08f) to 0.52f,
                            Offset(0f, 0f) to 0.64f
                        )
                        clouds.forEach { (pt, scaleR) ->
                            val r = maxOf(canvasW, canvasH) * scaleR
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        baseCol.copy(alpha = (0.32f * glowNorm * effAlpha).coerceIn(0f, 0.75f)),
                                        Color.Transparent
                                    ),
                                    center = pt,
                                    radius = r
                                ),
                                radius = r,
                                center = pt
                            )
                        }
                    }

                    LightPresetStyle.AMBIENT_LIGHT -> {
                        val centerPt = Offset(0f, canvasH * 0.36f)
                        val r = maxOf(canvasW, canvasH) * 0.75f
                        drawRect(
                            brush = Brush.radialGradient(
                                0f to Color.White.copy(alpha = (0.72f * effAlpha).coerceIn(0f, 0.95f)),
                                0.32f to baseCol.copy(alpha = (0.45f * glowNorm * effAlpha).coerceIn(0f, 0.85f)),
                                1f to Color.Transparent,
                                center = centerPt,
                                radius = r
                            ),
                            topLeft = Offset(-canvasW / 2f, -canvasH / 2f),
                            size = Size(canvasW, canvasH)
                        )
                    }

                    LightPresetStyle.LIGHT_RING -> {
                        val rx = baseDim * 0.34f
                        val ry = baseDim * 0.14f
                        drawOval(
                            color = baseCol.copy(alpha = (0.35f * glowNorm * effAlpha).coerceIn(0f, 0.85f)),
                            topLeft = Offset(-rx, -ry),
                            size = Size(rx * 2f, ry * 2f),
                            style = Stroke(width = (14f * densityScale * (0.5f + glowNorm * 0.7f)).coerceAtLeast(4f))
                        )
                        drawOval(
                            color = Color.White.copy(alpha = (0.90f * effAlpha).coerceIn(0f, 1f)),
                            topLeft = Offset(-rx, -ry),
                            size = Size(rx * 2f, ry * 2f),
                            style = Stroke(width = (4.5f * densityScale).coerceAtLeast(2f))
                        )
                    }

                    LightPresetStyle.CIRCLE_LIGHT -> {
                        val r = baseDim * 0.28f
                        drawCircle(
                            color = baseCol.copy(alpha = (0.36f * glowNorm * effAlpha).coerceIn(0f, 0.85f)),
                            radius = r,
                            center = Offset.Zero,
                            style = Stroke(width = (12f * densityScale).coerceAtLeast(4f))
                        )
                        drawCircle(
                            color = Color.White.copy(alpha = (0.92f * effAlpha).coerceIn(0f, 1f)),
                            radius = r,
                            center = Offset.Zero,
                            style = Stroke(width = (3.5f * densityScale).coerceAtLeast(1.8f))
                        )
                    }

                    LightPresetStyle.HEART_LIGHT -> {
                        val s = baseDim * 0.28f
                        val heart = buildHeartPath(s)
                        drawPath(
                            path = heart,
                            color = baseCol.copy(alpha = (0.38f * glowNorm * effAlpha).coerceIn(0f, 0.85f)),
                            style = Stroke(width = (12f * densityScale).coerceAtLeast(4f), cap = StrokeCap.Round, join = StrokeJoin.Round)
                        )
                        drawPath(
                            path = heart,
                            color = Color.White.copy(alpha = (0.92f * effAlpha).coerceIn(0f, 1f)),
                            style = Stroke(width = (3.5f * densityScale).coerceAtLeast(1.8f), cap = StrokeCap.Round, join = StrokeJoin.Round)
                        )
                    }

                    LightPresetStyle.STAR_NEON -> {
                        val star = buildStarPath(outerR = baseDim * 0.30f, innerR = baseDim * 0.13f, points = 5)
                        drawPath(
                            path = star,
                            color = baseCol.copy(alpha = (0.40f * glowNorm * effAlpha).coerceIn(0f, 0.85f)),
                            style = Stroke(width = (12f * densityScale).coerceAtLeast(4f), cap = StrokeCap.Round, join = StrokeJoin.Round)
                        )
                        drawPath(
                            path = star,
                            color = Color.White.copy(alpha = (0.92f * effAlpha).coerceIn(0f, 1f)),
                            style = Stroke(width = (3.5f * densityScale).coerceAtLeast(1.8f), cap = StrokeCap.Round, join = StrokeJoin.Round)
                        )
                    }

                    LightPresetStyle.FRAME_LIGHT -> {
                        val fw = canvasW * 0.56f
                        val fh = canvasH * 0.44f
                        drawRoundRect(
                            color = baseCol.copy(alpha = (0.38f * glowNorm * effAlpha).coerceIn(0f, 0.85f)),
                            topLeft = Offset(-fw / 2f, -fh / 2f),
                            size = Size(fw, fh),
                            cornerRadius = CornerRadius(4f * densityScale),
                            style = Stroke(width = (12f * densityScale).coerceAtLeast(4f))
                        )
                        drawRoundRect(
                            color = Color.White.copy(alpha = (0.92f * effAlpha).coerceIn(0f, 1f)),
                            topLeft = Offset(-fw / 2f, -fh / 2f),
                            size = Size(fw, fh),
                            cornerRadius = CornerRadius(4f * densityScale),
                            style = Stroke(width = (3.5f * densityScale).coerceAtLeast(1.8f))
                        )
                    }

                    LightPresetStyle.SPARKLES, LightPresetStyle.LIGHT_PARTICLES -> {
                        val isSparkle = config.presetStyle == LightPresetStyle.SPARKLES
                        val count = if (isSparkle) 24 else 18
                        for (i in 0 until count) {
                            val angle = i * 2.39996f + timeSec * (if (isSparkle) 0.25f else 0.18f)
                            val radial = (0.12f + ((i * 37) % 100) / 115f) * minOf(canvasW, canvasH) * 0.46f
                            val px = cos(angle) * radial * (canvasW / maxOf(1f, minOf(canvasW, canvasH))) * 0.72f
                            val py = sin(angle) * radial
                            val twinkle = 0.55f + 0.45f * sin(timeSec * 3.5f + i * 1.1f)
                            val ptAlpha = (twinkle * effAlpha).coerceIn(0f, 1f)
                            val ptR = ((if (i % 4 == 0) 5.5f else 2.6f) * densityScale).coerceAtLeast(1.5f)
                            drawCircle(
                                color = Color.White.copy(alpha = ptAlpha),
                                radius = ptR,
                                center = Offset(px, py)
                            )
                            if (isSparkle && i % 3 == 0) {
                                val arm = ptR * 3.0f
                                drawLine(
                                    color = baseCol.copy(alpha = ptAlpha * 0.85f),
                                    start = Offset(px - arm, py),
                                    end = Offset(px + arm, py),
                                    strokeWidth = (1.4f * densityScale).coerceAtLeast(1f)
                                )
                                drawLine(
                                    color = baseCol.copy(alpha = ptAlpha * 0.85f),
                                    start = Offset(px, py - arm),
                                    end = Offset(px, py + arm),
                                    strokeWidth = (1.4f * densityScale).coerceAtLeast(1f)
                                )
                            }
                        }
                    }

                    LightPresetStyle.BOKEH -> {
                        val orbs = 11
                        for (i in 0 until orbs) {
                            val ang = i * 2.15f + timeSec * 0.12f
                            val dist = (0.14f + (i % 5) * 0.14f) * baseDim * 0.52f
                            val cx = cos(ang) * dist * 1.15f
                            val cy = sin(ang) * dist
                            val orbR = baseDim * (0.08f + (i % 3) * 0.045f)
                            val orbAlpha = ((0.22f + (i % 4) * 0.10f) * effAlpha).coerceIn(0f, 0.85f)
                            drawCircle(
                                color = (if (i % 2 == 0) Color.White else baseCol).copy(alpha = orbAlpha),
                                radius = orbR,
                                center = Offset(cx, cy)
                            )
                        }
                    }

                    LightPresetStyle.VIGNETTE -> {
                        val maxR = maxOf(canvasW, canvasH) * 0.65f
                        drawRect(
                            brush = Brush.radialGradient(
                                0f to Color.White.copy(alpha = (0.55f * glowNorm * effAlpha).coerceIn(0f, 0.85f)),
                                0.35f to baseCol.copy(alpha = (0.28f * effAlpha).coerceIn(0f, 0.65f)),
                                0.85f to Color.Transparent,
                                center = Offset.Zero,
                                radius = maxR
                            ),
                            topLeft = Offset(-canvasW / 2f, -canvasH / 2f),
                            size = Size(canvasW, canvasH)
                        )
                    }
                }
            }
        }
    }

    fun drawLightAndroidCanvas(
        canvas: AndroidCanvas,
        config: LightConfig,
        canvasW: Float,
        canvasH: Float,
        scaleRef: Float,
        opacity: Float,
        clipDurationMs: Long,
        clipLocalTimeMs: Long
    ) {
        val anim = evaluateAnimState(config, clipDurationMs, clipLocalTimeMs)
        val effAlpha = (config.intensity * anim.alphaFactor * opacity).coerceIn(0f, 2f)
        if (effAlpha <= 0.005f) return

        val cInt = config.colorHex.toInt()
        val rCol = AndroidColor.red(cInt)
        val gCol = AndroidColor.green(cInt)
        val bCol = AndroidColor.blue(cInt)
        val anchor = anchorOffset(config.positionAnchorIndex, canvasW, canvasH)
        val sweepShiftPx = anim.sweepOffsetRatio * canvasW
        val baseDim = min(canvasW, canvasH)
        val radiusPx = (config.radius * 0.65f * scaleRef).coerceAtLeast(24f)
        val glowNorm = config.glowAmount.coerceIn(0f, 1.5f)
        val raysNorm = config.rays.coerceIn(0f, 1.5f)
        val falloffNorm = config.falloff.coerceIn(0.08f, 1f)
        val featherStop = (0.14f + falloffNorm * 0.68f).coerceIn(0.14f, 0.88f)
        val timeSec = clipLocalTimeMs.coerceAtLeast(0L) / 1000f

        fun argb(alphaFrac: Float, r: Int = rCol, g: Int = gCol, b: Int = bCol): Int {
            val a = (alphaFrac * 255f).roundToInt().coerceIn(0, 250)
            return AndroidColor.argb(a, r, g, b)
        }

        canvas.save()
        canvas.translate(anchor.x + sweepShiftPx, anchor.y)
        canvas.scale(anim.scaleFactor, anim.scaleFactor)

        when (config.presetStyle) {
            LightPresetStyle.LENS_FLARE, LightPresetStyle.STAR_LIGHT -> {
                val isEightStar = config.presetStyle == LightPresetStyle.STAR_LIGHT
                val haloR = radiusPx * (0.72f + glowNorm * 0.55f)
                val p = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
                    shader = RadialGradient(
                        0f, 0f, haloR,
                        intArrayOf(argb(0.90f * effAlpha, 255, 255, 255), argb(0.68f * glowNorm * effAlpha), AndroidColor.TRANSPARENT),
                        floatArrayOf(0f, featherStop, 1f),
                        Shader.TileMode.CLAMP
                    )
                }
                canvas.drawCircle(0f, 0f, haloR, p)
                if (raysNorm > 0.03f) {
                    canvas.save()
                    canvas.rotate(config.angleDegrees)
                    val spikeCount = if (isEightStar) 8 else 6
                    val spikeLen = radiusPx * (0.70f + raysNorm * 0.95f)
                    val lp = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
                        strokeCap = AndroidPaint.Cap.ROUND
                        strokeWidth = (2.2f * scaleRef).coerceAtLeast(1.5f)
                    }
                    for (i in 0 until spikeCount) {
                        val rad = Math.toRadians((i * (180f / spikeCount)).toDouble())
                        val lenM = if (i % 2 == 0) 1f else 0.74f
                        val dx = (cos(rad) * spikeLen * lenM).toFloat()
                        val dy = (sin(rad) * spikeLen * lenM).toFloat()
                        lp.shader = LinearGradient(
                            -dx, -dy, dx, dy,
                            intArrayOf(AndroidColor.TRANSPARENT, argb(0.80f * raysNorm * effAlpha, 255, 255, 255), AndroidColor.TRANSPARENT),
                            null, Shader.TileMode.CLAMP
                        )
                        canvas.drawLine(-dx, -dy, dx, dy, lp)
                    }
                    canvas.restore()
                }
            }

            LightPresetStyle.GLOW, LightPresetStyle.VIGNETTE, LightPresetStyle.LIGHT_HAZE, LightPresetStyle.AMBIENT_LIGHT -> {
                val r = max(canvasW, canvasH) * 0.65f
                val cy = if (config.presetStyle == LightPresetStyle.AMBIENT_LIGHT) canvasH * 0.36f else 0f
                val p = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
                    shader = RadialGradient(
                        0f, cy, r,
                        intArrayOf(argb(0.75f * glowNorm * effAlpha, 255, 255, 255), argb(0.45f * effAlpha), AndroidColor.TRANSPARENT),
                        floatArrayOf(0f, featherStop, 1f),
                        Shader.TileMode.CLAMP
                    )
                }
                canvas.drawRect(-canvasW / 2f, -canvasH / 2f, canvasW / 2f, canvasH / 2f, p)
            }

            LightPresetStyle.LIGHT_BEAM, LightPresetStyle.LIGHT_STREAKS -> {
                val isMulti = config.presetStyle == LightPresetStyle.LIGHT_STREAKS
                val count = if (isMulti) 7 else 3
                val span = canvasW * 0.95f
                canvas.save()
                canvas.rotate(config.angleDegrees)
                for (i in 0 until count) {
                    val yOff = (i - (count - 1) / 2f) * (if (isMulti) baseDim * 0.085f else baseDim * 0.06f)
                    val thick = ((if (i == count / 2) 14f else 6f) * scaleRef).coerceAtLeast(2f)
                    val p = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
                        shader = LinearGradient(
                            -span * 0.55f, yOff, span * 0.55f, yOff,
                            intArrayOf(AndroidColor.TRANSPARENT, argb(0.75f * raysNorm * effAlpha, 255, 255, 255), AndroidColor.TRANSPARENT),
                            null, Shader.TileMode.CLAMP
                        )
                    }
                    canvas.drawRect(-span * 0.55f, yOff - thick / 2f, span * 0.55f, yOff + thick / 2f, p)
                }
                canvas.restore()
            }

            LightPresetStyle.SPOTLIGHT, LightPresetStyle.STAGE_LIGHT -> {
                val originX = if (config.presetStyle == LightPresetStyle.STAGE_LIGHT) canvasW * 0.14f else 0f
                val originY = -canvasH * 0.34f
                val beamLen = max(canvasW, canvasH) * 0.85f
                val halfEndW = (beamLen * tan(Math.toRadians((config.coneSpreadDegrees * 0.45f).toDouble().coerceIn(8.0, 68.0)))).toFloat()
                canvas.save()
                canvas.translate(originX, originY)
                canvas.rotate(if (config.presetStyle == LightPresetStyle.STAGE_LIGHT) (config.angleDegrees.takeIf { it != 0f } ?: 122f) else 90f)
                val path = AndroidPath().apply {
                    moveTo(0f, 0f)
                    lineTo(beamLen, -halfEndW)
                    lineTo(beamLen, halfEndW)
                    close()
                }
                val p = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
                    shader = LinearGradient(
                        0f, 0f, beamLen, 0f,
                        intArrayOf(argb(0.78f * effAlpha, 255, 255, 255), argb(0.38f * glowNorm * effAlpha), AndroidColor.TRANSPARENT),
                        floatArrayOf(0f, featherStop, 1f),
                        Shader.TileMode.CLAMP
                    )
                }
                canvas.drawPath(path, p)
                canvas.restore()
            }

            LightPresetStyle.LIGHT_RAYS -> {
                val rayCount = (5 + (raysNorm * 5).toInt()).coerceIn(4, 10)
                val topY = -canvasH * 0.42f
                val botY = canvasH * 0.42f
                for (i in 0 until rayCount) {
                    val frac = if (rayCount == 1) 0f else (i / (rayCount - 1).toFloat()) * 2f - 1f
                    val topX = frac * canvasW * 0.14f
                    val botX = frac * canvasW * 0.48f
                    val rayW = (baseDim * 0.05f).coerceAtLeast(4f)
                    val path = AndroidPath().apply {
                        moveTo(topX - rayW * 0.35f, topY)
                        lineTo(topX + rayW * 0.35f, topY)
                        lineTo(botX + rayW, botY)
                        lineTo(botX - rayW, botY)
                        close()
                    }
                    val p = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
                        shader = LinearGradient(
                            0f, topY, 0f, botY,
                            intArrayOf(argb(0.68f * raysNorm * effAlpha, 255, 255, 255), argb(0.30f * effAlpha), AndroidColor.TRANSPARENT),
                            floatArrayOf(0f, featherStop, 1f),
                            Shader.TileMode.CLAMP
                        )
                    }
                    canvas.drawPath(path, p)
                }
            }

            LightPresetStyle.LENS_FLARE_2 -> {
                val rad = Math.toRadians((config.angleDegrees + 38f).toDouble())
                val ux = cos(rad).toFloat()
                val uy = sin(rad).toFloat()
                val steps = floatArrayOf(-0.42f, -0.18f, 0f, 0.22f, 0.46f)
                val sizes = floatArrayOf(0.24f, 0.16f, 0.42f, 0.18f, 0.28f)
                steps.forEachIndexed { idx, s ->
                    val cx = ux * radiusPx * 1.4f * s
                    val cy = uy * radiusPx * 1.4f * s
                    val orbR = radiusPx * sizes[idx]
                    val p = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
                        shader = RadialGradient(
                            cx, cy, orbR,
                            intArrayOf(argb(0.65f * effAlpha, 255, 255, 255), argb(0.28f * effAlpha), AndroidColor.TRANSPARENT),
                            null, Shader.TileMode.CLAMP
                        )
                    }
                    canvas.drawCircle(cx, cy, orbR, p)
                }
            }

            LightPresetStyle.LIGHT_RING, LightPresetStyle.CIRCLE_LIGHT,
            LightPresetStyle.HEART_LIGHT, LightPresetStyle.STAR_NEON, LightPresetStyle.FRAME_LIGHT -> {
                val glowP = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
                    style = AndroidPaint.Style.STROKE
                    strokeWidth = (12f * scaleRef).coerceAtLeast(4f)
                    color = argb(0.38f * glowNorm * effAlpha)
                    strokeCap = AndroidPaint.Cap.ROUND
                    strokeJoin = AndroidPaint.Join.ROUND
                }
                val coreP = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
                    style = AndroidPaint.Style.STROKE
                    strokeWidth = (3.5f * scaleRef).coerceAtLeast(2f)
                    color = argb(0.92f * effAlpha, 255, 255, 255)
                    strokeCap = AndroidPaint.Cap.ROUND
                    strokeJoin = AndroidPaint.Join.ROUND
                }
                when (config.presetStyle) {
                    LightPresetStyle.LIGHT_RING -> {
                        val rect = RectF(-baseDim * 0.34f, -baseDim * 0.14f, baseDim * 0.34f, baseDim * 0.14f)
                        canvas.drawOval(rect, glowP)
                        canvas.drawOval(rect, coreP)
                    }
                    LightPresetStyle.CIRCLE_LIGHT -> {
                        canvas.drawCircle(0f, 0f, baseDim * 0.28f, glowP)
                        canvas.drawCircle(0f, 0f, baseDim * 0.28f, coreP)
                    }
                    LightPresetStyle.FRAME_LIGHT -> {
                        val rect = RectF(-canvasW * 0.28f, -canvasH * 0.22f, canvasW * 0.28f, canvasH * 0.22f)
                        canvas.drawRoundRect(rect, 4f * scaleRef, 4f * scaleRef, glowP)
                        canvas.drawRoundRect(rect, 4f * scaleRef, 4f * scaleRef, coreP)
                    }
                    LightPresetStyle.HEART_LIGHT -> {
                        val p = buildHeartAndroidPath(baseDim * 0.28f)
                        canvas.drawPath(p, glowP)
                        canvas.drawPath(p, coreP)
                    }
                    else -> {
                        val p = buildStarAndroidPath(baseDim * 0.30f, baseDim * 0.13f, 5)
                        canvas.drawPath(p, glowP)
                        canvas.drawPath(p, coreP)
                    }
                }
            }

            LightPresetStyle.SPARKLES, LightPresetStyle.LIGHT_PARTICLES -> {
                val p = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply { style = AndroidPaint.Style.FILL }
                val count = if (config.presetStyle == LightPresetStyle.SPARKLES) 24 else 18
                for (i in 0 until count) {
                    val ang = i * 2.39996f + timeSec * 0.2f
                    val radial = (0.12f + ((i * 37) % 100) / 115f) * baseDim * 0.46f
                    val px = cos(ang) * radial
                    val py = sin(ang) * radial
                    val tw = 0.55f + 0.45f * sin(timeSec * 3.5f + i)
                    p.color = argb(tw * effAlpha, 255, 255, 255)
                    canvas.drawCircle(px, py, (3.2f * scaleRef).coerceAtLeast(1.5f), p)
                }
            }

            LightPresetStyle.BOKEH -> {
                val p = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply { style = AndroidPaint.Style.FILL }
                for (i in 0 until 11) {
                    val ang = i * 2.15f + timeSec * 0.12f
                    val dist = (0.14f + (i % 5) * 0.14f) * baseDim * 0.52f
                    val cx = cos(ang) * dist
                    val cy = sin(ang) * dist
                    val orbR = baseDim * (0.08f + (i % 3) * 0.045f)
                    p.color = if (i % 2 == 0) argb(0.32f * effAlpha, 255, 255, 255) else argb(0.28f * effAlpha)
                    canvas.drawCircle(cx, cy, orbR, p)
                }
            }
        }

        canvas.restore()
    }

    private fun buildHeartPath(size: Float): Path {
        val w = size
        val h = size
        return Path().apply {
            moveTo(0f, h * 0.65f)
            cubicTo(-w * 1.15f, -h * 0.05f, -w * 0.58f, -h * 0.92f, 0f, -h * 0.34f)
            cubicTo(w * 0.58f, -h * 0.92f, w * 1.15f, -h * 0.05f, 0f, h * 0.65f)
            close()
        }
    }

    private fun buildHeartAndroidPath(size: Float): AndroidPath {
        val w = size
        val h = size
        return AndroidPath().apply {
            moveTo(0f, h * 0.65f)
            cubicTo(-w * 1.15f, -h * 0.05f, -w * 0.58f, -h * 0.92f, 0f, -h * 0.34f)
            cubicTo(w * 0.58f, -h * 0.92f, w * 1.15f, -h * 0.05f, 0f, h * 0.65f)
            close()
        }
    }

    private fun buildStarPath(outerR: Float, innerR: Float, points: Int): Path {
        val step = PI / points
        val startAngle = -PI / 2.0
        return Path().apply {
            for (i in 0 until points * 2) {
                val r = if (i % 2 == 0) outerR else innerR
                val a = startAngle + i * step
                val x = (cos(a) * r).toFloat()
                val y = (sin(a) * r).toFloat()
                if (i == 0) moveTo(x, y) else lineTo(x, y)
            }
            close()
        }
    }

    private fun buildStarAndroidPath(outerR: Float, innerR: Float, points: Int): AndroidPath {
        val step = PI / points
        val startAngle = -PI / 2.0
        return AndroidPath().apply {
            for (i in 0 until points * 2) {
                val r = if (i % 2 == 0) outerR else innerR
                val a = startAngle + i * step
                val x = (cos(a) * r).toFloat()
                val y = (sin(a) * r).toFloat()
                if (i == 0) moveTo(x, y) else lineTo(x, y)
            }
            close()
        }
    }
}
