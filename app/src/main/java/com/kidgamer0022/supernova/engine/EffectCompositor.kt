package com.kidgamer0022.supernova.engine

import com.kidgamer0022.supernova.model.EffectKernel
import com.kidgamer0022.supernova.model.VideoEffect
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin

data class GlitchSliceSpec(
    val topFraction: Float,
    val bottomFraction: Float,
    val shiftPx: Float
)

data class MotionBlurPassSpec(
    val angleRad: Float,
    val distancePx: Float
)

data class Depth3dModulationSpec(
    val tiltXDeg: Float,
    val tiltYDeg: Float,
    val extrusion: Float,
    val slices: Int,
    val perspective: Float,
    val shadowStrength: Float,
    val rimLight: Float,
    val primaryColorHex: Long,
    val sideColorHex: Long,
    val wireBevel: Boolean,
    val intensity: Float,
    val animPhaseRad: Float
)

data class CopyBgInstanceSpec(
    val offsetX: Float,
    val offsetY: Float,
    val scaleX: Float,
    val scaleY: Float,
    val rotationDeg: Float,
    val alphaMultiplier: Float,
    val mirrorIndex: Int
)

data class CopyBackgroundModulationSpec(
    val instances: List<CopyBgInstanceSpec>,
    val primaryColorHex: Long,
    val secondaryColorHex: Long,
    val tintMix: Float,
    val intensity: Float
)

data class MirrorModulationSpec(
    val isKaleidoscope: Boolean,
    val folds: Int,
    val vertical: Boolean,
    val quadSplit: Boolean,
    val rotationDeg: Float,
    val seamGlow: Float,
    val seamColorHex: Long,
    val intensity: Float
)

data class MeshWarpSpec(
    val waveAmpFrac: Float = 0f,
    val waveFreq: Float = 2f,
    val wavePhase: Float = 0f,
    val verticalWave: Boolean = false,
    val rippleAmpFrac: Float = 0f,
    val rippleFreq: Float = 2f,
    val ripplePhase: Float = 0f,
    val lensStrength: Float = 0f,
    val vortexTwistDeg: Float = 0f
) {
    val isActive: Boolean
        get() = abs(waveAmpFrac) > 0.0005f ||
            abs(rippleAmpFrac) > 0.0005f ||
            abs(lensStrength) > 0.001f ||
            abs(vortexTwistDeg) > 0.2f
}

data class EdgeGlowSpec(
    val mode: EffectKernel,
    val colorHex: Long,
    val secondaryColorHex: Long,
    val intensity: Float,
    val detail: Float,
    val softness: Float,
    val alt: Boolean
)

data class EffectClipModulation(
    val offsetX: Float = 0f,
    val offsetY: Float = 0f,
    val scaleXMult: Float = 1f,
    val scaleYMult: Float = 1f,
    val rotationDeg: Float = 0f,
    val skewXDeg: Float = 0f,
    val blurPassRadiusPx: Float = 0f,
    val blurKernelMode: EffectKernel? = null,
    val tiltShiftCenterFrac: Float = 0.5f,
    val tiltShiftHalfBandFrac: Float = 0.20f,
    val frostedGlassSheen: Float = 0f,
    val bloomIntensity: Float = 0f,
    val bloomRadiusPx: Float = 0f,
    val bloomColorHex: Long = 0xFFFFFFFFL,
    val bloomTintMix: Float = 0f,
    val motionBlurAngleRad: Float = 0f,
    val motionBlurDistancePx: Float = 0f,
    val motionBlurPasses: List<MotionBlurPassSpec> = emptyList(),
    val radialBlurZoomStrength: Float = 0f,
    val rgbSplitPx: Float = 0f,
    val rgbSplitAngleRad: Float = 0f,
    val rgbSplitPrimaryHex: Long = 0xFF00E5FFL,
    val rgbSplitSecondaryHex: Long = 0xFFFF2E63L,
    val rgbSplitTriChannel: Boolean = false,
    val glitchSlices: List<GlitchSliceSpec> = emptyList(),
    val mirrorSpec: MirrorModulationSpec? = null,
    val pixelateBlockPx: Float = 0f,
    val meshWarp: MeshWarpSpec? = null,
    val edgeGlow: EdgeGlowSpec? = null,
    val depth3d: Depth3dModulationSpec? = null,
    val copyBackground: CopyBackgroundModulationSpec? = null,
    val combinedColorMatrix: FloatArray? = null
) {
    val hasTransformModulation: Boolean
        get() = abs(offsetX) > 0.01f ||
            abs(offsetY) > 0.01f ||
            abs(scaleXMult - 1f) > 0.001f ||
            abs(scaleYMult - 1f) > 0.001f ||
            abs(rotationDeg) > 0.01f ||
            abs(skewXDeg) > 0.01f
}

/**
 * Pure optical & geometric modulation evaluator shared across the live preview Canvas
 * and [VideoExporter]. Transforms and filters clips directly rather than relying solely
 * on flat overlay shapes.
 */
object EffectCompositor {

