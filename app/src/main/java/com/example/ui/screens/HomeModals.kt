package com.example.ui.screens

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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Brightness4
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.ads.AdConstants
import com.example.game.AiDifficulty
import com.example.game.AppThemeMode
import com.example.game.GameSettings
import com.example.ui.components.LudoGameButton
import com.example.ui.theme.LudoGreen
import com.example.ui.theme.LudoTheme

enum class HomeModal {
    NONE,
    GAME_SETTINGS,
    SOUND_SETTINGS,
    HOW_TO_PLAY,
    ABOUT,
    REWARDS_SHOP
}

private data class CosmeticBoardThemeItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val cost: Int,
    val swatchPrimary: Color,
    val swatchAccent: Color
)

private val BOARD_COSMETICS = listOf(
    CosmeticBoardThemeItem("classic_wood", "Classic Oak", "Warm polished walnut & gold inlay", 0, Color(0xFF7D4E26), Color(0xFFF5B700)),
    CosmeticBoardThemeItem("royal_emerald", "Royal Emerald", "Lush emerald tournament crest", 100, Color(0xFF1A4F32), Color(0xFF47DF84)),
    CosmeticBoardThemeItem("celestial_navy", "Celestial Navy", "Midnight royal crown finish", 200, Color(0xFF22376E), Color(0xFF69B2FF)),
    CosmeticBoardThemeItem("golden_crown", "Golden Crown", "Championship gilded board badge", 300, Color(0xFF835B14), Color(0xFFFFCF4D))
)

