package com.example.ads

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.view.Gravity
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.ui.theme.LudoExtendedColors
import com.example.ui.theme.LudoTheme
import com.unity3d.ads.UnityAds
import com.unity3d.services.banners.BannerErrorInfo
import com.unity3d.services.banners.BannerView
import com.unity3d.services.banners.UnityBannerSize

internal fun checkNetworkHasInternet(context: Context): Boolean {
    return runCatching {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return@runCatching false
        val network = cm.activeNetwork ?: return@runCatching false
        val caps = cm.getNetworkCapabilities(network) ?: return@runCatching false
        caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }.getOrDefault(false)
}

/**
 * Lifecycle-safe Unity Ads Banner composable (`BP_Banner_Android`).
 * - Placed strictly outside active gameplay screens with navigation bar inset clearance.
 * - Observes connectivity via ConnectivityManager without wasteful retry loops.
 * - When offline or banner ad is unavailable, renders a purely decorative,
 *   theme-matched Offline Promotional Banner matching the active Light/Dark & Board Theme.
 */
@Composable
fun UnityBannerAdBar(
    modifier: Modifier = Modifier,
    placementId: String = AdConstants.BANNER_PLACEMENT_ID,
    forceOfflinePreview: Boolean? = null
) {
    val context = LocalContext.current
    val isInspection = LocalInspectionMode.current
    val isUnitTestEnv = remember { UnityAdsManager.isRobolectricEnvironment() }
    val themeColors = LudoTheme.colors
    val adsUiState by UnityAdsManager.adsUiState.collectAsStateWithLifecycle()

    var isOnline by remember(context, forceOfflinePreview, isUnitTestEnv) {
        mutableStateOf(
            forceOfflinePreview?.not()
                ?: if (isUnitTestEnv) false else checkNetworkHasInternet(context)
        )
    }

    if (forceOfflinePreview == null && !isInspection && !isUnitTestEnv) {
        DisposableEffect(context) {
            val cm = runCatching {
                context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            }.getOrNull()

            val callback = object : ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: Network) {
                    isOnline = checkNetworkHasInternet(context)
                }

                override fun onLost(network: Network) {
                    isOnline = checkNetworkHasInternet(context)
                }

                override fun onCapabilitiesChanged(
                    network: Network,
                    networkCapabilities: NetworkCapabilities
                ) {
                    isOnline = networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                }
            }

            if (cm != null) {
                runCatching {
                    val request = NetworkRequest.Builder()
                        .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                        .build()
                    cm.registerNetworkCallback(request, callback)
                }
            }
            onDispose {
                if (cm != null) {
                    runCatching { cm.unregisterNetworkCallback(callback) }
                }
            }
        }
    }

    var adFailedOrEmpty by remember { mutableStateOf(false) }

    LaunchedEffect(isOnline) {
        if (isOnline) {
            adFailedOrEmpty = false
        }
    }

    val canInstantiateSdkBanner = remember(
        context,
        isInspection,
        isUnitTestEnv,
        isOnline,
        adsUiState.isSdkInitialized
    ) {
        if (isInspection || isUnitTestEnv || !isOnline) {
            false
        } else {
            runCatching { UnityAds.isSupported && UnityAds.isInitialized }.getOrDefault(false)
        }
    }

    val bannerView: BannerView? = remember(canInstantiateSdkBanner, placementId) {
        if (!canInstantiateSdkBanner) {
            null
        } else {
            runCatching {
                BannerView(context, placementId, UnityBannerSize(320, 50)).apply {
                    listener = object : BannerView.IListener {
                        override fun onBannerLoaded(bannerAdView: BannerView?) {
                            adFailedOrEmpty = false
                        }

                        override fun onBannerShown(bannerAdView: BannerView?) = Unit

                        override fun onBannerClick(bannerAdView: BannerView?) = Unit

                        override fun onBannerFailedToLoad(
                            bannerAdView: BannerView?,
                            errorInfo: BannerErrorInfo?
                        ) {
                            adFailedOrEmpty = true
                        }

                        override fun onBannerLeftApplication(bannerAdView: BannerView?) = Unit
                    }
                    load()
                }
            }.getOrNull()
        }
    }

    DisposableEffect(bannerView) {
        onDispose {
            runCatching { bannerView?.destroy() }
        }
    }

    val activeBannerView = if (isOnline && !adFailedOrEmpty) bannerView else null

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 12.dp, vertical = 4.dp)
            .testTag("unity_banner_ad_container")
    ) {
        if (activeBannerView != null) {
            AndroidView(
                factory = { ctx ->
                    FrameLayout(ctx).apply {
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT
                        )
                        (activeBannerView.parent as? ViewGroup)?.removeView(activeBannerView)
                        addView(
                            activeBannerView,
                            FrameLayout.LayoutParams(
                                FrameLayout.LayoutParams.WRAP_CONTENT,
                                FrameLayout.LayoutParams.WRAP_CONTENT,
                                Gravity.CENTER
                            )
                        )
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            )
        } else {
            OfflinePromoBanner(themeColors = themeColors)
        }
    }
}

/**
 * Purely decorative, theme-matched offline tabletop showcase banner.
 * Uses no clickable ad links, no fake "Ad" / "Sponsored" badges, and logs no ad impressions.
 */
@Composable
fun OfflinePromoBanner(
    themeColors: LudoExtendedColors,
    modifier: Modifier = Modifier
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Start,
        modifier = modifier
            .fillMaxWidth()
            .height(54.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(
                Brush.horizontalGradient(
                    colors = listOf(
                        themeColors.cardSurface,
                        themeColors.accentMutedBg
                    )
                )
            )
            .border(1.2.dp, themeColors.accentBorder.copy(alpha = 0.65f), RoundedCornerShape(14.dp))
            .padding(horizontal = 10.dp, vertical = 6.dp)
            .testTag("offline_promo_banner")
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(10.dp))
                .border(1.5.dp, themeColors.boardInlayAccent, RoundedCornerShape(10.dp))
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_ludo_hero),
                contentDescription = "Ludo Master 3D board showcase",
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(38.dp)
            )
        }

        Spacer(modifier = Modifier.width(10.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "Ludo Master 3D • ${themeColors.boardThemeTitle}",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = themeColors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "Offline Tabletop • Computer, Local & Snakes",
                style = MaterialTheme.typography.labelSmall,
                color = themeColors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(modifier = Modifier.width(8.dp))

        Box(
            modifier = Modifier
                .size(width = 10.dp, height = 28.dp)
                .clip(RoundedCornerShape(5.dp))
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            themeColors.boardFrameLight,
                            themeColors.boardFrameDark
                        )
                    )
                )
        )
    }
}