    fun evaluateClipModulation(
        effects: List<VideoEffect>,
        clipLocalMs: Long,
        globalTimeMs: Long,
        canvasW: Float,
        canvasH: Float,
        scaleRef: Float
    ): EffectClipModulation {
        if (effects.isEmpty()) return EffectClipModulation()

        val active = effects.filter { it.isEnabled && it.intensity > 0.01f && it.isActiveAt(clipLocalMs) }
        if (active.isEmpty()) return EffectClipModulation()

        val ref = scaleRef.coerceAtLeast(0.25f)
        var offsetX = 0f
        var offsetY = 0f
        var scaleXMult = 1f
        var scaleYMult = 1f
        var rotationDeg = 0f
        var skewXDeg = 0f
        var blurPassRadiusPx = 0f
        var blurKernelMode: EffectKernel? = null
        var tiltShiftCenterFrac = 0.5f
        var tiltShiftHalfBandFrac = 0.20f
        var frostedGlassSheen = 0f
        var bloomIntensity = 0f
        var bloomRadiusPx = 0f
        var bloomColorHex = 0xFFFFFFFFL
        var bloomTintMix = 0f
        var motionBlurAngleRad = 0f
        var motionBlurDistancePx = 0f
        val motionBlurPasses = mutableListOf<MotionBlurPassSpec>()
        var radialBlurZoomStrength = 0f
        var rgbSplitPx = 0f
        var rgbSplitAngleRad = 0f
        var rgbSplitPrimaryHex = 0xFF00E5FFL
        var rgbSplitSecondaryHex = 0xFFFF2E63L
        var rgbSplitTriChannel = false
        val glitchSlices = mutableListOf<GlitchSliceSpec>()
        var mirrorSpec: MirrorModulationSpec? = null
        var pixelateBlockPx = 0f
        var waveAmpFrac = 0f
        var waveFreq = 2f
        var wavePhase = 0f
        var verticalWave = false
        var rippleAmpFrac = 0f
        var rippleFreq = 2f
        var ripplePhase = 0f
        var lensStrength = 0f
        var vortexTwistDeg = 0f
        var edgeGlowSpec: EdgeGlowSpec? = null
        var depth3dSpec: Depth3dModulationSpec? = null
        var copyBackgroundSpec: CopyBackgroundModulationSpec? = null
        var colorMatrix: FloatArray? = null

        for (effect in active) {
            val intensity = effect.intensity.coerceIn(0f, 1f)
            val rawSec = globalTimeMs / 1000f
            val effectiveSec = when (effect.playbackMode) {
                "Ping Pong" -> {
                    val spanSec = ((effect.durationMs ?: 2000L).coerceAtLeast(300L) / 1000f)
                    val localSec = ((clipLocalMs - effect.startOffsetMs).coerceAtLeast(0L) / 1000f) * effect.speed
                    val cycle = (localSec / spanSec).toInt()
                    val frac = (localSec % spanSec) / spanSec
                    val pingPongFrac = if (cycle % 2 == 0) effect.applyCurve(frac) else effect.applyCurve(1f - frac)
                    pingPongFrac * spanSec
                }
                "Once" -> {
                    val spanSec = ((effect.durationMs ?: 2000L).coerceAtLeast(300L) / 1000f)
                    val localSec = ((clipLocalMs - effect.startOffsetMs).coerceAtLeast(0L) / 1000f) * effect.speed
                    val frac = (localSec / spanSec).coerceIn(0f, 1f)
                    effect.applyCurve(frac) * spanSec
                }
                else -> {
                    val span = effect.durationMs
                    if (span != null && span > 0L) {
                        val frac = ((clipLocalMs - effect.startOffsetMs).coerceAtLeast(0L).toFloat() / span.toFloat()).coerceIn(0f, 1f)
                        effect.applyCurve(frac) * (span / 1000f) * effect.speed
                    } else {
                        rawSec * effect.speed
                    }
                }
            }
            val timePhase = effectiveSec + effect.paramB * 6.2831855f
            val detail = effect.paramA.coerceIn(0.05f, 1f)
            val softness = effect.paramC.coerceIn(0f, 1f)
            val alt = effect.variantEnabled
            val kernel = effect.effectiveKernel

            when (kernel) {
                EffectKernel.CAMERA_SHAKE -> {
                    val amp = (5f + detail * 14f) * intensity * ref
                    // Multi-harmonic handheld / earthquake shake
                    val sx = (sin(timePhase * 8.3f) * 0.62f + sin(timePhase * 19.7f) * 0.28f + cos(timePhase * 3.1f) * 0.10f)
                    val sy = (cos(timePhase * 10.1f) * 0.58f + sin(timePhase * 15.3f) * 0.30f + sin(timePhase * 4.7f) * 0.12f)
                    offsetX += sx * amp
                    offsetY += sy * amp
                    val roll = (sin(timePhase * 6.7f) * 0.7f + cos(timePhase * 14.2f) * 0.3f) * (1.2f + softness * 2.8f) * intensity
                    rotationDeg += if (alt) roll * 1.6f else roll
                    // Overscan zoom crop keeps clip edges cleanly inside the viewport during camera shake
                    val cropZoom = 1f + (0.04f + intensity * (0.04f + detail * 0.05f))
                    scaleXMult *= cropZoom
                    scaleYMult *= cropZoom
                }

                EffectKernel.ZOOM_PULSE -> {
                    val wave = if (alt) {
                        abs(sin(timePhase * 2.8f)).pow(2.2f)
                    } else {
                        ((sin(timePhase * 2.8f) + 1f) * 0.5f).pow(1.6f)
                    }
                    val zoomDelta = wave * intensity * (0.08f + detail * 0.22f)
                    val pulseScale = 1f + zoomDelta
                    scaleXMult *= pulseScale
                    scaleYMult *= pulseScale
                    // Subtle optical breathing split on beat peaks when softness > 0.2
                    if (softness > 0.15f && wave > 0.45f) {
                        rgbSplitPx = maxOf(rgbSplitPx, wave * softness * intensity * 5f * ref)
                        rgbSplitPrimaryHex = effect.colorHex
                    }
                }

                EffectKernel.VORTEX_SWIRL -> {
                    val dir = if (alt) -1f else 1f
                    rotationDeg += dir * sin(timePhase * 1.4f) * (3f + detail * 7f) * intensity
                    vortexTwistDeg += dir * (28f + detail * 74f) * intensity * (0.65f + 0.35f * cos(timePhase * 1.1f))
                    val zoom = 1f + 0.05f * intensity + 0.03f * abs(sin(timePhase * 1.4f)) * intensity
                    scaleXMult *= zoom
                    scaleYMult *= zoom
                }

                EffectKernel.WAVE_WARP -> {
                    val amp = (0.018f + softness * 0.052f) * intensity
                    if (amp >= waveAmpFrac) {
                        waveAmpFrac = amp
                        waveFreq = 1.8f + detail * 4.4f
                        wavePhase = timePhase * 2.6f
                        verticalWave = alt
                    }
                    val sway = sin(timePhase * 2.2f)
                    val wobble = (0.012f + detail * 0.032f) * intensity
                    scaleXMult *= (1.04f + sway * wobble)
                    scaleYMult *= (1.04f - sway * wobble * 0.7f)
                }

                EffectKernel.WATER_RIPPLE -> {
                    val amp = (0.022f + softness * 0.056f) * intensity
                    if (amp >= rippleAmpFrac) {
                        rippleAmpFrac = amp
                        rippleFreq = 1.4f + detail * 2.8f
                        ripplePhase = timePhase * 1.8f
                    }
                    scaleXMult *= (1.03f + 0.015f * intensity)
                    scaleYMult *= (1.03f + 0.015f * intensity)
                }

                EffectKernel.GAUSSIAN_BLUR, EffectKernel.FROSTED_GLASS, EffectKernel.TILT_SHIFT -> {
                    val radius = when (kernel) {
                        EffectKernel.GAUSSIAN_BLUR -> (2.5f + detail * 14f) * intensity * ref
                        EffectKernel.FROSTED_GLASS -> (3.2f + detail * 11.5f) * intensity * ref
                        else -> (3.2f + detail * 10.5f) * intensity * ref
                    }
                    if (radius > blurPassRadiusPx) {
                        blurPassRadiusPx = radius
                        blurKernelMode = kernel
                    }
                    if (kernel == EffectKernel.TILT_SHIFT) {
                        tiltShiftCenterFrac = (0.22f + effect.paramB * 0.56f).coerceIn(0.20f, 0.80f)
                        tiltShiftHalfBandFrac = (0.11f + (1f - detail) * 0.16f).coerceIn(0.08f, 0.30f)
                    } else if (kernel == EffectKernel.FROSTED_GLASS) {
                        frostedGlassSheen = maxOf(frostedGlassSheen, (0.16f + softness * 0.24f) * intensity)
                    }
                }

                EffectKernel.GLOW, EffectKernel.ORTON_DIFFUSION -> {
                    val strength = (0.30f + intensity * (0.48f + detail * 0.25f)).coerceIn(0f, 1f)
                    if (strength >= bloomIntensity) {
                        bloomIntensity = strength
                        bloomColorHex = effect.colorHex
                        bloomTintMix = (0.35f + softness * 0.40f).coerceIn(0f, 0.82f)
                    }
                    val radius = (3.5f + softness * 13f + detail * 6f) * intensity * ref
                    bloomRadiusPx = maxOf(bloomRadiusPx, radius)
                    if (kernel == EffectKernel.ORTON_DIFFUSION) {
                        blurPassRadiusPx = maxOf(blurPassRadiusPx, radius * 0.58f)
                        val boost = createClarityContrastMatrix(contrastBoost = intensity * 0.26f, satBoost = intensity * 0.20f)
                        colorMatrix = combineColorMatrices(colorMatrix, boost)
                    }
                }

                EffectKernel.HALATION_RING -> {
                    val haloStrength = (0.28f + intensity * 0.52f).coerceIn(0f, 0.95f)
                    if (haloStrength >= bloomIntensity) {
                        bloomIntensity = haloStrength
                        bloomColorHex = effect.colorHex
                        bloomTintMix = (0.58f + softness * 0.28f).coerceIn(0f, 0.90f)
                    }
                    bloomRadiusPx = maxOf(bloomRadiusPx, (5.5f + softness * 15f) * intensity * ref)
                    colorMatrix = combineColorMatrices(
                        colorMatrix,
                        createWarmHighlightLiftMatrix(effect.colorHex, intensity * 0.24f)
                    )
                }

                EffectKernel.LIGHT_LEAK, EffectKernel.FILM_BURN -> {
                    val pulse = 0.72f + 0.28f * sin(timePhase * (if (kernel == EffectKernel.FILM_BURN) 2.2f else 1.3f))
                    val leakStrength = (0.22f + intensity * 0.42f * pulse).coerceIn(0f, 0.85f)
                    if (leakStrength > bloomIntensity) {
                        bloomIntensity = leakStrength
                        bloomColorHex = effect.colorHex
                        bloomTintMix = (0.52f + detail * 0.30f).coerceIn(0f, 0.88f)
                    }
                    bloomRadiusPx = maxOf(bloomRadiusPx, (5f + detail * 12f) * intensity * ref)
                    colorMatrix = combineColorMatrices(
                        colorMatrix,
                        createWarmHighlightLiftMatrix(
                            effect.colorHex,
                            intensity * (if (kernel == EffectKernel.FILM_BURN) 0.32f else 0.18f) * pulse
                        )
                    )
                }

                EffectKernel.ANAMORPHIC_FLARE -> {
                    val flareStrength = (0.24f + intensity * 0.46f).coerceIn(0f, 0.88f)
                    if (flareStrength > bloomIntensity) {
                        bloomIntensity = flareStrength
                        bloomColorHex = effect.colorHex
                        bloomTintMix = 0.48f
                    }
                    bloomRadiusPx = maxOf(bloomRadiusPx, (4.5f + detail * 12f) * intensity * ref)
                    if (detail > 0.35f) {
                        rgbSplitPx = maxOf(rgbSplitPx, (1.8f + detail * 4.2f) * intensity * ref)
                        rgbSplitPrimaryHex = effect.colorHex
                        rgbSplitSecondaryHex = if (effect.supportsSecondaryColor && effect.secondaryColorHex != 0L) {
                            effect.secondaryColorHex
                        } else {
                            0xFFFF9E44L
                        }
                        rgbSplitTriChannel = true
                    }
                }

                EffectKernel.SPARKLE_GLITTER -> {
                    val shimmer = 0.65f + 0.35f * abs(sin(timePhase * 2.6f))
                    val sparkBloom = (0.18f + intensity * 0.34f * shimmer).coerceIn(0f, 0.72f)
                    if (sparkBloom > bloomIntensity) {
                        bloomIntensity = sparkBloom
                        bloomColorHex = effect.colorHex
                        bloomTintMix = 0.30f
                    }
                    bloomRadiusPx = maxOf(bloomRadiusPx, (3f + softness * 9f) * intensity * ref)
                }

                EffectKernel.STARBURST -> {
                    val pulse = 0.78f + 0.22f * abs(sin(timePhase * 1.9f))
                    val starBloom = (0.24f + intensity * 0.44f * pulse).coerceIn(0f, 0.85f)
                    if (starBloom > bloomIntensity) {
                        bloomIntensity = starBloom
                        bloomColorHex = effect.colorHex
                        bloomTintMix = (0.38f + softness * 0.28f).coerceIn(0f, 0.78f)
                    }
                    bloomRadiusPx = maxOf(bloomRadiusPx, (5f + softness * 13f) * intensity * ref)
                }

                EffectKernel.LIGHT_SWEEP -> {
                    val sweepProgress = ((timePhase * 0.45f) % 1.45f) - 0.22f
                    val centerProximity = (1f - abs(sweepProgress - 0.5f) * 2.2f).coerceIn(0f, 1f)
                    val sweepBloom = (0.12f + centerProximity * 0.40f * intensity).coerceIn(0f, 0.72f)
                    if (sweepBloom > bloomIntensity) {
                        bloomIntensity = sweepBloom
                        bloomColorHex = effect.colorHex
                        bloomTintMix = 0.42f
                    }
                    bloomRadiusPx = maxOf(bloomRadiusPx, (3.5f + detail * 8.5f) * intensity * ref)
                }

                EffectKernel.NEON_EDGES -> {
                    val neonBloom = (0.24f + intensity * 0.46f).coerceIn(0f, 0.88f)
                    if (neonBloom > bloomIntensity) {
                        bloomIntensity = neonBloom
                        bloomColorHex = effect.colorHex
                        bloomTintMix = 0.68f
                    }
                    bloomRadiusPx = maxOf(bloomRadiusPx, (4f + detail * 10f) * intensity * ref)
                    val secHex = if (effect.supportsSecondaryColor && effect.secondaryColorHex != 0L) {
                        effect.secondaryColorHex
                    } else {
                        0xFFFF00A8L
                    }
                    edgeGlowSpec = EdgeGlowSpec(
                        mode = EffectKernel.NEON_EDGES,
                        colorHex = effect.colorHex,
                        secondaryColorHex = secHex,
                        intensity = intensity,
                        detail = detail,
                        softness = softness,
                        alt = alt
                    )
                    colorMatrix = combineColorMatrices(
                        colorMatrix,
                        createClarityContrastMatrix(
                            contrastBoost = intensity * 0.25f,
                            satBoost = if (alt) -intensity * 0.35f else intensity * 0.22f
                        )
                    )
                }

                EffectKernel.SPEED_LINES -> {
                    radialBlurZoomStrength = (radialBlurZoomStrength + (0.015f + detail * 0.045f) * intensity).coerceAtMost(0.24f)
                }

                EffectKernel.MOTION_BLUR -> {
                    val angleDeg = effect.paramB * 180f + if (alt) sin(timePhase) * 20f else 0f
                    val angRad = Math.toRadians(angleDeg.toDouble()).toFloat()
                    val distPx = (4.5f + detail * 20f) * intensity * ref
                    motionBlurPasses.add(MotionBlurPassSpec(angleRad = angRad, distancePx = distPx))
                    if (distPx >= motionBlurDistancePx) {
                        motionBlurAngleRad = angRad
                        motionBlurDistancePx = distPx
                    }
                }

                EffectKernel.RADIAL_BLUR -> {
                    radialBlurZoomStrength = (radialBlurZoomStrength + (0.025f + detail * 0.085f) * intensity).coerceAtMost(0.24f)
                }

                EffectKernel.CHROMATIC_ABERRATION, EffectKernel.PRISM_SHIFT -> {
                    val dist = (2.8f + detail * 12.5f) * intensity * ref
                    val prevDist = rgbSplitPx
                    rgbSplitPx = (rgbSplitPx + dist).coerceAtMost(42f * ref)
                    rgbSplitTriChannel = true
                    if (dist >= prevDist) {
                        rgbSplitAngleRad = if (kernel == EffectKernel.PRISM_SHIFT) {
                            timePhase * 0.85f
                        } else {
                            (effect.paramB - 0.5f) * PI.toFloat() * 0.5f
                        }
                        rgbSplitPrimaryHex = effect.colorHex
                        rgbSplitSecondaryHex = if (effect.supportsSecondaryColor && effect.secondaryColorHex != 0L) {
                            effect.secondaryColorHex
                        } else {
                            0xFFFF2E63L
                        }
                    }
                }

                EffectKernel.VHS_CHROMA_SHIFT, EffectKernel.VHS_TRACKING -> {
                    val baseSplit = (2.2f + detail * 7.5f) * intensity * ref
                    rgbSplitPx = maxOf(rgbSplitPx, baseSplit)
                    rgbSplitAngleRad = 0f
                    rgbSplitPrimaryHex = effect.colorHex
                    rgbSplitSecondaryHex = if (effect.supportsSecondaryColor && effect.secondaryColorHex != 0L) {
                        effect.secondaryColorHex
                    } else {
                        0xFFFF2E63L
                    }
                    val frameBucket = (globalTimeMs / 48L).toInt()
                    val bandFrac = ((timePhase * 0.35f) % 1f).let { if (it < 0f) it + 1f else it }
                    val bandTop = (bandFrac - 0.05f).coerceIn(0f, 0.90f)
                    val bandBot = (bandTop + 0.06f + softness * 0.07f).coerceIn(bandTop + 0.03f, 1f)
                    val shift = sin(frameBucket * 7.3f + timePhase * 9f) * (8f + detail * 16f) * intensity * ref
                    glitchSlices.add(GlitchSliceSpec(bandTop, bandBot, shift))
                }

                EffectKernel.GLITCH_BLOCK -> {
                    rgbSplitPx = maxOf(rgbSplitPx, (3f + detail * 10f) * intensity * ref)
                    rgbSplitAngleRad = 0f
                    rgbSplitPrimaryHex = effect.colorHex
                    rgbSplitSecondaryHex = 0xFFFF2E63L
                    val bucket = (globalTimeMs / 65L).toInt()
                    val sliceCount = (2 + (detail * 3).toInt()).coerceIn(2, 5)
                    for (s in 0 until sliceCount) {
                        val hSeed = abs(sin(bucket * 12.9898f + s * 78.233f))
                        val jSeed = sin(bucket * 43.17f + s * 19.71f)
                        if (abs(jSeed) > 0.32f) {
                            val top = (hSeed * 0.84f).coerceIn(0f, 0.84f)
                            val heightFrac = (0.04f + (s % 2) * 0.04f + softness * 0.05f).coerceIn(0.03f, 0.14f)
                            val shift = jSeed * (12f + detail * 24f) * intensity * ref
                            glitchSlices.add(GlitchSliceSpec(top, (top + heightFrac).coerceAtMost(1f), shift))
                        }
                    }
                }

                EffectKernel.SHARPEN_CLARITY -> {
                    val clarityMat = createClarityContrastMatrix(
                        contrastBoost = intensity * (0.28f + detail * 0.42f),
                        satBoost = intensity * (0.14f + softness * 0.22f)
                    )
                    colorMatrix = combineColorMatrices(colorMatrix, clarityMat)
                }

                EffectKernel.NIGHT_VISION -> {
                    colorMatrix = combineColorMatrices(colorMatrix, createNightVisionMatrix(intensity, detail, alt))
                }

                EffectKernel.THERMAL_HEAT -> {
                    colorMatrix = combineColorMatrices(colorMatrix, createThermalHeatMatrix(intensity, detail, effect.colorHex))
                }

                EffectKernel.DUOTONE_GRADE -> {
                    val secHex = if (effect.supportsSecondaryColor && effect.secondaryColorHex != 0L) {
                        effect.secondaryColorHex
                    } else {
                        0xFF0F172AL
                    }
                    colorMatrix = combineColorMatrices(colorMatrix, createDuotoneMatrix(intensity, effect.colorHex, secHex))
                }

                EffectKernel.SOLARIZE_INVERT -> {
                    colorMatrix = combineColorMatrices(colorMatrix, createSolarizeInvertMatrix(intensity, detail, alt))
                }

                EffectKernel.STROBE_FLASH -> {
                    val wave = ((sin(timePhase * 6f) + 1f) * 0.5f)
                    if (wave > (1f - detail * 0.5f)) {
                        val spike = intensity * 0.65f
                        colorMatrix = combineColorMatrices(colorMatrix, createExposureLiftMatrix(1f + spike * 1.15f, spike * 68f))
                    }
                }

                EffectKernel.COLOR_PULSE -> {
                    val wave = sin(timePhase * 2.4f)
                    val crest = ((wave + 1f) * 0.5f)
                    val satShift = 1f + wave * 0.38f * intensity
                    val rLift = cos(timePhase * 2.4f) * 22f * intensity
                    val gLift = sin(timePhase * 1.6f) * 10f * intensity
                    val bLift = -cos(timePhase * 2.4f) * 22f * intensity
                    colorMatrix = combineColorMatrices(
                        colorMatrix,
                        floatArrayOf(
                            satShift, 0f, 0f, 0f, rLift,
                            0f, 1f + wave * 0.22f * intensity, 0f, 0f, gLift,
                            0f, 0f, satShift, 0f, bLift,
                            0f, 0f, 0f, 1f, 0f
                        )
                    )
                    val pulseBloom = (0.14f + crest * 0.30f) * intensity
                    if (pulseBloom > bloomIntensity) {
                        bloomIntensity = pulseBloom
                        bloomColorHex = effect.colorHex
                        bloomTintMix = 0.45f
                    }
                    bloomRadiusPx = maxOf(bloomRadiusPx, (3.5f + detail * 8f) * intensity * ref)
                }

                EffectKernel.OLD_FILM_SCRATCH -> {
                    val sep = createVintageFilmMatrix(intensity * (0.45f + detail * 0.35f))
                    val flickerWave = sin(timePhase * 17.3f) * 0.55f + cos(timePhase * 31.1f) * 0.45f
                    val expScale = 1f + flickerWave * 0.065f * intensity
                    val expOffset = flickerWave * 8f * intensity
                    colorMatrix = combineColorMatrices(
                        combineColorMatrices(colorMatrix, sep),
                        createExposureLiftMatrix(expScale, expOffset)
                    )
                }

                EffectKernel.FILM_GRAIN -> {
                    val breath = sin(timePhase * 11.7f) * 0.5f + cos(timePhase * 23.4f) * 0.5f
                    colorMatrix = combineColorMatrices(
                        colorMatrix,
                        createExposureLiftMatrix(1f + breath * 0.032f * intensity, breath * 3.5f * intensity)
                    )
                }

                EffectKernel.CRT_CURVATURE -> {
                    val barrelZoom = 1f + (0.04f + detail * 0.04f) * intensity
                    scaleXMult *= barrelZoom
                    scaleYMult *= barrelZoom
                    lensStrength += (0.28f + detail * 0.36f) * intensity
                    colorMatrix = combineColorMatrices(
                        colorMatrix,
                        createClarityContrastMatrix(
                            contrastBoost = intensity * (0.16f + softness * 0.14f),
                            satBoost = intensity * 0.16f
                        )
                    )
                }

                EffectKernel.LENS_DISTORTION -> {
                    val dir = if (alt) -1f else 1f
                    lensStrength += dir * (0.36f + detail * 0.56f) * intensity
                    if (!alt) {
                        val overscan = 1f + (0.04f + detail * 0.07f) * intensity
                        scaleXMult *= overscan
                        scaleYMult *= overscan
                    }
                    if (softness > 0.25f) {
                        rgbSplitPx = maxOf(rgbSplitPx, (1.5f + softness * 4.5f) * intensity * ref)
                        rgbSplitTriChannel = true
                    }
                }

                EffectKernel.PIXELATE -> {
                    val block = (6f + (1f - detail) * 30f) * (0.38f + intensity * 0.82f) * ref
                    pixelateBlockPx = maxOf(pixelateBlockPx, block)
                }

                EffectKernel.HEX_PIXELATE -> {
                    val block = (5f + (1f - detail) * 18f) * (0.32f + intensity * 0.60f) * ref
                    pixelateBlockPx = maxOf(pixelateBlockPx, block)
                }

                EffectKernel.MIRROR_SPLIT -> {
                    val quad = detail > 0.72f
                    mirrorSpec = MirrorModulationSpec(
                        isKaleidoscope = false,
                        folds = if (quad) 4 else 2,
                        vertical = alt,
                        quadSplit = quad,
                        rotationDeg = 0f,
                        seamGlow = (0.20f + softness * 0.75f) * intensity,
                        seamColorHex = effect.colorHex,
                        intensity = intensity
                    )
                }

                EffectKernel.KALEIDOSCOPE -> {
                    val folds = (4 + (detail * 6).toInt()).coerceIn(4, 10)
                    mirrorSpec = MirrorModulationSpec(
                        isKaleidoscope = true,
                        folds = folds,
                        vertical = alt,
                        quadSplit = false,
                        rotationDeg = (timePhase * 18f) % 360f,
                        seamGlow = (0.25f + softness * 0.65f) * intensity,
                        seamColorHex = effect.colorHex,
                        intensity = intensity
                    )
                }

                EffectKernel.SKETCH_CONTOUR -> {
                    val secHex = if (effect.supportsSecondaryColor && effect.secondaryColorHex != 0L) {
                        effect.secondaryColorHex
                    } else {
                        0xFFF4EFE4L
                    }
                    edgeGlowSpec = EdgeGlowSpec(
                        mode = EffectKernel.SKETCH_CONTOUR,
                        colorHex = effect.colorHex,
                        secondaryColorHex = secHex,
                        intensity = intensity,
                        detail = detail,
                        softness = softness,
                        alt = alt
                    )
                    val monoContrast = createClarityContrastMatrix(
                        contrastBoost = intensity * (0.45f + detail * 0.35f),
                        satBoost = -intensity * 0.85f
                    )
                    colorMatrix = combineColorMatrices(colorMatrix, monoContrast)
                }

                EffectKernel.DEPTH_3D_EXTRUDE -> {
                    val orbitYaw = if (effect.depthAutoOrbit) sin(timePhase * 1.15f) * 26f else 0f
                    val orbitPitch = if (effect.depthAutoOrbit) cos(timePhase * 0.85f) * 14f else 0f
                    val effTiltX = ((effect.depthTiltX + orbitPitch) * intensity).coerceIn(-68f, 68f)
                    val effTiltY = ((effect.depthTiltY + orbitYaw) * intensity).coerceIn(-68f, 68f)
                    val effExtrusion = (effect.depthExtrusion * (0.5f + detail * 0.65f) * intensity).coerceIn(0.05f, 1.8f)
                    val effRim = (effect.depthRimLight * (0.55f + softness * 0.60f)).coerceIn(0f, 1f)
                    val secHex = if (effect.supportsSecondaryColor && effect.secondaryColorHex != 0L) {
                        effect.secondaryColorHex
                    } else {
                        0xFF1E1B4BL
                    }
                    depth3dSpec = Depth3dModulationSpec(
                        tiltXDeg = effTiltX,
                        tiltYDeg = effTiltY,
                        extrusion = effExtrusion,
                        slices = effect.depthSlices.coerceIn(4, 28),
                        perspective = effect.depthPerspective.coerceIn(0.05f, 1f),
                        shadowStrength = effect.depthShadowStrength.coerceIn(0f, 1f),
                        rimLight = effRim,
                        primaryColorHex = effect.colorHex,
                        sideColorHex = secHex,
                        wireBevel = alt,
                        intensity = intensity,
                        animPhaseRad = timePhase
                    )
                }

                EffectKernel.COPY_BACKGROUND -> {
                    val mirrorCount = effect.copyBgMirrorCount.coerceIn(1, 12)
                    val spread = effect.copyBgSpread.coerceIn(0f, 1.8f)
                    val scaleStep = effect.copyBgScaleStep.coerceIn(0.25f, 1.6f)
                    val baseAngleDeg = effect.copyBgAngleDeg.coerceIn(-180f, 180f)
                    val opacityDecay = effect.copyBgOpacityDecay.coerceIn(0.10f, 1.0f)
                    val flipAlt = effect.copyBgFlipAlternate
                    val tintMix = effect.copyBgTintMix.coerceIn(0f, 1f)
                    val unitDim = (minOf(canvasW, canvasH).coerceAtLeast(120f) * 0.42f)
                    val secHex = if (effect.secondaryColorHex != 0L) {
                        effect.secondaryColorHex
                    } else {
                        effect.colorHex
                    }
                    val tiledOffsets = listOf(
                        -1 to 0, 1 to 0, 0 to -1, 0 to 1,
                        -1 to -1, 1 to -1, -1 to 1, 1 to 1,
                        -2 to 0, 2 to 0, 0 to -2, 0 to 2
                    )
                    val instances = ArrayList<CopyBgInstanceSpec>(mirrorCount)
                    val animShift = if (alt) sin(timePhase * 1.6f) * 0.08f else 0f
                    val effSpread = (spread + animShift).coerceAtLeast(0f)

                    for (idx in 0 until mirrorCount) {
                        var ox = 0f
                        var oy = 0f
                        var sx = 1f
                        var sy = 1f
                        var rot = 0f
                        var ringDepth = 0f

                        when (effect.copyBgLayoutMode) {
                            "Flip V" -> {
                                val ring = (idx / 2) + 1
                                val side = if (idx % 2 == 0) -1f else 1f
                                val dist = unitDim * (0.20f + effSpread * 0.85f) * ring
                                val angDeg = baseAngleDeg + 90f + if (alt) cos(timePhase * 1.5f + idx) * 7f else 0f
                                val angRad = Math.toRadians(angDeg.toDouble()).toFloat()
                                ox = cos(angRad) * side * dist
                                oy = sin(angRad) * side * dist
                                val mScale = scaleStep.pow(ring.toFloat())
                                sx = mScale
                                sy = if (flipAlt && (ring % 2 == 1)) -mScale else mScale
                                rot = if (alt) cos(timePhase * 1.3f + idx) * 4f else 0f
                                ringDepth = (ring - 1).toFloat()
                            }
                            "Quad" -> {
                                val corners = arrayOf(-1f to -1f, 1f to -1f, 1f to 1f, -1f to 1f)
                                val (cxSign, cySign) = corners[idx % 4]
                                val ring = (idx / 4) + 1
                                val dist = unitDim * (0.18f + effSpread * 0.78f) * ring
                                val angDeg = baseAngleDeg + if (alt) sin(timePhase * 1.2f) * 14f else 0f
                                val angRad = Math.toRadians(angDeg.toDouble()).toFloat()
                                val rawX = cxSign * dist
                                val rawY = cySign * dist
                                ox = rawX * cos(angRad) - rawY * sin(angRad)
                                oy = rawX * sin(angRad) + rawY * cos(angRad)
                                val mScale = scaleStep.pow(ring.toFloat())
                                sx = if (flipAlt && cxSign < 0f) -mScale else mScale
                                sy = if (flipAlt && cySign < 0f) -mScale else mScale
                                rot = if (alt) sin(timePhase * 1.4f + idx) * 5f else 0f
                                ringDepth = (ring - 1).toFloat()
                            }
                            "Radial" -> {
                                val ringSize = minOf(mirrorCount, 8)
                                val ring = (idx / ringSize) + 1
                                val slotInRing = idx % ringSize
                                val slotTotal = if (ring == 1) ringSize else (mirrorCount - ringSize).coerceAtLeast(1)
                                val orbitOffset = if (alt) timePhase * 28f else 0f
                                val thetaDeg = baseAngleDeg + (360f / slotTotal) * slotInRing + orbitOffset
                                val thetaRad = Math.toRadians(thetaDeg.toDouble()).toFloat()
                                val dist = unitDim * (0.24f + effSpread * 0.85f) * (1f + (ring - 1) * 0.52f)
                                ox = cos(thetaRad) * dist
                                oy = sin(thetaRad) * dist
                                val mScale = scaleStep.pow(ring.toFloat())
                                sx = if (flipAlt && (idx % 2 == 1)) -mScale else mScale
                                sy = mScale
                                rot = thetaDeg - baseAngleDeg
                                ringDepth = (ring - 1).toFloat() + idx * 0.08f
                            }
                            "Stack" -> {
                                val step = idx + 1
                                val dist = unitDim * effSpread * 0.48f * step
                                val angDeg = baseAngleDeg + if (alt) sin(timePhase * 1.4f + idx * 0.5f) * 9f else 0f
                                val angRad = Math.toRadians(angDeg.toDouble()).toFloat()
                                ox = cos(angRad) * dist
                                oy = sin(angRad) * dist
                                val mScale = scaleStep.pow(step.toFloat())
                                sx = if (flipAlt && (step % 2 == 1)) -mScale else mScale
                                sy = mScale
                                rot = if (alt) sin(timePhase * 1.2f + step) * 6f else 0f
                                ringDepth = idx.toFloat() * 0.7f
                            }
                            "Tiled" -> {
                                val (gx, gy) = tiledOffsets[idx % tiledOffsets.size]
                                val tileStep = unitDim * (0.34f + effSpread * 0.92f)
                                val angDeg = baseAngleDeg + if (alt) sin(timePhase * 1.1f) * 6f else 0f
                                val angRad = Math.toRadians(angDeg.toDouble()).toFloat()
                                val rawX = gx * tileStep
                                val rawY = gy * tileStep
                                ox = rawX * cos(angRad) - rawY * sin(angRad)
                                oy = rawX * sin(angRad) + rawY * cos(angRad)
                                sx = if (flipAlt && (abs(gx) % 2 == 1)) -scaleStep else scaleStep
                                sy = if (flipAlt && (abs(gy) % 2 == 1)) -scaleStep else scaleStep
                                rot = if (alt) cos(timePhase * 1.3f + idx) * 3f else 0f
                                ringDepth = (abs(gx) + abs(gy) - 1).coerceAtLeast(0).toFloat()
                            }
                            else -> { // "Flip H" default
                                val ring = (idx / 2) + 1
                                val side = if (idx % 2 == 0) -1f else 1f
                                val dist = unitDim * (0.20f + effSpread * 0.85f) * ring
                                val angDeg = baseAngleDeg + if (alt) sin(timePhase * 1.5f + idx) * 7f else 0f
                                val angRad = Math.toRadians(angDeg.toDouble()).toFloat()
                                ox = cos(angRad) * side * dist
                                oy = sin(angRad) * side * dist
                                val mScale = scaleStep.pow(ring.toFloat())
                                sx = if (flipAlt && (ring % 2 == 1)) -mScale else mScale
                                sy = mScale
                                rot = if (alt) sin(timePhase * 1.3f + idx) * 4f else 0f
                                ringDepth = (ring - 1).toFloat()
                            }
                        }

                        val alphaMult = (intensity * opacityDecay.pow(1f + ringDepth * 0.45f)).coerceIn(0.05f, 0.96f)
                        instances.add(
                            CopyBgInstanceSpec(
                                offsetX = ox,
                                offsetY = oy,
                                scaleX = sx,
                                scaleY = sy,
                                rotationDeg = rot,
                                alphaMultiplier = alphaMult,
                                mirrorIndex = idx
                            )
                        )
                    }

                    copyBackgroundSpec = CopyBackgroundModulationSpec(
                        instances = instances,
                        primaryColorHex = effect.colorHex,
                        secondaryColorHex = secHex,
                        tintMix = tintMix,
                        intensity = intensity
                    )
                }

                else -> {
                    // Pure overlay kernels handled in EffectRenderer / VideoExporter overlay pass
                }
            }
        }

        // Gentle bounding on combined scales so stacked zoom effects remain stable
        scaleXMult = scaleXMult.coerceIn(0.65f, 1.55f)
        scaleYMult = scaleYMult.coerceIn(0.65f, 1.55f)

        val meshSpec = MeshWarpSpec(
            waveAmpFrac = waveAmpFrac.coerceIn(0f, 0.08f),
            waveFreq = waveFreq,
            wavePhase = wavePhase,
            verticalWave = verticalWave,
            rippleAmpFrac = rippleAmpFrac.coerceIn(0f, 0.08f),
            rippleFreq = rippleFreq,
            ripplePhase = ripplePhase,
            lensStrength = lensStrength.coerceIn(-0.95f, 1.15f),
            vortexTwistDeg = vortexTwistDeg.coerceIn(-160f, 160f)
        ).takeIf { it.isActive }

        return EffectClipModulation(
            offsetX = offsetX,
            offsetY = offsetY,
            scaleXMult = scaleXMult,
            scaleYMult = scaleYMult,
            rotationDeg = rotationDeg,
            skewXDeg = skewXDeg,
            blurPassRadiusPx = blurPassRadiusPx,
            blurKernelMode = blurKernelMode,
            tiltShiftCenterFrac = tiltShiftCenterFrac,
            tiltShiftHalfBandFrac = tiltShiftHalfBandFrac,
            frostedGlassSheen = frostedGlassSheen,
            bloomIntensity = bloomIntensity,
            bloomRadiusPx = bloomRadiusPx,
            bloomColorHex = bloomColorHex,
            bloomTintMix = bloomTintMix,
            motionBlurAngleRad = motionBlurAngleRad,
            motionBlurDistancePx = motionBlurDistancePx,
            motionBlurPasses = motionBlurPasses,
            radialBlurZoomStrength = radialBlurZoomStrength,
            rgbSplitPx = rgbSplitPx,
            rgbSplitAngleRad = rgbSplitAngleRad,
            rgbSplitPrimaryHex = rgbSplitPrimaryHex,
            rgbSplitSecondaryHex = rgbSplitSecondaryHex,
            rgbSplitTriChannel = rgbSplitTriChannel,
            glitchSlices = glitchSlices,
            mirrorSpec = mirrorSpec,
            pixelateBlockPx = pixelateBlockPx,
            meshWarp = meshSpec,
            edgeGlow = edgeGlowSpec,
            depth3d = depth3dSpec,
            copyBackground = copyBackgroundSpec,
            combinedColorMatrix = colorMatrix
        )
    }

