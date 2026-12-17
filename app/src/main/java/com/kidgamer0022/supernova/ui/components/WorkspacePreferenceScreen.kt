package com.kidgamer0022.supernova.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DashboardCustomize
import androidx.compose.material.icons.filled.DesktopWindows
import androidx.compose.material.icons.filled.MovieCreation
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kidgamer0022.supernova.R
import com.kidgamer0022.supernova.data.EditorUiMode
import com.kidgamer0022.supernova.ui.theme.studioPalette
import com.kidgamer0022.supernova.ui.theme.studioStrings
import com.kidgamer0022.supernova.ui.theme.studioUiConfig

private data class WorkspaceModeOptionMeta(
    val mode: EditorUiMode,
    val title: String,
    val summary: String,
    val highlights: List<String>,
    val icon: ImageVector,
    val isRecommended: Boolean = false
)

@Composable
fun WorkspacePreferenceScreen(
    initialMode: EditorUiMode = EditorUiMode.STANDARD,
    onConfirmMode: (EditorUiMode) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = studioPalette()
    val uiConfig = studioUiConfig()
    val strings = studioStrings()
    var selectedMode by remember { mutableStateOf(initialMode) }

    val options = remember(strings) {
        listOf(
            WorkspaceModeOptionMeta(
                mode = EditorUiMode.SIMPLE,
                title = strings.uiModeSimple,
                summary = "Clean & beginner-friendly workspace without visual clutter.",
                highlights = listOf(
                    "Only essential tabs: Timeline, Transform, Speed & Color",
                    "Simplified timeline without keyframes or extra bars",
                    "Streamlined bottom tools for fast cuts & music"
                ),
                icon = Icons.Default.MovieCreation
            ),
            WorkspaceModeOptionMeta(
                mode = EditorUiMode.STANDARD,
                title = strings.uiModeStandard,
                summary = "Balanced mobile studio with full creative power.",
                highlights = listOf(
                    "Complete mobile bottom dock & tabbed studio tools",
                    "Keyframes, animations, camera tracker & 3D layers",
                    "Great for everyday vertical & horizontal edits"
                ),
                icon = Icons.Default.DashboardCustomize,
                isRecommended = true
            ),
            WorkspaceModeOptionMeta(
                mode = EditorUiMode.PROFESSIONAL,
                title = strings.uiModeProfessional,
                summary = "Desktop-style NLE workstation built for precision.",
                highlights = listOf(
                    "Landscape multi-pane monitor, inspector & side rail",
                    "Live waveform/parade scopes & full timeline controls",
                    "Dedicated numeric scrubbers & 3-way color grading"
                ),
                icon = Icons.Default.DesktopWindows
            )
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        palette.darkBg,
                        palette.surface,
                        palette.darkBg
                    )
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .testTag("workspace_preference_screen")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .widthIn(max = 560.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Spacer(modifier = Modifier.height(6.dp))

                Surface(
                    color = palette.accentContainer,
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(1.dp, palette.accentPrimary.copy(alpha = 0.45f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = palette.accentPrimary,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = stringResource(R.string.app_name),
                            color = palette.onAccentContainer,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                Text(
                    text = stringResource(R.string.workspace_pref_title),
                    style = MaterialTheme.typography.headlineSmall,
                    color = palette.textPrimary,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = stringResource(R.string.workspace_pref_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textSecondary,
                    lineHeight = 20.sp
                )

                Spacer(modifier = Modifier.height(4.dp))

                options.forEach { option ->
                    val isSelected = selectedMode == option.mode
                    Surface(
                        color = if (isSelected) palette.accentContainer.copy(alpha = 0.55f) else palette.surfaceVariant,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(
                            width = if (isSelected) 2.dp else 1.dp,
                            color = if (isSelected) palette.accentPrimary else palette.border
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable(role = Role.RadioButton) {
                                selectedMode = option.mode
                            }
                            .testTag("mode_pref_card_${option.mode.name.lowercase()}")
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    color = if (isSelected) palette.accentPrimary else palette.surface,
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(
                                        1.dp,
                                        if (isSelected) palette.accentPrimary else palette.border
                                    ),
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = option.icon,
                                            contentDescription = option.title,
                                            tint = if (isSelected) palette.onAccentPrimary else palette.accentPrimary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }

                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = option.title,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = palette.textPrimary,
                                            fontWeight = FontWeight.Bold
                                        )
                                        if (option.isRecommended) {
                                            Surface(
                                                color = palette.accentPrimary.copy(alpha = 0.16f),
                                                shape = RoundedCornerShape(999.dp)
                                            ) {
                                                Text(
                                                    text = stringResource(R.string.workspace_pref_recommended),
                                                    color = palette.accentPrimary,
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                    }
                                    Text(
                                        text = option.summary,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.textSecondary,
                                        fontSize = 12.sp
                                    )
                                }

                                Surface(
                                    color = if (isSelected) palette.accentPrimary else palette.surface,
                                    shape = CircleShape,
                                    border = BorderStroke(
                                        1.5.dp,
                                        if (isSelected) palette.accentPrimary else palette.border
                                    ),
                                    modifier = Modifier.size(24.dp)
                                ) {
                                    if (isSelected) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Default.Check,
                                                contentDescription = null,
                                                tint = palette.onAccentPrimary,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                option.highlights.forEach { bullet ->
                                    Text(
                                        text = "• $bullet",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (isSelected) palette.textPrimary else palette.textMuted,
                                        fontSize = 11.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Button(
                onClick = { onConfirmMode(selectedMode) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.accentPrimary,
                    contentColor = palette.onAccentPrimary
                ),
                shape = uiConfig.buttonShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
                    .height(52.dp)
                    .navigationBarsPadding()
                    .testTag("mode_pref_confirm_button")
            ) {
                Text(
                    text = "${stringResource(R.string.workspace_pref_continue)} (${
                        when (selectedMode) {
                            EditorUiMode.SIMPLE -> strings.uiModeSimple
                            EditorUiMode.STANDARD -> strings.uiModeStandard
                            EditorUiMode.PROFESSIONAL -> strings.uiModeProfessional
                        }
                    })",
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
            }
        }
    }
}
