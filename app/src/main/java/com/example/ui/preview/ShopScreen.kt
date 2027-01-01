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
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ads.AdConstants
import com.example.game.GameSettings
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.LudoBlue
import com.example.ui.theme.LudoGreen
import com.example.ui.theme.LudoRed
import com.example.ui.theme.LudoTheme
import com.example.ui.theme.LudoYellowDark

private enum class ShopCategory(val label: String, val icon: ImageVector) {
    COINS("Coins", Icons.Filled.MonetizationOn),
    DICE_SKINS("Dice Skins", Icons.Filled.Casino),
    BOARD_THEMES("Board Themes", Icons.Filled.Palette),
    VIP("VIP", Icons.Filled.WorkspacePremium)
}

private data class CoinPackPreviewItem(
    val id: String,
    val title: String,
    val coins: Int,
    val priceLabel: String,
    val tier: Int,
    val featuredTag: String? = null
)

private data class DiceSkinPreviewItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val bodyTop: Color,
    val bodyBottom: Color,
    val pipColor: Color,
    val borderColor: Color,
    val isDefault: Boolean = false
)

private data class ShopBoardThemeItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val cost: Int,
    val swatchPrimary: Color,
    val swatchAccent: Color
)

private val COIN_PACK_PREVIEWS = listOf(
    CoinPackPreviewItem("starter", "Starter Pack", 500, "Price TBD", tier = 0),
    CoinPackPreviewItem("popular", "Popular Pack", 1_500, "Price TBD", tier = 1, featuredTag = "Most Popular"),
    CoinPackPreviewItem("mega", "Mega Pack", 5_000, "Price TBD", tier = 2),
    CoinPackPreviewItem("ultimate", "Ultimate Pack", 12_000, "Price TBD", tier = 3, featuredTag = "Best Value")
)

private val DICE_SKIN_PREVIEWS = listOf(
    DiceSkinPreviewItem("classic_ivory", "Classic Ivory", "Included default 3D die", Color(0xFFFFFFFF), Color(0xFFEDE7D9), Color(0xFF1E2638), Color(0xFFBDB39B), isDefault = true),
    DiceSkinPreviewItem("golden_royal", "Golden Royal", "Gilded tabletop finish", Color(0xFFFFE67A), Color(0xFFF0A900), Color(0xFF5A3700), Color(0xFFC58200)),
    DiceSkinPreviewItem("emerald_gem", "Emerald Crystal", "Lush green accent pips", Color(0xFFBDF7CE), Color(0xFF39C168), Color(0xFF0A4D22), Color(0xFF157D39)),
    DiceSkinPreviewItem("ocean_blue", "Ocean Sapphire", "Cool sky-blue die body", Color(0xFFCAE9FF), Color(0xFF3A9BF5), Color(0xFF0A3973), Color(0xFF1462BA))
)

// Mirrors the existing Board Theme IDs and costs used by GameDataStore
private val SHOP_BOARD_THEMES = listOf(
    ShopBoardThemeItem("classic_wood", "Classic Oak", "Warm walnut & gold inlay", 0, Color(0xFF7D4E26), Color(0xFFF5B700)),
    ShopBoardThemeItem("royal_emerald", "Royal Emerald", "Lush emerald crest", 100, Color(0xFF1A4F32), Color(0xFF47DF84)),
    ShopBoardThemeItem("celestial_navy", "Celestial Navy", "Midnight royal crown finish", 200, Color(0xFF22376E), Color(0xFF69B2FF)),
    ShopBoardThemeItem("golden_crown", "Golden Crown", "Championship gilded board", 300, Color(0xFF835B14), Color(0xFFFFCF4D))
)