    /**
     * Combines two 4x5 row-major ColorMatrices (`first` applied before `second`).
     */
    fun combineColorMatrices(first: FloatArray?, second: FloatArray?): FloatArray? {
        if (first == null) return second?.copyOf()
        if (second == null) return first.copyOf()
        val out = FloatArray(20)
        for (row in 0 until 4) {
            val rOff = row * 5
            for (col in 0 until 4) {
                var sum = 0f
                for (k in 0 until 4) {
                    sum += second[rOff + k] * first[k * 5 + col]
                }
                out[rOff + col] = sum
            }
            var tSum = second[rOff + 4]
            for (k in 0 until 4) {
                tSum += second[rOff + k] * first[k * 5 + 4]
            }
            out[rOff + 4] = tSum
        }
        return out
    }

    /**
     * Single-channel or dual-channel RGB tint isolation ColorMatrix for real chromatic aberration passes.
     */
    fun createChannelIsolationMatrix(rKeep: Float, gKeep: Float, bKeep: Float): FloatArray = floatArrayOf(
        rKeep, 0f, 0f, 0f, 0f,
        0f, gKeep, 0f, 0f, 0f,
        0f, 0f, bKeep, 0f, 0f,
        0f, 0f, 0f, 1f, 0f
    )

    fun createCopyBgTintMatrix(
        baseCm: FloatArray?,
        primaryHex: Long,
        secondaryHex: Long,
        tintMix: Float,
        mirrorIndex: Int
    ): FloatArray? {
        val mix = tintMix.coerceIn(0f, 1f)
        if (mix <= 0.01f) return baseCm
        val hex = if (mirrorIndex % 2 == 0 || secondaryHex == 0L) primaryHex else secondaryHex
        val r = ((hex shr 16) and 0xFFL) / 255f
        val g = ((hex shr 8) and 0xFFL) / 255f
        val b = (hex and 0xFFL) / 255f
        val keep = (1f - mix * 0.72f).coerceIn(0.15f, 1f)
        val tintMat = floatArrayOf(
            keep + r * mix * 0.55f, 0f, 0f, 0f, r * 72f * mix,
            0f, keep + g * mix * 0.55f, 0f, 0f, g * 72f * mix,
            0f, 0f, keep + b * mix * 0.55f, 0f, b * 72f * mix,
            0f, 0f, 0f, 1f, 0f
        )
        return combineColorMatrices(baseCm, tintMat)
    }

