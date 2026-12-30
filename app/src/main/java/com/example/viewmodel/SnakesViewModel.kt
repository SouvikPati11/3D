package com.example.viewmodel

import android.app.Activity
import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ads.AdConstants
import com.example.ads.UnityAdsManager
import com.example.audio.GameAudioBridge
import com.example.data.GameDataStore
import com.example.data.WalletTransactionResult
import com.example.game.BoardPoint
import com.example.game.PlayerColor
import com.example.game.SnakesAndLaddersEngine
import com.example.game.SnakesExecutionResult
import com.example.game.SnakesGameState
import com.example.game.SnakesJumpType
import com.example.game.SnakesTurnPhase
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.sin
import kotlin.random.Random

data class SnakesAnimatedToken(
    val color: PlayerColor,
    val point: BoardPoint,
    val hopElevation: Float
)

data class SnakesHistoryEntry(
    val id: Long,
    val turnNumber: Int,
    val playerColor: PlayerColor,
    val playerName: String,
    val diceValue: Int,
    val summary: String,
    val jumpType: SnakesJumpType = SnakesJumpType.NONE
)

data class SnakesUiState(
    val gameState: SnakesGameState? = null,
    val animatedToken: SnakesAnimatedToken? = null,
    val isDiceRolling: Boolean = false,
    val rollId: Long = 0L,
    val activeRollResult: Int? = null,
    val activeRollOwnerColor: PlayerColor? = null,
    val isFinalFaceLocked: Boolean = false,
    val rollingFacePreview: Int = 6,
    val playerDiceValues: Map<PlayerColor, Int> = emptyMap(),
    val isAwaitingMoveDecision: Boolean = false,
    val decisionRollId: Long = 0L,
    val decisionTotalMs: Long = SnakesViewModel.MOVE_DECISION_WINDOW_MS,
    val decisionRemainingMs: Long = 0L,
    val pendingRolledValue: Int? = null,
    val isHumanDecisionActive: Boolean = false,
    val eventBanner: String? = null,
    val turnHistory: List<SnakesHistoryEntry> = emptyList(),
    val lastCompletedMatchId: String = "",
    val lastHumanWon: Boolean = false,
    val lastSettledCoinDelta: Int? = null,
    val walletErrorMessage: String? = null,
    val pendingSettlementMatchId: String? = null,
    val pendingSettlementHumanWon: Boolean? = null,
    val pendingBonusMatchId: String? = null
)

private data class PendingSnakesMoveDecision(
    val preState: SnakesGameState,
    val rollId: Long,
    val rolledValue: Int,
    val executionResult: SnakesExecutionResult
)

class SnakesViewModel(application: Application) : AndroidViewModel(application) {

    companion object {
        const val MOVE_DECISION_WINDOW_MS = 3000L
        const val DECISION_TICK_MS = 100L
        const val WALK_STEPS_PER_SQUARE = 8
        const val WALK_STEP_DELAY_MS = 22L
        const val JUMP_ANTICIPATION_DELAY_MS = 160L
        const val LADDER_STEPS = 22
        const val LADDER_STEP_DELAY_MS = 22L
        const val SNAKE_STEPS = 24
        const val SNAKE_STEP_DELAY_MS = 22L
    }

    val dataStore = GameDataStore(application.applicationContext)
    private val soundPlayer = GameAudioBridge.soundPlayer(application.applicationContext)

