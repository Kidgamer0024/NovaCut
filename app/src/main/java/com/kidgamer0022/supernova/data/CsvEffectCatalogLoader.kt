package com.kidgamer0022.supernova.data

import com.kidgamer0022.supernova.model.EffectKernel
import com.kidgamer0022.supernova.model.EffectPreset
import java.io.BufferedReader
import java.io.InputStreamReader
import java.util.Locale

internal object CsvEffectCatalogLoader {

    private const val RESOURCE_2400 = "motioncut_2400_effect_ideas.csv"
    private const val RESOURCE_200_POWER = "motioncut_200_power_effects.csv"
    private const val RESOURCE_25000_PRESETS = "motioncut_25000_presets.csv"

    val csvCategories: List<String> = listOf(
        "Color & Grading",
        "Light & Glow",
        "Blur & Focus",
        "Distortion",
        "Glitch & Digital",
        "Particles",
        "Film & Texture",
        "Motion Graphics",
        "Transitions",
        "3D & Depth",
        "Typography",
        "Mask & Matte",
        "Backgrounds",
        "Stylized Looks",
        "Nature & Weather",
        "Sci-Fi & Space",
        "Retro & Analog",
        "Camera & Movement",
        "Lens & Optical",
        "Compositing",
        "Audio-Reactive",
        "Portrait & Subject",
        "UI & Overlay",
        "Finishing & Export Looks"
    )

    val powerEffectCategories: List<String> = listOf(
        "AI Subject",
        "Depth and 3D",
        "Motion Tracking",
        "Time and Motion",
        "Audio Reactive",
        "Transitions",
        "Text and Captions",
        "Color and Light",
        "VFX and Simulation",
        "Creator Tools"
    )

    private data class BaseProfile(
        val kernel: EffectKernel,
        val intensity: Float = 0.62f,
        val speed: Float = 1.0f,
        val paramA: Float = 0.52f,
        val paramB: Float = 0.35f,
        val paramC: Float = 0.48f,
        val colorHex: Long = 0xFF00E5FFL,
        val secondaryColorHex: Long = 0xFFFFFFFFL,
        val supportsSecondaryColor: Boolean = false,
        val paramALabel: String = "Detail",
        val paramBLabel: String = "Phase",
        val paramCLabel: String = "Softness",
        val variantLabel: String = "Alt Mode",
        val defaultVariantEnabled: Boolean = false
    )

    fun loadAllFromResources(): List<EffectPreset> {
        val list2400 = loadFromResources()
        val list200 = loadPowerEffectsFromResources()
        val list25k = load25000PresetsFromResources()
        val combined = ArrayList<EffectPreset>(list2400.size + list200.size + list25k.size)
        combined.addAll(list200)
        combined.addAll(list2400)
        combined.addAll(list25k)
        return combined
    }

    fun loadFromResources(): List<EffectPreset> {
        val stream = CsvEffectCatalogLoader::class.java.classLoader
            ?.getResourceAsStream(RESOURCE_2400)
            ?: return emptyList()

        val presets = ArrayList<EffectPreset>(2400)
        BufferedReader(InputStreamReader(stream, Charsets.UTF_8), 32768).use { reader ->
            var isHeader = true
            reader.forEachLine { rawLine ->
                if (isHeader) {
                    isHeader = false
                    return@forEachLine
                }
                val line = rawLine.trim()
                if (line.isEmpty()) return@forEachLine
                val parts = line.split(',', limit = 4)
                if (parts.size < 4) return@forEachLine
                val csvId = parts[0].trim()
                val category = parts[1].trim().intern()
                val name = parts[2].trim()
                val description = parts[3].trim()
                presets += buildPreset(csvId, category, name, description)
            }
        }
        return presets
    }

    fun loadPowerEffectsFromResources(): List<EffectPreset> {
        val stream = CsvEffectCatalogLoader::class.java.classLoader
            ?.getResourceAsStream(RESOURCE_200_POWER)
            ?: return emptyList()

        val presets = ArrayList<EffectPreset>(200)
        BufferedReader(InputStreamReader(stream, Charsets.UTF_8), 16384).use { reader ->
            var isHeader = true
            reader.forEachLine { rawLine ->
                if (isHeader) {
                    isHeader = false
                    return@forEachLine
                }
                val line = rawLine.trim()
                if (line.isEmpty()) return@forEachLine
                val cols = parseCsvRow(line)
                if (cols.size < 7) return@forEachLine
                val csvId = cols[0].trim()
                val category = cols[1].trim().intern()
                val name = cols[2].trim()
                val shortDesc = cols[3].trim()
                val howToBuild = cols[4].trim()
                val controlsRaw = cols[5].trim()
                val difficulty = cols[6].trim()
                presets += buildPowerEffectPreset(
                    csvId = csvId,
                    category = category,
                    name = name,
                    shortDesc = shortDesc,
                    howToBuild = howToBuild,
                    controlsRaw = controlsRaw,
                    difficulty = difficulty
                )
            }
        }
        return presets
    }

    fun load25000PresetsFromResources(): List<EffectPreset> {
        val stream = CsvEffectCatalogLoader::class.java.classLoader
            ?.getResourceAsStream(RESOURCE_25000_PRESETS)
            ?: return emptyList()

        val presets = ArrayList<EffectPreset>(25000)
        val profileCache = HashMap<String, BaseProfile>(280)
        BufferedReader(InputStreamReader(stream, Charsets.UTF_8), 65536).use { reader ->
            var isHeader = true
            reader.forEachLine { rawLine ->
                if (isHeader) {
                    isHeader = false
                    return@forEachLine
                }
                if (rawLine.isBlank()) return@forEachLine
                val cols = parseCsvRow(rawLine)
                if (cols.size < 6) return@forEachLine
                val csvId = cols[0].trim()
                val category = cols[1].trim().intern()
                val name = cols[2].trim()
                val description = cols[3].trim()
                val baseEffect = cols[4].trim().intern()
                val paramsJson = cols[5].trim()

                val baseLower = baseEffect.lowercase(Locale.US)
                val cacheKey = "$category|$baseLower"
                val baseProfile = profileCache.getOrPut(cacheKey) {
                    resolveBaseProfile(category, baseLower)
                }

                presets += buildJsonPreset(
                    csvId = csvId,
                    category = category,
                    name = name,
                    description = description,
                    baseEffect = baseEffect,
                    baseProfile = baseProfile,
                    paramsJson = paramsJson
                )
            }
        }
        return presets
    }

    internal fun parseCsvRow(line: String): List<String> {
        val result = ArrayList<String>(8)
        val current = StringBuilder(64)
        var inQuotes = false
        var i = 0
        val len = line.length
        while (i < len) {
            val ch = line[i]
            if (inQuotes) {
                if (ch == '"') {
                    if (i + 1 < len && line[i + 1] == '"') {
                        current.append('"')
                        i += 2
                        continue
                    } else {
                        inQuotes = false
                    }
                } else {
                    current.append(ch)
                }
            } else {
                when (ch) {
                    '"' -> inQuotes = true
                    ',' -> {
                        result.add(current.toString())
                        current.setLength(0)
                    }
                    '\r' -> Unit
                    else -> current.append(ch)
                }
            }
            i++
        }
        result.add(current.toString())
        return result
    }

    private fun buildPowerEffectPreset(
        csvId: String,
        category: String,
        name: String,
        shortDesc: String,
        howToBuild: String,
        controlsRaw: String,
        difficulty: String
    ): EffectPreset {
        val nameLower = name.lowercase(Locale.US)
        val descLower = shortDesc.lowercase(Locale.US)
        val profile = resolvePowerEffectProfile(category, nameLower, descLower)

        val controlLabels = controlsRaw.split(',')
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .map { tok ->
                tok.replaceFirstChar { ch ->
                    if (ch.isLowerCase()) ch.titlecase(Locale.US) else ch.toString()
                }.intern()
            }

        val seed = csvId.toIntOrNull() ?: 27401
        val difficultyFactor = when (difficulty.lowercase(Locale.US)) {
            "hard" -> 0.14f
            "medium" -> 0.06f
            else -> 0.0f
        }
        val phaseShift = ((seed % 9) * 0.03f)
        val paramA = (profile.paramA + difficultyFactor * 0.6f).coerceIn(0.12f, 0.96f)
        val paramB = ((profile.paramB + phaseShift) % 1.0f).coerceIn(0.08f, 0.94f)
        val paramC = profile.paramC.coerceIn(0.10f, 0.95f)
        val intensity = (profile.intensity + difficultyFactor).coerceIn(0.28f, 0.96f)

        val tags = buildList {
            add("power".intern())
            add(difficulty.lowercase(Locale.US).intern())
            add(category.lowercase(Locale.US).intern())
            controlLabels.forEach { add(it.lowercase(Locale.US).intern()) }
        }.distinct()

        return EffectPreset(
            id = "power_fx_$csvId",
            name = name,
            category = category,
            kernel = profile.kernel,
            description = "$shortDesc ($difficulty) — $howToBuild",
            defaultIntensity = intensity,
            defaultSpeed = profile.speed,
            defaultParamA = paramA,
            defaultParamB = paramB,
            defaultColorHex = profile.colorHex,
            paramALabel = controlLabels.getOrNull(0) ?: profile.paramALabel,
            paramBLabel = controlLabels.getOrNull(1) ?: profile.paramBLabel,
            defaultParamC = paramC,
            paramCLabel = controlLabels.getOrNull(2) ?: profile.paramCLabel,
            defaultSecondaryColorHex = profile.secondaryColorHex,
            supportsSecondaryColor = profile.supportsSecondaryColor,
            defaultVariantEnabled = difficulty.equals("Hard", ignoreCase = true) || profile.defaultVariantEnabled,
            variantLabel = "${difficulty} Pro Mode",
            tags = tags
        )
    }