    /**
     * Color-tinted bloom halo ColorMatrix used by preview & exporter Screen bloom passes.
     */
    fun createTintedBloomMatrix(
        baseCm: FloatArray?,
        tintHex: Long,
        tintMix: Float
    ): FloatArray? {
        val mix = tintMix.coerceIn(0f, 0.92f)
        if (mix <= 0.02f || tintHex == 0L) return baseCm
        val r = ((tintHex shr 16) and 0xFFL) / 255f
        val g = ((tintHex shr 8) and 0xFFL) / 255f
        val b = (tintHex and 0xFFL) / 255f
        val keep = (1f - mix * 0.55f).coerceIn(0.25f, 1f)
        val boost = 1f + mix * 0.35f
        val bloomMat = floatArrayOf(
            (keep + r * mix * 0.75f) * boost, 0f, 0f, 0f, r * 42f * mix,
            0f, (keep + g * mix * 0.75f) * boost, 0f, 0f, g * 42f * mix,
            0f, 0f, (keep + b * mix * 0.75f) * boost, 0f, b * 42f * mix,
            0f, 0f, 0f, 1f, 0f
        )
        return combineColorMatrices(baseCm, bloomMat)
    }

    /**
     * Gentle organic highlight lift biased toward an emulsion tint color (Halation, Light Leak, Film Burn).
     */
    fun createWarmHighlightLiftMatrix(tintHex: Long, strength: Float): FloatArray {
        val mix = strength.coerceIn(0f, 0.55f)
        val r = ((tintHex shr 16) and 0xFFL) / 255f
        val g = ((tintHex shr 8) and 0xFFL) / 255f
        val b = (tintHex and 0xFFL) / 255f
        return floatArrayOf(
            1f + r * mix * 0.35f, 0f, 0f, 0f, r * 44f * mix,
            0f, 1f + g * mix * 0.25f, 0f, 0f, g * 34f * mix,
            0f, 0f, 1f + b * mix * 0.20f, 0f, b * 30f * mix,
            0f, 0f, 0f, 1f, 0f
        )
    }

