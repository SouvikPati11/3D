package com.example.ads

import android.view.Gravity
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.theme.LudoTheme
import com.unity3d.ads.UnityAds
import com.unity3d.services.banners.BannerErrorInfo
import com.unity3d.services.banners.BannerView
import com.unity3d.services.banners.UnityBannerSize

/**
 * Lifecycle-safe Unity Ads Banner composable (`BP_Banner_Android`).
 * Placed strictly outside active gameplay screens with navigation bar inset clearance.
 * Handles SDK initialization states, load failures, and Robolectric headless test safety.
 */
@Composable
fun UnityBannerAdBar(
    modifier: Modifier = Modifier,
    placementId: String = AdConstants.BANNER_PLACEMENT_ID
) {
    val context = LocalContext.current
    val isInspection = LocalInspectionMode.current
    val themeColors = LudoTheme.colors
    val adsUiState by UnityAdsManager.adsUiState.collectAsStateWithLifecycle()

    val canInstantiateSdkBanner = remember(context, isInspection, adsUiState.isSdkInitialized) {
        if (isInspection) {
            false
        } else {
            runCatching { UnityAds.isSupported && UnityAds.isInitialized }.getOrDefault(false)
        }
    }

    var adFailedOrEmpty by remember { mutableStateOf(false) }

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

    if (adFailedOrEmpty) {
        return
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 12.dp, vertical = 4.dp)
            .testTag("unity_banner_ad_container")
    ) {
        if (bannerView != null) {
            AndroidView(
                factory = { ctx ->
                    FrameLayout(ctx).apply {
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT
                        )
                        (bannerView.parent as? ViewGroup)?.removeView(bannerView)
                        addView(
                            bannerView,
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
            // Subtle reserved non-blocking contextual ad slot space when SDK isn't yet initialized or in Robolectric
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(themeColors.cardSurface.copy(alpha = 0.65f))
                    .border(1.dp, themeColors.cardBorder.copy(alpha = 0.7f), RoundedCornerShape(12.dp))
            ) {
                Text(
                    text = "Ad Space • Child-Safe Contextual",
                    style = MaterialTheme.typography.labelSmall,
                    color = themeColors.textSecondary
                )
            }
        }
    }
}
