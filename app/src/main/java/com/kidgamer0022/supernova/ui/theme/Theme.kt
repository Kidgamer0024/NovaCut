package com.kidgamer0022.supernova.ui.theme

import android.content.Context
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import kotlin.math.abs

object ThemeManager {
    private const val PREFS_NAME = "motioncut_theme_prefs"
    private const val KEY_THEME = "selected_theme_preset"
    private const val KEY_CUSTOM_THEMES = "custom_themes_json"
    private const val KEY_ACTIVE_CUSTOM_ID = "active_custom_theme_id"
    private const val KEY_UI_STYLE = "ui_style_name"
    private const val KEY_CORNER_RADIUS = "ui_corner_radius_dp"
    private const val KEY_BUTTON_SCALE = "ui_button_scale"
    private const val KEY_BG_IMAGE_URI = "ui_bg_image_uri"
    private const val KEY_BG_SCRIM_ALPHA = "ui_bg_scrim_alpha"

    private val _currentTheme = MutableStateFlow(AppThemePreset.MONOCHROME)
    val currentTheme: StateFlow<AppThemePreset> = _currentTheme.asStateFlow()

    private val _customThemes = MutableStateFlow<List<CustomThemeDefinition>>(emptyList())
    val customThemes: StateFlow<List<CustomThemeDefinition>> = _customThemes.asStateFlow()

    private val _activeCustomThemeId = MutableStateFlow<String?>(null)
    val activeCustomThemeId: StateFlow<String?> = _activeCustomThemeId.asStateFlow()

    private val _activePalette = MutableStateFlow(paletteForPreset(AppThemePreset.MONOCHROME))
    val activePalette: StateFlow<StudioPalette> = _activePalette.asStateFlow()

    private val _activeThemeName = MutableStateFlow(AppThemePreset.MONOCHROME.displayName)
    val activeThemeName: StateFlow<String> = _activeThemeName.asStateFlow()

    private val _uiConfig = MutableStateFlow(StudioUiConfig())
    val uiConfig: StateFlow<StudioUiConfig> = _uiConfig.asStateFlow()

    private var initialized = false

    fun initialize(context: Context, forceReload: Boolean = false) {
        if (initialized && !forceReload) return
        initialized = true
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val savedName = prefs.getString(KEY_THEME, AppThemePreset.MONOCHROME.name)
        _currentTheme.value = runCatching {
            AppThemePreset.valueOf(savedName ?: AppThemePreset.MONOCHROME.name)
        }.getOrDefault(AppThemePreset.MONOCHROME)

        val customJson = prefs.getString(KEY_CUSTOM_THEMES, null)
        _customThemes.value = decodeCustomThemes(customJson)

        val savedCustomId = prefs.getString(KEY_ACTIVE_CUSTOM_ID, null)
        _activeCustomThemeId.value = savedCustomId?.takeIf { id ->
            _customThemes.value.any { it.id == id }
        }

        val uiStyle = runCatching {
            StudioUiStyle.valueOf(prefs.getString(KEY_UI_STYLE, StudioUiStyle.OBSIDIAN_MINIMAL.name) ?: StudioUiStyle.OBSIDIAN_MINIMAL.name)
        }.getOrDefault(StudioUiStyle.OBSIDIAN_MINIMAL)
        val cornerDp = prefs.getFloat(KEY_CORNER_RADIUS, uiStyle.recommendedCornerDp).coerceIn(0f, 30f)
        val btnScale = prefs.getFloat(KEY_BUTTON_SCALE, uiStyle.recommendedScale).coerceIn(0.8f, 1.35f)
        val bgUri = prefs.getString(KEY_BG_IMAGE_URI, null)?.takeIf { uriStr ->
            if (uriStr.startsWith("file://")) {
                val p = Uri.parse(uriStr).path
                p != null && File(p).exists()
            } else {
                uriStr.isNotBlank()
            }
        }
        val bgScrim = prefs.getFloat(KEY_BG_SCRIM_ALPHA, 0.72f).coerceIn(0.25f, 0.95f)
        _uiConfig.value = StudioUiConfig(
            uiStyle = uiStyle,
            cornerRadiusDp = cornerDp,
            buttonScale = btnScale,
            backgroundImageUri = bgUri,
            backgroundScrimAlpha = bgScrim
        )

        recomputeActivePalette()
    }

