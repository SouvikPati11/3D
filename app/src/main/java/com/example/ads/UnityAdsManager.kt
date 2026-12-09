package com.example.ads

import android.app.Activity
import android.content.Context
import com.example.BuildConfig
import com.unity3d.ads.IUnityAdsInitializationListener
import com.unity3d.ads.IUnityAdsLoadListener
import com.unity3d.ads.IUnityAdsShowListener
import com.unity3d.ads.UnityAds
import com.unity3d.ads.UnityAdsShowOptions
import com.unity3d.ads.metadata.MetaData
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.concurrent.atomic.AtomicBoolean

data class AdsUiState(
    val isSdkInitialized: Boolean = false,
    val isInterstitialReady: Boolean = false,
    val isRewardedReady: Boolean = false,
    val isRewardedLoading: Boolean = false,
    val isShowingFullscreenAd: Boolean = false,
    val lastRewardStatus: RewardStatus = RewardStatus.IDLE,
    val statusNotice: String? = null
)

/**
 * Centralized Unity Ads Direct SDK controller (no mediation/LevelPlay).
 * Safe on headless/Robolectric environments and never blocks gameplay if ads are unavailable.
 */
object UnityAdsManager {

    private val isInitializing = AtomicBoolean(false)
    private val isLoadingInterstitial = AtomicBoolean(false)
    private val isLoadingRewarded = AtomicBoolean(false)

    @Volatile
    internal var skipSdkInitializationForTesting: Boolean = false

    internal fun isRobolectricEnvironment(): Boolean =
        android.os.Build.FINGERPRINT.equals("robolectric", ignoreCase = true)

    val frequencyController = InterstitialFrequencyController()
    val rewardManager = RewardManager()

    private val _adsUiState = MutableStateFlow(AdsUiState())
    val adsUiState: StateFlow<AdsUiState> = _adsUiState.asStateFlow()

    /**
     * Applies child-directed / mixed-audience non-personalized privacy metadata BEFORE/AROUND SDK init.
     * Defaults to strictly child-safe (nonbehavioral = true, useroveragelimit = false).
     */
    fun applyPrivacyMetadata(context: Context, isOverAgeLimit: Boolean) {
        try {
            val nonBehavioral = !isOverAgeLimit
            val userMetaData = MetaData(context.applicationContext)
            userMetaData.set("user.nonbehavioral", nonBehavioral)
            userMetaData.commit()

            val privacyMetaData = MetaData(context.applicationContext)
            privacyMetaData.set("privacy.useroveragelimit", isOverAgeLimit)
            privacyMetaData.commit()

            UnityAds.nonBehavioral = nonBehavioral
        } catch (_: Throwable) {
            // Safe no-op in Robolectric / unsupported environments
        }
    }

    fun initialize(
        context: Context,
        isOverAgeLimit: Boolean,
        testMode: Boolean = BuildConfig.DEBUG
    ) {
        val appContext = context.applicationContext
        applyPrivacyMetadata(appContext, isOverAgeLimit)
        if (skipSdkInitializationForTesting || isRobolectricEnvironment()) return

        try {
            if (!UnityAds.isSupported) return
            if (UnityAds.isInitialized) {
                _adsUiState.update { it.copy(isSdkInitialized = true) }
                preloadAllPlacements()
                return
            }
            if (!isInitializing.compareAndSet(false, true)) return

            UnityAds.debugMode = BuildConfig.DEBUG
            UnityAds.initialize(
                appContext,
                AdConstants.UNITY_GAME_ID,
                testMode,
                object : IUnityAdsInitializationListener {
                    override fun onInitializationComplete() {
                        isInitializing.set(false)
                        _adsUiState.update { it.copy(isSdkInitialized = true) }
                        preloadAllPlacements()
                    }

                    override fun onInitializationFailed(
                        error: UnityAds.UnityAdsInitializationError?,
                        message: String?
                    ) {
                        isInitializing.set(false)
                        _adsUiState.update { it.copy(isSdkInitialized = false) }
                    }
                }
            )
        } catch (_: Throwable) {
            isInitializing.set(false)
        }
    }

    fun preloadAllPlacements() {
        loadInterstitial()
        loadRewarded()
    }

    fun loadInterstitial() {
        try {
            if (!UnityAds.isSupported || !UnityAds.isInitialized) return
            if (_adsUiState.value.isInterstitialReady) return
            if (!isLoadingInterstitial.compareAndSet(false, true)) return

            UnityAds.load(
                AdConstants.INTERSTITIAL_PLACEMENT_ID,
                object : IUnityAdsLoadListener {
                    override fun onUnityAdsAdLoaded(placementId: String?) {
                        isLoadingInterstitial.set(false)
                        _adsUiState.update { it.copy(isInterstitialReady = true) }
                    }

                    override fun onUnityAdsFailedToLoad(
                        placementId: String?,
                        error: UnityAds.UnityAdsLoadError?,
                        message: String?
                    ) {
                        isLoadingInterstitial.set(false)
                        _adsUiState.update { it.copy(isInterstitialReady = false) }
                    }
                }
            )
        } catch (_: Throwable) {
            isLoadingInterstitial.set(false)
        }
    }

