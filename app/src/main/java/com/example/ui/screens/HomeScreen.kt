package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Brightness4
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.game.AiDifficulty
import com.example.game.AppThemeMode
import com.example.game.GameSettings
import com.example.game.LudoGameState
import com.example.ui.components.LudoGameButton
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.IvoryText
import com.example.ui.theme.LudoBlue
import com.example.ui.theme.LudoGreen
import com.example.ui.theme.LudoRed
import com.example.ui.theme.LudoTheme
import com.example.ui.theme.LudoYellowDark

private enum class HomeModal {
    NONE,
    GAME_SETTINGS,
    SOUND_SETTINGS,
    HOW_TO_PLAY,
    ABOUT
}

@Composable
fun HomeScreen(
    settings: GameSettings,
    savedGame: LudoGameState?,
    onPlayGameClick: () -> Unit,
    onSelectPlayersClick: () -> Unit,
    onResumeMatchClick: () -> Unit,
    onToggleSound: () -> Unit,
    onToggleVibration: () -> Unit,
    onQuickDifficultyChange: (AiDifficulty) -> Unit,
    onButtonTapSound: () -> Unit,
    onThemeModeChange: (AppThemeMode) -> Unit = {}
) {
    var activeModal by remember { mutableStateOf(HomeModal.NONE) }
    val themeColors = LudoTheme.colors

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        themeColors.backgroundTop,
                        themeColors.backgroundMiddle,
                        themeColors.backgroundBottom
                    )
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp)
                .widthIn(max = 560.dp)
                .align(Alignment.TopCenter)
        ) {
            // Hero Tabletop Card
            Card(
                shape = RoundedCornerShape(26.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
                border = BorderStroke(1.2.dp, themeColors.accentBorder.copy(alpha = 0.55f)),
                colors = CardDefaults.cardColors(containerColor = themeColors.cardSurface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    Image(
                        painter = painterResource(id = R.drawable.img_ludo_hero),
                        contentDescription = "Ludo Master 3D luxury tabletop",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(164.dp)
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(164.dp)
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        themeColors.heroScrimBottom
                                    )
                                )
                            )
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(12.dp)
                            .clip(RoundedCornerShape(50))
                            .background(Color.Black.copy(alpha = 0.56f))
                            .border(1.dp, GoldAccent.copy(alpha = 0.65f), RoundedCornerShape(50))
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Icon(
                            imageVector = when (settings.themeMode) {
                                AppThemeMode.SYSTEM_DEFAULT -> Icons.Filled.Brightness4
                                AppThemeMode.LIGHT -> Icons.Filled.LightMode
                                AppThemeMode.DARK -> Icons.Filled.DarkMode
                            },
                            contentDescription = null,
                            tint = GoldAccent,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = settings.themeMode.displayName,
                            style = MaterialTheme.typography.labelSmall,
                            color = IvoryText
                        )
                    }

                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(18.dp)
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(LudoRed, LudoGreen, Color(0xFFF0B400), LudoBlue).forEach { color ->
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(color)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = stringResource(id = R.string.app_name),
                            style = MaterialTheme.typography.headlineLarge,
                            color = IvoryText
                        )
                        Text(
                            text = stringResource(id = R.string.offline_badge),
                            style = MaterialTheme.typography.labelMedium,
                            color = GoldAccent
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Resume Saved Match Button Card (high-contrast in both Light & Dark Mode)
            if (savedGame != null) {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                    border = BorderStroke(1.6.dp, themeColors.resumeCardBorder),
                    colors = CardDefaults.cardColors(containerColor = themeColors.resumeCardBg),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("resume_match_card")
                        .clickable {
                            onButtonTapSound()
                            onResumeMatchClick()
                        }
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 68.dp)
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(LudoGreen)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Restore,
                                contentDescription = "Resume saved match",
                                tint = Color.White
                            )
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(id = R.string.resume_game),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = themeColors.textPrimary
                            )
                            Text(
                                text = "${savedGame.players.size} Players • ${savedGame.difficulty.displayName} • Turn ${savedGame.turnCount}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = themeColors.textSecondary
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = LudoGreen,
                            shadowElevation = 2.dp
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.PlayArrow,
                                    contentDescription = "Continue",
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Resume",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
            }

            // Primary Play Game CTA
            LudoGameButton(
                onClick = {
                    onButtonTapSound()
                    onPlayGameClick()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .testTag("play_game_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.PlayArrow,
                    contentDescription = null,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(id = R.string.play_game),
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Select Players Quick Card
            HomeMenuRowCard(
                title = stringResource(id = R.string.select_players),
                subtitle = "${settings.defaultPlayerCount} Players • ${settings.defaultDifficulty.displayName} AI",
                icon = Icons.Filled.Group,
                accentColor = LudoBlue,
                onClick = {
                    onButtonTapSound()
                    onSelectPlayersClick()
                },
                modifier = Modifier.testTag("select_players_button")
            )

            Spacer(modifier = Modifier.height(10.dp))

            // 2x2 Utility Menu Grid
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                HomeMenuGridTile(
                    title = stringResource(id = R.string.game_settings),
                    subtitle = "${settings.defaultDifficulty.displayName} • ${
                        when (settings.themeMode) {
                            AppThemeMode.SYSTEM_DEFAULT -> "Auto"
                            AppThemeMode.LIGHT -> "Light"
                            AppThemeMode.DARK -> "Dark"
                        }
                    }",
                    icon = Icons.Filled.Settings,
                    accentColor = themeColors.accentText,
                    onClick = {
                        onButtonTapSound()
                        activeModal = HomeModal.GAME_SETTINGS
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("game_settings_button")
                )
                HomeMenuGridTile(
                    title = stringResource(id = R.string.sound_settings),
                    subtitle = if (settings.soundEnabled) "Sound On" else "Muted",
                    icon = if (settings.soundEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                    accentColor = LudoGreen,
                    onClick = {
                        onButtonTapSound()
                        activeModal = HomeModal.SOUND_SETTINGS
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("sound_settings_button")
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                HomeMenuGridTile(
                    title = stringResource(id = R.string.how_to_play),
                    subtitle = "Ludo Rules",
                    icon = Icons.AutoMirrored.Filled.HelpOutline,
                    accentColor = if (themeColors.isDark) GoldAccent else LudoYellowDark,
                    onClick = {
                        onButtonTapSound()
                        activeModal = HomeModal.HOW_TO_PLAY
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("how_to_play_button")
                )
                HomeMenuGridTile(
                    title = stringResource(id = R.string.about),
                    subtitle = "v1.0.0 Offline",
                    icon = Icons.Filled.Info,
                    accentColor = LudoRed,
                    onClick = {
                        onButtonTapSound()
                        activeModal = HomeModal.ABOUT
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("about_button")
                )
            }

            Spacer(modifier = Modifier.height(20.dp))
        }
    }

    when (activeModal) {
        HomeModal.GAME_SETTINGS -> {
            AlertDialog(
                onDismissRequest = { activeModal = HomeModal.NONE },
                containerColor = themeColors.cardElevated,
                title = {
                    Text(
                        text = stringResource(id = R.string.game_settings),
                        style = MaterialTheme.typography.headlineMedium,
                        color = themeColors.textPrimary
                    )
                },
                text = {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.verticalScroll(rememberScrollState())
                    ) {
                        Text(
                            text = stringResource(id = R.string.theme_appearance),
                            style = MaterialTheme.typography.titleMedium,
                            color = themeColors.accentText
                        )
                        AppThemeMode.entries.forEach { mode ->
                            val selected = settings.themeMode == mode
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 52.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(
                                        if (selected) themeColors.accentMutedBg else themeColors.cardSurface
                                    )
                                    .border(
                                        width = if (selected) 1.6.dp else 1.dp,
                                        color = if (selected) themeColors.accentBorder else themeColors.cardBorder,
                                        shape = RoundedCornerShape(14.dp)
                                    )
                                    .testTag("theme_option_${mode.name.lowercase()}")
                                    .clickable { onThemeModeChange(mode) }
                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                            ) {
                                Icon(
                                    imageVector = when (mode) {
                                        AppThemeMode.SYSTEM_DEFAULT -> Icons.Filled.Brightness4
                                        AppThemeMode.LIGHT -> Icons.Filled.LightMode
                                        AppThemeMode.DARK -> Icons.Filled.DarkMode
                                    },
                                    contentDescription = null,
                                    tint = if (selected) themeColors.accentText else themeColors.textSecondary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = mode.displayName,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = if (selected) themeColors.accentText else themeColors.textPrimary
                                    )
                                    Text(
                                        text = mode.description,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = themeColors.textSecondary
                                    )
                                }
                                if (selected) {
                                    Icon(
                                        imageVector = Icons.Filled.Check,
                                        contentDescription = "Selected",
                                        tint = themeColors.accentText,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }

                        HorizontalDivider(color = themeColors.cardBorder)

                        Text(
                            text = "Default AI Difficulty",
                            style = MaterialTheme.typography.titleMedium,
                            color = themeColors.accentText
                        )
                        AiDifficulty.entries.forEach { diff ->
                            val selected = settings.defaultDifficulty == diff
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 52.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(
                                        if (selected) themeColors.accentMutedBg else themeColors.cardSurface
                                    )
                                    .border(
                                        width = if (selected) 1.6.dp else 1.dp,
                                        color = if (selected) themeColors.accentBorder else themeColors.cardBorder,
                                        shape = RoundedCornerShape(14.dp)
                                    )
                                    .clickable {
                                        onButtonTapSound()
                                        onQuickDifficultyChange(diff)
                                    }
                                    .padding(12.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = diff.displayName,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = if (selected) themeColors.accentText else themeColors.textPrimary
                                    )
                                    Text(
                                        text = diff.description,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = themeColors.textSecondary
                                    )
                                }
                                if (selected) {
                                    Icon(
                                        imageVector = Icons.Filled.Check,
                                        contentDescription = "Selected",
                                        tint = themeColors.accentText,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { activeModal = HomeModal.NONE }) {
                        Text(
                            text = "Done",
                            style = MaterialTheme.typography.labelLarge,
                            color = themeColors.accentText
                        )
                    }
                }
            )
        }

        HomeModal.SOUND_SETTINGS -> {
            AlertDialog(
                onDismissRequest = { activeModal = HomeModal.NONE },
                containerColor = themeColors.cardElevated,
                title = {
                    Text(
                        text = stringResource(id = R.string.sound_settings),
                        style = MaterialTheme.typography.headlineMedium,
                        color = themeColors.textPrimary
                    )
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        SettingSwitchRow(
                            label = stringResource(id = R.string.sound_effects),
                            description = "Dice rolls, token hops, captures & victory chimes",
                            checked = settings.soundEnabled,
                            onCheckedChange = { onToggleSound() }
                        )
                        SettingSwitchRow(
                            label = stringResource(id = R.string.vibration_feedback),
                            description = "Tactile haptic buzz on dice roll and captures",
                            checked = settings.vibrationEnabled,
                            onCheckedChange = { onToggleVibration() }
                        )
                    }
                },
                confirmButton = {
                    TextButton(onClick = { activeModal = HomeModal.NONE }) {
                        Text(
                            text = "Done",
                            style = MaterialTheme.typography.labelLarge,
                            color = themeColors.accentText
                        )
                    }
                }
            )
        }

        HomeModal.HOW_TO_PLAY -> {
            AlertDialog(
                onDismissRequest = { activeModal = HomeModal.NONE },
                containerColor = themeColors.cardElevated,
                title = {
                    Text(
                        text = stringResource(id = R.string.how_to_play),
                        style = MaterialTheme.typography.headlineMedium,
                        color = themeColors.textPrimary
                    )
                },
                text = {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.verticalScroll(rememberScrollState())
                    ) {
                        RuleBullet("1. Deploy Tokens", "Roll a 6 to bring a token out of your Home Base onto your colored start square.")
                        RuleBullet("2. Bonus Turns", "Rolling a 6 or capturing an opponent token grants an immediate extra roll.")
                        RuleBullet("3. Triple-6 Rule", "Rolling three 6s in a row forfeits your turn to prevent infinite streaks.")
                        RuleBullet("4. Captures & Safe Zones", "Land on an opponent token on a regular tile to send it back to its base. Colored start tiles and Star tiles are safe!")
                        RuleBullet("5. Finishing Path", "Follow your colored home lane and roll the exact dice number to enter the center triangle.")
                        RuleBullet("6. Victory", "The first player to bring all 4 tokens safely into the center home wins!")
                    }
                },
                confirmButton = {
                    TextButton(onClick = { activeModal = HomeModal.NONE }) {
                        Text(
                            text = "Got It",
                            style = MaterialTheme.typography.labelLarge,
                            color = themeColors.accentText
                        )
                    }
                }
            )
        }

        HomeModal.ABOUT -> {
            AlertDialog(
                onDismissRequest = { activeModal = HomeModal.NONE },
                containerColor = themeColors.cardElevated,
                title = {
                    Text(
                        text = "About ${stringResource(id = R.string.app_name)}",
                        style = MaterialTheme.typography.headlineMedium,
                        color = themeColors.textPrimary
                    )
                },
                text = {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.verticalScroll(rememberScrollState())
                    ) {
                        Text(
                            text = "Ludo Master 3D is a native Android offline tabletop board game built with Kotlin and Jetpack Compose.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = themeColors.textPrimary
                        )
                        Text(
                            text = "• 100% Offline single-player vs smart AI\n• Supports 2, 3, and 4 player modes\n• Easy, Medium, and Hard AI opponents\n• Light, Dark, and System themes\n• Automatic local match save & resume\n• Zero ads, zero tracking, zero accounts",
                            style = MaterialTheme.typography.bodyMedium,
                            color = themeColors.textSecondary
                        )
                        Text(
                            text = "Version 1.0.0",
                            style = MaterialTheme.typography.labelMedium,
                            color = themeColors.accentText
                        )
                    }
                },
                confirmButton = {
                    TextButton(onClick = { activeModal = HomeModal.NONE }) {
                        Text(
                            text = "Close",
                            style = MaterialTheme.typography.labelLarge,
                            color = themeColors.accentText
                        )
                    }
                }
            )
        }

        HomeModal.NONE -> Unit
    }
}

@Composable
private fun HomeMenuRowCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val themeColors = LudoTheme.colors
    Card(
        shape = RoundedCornerShape(20.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
        border = BorderStroke(1.dp, themeColors.cardBorder),
        colors = CardDefaults.cardColors(containerColor = themeColors.cardSurface),
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 64.dp)
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accentColor.copy(alpha = if (themeColors.isDark) 0.20f else 0.14f))
            ) {
                Icon(imageVector = icon, contentDescription = null, tint = accentColor)
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(text = title, style = MaterialTheme.typography.titleMedium, color = themeColors.textPrimary)
                Text(text = subtitle, style = MaterialTheme.typography.bodyMedium, color = themeColors.textSecondary)
            }
            Icon(
                imageVector = Icons.Filled.PlayArrow,
                contentDescription = null,
                tint = themeColors.textSecondary
            )
        }
    }
}

