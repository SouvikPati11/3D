package com.example

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import com.example.game.AppThemeMode
import com.example.game.DiceEvaluation
import com.example.game.GameSettings
import com.example.game.LudoBoardGeometry
import com.example.game.LudoGameState
import com.example.game.LudoRulesEngine
import com.example.game.PlayerColor
import com.example.game.TurnPhase
import com.example.ui.components.BoardHorizontalSide
import com.example.ui.components.BoardVerticalSide
import com.example.ui.components.boardQuadrant
import com.example.ui.screens.GameScreen
import com.example.ui.theme.LudoMaster3DTheme
import com.example.viewmodel.MatchUiState
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h891dp")
class LocalMultiplayerDynamicDiceTest {

    @get:Rule
    val timeoutRule: org.junit.rules.TestRule = MainThreadTimeoutRule(45)

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `static board geometry maps Red Bottom-Left, Green Top-Left, Yellow Top-Right, Blue Bottom-Right`() {
        val redPts = LudoBoardGeometry.HOME_BASE_SLOTS.getValue(PlayerColor.RED)
        val greenPts = LudoBoardGeometry.HOME_BASE_SLOTS.getValue(PlayerColor.GREEN)
        val yellowPts = LudoBoardGeometry.HOME_BASE_SLOTS.getValue(PlayerColor.YELLOW)
        val bluePts = LudoBoardGeometry.HOME_BASE_SLOTS.getValue(PlayerColor.BLUE)

        assertTrue(redPts.all { it.x < 6f && it.y > 9f })
        assertTrue(greenPts.all { it.x < 6f && it.y < 6f })
        assertTrue(yellowPts.all { it.x > 9f && it.y < 6f })
        assertTrue(bluePts.all { it.x > 9f && it.y > 9f })

        assertEquals(BoardVerticalSide.BOTTOM, PlayerColor.RED.boardQuadrant().verticalSide)
        assertEquals(BoardHorizontalSide.LEFT, PlayerColor.RED.boardQuadrant().horizontalSide)
        assertEquals(BoardVerticalSide.TOP, PlayerColor.GREEN.boardQuadrant().verticalSide)
        assertEquals(BoardHorizontalSide.LEFT, PlayerColor.GREEN.boardQuadrant().horizontalSide)
        assertEquals(BoardVerticalSide.TOP, PlayerColor.YELLOW.boardQuadrant().verticalSide)
        assertEquals(BoardHorizontalSide.RIGHT, PlayerColor.YELLOW.boardQuadrant().horizontalSide)
        assertEquals(BoardVerticalSide.BOTTOM, PlayerColor.BLUE.boardQuadrant().verticalSide)
        assertEquals(BoardHorizontalSide.RIGHT, PlayerColor.BLUE.boardQuadrant().horizontalSide)
    }