@Composable
fun HomeModalsHost(
    activeModal: HomeModal,
    settings: GameSettings,
    rewardStatusMessage: String?,
    onDismiss: () -> Unit,
    onToggleSound: () -> Unit,
    onToggleMusic: () -> Unit,
    onToggleVibration: () -> Unit,
    onQuickDifficultyChange: (AiDifficulty) -> Unit,
    onThemeModeChange: (AppThemeMode) -> Unit,
    onPrivacyModeChange: (Boolean) -> Unit,
    onWatchRewardedAd: () -> Unit,
    onSelectOrUnlockCosmetic: (String, Int) -> Unit,
    onButtonTapSound: () -> Unit,
    isRewardedAdBusy: Boolean = false
) {
    val themeColors = LudoTheme.colors

    when (activeModal) {
        HomeModal.GAME_SETTINGS -> {
            AlertDialog(
                onDismissRequest = onDismiss,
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
                                    .background(if (selected) themeColors.accentMutedBg else themeColors.cardSurface)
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
                                    .background(if (selected) themeColors.accentMutedBg else themeColors.cardSurface)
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

                        HorizontalDivider(color = themeColors.cardBorder)

                        Text(
                            text = "Ad Privacy & Family Safety",
                            style = MaterialTheme.typography.titleMedium,
                            color = themeColors.accentText
                        )
                        SettingSwitchRow(
                            label = "Teen / Adult Ad Experience (13+)",
                            description = if (settings.isOverAgeLimit) {
                                "Standard family-compliant ads enabled."
                            } else {
                                "Child-Safe Mode: Strictly non-personalized contextual ads active."
                            },
                            checked = settings.isOverAgeLimit,
                            onCheckedChange = { isOver -> onPrivacyModeChange(isOver) }
                        )
                    }
                },
                confirmButton = {
                    TextButton(onClick = onDismiss) {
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
                onDismissRequest = onDismiss,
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
                            description = "Dice rolls, token hops, ladders, snakes & chimes",
                            checked = settings.soundEnabled,
                            onCheckedChange = { onToggleSound() }
                        )
                        SettingSwitchRow(
                            label = stringResource(id = R.string.background_music),
                            description = "Soft ambient tabletop background music",
                            checked = settings.musicEnabled,
                            onCheckedChange = { onToggleMusic() }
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
                    TextButton(onClick = onDismiss) {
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
                onDismissRequest = onDismiss,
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
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.verticalScroll(rememberScrollState())
                    ) {
                        Text(
                            text = "LUDO (VS AI & LOCAL MULTIPLAYER)",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = themeColors.accentText
                        )
                        RuleBullet("1. Deploy & Bonus Rolls", "Roll a 6 to exit Home Base. Rolling 6 or capturing an opponent grants a bonus turn (3 consecutive 6s forfeits turn).")
                        RuleBullet("2. Safe Zones & Captures", "Colored start tiles and Star tiles protect tokens. Land on an opponent elsewhere to send them back to base.")
                        RuleBullet("3. Exact Finish", "Follow your colored home lane and roll the exact number to enter all 4 tokens home first.")

                        HorizontalDivider(color = themeColors.cardBorder)

                        Text(
                            text = "SNAKES & LADDERS (2–4 PLAYERS)",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = LudoGreen
                        )
                        RuleBullet("1. Climb & Slide", "Land at a ladder's base to climb upward. Watch out for snake heads that slide you down!")
                        RuleBullet("2. Bonus on 6", "Roll a 6 for an extra turn (up to 2 consecutive bonus rolls).")
                        RuleBullet("3. Exact 100 to Win", "You must roll the exact number needed to land directly on square 100.")
                    }
                },
                confirmButton = {
                    TextButton(onClick = onDismiss) {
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
                onDismissRequest = onDismiss,
                containerColor = themeColors.cardElevated,
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.PrivacyTip,
                            contentDescription = null,
                            tint = themeColors.accentText,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(id = R.string.about),
                            style = MaterialTheme.typography.headlineMedium,
                            color = themeColors.textPrimary
                        )
                    }
                },
                text = {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.verticalScroll(rememberScrollState())
                    ) {
                        Text(
                            text = "Ludo Master 3D is a native offline tabletop collection built with Kotlin and Jetpack Compose.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = themeColors.textPrimary
                        )
                        Text(
                            text = "• Play vs AI (2–4 players, Easy/Medium/Hard)\n• Local Multiplayer Pass & Play Ludo (2–4 players)\n• Snakes & Ladders Classic Board Game (2–4 players)\n• Automatic local match save & resume\n• Light, Dark, and System themes",
                            style = MaterialTheme.typography.bodyMedium,
                            color = themeColors.textSecondary
                        )
                        HorizontalDivider(color = themeColors.cardBorder)
                        Text(
                            text = "Privacy Policy & Advertising Disclosure",
                            style = MaterialTheme.typography.titleMedium,
                            color = themeColors.accentText
                        )
                        Text(
                            text = "No account, login, or personal profile is required. Game progress and preferences stay locally on your device. Non-personalized, family-safe contextual ads are powered by Unity Ads under child-safe privacy defaults (non-behavioral mode active: ${!settings.isOverAgeLimit}). You can adjust age/privacy settings anytime in Game Settings.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = themeColors.textSecondary
                        )
                        Text(
                            text = "Version ${BuildConfig.VERSION_NAME}",
                            style = MaterialTheme.typography.labelMedium,
                            color = themeColors.accentText
                        )
                    }
                },
                confirmButton = {
                    TextButton(onClick = onDismiss) {
                        Text(
                            text = "Close",
                            style = MaterialTheme.typography.labelLarge,
                            color = themeColors.accentText
                        )
                    }
                }
            )
        }

        HomeModal.REWARDS_SHOP -> {
            AlertDialog(
                onDismissRequest = onDismiss,
                containerColor = themeColors.cardElevated,
                title = {
                    Text(
                        text = stringResource(id = R.string.rewards_shop),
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
                            text = "Coins Balance: ${settings.coinsBalance} Coins",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = themeColors.accentText
                        )

                        LudoGameButton(
                            onClick = onWatchRewardedAd,
                            enabled = !isRewardedAdBusy,
                            containerColor = LudoGreen,
                            contentColor = Color.White,
                            borderColor = LudoGreen,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("home_watch_rewarded_ad_button")
                        ) {
                            Icon(imageVector = Icons.Filled.CardGiftcard, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (isRewardedAdBusy) {
                                    "Loading Ad..."
                                } else {
                                    "Watch Ad • Get +${AdConstants.REWARDED_COINS_AMOUNT} Coins"
                                },
                                style = MaterialTheme.typography.labelLarge
                            )
                        }

                        if (!rewardStatusMessage.isNullOrBlank()) {
                            Text(
                                text = rewardStatusMessage,
                                style = MaterialTheme.typography.labelMedium,
                                color = themeColors.accentText
                            )
                        }

                        HorizontalDivider(color = themeColors.cardBorder)

                        BOARD_COSMETICS.forEach { item ->
                            val isUnlocked = item.id in settings.unlockedBoardThemes
                            val isSelected = settings.selectedBoardTheme == item.id
                            val canAfford = settings.coinsBalance >= item.cost
                            val missingCoins = (item.cost - settings.coinsBalance).coerceAtLeast(0)

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 56.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(if (isSelected) themeColors.accentMutedBg else themeColors.cardSurface)
                                    .border(
                                        width = if (isSelected) 1.6.dp else 1.dp,
                                        color = if (isSelected) themeColors.accentBorder else themeColors.cardBorder,
                                        shape = RoundedCornerShape(14.dp)
                                    )
                                    .testTag("cosmetic_theme_${item.id}")
                                    .clickable(enabled = isUnlocked || canAfford) {
                                        onSelectOrUnlockCosmetic(item.id, item.cost)
                                    }
                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(item.swatchPrimary)
                                        .border(2.dp, item.swatchAccent, RoundedCornerShape(8.dp))
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = themeColors.textPrimary
                                    )
                                    Text(
                                        text = if (!isUnlocked && !canAfford) {
                                            "Need $missingCoins more Coins to unlock"
                                        } else {
                                            item.subtitle
                                        },
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = themeColors.textSecondary
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = when {
                                        isSelected -> "Active"
                                        isUnlocked -> "Equip"
                                        canAfford -> "Unlock • ${item.cost}"
                                        else -> "${item.cost} Coins"
                                    },
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = when {
                                        isSelected || isUnlocked -> themeColors.accentText
                                        canAfford -> LudoGreen
                                        else -> themeColors.disabledText
                                    }
                                )
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = onDismiss) {
                        Text(
                            text = "Done",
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
fun AgeGateDialog(
    onSelectChildSafe: () -> Unit,
    onSelectOverAge: () -> Unit
) {
    val themeColors = LudoTheme.colors
    AlertDialog(
        onDismissRequest = onSelectChildSafe,
        containerColor = themeColors.cardElevated,
        title = {
            Text(
                text = "Family & Privacy Setup",
                style = MaterialTheme.typography.headlineMedium,
                color = themeColors.textPrimary
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Ludo Master 3D welcomes players of all ages. Choose your ad experience below (you can change this anytime in Game Settings).",
                    style = MaterialTheme.typography.bodyMedium,
                    color = themeColors.textSecondary
                )
                LudoGameButton(
                    onClick = onSelectChildSafe,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("age_gate_child_safe_button")
                ) {
                    Text(
                        text = "Under 13 / Family Safe Ads (Recommended)",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
                LudoGameButton(
                    onClick = onSelectOverAge,
                    containerColor = themeColors.cardSurface,
                    contentColor = themeColors.textPrimary,
                    borderColor = themeColors.cardBorder,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("age_gate_over_age_button")
                ) {
                    Text(
                        text = "13+ Standard Experience",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        },
        confirmButton = {}
    )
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