    fun loadRewarded() {
        try {
            if (!UnityAds.isSupported) return
            if (!UnityAds.isInitialized) {
                _adsUiState.update {
                    it.copy(
                        isRewardedReady = false,
                        isRewardedLoading = false,
                        statusNotice = "Ad service initializing. Tap again in a moment to retry."
                    )
                }
                return
            }
            if (_adsUiState.value.isRewardedReady) return
            if (!isLoadingRewarded.compareAndSet(false, true)) return
            _adsUiState.update { it.copy(isRewardedLoading = true) }

            UnityAds.load(
                AdConstants.REWARDED_PLACEMENT_ID,
                object : IUnityAdsLoadListener {
                    override fun onUnityAdsAdLoaded(placementId: String?) {
                        isLoadingRewarded.set(false)
                        _adsUiState.update { state ->
                            val recoveredNotice = if (state.lastRewardStatus == RewardStatus.UNAVAILABLE) {
                                "Rewarded ad ready — tap to watch!"
                            } else {
                                state.statusNotice
                            }
                            state.copy(
                                isRewardedReady = true,
                                isRewardedLoading = false,
                                lastRewardStatus = if (state.lastRewardStatus == RewardStatus.UNAVAILABLE) {
                                    RewardStatus.IDLE
                                } else {
                                    state.lastRewardStatus
                                },
                                statusNotice = recoveredNotice
                            )
                        }
                    }

                    override fun onUnityAdsFailedToLoad(
                        placementId: String?,
                        error: UnityAds.UnityAdsLoadError?,
                        message: String?
                    ) {
                        isLoadingRewarded.set(false)
                        _adsUiState.update {
                            it.copy(
                                isRewardedReady = false,
                                isRewardedLoading = false,
                                lastRewardStatus = RewardStatus.UNAVAILABLE,
                                statusNotice = "Rewarded ad unavailable right now. Tap to retry."
                            )
                        }
                    }
                }
            )
        } catch (_: Throwable) {
            isLoadingRewarded.set(false)
            _adsUiState.update {
                it.copy(
                    isRewardedReady = false,
                    isRewardedLoading = false,
                    lastRewardStatus = RewardStatus.UNAVAILABLE,
                    statusNotice = "Rewarded ad unavailable right now. Tap to retry."
                )
            }
        }
    }

    /**
     * Attempts to show an interstitial ONLY at natural post-match breaks when frequency caps allow.
     * Always invokes [onComplete] reliably so navigation is never blocked if ads are unavailable.
     */
    fun showInterstitialIfEligible(
        activity: Activity?,
        onShownConfirmed: () -> Unit = {},
        onComplete: () -> Unit
    ) {
        if (!frequencyController.canShowInterstitial(
                isGameplayActive = false,
                isMatchPaused = false,
                isAppLaunch = false
            )
        ) {
            onComplete()
            return
        }

        if (activity == null || activity.isFinishing || activity.isDestroyed) {
            onComplete()
            return
        }

        val ready = try {
            UnityAds.isInitialized && _adsUiState.value.isInterstitialReady
        } catch (_: Throwable) {
            false
        }

        if (!ready || _adsUiState.value.isShowingFullscreenAd) {
            loadInterstitial()
            onComplete()
            return
        }

        _adsUiState.update {
            it.copy(isInterstitialReady = false, isShowingFullscreenAd = true)
        }
        try {
            UnityAds.show(
                activity,
                AdConstants.INTERSTITIAL_PLACEMENT_ID,
                UnityAdsShowOptions(),
                object : IUnityAdsShowListener {
                    override fun onUnityAdsShowFailure(
                        placementId: String?,
                        error: UnityAds.UnityAdsShowError?,
                        message: String?
                    ) {
                        _adsUiState.update { it.copy(isShowingFullscreenAd = false) }
                        loadInterstitial()
                        onComplete()
                    }

                    override fun onUnityAdsShowStart(placementId: String?) {
                        frequencyController.onInterstitialShown()
                        onShownConfirmed()
                    }

                    override fun onUnityAdsShowClick(placementId: String?) = Unit

                    override fun onUnityAdsShowComplete(
                        placementId: String?,
                        state: UnityAds.UnityAdsShowCompletionState?
                    ) {
                        _adsUiState.update { it.copy(isShowingFullscreenAd = false) }
                        loadInterstitial()
                        onComplete()
                    }
                }
            )
        } catch (_: Throwable) {
            _adsUiState.update { it.copy(isShowingFullscreenAd = false) }
            onComplete()
        }
    }

