package com.example.viewmodel

import android.app.Activity
import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ads.UnityAdsManager
import com.example.audio.BackgroundMusicPlayer
import com.example.audio.GameAudioBridge
import com.example.audio.SoundEffectsPlayer
import com.example.data.GameDataStore
import com.example.data.WalletTransactionResult
import com.example.game.AiDifficulty
import com.example.game.AppThemeMode
import com.example.game.BoardPoint
import com.example.game.DiceEvaluation
import com.example.game.GameSettings
import com.example.game.LudoAiEngine
import com.example.game.LudoBoardGeometry
import com.example.game.LudoGameState
import com.example.game.LudoRulesEngine
import com.example.game.PlayerColor
import com.example.game.TurnPhase
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.random.Random

data class AnimatedTokenOverride(
    val color: PlayerColor,
    val tokenId: Int,
    val point: BoardPoint,
    val hopElevation: Float
)

data class CaptureBurstEffect(
    val point: BoardPoint,
    val capturedColor: PlayerColor,
    val key: Long
)

data class BaseDeployEffect(
    val point: BoardPoint,
    val color: PlayerColor,
    val key: Long
)

data class SafeLandingEffect(
    val point: BoardPoint,
    val color: PlayerColor,
    val isHomeStretch: Boolean,
    val key: Long
)

data class HomeFinishEffect(
    val point: BoardPoint,
    val color: PlayerColor,
    val key: Long
)

data class TurnHistoryEntry(
    val id: Long,
    val turnNumber: Int,
    val playerColor: PlayerColor,
    val playerName: String,
    val diceValue: Int,
    val summary: String,
    val isExtraTurn: Boolean = false,
    val isCapture: Boolean = false,
    val isBaseExit: Boolean = false
)

data class SetupConfig(
    val playerCount: Int = 4,
    val difficulty: AiDifficulty = AiDifficulty.MEDIUM,
    val humanColor: PlayerColor = PlayerColor.RED
)

data class MatchUiState(
    val gameState: LudoGameState? = null,
    val animatedToken: AnimatedTokenOverride? = null,
    val captureBurst: CaptureBurstEffect? = null,
    val baseDeployEffect: BaseDeployEffect? = null,
    val safeLandingEffect: SafeLandingEffect? = null,
    val homeFinishEffect: HomeFinishEffect? = null,
    val isDiceRolling: Boolean = false,
    val rollId: Long = 0L,
    val activeRollResult: Int? = null,
    val activeRollOwnerColor: PlayerColor? = null,
    val isFinalFaceLocked: Boolean = false,
    val rollingFacePreview: Int = 6,
    val playerDiceValues: Map<PlayerColor, Int> = emptyMap(),
    val eventBanner: String? = null,
    val turnHistory: List<TurnHistoryEntry> = emptyList(),
    val lastCompletedMatchId: String = "",
    val lastHumanWon: Boolean = false,
    val lastSettledCoinDelta: Int? = null,
    val walletErrorMessage: String? = null,
    val pendingSettlementMatchId: String? = null,
    val pendingSettlementHumanWon: Boolean? = null,
    val pendingBonusMatchId: String? = null
)

class LudoViewModel(application: Application) : AndroidViewModel(application) {

    val dataStore = GameDataStore(application.applicationContext)
    val soundPlayer: SoundEffectsPlayer = GameAudioBridge.soundPlayer(application.applicationContext)
    val musicPlayer: BackgroundMusicPlayer = GameAudioBridge.musicPlayer()