    private fun resolvePowerEffectProfile(
        category: String,
        name: String,
        desc: String
    ): BaseProfile {
        val text = "$name $desc"
        // Specific high-accuracy matches first
        return when {
            "neon" in text || "outline" in text || "contour" in text || "rim light" in text || "skeleton" in text || "draw-on" in text ->
                BaseProfile(EffectKernel.NEON_EDGES, 0.76f, 1.15f, 0.62f, 0.45f, 0.48f, 0xFF00E5FFL, 0xFFFF2E93L, true, "Edge Glow", "Pulse", "Spread", "Dual Edge")
            "halation" in text ->
                BaseProfile(EffectKernel.HALATION_RING, 0.72f, 0.90f, 0.58f, 0.35f, 0.55f, 0xFFFF4D6DL, 0xFFFFB020L, true, "Threshold", "Radius", "Tint", "Inner Ring")
            "god ray" in text ->
                BaseProfile(EffectKernel.STARBURST, 0.70f, 0.95f, 0.64f, 0.40f, 0.55f, 0xFFFFE066L, 0xFFFFB020L, true, "Source", "Length", "Decay", "Multi Ray")
            "lens streak" in text || "anamorphic" in text ->
                BaseProfile(EffectKernel.ANAMORPHIC_FLARE, 0.74f, 0.95f, 0.68f, 0.40f, 0.50f, 0xFF38BDF8L, 0xFFFFFFFFL, true, "Threshold", "Length", "Tint", "Cinema Blue")
            "film burn" in text ->
                BaseProfile(EffectKernel.FILM_BURN, 0.76f, 1.05f, 0.62f, 0.32f, 0.55f, 0xFFFF5E36L, 0xFFFFE066L, true, "Spread", "Grain", "Feather", "Reverse Corner")
            "hologram" in text || "holo" in text ->
                BaseProfile(EffectKernel.HOLOGRAM_SCAN, 0.72f, 1.25f, 0.58f, 0.34f, 0.48f, 0xFF00E5FFL, 0xFFD580FFL, true, "Scan Bars", "Flicker", "Opacity", "Vertical Scan")
            "parallax" in text || "3d" in text || "exploded" in text || "cube" in text || "chrome" in text || "extruded" in text ->
                BaseProfile(EffectKernel.PRISM_BEAM, 0.70f, 1.05f, 0.60f, 0.38f, 0.52f, 0xFF38BDF8L, 0xFFD580FFL, true, "Depth", "Orbit", "Material", "Perspective")
            "bokeh" in text || "spotlight" in text ->
                BaseProfile(EffectKernel.BOKEH_BACKDROP, 0.68f, 0.80f, 0.62f, 0.36f, 0.58f, 0xFFFFB020L, 0xFFF472B6L, true, "Aperture", "Squeeze", "Bloom", "Oval Bokeh")
            "tilt" in text || "miniature" in text || "refocus" in text ->
                BaseProfile(EffectKernel.TILT_SHIFT, 0.72f, 0.65f, 0.54f, 0.50f, 0.55f, 0xFF7DD3FCL, 0xFFFFFFFFL, true, "Focus Band", "Aperture", "Pull Time", "Macro")
            "fog" in text || "smoke" in text || "mist" in text || "haze" in text ->
                BaseProfile(EffectKernel.FOG_MIST, 0.66f, 0.75f, 0.60f, 0.40f, 0.64f, 0xFFE2E8F0L, 0xFF94A3B8L, true, "Density", "Drift", "Start Dist", "High Fog")
            "rain" in text || "droplet" in text ->
                BaseProfile(EffectKernel.RAINDROPS, 0.70f, 1.65f, 0.64f, 0.38f, 0.50f, 0xFF93C5FDL, 0xFFFFFFFFL, true, "Rate", "Angle", "Splash", "Storm")
            "ripple" in text || "shockwave" in text || "liquid" in text || "water" in text || "underwater" in text ->
                BaseProfile(EffectKernel.WATER_RIPPLE, 0.68f, 1.15f, 0.56f, 0.34f, 0.48f, 0xFF38BDF8L, 0xFF22D3EEL, true, "Strength", "Ripple", "Tint", "Dual Wave")
            "lightning" in text ->
                BaseProfile(EffectKernel.STROBE_FLASH, 0.74f, 1.75f, 0.52f, 0.30f, 0.45f, 0xFF38BDF8L, 0xFFFFFFFFL, true, "Branches", "Jitter", "Intensity", "Arc Bolt")
            "flash" in text || "snare" in text ->
                BaseProfile(EffectKernel.STROBE_FLASH, 0.72f, 1.70f, 0.50f, 0.28f, 0.42f, 0xFFFFFFFFL, 0xFFFFB020L, true, "Intensity", "Cap", "Decay", "Beat Flash")
            "kaleidoscope" in text ->
                BaseProfile(EffectKernel.KALEIDOSCOPE, 0.72f, 1.10f, 0.64f, 0.35f, 0.50f, 0xFFD580FFL, 0xFF00E5FFL, true, "Segments", "Division", "Spin", "Tempo Lock")
            "datamosh" in text || "pixel sort" in text || "glitch" in text || "block" in text || "shatter" in text ->
                BaseProfile(EffectKernel.GLITCH_BLOCK, 0.74f, 1.55f, 0.64f, 0.44f, 0.44f, 0xFFFF4D6DL, 0xFF00E5FFL, true, "Bleed", "Grid", "Threshold", "Hard Slice")
            "vhs" in text || "tape" in text || "flicker" in text ->
                BaseProfile(EffectKernel.VHS_TRACKING, 0.68f, 1.25f, 0.56f, 0.35f, 0.50f, 0xFF60A5FAL, 0xFFFF2E63L, true, "Speed", "Noise", "Tracking", "Analog")
            "particle" in text || "snow" in text || "dust" in text || "sparks" in text || "leaves" in text || "flame" in text || "burst" in text ->
                BaseProfile(EffectKernel.PARTICLE_SPARK, 0.72f, 1.15f, 0.64f, 0.42f, 0.54f, 0xFFFFB020L, 0xFFFF4D6DL, true, "Count", "Wind", "Size", "Emitter")
            "sketch" in text || "cartoon" in text || "paint" in text || "ink" in text || "scan-line" in text ->
                BaseProfile(EffectKernel.SKETCH_CONTOUR, 0.70f, 0.75f, 0.62f, 0.36f, 0.48f, 0xFFF8FAFCL, 0xFF38BDF8L, true, "Line Width", "Boil Rate", "Levels", "Ink Contour")
            "frost" in text || "glass" in text ->
                BaseProfile(EffectKernel.FROSTED_GLASS, 0.66f, 0.60f, 0.60f, 0.38f, 0.56f, 0xFFBAE6FDL, 0xFFFFFFFFL, true, "Coverage", "Frost", "Dispersion", "Crystal")
            "zoom" in text || "punch" in text || "orbit" in text || "dolly" in text ->
                BaseProfile(EffectKernel.ZOOM_PULSE, 0.70f, 1.45f, 0.58f, 0.34f, 0.48f, 0xFFF43F5EL, 0xFF00E5FFL, true, "Amount", "Decay", "Sensitivity", "Punch")
            "shake" in text || "stabilize" in text || "gyro" in text ->
                BaseProfile(EffectKernel.CAMERA_SHAKE, 0.62f, 1.25f, 0.56f, 0.36f, 0.46f, 0xFF38BDF8L, 0xFFD580FFL, true, "Max Shake", "Threshold", "Smoothness", "Handheld")
            "blur" in text || "smear" in text || "shutter" in text || "whip" in text || "exposure" in text ->
                BaseProfile(EffectKernel.MOTION_BLUR, 0.68f, 1.35f, 0.62f, 0.44f, 0.48f, 0xFFFFFFFFL, 0xFF38BDF8L, true, "Blur", "Angle", "Decay", "Optical Flow")
            "shield" in text || "hex" in text ->
                BaseProfile(EffectKernel.HEX_PIXELATE, 0.72f, 1.05f, 0.58f, 0.40f, 0.50f, 0xFF00E5FFL, 0xFF38BDF8L, true, "Radius", "Impact", "Cell", "Fresnel")
            "spectrum" in text || "waveform" in text || "audio" in text || "voice" in text || "lyric" in text ->
                BaseProfile(EffectKernel.AUDIO_SPECTRUM, 0.76f, 1.60f, 0.64f, 0.48f, 0.52f, 0xFF00E5FFL, 0xFFD580FFL, true, "Gain", "Smoothing", "Bands", "Mirror")
            "rgb" in text || "prism" in text || "refraction" in text ->
                BaseProfile(EffectKernel.CHROMATIC_ABERRATION, 0.68f, 1.20f, 0.58f, 0.36f, 0.44f, 0xFF00E5FFL, 0xFFFF2E63L, true, "Offset", "Band", "Fringe", "Radial")
            "vignette" in text || "crowd" in text || "shadow" in text || "silhouette" in text ->
                BaseProfile(EffectKernel.SHADOW_DROP, 0.72f, 0.60f, 0.56f, 0.40f, 0.56f, 0xFF090D16L, 0xFF38BDF8L, true, "Dim Level", "Angle", "Softness", "Spotlight")
            "restore" in text || "upscale" in text || "sharpen" in text || "clarity" in text || "denoise" in text ->
                BaseProfile(EffectKernel.SHARPEN_CLARITY, 0.66f, 0.50f, 0.68f, 0.30f, 0.42f, 0xFF38BDF8L, 0xFFFFFFFFL, false, "Scale", "Sharpness", "Repair", "Clean Edge")
            else -> fallbackByPowerCategory(category)
        }
    }

