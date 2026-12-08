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
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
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
    val isDiceRolling: Boolean = false,
    val rollingFacePreview: Int = 6,
    val eventBanner: String? = null,
    val turnHistory: List<TurnHistoryEntry> = emptyList()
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

    private var humanActionJob: Job? = null
    private var aiLoopJob: Job? = null
    private var bannerClearJob: Job? = null
    private var isProcessingAction = false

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
            rollingFacePreview = newGame.diceValue,
            eventBanner = "Match Started!"
        )
        scheduleBannerClear()
        viewModelScope.launch {
            dataStore.saveSetupDefaults(playerCount, difficulty, humanColor)
            dataStore.saveGameState(newGame)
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
            rollingFacePreview = newGame.diceValue,
            eventBanner = "Pass & Play Started!"
        )
        scheduleBannerClear()
        viewModelScope.launch {
            dataStore.saveGameState(newGame)
        }
    }

    fun replayLastLocalMatch() {
        startLocalMultiplayerGame(lastLocalSpecs)
    }

    fun resumeSavedGame(): Boolean {
        val saved = savedGame.value ?: return false
        cancelRunningJobs()
        isProcessingAction = false
        if (saved.isLocalMultiplayer) {
            lastLocalSpecs = saved.players.map { it.color to it.name }
        }
        _matchUiState.value = MatchUiState(
            gameState = saved,
            rollingFacePreview = saved.diceValue,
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
        aiLoopJob?.cancel()
        aiLoopJob = null
        _matchUiState.update { ui ->
            ui.copy(gameState = ui.gameState?.copy(isPaused = true))
        }
        persistCurrentState()
    }

    fun resumeFromPause() {
        soundPlayer.playButtonClick()
        _matchUiState.update { ui ->
            ui.copy(gameState = ui.gameState?.copy(isPaused = false))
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
            aiLoopJob?.cancel()
            aiLoopJob = null
            _matchUiState.update { ui ->
                ui.copy(gameState = ui.gameState?.copy(isPaused = true))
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
                isDiceRolling = false,
                turnHistory = emptyList()
            )
        }
    }

    fun persistCurrentState() {
        val state = _matchUiState.value.gameState ?: return
        viewModelScope.launch {
            dataStore.saveGameState(state)
        }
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

    private fun scheduleAiTurnIfNeeded() {
        val current = _matchUiState.value.gameState ?: return
        if (current.isPaused || current.winner != null || current.currentPlayer.isHuman) return
        if (isProcessingAction || aiLoopJob?.isActive == true) return

        aiLoopJob = viewModelScope.launch {
            while (true) {
                val state = _matchUiState.value.gameState ?: break
                if (state.isPaused || state.winner != null || state.currentPlayer.isHuman) break

                when (state.turnPhase) {
                    TurnPhase.AWAITING_ROLL -> {
                        delay(420L)
                        val latest = _matchUiState.value.gameState ?: break
                        if (latest.isPaused || latest.winner != null || latest.currentPlayer.isHuman) break
                        performDiceRollAndAdvance()
                    }
                    TurnPhase.AWAITING_TOKEN_SELECTION -> {
                        delay(360L)
                        val latest = _matchUiState.value.gameState ?: break
                        if (latest.isPaused || latest.winner != null || latest.currentPlayer.isHuman) break
                        val chosenId = LudoAiEngine.chooseToken(latest)
                        performTokenMove(chosenId)
                    }
                    else -> break
                }
            }
        }
    }

    private suspend fun performDiceRollAndAdvance() {
        val initialState = _matchUiState.value.gameState ?: return
        if (initialState.turnPhase != TurnPhase.AWAITING_ROLL) return
        isProcessingAction = true
        try {
            soundPlayer.playDiceRoll()
            _matchUiState.update {
                it.copy(
                    isDiceRolling = true,
                    gameState = it.gameState?.copy(turnPhase = TurnPhase.ROLLING_DICE)
                )
            }

            val rolled = Random.nextInt(1, 7)
            val shuffleDelays = longArrayOf(36L, 42L, 48L, 56L, 66L, 78L, 92L)
            var lastPreview = _matchUiState.value.rollingFacePreview
            for (stepDelay in shuffleDelays) {
                var nextPreview = Random.nextInt(1, 7)
                if (nextPreview == lastPreview) {
                    nextPreview = (nextPreview % 6) + 1
                }
                lastPreview = nextPreview
                _matchUiState.update { it.copy(rollingFacePreview = nextPreview) }
                delay(stepDelay)
            }

            _matchUiState.update { it.copy(rollingFacePreview = rolled, isDiceRolling = false) }

            val baseState = _matchUiState.value.gameState ?: return
            val rollingPlayer = baseState.currentPlayer
            when (val eval = LudoRulesEngine.evaluateDiceRoll(baseState, rolled)) {
                is DiceEvaluation.ValidMovesAvailable -> {
                    _matchUiState.update { it.copy(gameState = eval.nextState) }
                    dataStore.saveGameState(eval.nextState)
                }
                is DiceEvaluation.TurnForfeitedTripleSix -> {
                    showEventBanner(eval.message)
                    val entry = TurnHistoryEntry(
                        id = nextHistoryId(),
                        turnNumber = baseState.turnCount,
                        playerColor = rollingPlayer.color,
                        playerName = rollingPlayer.name,
                        diceValue = rolled,
                        summary = "3 consecutive 6s — Turn forfeited"
                    )
                    _matchUiState.update {
                        it.copy(
                            gameState = eval.nextState,
                            turnHistory = (listOf(entry) + it.turnHistory).take(30)
                        )
                    }
                    dataStore.saveGameState(eval.nextState)
                    delay(650L)
                }
                is DiceEvaluation.NoValidMoves -> {
                    showEventBanner(eval.message)
                    val entry = TurnHistoryEntry(
                        id = nextHistoryId(),
                        turnNumber = baseState.turnCount,
                        playerColor = rollingPlayer.color,
                        playerName = rollingPlayer.name,
                        diceValue = rolled,
                        summary = "Rolled $rolled — No valid moves"
                    )
                    _matchUiState.update {
                        it.copy(
                            gameState = eval.nextState,
                            turnHistory = (listOf(entry) + it.turnHistory).take(30)
                        )
                    }
                    dataStore.saveGameState(eval.nextState)
                    delay(550L)
                }
            }
        } finally {
            isProcessingAction = false
        }
    }

    private suspend fun performTokenMove(tokenId: Int) {
        val stateBeforeMove = _matchUiState.value.gameState ?: return
        if (tokenId !in stateBeforeMove.validTokenIds) return
        isProcessingAction = true
        try {
            val activePlayer = stateBeforeMove.currentPlayer
            val token = activePlayer.tokens.first { it.id == tokenId }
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
                    steps = 7,
                    arcMultiplier = 1.25f,
                    stepDelayMs = 20L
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
                        steps = 4,
                        arcMultiplier = 1.0f,
                        stepDelayMs = 19L
                    )
                    soundPlayer.playTokenStep()
                }
            }

            val result = LudoRulesEngine.executeMove(stateBeforeMove, tokenId)
            val outcome = result.outcome

            if (outcome.capturedTokens.isNotEmpty()) {
                soundPlayer.playCapture()
                val burstPt = LudoBoardGeometry.getBoardPoint(
                    activePlayer.color,
                    tokenId,
                    outcome.toProgress
                )
                _matchUiState.update {
                    it.copy(
                        captureBurst = CaptureBurstEffect(
                            point = burstPt,
                            capturedColor = outcome.capturedTokens.first().color,
                            key = System.currentTimeMillis()
                        )
                    )
                }
                showEventBanner(outcome.bannerMessage)
            } else if (outcome.wonMatch) {
                soundPlayer.playVictory()
                showEventBanner(outcome.bannerMessage)
                recordMatchCompletedForAds()
            } else if (outcome.reachedHome) {
                soundPlayer.playHomeReached()
                showEventBanner(outcome.bannerMessage)
            } else if (outcome.grantsExtraTurn) {
                if (fromProgress >= 0) {
                    soundPlayer.playExtraTurn()
                }
                showEventBanner(outcome.bannerMessage)
            }

            val historySummary = buildMoveHistorySummary(
                diceValue = stateBeforeMove.diceValue,
                fromProgress = fromProgress,
                capturedCount = outcome.capturedTokens.size,
                capturedColor = outcome.capturedTokens.firstOrNull()?.color,
                reachedHome = outcome.reachedHome,
                wonMatch = outcome.wonMatch,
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

            _matchUiState.update {
                it.copy(
                    gameState = result.nextState,
                    animatedToken = null,
                    turnHistory = (listOf(historyEntry) + it.turnHistory).take(30)
                )
            }
            dataStore.saveGameState(result.nextState)

            if (outcome.capturedTokens.isNotEmpty()) {
                delay(380L)
                _matchUiState.update { it.copy(captureBurst = null) }
            }
        } finally {
            isProcessingAction = false
        }
    }

    private fun triggerBaseDeployEffect(point: BoardPoint, color: PlayerColor) {
        val effectKey = System.nanoTime()
        _matchUiState.update {
            it.copy(baseDeployEffect = BaseDeployEffect(point = point, color = color, key = effectKey))
        }
        viewModelScope.launch {
            delay(540L)
            _matchUiState.update {
                if (it.baseDeployEffect?.key == effectKey) it.copy(baseDeployEffect = null) else it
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
        grantsExtraTurn: Boolean
    ): String = when {
        wonMatch -> "Rolled $diceValue • Final token home — Won!"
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
            _matchUiState.update {
                it.copy(
                    animatedToken = AnimatedTokenOverride(
                        color = color,
                        tokenId = tokenId,
                        point = BoardPoint(x, y),
                        hopElevation = arc
                    )
                )
            }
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

    private fun cancelRunningJobs() {
        humanActionJob?.cancel()
        humanActionJob = null
        aiLoopJob?.cancel()
        aiLoopJob = null
        bannerClearJob?.cancel()
        bannerClearJob = null
    }

    override fun onCleared() {
        super.onCleared()
        cancelRunningJobs()
    }
}