    val savedSnakesGame: StateFlow<SnakesGameState?> = dataStore.savedSnakesGameFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = null
        )

    private val _uiState = MutableStateFlow(SnakesUiState())
    val uiState: StateFlow<SnakesUiState> = _uiState.asStateFlow()

    private val _animatedTokenFlow = MutableStateFlow<SnakesAnimatedToken?>(null)
    val animatedTokenFlow: StateFlow<SnakesAnimatedToken?> = _animatedTokenFlow.asStateFlow()

    private var actionJob: Job? = null
    private var aiLoopJob: Job? = null
    private var bannerJob: Job? = null
    private var decisionTimerJob: Job? = null
    private var persistJob: Job? = null
    private var pendingDecision: PendingSnakesMoveDecision? = null
    private var resolvedDecisionRollId: Long = -1L
    private var isProcessing = false
    private var rollSequence = 0L

    private fun nextRollId(): Long = ++rollSequence

    internal var diceRoller: () -> Int = { SnakesAndLaddersEngine.rollDice() }

    private var lastPlayerSpecs: List<Pair<PlayerColor, String>> = listOf(
        PlayerColor.RED to "You",
        PlayerColor.GREEN to PlayerColor.GREEN.displayName
    )

    fun startNewMatch(playerSpecs: List<Pair<PlayerColor, String>>) {
        cancelJobs()
        isProcessing = false
        resolvedDecisionRollId = -1L
        lastPlayerSpecs = playerSpecs
        val newGame = SnakesAndLaddersEngine.createNewGame(playerSpecs)
        _uiState.value = SnakesUiState(
            gameState = newGame,
            rollId = _uiState.value.rollId,
            rollingFacePreview = newGame.diceValue,
            activeRollOwnerColor = null,
            playerDiceValues = newGame.players.associate { it.color to 1 },
            eventBanner = "Snakes & Ladders Started!"
        )
        scheduleBannerClear()
        viewModelScope.launch {
            runCatching { dataStore.chargeMatchEntryFeeResult(newGame.matchId) }
            runCatching { dataStore.saveSnakesGameState(newGame) }
        }
        scheduleComputerTurnIfNeeded()
    }

    fun replayLastMatch() {
        startNewMatch(lastPlayerSpecs)
    }

    fun resumeSavedMatch(): Boolean {
        val saved = savedSnakesGame.value ?: return false
        cancelJobs()
        isProcessing = false
        resolvedDecisionRollId = -1L
        lastPlayerSpecs = saved.players.map { it.color to it.name }
        val normalized = if (saved.turnPhase == SnakesTurnPhase.AWAITING_MOVE_DECISION) {
            saved.copy(turnPhase = SnakesTurnPhase.AWAITING_ROLL)
        } else {
            saved
        }
        _uiState.value = SnakesUiState(
            gameState = normalized,
            rollId = _uiState.value.rollId,
            rollingFacePreview = normalized.diceValue,
            activeRollOwnerColor = null,
            playerDiceValues = normalized.players.associate { it.color to 1 },
            eventBanner = "Match Resumed!"
        )
        scheduleBannerClear()
        scheduleComputerTurnIfNeeded()
        return true
    }

    fun restartCurrentMatch() {
        val current = _uiState.value.gameState ?: return
        startNewMatch(current.players.map { it.color to it.name })
    }

    fun pauseGame() {
        soundPlayer.playButtonClick()
        cancelActionAndAiJobs()
        _uiState.update { ui ->
            val recovered = ui.gameState?.let { gs ->
                val recoveredPhase = recoverStablePhase(gs.turnPhase)
                gs.copy(isPaused = true, turnPhase = recoveredPhase)
            }
            ui.copy(
                gameState = recovered,
                isDiceRolling = false,
                activeRollResult = null,
                activeRollOwnerColor = null,
                isFinalFaceLocked = false,
                isAwaitingMoveDecision = false,
                decisionRemainingMs = 0L,
                pendingRolledValue = null,
                isHumanDecisionActive = false,
                animatedToken = null,
                rollingFacePreview = recovered?.diceValue ?: ui.rollingFacePreview
            )
        }
        persistCurrentState()
    }

    fun resumeFromPause() {
        soundPlayer.playButtonClick()
        _uiState.update { ui ->
            val recovered = ui.gameState?.let { gs ->
                val recoveredPhase = recoverStablePhase(gs.turnPhase)
                gs.copy(isPaused = false, turnPhase = recoveredPhase)
            }
            ui.copy(
                gameState = recovered,
                isDiceRolling = false,
                activeRollResult = null,
                activeRollOwnerColor = null,
                isFinalFaceLocked = false,
                isAwaitingMoveDecision = false,
                decisionRemainingMs = 0L,
                pendingRolledValue = null,
                isHumanDecisionActive = false,
                animatedToken = null
            )
        }
        scheduleComputerTurnIfNeeded()
    }

    fun onAppBackgrounded() {
        val current = _uiState.value.gameState ?: return
        if (current.winner == null && !current.isPaused) {
            cancelActionAndAiJobs()
            _uiState.update { ui ->
                val recovered = ui.gameState?.let { gs ->
                    val recoveredPhase = recoverStablePhase(gs.turnPhase)
                    gs.copy(isPaused = true, turnPhase = recoveredPhase)
                }
                ui.copy(
                    gameState = recovered,
                    isDiceRolling = false,
                    activeRollResult = null,
                    activeRollOwnerColor = null,
                    isFinalFaceLocked = false,
                    isAwaitingMoveDecision = false,
                    decisionRemainingMs = 0L,
                    pendingRolledValue = null,
                    isHumanDecisionActive = false,
                    animatedToken = null,
                    rollingFacePreview = recovered?.diceValue ?: ui.rollingFacePreview
                )
            }
        }
        persistCurrentState()
    }

    fun exitToHome() {
        cancelJobs()
        isProcessing = false
        resolvedDecisionRollId = -1L
        persistCurrentState()
        _uiState.update {
            it.copy(
                gameState = null,
                animatedToken = null,
                isDiceRolling = false,
                activeRollResult = null,
                activeRollOwnerColor = null,
                isFinalFaceLocked = false,
                isAwaitingMoveDecision = false,
                decisionRemainingMs = 0L,
                pendingRolledValue = null,
                isHumanDecisionActive = false,
                turnHistory = emptyList()
            )
        }
    }

    fun persistCurrentState() {
        val state = _uiState.value.gameState ?: return
        persistStateAsync(state)
    }

    private fun persistStateAsync(state: SnakesGameState) {
        persistJob?.cancel()
        persistJob = viewModelScope.launch {
            runCatching { dataStore.saveSnakesGameState(state) }
        }
    }

    fun watchWinnerBonusAd(
        activity: Activity?,
        matchId: String,
        claimedBonusIds: Set<String>,
        onStatusMessage: (String) -> Unit = {}
    ) {
        if (matchId.isBlank()) {
            val msg = "Unable to identify completed match for ad bonus."
            _uiState.update { it.copy(walletErrorMessage = msg) }
            onStatusMessage(msg)
            return
        }
        if (matchId in claimedBonusIds) {
            onStatusMessage("Extra +${AdConstants.REWARDED_COINS_AMOUNT} Coins already claimed for this match.")
            return
        }
        UnityAdsManager.showRewardedActionAd(
            activity = activity,
            contextTag = "snakes_winner_bonus_coins",
            successNotice = "Bonus +${AdConstants.REWARDED_COINS_AMOUNT} Coins earned!",
            incompleteNotice = "Watch the full ad to claim +${AdConstants.REWARDED_COINS_AMOUNT} extra coins.",
            onCompletedVerified = {
                viewModelScope.launch {
                    applyMatchAdBonus(matchId, onStatusMessage)
                }
            },
            onStatusMessage = onStatusMessage
        )
    }

    internal suspend fun applyMatchAdBonus(
        matchId: String,
        onStatusMessage: (String) -> Unit = {}
    ): WalletTransactionResult {
        val tx = dataStore.claimResultBonusForMatchResult(
            matchId = matchId,
            bonusCoins = AdConstants.REWARDED_COINS_AMOUNT
        )
        when (tx) {
            is WalletTransactionResult.Success,
            is WalletTransactionResult.AlreadyProcessed -> {
                _uiState.update { it.copy(walletErrorMessage = null, pendingBonusMatchId = null) }
            }
            is WalletTransactionResult.Failure -> {
                _uiState.update {
                    it.copy(walletErrorMessage = tx.message, pendingBonusMatchId = matchId)
                }
                onStatusMessage(tx.message)
            }
        }
        return tx
    }

    fun retryPendingWalletTransactions() {
        val current = _uiState.value
        viewModelScope.launch {
            var lastError: String? = null
            var settledDelta = current.lastSettledCoinDelta
            var pendingId = current.pendingSettlementMatchId
            var pendingWon = current.pendingSettlementHumanWon
            if (pendingId != null && pendingWon != null) {
                when (val res = dataStore.settleMatchWinOutcomeResult(pendingId, pendingWon)) {
                    is WalletTransactionResult.Success -> {
                        settledDelta = res.delta
                        pendingId = null
                        pendingWon = null
                    }
                    is WalletTransactionResult.AlreadyProcessed -> {
                        settledDelta = res.recordedDelta
                        pendingId = null
                        pendingWon = null
                    }
                    is WalletTransactionResult.Failure -> {
                        lastError = res.message
                    }
                }
            }
            var pendingBonus = current.pendingBonusMatchId
            if (pendingBonus != null) {
                when (val res = dataStore.claimResultBonusForMatchResult(
                    pendingBonus,
                    AdConstants.REWARDED_COINS_AMOUNT
                )) {
                    is WalletTransactionResult.Success,
                    is WalletTransactionResult.AlreadyProcessed -> pendingBonus = null
                    is WalletTransactionResult.Failure -> lastError = res.message
                }
            }
            _uiState.update {
                it.copy(
                    lastSettledCoinDelta = settledDelta,
                    pendingSettlementMatchId = pendingId,
                    pendingSettlementHumanWon = pendingWon,
                    pendingBonusMatchId = pendingBonus,
                    walletErrorMessage = lastError
                )
            }
        }
    }

    fun clearWalletError() {
        _uiState.update { it.copy(walletErrorMessage = null) }
    }

    /**
     * Manual dice roll strictly allowed ONLY on the Human player's turn.
     */
    fun onRollDice() {
        val current = _uiState.value.gameState ?: return
        if (isProcessing || _uiState.value.isDiceRolling || current.isPaused || current.winner != null) return
        if (!current.currentPlayer.isHuman || current.turnPhase != SnakesTurnPhase.AWAITING_ROLL) return
        if (actionJob?.isActive == true) return

        actionJob = viewModelScope.launch {
            performSnakesRollAndAwaitDecision()
        }
    }

    /**
     * Executes the pending human move immediately during the 3-second decision window
     * and cancels the decision timer. Safe against duplicate calls or stale roll IDs.
     */
    fun confirmPendingMove(): Boolean {
        val pending = pendingDecision ?: return false
        val current = _uiState.value.gameState ?: return false
        if (current.isPaused || current.winner != null) return false
        if (current.turnPhase != SnakesTurnPhase.AWAITING_MOVE_DECISION) return false
        if (pending.rollId == resolvedDecisionRollId) return false
        if (isProcessing || actionJob?.isActive == true) return false

        dispatchPendingMove(pending)
        return true
    }

    private fun dispatchPendingMove(pending: PendingSnakesMoveDecision) {
        if (pending.rollId == resolvedDecisionRollId) return
        resolvedDecisionRollId = pending.rollId
        pendingDecision = null
        decisionTimerJob?.cancel()
        decisionTimerJob = null

        _uiState.update {
            it.copy(
                isAwaitingMoveDecision = false,
                decisionRemainingMs = 0L,
                pendingRolledValue = null,
                isHumanDecisionActive = false
            )
        }

        actionJob = viewModelScope.launch {
            executePendingMove(pending)
            scheduleComputerTurnIfNeeded()
        }
    }

    private fun startHumanDecisionTimer(pending: PendingSnakesMoveDecision) {
        decisionTimerJob?.cancel()
        pendingDecision = pending
        val outcome = pending.executionResult.outcome
        val decisionBanner = if (outcome.overshootBlocked) {
            val needed = SnakesAndLaddersEngine.WIN_SQUARE - outcome.fromSquare
            "Need exact $needed! Tap token to skip (3s)"
        } else {
            "Rolled ${pending.rolledValue}! Tap your token to move (3s)"
        }
        _uiState.update {
            it.copy(
                isDiceRolling = false,
                isFinalFaceLocked = true,
                rollingFacePreview = pending.rolledValue,
                activeRollResult = pending.rolledValue,
                activeRollOwnerColor = pending.preState.currentPlayer.color,
                playerDiceValues = it.playerDiceValues + (pending.preState.currentPlayer.color to pending.rolledValue),
                isAwaitingMoveDecision = true,
                decisionRollId = pending.rollId,
                decisionTotalMs = MOVE_DECISION_WINDOW_MS,
                decisionRemainingMs = MOVE_DECISION_WINDOW_MS,
                pendingRolledValue = pending.rolledValue,
                isHumanDecisionActive = true,
                gameState = pending.preState.copy(
                    diceValue = pending.rolledValue,
                    turnPhase = SnakesTurnPhase.AWAITING_MOVE_DECISION,
                    statusMessage = decisionBanner
                )
            )
        }
        showBanner(decisionBanner)

        decisionTimerJob = viewModelScope.launch {
            var remaining = MOVE_DECISION_WINDOW_MS
            while (remaining > 0L) {
                delay(DECISION_TICK_MS)
                val latest = _uiState.value.gameState
                if (latest == null || latest.isPaused || latest.winner != null ||
                    latest.turnPhase != SnakesTurnPhase.AWAITING_MOVE_DECISION ||
                    resolvedDecisionRollId == pending.rollId
                ) {
                    return@launch
                }
                remaining = (remaining - DECISION_TICK_MS).coerceAtLeast(0L)
                _uiState.update { ui ->
                    if (ui.decisionRollId == pending.rollId && ui.isAwaitingMoveDecision) {
                        ui.copy(decisionRemainingMs = remaining)
                    } else {
                        ui
                    }
                }
            }
            val latest = _uiState.value.gameState
            if (latest != null && !latest.isPaused && latest.winner == null &&
                latest.turnPhase == SnakesTurnPhase.AWAITING_MOVE_DECISION &&
                resolvedDecisionRollId != pending.rollId
            ) {
                dispatchPendingMove(pending)
            }
        }
    }

    private fun scheduleComputerTurnIfNeeded() {
        val current = _uiState.value.gameState ?: return
        if (current.isPaused || current.winner != null || current.currentPlayer.isHuman) return
        if (isProcessing || aiLoopJob?.isActive == true) return

        aiLoopJob = viewModelScope.launch {
            while (true) {
                val state = _uiState.value.gameState ?: break
                if (state.isPaused || state.winner != null || state.currentPlayer.isHuman) break
                if (state.turnPhase != SnakesTurnPhase.AWAITING_ROLL) break

                delay(420L)
                val latest = _uiState.value.gameState ?: break
                if (latest.isPaused || latest.winner != null || latest.currentPlayer.isHuman) break
                performSnakesRollAndAwaitDecision()
            }
        }
    }

    private suspend fun performSnakesRollAndAwaitDecision() {
        val preState = _uiState.value.gameState ?: return
        if (preState.isPaused || preState.winner != null || preState.turnPhase != SnakesTurnPhase.AWAITING_ROLL) {
            return
        }
        isProcessing = true
        var committed = false
        try {
            soundPlayer.playDiceRoll()
            val rolled = diceRoller().coerceIn(1, 6)
            val rollId = nextRollId()
            _uiState.update {
                it.copy(
                    isDiceRolling = true,
                    rollId = rollId,
                    activeRollResult = rolled,
                    activeRollOwnerColor = preState.currentPlayer.color,
                    isFinalFaceLocked = false,
                    isAwaitingMoveDecision = false,
                    decisionRemainingMs = 0L,
                    pendingRolledValue = null,
                    isHumanDecisionActive = false,
                    gameState = preState.copy(turnPhase = SnakesTurnPhase.ROLLING_DICE)
                )
            }

            // Early/mid spinning shuffle (0..368ms); lock to immutable final result before ease-out settle (368..692ms)
            val shuffleDelays = longArrayOf(45L, 50L, 55L, 62L, 72L, 84L)
            var lastPreview = _uiState.value.rollingFacePreview
            for (stepDelay in shuffleDelays) {
                var next = Random.nextInt(1, 7)
                if (next == lastPreview) next = (next % 6) + 1
                lastPreview = next
                _uiState.update { ui ->
                    if (ui.rollId == rollId && ui.isDiceRolling && !ui.isFinalFaceLocked) {
                        ui.copy(rollingFacePreview = next)
                    } else {
                        ui
                    }
                }
                delay(stepDelay)
            }

            val lockedResult = _uiState.value.activeRollResult ?: rolled
            _uiState.update { ui ->
                if (ui.rollId == rollId && ui.isDiceRolling) {
                    ui.copy(
                        rollingFacePreview = lockedResult,
                        isFinalFaceLocked = true
                    )
                } else {
                    ui
                }
            }
            for (settleDelay in longArrayOf(96L, 108L, 120L)) {
                delay(settleDelay)
            }

            val finalResult = _uiState.value.activeRollResult ?: lockedResult
            val result = SnakesAndLaddersEngine.executeRoll(preState, finalResult)
            val pending = PendingSnakesMoveDecision(
                preState = preState,
                rollId = rollId,
                rolledValue = finalResult,
                executionResult = result
            )

            if (preState.currentPlayer.isHuman) {
                committed = true
                isProcessing = false
                startHumanDecisionTimer(pending)
            } else {
                // Commit dice face immediately for bot, pause briefly so user reads the die, then animate slowly
                _uiState.update {
                    it.copy(
                        rollingFacePreview = finalResult,
                        activeRollResult = finalResult,
                        activeRollOwnerColor = preState.currentPlayer.color,
                        isFinalFaceLocked = true,
                        isDiceRolling = false,
                        playerDiceValues = it.playerDiceValues + (preState.currentPlayer.color to finalResult),
                        gameState = preState.copy(
                            diceValue = finalResult,
                            turnPhase = SnakesTurnPhase.ANIMATING_MOVE
                        )
                    )
                }
                committed = true
                delay(260L)
                executePendingMoveBody(pending)
            }
        } finally {
            if (!committed) {
                withContext(NonCancellable) {
                    _uiState.update { ui ->
                        val gs = ui.gameState
                        val reverted = if (gs != null && gs.matchId == preState.matchId &&
                            (gs.turnPhase == SnakesTurnPhase.ROLLING_DICE ||
                                gs.turnPhase == SnakesTurnPhase.AWAITING_MOVE_DECISION ||
                                gs.turnPhase == SnakesTurnPhase.ANIMATING_MOVE)
                        ) {
                            preState
                        } else {
                            gs
                        }
                        ui.copy(
                            isDiceRolling = false,
                            activeRollResult = null,
                            activeRollOwnerColor = null,
                            isFinalFaceLocked = false,
                            isAwaitingMoveDecision = false,
                            decisionRemainingMs = 0L,
                            pendingRolledValue = null,
                            isHumanDecisionActive = false,
                            animatedToken = null,
                            rollingFacePreview = reverted?.diceValue ?: preState.diceValue,
                            gameState = reverted
                        )
                    }
                }
            }
            isProcessing = false
        }
    }

    private suspend fun executePendingMove(pending: PendingSnakesMoveDecision) {
        isProcessing = true
        var committed = false
        try {
            committed = executePendingMoveBody(pending)
        } finally {
            if (!committed) {
                withContext(NonCancellable) {
                    _uiState.update { ui ->
                        val gs = ui.gameState
                        val reverted = if (gs != null && gs.matchId == pending.preState.matchId &&
                            (gs.turnPhase == SnakesTurnPhase.ANIMATING_MOVE ||
                                gs.turnPhase == SnakesTurnPhase.AWAITING_MOVE_DECISION)
                        ) {
                            pending.preState
                        } else {
                            gs
                        }
                        ui.copy(
                            animatedToken = null,
                            activeRollResult = null,
                            activeRollOwnerColor = null,
                            isFinalFaceLocked = false,
                            isAwaitingMoveDecision = false,
                            decisionRemainingMs = 0L,
                            pendingRolledValue = null,
                            isHumanDecisionActive = false,
                            gameState = reverted
                        )
                    }
                }
            }
            isProcessing = false
        }
    }

    private suspend fun executePendingMoveBody(pending: PendingSnakesMoveDecision): Boolean {
        val preState = pending.preState
        val finalResult = pending.rolledValue
        val result = pending.executionResult
        val outcome = result.outcome

        _uiState.update {
            it.copy(
                rollingFacePreview = finalResult,
                activeRollResult = finalResult,
                activeRollOwnerColor = preState.currentPlayer.color,
                isFinalFaceLocked = true,
                isDiceRolling = false,
                isAwaitingMoveDecision = false,
                decisionRemainingMs = 0L,
                pendingRolledValue = null,
                isHumanDecisionActive = false,
                gameState = preState.copy(
                    diceValue = finalResult,
                    turnPhase = SnakesTurnPhase.ANIMATING_MOVE
                )
            )
        }

        if (!outcome.overshootBlocked) {
            // Slower step-by-step walk along numbered squares so every move is clearly observable
            val walkStart = outcome.fromSquare
            for (sq in walkStart until outcome.landedSquare) {
                val pStart = SnakesAndLaddersEngine.squareToBoardPoint(sq)
                val pEnd = SnakesAndLaddersEngine.squareToBoardPoint(sq + 1)
                animateSegment(
                    color = outcome.playerColor,
                    start = pStart,
                    end = pEnd,
                    steps = WALK_STEPS_PER_SQUARE,
                    arcMultiplier = 0.85f,
                    stepDelayMs = WALK_STEP_DELAY_MS
                )
                soundPlayer.playTokenStep()
            }

            // Climb ladder or slide along snake curve smoothly
            if (outcome.jumpType != SnakesJumpType.NONE) {
                delay(JUMP_ANTICIPATION_DELAY_MS)
                val jumpStart = SnakesAndLaddersEngine.squareToBoardPoint(outcome.landedSquare)
                val jumpEnd = SnakesAndLaddersEngine.squareToBoardPoint(outcome.finalSquare)
                if (outcome.jumpType == SnakesJumpType.LADDER) {
                    soundPlayer.playLadderClimb()
                    animateSegment(
                        color = outcome.playerColor,
                        start = jumpStart,
                        end = jumpEnd,
                        steps = LADDER_STEPS,
                        arcMultiplier = 1.15f,
                        stepDelayMs = LADDER_STEP_DELAY_MS
                    )
                } else {
                    soundPlayer.playSnakeSlide()
                    val snakeIdx = SnakesAndLaddersEngine.SNAKES.indexOfFirst {
                        it.start == outcome.landedSquare && it.end == outcome.finalSquare
                    }.coerceAtLeast(0)
                    animateSnakeSlideSegment(
                        color = outcome.playerColor,
                        start = jumpStart,
                        end = jumpEnd,
                        snakeIndex = snakeIdx,
                        steps = SNAKE_STEPS,
                        stepDelayMs = SNAKE_STEP_DELAY_MS
                    )
                }
            }
        } else {
            soundPlayer.playButtonClick()
        }

        var humanWonMatch = false
        var settledDelta: Int? = null
        var walletError: String? = null
        var pendingSettlementId: String? = null
        var pendingSettlementWon: Boolean? = null

        if (outcome.wonMatch) {
            soundPlayer.playVictory()
            UnityAdsManager.frequencyController.onMatchCompleted()
            val freq = UnityAdsManager.frequencyController
            runCatching {
                dataStore.saveInterstitialStats(freq.totalCompletedMatches, freq.lastShownAtMs)
            }
            humanWonMatch = result.nextState.players.any {
                it.isHuman && it.color == result.nextState.winner
            }
            if (humanWonMatch) {
                when (val tx = dataStore.settleMatchWinOutcomeResult(
                    matchId = result.nextState.matchId,
                    humanWon = true
                )) {
                    is WalletTransactionResult.Success -> settledDelta = tx.delta
                    is WalletTransactionResult.AlreadyProcessed -> settledDelta = tx.recordedDelta
                    is WalletTransactionResult.Failure -> {
                        walletError = tx.message
                        pendingSettlementId = result.nextState.matchId
                        pendingSettlementWon = true
                    }
                }
            }
        }

        val summary = when {
            outcome.wonMatch -> "Rolled $finalResult • Reached 100 — Winner!"
            outcome.overshootBlocked -> "Rolled $finalResult • Need exact ${100 - outcome.fromSquare}"
            outcome.jumpType == SnakesJumpType.LADDER ->
                "Rolled $finalResult • Climbed ladder ${outcome.landedSquare} -> ${outcome.finalSquare}"
            outcome.jumpType == SnakesJumpType.SNAKE ->
                "Rolled $finalResult • Snake bite ${outcome.landedSquare} -> ${outcome.finalSquare}"
            else ->
                "Rolled $finalResult • Moved to ${outcome.finalSquare}"
        }

        val historyEntry = SnakesHistoryEntry(
            id = System.nanoTime(),
            turnNumber = preState.turnCount,
            playerColor = outcome.playerColor,
            playerName = outcome.playerName,
            diceValue = finalResult,
            summary = summary,
            jumpType = outcome.jumpType
        )

        _animatedTokenFlow.value = null
        _uiState.update {
            it.copy(
                gameState = result.nextState,
                activeRollResult = null,
                activeRollOwnerColor = null,
                isFinalFaceLocked = false,
                animatedToken = null,
                turnHistory = (listOf(historyEntry) + it.turnHistory).take(30),
                lastCompletedMatchId = if (outcome.wonMatch) result.nextState.matchId else it.lastCompletedMatchId,
                lastHumanWon = if (outcome.wonMatch) humanWonMatch else it.lastHumanWon,
                lastSettledCoinDelta = if (outcome.wonMatch) settledDelta else it.lastSettledCoinDelta,
                walletErrorMessage = if (outcome.wonMatch) walletError else it.walletErrorMessage,
                pendingSettlementMatchId = if (outcome.wonMatch) pendingSettlementId else it.pendingSettlementMatchId,
                pendingSettlementHumanWon = if (outcome.wonMatch) pendingSettlementWon else it.pendingSettlementHumanWon
            )
        }
        showBanner(outcome.bannerMessage)
        persistStateAsync(result.nextState)
        return true
    }

    private fun easeInOutSmooth(rawT: Float): Float {
        val t = rawT.coerceIn(0f, 1f)
        return t * t * (3f - 2f * t)
    }

    private suspend fun animateSegment(
        color: PlayerColor,
        start: BoardPoint,
        end: BoardPoint,
        steps: Int,
        arcMultiplier: Float,
        stepDelayMs: Long
    ) {
        for (i in 1..steps) {
            val rawT = i.toFloat() / steps.toFloat()
            val easedT = easeInOutSmooth(rawT)
            val x = start.x + (end.x - start.x) * easedT
            val y = start.y + (end.y - start.y) * easedT
            val arc = sin(rawT * Math.PI).toFloat() * arcMultiplier
            _animatedTokenFlow.value = SnakesAnimatedToken(
                color = color,
                point = BoardPoint(x, y),
                hopElevation = arc
            )
            delay(stepDelayMs)
        }
    }

    private suspend fun animateSnakeSlideSegment(
        color: PlayerColor,
        start: BoardPoint,
        end: BoardPoint,
        snakeIndex: Int,
        steps: Int,
        stepDelayMs: Long
    ) {
        val dx = end.x - start.x
        val dy = end.y - start.y
        val dist = kotlin.math.hypot(dx.toDouble(), dy.toDouble()).toFloat().coerceAtLeast(1f)
        val px = -dy / dist
        val py = dx / dist
        val wave = 0.58f * if (snakeIndex % 2 == 0) 1f else -1f
        val c1 = BoardPoint(start.x + dx * 0.30f + px * wave, start.y + dy * 0.30f + py * wave)
        val c2 = BoardPoint(start.x + dx * 0.70f - px * wave, start.y + dy * 0.70f - py * wave)

        for (i in 1..steps) {
            val rawT = i.toFloat() / steps.toFloat()
            val t = easeInOutSmooth(rawT)
            val u = 1f - t
            val x = u * u * u * start.x + 3f * u * u * t * c1.x + 3f * u * t * t * c2.x + t * t * t * end.x
            val y = u * u * u * start.y + 3f * u * u * t * c1.y + 3f * u * t * t * c2.y + t * t * t * end.y
            val arc = sin(rawT * Math.PI).toFloat() * 0.38f
            _animatedTokenFlow.value = SnakesAnimatedToken(
                color = color,
                point = BoardPoint(x, y),
                hopElevation = arc
            )
            delay(stepDelayMs)
        }
    }

    private fun recoverStablePhase(phase: SnakesTurnPhase): SnakesTurnPhase {
        return when (phase) {
            SnakesTurnPhase.ROLLING_DICE,
            SnakesTurnPhase.AWAITING_MOVE_DECISION,
            SnakesTurnPhase.ANIMATING_MOVE -> SnakesTurnPhase.AWAITING_ROLL
            else -> phase
        }
    }

    private fun showBanner(message: String) {
        bannerJob?.cancel()
        _uiState.update { it.copy(eventBanner = message) }
        scheduleBannerClear()
    }

    private fun scheduleBannerClear() {
        bannerJob?.cancel()
        bannerJob = viewModelScope.launch {
            delay(2200L)
            _uiState.update { it.copy(eventBanner = null) }
        }
    }

    private fun cancelActionAndAiJobs() {
        decisionTimerJob?.cancel()
        decisionTimerJob = null
        pendingDecision = null
        actionJob?.cancel()
        actionJob = null
        aiLoopJob?.cancel()
        aiLoopJob = null
        _animatedTokenFlow.value = null
        isProcessing = false
    }

    private fun cancelJobs() {
        cancelActionAndAiJobs()
        bannerJob?.cancel()
        bannerJob = null
        persistJob?.cancel()
        persistJob = null
    }

    override fun onCleared() {
        super.onCleared()
        cancelJobs()
    }
}
