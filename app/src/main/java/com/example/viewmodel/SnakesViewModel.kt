package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ads.UnityAdsManager
import com.example.audio.GameAudioBridge
import com.example.data.GameDataStore
import com.example.game.BoardPoint
import com.example.game.PlayerColor
import com.example.game.SnakesAndLaddersEngine
import com.example.game.SnakesGameState
import com.example.game.SnakesJumpType
import com.example.game.SnakesTurnPhase
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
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
    val rollingFacePreview: Int = 6,
    val eventBanner: String? = null,
    val turnHistory: List<SnakesHistoryEntry> = emptyList()
)

class SnakesViewModel(application: Application) : AndroidViewModel(application) {

    private val dataStore = GameDataStore(application.applicationContext)
    private val soundPlayer = GameAudioBridge.soundPlayer(application.applicationContext)

    val savedSnakesGame: StateFlow<SnakesGameState?> = dataStore.savedSnakesGameFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = null
        )

    private val _uiState = MutableStateFlow(SnakesUiState())
    val uiState: StateFlow<SnakesUiState> = _uiState.asStateFlow()

    private var actionJob: Job? = null
    private var bannerJob: Job? = null
    private var isProcessing = false

    private var lastPlayerSpecs: List<Pair<PlayerColor, String>> = listOf(
        PlayerColor.RED to "Player 1",
        PlayerColor.GREEN to "Player 2"
    )

    fun startNewMatch(playerSpecs: List<Pair<PlayerColor, String>>) {
        cancelJobs()
        isProcessing = false
        lastPlayerSpecs = playerSpecs
        val newGame = SnakesAndLaddersEngine.createNewGame(playerSpecs)
        _uiState.value = SnakesUiState(
            gameState = newGame,
            rollingFacePreview = newGame.diceValue,
            eventBanner = "Snakes & Ladders Started!"
        )
        scheduleBannerClear()
        viewModelScope.launch {
            dataStore.saveSnakesGameState(newGame)
        }
    }

    fun replayLastMatch() {
        startNewMatch(lastPlayerSpecs)
    }

    fun resumeSavedMatch(): Boolean {
        val saved = savedSnakesGame.value ?: return false
        cancelJobs()
        isProcessing = false
        lastPlayerSpecs = saved.players.map { it.color to it.name }
        _uiState.value = SnakesUiState(
            gameState = saved,
            rollingFacePreview = saved.diceValue,
            eventBanner = "Match Resumed!"
        )
        scheduleBannerClear()
        return true
    }

    fun restartCurrentMatch() {
        val current = _uiState.value.gameState ?: return
        startNewMatch(current.players.map { it.color to it.name })
    }

    fun pauseGame() {
        soundPlayer.playButtonClick()
        _uiState.update { it.copy(gameState = it.gameState?.copy(isPaused = true)) }
        persistCurrentState()
    }

    fun resumeFromPause() {
        soundPlayer.playButtonClick()
        _uiState.update { it.copy(gameState = it.gameState?.copy(isPaused = false)) }
    }

    fun onAppBackgrounded() {
        val current = _uiState.value.gameState ?: return
        if (current.winner == null && !current.isPaused) {
            _uiState.update { it.copy(gameState = it.gameState?.copy(isPaused = true)) }
        }
        persistCurrentState()
    }

    fun exitToHome() {
        cancelJobs()
        isProcessing = false
        persistCurrentState()
        _uiState.update {
            it.copy(
                gameState = null,
                animatedToken = null,
                isDiceRolling = false,
                turnHistory = emptyList()
            )
        }
    }

    fun persistCurrentState() {
        val state = _uiState.value.gameState ?: return
        viewModelScope.launch {
            dataStore.saveSnakesGameState(state)
        }
    }

    fun onRollDice() {
        val current = _uiState.value.gameState ?: return
        if (isProcessing || _uiState.value.isDiceRolling || current.isPaused || current.winner != null) return
        if (current.turnPhase != SnakesTurnPhase.AWAITING_ROLL) return
        if (actionJob?.isActive == true) return

        actionJob = viewModelScope.launch {
            isProcessing = true
            try {
                soundPlayer.playDiceRoll()
                _uiState.update {
                    it.copy(
                        isDiceRolling = true,
                        gameState = it.gameState?.copy(turnPhase = SnakesTurnPhase.ROLLING_DICE)
                    )
                }

                val preState = _uiState.value.gameState ?: return@launch
                val rolled = SnakesAndLaddersEngine.rollDice()
                val shuffleDelays = longArrayOf(36L, 44L, 52L, 62L, 74L, 88L)
                var lastPreview = _uiState.value.rollingFacePreview
                for (stepDelay in shuffleDelays) {
                    var next = Random.nextInt(1, 7)
                    if (next == lastPreview) next = (next % 6) + 1
                    lastPreview = next
                    _uiState.update { it.copy(rollingFacePreview = next) }
                    delay(stepDelay)
                }

                val result = SnakesAndLaddersEngine.executeRoll(preState, rolled)
                val outcome = result.outcome

                // Commit exact rolled diceValue atomically when stopping dice animation
                _uiState.update {
                    it.copy(
                        rollingFacePreview = rolled,
                        isDiceRolling = false,
                        gameState = preState.copy(
                            diceValue = rolled,
                            turnPhase = if (outcome.overshootBlocked) SnakesTurnPhase.ROLLING_DICE else SnakesTurnPhase.ANIMATING_MOVE
                        )
                    )
                }

                if (!outcome.overshootBlocked) {
                    // Step-by-step walk along numbered squares
                    val walkStart = outcome.fromSquare
                    for (sq in walkStart until outcome.landedSquare) {
                        val pStart = SnakesAndLaddersEngine.squareToBoardPoint(sq)
                        val pEnd = SnakesAndLaddersEngine.squareToBoardPoint(sq + 1)
                        animateSegment(
                            color = outcome.playerColor,
                            start = pStart,
                            end = pEnd,
                            steps = 4,
                            arcMultiplier = 0.85f,
                            stepDelayMs = 20L
                        )
                        soundPlayer.playTokenStep()
                    }

                    // Climb ladder or slide down snake smoothly
                    if (outcome.jumpType != SnakesJumpType.NONE) {
                        delay(120L)
                        if (outcome.jumpType == SnakesJumpType.LADDER) {
                            soundPlayer.playLadderClimb()
                        } else {
                            soundPlayer.playSnakeSlide()
                        }
                        val jumpStart = SnakesAndLaddersEngine.squareToBoardPoint(outcome.landedSquare)
                        val jumpEnd = SnakesAndLaddersEngine.squareToBoardPoint(outcome.finalSquare)
                        animateSegment(
                            color = outcome.playerColor,
                            start = jumpStart,
                            end = jumpEnd,
                            steps = 14,
                            arcMultiplier = if (outcome.jumpType == SnakesJumpType.LADDER) 1.15f else 0.5f,
                            stepDelayMs = 22L
                        )
                    }
                } else {
                    soundPlayer.playButtonClick()
                }

                if (outcome.wonMatch) {
                    soundPlayer.playVictory()
                    UnityAdsManager.frequencyController.onMatchCompleted()
                    val freq = UnityAdsManager.frequencyController
                    dataStore.saveInterstitialStats(freq.totalCompletedMatches, freq.lastShownAtMs)
                } else if (outcome.grantsExtraTurn) {
                    soundPlayer.playExtraTurn()
                }

                val summary = when {
                    outcome.wonMatch -> "Rolled $rolled • Reached 100 — Winner!"
                    outcome.overshootBlocked -> "Rolled $rolled • Need exact ${100 - outcome.fromSquare}"
                    outcome.jumpType == SnakesJumpType.LADDER ->
                        "Rolled $rolled • Climbed ladder ${outcome.landedSquare} -> ${outcome.finalSquare}"
                    outcome.jumpType == SnakesJumpType.SNAKE ->
                        "Rolled $rolled • Snake bite ${outcome.landedSquare} -> ${outcome.finalSquare}"
                    outcome.grantsExtraTurn ->
                        "Rolled 6 • Moved to ${outcome.finalSquare} • Bonus roll!"
                    else ->
                        "Rolled $rolled • Moved to ${outcome.finalSquare}"
                }

                val historyEntry = SnakesHistoryEntry(
                    id = System.nanoTime(),
                    turnNumber = preState.turnCount,
                    playerColor = outcome.playerColor,
                    playerName = outcome.playerName,
                    diceValue = rolled,
                    summary = summary,
                    jumpType = outcome.jumpType
                )

                _uiState.update {
                    it.copy(
                        gameState = result.nextState,
                        animatedToken = null,
                        turnHistory = (listOf(historyEntry) + it.turnHistory).take(30)
                    )
                }
                showBanner(outcome.bannerMessage)
                dataStore.saveSnakesGameState(result.nextState)
            } finally {
                isProcessing = false
            }
        }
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
            val t = i.toFloat() / steps.toFloat()
            val x = start.x + (end.x - start.x) * t
            val y = start.y + (end.y - start.y) * t
            val arc = sin(t * Math.PI).toFloat() * arcMultiplier
            _uiState.update {
                it.copy(
                    animatedToken = SnakesAnimatedToken(
                        color = color,
                        point = BoardPoint(x, y),
                        hopElevation = arc
                    )
                )
            }
            delay(stepDelayMs)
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

    private fun cancelJobs() {
        actionJob?.cancel()
        actionJob = null
        bannerJob?.cancel()
        bannerJob = null
    }

    override fun onCleared() {
        super.onCleared()
        cancelJobs()
    }
}