@Composable
private fun HomeMenuGridTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val themeColors = LudoTheme.colors
    Card(
        shape = RoundedCornerShape(20.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
        border = BorderStroke(1.dp, themeColors.cardBorder),
        colors = CardDefaults.cardColors(containerColor = themeColors.cardSurface),
        modifier = modifier.clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 92.dp)
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(accentColor.copy(alpha = if (themeColors.isDark) 0.20f else 0.14f))
            ) {
                Icon(imageVector = icon, contentDescription = null, tint = accentColor)
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(text = title, style = MaterialTheme.typography.titleMedium, color = themeColors.textPrimary)
            Text(text = subtitle, style = MaterialTheme.typography.bodyMedium, color = themeColors.textSecondary)
        }
    }
}

@Composable
fun SettingSwitchRow(
    label: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val themeColors = LudoTheme.colors
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 52.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = label, style = MaterialTheme.typography.titleMedium, color = themeColors.textPrimary)
            Text(text = description, style = MaterialTheme.typography.bodyMedium, color = themeColors.textSecondary)
        }
        Spacer(modifier = Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = themeColors.onAccent,
                checkedTrackColor = themeColors.accent,
                checkedBorderColor = themeColors.accentBorder,
                uncheckedThumbColor = themeColors.textSecondary,
                uncheckedTrackColor = themeColors.cardBorder.copy(alpha = 0.45f),
                uncheckedBorderColor = themeColors.textSecondary
            )
        )
    }
}

@Composable
private fun RuleBullet(title: String, body: String) {
    val themeColors = LudoTheme.colors
    Column {
        Text(text = title, style = MaterialTheme.typography.titleMedium, color = themeColors.accentText)
        Text(text = body, style = MaterialTheme.typography.bodyMedium, color = themeColors.textPrimary.copy(alpha = 0.90f))
    }
}