    fun setTheme(preset: AppThemePreset, context: Context? = null) {
        _currentTheme.value = preset
        _activeCustomThemeId.value = null
        recomputeActivePalette()
        context?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            ?.edit()
            ?.putString(KEY_THEME, preset.name)
            ?.remove(KEY_ACTIVE_CUSTOM_ID)
            ?.apply()
    }

    fun selectCustomTheme(themeId: String, context: Context? = null): Boolean {
        val found = _customThemes.value.firstOrNull { it.id == themeId } ?: return false
        _activeCustomThemeId.value = found.id
        recomputeActivePalette()
        context?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            ?.edit()
            ?.putString(KEY_ACTIVE_CUSTOM_ID, found.id)
            ?.apply()
        return true
    }

    fun setUiStyle(style: StudioUiStyle, applyStyleDefaults: Boolean = true, context: Context? = null) {
        val current = _uiConfig.value
        val next = if (applyStyleDefaults) {
            current.copy(
                uiStyle = style,
                cornerRadiusDp = style.recommendedCornerDp,
                buttonScale = style.recommendedScale
            )
        } else {
            current.copy(uiStyle = style)
        }
        _uiConfig.value = next
        persistUiConfig(context, next)
    }

    fun setCornerRadiusDp(radiusDp: Float, context: Context? = null) {
        val next = _uiConfig.value.copy(cornerRadiusDp = radiusDp.coerceIn(0f, 30f))
        _uiConfig.value = next
        persistUiConfig(context, next)
    }

    fun setButtonScale(scale: Float, context: Context? = null) {
        val next = _uiConfig.value.copy(buttonScale = scale.coerceIn(0.8f, 1.35f))
        _uiConfig.value = next
        persistUiConfig(context, next)
    }

    fun setBackgroundScrimAlpha(alpha: Float, context: Context? = null) {
        val next = _uiConfig.value.copy(backgroundScrimAlpha = alpha.coerceIn(0.25f, 0.95f))
        _uiConfig.value = next
        persistUiConfig(context, next)
    }

    fun setBackgroundImageUri(uri: Uri?, context: Context? = null) {
        val persistedUriStr = if (uri == null) {
            null
        } else if (context != null && uri.scheme == "content") {
            copyWallpaperToInternalStorage(context, uri)?.toString() ?: uri.toString()
        } else {
            uri.toString()
        }
        val next = _uiConfig.value.copy(backgroundImageUri = persistedUriStr)
        _uiConfig.value = next
        persistUiConfig(context, next)
    }

    fun resetUiConfig(context: Context? = null) {
        val next = StudioUiConfig()
        _uiConfig.value = next
        persistUiConfig(context, next)
    }

    private fun copyWallpaperToInternalStorage(context: Context, uri: Uri): Uri? {
        return runCatching {
            val appCtx = context.applicationContext ?: context
            val dir = File(appCtx.filesDir, "theme_wallpapers").apply { mkdirs() }
            dir.listFiles()?.forEach { old -> if (old.isFile) old.delete() }
            val outFile = File(dir, "wallpaper_${abs(uri.toString().hashCode())}.jpg")
            appCtx.contentResolver.openInputStream(uri)?.use { input ->
                outFile.outputStream().use { output ->
                    input.copyTo(output, bufferSize = 16 * 1024)
                }
            }
            if (outFile.exists() && outFile.length() > 0L) Uri.fromFile(outFile) else null
        }.getOrNull()
    }

    private fun persistUiConfig(context: Context?, config: StudioUiConfig) {
        context?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            ?.edit()
            ?.putString(KEY_UI_STYLE, config.uiStyle.name)
            ?.putFloat(KEY_CORNER_RADIUS, config.cornerRadiusDp)
            ?.putFloat(KEY_BUTTON_SCALE, config.buttonScale)
            ?.putFloat(KEY_BG_SCRIM_ALPHA, config.backgroundScrimAlpha)
            ?.apply {
                if (config.backgroundImageUri == null) {
                    remove(KEY_BG_IMAGE_URI)
                } else {
                    putString(KEY_BG_IMAGE_URI, config.backgroundImageUri)
                }
            }
            ?.apply()
    }

