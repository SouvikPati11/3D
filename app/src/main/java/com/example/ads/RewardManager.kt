package com.example.ads

enum class RewardStatus {
    IDLE,
    SHOWING,
    GRANTED,
    SKIPPED,
    UNAVAILABLE
}

sealed interface RewardResolution {
    data class Granted(val coins: Int, val contextTag: String) : RewardResolution
    data object Skipped : RewardResolution
    data class Failed(val reason: String) : RewardResolution
    data object DuplicateIgnored : RewardResolution
}

/**
 * Pure Kotlin transaction guard ensuring rewards are granted STRICTLY once per verified
 * UnityAdsShowCompletionState.COMPLETED callback and NEVER on skip, failure, or duplicate click.
 */
class RewardManager(
    private val rewardAmount: Int = AdConstants.REWARDED_COINS_AMOUNT
) {
    private var nextRequestId: Long = 1L
    private var activePendingRequestId: Long? = null
    private var activeContextTag: String = ""

    fun tryBeginWatch(contextTag: String): Long? {
        if (activePendingRequestId != null) return null
        val id = nextRequestId++
        activePendingRequestId = id
        activeContextTag = contextTag
        return id
    }

    fun resolveCompletion(requestId: Long, isCompleted: Boolean): RewardResolution {
        val currentId = activePendingRequestId
        if (currentId == null || currentId != requestId) {
            return RewardResolution.DuplicateIgnored
        }
        activePendingRequestId = null
        val contextTag = activeContextTag
        activeContextTag = ""
        return if (isCompleted) {
            RewardResolution.Granted(coins = rewardAmount, contextTag = contextTag)
        } else {
            RewardResolution.Skipped
        }
    }

    fun resolveFailure(requestId: Long, reason: String): RewardResolution {
        val currentId = activePendingRequestId
        if (currentId == null || currentId != requestId) {
            return RewardResolution.DuplicateIgnored
        }
        activePendingRequestId = null
        activeContextTag = ""
        return RewardResolution.Failed(reason)
    }

    fun hasActiveRequest(): Boolean = activePendingRequestId != null
}