    @Test
    fun `two player mode moves dice panel from bottom Red to top Yellow while keeping board stationary`() {
        val baseGame = LudoRulesEngine.createLocalMultiplayerGame(
            listOf(PlayerColor.RED to "Player 1", PlayerColor.YELLOW to "Player 2")
        )
        var currentState by mutableStateOf(baseGame)

        composeTestRule.setContent {
            LudoMaster3DTheme(themeMode = AppThemeMode.LIGHT) {
                GameScreen(
                    uiState = MatchUiState(gameState = currentState),
                    settings = GameSettings(themeMode = AppThemeMode.LIGHT),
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

        // Turn 1: Red active at bottom slot
        composeTestRule.onNode(
            hasTestTag("local_active_dice_panel") and hasAnyAncestor(hasTestTag("local_dice_slot_bottom"))
        ).assertIsDisplayed()
        composeTestRule.onNode(
            hasTestTag("waiting_player_indicator_yellow") and hasAnyAncestor(hasTestTag("local_dice_slot_top"))
        ).assertIsDisplayed()
        composeTestRule.onNodeWithText("Red Player's Turn").assertIsDisplayed()
        composeTestRule.onNodeWithText("Player 1's Turn!").assertIsDisplayed()
        composeTestRule.onNodeWithTag("roll_dice_button").assertIsEnabled()

        val boardBoundsRedTurn = composeTestRule.onNodeWithTag("ludo_board_canvas")
            .fetchSemanticsNode().boundsInRoot
        val redPanelBounds = composeTestRule.onNodeWithTag("local_active_dice_panel")
            .fetchSemanticsNode().boundsInRoot

        // Turn 2: Switch to Yellow active at top slot (preserve dice value 4)
        composeTestRule.runOnUiThread {
            currentState = baseGame.copy(currentPlayerIndex = 1, diceValue = 4, turnCount = 2)
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNode(
            hasTestTag("local_active_dice_panel") and hasAnyAncestor(hasTestTag("local_dice_slot_top"))
        ).assertIsDisplayed()
        composeTestRule.onNode(
            hasTestTag("waiting_player_indicator_red") and hasAnyAncestor(hasTestTag("local_dice_slot_bottom"))
        ).assertIsDisplayed()
        composeTestRule.onNodeWithText("Yellow Player's Turn").assertIsDisplayed()
        composeTestRule.onNodeWithText("Player 2's Turn!").assertIsDisplayed()

        val boardBoundsYellowTurn = composeTestRule.onNodeWithTag("ludo_board_canvas")
            .fetchSemanticsNode().boundsInRoot
        val yellowPanelBounds = composeTestRule.onNodeWithTag("local_active_dice_panel")
            .fetchSemanticsNode().boundsInRoot

        // Top panel is strictly above the board; Bottom panel is strictly below the board
        assertTrue(yellowPanelBounds.bottom <= boardBoundsYellowTurn.top + 8f)
        assertTrue(redPanelBounds.top >= boardBoundsRedTurn.bottom - 8f)

        // Ludo board position must remain completely stationary across turn switches
        assertTrue(abs(boardBoundsRedTurn.left - boardBoundsYellowTurn.left) <= 1f)
        assertTrue(abs(boardBoundsRedTurn.top - boardBoundsYellowTurn.top) <= 1f)
        assertTrue(abs(boardBoundsRedTurn.right - boardBoundsYellowTurn.right) <= 1f)
        assertTrue(abs(boardBoundsRedTurn.bottom - boardBoundsYellowTurn.bottom) <= 1f)
    }

    @Test
    fun `three player mode positions active panel near Red Bottom-Left, Green Top-Left, and Yellow Top-Right`() {
        val threePlayerGame = LudoRulesEngine.createLocalMultiplayerGame(
            listOf(
                PlayerColor.RED to "Red One",
                PlayerColor.GREEN to "Green Two",
                PlayerColor.YELLOW to "Yellow Three"
            )
        )
        var currentState by mutableStateOf(threePlayerGame)

        composeTestRule.setContent {
            LudoMaster3DTheme(themeMode = AppThemeMode.DARK) {
                GameScreen(
                    uiState = MatchUiState(gameState = currentState),
                    settings = GameSettings(themeMode = AppThemeMode.DARK),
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

        // Red -> Bottom-Left
        composeTestRule.onNode(
            hasTestTag("local_active_dice_panel") and hasAnyAncestor(hasTestTag("local_dice_slot_bottom"))
        ).assertIsDisplayed()
        composeTestRule.onNodeWithText("Red Player's Turn").assertIsDisplayed()
        composeTestRule.onNodeWithText("Bottom-Left").assertIsDisplayed()

        // Green -> Top-Left
        composeTestRule.runOnUiThread {
            currentState = threePlayerGame.copy(currentPlayerIndex = 1, turnCount = 2)
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNode(
            hasTestTag("local_active_dice_panel") and hasAnyAncestor(hasTestTag("local_dice_slot_top"))
        ).assertIsDisplayed()
        composeTestRule.onNodeWithText("Green Player's Turn").assertIsDisplayed()
        composeTestRule.onNodeWithText("Top-Left").assertIsDisplayed()
        val greenBounds = composeTestRule.onNodeWithTag("local_active_dice_panel")
            .fetchSemanticsNode().boundsInRoot

        // Yellow -> Top-Right
        composeTestRule.runOnUiThread {
            currentState = threePlayerGame.copy(currentPlayerIndex = 2, turnCount = 3)
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNode(
            hasTestTag("local_active_dice_panel") and hasAnyAncestor(hasTestTag("local_dice_slot_top"))
        ).assertIsDisplayed()
        composeTestRule.onNodeWithText("Yellow Player's Turn").assertIsDisplayed()
        composeTestRule.onNodeWithText("Top-Right").assertIsDisplayed()
        val yellowBounds = composeTestRule.onNodeWithTag("local_active_dice_panel")
            .fetchSemanticsNode().boundsInRoot

        assertTrue(
            "Top-Left panel (${greenBounds.left}) should be further left than Top-Right panel (${yellowBounds.left})",
            greenBounds.left < yellowBounds.left
        )
    }

    @Test
    fun `four player mode aligns active panel to all four board corners accurately`() {
        val fourPlayerGame = LudoRulesEngine.createLocalMultiplayerGame(
            listOf(
                PlayerColor.RED to "Red",
                PlayerColor.GREEN to "Green",
                PlayerColor.YELLOW to "Yellow",
                PlayerColor.BLUE to "Blue"
            )
        )
        var currentState by mutableStateOf(fourPlayerGame)

        composeTestRule.setContent {
            LudoMaster3DTheme(themeMode = AppThemeMode.LIGHT) {
                GameScreen(
                    uiState = MatchUiState(gameState = currentState),
                    settings = GameSettings(themeMode = AppThemeMode.LIGHT),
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

        // 1. Red -> Bottom-Left
        composeTestRule.onNode(
            hasTestTag("local_active_dice_panel") and hasAnyAncestor(hasTestTag("local_dice_slot_bottom"))
        ).assertIsDisplayed()
        val redBounds = composeTestRule.onNodeWithTag("local_active_dice_panel").fetchSemanticsNode().boundsInRoot

        // 2. Green -> Top-Left
        composeTestRule.runOnUiThread { currentState = fourPlayerGame.copy(currentPlayerIndex = 1) }
        composeTestRule.waitForIdle()
        composeTestRule.onNode(
            hasTestTag("local_active_dice_panel") and hasAnyAncestor(hasTestTag("local_dice_slot_top"))
        ).assertIsDisplayed()
        val greenBounds = composeTestRule.onNodeWithTag("local_active_dice_panel").fetchSemanticsNode().boundsInRoot

        // 3. Yellow -> Top-Right
        composeTestRule.runOnUiThread { currentState = fourPlayerGame.copy(currentPlayerIndex = 2) }
        composeTestRule.waitForIdle()
        composeTestRule.onNode(
            hasTestTag("local_active_dice_panel") and hasAnyAncestor(hasTestTag("local_dice_slot_top"))
        ).assertIsDisplayed()
        val yellowBounds = composeTestRule.onNodeWithTag("local_active_dice_panel").fetchSemanticsNode().boundsInRoot

        // 4. Blue -> Bottom-Right
        composeTestRule.runOnUiThread { currentState = fourPlayerGame.copy(currentPlayerIndex = 3) }
        composeTestRule.waitForIdle()
        composeTestRule.onNode(
            hasTestTag("local_active_dice_panel") and hasAnyAncestor(hasTestTag("local_dice_slot_bottom"))
        ).assertIsDisplayed()
        composeTestRule.onNodeWithText("Blue Player's Turn").assertIsDisplayed()
        val blueBounds = composeTestRule.onNodeWithTag("local_active_dice_panel").fetchSemanticsNode().boundsInRoot

        assertTrue(redBounds.left < blueBounds.left)
        assertTrue(greenBounds.left < yellowBounds.left)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w840dp-h480dp-land")
    fun `expanded landscape layout places dice panel inside each player corner pane`() {
        val fourPlayerGame = LudoRulesEngine.createLocalMultiplayerGame(
            listOf(
                PlayerColor.RED to "P1",
                PlayerColor.GREEN to "P2",
                PlayerColor.YELLOW to "P3",
                PlayerColor.BLUE to "P4"
            )
        )
        var currentState: LudoGameState by mutableStateOf(fourPlayerGame)

        composeTestRule.setContent {
            LudoMaster3DTheme(themeMode = AppThemeMode.LIGHT) {
                GameScreen(
                    uiState = MatchUiState(gameState = currentState),
                    settings = GameSettings(themeMode = AppThemeMode.LIGHT),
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

        fourPlayerGame.players.forEachIndexed { idx, player ->
            composeTestRule.runOnUiThread {
                currentState = fourPlayerGame.copy(currentPlayerIndex = idx)
            }
            composeTestRule.waitForIdle()
            val cornerTag = "local_dice_corner_${player.color.name.lowercase()}"
            composeTestRule.onNode(
                hasTestTag("local_active_dice_panel") and hasAnyAncestor(hasTestTag(cornerTag))
            ).assertIsDisplayed()
        }
    }

    @Test
    fun `rolling dice and moving token preserves dice value and switches panel cleanly`() {
        val initial = LudoRulesEngine.createLocalMultiplayerGame(
            listOf(PlayerColor.RED to "Alice", PlayerColor.YELLOW to "Bob")
        )
        var uiState by mutableStateOf(MatchUiState(gameState = initial))

        composeTestRule.setContent {
            LudoMaster3DTheme(themeMode = AppThemeMode.LIGHT) {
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

        // 1. Red rolls 6 -> AWAITING_TOKEN_SELECTION with diceValue = 6; roll button disabled
        val rollSixEval = LudoRulesEngine.evaluateDiceRoll(initial, 6) as DiceEvaluation.ValidMovesAvailable
        assertEquals(6, rollSixEval.nextState.diceValue)
        assertEquals(PlayerColor.RED, rollSixEval.nextState.currentPlayer.color)
        assertEquals(TurnPhase.AWAITING_TOKEN_SELECTION, rollSixEval.nextState.turnPhase)

        composeTestRule.runOnUiThread {
            uiState = MatchUiState(gameState = rollSixEval.nextState, rollingFacePreview = 6)
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNode(
            hasTestTag("local_active_dice_panel") and hasAnyAncestor(hasTestTag("local_dice_slot_bottom"))
        ).assertIsDisplayed()
        composeTestRule.onNodeWithText("Pick a Highlighted Token").assertIsDisplayed()
        composeTestRule.onNodeWithTag("roll_dice_button").assertIsNotEnabled()

        // 2. Red deploys token 0 -> bonus turn stays on Red at bottom slot
        val deployedRed = LudoRulesEngine.executeMove(rollSixEval.nextState, 0).nextState
        assertEquals(PlayerColor.RED, deployedRed.currentPlayer.color)
        assertEquals(TurnPhase.AWAITING_ROLL, deployedRed.turnPhase)
        assertEquals(6, deployedRed.diceValue)

        composeTestRule.runOnUiThread {
            uiState = MatchUiState(gameState = deployedRed, rollingFacePreview = deployedRed.diceValue)
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNode(
            hasTestTag("local_active_dice_panel") and hasAnyAncestor(hasTestTag("local_dice_slot_bottom"))
        ).assertIsDisplayed()
        composeTestRule.onNodeWithText("Bonus Roll Ready!").assertIsDisplayed()
        composeTestRule.onNodeWithTag("roll_dice_button").assertIsEnabled()

        // 3. Red rolls 3 and moves token 0 -> turn switches to Yellow at top slot while preserving diceValue == 3
        val rollThreeEval = LudoRulesEngine.evaluateDiceRoll(deployedRed, 3) as DiceEvaluation.ValidMovesAvailable
        val afterRedMove = LudoRulesEngine.executeMove(rollThreeEval.nextState, 0).nextState
        assertEquals(PlayerColor.YELLOW, afterRedMove.currentPlayer.color)
        assertEquals(3, afterRedMove.diceValue)
        assertEquals(TurnPhase.AWAITING_ROLL, afterRedMove.turnPhase)

        composeTestRule.runOnUiThread {
            uiState = MatchUiState(gameState = afterRedMove, rollingFacePreview = afterRedMove.diceValue)
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNode(
            hasTestTag("local_active_dice_panel") and hasAnyAncestor(hasTestTag("local_dice_slot_top"))
        ).assertIsDisplayed()
        composeTestRule.onNodeWithText("Yellow Player's Turn").assertIsDisplayed()
        composeTestRule.onNodeWithText("Bob's Turn!").assertIsDisplayed()
        composeTestRule.onNodeWithTag("roll_dice_button").assertIsEnabled()
    }
}