    private fun fallbackByPowerCategory(category: String): BaseProfile = when (category) {
        "AI Subject" -> BaseProfile(EffectKernel.EDGE_FEATHER, 0.70f, 0.75f, 0.58f, 0.38f, 0.56f, 0xFF00E5FFL, 0xFFFF2E93L, true, "Mask", "Feather", "Blend", "Subject Matte")
        "Depth and 3D" -> BaseProfile(EffectKernel.PRISM_BEAM, 0.70f, 0.95f, 0.58f, 0.40f, 0.52f, 0xFF818CF8L, 0xFF38BDF8L, true, "Depth", "Orbit", "Softness", "Parallax")
        "Motion Tracking" -> BaseProfile(EffectKernel.TARGET_RETICLE, 0.74f, 1.05f, 0.55f, 0.35f, 0.50f, 0xFF00E5FFL, 0xFFFF4D6DL, true, "Track", "Smoothing", "Offset", "Lock-On")
        "Time and Motion" -> BaseProfile(EffectKernel.MOTION_BLUR, 0.68f, 1.35f, 0.60f, 0.42f, 0.48f, 0xFFD580FFL, 0xFF38BDF8L, true, "Speed", "Delay", "Decay", "Temporal")
        "Audio Reactive" -> BaseProfile(EffectKernel.AUDIO_SPECTRUM, 0.75f, 1.55f, 0.62f, 0.46f, 0.50f, 0xFFEC4899L, 0xFF00E5FFL, true, "Gain", "Sensitivity", "Smoothing", "Beat Sync")
        "Transitions" -> BaseProfile(EffectKernel.LIGHT_SWEEP, 0.74f, 1.30f, 0.58f, 0.34f, 0.48f, 0xFFA855F7L, 0xFF00E5FFL, true, "Duration", "Feather", "Direction", "Cut Sweep")
        "Text and Captions" -> BaseProfile(EffectKernel.HOLOGRAM_SCAN, 0.70f, 1.10f, 0.56f, 0.36f, 0.48f, 0xFFF43F5EL, 0xFFFFB020L, true, "Scale", "Speed", "Style", "Kinetic")
        "Color and Light" -> BaseProfile(EffectKernel.DUOTONE_GRADE, 0.66f, 0.60f, 0.56f, 0.48f, 0.52f, 0xFFFFB020L, 0xFF06B6D4L, true, "Strength", "Warmth", "Balance", "Film Grade")
        "VFX and Simulation" -> BaseProfile(EffectKernel.PARTICLE_SPARK, 0.72f, 1.20f, 0.62f, 0.40f, 0.52f, 0xFF34D399L, 0xFF38BDF8L, true, "Density", "Wind", "Scale", "Sim Step")
        "Creator Tools" -> BaseProfile(EffectKernel.VIEWFINDER_HUD, 0.68f, 0.85f, 0.55f, 0.40f, 0.48f, 0xFFFBBF24L, 0xFF38BDF8L, true, "Threshold", "Padding", "Opacity", "Assist")
        else -> fallbackByCategory(category)
    }

    private fun buildJsonPreset(
        csvId: String,
        category: String,
        name: String,
        description: String,
        baseEffect: String,
        baseProfile: BaseProfile,
        paramsJson: String
    ): EffectPreset {
        var intensity = baseProfile.intensity
        var speed = baseProfile.speed
        var paramA = baseProfile.paramA
        var paramB = baseProfile.paramB
        var paramC = baseProfile.paramC
        var colorHex = baseProfile.colorHex
        var secondaryColorHex = baseProfile.secondaryColorHex
        var supportsSecondary = baseProfile.supportsSecondaryColor
        var variantEnabled = baseProfile.defaultVariantEnabled
        var variantLabel = baseProfile.variantLabel

        var hasTint = false
        parseFlatJson(paramsJson) { key, rawVal, isString ->
            when (key) {
                "tint" -> {
                    parseHexColor(rawVal)?.let { parsed ->
                        colorHex = parsed
                        hasTint = true
                    }
                }
                "intensity" -> {
                    rawVal.toFloatOrNull()?.let { v ->
                        intensity = v.coerceIn(0.18f, 0.98f)
                    }
                }
                "opacity" -> {
                    rawVal.toFloatOrNull()?.let { v ->
                        intensity = ((intensity * 0.55f) + (v * 0.45f)).coerceIn(0.20f, 0.98f)
                    }
                }
                "sensitivity" -> {
                    rawVal.toFloatOrNull()?.let { v ->
                        paramA = (v / 1.5f).coerceIn(0.12f, 0.98f)
                    }
                }
                "scale" -> {
                    rawVal.toFloatOrNull()?.let { v ->
                        paramA = ((v - 0.5f) / 2.0f).coerceIn(0.15f, 0.98f)
                    }
                }
                "density" -> {
                    rawVal.toFloatOrNull()?.let { v ->
                        paramA = if (v > 1.5f) (v / 100f).coerceIn(0.15f, 0.98f) else v.coerceIn(0.15f, 0.98f)
                    }
                }
                "texture_size" -> {
                    rawVal.toFloatOrNull()?.let { v ->
                        paramC = (v / 64f).coerceIn(0.12f, 0.96f)
                    }
                }
                "angle_deg", "direction_deg" -> {
                    rawVal.toFloatOrNull()?.let { deg ->
                        paramB = (((deg % 360f) + 360f) % 360f / 360f).coerceIn(0.04f, 0.96f)
                    }
                }
                "duration_frames" -> {
                    rawVal.toFloatOrNull()?.let { frames ->
                        speed = (30f / frames.coerceAtLeast(6f)).coerceIn(0.25f, 2.8f)
                    }
                }
                "tone" -> if (isString) {
                    when (rawVal) {
                        "flat" -> {
                            paramC = 0.72f
                            intensity = (intensity * 0.85f).coerceIn(0.2f, 0.95f)
                        }
                        "punchy" -> {
                            intensity = (intensity + 0.16f).coerceIn(0.2f, 0.98f)
                            paramC = 0.25f
                            variantEnabled = true
                        }
                        "liftedBlacks" -> {
                            paramC = 0.84f
                        }
                        "deepShadows" -> {
                            paramC = 0.16f
                            variantEnabled = true
                        }
                        "brightAiry" -> {
                            paramC = 0.80f
                            secondaryColorHex = 0xFFFFFFFFL
                            supportsSecondary = true
                        }
                    }
                }
                "timing" -> if (isString) {
                    speed = when (rawVal) {
                        "burst" -> (speed * 1.55f).coerceIn(0.2f, 2.95f)
                        "pulse" -> (speed * 1.25f).coerceIn(0.2f, 2.95f)
                        "rampIn", "rampOut" -> (speed * 0.90f).coerceIn(0.2f, 2.95f)
                        "sine" -> (speed * 0.75f).coerceIn(0.2f, 2.95f)
                        else -> speed
                    }
                }
                "easing" -> if (isString) {
                    variantLabel = when (rawVal) {
                        "bounce" -> "Bounce Curve"
                        "easeIn" -> "Ease In"
                        "easeOut" -> "Ease Out"
                        "easeInOut" -> "Smooth Curve"
                        else -> "Linear"
                    }
                    if (rawVal == "bounce") variantEnabled = true
                }
                "motion" -> if (isString) {
                    when (rawVal) {
                        "burst" -> speed = (speed * 1.6f).coerceIn(0.2f, 2.95f)
                        "swirl" -> {
                            paramB = 0.68f
                            variantEnabled = true
                        }
                        "drift" -> speed = (speed * 0.65f).coerceIn(0.2f, 2.95f)
                        "up" -> paramB = 0.22f
                        "down" -> paramB = 0.78f
                    }
                }
                "palette" -> if (isString && !hasTint) {
                    when (rawVal) {
                        "warm" -> {
                            colorHex = 0xFFFFB020L
                            secondaryColorHex = 0xFFFF5722L
                            supportsSecondary = true
                        }
                        "cool" -> {
                            colorHex = 0xFF38BDF8L
                            secondaryColorHex = 0xFF818CF8L
                            supportsSecondary = true
                        }
                        "mono" -> {
                            colorHex = 0xFFE2E8F0L
                            secondaryColorHex = 0xFF64748BL
                            supportsSecondary = true
                        }
                        "sepia" -> {
                            colorHex = 0xFFD97706L
                            secondaryColorHex = 0xFF78350FL
                            supportsSecondary = true
                        }
                        "vivid" -> {
                            colorHex = 0xFF00E5FFL
                            secondaryColorHex = 0xFFFF2E93L
                            supportsSecondary = true
                        }
                        "faded" -> {
                            colorHex = 0xFFF9A8D4L
                            paramC = 0.78f
                        }
                    }
                }
                "region" -> if (isString) {
                    paramC = when (rawVal) {
                        "center" -> 0.30f
                        "edges" -> 0.78f
                        "background" -> 0.65f
                        "topBottom" -> 0.50f
                        else -> paramC
                    }
                }
                "behavior" -> if (isString) {
                    speed = when (rawVal) {
                        "flicker" -> (speed * 1.7f).coerceIn(0.2f, 2.95f)
                        "pulse" -> (speed * 1.3f).coerceIn(0.2f, 2.95f)
                        "sweep" -> (speed * 1.15f).coerceIn(0.2f, 2.95f)
                        "steady" -> (speed * 0.55f).coerceIn(0.2f, 2.95f)
                        else -> speed
                    }
                }
                "band" -> if (isString) {
                    when (rawVal) {
                        "sub" -> {
                            paramA = 0.85f
                            if (!hasTint) colorHex = 0xFFF43F5EL
                        }
                        "bass" -> {
                            paramA = 0.72f
                            if (!hasTint) colorHex = 0xFFA855F7L
                        }
                        "mid" -> {
                            paramA = 0.54f
                            if (!hasTint) colorHex = 0xFF00E5FFL
                        }
                        "high" -> {
                            paramA = 0.36f
                            if (!hasTint) colorHex = 0xFF10E878L
                        }
                    }
                }
                "blend_mode" -> if (isString) {
                    if (rawVal == "screen" || rawVal == "add") variantEnabled = true
                }
            }
        }

        val seed = csvId.toIntOrNull() ?: 2401
        val jitter = ((seed % 5) - 2) * 0.015f

        return EffectPreset(
            id = "csv_preset_$csvId",
            name = name,
            category = category,
            kernel = baseProfile.kernel,
            description = description,
            defaultIntensity = (intensity + jitter).coerceIn(0.18f, 0.98f),
            defaultSpeed = speed.coerceIn(0.15f, 2.95f),
            defaultParamA = paramA.coerceIn(0.10f, 0.98f),
            defaultParamB = paramB.coerceIn(0.05f, 0.95f),
            defaultColorHex = colorHex,
            paramALabel = baseProfile.paramALabel,
            paramBLabel = baseProfile.paramBLabel,
            defaultParamC = paramC.coerceIn(0.08f, 0.95f),
            paramCLabel = baseProfile.paramCLabel,
            defaultSecondaryColorHex = secondaryColorHex,
            supportsSecondaryColor = supportsSecondary,
            defaultVariantEnabled = variantEnabled,
            variantLabel = variantLabel,
            tags = listOf(category, baseEffect)
        )
    }