    fun saveCustomTheme(
        theme: CustomThemeDefinition,
        applyImmediately: Boolean = true,
        context: Context? = null
    ) {
        val sanitized = theme.copy(
            name = theme.name.trim().ifBlank { "Custom Theme ${_customThemes.value.size + 1}" }
        )
        val updated = _customThemes.value.toMutableList().apply {
            val idx = indexOfFirst { it.id == sanitized.id }
            if (idx >= 0) set(idx, sanitized) else add(0, sanitized)
        }
        _customThemes.value = updated
        if (applyImmediately) {
            _activeCustomThemeId.value = sanitized.id
        }
        recomputeActivePalette()
        context?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            ?.edit()
            ?.putString(KEY_CUSTOM_THEMES, encodeCustomThemes(updated))
            ?.apply {
                if (applyImmediately) putString(KEY_ACTIVE_CUSTOM_ID, sanitized.id)
            }
            ?.apply()
    }

    fun deleteCustomTheme(themeId: String, context: Context? = null) {
        val updated = _customThemes.value.filterNot { it.id == themeId }
        _customThemes.value = updated
        val wasActive = _activeCustomThemeId.value == themeId
        if (wasActive) {
            _activeCustomThemeId.value = null
        }
        recomputeActivePalette()
        context?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            ?.edit()
            ?.putString(KEY_CUSTOM_THEMES, encodeCustomThemes(updated))
            ?.apply {
                if (wasActive) remove(KEY_ACTIVE_CUSTOM_ID)
            }
            ?.apply()
    }

    private fun recomputeActivePalette() {
        val activeCustom = _activeCustomThemeId.value?.let { id ->
            _customThemes.value.firstOrNull { it.id == id }
        }
        if (activeCustom != null) {
            _activePalette.value = paletteForCustomTheme(activeCustom)
            _activeThemeName.value = activeCustom.name
        } else {
            val presetPalette = paletteForPreset(_currentTheme.value)
            _activePalette.value = presetPalette
            _activeThemeName.value = _currentTheme.value.displayName
        }
    }

    private fun encodeCustomThemes(list: List<CustomThemeDefinition>): String {
        val array = JSONArray()
        list.forEach { item ->
            array.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("name", item.name)
                    put("isLight", item.isLight)
                    put("backgroundHex", item.backgroundHex)
                    put("surfaceHex", item.surfaceHex)
                    put("accentPrimaryHex", item.accentPrimaryHex)
                    put("accentSecondaryHex", item.accentSecondaryHex)
                    put("accentTertiaryHex", item.accentTertiaryHex)
                }
            )
        }
        return array.toString()
    }

    private fun decodeCustomThemes(raw: String?): List<CustomThemeDefinition> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    val id = obj.optString("id").takeIf { it.isNotBlank() } ?: continue
                    add(
                        CustomThemeDefinition(
                            id = id,
                            name = obj.optString("name", "Custom Theme"),
                            isLight = obj.optBoolean("isLight", false),
                            backgroundHex = obj.optLong("backgroundHex", 0xFF0A0D14),
                            surfaceHex = obj.optLong("surfaceHex", 0xFF141926),
                            accentPrimaryHex = obj.optLong("accentPrimaryHex", 0xFF00E5FF),
                            accentSecondaryHex = obj.optLong("accentSecondaryHex", 0xFFA855F7),
                            accentTertiaryHex = obj.optLong("accentTertiaryHex", 0xFFFFB020)
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }
}

val LocalStudioPalette = staticCompositionLocalOf {
    paletteForPreset(AppThemePreset.MONOCHROME)
}

val LocalStudioUiConfig = staticCompositionLocalOf {
    StudioUiConfig()
}

@Composable
fun studioPalette(): StudioPalette = LocalStudioPalette.current

@Composable
fun studioUiConfig(): StudioUiConfig = LocalStudioUiConfig.current

@Composable
fun StudioWallpaperBackdrop(
    modifier: Modifier = Modifier
) {
    val palette = studioPalette()
    val uiConfig = studioUiConfig()
    Box(modifier = modifier.fillMaxSize().background(palette.darkBg)) {
        val bgUri = uiConfig.backgroundImageUri
        if (!bgUri.isNullOrBlank()) {
            AsyncImage(
                model = Uri.parse(bgUri),
                contentDescription = "Studio background wallpaper",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(palette.darkBg.copy(alpha = uiConfig.backgroundScrimAlpha))
            )
        }
    }
}

