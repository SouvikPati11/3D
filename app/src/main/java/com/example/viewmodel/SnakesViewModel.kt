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
    val isFinalFaceLocked: Boolean = false,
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
    private var aiLoopJob: Job? = null
    private var bannerJob: Job? = null
    private var isProcessing = false
    private var rollSequence = 0L

    private fun nextRollId(): Long = ++rollSequence

    internal var diceRoller: () -> Int = { SnakesAndLaddersEngine.rollDice() }

    private var lastPlayerSpecs: List<Pair<PlayerColor, String>> = listOf(
        PlayerColor.RED to "You",
        PlayerColor.GREEN to "Bot 1"
    )

    fun startNewMatch(playerSpecs: List<Pair<PlayerColor, String>>) {
        cancelJobs()
        isProcessing = false
        lastPlayerSpecs = playerSpecs
        val newGame = SnakesAndLaddersEngine.createNewGame(playerSpecs)
        _uiState.value = SnakesUiState(
            gameState = newGame,
            rollId = _uiState.value.rollId,
            rollingFacePreview = newGame.diceValue,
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
        lastPlayerSpecs = saved.players.map { it.color to it.name }
        _uiState.value = SnakesUiState(
            gameState = saved,
            rollId = _uiState.value.rollId,
            rollingFacePreview = saved.diceValue,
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
                val recoveredPhase = if (gs.turnPhase == SnakesTurnPhase.ROLLING_DICE || gs.turnPhase == SnakesTurnPhase.ANIMATING_MOVE) {
                    SnakesTurnPhase.AWAITING_ROLL
                } else {
                    gs.turnPhase
                }
                gs.copy(isPaused = true, turnPhase = recoveredPhase)
            }
            ui.copy(
                gameState = recovered,
                isDiceRolling = false,
                activeRollResult = null,
                isFinalFaceLocked = false,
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
                val recoveredPhase = if (gs.turnPhase == SnakesTurnPhase.ROLLING_DICE || gs.turnPhase == SnakesTurnPhase.ANIMATING_MOVE) {
                    SnakesTurnPhase.AWAITING_ROLL
                } else {
                    gs.turnPhase
                }
                gs.copy(isPaused = false, turnPhase = recoveredPhase)
            }
            ui.copy(
                gameState = recovered,
                isDiceRolling = false,
                activeRollResult = null,
                isFinalFaceLocked = false,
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
                    val recoveredPhase = if (gs.turnPhase == SnakesTurnPhase.ROLLING_DICE || gs.turnPhase == SnakesTurnPhase.ANIMATING_MOVE) {
                        SnakesTurnPhase.AWAITING_ROLL
                    } else {
                        gs.turnPhase
                    }
                    gs.copy(isPaused = true, turnPhase = recoveredPhase)
                }
                ui.copy(
                    gameState = recovered,
                    isDiceRolling = false,
                    activeRollResult = null,
                    isFinalFaceLocked = false,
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
        persistCurrentState()
        _uiState.update {
            it.copy(
                gameState = null,
                animatedToken = null,
                isDiceRolling = false,
                activeRollResult = null,
                isFinalFaceLocked = false,
                turnHistory = emptyList()
            )
        }
    }

    fun persistCurrentState() {
        val state = _uiState.value.gameState ?: return
        viewModelScope.launch {
            runCatching { dataStore.saveSnakesGameState(state) }
        }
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
            performSnakesRollAndAnimate()
            scheduleComputerTurnIfNeeded()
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
                performSnakesRollAndAnimate()
            }
        }
    }

    private suspend fun performSnakesRollAndAnimate() {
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
                    isFinalFaceLocked = false,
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
            val outcome = result.outcome

            // Commit exact locked diceValue atomically when stopping dice animation
            _uiState.update {
                it.copy(
                    rollingFacePreview = finalResult,
                    activeRollResult = finalResult,
                    isFinalFaceLocked = true,
                    isDiceRolling = false,
                    gameState = preState.copy(
                        diceValue = finalResult,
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
                        steps = 5,
                        arcMultiplier = 0.85f,
                        stepDelayMs = 16L
                    )
                    soundPlayer.playTokenStep()
                }

                // Climb ladder or slide along snake curve smoothly
                if (outcome.jumpType != SnakesJumpType.NONE) {
                    delay(120L)
                    val jumpStart = SnakesAndLaddersEngine.squareToBoardPoint(outcome.landedSquare)
                    val jumpEnd = SnakesAndLaddersEngine.squareToBoardPoint(outcome.finalSquare)
                    if (outcome.jumpType == SnakesJumpType.LADDER) {
                        soundPlayer.playLadderClimb()
                        animateSegment(
                            color = outcome.playerColor,
                            start = jumpStart,
                            end = jumpEnd,
                            steps = 14,
                            arcMultiplier = 1.15f,
                            stepDelayMs = 20L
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
                            steps = 16,
                            stepDelayMs = 20L
                        )
                    }
                }
            } else {
                soundPlayer.playButtonClick()
            }

            if (outcome.wonMatch) {
                soundPlayer.playVictory()
                UnityAdsManager.frequencyController.onMatchCompleted()
                val freq = UnityAdsManager.frequencyController
                runCatching {
                    dataStore.saveInterstitialStats(freq.totalCompletedMatches, freq.lastShownAtMs)
                }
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
            committed = true
            showBanner(outcome.bannerMessage)
            viewModelScope.launch {
                runCatching { dataStore.saveSnakesGameState(result.nextState) }
            }
        } finally {
            if (!committed) {
                withContext(NonCancellable) {
                    _uiState.update { ui ->
                        val gs = ui.gameState
                        val reverted = if (gs != null && gs.matchId == preState.matchId &&
                            (gs.turnPhase == SnakesTurnPhase.ROLLING_DICE || gs.turnPhase == SnakesTurnPhase.ANIMATING_MOVE)
                        ) {
                            preState
                        } else {
                            gs
                        }
                        ui.copy(
                            isDiceRolling = false,
                            activeRollResult = null,
                            isFinalFaceLocked = false,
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
            val t = i.toFloat() / steps.toFloat()
            val u = 1f - t
            val x = u * u * u * start.x + 3f * u * u * t * c1.x + 3f * u * t * t * c2.x + t * t * t * end.x
            val y = u * u * u * start.y + 3f * u * u * t * c1.y + 3f * u * t * t * c2.y + t * t * t * end.y
            val arc = sin(t * Math.PI).toFloat() * 0.35f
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

    private fun cancelActionAndAiJobs() {
        actionJob?.cancel()
        actionJob = null
        aiLoopJob?.cancel()
        aiLoopJob = null
        isProcessing = false
    }

    private fun cancelJobs() {
        cancelActionAndAiJobs()
        bannerJob?.cancel()
        bannerJob = null
    }

    override fun onCleared() {
        super.onCleared()
        cancelJobs()
    }
}