    private inline fun parseFlatJson(
        json: String,
        onEntry: (key: String, value: String, isString: Boolean) -> Unit
    ) {
        val len = json.length
        var i = 0
        while (i < len) {
            val kStart = json.indexOf('"', i)
            if (kStart < 0) break
            val kEnd = json.indexOf('"', kStart + 1)
            if (kEnd < 0) break
            val key = json.substring(kStart + 1, kEnd)
            val colon = json.indexOf(':', kEnd + 1)
            if (colon < 0) break
            var vPos = colon + 1
            while (vPos < len && json[vPos] == ' ') vPos++
            if (vPos >= len) break
            if (json[vPos] == '"') {
                val vEnd = json.indexOf('"', vPos + 1)
                if (vEnd < 0) break
                onEntry(key, json.substring(vPos + 1, vEnd), true)
                i = vEnd + 1
            } else {
                var vEnd = vPos
                while (vEnd < len && json[vEnd] != ',' && json[vEnd] != '}') {
                    vEnd++
                }
                onEntry(key, json.substring(vPos, vEnd).trim(), false)
                i = vEnd + 1
            }
        }
    }

    private fun parseHexColor(hex: String): Long? {
        val cleaned = hex.trim().removePrefix("#")
        return when (cleaned.length) {
            6 -> cleaned.toLongOrNull(16)?.let { 0xFF000000L or it }
            8 -> cleaned.toLongOrNull(16)
            else -> null
        }
    }

    private fun buildPreset(
        csvId: String,
        category: String,
        name: String,
        description: String
    ): EffectPreset {
        val treatmentAndBase = extractTreatmentAndBase(name, description)
        val treatment = treatmentAndBase.first
        val base = treatmentAndBase.second
        val baseProfile = resolveBaseProfile(category, base)
        val tuned = applyTreatment(baseProfile, treatment, csvId.toIntOrNull() ?: 1)

        val categoryTokens = category.lowercase(Locale.US)
            .split("&", " ", "-")
            .filter { it.length >= 2 }
        val nameTokens = name.lowercase(Locale.US)
            .split(" ", "-")
            .filter { it.length >= 2 }
        val tags = (listOf(treatment, category.lowercase(Locale.US)) + categoryTokens + nameTokens).distinct()

        return EffectPreset(
            id = "csv_fx_$csvId",
            name = name,
            category = category,
            kernel = tuned.kernel,
            description = description,
            defaultIntensity = tuned.intensity,
            defaultSpeed = tuned.speed,
            defaultParamA = tuned.paramA,
            defaultParamB = tuned.paramB,
            defaultColorHex = tuned.colorHex,
            paramALabel = tuned.paramALabel,
            paramBLabel = tuned.paramBLabel,
            defaultParamC = tuned.paramC,
            paramCLabel = tuned.paramCLabel,
            defaultSecondaryColorHex = tuned.secondaryColorHex,
            supportsSecondaryColor = tuned.supportsSecondaryColor,
            defaultVariantEnabled = tuned.defaultVariantEnabled,
            variantLabel = tuned.variantLabel,
            tags = tags
        )
    }

    private fun extractTreatmentAndBase(name: String, description: String): Pair<String, String> {
        val marker = " treatment to "
        val lowerDesc = description.lowercase(Locale.US)
        val idx = lowerDesc.indexOf(marker)
        if (lowerDesc.startsWith("apply a ") && idx > 8) {
            val treatment = lowerDesc.substring(8, idx).trim()
            val after = lowerDesc.substring(idx + marker.length)
            val base = after.removeSuffix(" for a distinct editable preset.").trim()
            if (treatment.isNotEmpty() && base.isNotEmpty()) {
                return treatment to base
            }
        }
        val firstSpace = name.indexOf(' ')
        return if (firstSpace > 0) {
            name.substring(0, firstSpace).lowercase(Locale.US) to
                name.substring(firstSpace + 1).lowercase(Locale.US)
        } else {
            "standard" to name.lowercase(Locale.US)
        }
    }

