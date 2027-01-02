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
import androidx.compose.material.icons.outlined.CardGiftcard
import androidx.compose.material.icons.outlined.Casino
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.MonetizationOn
import androidx.compose.material.icons.outlined.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.unit.sp
import com.example.ads.AdConstants
import com.example.game.GameSettings
import com.example.ui.theme.LudoTheme

private enum class ShopCategory(val label: String, val icon: ImageVector) {
    COINS("Coins", Icons.Outlined.MonetizationOn),
    DICE_SKINS("Dice Skins", Icons.Outlined.Casino),
    BOARD_THEMES("Board Themes", Icons.Outlined.GridView),
    VIP("VIP", Icons.Outlined.WorkspacePremium)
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
    DiceSkinPreviewItem("classic_ivory", "Classic Ivory", "Included default 3D die", Color(0xFFFAF7EF), Color(0xFFE7DEC9), Color(0xFF5A3721), Color(0xFFAFA287), isDefault = true),
    DiceSkinPreviewItem("golden_royal", "Golden Royal", "Brushed antique gold finish", Color(0xFFEBD38C), Color(0xFFC29530), Color(0xFF5A3721), Color(0xFF8C6615)),
    DiceSkinPreviewItem("emerald_gem", "Emerald Crystal", "Deep forest satin resin", Color(0xFF4F8E6B), Color(0xFF2D6A4A), Color(0xFFF3E2AB), Color(0xFF24543A)),
    DiceSkinPreviewItem("ocean_blue", "Ocean Sapphire", "Muted slate-sapphire resin", Color(0xFF5A7E9B), Color(0xFF35536E), Color(0xFFEBE4D3), Color(0xFF2B445C))
)