    private fun createClarityContrastMatrix(contrastBoost: Float, satBoost: Float): FloatArray {
        val c = (1f + contrastBoost).coerceIn(0.6f, 2.2f)
        val t = 128f * (1f - c)
        val cMat = floatArrayOf(
            c, 0f, 0f, 0f, t,
            0f, c, 0f, 0f, t,
            0f, 0f, c, 0f, t,
            0f, 0f, 0f, 1f, 0f
        )
        if (abs(satBoost) < 0.005f) return cMat
        val s = (1f + satBoost).coerceAtLeast(0f)
        val invS = 1f - s
        val lr = 0.213f * invS
        val lg = 0.715f * invS
        val lb = 0.072f * invS
        val sMat = floatArrayOf(
            lr + s, lg, lb, 0f, 0f,
            lr, lg + s, lb, 0f, 0f,
            lr, lg, lb + s, 0f, 0f,
            0f, 0f, 0f, 1f, 0f
        )
        return combineColorMatrices(cMat, sMat)!!
    }

    private fun createNightVisionMatrix(intensity: Float, detail: Float, tacticalAmber: Boolean): FloatArray {
        val mix = intensity.coerceIn(0f, 1f)
        val gain = 1.25f + detail * 0.65f
        val rGain = if (tacticalAmber) gain * 1.10f else gain * 0.22f
        val gGain = if (tacticalAmber) gain * 0.82f else gain * 1.32f
        val bGain = if (tacticalAmber) gain * 0.16f else gain * 0.26f
        val lr = 0.299f
        val lg = 0.587f
        val lb = 0.114f
        val target = floatArrayOf(
            lr * rGain, lg * rGain, lb * rGain, 0f, 8f * gain,
            lr * gGain, lg * gGain, lb * gGain, 0f, 16f * gain,
            lr * bGain, lg * bGain, lb * bGain, 0f, 4f,
            0f, 0f, 0f, 1f, 0f
        )
        return lerpWithIdentity(target, mix)
    }