    private fun resolveBaseProfile(category: String, base: String): BaseProfile {
        return when {
            // Color & Grading + Color Finishes
            "teal-orange" in base -> BaseProfile(EffectKernel.DUOTONE_GRADE, 0.62f, 0.45f, 0.52f, 0.62f, 0.45f, 0xFF06B6D4L, 0xFFFF6D00L, true, "Warmth", "Teal Mix", "Balance", "Split Tone")
            "crushed black" in base -> BaseProfile(EffectKernel.VIGNETTE, 0.72f, 0.50f, 0.64f, 0.35f, 0.40f, 0xFF090D16L, 0xFF334155L, true, "Shadow Crush", "Feather", "Contrast", "Deep Matte")
            "pastel fade" in base -> BaseProfile(EffectKernel.DUOTONE_GRADE, 0.52f, 0.45f, 0.48f, 0.40f, 0.72f, 0xFFF9A8D4L, 0xFFA5F3FCL, true, "Fade Mix", "Tint Shift", "Softness", "Dream Wash")
            "bleach bypass" in base -> BaseProfile(EffectKernel.SHARPEN_CLARITY, 0.68f, 0.50f, 0.74f, 0.25f, 0.30f, 0xFF94A3B8L, 0xFFE2E8F0L, true, "Contrast", "Silver Mix", "Edge", "High Key")
            "vintage warm" in base -> BaseProfile(EffectKernel.DUOTONE_GRADE, 0.58f, 0.40f, 0.56f, 0.48f, 0.55f, 0xFFF59E0BL, 0xFF92400EL, true, "Amber", "Sepia", "Fade", "Warm Tint")
            "cool moonlight" in base -> BaseProfile(EffectKernel.DUOTONE_GRADE, 0.60f, 0.55f, 0.52f, 0.45f, 0.58f, 0xFF38BDF8L, 0xFF312E81L, true, "Blue Cast", "Night Depth", "Haze", "Silver Moon")
            "golden hour" in base -> BaseProfile(EffectKernel.LIGHT_LEAK, 0.64f, 0.65f, 0.58f, 0.38f, 0.62f, 0xFFFBBF24L, 0xFFFF6B35L, true, "Sun Warmth", "Drift", "Glow", "Horizon Flare")
            "cross-process" in base || "selective color" in base || "subject color pop" in base ->
                BaseProfile(EffectKernel.COLOR_PULSE, 0.60f, 0.75f, 0.62f, 0.40f, 0.45f, 0xFF22D3EEL, 0xFFEC4899L, true, "Chroma", "Hue Shift", "Mix", "Invert Band")
            "matte film" in base -> BaseProfile(EffectKernel.FILM_GRAIN, 0.55f, 0.85f, 0.45f, 0.35f, 0.65f, 0xFFCBD5E1L, 0xFF64748BL, true, "Lift", "Grain", "Matte", "Soft Roll")

            // Light & Glow
            "neon edge" in base || "subject outline" in base || "contour trace" in base || "outline typography" in base || "neon sign" in base ->
                BaseProfile(EffectKernel.NEON_EDGES, 0.74f, 1.1f, 0.60f, 0.45f, 0.45f, 0xFF00E5FFL, 0xFFFF2E93L, true, "Edge Glow", "Pulse", "Spread", "Dual Edge")
            "anamorphic flare" in base -> BaseProfile(EffectKernel.ANAMORPHIC_FLARE, 0.72f, 0.9f, 0.68f, 0.40f, 0.50f, 0xFF38BDF8L, 0xFFFFFFFFL, true, "Streak", "Drift", "Core", "Cinema Blue")
            "light leak" in base -> BaseProfile(EffectKernel.LIGHT_LEAK, 0.70f, 0.85f, 0.60f, 0.35f, 0.58f, 0xFFFF6B35L, 0xFFFBBF24L, true, "Spread", "Flicker", "Feather", "Corner Flip")
            "film burn" in base -> BaseProfile(EffectKernel.FILM_BURN, 0.76f, 1.0f, 0.62f, 0.30f, 0.55f, 0xFFFF5E36L, 0xFFFFE066L, true, "Burn", "Pulse", "Feather", "Opposite Side")
            "halo glow" in base || "subject halo" in base -> BaseProfile(EffectKernel.HALATION_RING, 0.70f, 0.9f, 0.56f, 0.35f, 0.55f, 0xFFFF4D6DL, 0xFFFFB020L, true, "Radius", "Pulse", "Feather", "Inner Ring")
            "prismatic glint" in base || "prism refraction" in base || "rainbow refraction" in base ->
                BaseProfile(EffectKernel.PRISM_SHIFT, 0.66f, 1.15f, 0.65f, 0.45f, 0.50f, 0xFFD580FFL, 0xFF00E5FFL, true, "Dispersion", "Angle", "Spread", "Spectrum")
            "volumetric light rays" in base || "god-ray" in base || "lens starburst" in base || "sunbeam" in base ->
                BaseProfile(EffectKernel.STARBURST, 0.68f, 0.85f, 0.62f, 0.40f, 0.55f, 0xFFFFE066L, 0xFFFFB020L, true, "Ray Span", "Rotation", "Softness", "Multi Ray")
            "laser sweep" in base || "light sweep" in base || "light wrap" in base || "hud sweep" in base || "luma wipe" in base ->
                BaseProfile(EffectKernel.LIGHT_SWEEP, 0.72f, 1.1f, 0.50f, 0.30f, 0.45f, 0xFF00E5FFL, 0xFFFFFFFFL, true, "Beam Width", "Offset", "Sheen", "Reverse Sweep")
            "soft bloom" in base || "highlight bloom" in base || "dreamy diffusion" in base || "audio-driven glow" in base || "screen blend glow" in base || "silhouette glow" in base ->
                BaseProfile(EffectKernel.GLOW, 0.62f, 0.9f, 0.60f, 0.35f, 0.65f, 0xFFFDE68AL, 0xFF38BDF8L, true, "Radius", "Pulse", "Bloom", "Soft Veil")
            "soft spotlight" in base -> BaseProfile(EffectKernel.SPOTLIGHT_BEAM, 0.68f, 0.7f, 0.56f, 0.45f, 0.52f, 0xFFFDE047L, 0xFFFFFFFFL, true, "Cone", "Sway", "Falloff", "Dual Cone")

            // Blur & Focus
            "directional motion blur" in base || "pixel smear" in base || "whip pan" in base ->
                BaseProfile(EffectKernel.MOTION_BLUR, 0.66f, 1.35f, 0.62f, 0.45f, 0.45f, 0xFFFFFFFFL, 0xFF38BDF8L, true, "Streak", "Direction", "Trail", "Bi-Directional")
            "radial zoom blur" in base || "zoom through" in base || "snap zoom" in base || "push-in" in base || "pull-out" in base ->
                BaseProfile(EffectKernel.RADIAL_BLUR, 0.68f, 1.25f, 0.60f, 0.45f, 0.50f, 0xFF00E5FFL, 0xFFFFFFFFL, true, "Zoom Blur", "Spin", "Center Clear", "Inward Pull")
            "tilt-shift" in base || "split diopter" in base ->
                BaseProfile(EffectKernel.TILT_SHIFT, 0.70f, 0.55f, 0.52f, 0.50f, 0.55f, 0xFF7DD3FCL, 0xFFFFFFFFL, false, "Focus Band", "Focus Y", "Falloff", "Vertical Axis")
            "soft gaussian" in base || "focus pull" in base || "background defocus" in base || "soft focus" in base || "background separation" in base ->
                BaseProfile(EffectKernel.GAUSSIAN_BLUR, 0.60f, 0.6f, 0.58f, 0.40f, 0.62f, 0xFFE2E8F0L, 0xFF94A3B8L, false, "Radius", "Breath", "Feather", "Creamy")
            "kaleidoscope" in base -> BaseProfile(EffectKernel.KALEIDOSCOPE, 0.68f, 1.0f, 0.62f, 0.35f, 0.50f, 0xFFD580FFL, 0xFF00E5FFL, true, "Segments", "Spin", "Symmetry", "Mirror Flip")
            "swirl blur" in base || "spin transition" in base ->
                BaseProfile(EffectKernel.VORTEX_SWIRL, 0.70f, 1.4f, 0.60f, 0.35f, 0.50f, 0xFFD580FFL, 0xFF38BDF8L, true, "Arms", "Spin", "Twist", "Reverse Spin")

            // Distortion & Water
            "heat haze" in base || "wave distortion" in base || "turbulent displace" in base || "aurora wave" in base ->
                BaseProfile(EffectKernel.WAVE_WARP, 0.58f, 1.3f, 0.56f, 0.38f, 0.50f, 0xFFFBBF24L, 0xFF38BDF8L, true, "Frequency", "Phase", "Damping", "Vertical Wave")
            "liquid warp" in base || "fluid background" in base || "liquid shapes" in base || "liquid text" in base || "liquid chrome" in base || "morph" in base ->
                BaseProfile(EffectKernel.LIQUID_MESH, 0.72f, 0.95f, 0.58f, 0.35f, 0.55f, 0xFF22D3EEL, 0xFFA855F7L, true, "Blob Scale", "Orbit", "Flow", "Chrome Sheen")
            "ripple" in base || "caustics" in base ->
                BaseProfile(EffectKernel.WATER_RIPPLE, 0.64f, 1.05f, 0.52f, 0.30f, 0.45f, 0xFF38BDF8L, 0xFFFFFFFFL, true, "Ripples", "Phase", "Ring Width", "Dual Drop")
            "fisheye" in base || "bulge" in base || "pinch" in base || "barrel lens" in base || "cosmic lens" in base ->
                BaseProfile(EffectKernel.LENS_DISTORTION, 0.68f, 0.85f, 0.62f, 0.42f, 0.48f, 0xFF38BDF8L, 0xFF10E878L, true, "Curvature", "Ring Size", "Edge Falloff", "Pinch Mode")
            "chromatic" in base || "edge aberration" in base || "rgb split" in base || "analog color bleed" in base ->
                BaseProfile(EffectKernel.CHROMATIC_ABERRATION, 0.66f, 1.15f, 0.56f, 0.35f, 0.42f, 0xFF00E5FFL, 0xFFFF2E63L, true, "Spread", "Angle", "Fringe", "Radial Split")
            "perspective twist" in base || "perspective tunnel" in base || "abstract tunnel" in base || "wormhole tunnel" in base || "orbiting rings" in base || "planet ring" in base ->
                BaseProfile(EffectKernel.TUNNEL_RINGS, 0.72f, 1.35f, 0.56f, 0.45f, 0.50f, 0xFFA855F7L, 0xFF00E5FFL, true, "Ring Count", "Depth", "Warp", "Reverse Flow")

            // Glitch, Digital, Retro & Analog
            "datamosh" in base || "digital tear" in base || "corrupted frame" in base || "glitch" in base && "tracking" !in base ->
                BaseProfile(EffectKernel.GLITCH_BLOCK, 0.72f, 1.6f, 0.62f, 0.45f, 0.42f, 0xFFFF4D6DL, 0xFF00E5FFL, true, "Slice Size", "Jitter", "Chaos", "Hard Block")
            "scanline" in base || "signal interference" in base || "retro tv roll" in base || "old broadcast" in base ->
                BaseProfile(EffectKernel.SCANLINES, 0.62f, 1.1f, 0.55f, 0.35f, 0.45f, 0xFF38BDF8L, 0xFF0F172AL, true, "Line Pitch", "Roll", "Static", "Thick Bars")
            "vhs tracking" in base || "vhs tape" in base ->
                BaseProfile(EffectKernel.VHS_TRACKING, 0.68f, 1.25f, 0.56f, 0.35f, 0.50f, 0xFF60A5FAL, 0xFFFF2E63L, true, "Tape Wear", "Roll", "Chroma", "Heavy Tracking")
            "crt monitor" in base || "retro computer" in base ->
                BaseProfile(EffectKernel.CRT_CURVATURE, 0.70f, 0.85f, 0.60f, 0.40f, 0.50f, 0xFF22D3EEL, 0xFF10E878L, true, "Bezel Curve", "Phosphor", "Vignette", "Green CRT")
            "bitcrush" in base || "pixel sort" in base || "pixel art" in base ->
                BaseProfile(EffectKernel.PIXELATE, 0.68f, 1.0f, 0.48f, 0.50f, 0.40f, 0xFF38BDF8L, 0xFFA855F7L, true, "Block Size", "Grid Alpha", "Quantize", "Hex Mode")

            // Particles & Nature
            "rain" in base -> BaseProfile(EffectKernel.RAINDROPS, 0.68f, 1.7f, 0.62f, 0.35f, 0.48f, 0xFF93C5FDL, 0xFFFFFFFFL, true, "Rainfall", "Wind Slant", "Streak", "Storm Heavy")
            "confetti" in base -> BaseProfile(EffectKernel.CONFETTI_FALL, 0.74f, 1.2f, 0.66f, 0.45f, 0.50f, 0xFFF472B6L, 0xFFFBBF24L, true, "Density", "Tumble", "Scale", "Wide Burst")
            "stardust" in base || "meteor" in base || "quantum" in base || "spark" in base || "firefly" in base ->
                BaseProfile(EffectKernel.SPARKLE_GLITTER, 0.72f, 1.25f, 0.60f, 0.40f, 0.52f, 0xFFFFFFFFL, 0xFFFFE066L, true, "Count", "Twinkle", "Flare Size", "Diamond")
            "dust motes" in base || "snowfall" in base || "ember" in base || "bubble" in base || "wind leaves" in base || "music particle" in base || "particle backdrop" in base ->
                BaseProfile(EffectKernel.PARTICLE_SPARK, 0.66f, 0.95f, 0.60f, 0.40f, 0.52f, 0xFFFFB020L, 0xFFFFFFFFL, true, "Density", "Drift", "Size", "Upward Float")

            // Film & Texture + Stylized
            "scratched film" in base || "gate weave" in base || "8mm" in base ->
                BaseProfile(EffectKernel.OLD_FILM_SCRATCH, 0.64f, 1.15f, 0.55f, 0.45f, 0.45f, 0xFFD6B98CL, 0xFFF59E0BL, true, "Scratches", "Flicker", "Weave", "Heavy Gate")
            "35mm grain" in base || "fine grain" in base || "color noise" in base || "animated noise" in base ->
                BaseProfile(EffectKernel.FILM_GRAIN, 0.54f, 1.0f, 0.52f, 0.40f, 0.45f, 0xFFF8FAFCL, 0xFF94A3B8L, true, "Density", "Texture", "Chroma", "Coarse")
            "halftone" in base || "comic book" in base || "posterized" in base ->
                BaseProfile(EffectKernel.COMIC_INK_DOTS, 0.66f, 0.75f, 0.54f, 0.30f, 0.50f, 0xFF38BDF8L, 0xFFFFB020L, true, "Dot Grid", "Phase", "Dot Size", "Center Pop")
            "watercolor" in base || "oil paint" in base || "pencil sketch" in base || "ink bleed" in base ->
                BaseProfile(EffectKernel.SKETCH_CONTOUR, 0.68f, 0.55f, 0.60f, 0.35f, 0.48f, 0xFFF8FAFCL, 0xFF94A3B8L, true, "Ink Weight", "Hatching", "Wash", "Dark Ink")
            "paper" in base || "canvas" in base || "grunge" in base || "lens dirt" in base ->
                BaseProfile(EffectKernel.FROSTED_GLASS, 0.60f, 0.5f, 0.58f, 0.35f, 0.55f, 0xFFE2E8F0L, 0xFFD6B98CL, true, "Texture", "Grain", "Softness", "Heavy Fiber")

            // Motion Graphics, Sci-Fi, HUD, Audio-Reactive, Camera
            "speed lines" in base || "dynamic streaks" in base || "kinetic lines" in base ->
                BaseProfile(EffectKernel.SPEED_LINES, 0.72f, 1.6f, 0.62f, 0.45f, 0.45f, 0xFFFFFFFFL, 0xFF00E5FFL, true, "Density", "Clear Center", "Length", "Manga Bold")
            "grid" in base || "low-poly" in base || "geometric wallpaper" in base || "map grid" in base ->
                BaseProfile(EffectKernel.GRID_MATRIX, 0.62f, 0.95f, 0.52f, 0.30f, 0.45f, 0xFF10E878L, 0xFF38BDF8L, true, "Cell Size", "Scroll", "Line Width", "Isometric")
            "hologram" in base || "data stream" in base || "typewriter" in base || "kinetic typography" in base || "text trail" in base || "text reveal" in base || "metallic title" in base || "y2k chrome" in base ->
                BaseProfile(EffectKernel.HOLOGRAM_SCAN, 0.68f, 1.2f, 0.56f, 0.32f, 0.48f, 0xFF00E5FFL, 0xFFD580FFL, true, "Scan Bars", "Drift", "Band Width", "Vertical Scan")
            "reticle" in base ->
                BaseProfile(EffectKernel.TARGET_RETICLE, 0.74f, 1.0f, 0.52f, 0.28f, 0.50f, 0xFF00E5FFL, 0xFFFF4D6DL, true, "Diameter", "Angle", "Arc Sweep", "Spin Lock")
            "hud" in base || "dashboard" in base || "corner brackets" in base || "scanner interface" in base || "alien interface" in base || "timecode" in base || "progress bar" in base || "floating labels" in base ->
                BaseProfile(EffectKernel.VIEWFINDER_HUD, 0.76f, 1.0f, 0.55f, 0.45f, 0.45f, 0xFF00E5FFL, 0xFFFF4D6DL, true, "Bracket", "Pulse", "Detail", "Telemetry")
            "spectrum" in base || "waveform" in base || "cassette visualizer" in base || "bass ring" in base ->
                BaseProfile(EffectKernel.AUDIO_SPECTRUM, 0.75f, 1.6f, 0.62f, 0.48f, 0.50f, 0xFF00E5FFL, 0xFFD580FFL, true, "Amplitude", "Spread", "Smoothing", "Mirror Bars")
            "beat pulse" in base || "zoom pulse" in base || "geometric pulse" in base ->
                BaseProfile(EffectKernel.ZOOM_PULSE, 0.66f, 1.45f, 0.56f, 0.32f, 0.45f, 0xFFF43F5EL, 0xFF00E5FFL, true, "Pulse Depth", "Phase", "Decay", "Double Beat")
            "beat flash" in base || "light flash" in base || "lightning" in base || "plasma arc" in base ->
                BaseProfile(EffectKernel.STROBE_FLASH, 0.68f, 1.8f, 0.48f, 0.25f, 0.40f, 0xFFFFFFFFL, 0xFF38BDF8L, true, "Duty Cycle", "Phase", "Decay", "Soft Flash")
            "handheld shake" in base || "kick drum" in base || "camera roll" in base || "dutch angle" in base || "smooth dolly" in base || "orbit camera" in base || "speed ramp" in base || "freeze-frame" in base ->
                BaseProfile(EffectKernel.CAMERA_SHAKE, 0.56f, 1.15f, 0.52f, 0.35f, 0.45f, 0xFF38BDF8L, 0xFFD580FFL, true, "Amplitude", "Freq", "Smooth", "Handheld Drift")

            // Backgrounds, Atmospheric Mist, Masks, Framing, 3D
            "aurora" in base -> BaseProfile(EffectKernel.AURORA_RIBBONS, 0.70f, 0.85f, 0.60f, 0.35f, 0.55f, 0xFF10B981L, 0xFF38BDF8L, true, "Ribbon", "Sway", "Glow", "Polar Shift")
            "cloud" in base || "mist" in base -> BaseProfile(EffectKernel.FOG_MIST, 0.64f, 0.55f, 0.60f, 0.40f, 0.65f, 0xFFE2E8F0L, 0xFF94A3B8L, true, "Mist Depth", "Drift", "Softness", "High Fog")
            "starfield" in base || "cosmic nebula" in base -> BaseProfile(EffectKernel.STARFIELD_WARP, 0.76f, 1.2f, 0.65f, 0.48f, 0.50f, 0xFFF8FAFCL, 0xFF818CF8L, true, "Density", "Streak", "Depth", "Hyper Warp")
            "gradient mesh" in base || "fractal" in base || "plasma" in base || "abstract ribbon" in base || "energy shield" in base ->
                BaseProfile(EffectKernel.PLASMA_WAVE, 0.72f, 1.0f, 0.56f, 0.40f, 0.52f, 0xFF38BDF8L, 0xFFD580FFL, true, "Scale", "Flow", "Blend", "Harmonic")
            "bokeh" in base -> BaseProfile(EffectKernel.BOKEH_BACKDROP, 0.64f, 0.75f, 0.60f, 0.35f, 0.58f, 0xFFFFB020L, 0xFFF472B6L, true, "Orb Size", "Motion", "Blur", "Hex Bokeh")
            "letterbox" in base -> BaseProfile(EffectKernel.CINEMA_BARS, 0.90f, 0.5f, 0.45f, 0.0f, 0.15f, 0xFF05070BL, 0xFFFFFFFFL, false, "Bar Height", "Soft Edge", "Margin", "2.39:1")
            "feathered" in base || "matte" in base || "mask" in base || "foreground cutout" in base ->
                BaseProfile(EffectKernel.EDGE_FEATHER, 0.70f, 0.5f, 0.58f, 0.35f, 0.60f, 0xFF090D16L, 0xFF38BDF8L, true, "Feather", "Corner", "Mask Mix", "Invert Matte")
            "split" in base || "mirror" in base || "reflection" in base ->
                BaseProfile(EffectKernel.MIRROR_SPLIT, 0.66f, 0.6f, 0.40f, 0.20f, 0.35f, 0xFF38BDF8L, 0xFFFF4D6DL, true, "Splits", "Tilt", "Offset", "Quad Split")
            "polaroid" in base || "floating" in base || "shadow lift" in base || "paper cutout" in base || "clay render" in base ->
                BaseProfile(EffectKernel.SHADOW_DROP, 0.72f, 0.45f, 0.52f, 0.40f, 0.55f, 0xFF00E5FFL, 0xFFFFFFFFL, true, "Depth", "Border", "Shadow", "Elevated")
            "3d" in base || "extrusion" in base || "volumetric cube" in base || "parallax" in base || "infinite room" in base || "depth" in base ->
                BaseProfile(EffectKernel.PRISM_BEAM, 0.68f, 1.0f, 0.58f, 0.35f, 0.50f, 0xFF38BDF8L, 0xFFD580FFL, true, "Depth", "Orbit", "Beam", "Perspective")
            "vignette" in base -> BaseProfile(EffectKernel.VIGNETTE, 0.68f, 0.8f, 0.58f, 0.45f, 0.55f, 0xFF0A0A0FL, 0xFF1E293BL, false, "Radius", "Feather", "Falloff", "Soft Oval")
            "sharpen" in base || "edge contrast" in base || "clean digital" in base || "highlight roll-off" in base ->
                BaseProfile(EffectKernel.SHARPEN_CLARITY, 0.60f, 0.4f, 0.65f, 0.30f, 0.40f, 0xFF38BDF8L, 0xFFFFFFFFL, false, "Clarity", "Highlight", "Roll-Off", "Micro Edge")

            else -> fallbackByCategory(category)
        }
    }