    /**
     * Shows a Rewarded Ad on explicit user opt-in button click and grants coins strictly on COMPLETED.
     */
    fun showRewardedAd(
        activity: Activity?,
        contextTag: String,
        onRewardGranted: (Int) -> Unit,
        onStatusMessage: (String) -> Unit
    ) {
        showRewardedActionAd(
            activity = activity,
            contextTag = contextTag,
            successNotice = "Earned +${AdConstants.REWARDED_COINS_AMOUNT} Coins!",
            incompleteNotice = "Watch the full ad to earn the reward.",
            onCompletedVerified = { onRewardGranted(AdConstants.REWARDED_COINS_AMOUNT) },
            onStatusMessage = onStatusMessage
        )
    }

    /**
     * Feature-isolated Rewarded Ad flow used independently by Skip Turn, Winner Bonus, and Home Shop.
     * Grants reward/action STRICTLY once per verified [UnityAds.UnityAdsShowCompletionState.COMPLETED].
     */
    fun showRewardedActionAd(
        activity: Activity?,
        contextTag: String,
        successNotice: String,
        incompleteNotice: String = "Watch the full ad to unlock this reward.",
        onCompletedVerified: () -> Unit,
        onStatusMessage: (String) -> Unit = {}
    ) {
        if (_adsUiState.value.isShowingFullscreenAd || rewardManager.hasActiveRequest()) {
            return
        }

        if (activity == null || activity.isFinishing || activity.isDestroyed) {
            val msg = "Rewarded ad unavailable right now."
            _adsUiState.update {
                it.copy(
                    lastRewardStatus = RewardStatus.UNAVAILABLE,
                    statusNotice = msg
                )
            }
            onStatusMessage(msg)
            return
        }

        val ready = try {
            UnityAds.isInitialized && _adsUiState.value.isRewardedReady
        } catch (_: Throwable) {
            false
        }

        if (!ready) {
            loadRewarded()
            val msg = "Rewarded ad not ready yet. Retrying — please tap again shortly."
            _adsUiState.update {
                it.copy(
                    lastRewardStatus = RewardStatus.UNAVAILABLE,
                    statusNotice = msg
                )
            }
            onStatusMessage(msg)
            return
        }

        val requestId = rewardManager.tryBeginWatch(contextTag) ?: return
        _adsUiState.update {
            it.copy(
                isRewardedReady = false,
                isShowingFullscreenAd = true,
                lastRewardStatus = RewardStatus.SHOWING,
                statusNotice = null
            )
        }

        try {
            UnityAds.show(
                activity,
                AdConstants.REWARDED_PLACEMENT_ID,
                UnityAdsShowOptions(),
                object : IUnityAdsShowListener {
                    override fun onUnityAdsShowFailure(
                        placementId: String?,
                        error: UnityAds.UnityAdsShowError?,
                        message: String?
                    ) {
                        rewardManager.resolveFailure(requestId, message ?: "Show failed")
                        val msg = "Ad unavailable. No reward granted."
                        _adsUiState.update {
                            it.copy(
                                isShowingFullscreenAd = false,
                                lastRewardStatus = RewardStatus.UNAVAILABLE,
                                statusNotice = msg
                            )
                        }
                        loadRewarded()
                        onStatusMessage(msg)
                    }

                    override fun onUnityAdsShowStart(placementId: String?) = Unit

                    override fun onUnityAdsShowClick(placementId: String?) = Unit

                    override fun onUnityAdsShowComplete(
                        placementId: String?,
                        state: UnityAds.UnityAdsShowCompletionState?
                    ) {
                        val isCompleted = state == UnityAds.UnityAdsShowCompletionState.COMPLETED
                        val resolution = rewardManager.resolveCompletion(requestId, isCompleted)
                        _adsUiState.update { it.copy(isShowingFullscreenAd = false) }
                        loadRewarded()

                        when (resolution) {
                            is RewardResolution.Granted -> {
                                _adsUiState.update {
                                    it.copy(
                                        lastRewardStatus = RewardStatus.GRANTED,
                                        statusNotice = successNotice
                                    )
                                }
                                onCompletedVerified()
                                onStatusMessage(successNotice)
                            }
                            RewardResolution.Skipped -> {
                                _adsUiState.update {
                                    it.copy(
                                        lastRewardStatus = RewardStatus.SKIPPED,
                                        statusNotice = incompleteNotice
                                    )
                                }
                                onStatusMessage(incompleteNotice)
                            }
                            else -> Unit
                        }
                    }
                }
            )
        } catch (_: Throwable) {
            rewardManager.resolveFailure(requestId, "Exception showing ad")
            val msg = "Ad unavailable right now."
            _adsUiState.update {
                it.copy(
                    isShowingFullscreenAd = false,
                    lastRewardStatus = RewardStatus.UNAVAILABLE,
                    statusNotice = msg
                )
            }
            onStatusMessage(msg)
        }
    }

    fun clearStatusNotice() {
        _adsUiState.update { it.copy(statusNotice = null) }
    }
}