    private fun createThermalHeatMatrix(intensity: Float, detail: Float, accentHex: Long): FloatArray {
        val mix = intensity.coerceIn(0f, 1f)
        val contrast = 1.25f + detail * 0.55f
        val rA = (((accentHex shr 16) and 0xFFL) / 255f).coerceIn(0.4f, 1f)
        val target = floatArrayOf(
            0.55f * contrast * rA, 0.95f * contrast, 0.20f * contrast, 0f, -24f,
            0.22f * contrast, 0.58f * contrast, -0.25f, 0f, -12f,
            -0.38f, -0.42f, 0.95f * contrast, 0f, 74f,
            0f, 0f, 0f, 1f, 0f
        )
        return lerpWithIdentity(target, mix)
    }

    private fun createDuotoneMatrix(intensity: Float, highlightHex: Long, shadowHex: Long): FloatArray {
        val mix = (intensity * 0.88f).coerceIn(0f, 1f)
        val hr = ((highlightHex shr 16) and 0xFFL) / 255f
        val hg = ((highlightHex shr 8) and 0xFFL) / 255f
        val hb = (highlightHex and 0xFFL) / 255f
        val sr = ((shadowHex shr 16) and 0xFFL) / 255f
        val sg = ((shadowHex shr 8) and 0xFFL) / 255f
        val sb = (shadowHex and 0xFFL) / 255f

        val lr = 0.299f
        val lg = 0.587f
        val lb = 0.114f
        val dr = (hr - sr)
        val dg = (hg - sg)
        val db = (hb - sb)
        val target = floatArrayOf(
            lr * dr, lg * dr, lb * dr, 0f, sr * 255f,
            lr * dg, lg * dg, lb * dg, 0f, sg * 255f,
            lr * db, lg * db, lb * db, 0f, sb * 255f,
            0f, 0f, 0f, 1f, 0f
        )
        return lerpWithIdentity(target, mix)
    }