@Composable
fun ShopScreen(
    settings: GameSettings,
    rewardStatusMessage: String?,
    isRewardedAdBusy: Boolean,
    onBackClick: () -> Unit,
    onWatchRewardedAd: () -> Unit,
    onSelectOrUnlockCosmetic: (String, Int) -> Unit,
    onButtonTapSound: () -> Unit,
    openVipTab: Boolean = false,
    modifier: Modifier = Modifier
) {
    var selectedCategory by remember(openVipTab) {
        mutableStateOf(if (openVipTab) ShopCategory.VIP else ShopCategory.COINS)
    }
    var previewDialogMessage by remember { mutableStateOf<Pair<String, String>?>(null) }
    val scrollState = rememberScrollState()
    androidx.compose.runtime.LaunchedEffect(selectedCategory) {
        scrollState.scrollTo(0)
    }
    val themeColors = LudoTheme.colors

    Column(modifier = modifier.fillMaxSize()) {
        PreviewTopHeader(
            title = "Shop",
            coinsBalance = settings.coinsBalance,
            onBackClick = {
                onButtonTapSound()
                onBackClick()
            },
            onAddCoinsClick = {
                onButtonTapSound()
                selectedCategory = ShopCategory.COINS
            }
        )

        // Category Segment Tabs (pinned below header for instant category switching)
        Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
            PreviewCardContainer(
                cornerRadius = 18.dp,
                elevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(5.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    ShopCategory.entries.forEach { category ->
                        val isSelected = selectedCategory == category
                        val tabBg = if (isSelected) {
                            Brush.verticalGradient(listOf(PreviewPalette.GreenTop, PreviewPalette.GreenBottom))
                        } else {
                            Brush.verticalGradient(listOf(Color.Transparent, Color.Transparent))
                        }
                        val tint = if (isSelected) Color.White else when (category) {
                            ShopCategory.COINS -> if (themeColors.isDark) GoldAccent else LudoYellowDark
                            ShopCategory.DICE_SKINS -> LudoBlue
                            ShopCategory.BOARD_THEMES -> LudoGreen
                            ShopCategory.VIP -> if (themeColors.isDark) GoldAccent else LudoYellowDark
                        }

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 60.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(tabBg)
                                .clickable {
                                    onButtonTapSound()
                                    selectedCategory = category
                                }
                                .padding(vertical = 8.dp, horizontal = 4.dp)
                                .testTag("shop_tab_${category.name.lowercase()}")
                        ) {
                            Icon(
                                imageVector = category.icon,
                                contentDescription = category.label,
                                tint = tint,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = category.label,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold
                                ),
                                color = if (isSelected) Color.White else themeColors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(scrollState)
                .padding(horizontal = 16.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            when (selectedCategory) {
                ShopCategory.COINS -> {
                    // Real Unity Ads Rewarded Video option (connected!)
                    PreviewCardContainer(
                        borderColor = LudoGreen,
                        containerColor = themeColors.resumeCardBg,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                CoinEmblem(size = 36.dp)
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Free Coins • Watch Ad",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                        color = themeColors.textPrimary
                                    )
                                    Text(
                                        text = "Earn +${AdConstants.REWARDED_COINS_AMOUNT} Coins after watching a rewarded ad",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = themeColors.textSecondary
                                    )
                                }
                            }
                            GlossyActionButton(
                                topColor = PreviewPalette.GreenTop,
                                bottomColor = PreviewPalette.GreenBottom,
                                borderColor = PreviewPalette.GreenBorder,
                                contentColor = Color.White,
                                enabled = !isRewardedAdBusy,
                                height = 48.dp,
                                onClick = {
                                    onButtonTapSound()
                                    onWatchRewardedAd()
                                },
                                modifier = Modifier.testTag("shop_watch_ad_button")
                            ) {
                                Icon(Icons.Filled.CardGiftcard, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (isRewardedAdBusy) "Loading Ad..." else "Watch Ad • +${AdConstants.REWARDED_COINS_AMOUNT}",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold)
                                )
                            }
                            if (!rewardStatusMessage.isNullOrBlank()) {
                                Text(
                                    text = rewardStatusMessage,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = themeColors.accentText
                                )
                            }
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Coin Packs",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = themeColors.textPrimary
                        )
                        PreviewBadgePill(text = "Billing Not Connected")
                    }

                    // 2x2 Coin Pack Grid
                    COIN_PACK_PREVIEWS.chunked(2).forEach { pair ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            pair.forEach { pack ->
                                CoinPackPreviewCard(
                                    item = pack,
                                    onClick = {
                                        onButtonTapSound()
                                        previewDialogMessage = "UI Preview Only" to
                                            "${pack.title} (${formatCompactCoins(pack.coins)} Coins) is a visual preview. Google Play Billing is not yet integrated, so no purchase was started and no coins were added."
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    // VIP teaser banner (matches reference bottom banner)
                    VipPreviewBanner(
                        onClick = {
                            onButtonTapSound()
                            selectedCategory = ShopCategory.VIP
                        }
                    )
                }

                ShopCategory.DICE_SKINS -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Dice Skins",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = themeColors.textPrimary
                        )
                        PreviewBadgePill(text = "UI Preview")
                    }
                    DICE_SKIN_PREVIEWS.chunked(2).forEach { pair ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            pair.forEach { skin ->
                                PreviewCardContainer(
                                    borderColor = if (skin.isDefault) LudoGreen else themeColors.cardBorder,
                                    onClick = {
                                        onButtonTapSound()
                                        previewDialogMessage = if (skin.isDefault) {
                                            "Default Skin Active" to "${skin.title} is your active dice style."
                                        } else {
                                            "UI Preview Only" to "${skin.title} is shown as a design preview. Unlockable dice skin persistence is not enabled yet."
                                        }
                                    },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(14.dp)
                                    ) {
                                        DiceSkinIllustration(
                                            bodyTop = skin.bodyTop,
                                            bodyBottom = skin.bodyBottom,
                                            pipColor = skin.pipColor,
                                            borderColor = skin.borderColor
                                        )
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Text(
                                            text = skin.title,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = themeColors.textPrimary,
                                            textAlign = TextAlign.Center
                                        )
                                        Text(
                                            text = skin.subtitle,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = themeColors.textSecondary,
                                            textAlign = TextAlign.Center,
                                            maxLines = 2
                                        )
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = if (skin.isDefault) LudoGreen else themeColors.accentMutedBg
                                        ) {
                                            Text(
                                                text = if (skin.isDefault) "Active" else "Preview",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = if (skin.isDefault) Color.White else themeColors.accentText,
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                ShopCategory.BOARD_THEMES -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Board Themes",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = themeColors.textPrimary
                        )
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = LudoGreen.copy(alpha = 0.14f)
                        ) {
                            Text(
                                text = "Live Unlock",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = LudoGreen,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }

                    SHOP_BOARD_THEMES.forEach { item ->
                        val isUnlocked = item.id in settings.unlockedBoardThemes
                        val isSelected = settings.selectedBoardTheme == item.id
                        val canAfford = settings.coinsBalance >= item.cost
                        val missing = (item.cost - settings.coinsBalance).coerceAtLeast(0)

                        PreviewCardContainer(
                            borderColor = if (isSelected) themeColors.accentBorder else themeColors.cardBorder,
                            containerColor = if (isSelected) themeColors.accentMutedBg else themeColors.cardSurface,
                            onClick = if (isUnlocked || canAfford) {
                                {
                                    onButtonTapSound()
                                    onSelectOrUnlockCosmetic(item.id, item.cost)
                                }
                            } else {
                                null
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("shop_board_theme_${item.id}")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 68.dp)
                                    .padding(14.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(item.swatchPrimary)
                                        .border(2.5.dp, item.swatchAccent, RoundedCornerShape(12.dp))
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.title,
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = themeColors.textPrimary
                                    )
                                    Text(
                                        text = if (!isUnlocked && !canAfford) {
                                            "Need $missing more Coins"
                                        } else {
                                            item.subtitle
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = themeColors.textSecondary
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = when {
                                        isSelected -> LudoGreen
                                        isUnlocked -> themeColors.accentMutedBg
                                        canAfford -> PreviewPalette.GoldTop
                                        else -> themeColors.disabledBg
                                    }
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    ) {
                                        if (isSelected) {
                                            Icon(
                                                Icons.Filled.CheckCircle,
                                                contentDescription = null,
                                                tint = Color.White,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                        }
                                        Text(
                                            text = when {
                                                isSelected -> "Active"
                                                isUnlocked -> "Equip"
                                                else -> "${item.cost} Coins"
                                            },
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                            color = when {
                                                isSelected -> Color.White
                                                isUnlocked -> themeColors.accentText
                                                canAfford -> PreviewPalette.GoldInk
                                                else -> themeColors.disabledText
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                ShopCategory.VIP -> {
                    PreviewCardContainer(
                        borderColor = PreviewPalette.GoldBorder,
                        containerColor = themeColors.cardSurface,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CrownEmblem(size = 64.dp)
                            Text(
                                text = "VIP Club",
                                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = themeColors.textPrimary
                            )
                            PreviewBadgePill(text = "UI Preview • Billing Not Connected")
                            Text(
                                text = "Planned perks for a future release:\n• Exclusive board & dice cosmetics\n• Bonus daily login rewards\n• Special profile frame",
                                style = MaterialTheme.typography.bodyMedium,
                                color = themeColors.textSecondary,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            GlossyActionButton(
                                topColor = PreviewPalette.GoldTop,
                                bottomColor = PreviewPalette.GoldBottom,
                                borderColor = PreviewPalette.GoldBorder,
                                contentColor = PreviewPalette.GoldInk,
                                height = 50.dp,
                                onClick = {
                                    onButtonTapSound()
                                    previewDialogMessage = "VIP Preview Only" to
                                        "Subscriptions are not yet configured in Google Play Billing. No charge will be made."
                                },
                                modifier = Modifier.testTag("shop_vip_preview_button")
                            ) {
                                Text(
                                    text = "Preview Only • Coming Later",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
        }
    }

    previewDialogMessage?.let { (title, body) ->
        AlertDialog(
            onDismissRequest = { previewDialogMessage = null },
            containerColor = themeColors.cardElevated,
            title = { Text(title, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = themeColors.textPrimary) },
            text = { Text(body, style = MaterialTheme.typography.bodyMedium, color = themeColors.textSecondary) },
            confirmButton = {
                TextButton(onClick = { previewDialogMessage = null }) {
                    Text("OK", color = LudoGreen, fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}

@Composable
private fun CoinPackPreviewCard(
    item: CoinPackPreviewItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val themeColors = LudoTheme.colors
    Box(modifier = modifier) {
        PreviewCardContainer(
            borderColor = if (item.featuredTag != null) PreviewPalette.GoldBorder else themeColors.cardBorder,
            onClick = onClick,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp)
                .testTag("shop_coin_pack_${item.id}")
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 12.dp)
            ) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = themeColors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(6.dp))
                CoinPackIllustration(tier = item.tier)
                Spacer(modifier = Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CoinEmblem(size = 18.dp)
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = formatCompactCoins(item.coins),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = themeColors.textPrimary
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(50),
                    color = LudoGreen,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = item.priceLabel,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = Color.White,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(vertical = 7.dp)
                    )
                }
            }
        }

        if (item.featuredTag != null) {
            Surface(
                shape = RoundedCornerShape(50),
                color = LudoRed,
                border = BorderStroke(1.dp, Color.White),
                modifier = Modifier.align(Alignment.TopCenter)
            ) {
                Text(
                    text = item.featuredTag,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp)
                )
            }
        }
    }
}

@Composable
private fun VipPreviewBanner(onClick: () -> Unit) {
    val shape = RoundedCornerShape(20.dp)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(
                Brush.horizontalGradient(
                    listOf(Color(0xFFB36B00), Color(0xFFD9900B), Color(0xFFE5A412))
                )
            )
            .border(1.5.dp, Color(0xFFFFE57D), shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp)
            .testTag("shop_vip_banner")
    ) {
        CrownEmblem(size = 42.dp)
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "VIP Membership",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = Color.White
            )
            Text(
                text = "Preview planned perks",
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFFFFF5CC)
            )
        }
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = Color.White
        ) {
            Text(
                text = "View",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                color = Color(0xFF945E00),
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
            )
        }
    }
}
