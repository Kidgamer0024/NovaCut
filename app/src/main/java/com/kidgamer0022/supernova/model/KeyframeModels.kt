package com.kidgamer0022.supernova.model

import java.util.UUID

enum class AnimatableProperty(val displayName: String, val unit: String, val defaultValue: Float, val minVal: Float, val maxVal: Float) {
    POSITION_X("Position X", "px", 0f, -500f, 500f),
    POSITION_Y("Position Y", "px", 0f, -500f, 500f),
    POSITION_Z("Depth Z", "z", 0f, -500f, 500f),
    SCALE("Scale", "x", 1.0f, 0.1f, 5.0f),
    SCALE_Y("Scale Y", "x", 1.0f, 0.1f, 5.0f),
    ROTATION("Rotation", "°", 0f, -360f, 360f),
    SKEW_X("Skew X", "°", 0f, -60f, 60f),
    SKEW_Y("Skew Y", "°", 0f, -60f, 60f),
    OPACITY("Opacity", "%", 1.0f, 0.0f, 1.0f),
    PIVOT_X("Pivot X", "px", 0f, -500f, 500f),
    PIVOT_Y("Pivot Y", "px", 0f, -500f, 500f),
    ROTATION_X_3D("3D Pitch X", "°", 18f, -360f, 360f),
    ROTATION_Y_3D("3D Yaw Y", "°", -28f, -360f, 360f),
    ROTATION_Z_3D("3D Roll Z", "°", 0f, -360f, 360f),
    DEPTH_Z_3D("3D Depth Z", "z", 0f, -2.5f, 2.5f),
    EXTRUSION_3D("3D Extrude", "d", 0.40f, 0.05f, 1.5f),
    FOV_3D("Camera FOV", "°", 45f, 20f, 110f),
    GRADE_OPACITY("Grade Opacity", "%", 1.0f, 0.0f, 1.0f),
    GRADE_EXPOSURE("Exposure", "EV", 0.0f, -2.0f, 2.0f),
    GRADE_CONTRAST("Contrast", "x", 1.0f, 0.5f, 2.0f),
    GRADE_SATURATION("Saturation", "x", 1.0f, 0.0f, 2.0f),
    GRADE_TEMPERATURE("Temperature", "", 0.0f, -100f, 100f),
    GRADE_TINT("Tint", "", 0.0f, -100f, 100f),
    GRADE_SHADOWS("Shadows", "", 0.0f, -100f, 100f),
    GRADE_VIGNETTE("Vignette", "%", 0.0f, 0.0f, 100f),
    GRADE_LUT_INTENSITY("LUT Intensity", "%", 1.0f, 0.0f, 1.0f);

    fun sanitizeValue(raw: Float): Float {
        if (!raw.isFinite()) return defaultValue
        return when (this) {
            OPACITY, GRADE_OPACITY, GRADE_LUT_INTENSITY -> raw.coerceIn(0f, 1f)
            SCALE, SCALE_Y -> raw.coerceAtLeast(0.001f)
            SKEW_X, SKEW_Y -> raw.coerceIn(-89f, 89f)
            EXTRUSION_3D -> raw.coerceAtLeast(0.01f)
            FOV_3D -> raw.coerceIn(5f, 175f)
            GRADE_EXPOSURE -> raw.coerceIn(-2.0f, 2.0f)
            GRADE_CONTRAST -> raw.coerceIn(0.5f, 2.0f)
            GRADE_SATURATION -> raw.coerceIn(0.0f, 2.0f)
            GRADE_TEMPERATURE, GRADE_TINT, GRADE_SHADOWS -> raw.coerceIn(-100f, 100f)
            GRADE_VIGNETTE -> raw.coerceIn(0f, 100f)
            else -> raw
        }
    }
}

data class CurveBreakpoint(
    val x: Float,
    val y: Float
)

sealed class EasingType(val label: String) {
    object Linear : EasingType("Linear")
    object EaseIn : EasingType("Ease In")
    object EaseOut : EasingType("Ease Out")
    object EaseInOut : EasingType("Ease In-Out")
    data class CubicBezier(
        val p1x: Float = 0.42f,
        val p1y: Float = 0.0f,
        val p2x: Float = 0.58f,
        val p2y: Float = 1.0f
    ) : EasingType("Bezier Graph")
    data class MultiPoint(
        val points: List<CurveBreakpoint> = listOf(
            CurveBreakpoint(0.25f, 0.1f),
            CurveBreakpoint(0.55f, 0.85f),
            CurveBreakpoint(0.8f, 0.65f)
        )
    ) : EasingType("Breakpoints")
    object Bounce : EasingType("Bounce")
    object Elastic : EasingType("Elastic")
}

data class Keyframe(
    val id: String = UUID.randomUUID().toString(),
    val timeMs: Long,
    val value: Float,
    val easing: EasingType = EasingType.CubicBezier(0.42f, 0.0f, 0.58f, 1.0f)
)

data class KeyframeTrack(
    val property: AnimatableProperty,
    val keyframes: List<Keyframe> = emptyList()
) {
    fun getKeyframeAt(timeMs: Long, toleranceMs: Long = 160L): Keyframe? {
        return keyframes.minByOrNull { kotlin.math.abs(it.timeMs - timeMs) }
            ?.takeIf { kotlin.math.abs(it.timeMs - timeMs) <= toleranceMs }
    }
}