    private fun createSolarizeInvertMatrix(intensity: Float, detail: Float, fullInvert: Boolean): FloatArray {
        val mix = intensity.coerceIn(0f, 1f)
        val s = if (fullInvert) -1f else -(0.55f + detail * 0.45f)
        val off = if (fullInvert) 255f else 215f + detail * 40f
        val target = floatArrayOf(
            s, 0f, 0f, 0f, off,
            0f, s, 0f, 0f, off,
            0f, 0f, s, 0f, off,
            0f, 0f, 0f, 1f, 0f
        )
        return lerpWithIdentity(target, mix)
    }

    private fun createExposureLiftMatrix(scale: Float, offset: Float): FloatArray = floatArrayOf(
        scale, 0f, 0f, 0f, offset,
        0f, scale, 0f, 0f, offset,
        0f, 0f, scale, 0f, offset,
        0f, 0f, 0f, 1f, 0f
    )

    private fun createVintageFilmMatrix(mix: Float): FloatArray {
        val target = floatArrayOf(
            0.393f, 0.769f, 0.189f, 0f, 14f,
            0.349f, 0.686f, 0.168f, 0f, 10f,
            0.272f, 0.534f, 0.131f, 0f, 6f,
            0f, 0f, 0f, 1f, 0f
        )
        return lerpWithIdentity(target, mix.coerceIn(0f, 0.9f))
    }

    private fun lerpWithIdentity(target: FloatArray, mix: Float): FloatArray {
        val inv = 1f - mix
        val out = FloatArray(20)
        for (row in 0 until 4) {
            for (col in 0 until 5) {
                val idx = row * 5 + col
                val idVal = if (row == col) 1f else 0f
                out[idx] = idVal * inv + target[idx] * mix
            }
        }
        return out
    }
}