// Mirrors the existing Board Theme IDs and costs used by GameDataStore
private val SHOP_BOARD_THEMES = listOf(
    ShopBoardThemeItem("classic_wood", "Classic Oak", "Warm walnut & gold inlay", 0, Color(0xFF72482B), Color(0xFFD5AF4E)),
    ShopBoardThemeItem("royal_emerald", "Royal Emerald", "Deep forest baize & brass", 100, Color(0xFF2E6A4A), Color(0xFFC59B38)),
    ShopBoardThemeItem("celestial_navy", "Celestial Navy", "Midnight slate & satin gold", 200, Color(0xFF355084), Color(0xFFD8BC73)),
    ShopBoardThemeItem("golden_crown", "Golden Crown", "Championship gilded walnut", 300, Color(0xFF7A5618), Color(0xFFEBD38C))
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
    LaunchedEffect(selectedCategory) {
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

        // Category Segment Tabs (pinned below header, refined Forest Green + Antique Gold)
        Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
            PreviewCardContainer(
                cornerRadius = 14.dp,
                elevation = 1.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    ShopCategory.entries.forEach { category ->
                        val isSelected = selectedCategory == category
                        val tabBg = if (isSelected) {
                            Brush.verticalGradient(listOf(PreviewPalette.ForestLight, PreviewPalette.Forest))
                        } else {
                            Brush.verticalGradient(listOf(Color.Transparent, Color.Transparent))
                        }
                        val tint = if (isSelected) {
                            PreviewPalette.GoldHighlight
                        } else {
                            themeColors.textSecondary
                        }

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 56.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(tabBg)
                                .clickable {
                                    onButtonTapSound()
                                    selectedCategory = category
                                }
                                .padding(vertical = 7.dp, horizontal = 3.dp)
                                .testTag("shop_tab_${category.name.lowercase()}")
                        ) {
                            Icon(
                                imageVector = category.icon,
                                contentDescription = category.label,
                                tint = tint,
                                modifier = Modifier.size(19.dp)
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = category.label,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = PreviewFonts.Sans,
                                    fontSize = 10.5.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (isSelected) Color(0xFFF9F6EE) else themeColors.textPrimary,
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
                    // Connected Unity Ads Rewarded Video option
                    PreviewCardContainer(
                        borderColor = PreviewPalette.Forest.copy(alpha = 0.5f),
                        containerColor = if (themeColors.isDark) PreviewPalette.LiveChipDarkBg else PreviewPalette.LiveChipLightBg,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                CoinEmblem(size = 34.dp)
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Complimentary Coins",
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontFamily = PreviewFonts.Display,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = themeColors.textPrimary
                                    )
                                    Text(
                                        text = "Earn +${AdConstants.REWARDED_COINS_AMOUNT} Coins after watching a rewarded ad",
                                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = PreviewFonts.Sans),
                                        color = themeColors.textSecondary
                                    )
                                }
                            }
                            GlossyActionButton(
                                topColor = PreviewPalette.ForestLight,
                                bottomColor = PreviewPalette.Forest,
                                borderColor = PreviewPalette.ForestDark,
                                contentColor = Color(0xFFF9F6EE),
                                enabled = !isRewardedAdBusy,
                                height = 46.dp,
                                onClick = {
                                    onButtonTapSound()
                                    onWatchRewardedAd()
                                },
                                modifier = Modifier.testTag("shop_watch_ad_button")
                            ) {
                                Icon(Icons.Outlined.CardGiftcard, contentDescription = null, tint = PreviewPalette.GoldHighlight, modifier = Modifier.size(17.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (isRewardedAdBusy) "Loading Ad..." else "Watch Ad • +${AdConstants.REWARDED_COINS_AMOUNT}",
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontFamily = PreviewFonts.Sans,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                            }
                            if (!rewardStatusMessage.isNullOrBlank()) {
                                Text(
                                    text = rewardStatusMessage,
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = PreviewFonts.Sans),
                                    color = if (themeColors.isDark) PreviewPalette.GoldTextDark else PreviewPalette.Forest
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
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = PreviewFonts.Display,
                                fontWeight = FontWeight.Bold
                            ),
                            color = themeColors.textPrimary
                        )
                        PreviewBadgePill(text = "Billing Not Connected")
                    }

                    // 2x2 Coin Pack Grid (studio 3D milled gold coin stacks)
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
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = PreviewFonts.Display,
                                fontWeight = FontWeight.Bold
                            ),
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
                                    borderColor = if (skin.isDefault) PreviewPalette.Forest else null,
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
                                        Spacer(modifier = Modifier.height(10.dp))
                                        Text(
                                            text = skin.title,
                                            style = MaterialTheme.typography.titleSmall.copy(
                                                fontFamily = PreviewFonts.Display,
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = themeColors.textPrimary,
                                            textAlign = TextAlign.Center
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = skin.subtitle,
                                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = PreviewFonts.Sans),
                                            color = themeColors.textSecondary,
                                            textAlign = TextAlign.Center,
                                            maxLines = 2
                                        )
                                        Spacer(modifier = Modifier.height(10.dp))
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = if (skin.isDefault) {
                                                PreviewPalette.Forest
                                            } else if (themeColors.isDark) {
                                                PreviewPalette.PreviewChipDarkBg
                                            } else {
                                                PreviewPalette.PreviewChipLightBg
                                            },
                                            border = if (skin.isDefault) null else BorderStroke(
                                                0.8.dp,
                                                if (themeColors.isDark) PreviewPalette.PreviewChipDarkBorder else PreviewPalette.PreviewChipLightBorder
                                            )
                                        ) {
                                            Text(
                                                text = if (skin.isDefault) "Active" else "Preview",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontFamily = PreviewFonts.Sans,
                                                    fontWeight = FontWeight.Bold
                                                ),
                                                color = if (skin.isDefault) {
                                                    PreviewPalette.GoldHighlight
                                                } else if (themeColors.isDark) {
                                                    PreviewPalette.GoldTextDark
                                                } else {
                                                    PreviewPalette.GoldTextLight
                                                },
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
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = PreviewFonts.Display,
                                fontWeight = FontWeight.Bold
                            ),
                            color = themeColors.textPrimary
                        )
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = if (themeColors.isDark) PreviewPalette.LiveChipDarkBg else PreviewPalette.LiveChipLightBg,
                            border = BorderStroke(
                                0.8.dp,
                                if (themeColors.isDark) PreviewPalette.LiveChipDarkBorder else PreviewPalette.LiveChipLightBorder
                            )
                        ) {
                            Text(
                                text = "Live Unlock",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = PreviewFonts.Sans,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 10.sp
                                ),
                                color = if (themeColors.isDark) PreviewPalette.GoldHighlight else PreviewPalette.Forest,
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
                            borderColor = if (isSelected) PreviewPalette.GoldBorder else null,
                            containerColor = if (isSelected) {
                                if (themeColors.isDark) PreviewPalette.ForestDark.copy(alpha = 0.45f)
                                else PreviewPalette.LiveChipLightBg
                            } else {
                                themeColors.cardSurface
                            },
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
                                // Refined inlaid board swatch
                                Box(
                                    modifier = Modifier
                                        .size(46.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(item.swatchPrimary)
                                        .border(2.dp, item.swatchAccent, RoundedCornerShape(10.dp))
                                        .padding(6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .border(0.8.dp, item.swatchAccent.copy(alpha = 0.65f), RoundedCornerShape(4.dp))
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.title,
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontFamily = PreviewFonts.Display,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = themeColors.textPrimary
                                    )
                                    Text(
                                        text = if (!isUnlocked && !canAfford) {
                                            "Need $missing more Coins"
                                        } else {
                                            item.subtitle
                                        },
                                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = PreviewFonts.Sans),
                                        color = themeColors.textSecondary
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = when {
                                        isSelected -> PreviewPalette.Forest
                                        isUnlocked -> if (themeColors.isDark) PreviewPalette.LiveChipDarkBg else PreviewPalette.LiveChipLightBg
                                        canAfford -> PreviewPalette.GoldTop
                                        else -> themeColors.disabledBg
                                    },
                                    border = if (isUnlocked && !isSelected) {
                                        BorderStroke(0.8.dp, PreviewPalette.Forest.copy(alpha = 0.45f))
                                    } else {
                                        null
                                    }
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    ) {
                                        if (isSelected) {
                                            Icon(
                                                Icons.Outlined.CheckCircle,
                                                contentDescription = null,
                                                tint = PreviewPalette.GoldHighlight,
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
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = PreviewFonts.Sans,
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = when {
                                                isSelected -> Color(0xFFF9F6EE)
                                                isUnlocked -> if (themeColors.isDark) PreviewPalette.GoldHighlight else PreviewPalette.Forest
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
                                .padding(22.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CrownEmblem(size = 58.dp)
                            Text(
                                text = "VIP Club",
                                style = MaterialTheme.typography.headlineSmall.copy(
                                    fontFamily = PreviewFonts.Display,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = themeColors.textPrimary
                            )
                            PreviewBadgePill(text = "UI Preview • Billing Not Connected")
                            Text(
                                text = "Planned perks for a future release:\n• Exclusive board & dice finishes\n• Bonus daily login rewards\n• Engraved profile frame",
                                style = MaterialTheme.typography.bodyMedium.copy(fontFamily = PreviewFonts.Sans),
                                color = themeColors.textSecondary,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            GlossyActionButton(
                                topColor = PreviewPalette.GoldTop,
                                bottomColor = PreviewPalette.GoldBottom,
                                borderColor = PreviewPalette.GoldBorder,
                                contentColor = PreviewPalette.GoldInk,
                                height = 48.dp,
                                onClick = {
                                    onButtonTapSound()
                                    previewDialogMessage = "VIP Preview Only" to
                                        "Subscriptions are not yet configured in Google Play Billing. No charge will be made."
                                },
                                modifier = Modifier.testTag("shop_vip_preview_button")
                            ) {
                                Text(
                                    text = "Preview Only • Coming Later",
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontFamily = PreviewFonts.Sans,
                                        fontWeight = FontWeight.Bold
                                    )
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
                TextButton(onClick = { previewDialogMessage = null }) {
                    Text(
                        "OK",
                        fontFamily = PreviewFonts.Sans,
                        color = if (themeColors.isDark) PreviewPalette.GoldHighlight else PreviewPalette.Forest,
                        fontWeight = FontWeight.Bold
                    )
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
            borderColor = if (item.featuredTag != null) PreviewPalette.GoldBorder.copy(alpha = 0.8f) else null,
            onClick = onClick,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 9.dp)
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
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontFamily = PreviewFonts.Display,
                        fontWeight = FontWeight.Bold
                    ),
                    color = themeColors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(8.dp))
                CoinPackIllustration(tier = item.tier)
                Spacer(modifier = Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CoinEmblem(size = 16.dp)
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = formatCompactCoins(item.coins),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = PreviewFonts.Sans,
                            fontWeight = FontWeight.Bold
                        ),
                        color = themeColors.textPrimary
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = PreviewPalette.Forest,
                    border = BorderStroke(0.6.dp, PreviewPalette.GoldHighlight.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = item.priceLabel,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontFamily = PreviewFonts.Sans,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        ),
                        color = Color(0xFFF9F6EE),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(vertical = 7.dp)
                    )
                }
            }
        }

        if (item.featuredTag != null) {
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = PreviewPalette.ForestDark,
                border = BorderStroke(0.8.dp, PreviewPalette.GoldTop),
                modifier = Modifier.align(Alignment.TopCenter)
            ) {
                Text(
                    text = item.featuredTag,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = PreviewFonts.Sans,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.3.sp
                    ),
                    color = PreviewPalette.GoldHighlight,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 2.dp)
                )
            }
        }
    }
}

@Composable
private fun VipPreviewBanner(onClick: () -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(
                Brush.horizontalGradient(
                    listOf(PreviewPalette.ForestDark, PreviewPalette.Forest, PreviewPalette.ForestDark)
                )
            )
            .border(1.dp, PreviewPalette.GoldTop.copy(alpha = 0.85f), shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp)
            .testTag("shop_vip_banner")
    ) {
        CrownEmblem(size = 38.dp)
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "VIP Membership",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = PreviewFonts.Display,
                    fontWeight = FontWeight.Bold
                ),
                color = PreviewPalette.GoldHighlight
            )
            Text(
                text = "Preview planned membership perks",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = PreviewFonts.Sans),
                color = Color(0xFFDCD6C5)
            )
        }
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = PreviewPalette.GoldTop
        ) {
            Text(
                text = "View",
                style = MaterialTheme.typography.labelLarge.copy(
                    fontFamily = PreviewFonts.Sans,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp
                ),
                color = PreviewPalette.GoldInk,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
            )
        }
    }
}