    val settings: StateFlow<GameSettings> = dataStore.settingsFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = GameSettings()
        )

    val savedGame: StateFlow<LudoGameState?> = dataStore.savedGameFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = null
        )

    private val _setupConfig = MutableStateFlow(SetupConfig())
    val setupConfig: StateFlow<SetupConfig> = _setupConfig.asStateFlow()

    private val _matchUiState = MutableStateFlow(MatchUiState())
    val matchUiState: StateFlow<MatchUiState> = _matchUiState.asStateFlow()

    private val _animatedTokenFlow = MutableStateFlow<AnimatedTokenOverride?>(null)
    val animatedTokenFlow: StateFlow<AnimatedTokenOverride?> = _animatedTokenFlow.asStateFlow()

    private var humanActionJob: Job? = null
    private var aiLoopJob: Job? = null
    private var bannerClearJob: Job? = null
    private var persistJob: Job? = null
    private var baseDeployJob: Job? = null
    private var safeLandingJob: Job? = null
    private var homeFinishJob: Job? = null
    private var isProcessingAction = false
    private var rollSequence = 0L

    private fun nextRollId(): Long = ++rollSequence

    internal var diceRoller: () -> Int = { Random.nextInt(1, 7) }

    init {
        viewModelScope.launch {
            settings.collect { currentSettings ->
                soundPlayer.soundEnabled = currentSettings.soundEnabled
                soundPlayer.vibrationEnabled = currentSettings.vibrationEnabled
                musicPlayer.musicEnabled = currentSettings.musicEnabled
            }
        }
        viewModelScope.launch {
            val initialSettings = dataStore.settingsFlow.first()
            _setupConfig.value = SetupConfig(
                playerCount = initialSettings.defaultPlayerCount,
                difficulty = initialSettings.defaultDifficulty,
                humanColor = initialSettings.defaultHumanColor
            )
            val adPersistence = dataStore.adCapPersistenceFlow.first()
            UnityAdsManager.frequencyController.hydrateFromPersistence(
                completedMatchCount = adPersistence.completedMatchCount,
                lastAdTimestampMs = adPersistence.lastInterstitialAtMs
            )
            UnityAdsManager.initialize(
                context = getApplication<Application>().applicationContext,
                isOverAgeLimit = initialSettings.isOverAgeLimit
            )
        }
    }

    fun updateSetupPlayerCount(count: Int) {
        soundPlayer.playButtonClick()
        _setupConfig.update { it.copy(playerCount = count.coerceIn(2, 4)) }
    }

    fun updateSetupDifficulty(difficulty: AiDifficulty) {
        soundPlayer.playButtonClick()
        _setupConfig.update { it.copy(difficulty = difficulty) }
    }

    fun updateDefaultDifficulty(difficulty: AiDifficulty) {
        soundPlayer.playButtonClick()
        _setupConfig.update { it.copy(difficulty = difficulty) }
        viewModelScope.launch {
            val cfg = _setupConfig.value
            dataStore.saveSetupDefaults(cfg.playerCount, difficulty, cfg.humanColor)
        }
    }

    fun updateSetupHumanColor(color: PlayerColor) {
        soundPlayer.playButtonClick()
        _setupConfig.update { it.copy(humanColor = color) }
    }

    fun toggleSound() {
        val next = !settings.value.soundEnabled
        soundPlayer.soundEnabled = next
        if (next) soundPlayer.playButtonClick()
        viewModelScope.launch { dataStore.updateSoundEnabled(next) }
    }

    fun toggleMusic() {
        val next = !settings.value.musicEnabled
        musicPlayer.musicEnabled = next
        soundPlayer.playButtonClick()
        viewModelScope.launch { dataStore.updateMusicEnabled(next) }
    }

    fun toggleVibration() {
        val next = !settings.value.vibrationEnabled
        soundPlayer.vibrationEnabled = next
        soundPlayer.playButtonClick()
        viewModelScope.launch { dataStore.updateVibrationEnabled(next) }
    }

    fun updateThemeMode(mode: AppThemeMode) {
        soundPlayer.playButtonClick()
        viewModelScope.launch { dataStore.updateThemeMode(mode) }
    }

    fun saveAgeGatePrivacyChoice(isOverAgeLimit: Boolean) {
        soundPlayer.playButtonClick()
        UnityAdsManager.initialize(
            context = getApplication<Application>().applicationContext,
            isOverAgeLimit = isOverAgeLimit
        )
        viewModelScope.launch {
            dataStore.updateAgeGate(completed = true, isOverAgeLimit = isOverAgeLimit)
        }
    }

    fun unlockOrSelectBoardTheme(themeId: String, cost: Int, onResult: (Boolean) -> Unit = {}) {
        soundPlayer.playButtonClick()
        viewModelScope.launch {
            val ok = dataStore.unlockAndSelectBoardTheme(themeId, cost)
            onResult(ok)
        }
    }

    fun watchRewardedAd(
        activity: Activity?,
        contextTag: String,
        onStatusMessage: (String) -> Unit
    ) {
        UnityAdsManager.showRewardedAd(
            activity = activity,
            contextTag = contextTag,
            onRewardGranted = { coins ->
                viewModelScope.launch {
                    dataStore.addCoins(coins)
                }
            },
            onStatusMessage = onStatusMessage
        )
    }

    fun watchWinnerBonusAd(
        activity: Activity?,
        matchId: String,
        onStatusMessage: (String) -> Unit = {}
    ) {
        if (matchId.isBlank()) {
            val msg = "Unable to identify completed match for ad bonus."
            _matchUiState.update { it.copy(walletErrorMessage = msg) }
            onStatusMessage(msg)
            return
        }
        if (matchId in settings.value.claimedResultBonusMatchIds) {
            val msg = "Extra +${com.example.ads.AdConstants.REWARDED_COINS_AMOUNT} Coins already claimed for this match."
            onStatusMessage(msg)
            return
        }
        UnityAdsManager.showRewardedActionAd(
            activity = activity,
            contextTag = "winner_bonus_coins",
            successNotice = "Bonus +${com.example.ads.AdConstants.REWARDED_COINS_AMOUNT} Coins earned!",
            incompleteNotice = "Watch the full ad to claim +${com.example.ads.AdConstants.REWARDED_COINS_AMOUNT} extra coins.",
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
            bonusCoins = com.example.ads.AdConstants.REWARDED_COINS_AMOUNT
        )
        when (tx) {
            is WalletTransactionResult.Success -> {
                _matchUiState.update {
                    it.copy(walletErrorMessage = null, pendingBonusMatchId = null)
                }
            }
            is WalletTransactionResult.AlreadyProcessed -> {
                _matchUiState.update {
                    it.copy(walletErrorMessage = null, pendingBonusMatchId = null)
                }
            }
            is WalletTransactionResult.Failure -> {
                _matchUiState.update {
                    it.copy(
                        walletErrorMessage = tx.message,
                        pendingBonusMatchId = matchId
                    )
                }
                onStatusMessage(tx.message)
            }
        }
        return tx
    }

    fun retryPendingWalletTransactions() {
        val current = _matchUiState.value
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
                    com.example.ads.AdConstants.REWARDED_COINS_AMOUNT
                )) {
                    is WalletTransactionResult.Success,
                    is WalletTransactionResult.AlreadyProcessed -> {
                        pendingBonus = null
                    }
                    is WalletTransactionResult.Failure -> {
                        lastError = res.message
                    }
                }
            }

            _matchUiState.update {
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
        _matchUiState.update { it.copy(walletErrorMessage = null) }
    }

    fun skipHumanTurnWithAd(activity: Activity?) {
        val current = _matchUiState.value.gameState ?: return
        if (current.isLocalMultiplayer || current.winner != null || current.isPaused) return
        if (!current.currentPlayer.isHuman || current.skipsRemaining <= 0) return
        if (isProcessingAction || _matchUiState.value.isDiceRolling) return
        if (current.turnPhase != TurnPhase.AWAITING_ROLL && current.turnPhase != TurnPhase.AWAITING_TOKEN_SELECTION) return

        UnityAdsManager.showRewardedActionAd(
            activity = activity,
            contextTag = "skip_turn",
            successNotice = "Turn skipped!",
            incompleteNotice = "Watch the full ad to skip your turn.",
            onCompletedVerified = { applyVerifiedSkipTurn() },
            onStatusMessage = { msg -> showEventBanner(msg) }
        )
    }

    internal fun applyVerifiedSkipTurn(): Boolean {
        val latest = _matchUiState.value.gameState ?: return false
        if (latest.isLocalMultiplayer || latest.winner != null || latest.isPaused) return false
        if (!latest.currentPlayer.isHuman || latest.skipsRemaining <= 0) return false
        if (isProcessingAction || _matchUiState.value.isDiceRolling || humanActionJob?.isActive == true) return false
        if (latest.turnPhase != TurnPhase.AWAITING_ROLL && latest.turnPhase != TurnPhase.AWAITING_TOKEN_SELECTION) {
            return false
        }
        val skippedPlayer = latest.currentPlayer
        val nextState = LudoRulesEngine.skipHumanTurn(latest)
        val entry = TurnHistoryEntry(
            id = nextHistoryId(),
            turnNumber = latest.turnCount,
            playerColor = skippedPlayer.color,
            playerName = skippedPlayer.name,
            diceValue = latest.diceValue,
            summary = "Skipped turn via Rewarded Ad (${nextState.skipsRemaining} left)"
        )
        _animatedTokenFlow.value = null
        _matchUiState.update {
            it.copy(
                gameState = nextState,
                isDiceRolling = false,
                activeRollResult = null,
                activeRollOwnerColor = null,
                isFinalFaceLocked = false,
                animatedToken = null,
                turnHistory = (listOf(entry) + it.turnHistory).take(30)
            )
        }
        showEventBanner("${skippedPlayer.name} skipped! (${nextState.skipsRemaining} left)")
        persistStateAsync(nextState)
        scheduleAiTurnIfNeeded()
        return true
    }

    fun recordMatchCompletedForAds() {
        UnityAdsManager.frequencyController.onMatchCompleted()
        val freq = UnityAdsManager.frequencyController
        viewModelScope.launch {
            dataStore.saveInterstitialStats(freq.totalCompletedMatches, freq.lastShownAtMs)
        }
    }

    fun maybeShowInterstitialAtBreak(activity: Activity?, onProceed: () -> Unit) {
        UnityAdsManager.showInterstitialIfEligible(
            activity = activity,
            onShownConfirmed = {
                val freq = UnityAdsManager.frequencyController
                viewModelScope.launch {
                    dataStore.saveInterstitialStats(freq.totalCompletedMatches, freq.lastShownAtMs)
                }
            },
            onComplete = onProceed
        )
    }

    fun startNewGame(
        playerCount: Int = _setupConfig.value.playerCount,
        humanColor: PlayerColor = _setupConfig.value.humanColor,
        difficulty: AiDifficulty = _setupConfig.value.difficulty
    ) {
        cancelRunningJobs()
        isProcessingAction = false
        val newGame = LudoRulesEngine.createNewGame(playerCount, humanColor, difficulty)
        _setupConfig.value = SetupConfig(playerCount, difficulty, humanColor)
        _matchUiState.value = MatchUiState(
            gameState = newGame,
            rollId = _matchUiState.value.rollId,
            rollingFacePreview = newGame.diceValue,
            activeRollOwnerColor = null,
            playerDiceValues = newGame.players.associate { it.color to 1 },
            eventBanner = "Match Started!"
        )
        scheduleBannerClear()
        viewModelScope.launch {
            runCatching { dataStore.chargeMatchEntryFeeResult(newGame.matchId) }
            runCatching { dataStore.saveSetupDefaults(playerCount, difficulty, humanColor) }
            runCatching { dataStore.saveGameState(newGame) }
        }
        scheduleAiTurnIfNeeded()
    }

    private var lastLocalSpecs: List<Pair<PlayerColor, String>> = listOf(
        PlayerColor.RED to "Player 1",
        PlayerColor.YELLOW to "Player 2"
    )

    fun startLocalMultiplayerGame(playerSpecs: List<Pair<PlayerColor, String>>) {
        cancelRunningJobs()
        isProcessingAction = false
        lastLocalSpecs = playerSpecs
        val newGame = LudoRulesEngine.createLocalMultiplayerGame(playerSpecs)
        _matchUiState.value = MatchUiState(
            gameState = newGame,
            rollId = _matchUiState.value.rollId,
            rollingFacePreview = newGame.diceValue,
            activeRollOwnerColor = null,
            playerDiceValues = newGame.players.associate { it.color to 1 },
            eventBanner = "Pass & Play Started!"
        )
        scheduleBannerClear()
        viewModelScope.launch {
            runCatching { dataStore.chargeMatchEntryFeeResult(newGame.matchId) }
            runCatching { dataStore.saveGameState(newGame) }
        }
    }

    fun replayLastLocalMatch() {
        startLocalMultiplayerGame(lastLocalSpecs)
    }

    fun resumeSavedGame(): Boolean {
        val saved = savedGame.value ?: return false
        cancelRunningJobs()
        isProcessingAction = false
        val normalized = normalizeActiveTurnIfFinished(saved)
        if (normalized.isLocalMultiplayer) {
            lastLocalSpecs = normalized.players.map { it.color to it.name }
        }
        _matchUiState.value = MatchUiState(
            gameState = normalized,
            rollId = _matchUiState.value.rollId,
            rollingFacePreview = normalized.diceValue,
            activeRollOwnerColor = null,
            playerDiceValues = normalized.players.associate { it.color to 1 },
            eventBanner = "Match Resumed!"
        )
        scheduleBannerClear()
        scheduleAiTurnIfNeeded()
        return true
    }

    fun restartCurrentMatch() {
        val current = _matchUiState.value.gameState ?: return
        if (current.isLocalMultiplayer) {
            val specs = current.players.map { it.color to it.name }
            startLocalMultiplayerGame(specs)
        } else {
            val human = current.players.firstOrNull { it.isHuman }?.color ?: PlayerColor.RED
            startNewGame(
                playerCount = current.players.size,
                humanColor = human,
                difficulty = current.difficulty
            )
        }
    }

    fun pauseGame() {
        soundPlayer.playButtonClick()
        cancelActionAndAiJobs()
        _matchUiState.update { ui ->
            val recovered = ui.gameState?.let { gs ->
                val recoveredPhase = when (gs.turnPhase) {
                    TurnPhase.ROLLING_DICE -> TurnPhase.AWAITING_ROLL
                    TurnPhase.ANIMATING_MOVE ->
                        if (gs.validTokenIds.isNotEmpty()) TurnPhase.AWAITING_TOKEN_SELECTION else TurnPhase.AWAITING_ROLL
                    else -> gs.turnPhase
                }
                gs.copy(isPaused = true, turnPhase = recoveredPhase)
            }
            ui.copy(
                gameState = recovered,
                isDiceRolling = false,
                activeRollResult = null,
                activeRollOwnerColor = null,
                isFinalFaceLocked = false,
                animatedToken = null,
                rollingFacePreview = recovered?.diceValue ?: ui.rollingFacePreview
            )
        }
        persistCurrentState()
    }

    fun resumeFromPause() {
        soundPlayer.playButtonClick()
        _matchUiState.update { ui ->
            val recovered = ui.gameState?.let { gs ->
                val recoveredPhase = when (gs.turnPhase) {
                    TurnPhase.ROLLING_DICE -> TurnPhase.AWAITING_ROLL
                    TurnPhase.ANIMATING_MOVE ->
                        if (gs.validTokenIds.isNotEmpty()) TurnPhase.AWAITING_TOKEN_SELECTION else TurnPhase.AWAITING_ROLL
                    else -> gs.turnPhase
                }
                normalizeActiveTurnIfFinished(gs.copy(isPaused = false, turnPhase = recoveredPhase))
            }
            ui.copy(
                gameState = recovered,
                isDiceRolling = false,
                activeRollResult = null,
                activeRollOwnerColor = null,
                isFinalFaceLocked = false,
                animatedToken = null
            )
        }
        scheduleAiTurnIfNeeded()
    }

    fun onAppForegrounded() {
        musicPlayer.onForeground()
    }

    fun onAppBackgrounded() {
        musicPlayer.onBackground()
        val current = _matchUiState.value.gameState
        if (current != null && current.winner == null && !current.isPaused) {
            cancelActionAndAiJobs()
            _matchUiState.update { ui ->
                val recovered = ui.gameState?.let { gs ->
                    val recoveredPhase = when (gs.turnPhase) {
                        TurnPhase.ROLLING_DICE -> TurnPhase.AWAITING_ROLL
                        TurnPhase.ANIMATING_MOVE ->
                            if (gs.validTokenIds.isNotEmpty()) TurnPhase.AWAITING_TOKEN_SELECTION else TurnPhase.AWAITING_ROLL
                        else -> gs.turnPhase
                    }
                    gs.copy(isPaused = true, turnPhase = recoveredPhase)
                }
                ui.copy(
                    gameState = recovered,
                    isDiceRolling = false,
                    activeRollResult = null,
                    activeRollOwnerColor = null,
                    isFinalFaceLocked = false,
                    animatedToken = null,
                    rollingFacePreview = recovered?.diceValue ?: ui.rollingFacePreview
                )
            }
        }
        persistCurrentState()
    }

    fun exitMatchToHome() {
        cancelRunningJobs()
        isProcessingAction = false
        persistCurrentState()
        _matchUiState.update {
            it.copy(
                gameState = null,
                animatedToken = null,
                captureBurst = null,
                baseDeployEffect = null,
                safeLandingEffect = null,
                homeFinishEffect = null,
                isDiceRolling = false,
                activeRollResult = null,
                activeRollOwnerColor = null,
                isFinalFaceLocked = false,
                turnHistory = emptyList()
            )
        }
    }

    fun persistCurrentState() {
        val state = _matchUiState.value.gameState ?: return
        persistStateAsync(state)
    }

    fun onHumanRollDice() {
        val current = _matchUiState.value.gameState ?: return
        if (isProcessingAction || _matchUiState.value.isDiceRolling || current.isPaused || current.winner != null) return
        if (!current.currentPlayer.isHuman || current.turnPhase != TurnPhase.AWAITING_ROLL) return
        if (humanActionJob?.isActive == true) return

        humanActionJob = viewModelScope.launch {
            performDiceRollAndAdvance()
            scheduleAiTurnIfNeeded()
        }
    }

    fun onHumanTokenSelected(tokenId: Int) {
        val current = _matchUiState.value.gameState ?: return
        if (isProcessingAction || current.isPaused || current.winner != null) return
        if (!current.currentPlayer.isHuman || current.turnPhase != TurnPhase.AWAITING_TOKEN_SELECTION) return
        if (tokenId !in current.validTokenIds) return
        if (humanActionJob?.isActive == true) return

        humanActionJob = viewModelScope.launch {
            performTokenMove(tokenId)
            scheduleAiTurnIfNeeded()
        }
    }

    private fun normalizeActiveTurnIfFinished(state: LudoGameState): LudoGameState {
        if (state.winner != null || !state.currentPlayer.hasWon) return state
        val nextIdx = LudoRulesEngine.nextActivePlayerIndex(state.players, state.currentPlayerIndex)
        val nextPlayer = state.players[nextIdx]
        val nextTurnLabel = if (nextPlayer.isHuman && nextPlayer.name == "You") "Your" else "${nextPlayer.name}'s"
        return state.copy(
            currentPlayerIndex = nextIdx,
            turnPhase = TurnPhase.AWAITING_ROLL,
            consecutiveSixes = 0,
            validTokenIds = emptyList(),
            statusMessage = "$nextTurnLabel turn — Roll the dice!"
        )
    }

    private fun scheduleAiTurnIfNeeded() {
        val current = _matchUiState.value.gameState ?: return
        if (current.isPaused || current.winner != null) return
        if (current.currentPlayer.hasWon) {
            val normalized = normalizeActiveTurnIfFinished(current)
            _matchUiState.update { it.copy(gameState = normalized) }
            if (normalized.currentPlayer.isHuman) return
        } else if (current.currentPlayer.isHuman) {
            return
        }
        if (isProcessingAction || aiLoopJob?.isActive == true) return

        aiLoopJob = viewModelScope.launch {
            while (true) {
                val rawState = _matchUiState.value.gameState ?: break
                if (rawState.isPaused || rawState.winner != null) break
                val state = if (rawState.currentPlayer.hasWon) {
                    normalizeActiveTurnIfFinished(rawState).also { next ->
                        _matchUiState.update { it.copy(gameState = next) }
                    }
                } else {
                    rawState
                }
                if (state.currentPlayer.isHuman) break

                when (state.turnPhase) {
                    TurnPhase.AWAITING_ROLL -> {
                        delay(420L)
                        val latest = _matchUiState.value.gameState ?: break
                        if (latest.isPaused || latest.winner != null || latest.currentPlayer.isHuman || latest.currentPlayer.hasWon) break
                        performDiceRollAndAdvance()
                    }
                    TurnPhase.AWAITING_TOKEN_SELECTION -> {
                        delay(360L)
                        val latest = _matchUiState.value.gameState ?: break
                        if (latest.isPaused || latest.winner != null || latest.currentPlayer.isHuman || latest.currentPlayer.hasWon) break
                        val chosenId = LudoAiEngine.chooseToken(latest)
                        performTokenMove(chosenId)
                    }
                    else -> break
                }
            }
        }
    }

    private suspend fun performDiceRollAndAdvance() {
        val baseState = _matchUiState.value.gameState ?: return
        if (baseState.winner != null || baseState.turnPhase != TurnPhase.AWAITING_ROLL || baseState.isPaused) return
        if (baseState.currentPlayer.hasWon) return
        isProcessingAction = true
        var outcomeCommitted = false
        try {
            soundPlayer.playDiceRoll()
            val rolled = diceRoller().coerceIn(1, 6)
            val rollId = nextRollId()
            _matchUiState.update {
                it.copy(
                    isDiceRolling = true,
                    rollId = rollId,
                    activeRollResult = rolled,
                    activeRollOwnerColor = baseState.currentPlayer.color,
                    isFinalFaceLocked = false,
                    gameState = baseState.copy(turnPhase = TurnPhase.ROLLING_DICE)
                )
            }

            // Early/mid spinning shuffle (0..368ms); lock to immutable final result before ease-out settle (368..692ms)
            val shuffleDelays = longArrayOf(45L, 50L, 55L, 62L, 72L, 84L)
            var lastPreview = _matchUiState.value.rollingFacePreview
            for (stepDelay in shuffleDelays) {
                var nextPreview = Random.nextInt(1, 7)
                if (nextPreview == lastPreview) {
                    nextPreview = (nextPreview % 6) + 1
                }
                lastPreview = nextPreview
                _matchUiState.update { ui ->
                    if (ui.rollId == rollId && ui.isDiceRolling && !ui.isFinalFaceLocked) {
                        ui.copy(rollingFacePreview = nextPreview)
                    } else {
                        ui
                    }
                }
                delay(stepDelay)
            }

            // Transition smoothly to the immutable final face while still rotating, and lock it immediately
            val lockedResult = _matchUiState.value.activeRollResult ?: rolled
            _matchUiState.update { ui ->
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

            val finalResult = _matchUiState.value.activeRollResult ?: lockedResult
            val rollingPlayer = baseState.currentPlayer
            val eval = LudoRulesEngine.evaluateDiceRoll(baseState, finalResult)

            when (eval) {
                is DiceEvaluation.ValidMovesAvailable -> {
                    // Atomic commit: preview, locked final face, stopped flag, and gameState.diceValue all match identically
                    _matchUiState.update {
                        it.copy(
                            rollingFacePreview = finalResult,
                            activeRollResult = finalResult,
                            activeRollOwnerColor = rollingPlayer.color,
                            isFinalFaceLocked = true,
                            isDiceRolling = false,
                            playerDiceValues = it.playerDiceValues + (rollingPlayer.color to finalResult),
                            gameState = eval.nextState
                        )
                    }
                    outcomeCommitted = true
                    persistStateAsync(eval.nextState)
                }
                is DiceEvaluation.TurnForfeitedTripleSix -> {
                    showEventBanner(eval.message)
                    val entry = TurnHistoryEntry(
                        id = nextHistoryId(),
                        turnNumber = baseState.turnCount,
                        playerColor = rollingPlayer.color,
                        playerName = rollingPlayer.name,
                        diceValue = finalResult,
                        summary = "3 consecutive 6s — Turn forfeited"
                    )
                    _matchUiState.update {
                        it.copy(
                            rollingFacePreview = finalResult,
                            activeRollResult = null,
                            activeRollOwnerColor = null,
                            isFinalFaceLocked = false,
                            isDiceRolling = false,
                            playerDiceValues = it.playerDiceValues + (rollingPlayer.color to finalResult),
                            gameState = eval.nextState,
                            turnHistory = (listOf(entry) + it.turnHistory).take(30)
                        )
                    }
                    outcomeCommitted = true
                    persistStateAsync(eval.nextState)
                    delay(520L)
                }
                is DiceEvaluation.NoValidMoves -> {
                    showEventBanner(eval.message)
                    val entry = TurnHistoryEntry(
                        id = nextHistoryId(),
                        turnNumber = baseState.turnCount,
                        playerColor = rollingPlayer.color,
                        playerName = rollingPlayer.name,
                        diceValue = finalResult,
                        summary = "Rolled $finalResult — No valid moves"
                    )
                    _matchUiState.update {
                        it.copy(
                            rollingFacePreview = finalResult,
                            activeRollResult = null,
                            activeRollOwnerColor = null,
                            isFinalFaceLocked = false,
                            isDiceRolling = false,
                            playerDiceValues = it.playerDiceValues + (rollingPlayer.color to finalResult),
                            gameState = eval.nextState,
                            turnHistory = (listOf(entry) + it.turnHistory).take(30)
                        )
                    }
                    outcomeCommitted = true
                    persistStateAsync(eval.nextState)
                    delay(460L)
                }
            }
        } finally {
            if (!outcomeCommitted) {
                withContext(NonCancellable) {
                    _matchUiState.update { ui ->
                        val gs = ui.gameState
                        val reverted = if (gs != null && gs.matchId == baseState.matchId && gs.turnPhase == TurnPhase.ROLLING_DICE) {
                            gs.copy(turnPhase = TurnPhase.AWAITING_ROLL)
                        } else {
                            gs
                        }
                        ui.copy(
                            isDiceRolling = false,
                            activeRollResult = null,
                            activeRollOwnerColor = null,
                            isFinalFaceLocked = false,
                            rollingFacePreview = reverted?.diceValue ?: baseState.diceValue,
                            gameState = reverted
                        )
                    }
                }
            }
            isProcessingAction = false
        }
    }

    private suspend fun performTokenMove(tokenId: Int) {
        val stateBeforeMove = _matchUiState.value.gameState ?: return
        if (stateBeforeMove.winner != null || stateBeforeMove.turnPhase != TurnPhase.AWAITING_TOKEN_SELECTION) return
        if (tokenId !in stateBeforeMove.validTokenIds) return
        val activePlayerIndex = stateBeforeMove.currentPlayerIndex
        val activePlayer = stateBeforeMove.currentPlayer
        val token = activePlayer.tokens.firstOrNull { it.id == tokenId } ?: return
        if (token.isFinished) return

        isProcessingAction = true
        var moveCommitted = false
        try {
            val fromProgress = token.progress
            val targetProgress = if (fromProgress < 0) 0 else fromProgress + stateBeforeMove.diceValue

            _matchUiState.update {
                it.copy(gameState = stateBeforeMove.copy(turnPhase = TurnPhase.ANIMATING_MOVE))
            }

            if (fromProgress < 0) {
                val startPt = LudoBoardGeometry.getBoardPoint(activePlayer.color, tokenId, -1)
                val destPt = LudoBoardGeometry.getBoardPoint(activePlayer.color, tokenId, 0)
                animateHopSegment(
                    color = activePlayer.color,
                    tokenId = tokenId,
                    start = startPt,
                    end = destPt,
                    steps = 8,
                    arcMultiplier = 1.25f,
                    stepDelayMs = 18L
                )
                soundPlayer.playBaseDeploy()
                triggerBaseDeployEffect(destPt, activePlayer.color)
            } else {
                for (stepProgress in fromProgress until targetProgress) {
                    val pStart = LudoBoardGeometry.getBoardPoint(activePlayer.color, tokenId, stepProgress)
                    val pEnd = LudoBoardGeometry.getBoardPoint(activePlayer.color, tokenId, stepProgress + 1)
                    animateHopSegment(
                        color = activePlayer.color,
                        tokenId = tokenId,
                        start = pStart,
                        end = pEnd,
                        steps = 6,
                        arcMultiplier = 1.0f,
                        stepDelayMs = 15L
                    )
                    soundPlayer.playTokenStep()
                }
            }

            val result = LudoRulesEngine.executeMove(stateBeforeMove, tokenId)
            val outcome = result.outcome
            val activePlayerFinishedAll = result.nextState.players[activePlayerIndex].hasWon

            var settledDelta: Int? = null
            var humanWonMatch = false
            var walletError: String? = null
            var pendingSettlementId: String? = null
            var pendingSettlementWon: Boolean? = null

            val destPoint = LudoBoardGeometry.getBoardPoint(activePlayer.color, tokenId, outcome.toProgress)
            if (outcome.capturedTokens.isNotEmpty()) {
                soundPlayer.playCapture()
                _matchUiState.update {
                    it.copy(
                        captureBurst = CaptureBurstEffect(
                            point = destPoint,
                            capturedColor = outcome.capturedTokens.first().color,
                            key = System.currentTimeMillis()
                        )
                    )
                }
                showEventBanner(outcome.bannerMessage)
            } else if (outcome.wonMatch) {
                soundPlayer.playVictory()
                triggerHomeFinishEffect(destPoint, activePlayer.color)
                showEventBanner(outcome.bannerMessage)
                recordMatchCompletedForAds()
                if (!result.nextState.isLocalMultiplayer) {
                    humanWonMatch = result.nextState.players.any {
                        it.isHuman && it.color == result.nextState.winner
                    }
                    // Entry fee (-100 if balance > 0, else 0) was deducted silently at match start;
                    // win awards +200 if entry fee was paid, or +100 if entry fee was 0.
                    if (humanWonMatch) {
                        when (val tx = dataStore.settleMatchWinOutcomeResult(
                            matchId = result.nextState.matchId,
                            humanWon = true
                        )) {
                            is WalletTransactionResult.Success -> {
                                settledDelta = tx.delta
                            }
                            is WalletTransactionResult.AlreadyProcessed -> {
                                settledDelta = tx.recordedDelta
                            }
                            is WalletTransactionResult.Failure -> {
                                walletError = tx.message
                                pendingSettlementId = result.nextState.matchId
                                pendingSettlementWon = true
                            }
                        }
                    }
                }
            } else if (activePlayerFinishedAll) {
                // In 3/4-player Computer mode, Bot finished all 4 tokens: celebrate finish but match continues
                soundPlayer.playHomeReached()
                triggerHomeFinishEffect(destPoint, activePlayer.color)
                showEventBanner(outcome.bannerMessage)
            } else if (outcome.reachedHome) {
                soundPlayer.playHomeReached()
                if (outcome.grantsExtraTurn) {
                    soundPlayer.playExtraTurn()
                }
                triggerHomeFinishEffect(destPoint, activePlayer.color)
                showEventBanner(outcome.bannerMessage)
            } else {
                val landedInHomeStretch = outcome.toProgress in 51..55
                val landedOnStarSafe = outcome.toProgress in 0..50 &&
                    LudoBoardGeometry.getTrackIndex(activePlayer.color, outcome.toProgress) in
                    LudoBoardGeometry.STAR_SAFE_INDICES
                if (fromProgress >= 0 && (landedInHomeStretch || landedOnStarSafe)) {
                    triggerSafeLandingEffect(
                        point = destPoint,
                        color = activePlayer.color,
                        isHomeStretch = landedInHomeStretch
                    )
                }
                if (outcome.grantsExtraTurn) {
                    if (fromProgress >= 0) {
                        soundPlayer.playExtraTurn()
                    }
                    showEventBanner(outcome.bannerMessage)
                } else if (landedOnStarSafe) {
                    showEventBanner("${activePlayer.color.displayName} Safe Star!")
                } else if (landedInHomeStretch && fromProgress <= 50) {
                    showEventBanner("${activePlayer.color.displayName} Home Stretch!")
                }
            }

            val historySummary = buildMoveHistorySummary(
                diceValue = stateBeforeMove.diceValue,
                fromProgress = fromProgress,
                capturedCount = outcome.capturedTokens.size,
                capturedColor = outcome.capturedTokens.firstOrNull()?.color,
                reachedHome = outcome.reachedHome,
                wonMatch = outcome.wonMatch,
                finishedAllWithoutEnding = !outcome.wonMatch && activePlayerFinishedAll,
                grantsExtraTurn = outcome.grantsExtraTurn
            )
            val historyEntry = TurnHistoryEntry(
                id = nextHistoryId(),
                turnNumber = stateBeforeMove.turnCount,
                playerColor = activePlayer.color,
                playerName = activePlayer.name,
                diceValue = stateBeforeMove.diceValue,
                summary = historySummary,
                isExtraTurn = outcome.grantsExtraTurn,
                isCapture = outcome.capturedTokens.isNotEmpty(),
                isBaseExit = fromProgress < 0
            )

            _animatedTokenFlow.value = null
            _matchUiState.update {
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
            moveCommitted = true
            persistStateAsync(result.nextState)

            if (outcome.capturedTokens.isNotEmpty()) {
                delay(400L)
                _matchUiState.update { it.copy(captureBurst = null) }
            }
        } finally {
            _animatedTokenFlow.value = null
            if (!moveCommitted) {
                withContext(NonCancellable) {
                    _matchUiState.update { ui ->
                        val gs = ui.gameState
                        val reverted = if (gs != null && gs.matchId == stateBeforeMove.matchId && gs.turnPhase == TurnPhase.ANIMATING_MOVE) {
                            gs.copy(turnPhase = TurnPhase.AWAITING_TOKEN_SELECTION)
                        } else {
                            gs
                        }
                        ui.copy(animatedToken = null, gameState = reverted)
                    }
                }
            }
            isProcessingAction = false
        }
    }

    private fun persistStateAsync(state: LudoGameState) {
        persistJob?.cancel()
        persistJob = viewModelScope.launch {
            runCatching { dataStore.saveGameState(state) }
        }
    }

    private fun triggerBaseDeployEffect(point: BoardPoint, color: PlayerColor) {
        val effectKey = System.nanoTime()
        baseDeployJob?.cancel()
        _matchUiState.update {
            it.copy(baseDeployEffect = BaseDeployEffect(point = point, color = color, key = effectKey))
        }
        baseDeployJob = viewModelScope.launch {
            delay(540L)
            _matchUiState.update {
                if (it.baseDeployEffect?.key == effectKey) it.copy(baseDeployEffect = null) else it
            }
        }
    }

    private fun triggerSafeLandingEffect(point: BoardPoint, color: PlayerColor, isHomeStretch: Boolean) {
        val effectKey = System.nanoTime()
        safeLandingJob?.cancel()
        _matchUiState.update {
            it.copy(
                safeLandingEffect = SafeLandingEffect(
                    point = point,
                    color = color,
                    isHomeStretch = isHomeStretch,
                    key = effectKey
                )
            )
        }
        safeLandingJob = viewModelScope.launch {
            delay(540L)
            _matchUiState.update {
                if (it.safeLandingEffect?.key == effectKey) it.copy(safeLandingEffect = null) else it
            }
        }
    }

    private fun triggerHomeFinishEffect(point: BoardPoint, color: PlayerColor) {
        val effectKey = System.nanoTime()
        homeFinishJob?.cancel()
        _matchUiState.update {
            it.copy(homeFinishEffect = HomeFinishEffect(point = point, color = color, key = effectKey))
        }
        homeFinishJob = viewModelScope.launch {
            delay(680L)
            _matchUiState.update {
                if (it.homeFinishEffect?.key == effectKey) it.copy(homeFinishEffect = null) else it
            }
        }
    }

    private fun nextHistoryId(): Long = System.nanoTime()

    private fun buildMoveHistorySummary(
        diceValue: Int,
        fromProgress: Int,
        capturedCount: Int,
        capturedColor: PlayerColor?,
        reachedHome: Boolean,
        wonMatch: Boolean,
        finishedAllWithoutEnding: Boolean,
        grantsExtraTurn: Boolean
    ): String = when {
        wonMatch -> "Rolled $diceValue • Final token home — Won!"
        finishedAllWithoutEnding -> "Rolled $diceValue • All 4 tokens home — Finished!"
        capturedCount > 0 && capturedColor != null ->
            "Rolled $diceValue • Captured ${capturedColor.displayName} • Bonus turn!"
        fromProgress < 0 -> "Rolled 6 • Left base • Bonus turn!"
        reachedHome && grantsExtraTurn -> "Rolled $diceValue • Reached home • Bonus turn!"
        reachedHome -> "Rolled $diceValue • Reached home!"
        grantsExtraTurn -> "Rolled $diceValue • Moved $diceValue steps • Extra turn!"
        else -> "Rolled $diceValue • Moved $diceValue steps"
    }

    private suspend fun animateHopSegment(
        color: PlayerColor,
        tokenId: Int,
        start: BoardPoint,
        end: BoardPoint,
        steps: Int,
        arcMultiplier: Float = 1.0f,
        stepDelayMs: Long = 20L
    ) {
        for (i in 1..steps) {
            val t = i.toFloat() / steps.toFloat()
            val x = start.x + (end.x - start.x) * t
            val y = start.y + (end.y - start.y) * t
            val arc = kotlin.math.sin(t * Math.PI).toFloat() * arcMultiplier
            _animatedTokenFlow.value = AnimatedTokenOverride(
                color = color,
                tokenId = tokenId,
                point = BoardPoint(x, y),
                hopElevation = arc
            )
            delay(stepDelayMs)
        }
    }

    private fun showEventBanner(message: String) {
        bannerClearJob?.cancel()
        _matchUiState.update { it.copy(eventBanner = message) }
        scheduleBannerClear()
    }

    private fun scheduleBannerClear() {
        bannerClearJob?.cancel()
        bannerClearJob = viewModelScope.launch {
            delay(2100L)
            _matchUiState.update { it.copy(eventBanner = null) }
        }
    }

    private fun cancelActionAndAiJobs() {
        humanActionJob?.cancel()
        humanActionJob = null
        aiLoopJob?.cancel()
        aiLoopJob = null
        _animatedTokenFlow.value = null
        isProcessingAction = false
    }

    private fun cancelRunningJobs() {
        cancelActionAndAiJobs()
        bannerClearJob?.cancel()
        bannerClearJob = null
        baseDeployJob?.cancel()
        baseDeployJob = null
        safeLandingJob?.cancel()
        safeLandingJob = null
        homeFinishJob?.cancel()
        homeFinishJob = null
        persistJob?.cancel()
        persistJob = null
    }

    override fun onCleared() {
        super.onCleared()
        cancelRunningJobs()
    }
}
