package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.SoundEffectsPlayer
import com.example.data.GameDataStore
import com.example.game.AiDifficulty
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
    val hopElevation: Float // 0f..1f arc height during a step hop
)

data class CaptureBurstEffect(
    val point: BoardPoint,
    val capturedColor: PlayerColor,
    val key: Long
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
    val isDiceRolling: Boolean = false,
    val rollingFacePreview: Int = 6,
    val eventBanner: String? = null
)

class LudoViewModel(application: Application) : AndroidViewModel(application) {

    private val dataStore = GameDataStore(application.applicationContext)
    val soundPlayer = SoundEffectsPlayer(application.applicationContext)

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
            }
        }
        viewModelScope.launch {
            val initialSettings = dataStore.settingsFlow.first()
            _setupConfig.value = SetupConfig(
                playerCount = initialSettings.defaultPlayerCount,
                difficulty = initialSettings.defaultDifficulty,
                humanColor = initialSettings.defaultHumanColor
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

    fun toggleVibration() {
        val next = !settings.value.vibrationEnabled
        soundPlayer.vibrationEnabled = next
        soundPlayer.playButtonClick()
        viewModelScope.launch { dataStore.updateVibrationEnabled(next) }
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

    fun resumeSavedGame(): Boolean {
        val saved = savedGame.value ?: return false
        cancelRunningJobs()
        isProcessingAction = false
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
        val human = current.players.firstOrNull { it.isHuman }?.color ?: PlayerColor.RED
        startNewGame(
            playerCount = current.players.size,
            humanColor = human,
            difficulty = current.difficulty
        )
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

    fun onAppBackgrounded() {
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
        _matchUiState.update { it.copy(gameState = null, animatedToken = null, isDiceRolling = false) }
    }

    fun persistCurrentState() {
        val state = _matchUiState.value.gameState ?: return
        viewModelScope.launch {
            dataStore.saveGameState(state)
        }
    }

    fun onHumanRollDice() {
        val current = _matchUiState.value.gameState ?: return
        if (isProcessingAction || current.isPaused || current.winner != null) return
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

            // Rapid 3D dice face tumble animation
            repeat(7) {
                _matchUiState.update { it.copy(rollingFacePreview = Random.nextInt(1, 7)) }
                delay(55L)
            }

            val rolled = Random.nextInt(1, 7)
            _matchUiState.update { it.copy(rollingFacePreview = rolled, isDiceRolling = false) }

            val baseState = _matchUiState.value.gameState ?: return
            when (val eval = LudoRulesEngine.evaluateDiceRoll(baseState, rolled)) {
                is DiceEvaluation.ValidMovesAvailable -> {
                    _matchUiState.update { it.copy(gameState = eval.nextState) }
                    dataStore.saveGameState(eval.nextState)
                }
                is DiceEvaluation.TurnForfeitedTripleSix -> {
                    showEventBanner(eval.message)
                    _matchUiState.update { it.copy(gameState = eval.nextState) }
                    dataStore.saveGameState(eval.nextState)
                    delay(650L)
                }
                is DiceEvaluation.NoValidMoves -> {
                    showEventBanner(eval.message)
                    _matchUiState.update { it.copy(gameState = eval.nextState) }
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

            // Animate step-by-step hop across cells
            if (fromProgress < 0) {
                val startPt = LudoBoardGeometry.getBoardPoint(activePlayer.color, tokenId, -1)
                val destPt = LudoBoardGeometry.getBoardPoint(activePlayer.color, tokenId, 0)
                animateHopSegment(activePlayer.color, tokenId, startPt, destPt, steps = 6)
                soundPlayer.playTokenStep()
            } else {
                for (stepProgress in fromProgress until targetProgress) {
                    val pStart = LudoBoardGeometry.getBoardPoint(activePlayer.color, tokenId, stepProgress)
                    val pEnd = LudoBoardGeometry.getBoardPoint(activePlayer.color, tokenId, stepProgress + 1)
                    animateHopSegment(activePlayer.color, tokenId, pStart, pEnd, steps = 4)
                    soundPlayer.playTokenStep()
                }
            }

            // Clear animation override and apply authoritative rules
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
            } else if (outcome.reachedHome) {
                soundPlayer.playHomeReached()
                showEventBanner(outcome.bannerMessage)
            } else if (outcome.grantsExtraTurn) {
                showEventBanner(outcome.bannerMessage)
            }

            _matchUiState.update {
                it.copy(
                    gameState = result.nextState,
                    animatedToken = null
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

    private suspend fun animateHopSegment(
        color: PlayerColor,
        tokenId: Int,
        start: BoardPoint,
        end: BoardPoint,
        steps: Int
    ) {
        for (i in 1..steps) {
            val t = i.toFloat() / steps.toFloat()
            val x = start.x + (end.x - start.x) * t
            val y = start.y + (end.y - start.y) * t
            val arc = kotlin.math.sin(t * Math.PI).toFloat()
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
            delay(22L)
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
