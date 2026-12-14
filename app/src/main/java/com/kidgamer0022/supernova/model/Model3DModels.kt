package com.kidgamer0022.supernova.model

enum class Model3DSource(val label: String) {
    PRIMITIVE("3D Primitive"),
    LIBRARY_MODEL("3D Library"),
    IMPORTED_FILE("Imported Mesh"),
    EXTRUDED_TEXT("3D Extruded Text"),
    IMAGE_PLANE("3D Image Plane")
}

enum class Library3DModel(val displayName: String, val category: String, val badge: String) {
    ROCKET("Rocket Ship", "Sci-Fi", "SCIFI"),
    SATELLITE("Orbital Satellite", "Sci-Fi", "ORBIT"),
    PORTAL_RING("Portal Gate", "Sci-Fi", "VFX"),
    STUDIO_MIC("Studio Mic", "Creator", "AUDIO"),
    HEADPHONES("Headphones", "Creator", "AUDIO"),
    SMARTPHONE_RIG("Creator Phone Rig", "Creator", "TECH"),
    LAPTOP_PRO("Studio Laptop", "Creator", "TECH"),
    TROPHY_CUP("Victory Trophy", "Awards", "WIN"),
    ROYAL_CROWN("Royal Crown", "Awards", "VIP"),
    CRYSTAL_GEM("Prism Crystal", "Style", "GEM"),
    MECHANICAL_GEAR("Precision Gear", "Tech", "MECH"),
    LIGHTNING_BOLT("3D Thunder", "Style", "FX"),
    HEART_3D("Sculpted Heart", "Style", "LOVE"),
    PLANET_SATURN("Ringed Planet", "Sci-Fi", "SPACE"),
    CINE_CAMERA("Cinema Camera", "Creator", "FILM"),
    SPEAKER_STUDIO("Studio Monitor", "Creator", "BASS"),
    CLAPPERBOARD("Film Clapper", "Creator", "SCENE"),
    QUADCOPTER_DRONE("Quad Drone", "Sci-Fi", "AERO"),
    CYBER_HELMET("Cyber Helmet", "Sci-Fi", "MECH"),
    SPACESHIP_FIGHTER("Star Fighter", "Sci-Fi", "JET"),
    SPORTS_CAR("Sports Coupe", "Vehicles", "RACE"),
    DIAMOND_RING("Diamond Gem", "Awards", "LUX"),
    DNA_HELIX("DNA Helix", "Style", "SCI"),
    HOURGLASS("Time Glass", "Style", "TIME")
}

enum class Primitive3DShape(val label: String) {
    CUBE("Cube"),
    SPHERE("Sphere"),
    PYRAMID("Pyramid"),
    TORUS("Torus"),
    CYLINDER("Cylinder"),
    OCTAHEDRON("Diamond Prism"),
    PHONE_SLAB("3D Phone"),
    CONE("Cone"),
    CAPSULE("Capsule"),
    HEX_PRISM("Hex Prism"),
    STAR_3D("3D Star"),
    HEART_PRISM("3D Heart"),
    TUBE_RING("Hollow Ring"),
    WEDGE("Ramp Wedge"),
    ARCH_BRIDGE("3D Arch"),
    CROSS_PLUS("3D Cross")
}

enum class RenderMode3D(val label: String) {
    SHADED("Shaded"),
    SOLID("Flat Solid"),
    WIREFRAME("Wireframe")
}

data class Vec3(
    val x: Float,
    val y: Float,
    val z: Float
)

data class Face3D(
    val i0: Int,
    val i1: Int,
    val i2: Int,
    val tintFactor: Float = 1f
)

data class Mesh3DData(
    val vertices: List<Vec3>,
    val faces: List<Face3D>,
    val name: String
)

data class Model3DConfig(
    val source: Model3DSource = Model3DSource.PRIMITIVE,
    val primitiveShape: Primitive3DShape = Primitive3DShape.CUBE,
    val libraryModel: Library3DModel = Library3DModel.ROCKET,
    val importedUri: String? = null,
    val importedFileName: String? = null,
    val extrudedText: String = "MOTION 3D",
    val fontChoice: TextFontChoice = TextFontChoice.MONTSERRAT,
    val imageUri: String? = null,
    val textureMix: Float = 0.85f,
    val posX: Float = 0f,
    val posY: Float = 0f,
    val rotationX: Float = 18f,
    val rotationY: Float = -28f,
    val rotationZ: Float = 0f,
    val depthZ: Float = 0f,
    val extrusionDepth: Float = 0.40f,
    val modelScale: Float = 1.0f,
    val scaleX: Float = 1.0f,
    val scaleY: Float = 1.0f,
    val scaleZ: Float = 1.0f,
    val fovDegrees: Float = 45f,
    val materialColorHex: Long = 0xFF00E5FF,
    val edgeColorHex: Long = 0x00000000L,
    val metallic: Float = 0.35f,
    val lightAzimuthDeg: Float = 40f,
    val lightElevationDeg: Float = 35f,
    val renderMode: RenderMode3D = RenderMode3D.SHADED,
    val showEdges: Boolean = true
)

