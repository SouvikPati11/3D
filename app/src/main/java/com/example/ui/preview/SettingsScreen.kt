package com.example.ui.preview

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.outlined.Brightness4
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.HighQuality
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.PrivacyTip
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material.icons.outlined.Vibration
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.game.AiDifficulty
import com.example.game.AppThemeMode
import com.example.game.GameSettings
import com.example.ui.theme.LudoTheme

@Composable
fun SettingsScreen(
    settings: GameSettings,
    onBackClick: () -> Unit,
    onOpenShop: () -> Unit,
    onToggleSound: () -> Unit,
    onToggleMusic: () -> Unit,
    onToggleVibration: () -> Unit,
    onQuickDifficultyChange: (AiDifficulty) -> Unit,
    onThemeModeChange: (AppThemeMode) -> Unit,
    onPrivacyModeChange: (Boolean) -> Unit,
    onOpenHelp: () -> Unit,
    onOpenAbout: () -> Unit,
    onButtonTapSound: () -> Unit,
    modifier: Modifier = Modifier
) {
    val themeColors = LudoTheme.colors
    var graphicsPreview by remember { mutableStateOf("High") }
    var legalDialog by remember { mutableStateOf<Pair<String, String>?>(null) }

    val goldAccent = if (themeColors.isDark) PreviewPalette.GoldTextDark else PreviewPalette.GoldTextLight
    val forestAccent = if (themeColors.isDark) PreviewPalette.GoldHighlight else PreviewPalette.Forest
    val slateAccent = if (themeColors.isDark) Color(0xFF8AB5AF) else PreviewPalette.BlueTop
    val dividerColor = if (themeColors.isDark) PreviewPalette.HairlineBorderDark else PreviewPalette.HairlineBorderLight

    Column(modifier = modifier.fillMaxSize()) {
        PreviewTopHeader(
            title = "Settings",
            coinsBalance = settings.coinsBalance,
            onBackClick = {
                onButtonTapSound()
                onBackClick()
            },
            onAddCoinsClick = {
                onButtonTapSound()
                onOpenShop()
            }
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Game Settings Card
            PreviewCardContainer(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    SettingsSectionHeader(
                        icon = Icons.Outlined.SportsEsports,
                        iconColor = forestAccent,
                        title = "Game Settings"
                    )
                    HorizontalDivider(color = dividerColor)
                    SettingsSwitchRow(
                        icon = Icons.AutoMirrored.Outlined.VolumeUp,
                        iconColor = forestAccent,
                        title = "Sound Effects",
                        checked = settings.soundEnabled,
                        onCheckedChange = { onToggleSound() },
                        modifier = Modifier.testTag("settings_sound_switch")
                    )
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = dividerColor.copy(alpha = 0.7f))
                    SettingsSwitchRow(
                        icon = Icons.Outlined.MusicNote,
                        iconColor = slateAccent,
                        title = "Music",
                        checked = settings.musicEnabled,
                        onCheckedChange = { onToggleMusic() },
                        modifier = Modifier.testTag("settings_music_switch")
                    )
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = dividerColor.copy(alpha = 0.7f))
                    SettingsSwitchRow(
                        icon = Icons.Outlined.Vibration,
                        iconColor = goldAccent,
                        title = "Vibration / Haptics",
                        checked = settings.vibrationEnabled,
                        onCheckedChange = { onToggleVibration() },
                        modifier = Modifier.testTag("settings_vibration_switch")
                    )
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = dividerColor.copy(alpha = 0.7f))

                    // Graphics Quality (UI Preview)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 56.dp)
                            .clickable {
                                onButtonTapSound()
                                graphicsPreview = if (graphicsPreview == "High") "Standard" else "High"
                            }
                            .padding(horizontal = 16.dp, vertical = 10.dp)
                            .testTag("settings_graphics_row")
                    ) {
                        Icon(Icons.Outlined.HighQuality, contentDescription = null, tint = slateAccent, modifier = Modifier.size(21.dp))
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "Graphics Quality",
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontFamily = PreviewFonts.Sans,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = themeColors.textPrimary
                            )
                            Text(
                                "Preview selector only",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = PreviewFonts.Sans),
                                color = themeColors.textSecondary
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = themeColors.cardElevated,
                            border = BorderStroke(0.9.dp, dividerColor)
                        ) {
                            Text(
                                text = graphicsPreview,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = PreviewFonts.Sans,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = themeColors.textPrimary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }

                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = dividerColor.copy(alpha = 0.7f))

                    // Default AI Difficulty (kept in Settings, removed from Play Computer popup as requested)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Default AI Difficulty",
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontFamily = PreviewFonts.Sans,
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = themeColors.textPrimary
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            AiDifficulty.entries.forEach { diff ->
                                val selected = settings.defaultDifficulty == diff
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 42.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (selected) PreviewPalette.Forest else themeColors.cardElevated)
                                        .border(
                                            0.9.dp,
                                            if (selected) PreviewPalette.ForestDark else dividerColor,
                                            RoundedCornerShape(10.dp)
                                        )
                                        .clickable {
                                            onButtonTapSound()
                                            onQuickDifficultyChange(diff)
                                        }
                                        .testTag("settings_difficulty_${diff.name.lowercase()}")
                                ) {
                                    Text(
                                        text = diff.displayName,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontFamily = PreviewFonts.Sans,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = if (selected) PreviewPalette.GoldHighlight else themeColors.textPrimary
                                    )
                                }
                            }
                        }
                    }

                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = dividerColor.copy(alpha = 0.7f))

                    // Theme Appearance
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Theme Selection",
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontFamily = PreviewFonts.Sans,
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = themeColors.textPrimary
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            AppThemeMode.entries.forEach { mode ->
                                val selected = settings.themeMode == mode
                                val icon = when (mode) {
                                    AppThemeMode.SYSTEM_DEFAULT -> Icons.Outlined.Brightness4
                                    AppThemeMode.LIGHT -> Icons.Outlined.LightMode
                                    AppThemeMode.DARK -> Icons.Outlined.DarkMode
                                }
                                val shortLabel = when (mode) {
                                    AppThemeMode.SYSTEM_DEFAULT -> "System"
                                    AppThemeMode.LIGHT -> "Light"
                                    AppThemeMode.DARK -> "Dark"
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center,
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 44.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (selected) PreviewPalette.GoldTop else themeColors.cardElevated)
                                        .border(
                                            1.dp,
                                            if (selected) PreviewPalette.GoldBorder else dividerColor,
                                            RoundedCornerShape(10.dp)
                                        )
                                        .clickable {
                                            onButtonTapSound()
                                            onThemeModeChange(mode)
                                        }
                                        .padding(horizontal = 6.dp)
                                        .testTag("settings_theme_${mode.name.lowercase()}")
                                ) {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = shortLabel,
                                        tint = if (selected) PreviewPalette.GoldInk else themeColors.textPrimary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = shortLabel,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontFamily = PreviewFonts.Sans,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = if (selected) PreviewPalette.GoldInk else themeColors.textPrimary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Privacy & Policy Card (no fake Delete Account!)
            PreviewCardContainer(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    SettingsSectionHeader(
                        icon = Icons.Outlined.Security,
                        iconColor = forestAccent,
                        title = "Privacy & Policy"
                    )
                    HorizontalDivider(color = dividerColor)
                    SettingsSwitchRow(
                        icon = Icons.Outlined.PrivacyTip,
                        iconColor = forestAccent,
                        title = "13+ Ad Experience",
                        subtitle = if (settings.isOverAgeLimit) "Standard mode selected" else "Child-Safe non-behavioral active",
                        checked = settings.isOverAgeLimit,
                        onCheckedChange = { onPrivacyModeChange(it) },
                        modifier = Modifier.testTag("settings_privacy_switch")
                    )
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = dividerColor.copy(alpha = 0.7f))
                    SettingsLinkRow(
                        icon = Icons.Outlined.PrivacyTip,
                        iconColor = slateAccent,
                        title = "Privacy Policy",
                        onClick = {
                            onButtonTapSound()
                            legalDialog = "Privacy Policy" to
                                "No account, login, or personal profile is required. Game progress and preferences stay locally on your device. Non-personalized, family-safe contextual ads are powered by Unity Ads under child-safe privacy defaults."
                        }
                    )
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = dividerColor.copy(alpha = 0.7f))
                    SettingsLinkRow(
                        icon = Icons.Outlined.Description,
                        iconColor = goldAccent,
                        title = "Terms & Conditions",
                        onClick = {
                            onButtonTapSound()
                            legalDialog = "Terms & Conditions" to
                                "Ludo Master 3D is provided for personal entertainment. Virtual coins earned in-game or via rewarded ads have no real-world monetary value and are stored locally on this device."
                        }
                    )
                }
            }

            // Help & About Card
            PreviewCardContainer(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    SettingsLinkRow(
                        icon = Icons.AutoMirrored.Outlined.HelpOutline,
                        iconColor = goldAccent,
                        title = "How to Play",
                        onClick = {
                            onButtonTapSound()
                            onOpenHelp()
                        }
                    )
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = dividerColor.copy(alpha = 0.7f))
                    SettingsLinkRow(
                        icon = Icons.Outlined.Info,
                        iconColor = PreviewPalette.CrimsonMuted,
                        title = "About App",
                        trailingText = "v${BuildConfig.VERSION_NAME}",
                        onClick = {
                            onButtonTapSound()
                            onOpenAbout()
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
        }
    }

    legalDialog?.let { (title, body) ->
        AlertDialog(
            onDismissRequest = { legalDialog = null },
            containerColor = themeColors.cardElevated,
            title = {
                Text(
                    title,
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontFamily = PreviewFonts.Display,
                        fontWeight = FontWeight.Bold
                    ),
                    color = themeColors.textPrimary
                )
            },
            text = {
                Text(
                    body,
                    style = MaterialTheme.typography.bodyMedium.copy(fontFamily = PreviewFonts.Sans),
                    color = themeColors.textSecondary
                )
            },
            confirmButton = {
                TextButton(onClick = { legalDialog = null }) {
                    Text("Close", fontFamily = PreviewFonts.Sans, color = forestAccent, fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}

@Composable
private fun SettingsSectionHeader(icon: ImageVector, iconColor: Color, title: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Icon(icon, contentDescription = null, tint = iconColor, modifier = Modifier.size(19.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium.copy(
                fontFamily = PreviewFonts.Display,
                fontWeight = FontWeight.Bold
            ),
            color = LudoTheme.colors.textPrimary
        )
    }
}

@Composable
private fun SettingsSwitchRow(
    icon: ImageVector,
    iconColor: Color,
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null
) {
    val themeColors = LudoTheme.colors
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 56.dp)
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Icon(icon, contentDescription = null, tint = iconColor, modifier = Modifier.size(21.dp))
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontFamily = PreviewFonts.Sans,
                    fontWeight = FontWeight.SemiBold
                ),
                color = themeColors.textPrimary
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = PreviewFonts.Sans),
                    color = themeColors.textSecondary
                )
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = PreviewPalette.GoldHighlight,
                checkedTrackColor = PreviewPalette.Forest,
                uncheckedThumbColor = themeColors.cardSurface,
                uncheckedTrackColor = if (themeColors.isDark) PreviewPalette.HairlineBorderDark else PreviewPalette.HairlineBorderLight
            )
        )
    }
}

@Composable
private fun SettingsLinkRow(
    icon: ImageVector,
    iconColor: Color,
    title: String,
    onClick: () -> Unit,
    trailingText: String? = null
) {
    val themeColors = LudoTheme.colors
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 54.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        Icon(icon, contentDescription = null, tint = iconColor, modifier = Modifier.size(21.dp))
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall.copy(
                fontFamily = PreviewFonts.Sans,
                fontWeight = FontWeight.SemiBold
            ),
            color = themeColors.textPrimary,
            modifier = Modifier.weight(1f)
        )
        if (!trailingText.isNullOrBlank()) {
            Text(
                text = trailingText,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontFamily = PreviewFonts.Sans,
                    fontWeight = FontWeight.Bold
                ),
                color = if (themeColors.isDark) PreviewPalette.GoldTextDark else PreviewPalette.GoldTextLight
            )
            Spacer(modifier = Modifier.width(4.dp))
        }
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = themeColors.textSecondary)
    }
}