@Composable
fun MyApplicationTheme(
    themePreset: AppThemePreset = AppThemePreset.MONOCHROME,
    studioPaletteOverride: StudioPalette? = null,
    uiConfig: StudioUiConfig = StudioUiConfig(),
    appLanguage: AppLanguage = AppLanguage.ENGLISH,
    content: @Composable () -> Unit
) {
    val basePalette = studioPaletteOverride ?: paletteForPreset(themePreset)
    val styleAlpha = if (uiConfig.backgroundImageUri != null) {
        uiConfig.uiStyle.surfaceAlpha.coerceAtMost(0.74f)
    } else {
        uiConfig.uiStyle.surfaceAlpha
    }
    val palette = if (styleAlpha < 0.99f) {
        basePalette.copy(
            surface = basePalette.surface.copy(alpha = (styleAlpha + 0.04f).coerceAtMost(1f)),
            surfaceVariant = basePalette.surfaceVariant.copy(alpha = (styleAlpha + 0.06f).coerceAtMost(1f)),
            cardBg = basePalette.cardBg.copy(alpha = (styleAlpha + 0.08f).coerceAtMost(1f)),
            dockBg = basePalette.dockBg.copy(alpha = (styleAlpha + 0.08f).coerceAtMost(1f)),
            panelBg = basePalette.panelBg.copy(alpha = styleAlpha)
        )
    } else {
        basePalette
    }

    val radius = uiConfig.cornerRadiusDp.coerceIn(0f, 30f)
    val dynamicShapes = Shapes(
        extraSmall = RoundedCornerShape((radius * 0.45f).dp),
        small = RoundedCornerShape((radius * 0.65f).dp),
        medium = RoundedCornerShape(radius.dp),
        large = RoundedCornerShape((radius * 1.25f).coerceAtMost(32f).dp),
        extraLarge = RoundedCornerShape((radius * 1.45f).coerceAtMost(36f).dp)
    )

    val fontFamily = when {
        uiConfig.uiStyle.useMonospaceFont -> FontFamily.Monospace
        uiConfig.uiStyle.useSerifFont -> FontFamily.Serif
        else -> FontFamily.Default
    }
    val dynamicTypography = Typography.copy(
        displayLarge = Typography.displayLarge.copy(fontFamily = fontFamily),
        headlineMedium = Typography.headlineMedium.copy(fontFamily = fontFamily),
        titleLarge = Typography.titleLarge.copy(fontFamily = fontFamily),
        titleMedium = Typography.titleMedium.copy(fontFamily = fontFamily),
        titleSmall = Typography.titleSmall.copy(fontFamily = fontFamily),
        bodyLarge = Typography.bodyLarge.copy(fontFamily = fontFamily),
        bodyMedium = Typography.bodyMedium.copy(fontFamily = fontFamily),
        bodySmall = Typography.bodySmall.copy(fontFamily = fontFamily),
        labelLarge = Typography.labelLarge.copy(fontFamily = fontFamily),
        labelMedium = Typography.labelMedium.copy(fontFamily = fontFamily),
        labelSmall = Typography.labelSmall.copy(fontFamily = fontFamily)
    )

    val colorScheme = if (palette.isLight) {
        lightColorScheme(
            primary = palette.accentPrimary,
            onPrimary = palette.onAccentPrimary,
            primaryContainer = palette.accentContainer,
            onPrimaryContainer = palette.onAccentContainer,
            secondary = palette.accentSecondary,
            onSecondary = palette.onAccentPrimary,
            tertiary = palette.accentTertiary,
            error = palette.danger,
            background = palette.darkBg,
            onBackground = palette.textPrimary,
            surface = palette.surface,
            onSurface = palette.textPrimary,
            surfaceVariant = palette.surfaceVariant,
            onSurfaceVariant = palette.textSecondary,
            outline = palette.border,
            outlineVariant = palette.divider
        )
    } else {
        darkColorScheme(
            primary = palette.accentPrimary,
            onPrimary = palette.onAccentPrimary,
            primaryContainer = palette.accentContainer,
            onPrimaryContainer = palette.onAccentContainer,
            secondary = palette.accentSecondary,
            onSecondary = palette.onAccentPrimary,
            tertiary = palette.accentTertiary,
            error = palette.danger,
            background = palette.darkBg,
            onBackground = palette.textPrimary,
            surface = palette.surface,
            onSurface = palette.textPrimary,
            surfaceVariant = palette.surfaceVariant,
            onSurfaceVariant = palette.textSecondary,
            outline = palette.border,
            outlineVariant = palette.divider
        )
    }

    val localizedStrings = appStringsFor(appLanguage)
    CompositionLocalProvider(
        LocalStudioPalette provides palette,
        LocalStudioUiConfig provides uiConfig,
        LocalAppStrings provides localizedStrings
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = dynamicTypography,
            shapes = dynamicShapes,
            content = content
        )
    }
}
