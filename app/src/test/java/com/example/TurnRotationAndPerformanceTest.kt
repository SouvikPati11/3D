package com.example

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.test.core.app.ApplicationProvider
import com.example.ads.UnityAdsManager
import com.example.game.AiDifficulty
import com.example.game.DiceEvaluation
import com.example.game.GameSettings
import com.example.game.LudoBoardGeometry
import com.example.game.LudoRulesEngine
import com.example.game.PlayerColor
import com.example.game.SnakesAndLaddersEngine
import com.example.game.TokenState
import com.example.game.TurnPhase
import com.example.ui.components.resolveLudoCornerColors
import com.example.ui.components.resolveSnakesCornerPlayers
import com.example.ui.screens.GameScreen
import com.example.ui.theme.LudoMaster3DTheme
import com.example.viewmodel.LudoViewModel
import com.example.viewmodel.MatchUiState
import com.example.viewmodel.SnakesViewModel
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TestRule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class TurnRotationAndPerformanceTest {

    @get:Rule
    val timeoutRule: TestRule = MainThreadTimeoutRule(45)

    @get:Rule
    val composeTestRule = createComposeRule()

    private val viewModelStore = ViewModelStore()

    @Before
    fun setUp() {
        UnityAdsManager.skipSdkInitializationForTesting = true
    }

    @After
    fun tearDown() {
        viewModelStore.clear()
    }

    @Test
    fun `four player turn rotation strictly follows Red Blue Yellow Green Red across two full cycles`() {
        var state = LudoRulesEngine.createNewGame(
            playerCount = 4,
            humanColor = PlayerColor.RED,
            difficulty = AiDifficulty.MEDIUM
        )

        val expectedOrder = listOf(
            PlayerColor.RED,
            PlayerColor.BLUE,
            PlayerColor.YELLOW,
            PlayerColor.GREEN
        )
        assertEquals(expectedOrder, state.players.map { it.color })

        val visited = mutableListOf<PlayerColor>()
        repeat(8) {
            visited.add(state.currentPlayer.color)
            val eval = LudoRulesEngine.evaluateDiceRoll(state, 2)
            assertTrue("Expected NoValidMoves when all tokens in base on roll 2", eval is DiceEvaluation.NoValidMoves)
            state = (eval as DiceEvaluation.NoValidMoves).nextState
        }

        assertEquals(expectedOrder + expectedOrder, visited)
        assertEquals(PlayerColor.RED, state.currentPlayer.color)
    }

    @Test
    fun `triple six forfeiture advances cleanly to exact next player without skipping or duplicating`() {
        val base = LudoRulesEngine.createNewGame(
            playerCount = 4,
            humanColor = PlayerColor.RED,
            difficulty = AiDifficulty.EASY
        )
        // Blue (index 1) forfeits -> Yellow (index 2)
        val blueTwoSixes = base.copy(
            currentPlayerIndex = 1,
            consecutiveSixes = 2,
            players = base.players.mapIndexed { idx, p ->
                if (idx == 1) {
                    p.copy(
                        tokens = listOf(
                            TokenState(0, p.color, 10),
                            TokenState(1, p.color, -1),
                            TokenState(2, p.color, -1),
                            TokenState(3, p.color, -1)
                        )
                    )
                } else {
                    p
                }
            }
        )
        val blueForfeited = LudoRulesEngine.evaluateDiceRoll(blueTwoSixes, 6) as DiceEvaluation.TurnForfeitedTripleSix
        assertEquals(PlayerColor.YELLOW, blueForfeited.nextState.currentPlayer.color)
        assertEquals(0, blueForfeited.nextState.consecutiveSixes)
        assertEquals(TurnPhase.AWAITING_ROLL, blueForfeited.nextState.turnPhase)

        // Green (index 3) forfeits -> wraps cleanly to Red (index 0) with "Your turn"
        val greenTwoSixes = base.copy(
            currentPlayerIndex = 3,
            consecutiveSixes = 2,
            players = base.players.mapIndexed { idx, p ->
                if (idx == 3) {
                    p.copy(
                        tokens = listOf(
                            TokenState(0, p.color, 10),
                            TokenState(1, p.color, -1),
                            TokenState(2, p.color, -1),
                            TokenState(3, p.color, -1)
                        )
                    )
                } else {
                    p
                }
            }
        )
        val greenForfeited = LudoRulesEngine.evaluateDiceRoll(greenTwoSixes, 6) as DiceEvaluation.TurnForfeitedTripleSix
        assertEquals(PlayerColor.RED, greenForfeited.nextState.currentPlayer.color)
        assertTrue(greenForfeited.nextState.statusMessage.contains("Your turn"))
        assertFalse(greenForfeited.nextState.statusMessage.contains("You's"))
    }

    @Test
    fun `extra turn on rolling six capture and reaching home keeps player once and does not carry over`() {
        val base = LudoRulesEngine.createNewGame(
            playerCount = 4,
            humanColor = PlayerColor.RED,
            difficulty = AiDifficulty.MEDIUM
        )

        // 1. Rolling 6 grants extra turn once
        val rollSix = LudoRulesEngine.evaluateDiceRoll(base, 6) as DiceEvaluation.ValidMovesAvailable
        val afterDeploy = LudoRulesEngine.executeMove(rollSix.nextState, 0)
        assertTrue(afterDeploy.outcome.grantsExtraTurn)
        assertEquals(PlayerColor.RED, afterDeploy.nextState.currentPlayer.color)

        // 2. Capture grants extra turn, then next non-6 non-capture turn passes cleanly to Blue
        val redProgress = 4
        val landingTrack = LudoBoardGeometry.getTrackIndex(PlayerColor.RED, redProgress + 3)!!
        assertFalse(landingTrack in LudoBoardGeometry.SAFE_TRACK_INDICES)
        val blueProgress = (0..50).first { LudoBoardGeometry.getTrackIndex(PlayerColor.BLUE, it) == landingTrack }

        val captureSetup = base.copy(
            currentPlayerIndex = 0,
            consecutiveSixes = 0,
            players = base.players.mapIndexed { idx, p ->
                when (idx) {
                    0 -> p.copy(
                        tokens = listOf(
                            TokenState(0, p.color, redProgress),
                            TokenState(1, p.color, -1),
                            TokenState(2, p.color, -1),
                            TokenState(3, p.color, -1)
                        )
                    )
                    1 -> p.copy(
                        tokens = listOf(
                            TokenState(0, p.color, blueProgress),
                            TokenState(1, p.color, -1),
                            TokenState(2, p.color, -1),
                            TokenState(3, p.color, -1)
                        )
                    )
                    else -> p
                }
            }
        )
        val captureRoll = LudoRulesEngine.evaluateDiceRoll(captureSetup, 3) as DiceEvaluation.ValidMovesAvailable
        val afterCapture = LudoRulesEngine.executeMove(captureRoll.nextState, 0)
        assertTrue(afterCapture.outcome.capturedTokens.isNotEmpty())
        assertTrue(afterCapture.outcome.grantsExtraTurn)
        assertEquals(PlayerColor.RED, afterCapture.nextState.currentPlayer.color)

        val normalRoll = LudoRulesEngine.evaluateDiceRoll(afterCapture.nextState, 2) as DiceEvaluation.ValidMovesAvailable
        val afterNormal = LudoRulesEngine.executeMove(normalRoll.nextState, 0)
        assertFalse(afterNormal.outcome.grantsExtraTurn)
        assertEquals(PlayerColor.BLUE, afterNormal.nextState.currentPlayer.color)

        // 3. Reaching Home grants extra turn when player still has unfinished tokens
        val homeSetup = base.copy(
            currentPlayerIndex = 1, // Blue
            players = base.players.mapIndexed { idx, p ->
                if (idx == 1) {
                    p.copy(
                        tokens = listOf(
                            TokenState(0, p.color, 54),
                            TokenState(1, p.color, 12),
                            TokenState(2, p.color, -1),
                            TokenState(3, p.color, -1)
                        )
                    )
                } else {
                    p
                }
            }
        )
        val homeRoll = LudoRulesEngine.evaluateDiceRoll(homeSetup, 2) as DiceEvaluation.ValidMovesAvailable
        val afterHome = LudoRulesEngine.executeMove(homeRoll.nextState, 0)
        assertTrue(afterHome.outcome.reachedHome)
        assertTrue(afterHome.outcome.grantsExtraTurn)
        assertEquals(PlayerColor.BLUE, afterHome.nextState.currentPlayer.color)
        assertNull(afterHome.nextState.winner)

        // 4. Reaching Home with the LAST token wins the match and does NOT grant an extra turn
        val winSetup = base.copy(
            currentPlayerIndex = 0, // Red
            players = base.players.mapIndexed { idx, p ->
                if (idx == 0) {
                    p.copy(
                        tokens = listOf(
                            TokenState(0, p.color, 54),
                            TokenState(1, p.color, 56),
                            TokenState(2, p.color, 56),
                            TokenState(3, p.color, 56)
                        )
                    )
                } else {
                    p
                }
            }
        )
        val winRoll = LudoRulesEngine.evaluateDiceRoll(winSetup, 2) as DiceEvaluation.ValidMovesAvailable
        val afterWin = LudoRulesEngine.executeMove(winRoll.nextState, 0)
        assertTrue(afterWin.outcome.reachedHome)
        assertEquals(PlayerColor.RED, afterWin.nextState.winner)
        assertFalse(afterWin.outcome.grantsExtraTurn)
    }

    @Test
    fun `finished player is skipped cleanly in four player rotation and negative index is normalized`() {
        val base = LudoRulesEngine.createNewGame(
            playerCount = 4,
            humanColor = PlayerColor.RED,
            difficulty = AiDifficulty.MEDIUM
        )
        val withBlueWon = base.copy(
            players = base.players.mapIndexed { idx, p ->
                if (idx == 1) p.copy(tokens = List(4) { TokenState(it, p.color, 56) }) else p
            }
        )
        assertTrue(withBlueWon.players[1].hasWon)

        assertEquals(2, LudoRulesEngine.nextActivePlayerIndex(withBlueWon.players, 0)) // Red -> Yellow (skips Blue)
        assertEquals(3, LudoRulesEngine.nextActivePlayerIndex(withBlueWon.players, 2)) // Yellow -> Green
        assertEquals(0, LudoRulesEngine.nextActivePlayerIndex(withBlueWon.players, 3)) // Green -> Red
        assertEquals(0, LudoRulesEngine.nextActivePlayerIndex(withBlueWon.players, -1)) // normalized Green(3) -> Red(0)
    }

    @Test
    fun `active dice panel highlight and yellow arrow follow Red Blue Yellow Green Red with fixed corners`() {
        val game = LudoRulesEngine.createNewGame(
            playerCount = 4,
            humanColor = PlayerColor.RED,
            difficulty = AiDifficulty.MEDIUM
        )
        var uiState by mutableStateOf(MatchUiState(gameState = game))

        composeTestRule.setContent {
            LudoMaster3DTheme {
                GameScreen(
                    uiState = uiState,
                    settings = GameSettings(),
                    onRollDice = {},
                    onTokenTap = {},
                    onPauseClick = {},
                    onResumeFromPause = {},
                    onRestartClick = {},
                    onToggleSound = {},
                    onToggleVibration = {},
                    onExitToHome = {},
                    onMatchFinished = { _, _, _, _ -> }
                )
            }
        }
        composeTestRule.waitForIdle()

        val sequence = listOf(
            0 to ("corner_slot_bottom_left" to true),   // Red (You)
            1 to ("corner_slot_bottom_right" to false), // Blue (Computer 3)
            2 to ("corner_slot_top_right" to false),    // Yellow (Computer 2)
            3 to ("corner_slot_top_left" to false)      // Green (Computer 1)
        )

        sequence.forEach { (idx, slotInfo) ->
            val (cornerTag, isHuman) = slotInfo
            composeTestRule.runOnUiThread {
                uiState = MatchUiState(
                    gameState = game.copy(
                        currentPlayerIndex = idx,
                        turnPhase = TurnPhase.AWAITING_ROLL
                    )
                )
            }
            composeTestRule.waitForIdle()

            composeTestRule.onNode(
                hasTestTag("computer_active_dice_panel") and hasAnyAncestor(hasTestTag(cornerTag))
            ).assertIsDisplayed()

            if (isHuman) {
                assertEquals(1, composeTestRule.onAllNodesWithTag("human_turn_arrow").fetchSemanticsNodes().size)
                assertEquals(0, composeTestRule.onAllNodesWithTag("active_opponent_turn_arrow").fetchSemanticsNodes().size)
            } else {
                assertEquals(0, composeTestRule.onAllNodesWithTag("human_turn_arrow").fetchSemanticsNodes().size)
                assertEquals(0, composeTestRule.onAllNodesWithTag("active_opponent_turn_arrow").fetchSemanticsNodes().size)
            }
        }

        // Fixed visual corner mapping remains unchanged after full rotation
        val boardRect = composeTestRule.onNodeWithTag("ludo_board_canvas").fetchSemanticsNode().boundsInRoot
        val redRect = composeTestRule.onNodeWithTag("dice_area_red").fetchSemanticsNode().boundsInRoot
        val blueRect = composeTestRule.onNodeWithTag("dice_area_blue").fetchSemanticsNode().boundsInRoot
        val greenRect = composeTestRule.onNodeWithTag("dice_area_green").fetchSemanticsNode().boundsInRoot
        val yellowRect = composeTestRule.onNodeWithTag("dice_area_yellow").fetchSemanticsNode().boundsInRoot

        assertTrue(redRect.top >= boardRect.bottom - 8f && redRect.right < blueRect.left)
        assertTrue(greenRect.bottom <= boardRect.top + 8f && greenRect.right < yellowRect.left)
        assertTrue(yellowRect.bottom <= boardRect.top + 8f && yellowRect.left > greenRect.right)
        assertTrue(blueRect.top >= boardRect.bottom - 8f && blueRect.left > redRect.right)
    }

    @Test
    fun `zero cross player dice leakage when previous player rolled four and turn switched to Red`() {
        val game = LudoRulesEngine.createNewGame(
            playerCount = 4,
            humanColor = PlayerColor.RED,
            difficulty = AiDifficulty.MEDIUM
        ).copy(
            currentPlayerIndex = 0, // RED's turn
            diceValue = 4,           // Blue's last roll in global state
            turnPhase = TurnPhase.AWAITING_ROLL
        )
        // Simulate even a worst-case stale lock owned by BLUE with value 4
        val uiState = MatchUiState(
            gameState = game,
            isDiceRolling = false,
            activeRollResult = 4,
            activeRollOwnerColor = PlayerColor.BLUE,
            isFinalFaceLocked = true,
            playerDiceValues = mapOf(
                PlayerColor.RED to 2,
                PlayerColor.BLUE to 4,
                PlayerColor.YELLOW to 5,
                PlayerColor.GREEN to 3
            )
        )

        composeTestRule.setContent {
            LudoMaster3DTheme {
                GameScreen(
                    uiState = uiState,
                    settings = GameSettings(),
                    onRollDice = {},
                    onTokenTap = {},
                    onPauseClick = {},
                    onResumeFromPause = {},
                    onRestartClick = {},
                    onToggleSound = {},
                    onToggleVibration = {},
                    onExitToHome = {},
                    onMatchFinished = { _, _, _, _ -> }
                )
            }
        }
        composeTestRule.waitForIdle()

        // RED (BL) must show its own 2, never BLUE's 4
        composeTestRule.onNode(
            hasContentDescription("Roll dice for Red, current face 2") and hasAnyAncestor(hasTestTag("dice_area_red"))
        ).assertIsDisplayed()
        // Inactive players' dice MUST remain completely hidden (no static faces or leaked values)
        assertEquals(0, composeTestRule.onAllNodesWithTag("dice_blue").fetchSemanticsNodes().size)
        assertEquals(0, composeTestRule.onAllNodesWithTag("dice_yellow").fetchSemanticsNodes().size)
        assertEquals(0, composeTestRule.onAllNodesWithTag("dice_green").fetchSemanticsNodes().size)
    }

    @Test
    fun `ludo and snakes dynamic corner mappings place selected color Bottom-Left and stay locked across turns`() {
        val expected = mapOf(
            PlayerColor.RED to listOf(PlayerColor.RED, PlayerColor.GREEN, PlayerColor.YELLOW, PlayerColor.BLUE),
            PlayerColor.BLUE to listOf(PlayerColor.BLUE, PlayerColor.RED, PlayerColor.GREEN, PlayerColor.YELLOW),
            PlayerColor.YELLOW to listOf(PlayerColor.YELLOW, PlayerColor.BLUE, PlayerColor.RED, PlayerColor.GREEN),
            PlayerColor.GREEN to listOf(PlayerColor.GREEN, PlayerColor.YELLOW, PlayerColor.BLUE, PlayerColor.RED)
        )
        PlayerColor.entries.forEach { humanColor ->
            val (bl, tl, tr, br) = expected.getValue(humanColor)
            val ludo = LudoRulesEngine.createNewGame(4, humanColor, AiDifficulty.MEDIUM)
            for (idx in 0 until 4) {
                val computerCorners = resolveLudoCornerColors(ludo.copy(currentPlayerIndex = idx), isLocalMultiplayer = false)
                assertEquals(tl, computerCorners.topLeft)
                assertEquals(tr, computerCorners.topRight)
                assertEquals(bl, computerCorners.bottomLeft)
                assertEquals(br, computerCorners.bottomRight)

                val localCorners = resolveLudoCornerColors(ludo.copy(currentPlayerIndex = idx), isLocalMultiplayer = true)
                assertEquals(tl, localCorners.topLeft)
                assertEquals(tr, localCorners.topRight)
                assertEquals(bl, localCorners.bottomLeft)
                assertEquals(br, localCorners.bottomRight)
            }

            val others = PlayerColor.TURN_ORDER.filter { it != humanColor }
            val snakes = SnakesAndLaddersEngine.createNewGame(
                listOf(humanColor to "You") + others.map { it to it.displayName }
            )
            for (idx in 0 until 4) {
                val corners = resolveSnakesCornerPlayers(snakes.copy(currentPlayerIndex = idx))
                assertEquals(tl, corners.topLeft?.color)
                assertEquals(tr, corners.topRight?.color)
                assertEquals(bl, corners.bottomLeft?.color)
                assertEquals(br, corners.bottomRight?.color)
            }
        }
    }

    @Test
    fun `status messages use Your turn instead of You's turn`() {
        val game = LudoRulesEngine.createNewGame(4, PlayerColor.RED, AiDifficulty.MEDIUM)
        assertTrue(game.statusMessage.contains("Your turn"))
        assertFalse(game.statusMessage.contains("You's"))

        val greenTurn = game.copy(currentPlayerIndex = 3)
        val noMoves = LudoRulesEngine.evaluateDiceRoll(greenTurn, 4) as DiceEvaluation.NoValidMoves
        assertEquals(PlayerColor.RED, noMoves.nextState.currentPlayer.color)
        assertTrue(noMoves.nextState.statusMessage.contains("Your turn"))
        assertFalse(noMoves.nextState.statusMessage.contains("You's"))
    }

    @Test
    fun `viewModels guard duplicate rolls and cleanly clear animatedTokenFlow on exit`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val factory = ViewModelProvider.AndroidViewModelFactory.getInstance(app)
        val ludoVm = ViewModelProvider(viewModelStore, factory)[LudoViewModel::class.java]
        val snakesVm = ViewModelProvider(viewModelStore, factory)[SnakesViewModel::class.java]

        ludoVm.startNewGame(playerCount = 4, humanColor = PlayerColor.RED, difficulty = AiDifficulty.EASY)
        val initialRollId = ludoVm.matchUiState.value.rollId

        // Rapid duplicate human roll taps must only start ONE roll
        ludoVm.onHumanRollDice()
        val afterFirstTap = ludoVm.matchUiState.value.rollId
        ludoVm.onHumanRollDice()
        ludoVm.onHumanTokenSelected(0)
        val afterDuplicateTaps = ludoVm.matchUiState.value.rollId

        assertEquals(initialRollId + 1L, afterFirstTap)
        assertEquals(afterFirstTap, afterDuplicateTaps)

        // Exiting cleans up active state and animated token flow
        ludoVm.exitMatchToHome()
        assertNull(ludoVm.animatedTokenFlow.value)
        assertNull(ludoVm.matchUiState.value.gameState)

        snakesVm.startNewMatch(listOf(PlayerColor.RED to "You", PlayerColor.GREEN to "Green"))
        snakesVm.exitToHome()
        assertNull(snakesVm.animatedTokenFlow.value)
        assertNull(snakesVm.uiState.value.gameState)
    }
}
