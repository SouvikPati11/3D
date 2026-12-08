package com.example.ads

object AdConstants {
    const val UNITY_GAME_ID = "800494671"
    const val BANNER_PLACEMENT_ID = "BP_Banner_Android"
    const val INTERSTITIAL_PLACEMENT_ID = "BP_Interstitial_Android"
    const val REWARDED_PLACEMENT_ID = "BP_Rewarded_Android"

    const val INTERSTITIAL_COOLDOWN_MS = 120_000L // 120 seconds minimum between interstitials
    const val INTERSTITIAL_MATCH_CADENCE = 2     // At most 1 interstitial every 2 completed matches
    const val REWARDED_COINS_AMOUNT = 100
}

/**
 * Pure Kotlin frequency cap gate for Interstitial ads so it is 100% deterministic and unit-testable.
 * Rules enforced:
 * 1. Never show during active gameplay, while paused, or on app launch.
 * 2. Minimum 120 seconds cooldown between interstitial impressions.
 * 3. Maximum 1 interstitial every 2 completed matches.
 */
class InterstitialFrequencyController(
    private val clockMs: () -> Long = { System.currentTimeMillis() },
    initialCompletedMatches: Int = 0,
    initialLastShownAtMs: Long = 0L
) {
    var totalCompletedMatches: Int = initialCompletedMatches.coerceAtLeast(0)
        private set

    var matchesSinceLastAd: Int = initialCompletedMatches.coerceAtLeast(0)
        private set

    var lastShownAtMs: Long = initialLastShownAtMs.coerceAtLeast(0L)
        private set

    fun hydrateFromPersistence(completedMatchCount: Int, lastAdTimestampMs: Long) {
        totalCompletedMatches = completedMatchCount.coerceAtLeast(0)
        // Conservative restore: if app restarts, preserve elapsed match modulo cadence only if not already shown recently
        matchesSinceLastAd = (completedMatchCount % AdConstants.INTERSTITIAL_MATCH_CADENCE).coerceAtLeast(0)
        lastShownAtMs = lastAdTimestampMs.coerceAtLeast(0L)
    }

    fun onMatchCompleted() {
        totalCompletedMatches++
        matchesSinceLastAd++
    }

    fun canShowInterstitial(
        isGameplayActive: Boolean = false,
        isMatchPaused: Boolean = false,
        isAppLaunch: Boolean = false
    ): Boolean {
        if (isGameplayActive || isMatchPaused || isAppLaunch) {
            return false
        }
        if (matchesSinceLastAd < AdConstants.INTERSTITIAL_MATCH_CADENCE) {
            return false
        }
        if (lastShownAtMs > 0L) {
            val elapsed = clockMs() - lastShownAtMs
            if (elapsed < AdConstants.INTERSTITIAL_COOLDOWN_MS) {
                return false
            }
        }
        return true
    }

    fun onInterstitialShown() {
        matchesSinceLastAd = 0
        lastShownAtMs = clockMs()
    }
}
