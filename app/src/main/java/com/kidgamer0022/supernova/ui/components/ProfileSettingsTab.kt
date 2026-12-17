package com.kidgamer0022.supernova.ui.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kidgamer0022.supernova.data.EditorUiMode
import com.kidgamer0022.supernova.data.StudioSettingsManager
import com.kidgamer0022.supernova.engine.gpu.PreviewRenderScale
import com.kidgamer0022.supernova.model.AspectRatio
import com.kidgamer0022.supernova.model.ExportResolution
import com.kidgamer0022.supernova.model.FrameRate
import com.kidgamer0022.supernova.ui.CloudSyncState
import com.kidgamer0022.supernova.ui.EditorViewModel
import com.kidgamer0022.supernova.ui.theme.AppLanguage
import com.kidgamer0022.supernova.ui.theme.StudioUiStyle
import com.kidgamer0022.supernova.ui.theme.ThemeManager
import com.kidgamer0022.supernova.ui.theme.studioPalette
import com.kidgamer0022.supernova.ui.theme.studioStrings
import com.kidgamer0022.supernova.ui.theme.studioUiConfig

@Composable
fun ProfileSettingsTab(
    viewModel: EditorViewModel,
    userDisplayName: String?,
    userEmail: String?,
    cloudSyncState: CloudSyncState,
    contentPadding: PaddingValues,
    onSignOutClicked: (() -> Unit)?,
    onSignInClicked: (() -> Unit)?,
    onOpenThemePicker: () -> Unit,
    onOpenVideoLibrary: () -> Unit,
    showEmbeddedSettings: Boolean = true,
    onOpenSettingsTab: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val palette = studioPalette()
    val uiConfig = studioUiConfig()
    val strings = studioStrings()
    val context = LocalContext.current

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(
                start = 16.dp,
                end = 16.dp,
                top = contentPadding.calculateTopPadding() + 12.dp,
                bottom = contentPadding.calculateBottomPadding() + 24.dp
            ),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 640.dp)
                .testTag("profile_settings_tab_root"),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Profile Header Card
            SettingsSectionHeader(title = "CREATOR PROFILE")
            Surface(
                color = palette.surface,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, palette.border),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("profile_card")
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        val initial = (userDisplayName?.firstOrNull()
                            ?: userEmail?.firstOrNull()
                            ?: 'N').uppercaseChar()
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(palette.accentContainer)
                                .border(1.5.dp, palette.accentPrimary, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            if (userDisplayName.isNullOrBlank() && userEmail.isNullOrBlank()) {
                                Icon(
                                    imageVector = Icons.Default.Person,
                                    contentDescription = "Profile avatar",
                                    tint = palette.accentPrimary,
                                    modifier = Modifier.size(24.dp)
                                )
                            } else {
                                Text(
                                    text = initial.toString(),
                                    color = palette.onAccentContainer,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 18.sp
                                )
                            }
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = userDisplayName?.takeIf { it.isNotBlank() } ?: "Guest Creator",
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.textPrimary,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = userEmail?.takeIf { it.isNotBlank() }
                                    ?: "Local-only workspace • Sign in to sync projects",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textMuted,
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    // Cloud sync status + retry
                    val (syncLabel, syncTint, syncIcon) = when (cloudSyncState) {
                        is CloudSyncState.Synced -> Triple("Cloud Sync Active", palette.success, Icons.Default.CloudDone)
                        is CloudSyncState.Syncing -> Triple("Syncing Cloud...", palette.accentPrimary, Icons.Default.CloudSync)
                        is CloudSyncState.Error -> Triple("Cloud Sync Error", palette.danger, Icons.Default.CloudOff)
                        CloudSyncState.LocalOnly -> Triple("Local Room Database Only", palette.textMuted, Icons.Default.Storage)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = syncIcon,
                                contentDescription = syncLabel,
                                tint = syncTint,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = syncLabel,
                                color = syncTint,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        if (cloudSyncState is CloudSyncState.Error) {
                            OutlinedButton(
                                onClick = { viewModel.retryCloudSync() },
                                border = BorderStroke(1.dp, palette.danger),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("profile_retry_sync_button")
                            ) {
                                Text("Retry Sync", color = palette.danger, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    if (onSignOutClicked != null) {
                        OutlinedButton(
                            onClick = onSignOutClicked,
                            border = BorderStroke(1.dp, palette.border),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("sign_out_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Logout,
                                contentDescription = null,
                                tint = palette.textSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Sign Out",
                                color = palette.textPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                        }
                    } else if (onSignInClicked != null) {
                        Button(
                            onClick = onSignInClicked,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.accentPrimary,
                                contentColor = palette.onAccentPrimary
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("header_sign_in_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Login,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Sign In with Google",
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            }

            if (showEmbeddedSettings) {
                HorizontalDivider(color = palette.divider)

                StudioSettingsContent(
                    viewModel = viewModel,
                    onOpenThemePicker = onOpenThemePicker,
                    onOpenVideoLibrary = onOpenVideoLibrary,
                    onAddVideoToLibrary = onOpenVideoLibrary,
                    footerExtra = {
                        OutlinedButton(
                            onClick = {
                                StudioSettingsManager.resetToDefaults(context)
                                ThemeManager.resetUiConfig(context)
                                val defaults = StudioSettingsManager.settings.value
                                viewModel.setHardwareAccelerationEnabled(defaults.defaultHardwareAcceleration)
                                viewModel.setPreviewRenderScale(defaults.defaultPreviewScale)
                                viewModel.setMagneticSnapEnabled(defaults.defaultMagneticSnap)
                                viewModel.setUseProxiesEnabled(defaults.defaultUseProxies)
                            },
                            border = BorderStroke(1.dp, palette.border),
                            shape = uiConfig.buttonShape,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(uiConfig.scaledDp(48f))
                                .testTag("settings_reset_defaults_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.RestartAlt,
                                contentDescription = null,
                                tint = palette.textSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.resetDefaults, color = palette.textSecondary, fontSize = 12.sp)
                        }
                    }
                )
            } else {
                HorizontalDivider(color = palette.divider)
                if (onOpenSettingsTab != null) {
                    Surface(
                        color = palette.cardBg,
                        shape = uiConfig.cardShape,
                        border = BorderStroke(1.dp, palette.accentPrimary.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .clip(uiConfig.cardShape)
                            .clickable(onClick = onOpenSettingsTab)
                            .testTag("profile_open_settings_button")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Settings,
                                    contentDescription = strings.settingsTitle,
                                    tint = palette.accentPrimary,
                                    modifier = Modifier.size(22.dp)
                                )
                                Column {
                                    Text(
                                        text = strings.settingsTitle,
                                        color = palette.textPrimary,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp
                                    )
                                    Text(
                                        text = "${strings.languageLabel} • 10 UI Styles • ${strings.backgroundImageLabel}",
                                        color = palette.textMuted,
                                        fontSize = 11.sp
                                    )
                                }
                            }
                            Text(
                                text = strings.openStudio,
                                color = palette.accentPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
                OutlinedButton(
                    onClick = onOpenThemePicker,
                    border = BorderStroke(1.dp, palette.border),
                    shape = uiConfig.buttonShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(uiConfig.scaledDp(48f))
                        .testTag("profile_open_themes_button")
                ) {
                    Icon(Icons.Default.Palette, contentDescription = null, tint = palette.accentPrimary, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(strings.customThemes, color = palette.textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                }
                OutlinedButton(
                    onClick = onOpenVideoLibrary,
                    border = BorderStroke(1.dp, palette.border),
                    shape = uiConfig.buttonShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(uiConfig.scaledDp(48f))
                        .testTag("profile_open_library_button")
                ) {
                    Icon(Icons.Default.VideoLibrary, contentDescription = null, tint = palette.accentSecondary, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(strings.videoLibrary, color = palette.textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StudioSettingsContent(
    viewModel: EditorViewModel? = null,
    onOpenThemePicker: () -> Unit,
    onOpenVideoLibrary: (() -> Unit)? = null,
    onAddVideoToLibrary: (() -> Unit)? = null,
    footerExtra: (@Composable () -> Unit)? = null
) {
    val palette = studioPalette()
    val uiConfig = studioUiConfig()
    val strings = studioStrings()
    val context = LocalContext.current
    val settings by StudioSettingsManager.settings.collectAsStateWithLifecycle()
    val activeThemeName by ThemeManager.activeThemeName.collectAsStateWithLifecycle()

    val wallpaperPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            ThemeManager.setBackgroundImageUri(uri, context)
        }
    }

    var cacheRefreshTick by remember { mutableIntStateOf(0) }
    var cacheFeedback by remember { mutableStateOf<String?>(null) }
    val cacheStats = remember(cacheRefreshTick) {
        StudioSettingsManager.computeCacheStats(context)
    }

    var adminKeyInput by remember { mutableStateOf("") }
    var adminKeyVisible by remember { mutableStateOf(false) }
    var adminStatusFeedback by remember { mutableStateOf<String?>(null) }
    var adminIsSubmitting by remember { mutableStateOf(false) }
    val isAdminUnlocked = viewModel?.videoLibraryAdminUnlocked?.collectAsStateWithLifecycle()?.value ?: false

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // -1. Workspace UI Mode Switcher (Standard Mobile vs Professional Workstation)
        SettingsSectionHeader(title = strings.workspaceUiMode.uppercase())
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("settings_ui_mode_row"),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            EditorUiMode.entries.forEach { mode ->
                val isSelected = settings.editorUiMode == mode
                val displayTitle = when (mode) {
                    EditorUiMode.SIMPLE -> strings.uiModeSimple
                    EditorUiMode.STANDARD -> strings.uiModeStandard
                    EditorUiMode.PROFESSIONAL -> strings.uiModeProfessional
                }
                Surface(
                    color = if (isSelected) palette.accentContainer else palette.surfaceVariant,
                    shape = uiConfig.cardShape,
                    border = BorderStroke(
                        width = if (isSelected) 1.5.dp else 1.dp,
                        color = if (isSelected) palette.accentPrimary else palette.border
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .clip(uiConfig.cardShape)
                        .clickable { StudioSettingsManager.setEditorUiMode(mode, context) }
                        .testTag("settings_ui_mode_${mode.name.lowercase()}")
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 9.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = displayTitle,
                            color = if (isSelected) palette.onAccentContainer else palette.textPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = mode.tagline,
                            color = if (isSelected) palette.onAccentContainer.copy(alpha = 0.85f) else palette.textMuted,
                            fontSize = 10.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        HorizontalDivider(color = palette.divider)

        // 0. Language Selector (10 Languages)
        SettingsSectionHeader(title = strings.languageLabel.uppercase())
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("settings_language_flow")
        ) {
            AppLanguage.entries.forEach { lang ->
                val active = settings.appLanguage == lang
                Surface(
                    color = if (active) palette.accentContainer else palette.surfaceVariant,
                    shape = uiConfig.chipShape,
                    border = BorderStroke(if (active) 1.5.dp else 1.dp, if (active) palette.accentPrimary else palette.border),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(uiConfig.chipShape)
                        .clickable { StudioSettingsManager.setAppLanguage(lang, context) }
                        .testTag("settings_lang_${lang.code}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Language,
                            contentDescription = null,
                            tint = if (active) palette.onAccentContainer else palette.textMuted,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = lang.nativeName,
                            color = if (active) palette.onAccentContainer else palette.textPrimary,
                            fontSize = 11.sp,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                }
            }
        }

        HorizontalDivider(color = palette.divider)

        // 1. Appearance, Custom Themes, 10 UI Styles, Corners, Button Scale & Wallpaper
        SettingsSectionHeader(title = strings.customThemes.uppercase())
        Surface(
            color = palette.cardBg,
            shape = uiConfig.cardShape,
            border = BorderStroke(1.dp, palette.border),
            modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .clip(uiConfig.cardShape)
                .clickable(onClick = onOpenThemePicker)
                .testTag("settings_open_themes_button")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(uiConfig.chipShape)
                            .background(palette.darkBg)
                            .border(1.dp, palette.border, uiConfig.chipShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(14.dp)
                                .clip(CircleShape)
                                .background(palette.accentPrimary)
                        )
                    }
                    Column {
                        Text(
                            text = "$activeThemeName • ${uiConfig.uiStyle.displayName}",
                            color = palette.textPrimary,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Tap to switch or build custom color themes",
                            color = palette.textMuted,
                            fontSize = 11.sp
                        )
                    }
                }
                Icon(
                    imageVector = Icons.Default.Palette,
                    contentDescription = "Customize Theme",
                    tint = palette.accentPrimary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        Text("${strings.uiStyleLabel} (10 Presets)", color = palette.textSecondary, fontSize = 11.sp)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            StudioUiStyle.entries.forEach { style ->
                val isStyleSel = uiConfig.uiStyle == style
                Surface(
                    color = if (isStyleSel) palette.accentContainer else palette.surfaceVariant,
                    shape = uiConfig.chipShape,
                    border = BorderStroke(
                        width = if (isStyleSel) 1.5.dp else 1.dp,
                        color = if (isStyleSel) palette.accentPrimary else palette.border
                    ),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(uiConfig.chipShape)
                        .clickable {
                            ThemeManager.setUiStyle(style, applyStyleDefaults = true, context = context)
                        }
                        .testTag("settings_ui_style_${style.name.lowercase()}")
                ) {
                    Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)) {
                        Text(
                            text = style.displayName,
                            color = if (isStyleSel) palette.onAccentContainer else palette.textPrimary,
                            fontWeight = if (isStyleSel) FontWeight.Bold else FontWeight.SemiBold,
                            fontSize = 11.sp
                        )
                        Text(
                            text = "${style.recommendedCornerDp.toInt()}dp • ${(style.recommendedScale * 100).toInt()}%",
                            color = if (isStyleSel) palette.onAccentContainer.copy(alpha = 0.8f) else palette.textMuted,
                            fontSize = 9.sp
                        )
                    }
                }
            }
        }

        // Corner Roundness Slider
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(strings.cornerRadiusLabel, color = palette.textSecondary, fontSize = 11.sp)
                Text("${uiConfig.cornerRadiusDp.toInt()} dp", color = palette.accentPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
            Slider(
                value = uiConfig.cornerRadiusDp,
                onValueChange = { ThemeManager.setCornerRadiusDp(it, context) },
                valueRange = 0f..30f,
                colors = SliderDefaults.colors(
                    thumbColor = palette.accentPrimary,
                    activeTrackColor = palette.accentPrimary,
                    inactiveTrackColor = palette.border
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_corner_radius_slider")
            )
        }

        // Button Size Slider
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(strings.buttonSizeLabel, color = palette.textSecondary, fontSize = 11.sp)
                Text("${(uiConfig.buttonScale * 100).toInt()}%", color = palette.accentPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
            Slider(
                value = uiConfig.buttonScale,
                onValueChange = { ThemeManager.setButtonScale(it, context) },
                valueRange = 0.8f..1.35f,
                colors = SliderDefaults.colors(
                    thumbColor = palette.accentPrimary,
                    activeTrackColor = palette.accentPrimary,
                    inactiveTrackColor = palette.border
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_button_scale_slider")
            )
        }

        // Background Wallpaper Controls
        Text(strings.backgroundImageLabel, color = palette.textSecondary, fontSize = 11.sp)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = {
                    wallpaperPickerLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                border = BorderStroke(1.dp, palette.accentPrimary),
                shape = uiConfig.buttonShape,
                modifier = Modifier
                    .weight(1f)
                    .height(uiConfig.scaledDp(46f))
                    .testTag("settings_pick_wallpaper_button")
            ) {
                Icon(Icons.Default.Image, contentDescription = null, tint = palette.accentPrimary, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(strings.pickBackgroundImage, color = palette.accentPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }

            if (uiConfig.backgroundImageUri != null) {
                OutlinedButton(
                    onClick = { ThemeManager.setBackgroundImageUri(null, context) },
                    border = BorderStroke(1.dp, palette.danger),
                    shape = uiConfig.buttonShape,
                    modifier = Modifier
                        .height(uiConfig.scaledDp(46f))
                        .testTag("settings_clear_wallpaper_button")
                ) {
                    Text(strings.clearBackgroundImage, color = palette.danger, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        if (uiConfig.backgroundImageUri != null) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(strings.backgroundDimLabel, color = palette.textSecondary, fontSize = 11.sp)
                    Text("${(uiConfig.backgroundScrimAlpha * 100).toInt()}%", color = palette.accentPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
                Slider(
                    value = uiConfig.backgroundScrimAlpha,
                    onValueChange = { ThemeManager.setBackgroundScrimAlpha(it, context) },
                    valueRange = 0.25f..0.95f,
                    colors = SliderDefaults.colors(
                        thumbColor = palette.accentPrimary,
                        activeTrackColor = palette.accentPrimary,
                        inactiveTrackColor = palette.border
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_wallpaper_dim_slider")
                )
            }
        }

        // 2. New Project Defaults
        SettingsSectionHeader(title = "NEW PROJECT DEFAULTS")
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Default Aspect Ratio", color = palette.textSecondary, fontSize = 11.sp)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(
                    AspectRatio.PORTRAIT_9_16,
                    AspectRatio.LANDSCAPE_16_9,
                    AspectRatio.SQUARE_1_1,
                    AspectRatio.CINEMATIC_21_9
                ).forEach { ratio ->
                    val isSel = settings.defaultAspectRatio == ratio
                    SettingsChoiceChip(
                        label = ratio.ratioText,
                        selected = isSel,
                        onClick = {
                            StudioSettingsManager.updateSettings(context) {
                                it.copy(defaultAspectRatio = ratio)
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("settings_aspect_${ratio.name.lowercase()}")
                    )
                }
            }

            Text("Default Frame Rate", color = palette.textSecondary, fontSize = 11.sp)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(FrameRate.FPS_24, FrameRate.FPS_30, FrameRate.FPS_60).forEach { fps ->
                    val isSel = settings.defaultFrameRate == fps
                    SettingsChoiceChip(
                        label = "${fps.fps} fps",
                        selected = isSel,
                        onClick = {
                            StudioSettingsManager.updateSettings(context) {
                                it.copy(defaultFrameRate = fps)
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("settings_fps_${fps.fps}")
                    )
                }
            }

            Text("Default Export Resolution", color = palette.textSecondary, fontSize = 11.sp)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ExportResolution.entries.forEach { res ->
                    val isSel = settings.defaultExportResolution == res
                    SettingsChoiceChip(
                        label = when (res) {
                            ExportResolution.HD_720P -> "720p"
                            ExportResolution.FHD_1080P -> "1080p"
                            ExportResolution.UHD_4K -> "4K"
                        },
                        selected = isSel,
                        onClick = {
                            StudioSettingsManager.updateSettings(context) {
                                it.copy(defaultExportResolution = res)
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("settings_res_${res.name.lowercase()}")
                    )
                }
            }

            Text("Default New Layer Duration", color = palette.textSecondary, fontSize = 11.sp)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(3000L, 4000L, 5000L, 6000L).forEach { durMs ->
                    val isSel = settings.defaultClipDurationMs == durMs
                    SettingsChoiceChip(
                        label = "${durMs / 1000L}s",
                        selected = isSel,
                        onClick = {
                            StudioSettingsManager.updateSettings(context) {
                                it.copy(defaultClipDurationMs = durMs)
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("settings_clip_dur_${durMs / 1000L}s")
                    )
                }
            }
        }

        HorizontalDivider(color = palette.divider)

        // 3. Editor & Render Pipeline
        SettingsSectionHeader(title = "TIMELINE & RENDER PIPELINE")
        SettingsToggleRow(
            title = "Hardware GPU Acceleration",
            subtitle = "Use GLES20 hardware compositor when available",
            checked = settings.defaultHardwareAcceleration,
            onCheckedChange = { enabled ->
                StudioSettingsManager.updateSettings(context) {
                    it.copy(defaultHardwareAcceleration = enabled)
                }
                viewModel?.setHardwareAccelerationEnabled(enabled)
            },
            testTag = "settings_hw_accel_switch"
        )

        Text("Preview Render Scale", color = palette.textSecondary, fontSize = 11.sp)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            PreviewRenderScale.entries.forEach { scale ->
                val isSel = settings.defaultPreviewScale == scale
                SettingsChoiceChip(
                    label = scale.label,
                    selected = isSel,
                    onClick = {
                        StudioSettingsManager.updateSettings(context) {
                            it.copy(defaultPreviewScale = scale)
                        }
                        viewModel?.setPreviewRenderScale(scale)
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("settings_scale_${scale.name.lowercase()}")
                )
            }
        }

        SettingsToggleRow(
            title = "Magnetic Timeline Snapping",
            subtitle = "Snap clip edges to playhead and adjacent clips",
            checked = settings.defaultMagneticSnap,
            onCheckedChange = { enabled ->
                StudioSettingsManager.updateSettings(context) {
                    it.copy(defaultMagneticSnap = enabled)
                }
                viewModel?.setMagneticSnapEnabled(enabled)
            },
            testTag = "settings_magnetic_snap_switch"
        )

        SettingsToggleRow(
            title = "Prefer 720p Proxy Playback",
            subtitle = "Use lightweight proxies for smoother 4K scrubbing",
            checked = settings.defaultUseProxies,
            onCheckedChange = { enabled ->
                StudioSettingsManager.updateSettings(context) {
                    it.copy(defaultUseProxies = enabled)
                }
                viewModel?.setUseProxiesEnabled(enabled)
            },
            testTag = "settings_use_proxies_switch"
        )

        HorizontalDivider(color = palette.divider)

        // 4. Cache & Storage
        SettingsSectionHeader(title = "CACHE & STORAGE")
        Surface(
            color = palette.surfaceVariant,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, palette.border),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Proxy & GPU Texture Cache",
                        color = palette.textPrimary,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp
                    )
                    Text(
                        text = cacheFeedback
                            ?: "${cacheStats.proxyFileCount} proxy file(s) • ${cacheStats.totalKb} KB used",
                        color = if (cacheFeedback != null) palette.success else palette.textMuted,
                        fontSize = 11.sp
                    )
                }
                Button(
                    onClick = {
                        val freedKb = StudioSettingsManager.clearCaches(context)
                        cacheRefreshTick += 1
                        cacheFeedback = "Cleared $freedKb KB"
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.cardBg,
                        contentColor = palette.textPrimary
                    ),
                    border = BorderStroke(1.dp, palette.border),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("settings_clear_cache_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.CleaningServices,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text("Clear", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        // 5. Video Library Admin Access
        if (viewModel != null) {
            HorizontalDivider(color = palette.border.copy(alpha = 0.5f))
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SettingsSectionHeader("VIDEO LIBRARY ADMIN")
                    if (isAdminUnlocked) {
                        Surface(
                            color = palette.success.copy(alpha = 0.15f),
                            shape = RoundedCornerShape(6.dp),
                            border = BorderStroke(1.dp, palette.success.copy(alpha = 0.4f))
                        ) {
                            Text(
                                text = "ADMIN ACTIVE",
                                color = palette.success,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                if (!isAdminUnlocked) {
                    Text(
                        text = "Enter your admin master key to publish new videos to the cloud video library, update metadata, or delete clips.",
                        color = palette.textSecondary,
                        fontSize = 11.sp
                    )

                    OutlinedTextField(
                        value = adminKeyInput,
                        onValueChange = {
                            adminKeyInput = it
                            adminStatusFeedback = null
                        },
                        label = { Text("Admin Master Key", fontSize = 12.sp) },
                        singleLine = true,
                        visualTransformation = if (adminKeyVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(
                            onDone = {
                                if (adminKeyInput.isNotBlank() && !adminIsSubmitting) {
                                    adminIsSubmitting = true
                                    viewModel.unlockVideoLibraryAdmin(adminKeyInput.trim()) { res ->
                                        adminIsSubmitting = false
                                        if (res.isSuccess) {
                                            adminStatusFeedback = "Admin privileges unlocked."
                                            adminKeyInput = ""
                                        } else {
                                            adminStatusFeedback = res.exceptionOrNull()?.message ?: "Invalid admin key"
                                        }
                                    }
                                }
                            }
                        ),
                        trailingIcon = {
                            IconButton(
                                onClick = { adminKeyVisible = !adminKeyVisible },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(
                                    imageVector = if (adminKeyVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                    contentDescription = if (adminKeyVisible) "Hide key" else "Show key",
                                    tint = palette.textMuted
                                )
                            }
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = palette.accentPrimary,
                            unfocusedBorderColor = palette.border,
                            focusedTextColor = palette.textPrimary,
                            unfocusedTextColor = palette.textPrimary,
                            focusedContainerColor = palette.cardBg,
                            unfocusedContainerColor = palette.cardBg
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_admin_key_input")
                    )

                    if (adminStatusFeedback != null) {
                        Text(
                            text = adminStatusFeedback.orEmpty(),
                            color = if (isAdminUnlocked) palette.success else palette.danger,
                            fontSize = 11.sp
                        )
                    }

                    Button(
                        onClick = {
                            if (adminKeyInput.isNotBlank() && !adminIsSubmitting) {
                                adminIsSubmitting = true
                                viewModel.unlockVideoLibraryAdmin(adminKeyInput.trim()) { res ->
                                    adminIsSubmitting = false
                                    if (res.isSuccess) {
                                        adminStatusFeedback = "Admin privileges unlocked."
                                        adminKeyInput = ""
                                    } else {
                                        adminStatusFeedback = res.exceptionOrNull()?.message ?: "Invalid admin key"
                                    }
                                }
                            }
                        },
                        enabled = adminKeyInput.isNotBlank() && !adminIsSubmitting,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.accentPrimary,
                            contentColor = palette.onAccentPrimary
                        ),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("settings_admin_unlock_button")
                    ) {
                        if (adminIsSubmitting) {
                            CircularProgressIndicator(
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(16.dp),
                                color = palette.onAccentPrimary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                        } else {
                            Icon(
                                imageVector = Icons.Default.Key,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                        }
                        Text("Unlock Admin Access", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                } else {
                    Text(
                        text = "Admin permissions are unlocked. You can add new video assets to the shared database, modify titles and categories, or remove clips.",
                        color = palette.textSecondary,
                        fontSize = 11.sp
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (onOpenVideoLibrary != null) {
                            Button(
                                onClick = onOpenVideoLibrary,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = palette.cardBg,
                                    contentColor = palette.textPrimary
                                ),
                                border = BorderStroke(1.dp, palette.border),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("settings_admin_open_library_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.VideoLibrary,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                    tint = palette.accentPrimary
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Open Library", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }

                        if (onAddVideoToLibrary != null) {
                            Button(
                                onClick = onAddVideoToLibrary,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = palette.accentPrimary,
                                    contentColor = palette.onAccentPrimary
                                ),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("settings_admin_add_video_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CloudUpload,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Add Media", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            viewModel.lockVideoLibraryAdmin {
                                adminStatusFeedback = null
                            }
                        },
                        border = BorderStroke(1.dp, palette.border),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("settings_admin_lock_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = null,
                            tint = palette.textMuted,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Relock Admin Mode", color = palette.textSecondary, fontSize = 12.sp)
                    }
                }
            }
        }

        if (footerExtra != null) {
            footerExtra()
        }

        Text(
            text = "Supernova - video editor • This release will be published soon",
            color = palette.textMuted,
            fontSize = 10.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
internal fun SettingsSectionHeader(title: String) {
    val palette = studioPalette()
    Text(
        text = title,
        style = MaterialTheme.typography.labelSmall,
        color = palette.accentPrimary,
        fontWeight = FontWeight.Bold,
        fontSize = 10.sp
    )
}

@Composable
private fun SettingsChoiceChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = studioPalette()
    Surface(
        color = if (selected) palette.accentContainer else palette.surfaceVariant,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) palette.accentPrimary else palette.border
        ),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                color = if (selected) palette.onAccentContainer else palette.textPrimary,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun SettingsToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    val palette = studioPalette()
    Surface(
        color = palette.surfaceVariant,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, palette.border),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable { onCheckedChange(!checked) }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp)
            ) {
                Text(
                    text = title,
                    color = palette.textPrimary,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.sp
                )
                Text(
                    text = subtitle,
                    color = palette.textMuted,
                    fontSize = 10.sp
                )
            }
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = palette.onAccentPrimary,
                    checkedTrackColor = palette.accentPrimary,
                    uncheckedThumbColor = palette.textSecondary,
                    uncheckedTrackColor = palette.cardBg,
                    uncheckedBorderColor = palette.border
                ),
                modifier = Modifier.testTag(testTag)
            )
        }
    }
}