    private fun fallbackByCategory(category: String): BaseProfile = when (category) {
        "Color & Grading" -> BaseProfile(EffectKernel.DUOTONE_GRADE, 0.60f, 0.5f, 0.52f, 0.45f, 0.50f, 0xFF06B6D4L, 0xFFFFB020L, true)
        "Light & Glow" -> BaseProfile(EffectKernel.GLOW, 0.64f, 0.9f, 0.60f, 0.35f, 0.55f, 0xFFFFB020L, 0xFFFFFFFFL, true)
        "Blur & Focus" -> BaseProfile(EffectKernel.GAUSSIAN_BLUR, 0.60f, 0.6f, 0.58f, 0.40f, 0.60f, 0xFF7DD3FCL, 0xFFFFFFFFL, false)
        "Distortion" -> BaseProfile(EffectKernel.WAVE_WARP, 0.60f, 1.1f, 0.54f, 0.35f, 0.48f, 0xFF38BDF8L, 0xFFD580FFL, true)
        "Glitch & Digital" -> BaseProfile(EffectKernel.GLITCH_BLOCK, 0.70f, 1.5f, 0.60f, 0.40f, 0.45f, 0xFFFF4D6DL, 0xFF00E5FFL, true)
        "Particles" -> BaseProfile(EffectKernel.PARTICLE_SPARK, 0.68f, 1.0f, 0.60f, 0.40f, 0.50f, 0xFFFFB020L, 0xFFFFFFFFL, true)
        "Film & Texture" -> BaseProfile(EffectKernel.FILM_GRAIN, 0.56f, 1.0f, 0.52f, 0.40f, 0.48f, 0xFFD6B98CL, 0xFFF8FAFCL, true)
        "Motion Graphics" -> BaseProfile(EffectKernel.PRISM_BEAM, 0.68f, 1.2f, 0.58f, 0.35f, 0.50f, 0xFF00E5FFL, 0xFFD580FFL, true)
        "Transitions" -> BaseProfile(EffectKernel.LIGHT_SWEEP, 0.72f, 1.3f, 0.55f, 0.30f, 0.45f, 0xFF38BDF8L, 0xFFFFFFFFL, true)
        "3D & Depth" -> BaseProfile(EffectKernel.TUNNEL_RINGS, 0.68f, 1.0f, 0.56f, 0.40f, 0.50f, 0xFFA855F7L, 0xFF38BDF8L, true)
        "Typography" -> BaseProfile(EffectKernel.NEON_EDGES, 0.70f, 1.0f, 0.56f, 0.40f, 0.45f, 0xFF00E5FFL, 0xFFFFB020L, true)
        "Mask & Matte" -> BaseProfile(EffectKernel.EDGE_FEATHER, 0.70f, 0.5f, 0.56f, 0.35f, 0.58f, 0xFF090D16L, 0xFF38BDF8L, true)
        "Backgrounds" -> BaseProfile(EffectKernel.PLASMA_WAVE, 0.72f, 0.95f, 0.56f, 0.40f, 0.52f, 0xFF38BDF8L, 0xFFD580FFL, true)
        "Stylized Looks" -> BaseProfile(EffectKernel.COMIC_INK_DOTS, 0.66f, 0.8f, 0.55f, 0.35f, 0.50f, 0xFF38BDF8L, 0xFFFFB020L, true)
        "Nature & Weather" -> BaseProfile(EffectKernel.FOG_MIST, 0.65f, 0.8f, 0.58f, 0.40f, 0.58f, 0xFF34D399L, 0xFFBAE6FDL, true)
        "Sci-Fi & Space" -> BaseProfile(EffectKernel.STARFIELD_WARP, 0.74f, 1.2f, 0.62f, 0.45f, 0.50f, 0xFF00E5FFL, 0xFFA855F7L, true)
        "Retro & Analog" -> BaseProfile(EffectKernel.VHS_CHROMA_SHIFT, 0.68f, 1.2f, 0.55f, 0.35f, 0.48f, 0xFFFF2E63L, 0xFF00E5FFL, true)
        "Camera & Movement" -> BaseProfile(EffectKernel.CAMERA_SHAKE, 0.58f, 1.2f, 0.52f, 0.35f, 0.45f, 0xFFD580FFL, 0xFF38BDF8L, true)
        "Lens & Optical" -> BaseProfile(EffectKernel.LENS_DISTORTION, 0.66f, 0.9f, 0.58f, 0.40f, 0.50f, 0xFF38BDF8L, 0xFFFFFFFFL, true)
        "Compositing" -> BaseProfile(EffectKernel.AMBIENT_BACKDROP, 0.64f, 0.85f, 0.55f, 0.40f, 0.55f, 0xFF00E5FFL, 0xFFD580FFL, true)
        "Audio-Reactive" -> BaseProfile(EffectKernel.AUDIO_SPECTRUM, 0.74f, 1.5f, 0.60f, 0.45f, 0.50f, 0xFF00E5FFL, 0xFFF43F5EL, true)
        "Portrait & Subject" -> BaseProfile(EffectKernel.HALATION_RING, 0.66f, 0.85f, 0.55f, 0.35f, 0.55f, 0xFFF472B6L, 0xFFFFE066L, true)
        "UI & Overlay" -> BaseProfile(EffectKernel.VIEWFINDER_HUD, 0.74f, 1.0f, 0.55f, 0.45f, 0.45f, 0xFF00E5FFL, 0xFFFBBF24L, true)
        else -> BaseProfile(EffectKernel.SHARPEN_CLARITY, 0.60f, 0.5f, 0.60f, 0.35f, 0.45f, 0xFF38BDF8L, 0xFFFFFFFFL, false)
    }

