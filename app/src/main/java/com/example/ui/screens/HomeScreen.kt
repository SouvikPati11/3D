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
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import com.example.game.GameSettings
import com.example.game.LudoGameState
import com.example.ui.components.LudoGameButton
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.IvoryText
import com.example.ui.theme.LudoBlue
import com.example.ui.theme.LudoGreen
import com.example.ui.theme.LudoRed
import com.example.ui.theme.LudoYellow
import com.example.ui.theme.MutedSlateText
import com.example.ui.theme.TabletopCardBorder
import com.example.ui.theme.TabletopMidnight
import com.example.ui.theme.TabletopSurface
import com.example.ui.theme.TabletopSurfaceElevated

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
    onButtonTapSound: () -> Unit
) {
    var activeModal by remember { mutableStateOf(HomeModal.NONE) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(TabletopMidnight, TabletopSurface, TabletopMidnight)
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
                shape = RoundedCornerShape(24.dp),
                border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.45f)),
                colors = CardDefaults.cardColors(containerColor = TabletopSurfaceElevated),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    Image(
                        painter = painterResource(id = R.drawable.img_ludo_hero),
                        contentDescription = "Ludo Master 3D luxury tabletop",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(190.dp)
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(190.dp)
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        TabletopMidnight.copy(alpha = 0.88f)
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(18.dp)
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(LudoRed, LudoGreen, LudoYellow, LudoBlue).forEach { color ->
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

            Spacer(modifier = Modifier.height(18.dp))

            // Resume Saved Match Banner (if unfinished match exists)
            if (savedGame != null) {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, LudoGreen.copy(alpha = 0.65f)),
                    colors = CardDefaults.cardColors(
                        containerColor = LudoGreen.copy(alpha = 0.16f)
                    ),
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
                            .defaultMinSize(minHeight = 64.dp)
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(42.dp)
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
                                style = MaterialTheme.typography.titleMedium,
                                color = IvoryText
                            )
                            Text(
                                text = "${savedGame.players.size} Players • ${savedGame.difficulty.displayName} • Turn ${savedGame.turnCount}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MutedSlateText
                            )
                        }
                        Icon(
                            imageVector = Icons.Filled.PlayArrow,
                            contentDescription = "Continue",
                            tint = GoldAccent
                        )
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
                    .height(58.dp)
                    .testTag("play_game_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.PlayArrow,
                    contentDescription = null,
                    modifier = Modifier.size(26.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(id = R.string.play_game),
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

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

            Spacer(modifier = Modifier.height(14.dp))

            // 2x2 Utility Menu Grid
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                HomeMenuGridTile(
                    title = stringResource(id = R.string.game_settings),
                    subtitle = settings.defaultDifficulty.displayName,
                    icon = Icons.Filled.Settings,
                    accentColor = GoldAccent,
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

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                HomeMenuGridTile(
                    title = stringResource(id = R.string.how_to_play),
                    subtitle = "Ludo Rules",
                    icon = Icons.AutoMirrored.Filled.HelpOutline,
                    accentColor = LudoYellow,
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
                containerColor = TabletopSurfaceElevated,
                title = {
                    Text(
                        text = stringResource(id = R.string.game_settings),
                        style = MaterialTheme.typography.headlineMedium,
                        color = IvoryText
                    )
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = "Default AI Difficulty",
                            style = MaterialTheme.typography.titleMedium,
                            color = GoldAccent
                        )
                        AiDifficulty.entries.forEach { diff ->
                            val selected = settings.defaultDifficulty == diff
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        if (selected) GoldAccent.copy(alpha = 0.16f) else TabletopSurface
                                    )
                                    .border(
                                        width = 1.dp,
                                        color = if (selected) GoldAccent else TabletopCardBorder,
                                        shape = RoundedCornerShape(12.dp)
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
                                        color = if (selected) GoldAccent else IvoryText
                                    )
                                    Text(
                                        text = diff.description,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MutedSlateText
                                    )
                                }
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { activeModal = HomeModal.NONE }) {
                        Text("Done", color = GoldAccent)
                    }
                }
            )
        }

        HomeModal.SOUND_SETTINGS -> {
            AlertDialog(
                onDismissRequest = { activeModal = HomeModal.NONE },
                containerColor = TabletopSurfaceElevated,
                title = {
                    Text(
                        text = stringResource(id = R.string.sound_settings),
                        style = MaterialTheme.typography.headlineMedium,
                        color = IvoryText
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
                        Text("Done", color = GoldAccent)
                    }
                }
            )
        }

        HomeModal.HOW_TO_PLAY -> {
            AlertDialog(
                onDismissRequest = { activeModal = HomeModal.NONE },
                containerColor = TabletopSurfaceElevated,
                title = {
                    Text(
                        text = stringResource(id = R.string.how_to_play),
                        style = MaterialTheme.typography.headlineMedium,
                        color = IvoryText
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
                        Text("Got It", color = GoldAccent)
                    }
                }
            )
        }

        HomeModal.ABOUT -> {
            AlertDialog(
                onDismissRequest = { activeModal = HomeModal.NONE },
                containerColor = TabletopSurfaceElevated,
                title = {
                    Text(
                        text = "About ${stringResource(id = R.string.app_name)}",
                        style = MaterialTheme.typography.headlineMedium,
                        color = IvoryText
                    )
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "Ludo Master 3D is a native Android offline tabletop board game built with Kotlin and Jetpack Compose.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = IvoryText
                        )
                        Text(
                            text = "• 100% Offline single-player vs smart AI\n• Supports 2, 3, and 4 player modes\n• Easy, Medium, and Hard AI opponents\n• Automatic local match save & resume\n• Zero ads, zero tracking, zero accounts",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MutedSlateText
                        )
                        Text(
                            text = "Version 1.0.0",
                            style = MaterialTheme.typography.labelMedium,
                            color = GoldAccent
                        )
                    }
                },
                confirmButton = {
                    TextButton(onClick = { activeModal = HomeModal.NONE }) {
                        Text("Close", color = GoldAccent)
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
    Card(
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, TabletopCardBorder),
        colors = CardDefaults.cardColors(containerColor = TabletopSurfaceElevated),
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
                    .background(accentColor.copy(alpha = 0.20f))
            ) {
                Icon(imageVector = icon, contentDescription = null, tint = accentColor)
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(text = title, style = MaterialTheme.typography.titleMedium, color = IvoryText)
                Text(text = subtitle, style = MaterialTheme.typography.bodyMedium, color = MutedSlateText)
            }
            Icon(
                imageVector = Icons.Filled.PlayArrow,
                contentDescription = null,
                tint = MutedSlateText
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
    Card(
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, TabletopCardBorder),
        colors = CardDefaults.cardColors(containerColor = TabletopSurfaceElevated),
        modifier = modifier.clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 104.dp)
                .padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(accentColor.copy(alpha = 0.18f))
            ) {
                Icon(imageVector = icon, contentDescription = null, tint = accentColor)
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(text = title, style = MaterialTheme.typography.titleMedium, color = IvoryText)
            Text(text = subtitle, style = MaterialTheme.typography.bodyMedium, color = MutedSlateText)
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
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 52.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = label, style = MaterialTheme.typography.titleMedium, color = IvoryText)
            Text(text = description, style = MaterialTheme.typography.bodyMedium, color = MutedSlateText)
        }
        Spacer(modifier = Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = TabletopMidnight,
                checkedTrackColor = GoldAccent
            )
        )
    }
}

@Composable
private fun RuleBullet(title: String, body: String) {
    Column {
        Text(text = title, style = MaterialTheme.typography.titleMedium, color = GoldAccent)
        Text(text = body, style = MaterialTheme.typography.bodyMedium, color = IvoryText.copy(alpha = 0.9f))
    }
}