data class Keyframe3DEntry(
    val timeMs: Long,
    val posX: Float = 0f,
    val posY: Float = 0f,
    val depthZ: Float = 0f,
    val rotationX: Float = 20f,
    val rotationY: Float = -30f,
    val rotationZ: Float = 0f,
    val modelScale: Float = 1.0f,
    val scaleX: Float = 1.0f,
    val scaleY: Float = 1.0f,
    val scaleZ: Float = 1.0f,
    val easingLabel: String = "Ease In-Out"
)

data class Studio3DSceneObject(
    val id: String,
    val name: String,
    val config: Model3DConfig = Model3DConfig(),
    val keyframes: List<Keyframe3DEntry> = emptyList(),
    val isVisible: Boolean = true
)

object Studio3DAnimationEvaluator {
    fun evaluateAt(
        base: Model3DConfig,
        keyframes: List<Keyframe3DEntry>,
        timeMs: Long
    ): Model3DConfig {
        if (keyframes.isEmpty()) return base
        val sorted = keyframes.sortedBy { it.timeMs }
        if (timeMs <= sorted.first().timeMs) {
            val k = sorted.first()
            return base.copy(
                posX = k.posX,
                posY = k.posY,
                depthZ = k.depthZ,
                rotationX = k.rotationX,
                rotationY = k.rotationY,
                rotationZ = k.rotationZ,
                modelScale = k.modelScale,
                scaleX = k.scaleX,
                scaleY = k.scaleY,
                scaleZ = k.scaleZ
            )
        }
        if (timeMs >= sorted.last().timeMs) {
            val k = sorted.last()
            return base.copy(
                posX = k.posX,
                posY = k.posY,
                depthZ = k.depthZ,
                rotationX = k.rotationX,
                rotationY = k.rotationY,
                rotationZ = k.rotationZ,
                modelScale = k.modelScale,
                scaleX = k.scaleX,
                scaleY = k.scaleY,
                scaleZ = k.scaleZ
            )
        }
        for (i in 0 until sorted.lastIndex) {
            val a = sorted[i]
            val b = sorted[i + 1]
            if (timeMs in a.timeMs..b.timeMs) {
                val span = (b.timeMs - a.timeMs).toFloat().coerceAtLeast(1f)
                val raw = ((timeMs - a.timeMs).toFloat() / span).coerceIn(0f, 1f)
                val t = when (a.easingLabel) {
                    "Linear" -> raw
                    "Ease In" -> raw * raw * raw
                    "Ease Out" -> 1f - (1f - raw) * (1f - raw) * (1f - raw)
                    "Bounce" -> {
                        if (raw < 1f / 2.75f) 7.5625f * raw * raw
                        else if (raw < 2f / 2.75f) {
                            val r = raw - 1.5f / 2.75f
                            7.5625f * r * r + 0.75f
                        } else {
                            val r = raw - 2.25f / 2.75f
                            7.5625f * r * r + 0.9375f
                        }
                    }
                    else -> if (raw < 0.5f) 4f * raw * raw * raw else {
                        val f = -2f * raw + 2f
                        1f - (f * f * f) / 2f
                    }
                }
                fun lerp(v0: Float, v1: Float): Float = v0 + (v1 - v0) * t
                return base.copy(
                    posX = lerp(a.posX, b.posX),
                    posY = lerp(a.posY, b.posY),
                    depthZ = lerp(a.depthZ, b.depthZ),
                    rotationX = lerp(a.rotationX, b.rotationX),
                    rotationY = lerp(a.rotationY, b.rotationY),
                    rotationZ = lerp(a.rotationZ, b.rotationZ),
                    modelScale = lerp(a.modelScale, b.modelScale),
                    scaleX = lerp(a.scaleX, b.scaleX),
                    scaleY = lerp(a.scaleY, b.scaleY),
                    scaleZ = lerp(a.scaleZ, b.scaleZ)
                )
            }
        }
        return base
    }
}