    private fun applyTreatment(base: BaseProfile, treatment: String, seed: Int): BaseProfile {
        val phaseShift = ((seed % 7) * 0.04f)
        val t = when (treatment) {
            "subtle" -> base.copy(intensity = base.intensity * 0.48f, speed = base.speed * 0.75f, paramC = (base.paramC + 0.16f).coerceIn(0f, 1f))
            "intense" -> base.copy(intensity = (base.intensity + 0.25f).coerceIn(0.76f, 0.96f), paramA = (base.paramA + 0.18f).coerceIn(0f, 1f))
            "soft" -> base.copy(intensity = base.intensity * 0.74f, paramC = 0.84f, defaultVariantEnabled = false)
            "hard" -> base.copy(intensity = (base.intensity + 0.20f).coerceIn(0.75f, 0.94f), paramC = 0.16f, defaultVariantEnabled = true)
            "slow" -> base.copy(speed = (base.speed * 0.42f).coerceIn(0.15f, 2.5f))
            "fast" -> base.copy(speed = (base.speed * 1.85f).coerceIn(0.6f, 2.9f))
            "mini" -> base.copy(intensity = base.intensity * 0.68f, paramA = 0.26f, paramC = 0.28f)
            "wide" -> base.copy(paramA = 0.86f, paramC = 0.74f, intensity = (base.intensity + 0.08f).coerceIn(0f, 1f))
            "fine" -> base.copy(paramA = 0.84f, paramC = 0.22f, intensity = base.intensity * 0.82f)
            "ultra" -> base.copy(intensity = 0.94f, paramA = 0.90f, speed = (base.speed * 1.28f).coerceIn(0.2f, 2.9f))
            "warm" -> base.copy(colorHex = 0xFFFFB020L, secondaryColorHex = 0xFFFF5722L, supportsSecondaryColor = true)
            "cool" -> base.copy(colorHex = 0xFF38BDF8L, secondaryColorHex = 0xFF818CF8L, supportsSecondaryColor = true)
            "monochrome" -> base.copy(colorHex = 0xFFE2E8F0L, secondaryColorHex = 0xFF64748BL, supportsSecondaryColor = true)
            "pastel" -> base.copy(colorHex = 0xFFF9A8D4L, secondaryColorHex = 0xFFA5F3FCL, supportsSecondaryColor = true, intensity = base.intensity * 0.82f)
            "neon" -> base.copy(colorHex = 0xFF00E5FFL, secondaryColorHex = 0xFFFF2E93L, supportsSecondaryColor = true, intensity = (base.intensity + 0.14f).coerceIn(0f, 0.95f))
            "metallic" -> base.copy(colorHex = 0xFFCBD5E1L, secondaryColorHex = 0xFFF59E0BL, supportsSecondaryColor = true, paramC = 0.30f)
            "glass" -> base.copy(colorHex = 0xFFBAE6FDL, secondaryColorHex = 0xFFFFFFFFL, supportsSecondaryColor = true, paramC = 0.72f)
            "liquid" -> base.copy(colorHex = 0xFF22D3EEL, secondaryColorHex = 0xFF38BDF8L, supportsSecondaryColor = true, speed = (base.speed * 1.15f).coerceIn(0.2f, 2.9f))
            "electric" -> base.copy(colorHex = 0xFF00E5FFL, secondaryColorHex = 0xFFA855F7L, supportsSecondaryColor = true, speed = (base.speed * 1.45f).coerceIn(0.2f, 2.9f), intensity = (base.intensity + 0.12f).coerceIn(0f, 0.95f))
            "dream" -> base.copy(colorHex = 0xFFFDE68AL, secondaryColorHex = 0xFFF472B6L, supportsSecondaryColor = true, paramC = 0.88f, speed = (base.speed * 0.65f).coerceIn(0.15f, 2.5f))
            "retro" -> base.copy(colorHex = 0xFFF59E0BL, secondaryColorHex = 0xFFEF4444L, supportsSecondaryColor = true, paramA = (base.paramA + 0.10f).coerceIn(0f, 1f))
            "futuristic" -> base.copy(colorHex = 0xFF00E5FFL, secondaryColorHex = 0xFF10E878L, supportsSecondaryColor = true, speed = (base.speed * 1.2f).coerceIn(0.2f, 2.9f))
            "organic" -> base.copy(colorHex = 0xFF34D399L, secondaryColorHex = 0xFFFBBF24L, supportsSecondaryColor = true, speed = (base.speed * 0.82f).coerceIn(0.2f, 2.5f), paramC = 0.68f)
            "geometric" -> base.copy(paramA = 0.76f, paramC = 0.22f, defaultVariantEnabled = true)
            "minimal" -> base.copy(intensity = base.intensity * 0.56f, paramA = 0.34f)
            "maximal" -> base.copy(intensity = 0.92f, paramA = 0.92f, paramB = 0.76f)
            "clean" -> base.copy(colorHex = 0xFFF8FAFCL, paramC = 0.18f, intensity = base.intensity * 0.80f)
            "grungy" -> base.copy(colorHex = 0xFFD97706L, secondaryColorHex = 0xFF78350FL, supportsSecondaryColor = true, paramA = 0.80f, intensity = 0.82f)
            "glowing" -> base.copy(colorHex = 0xFF38BDF8L, secondaryColorHex = 0xFFFFFFFFL, supportsSecondaryColor = true, intensity = (base.intensity + 0.16f).coerceIn(0f, 0.95f), paramC = 0.78f)
            "matte" -> base.copy(colorHex = 0xFF94A3B8L, paramC = 0.62f, intensity = base.intensity * 0.68f)
            "vertical" -> base.copy(paramB = 0.25f, defaultVariantEnabled = true)
            "horizontal" -> base.copy(paramB = 0.50f, defaultVariantEnabled = false)
            "diagonal" -> base.copy(paramB = 0.38f, paramA = (base.paramA + 0.08f).coerceIn(0f, 1f))
            "circular" -> base.copy(paramB = 0.65f, paramC = 0.60f, defaultVariantEnabled = true)
            "radial" -> base.copy(paramB = 0.72f, paramA = (base.paramA + 0.14f).coerceIn(0f, 1f))
            "layered" -> base.copy(intensity = (base.intensity + 0.10f).coerceIn(0f, 0.95f), paramC = 0.66f, supportsSecondaryColor = true)
            "framed" -> base.copy(paramA = 0.46f, paramC = 0.34f, defaultVariantEnabled = true)
            "floating" -> base.copy(speed = (base.speed * 0.75f).coerceIn(0.2f, 2.5f), paramC = 0.64f)
            "mirrored" -> base.copy(paramB = 0.55f, defaultVariantEnabled = true, supportsSecondaryColor = true)
            "split" -> base.copy(paramB = 0.48f, paramA = 0.52f, defaultVariantEnabled = true, supportsSecondaryColor = true)
            else -> base
        }
        return t.copy(
            intensity = t.intensity.coerceIn(0.20f, 0.98f),
            speed = t.speed.coerceIn(0.15f, 2.95f),
            paramA = t.paramA.coerceIn(0.10f, 0.98f),
            paramB = ((t.paramB + phaseShift) % 1.0f).coerceIn(0.05f, 0.95f),
            paramC = t.paramC.coerceIn(0.08f, 0.95f)
        )
    }
}
