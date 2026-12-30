package com.example

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import com.example.game.AiDifficulty
import com.example.game.AppThemeMode
import com.example.game.DiceEvaluation
import com.example.game.GameSettings
import com.example.game.LudoBoardGeometry
import com.example.game.LudoGameState
import com.example.game.LudoRulesEngine
import com.example.game.PlayerColor
import com.example.ui.components.BoardHorizontalSide
import com.example.ui.components.BoardVerticalSide
import com.example.ui.components.boardQuadrant
import com.example.ui.components.resolveLudoCornerColors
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
    fun `dice corner mapping matches physical board corners with Red Bottom-Left, Green Top-Left, Yellow Top-Right, Blue Bottom-Right`() {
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
    fun `computer ludo dynamically rotates corners so chosen human color is always Bottom-Left`() {
        val expected = mapOf(
            PlayerColor.RED to listOf(PlayerColor.RED, PlayerColor.GREEN, PlayerColor.YELLOW, PlayerColor.BLUE),
            PlayerColor.BLUE to listOf(PlayerColor.BLUE, PlayerColor.RED, PlayerColor.GREEN, PlayerColor.YELLOW),
            PlayerColor.YELLOW to listOf(PlayerColor.YELLOW, PlayerColor.BLUE, PlayerColor.RED, PlayerColor.GREEN),
            PlayerColor.GREEN to listOf(PlayerColor.GREEN, PlayerColor.YELLOW, PlayerColor.BLUE, PlayerColor.RED)
        )
        PlayerColor.entries.forEach { chosenColor ->
            val (bl, tl, tr, br) = expected.getValue(chosenColor)
            val game = LudoRulesEngine.createNewGame(4, chosenColor, AiDifficulty.MEDIUM)
            val corners = resolveLudoCornerColors(game, isLocalMultiplayer = false)
            assertEquals("BL must be $bl for humanColor=$chosenColor", bl, corners.bottomLeft)
            assertEquals("TL must be $tl for humanColor=$chosenColor", tl, corners.topLeft)
            assertEquals("TR must be $tr for humanColor=$chosenColor", tr, corners.topRight)
            assertEquals("BR must be $br for humanColor=$chosenColor", br, corners.bottomRight)
        }
    }

    @Test
    fun `two player mode anchors Red Bottom-Left and Yellow Top-Right while keeping board stationary`() {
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

        // Turn 1: Red active at Bottom-Left, Yellow waiting at Top-Right
        composeTestRule.onNode(
            hasTestTag("local_active_dice_panel") and hasAnyAncestor(hasTestTag("corner_slot_bottom_left"))
        ).assertIsDisplayed()
        composeTestRule.onNode(
            hasTestTag("dice_area_red") and hasAnyAncestor(hasTestTag("corner_slot_bottom_left"))
        ).assertIsDisplayed()
        composeTestRule.onNode(
            hasTestTag("dice_area_yellow") and hasAnyAncestor(hasTestTag("corner_slot_top_right"))
        ).assertIsDisplayed()
        composeTestRule.onNodeWithTag("dice_button").assertIsDisplayed().assertIsEnabled()
        composeTestRule.onNodeWithTag("roll_dice_button").assertDoesNotExist()

        val boardBoundsRedTurn = composeTestRule.onNodeWithTag("ludo_board_canvas")
            .fetchSemanticsNode().boundsInRoot
        val redPanelBounds = composeTestRule.onNodeWithTag("local_active_dice_panel")
            .fetchSemanticsNode().boundsInRoot

        // Turn 2: Yellow active at Top-Right
        composeTestRule.runOnUiThread {
            currentState = baseGame.copy(currentPlayerIndex = 1, diceValue = 4, turnCount = 2)
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNode(
            hasTestTag("local_active_dice_panel") and hasAnyAncestor(hasTestTag("corner_slot_top_right"))
        ).assertIsDisplayed()
        val boardBoundsYellowTurn = composeTestRule.onNodeWithTag("ludo_board_canvas")
            .fetchSemanticsNode().boundsInRoot
        val yellowPanelBounds = composeTestRule.onNodeWithTag("local_active_dice_panel")
            .fetchSemanticsNode().boundsInRoot

        assertTrue(redPanelBounds.top >= boardBoundsRedTurn.bottom - 8f)
        assertTrue(yellowPanelBounds.bottom <= boardBoundsYellowTurn.top + 8f)
        assertTrue(abs(boardBoundsRedTurn.left - boardBoundsYellowTurn.left) <= 1f)
        assertTrue(abs(boardBoundsRedTurn.top - boardBoundsYellowTurn.top) <= 1f)
        assertTrue(abs(boardBoundsRedTurn.right - boardBoundsYellowTurn.right) <= 1f)
        assertTrue(abs(boardBoundsRedTurn.bottom - boardBoundsYellowTurn.bottom) <= 1f)
    }

    @Test
    fun `three player mode anchors Red Bottom-Left, Green Top-Left, and Yellow Top-Right`() {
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

        composeTestRule.onNode(
            hasTestTag("local_active_dice_panel") and hasAnyAncestor(hasTestTag("corner_slot_bottom_left"))
        ).assertIsDisplayed()
        composeTestRule.onNode(
            hasTestTag("dice_area_green") and hasAnyAncestor(hasTestTag("corner_slot_top_left"))
        ).assertIsDisplayed()
        composeTestRule.onNode(
            hasTestTag("dice_area_yellow") and hasAnyAncestor(hasTestTag("corner_slot_top_right"))
        ).assertIsDisplayed()
        val greenBounds = composeTestRule.onNodeWithTag("dice_area_green").fetchSemanticsNode().boundsInRoot
        val yellowBounds = composeTestRule.onNodeWithTag("dice_area_yellow").fetchSemanticsNode().boundsInRoot
        assertTrue(greenBounds.right < yellowBounds.left)

        composeTestRule.runOnUiThread {
            currentState = threePlayerGame.copy(currentPlayerIndex = 1, turnCount = 2)
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNode(
            hasTestTag("local_active_dice_panel") and hasAnyAncestor(hasTestTag("corner_slot_top_left"))
        ).assertIsDisplayed()

        composeTestRule.runOnUiThread {
            currentState = threePlayerGame.copy(currentPlayerIndex = 2, turnCount = 3)
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNode(
            hasTestTag("local_active_dice_panel") and hasAnyAncestor(hasTestTag("corner_slot_top_right"))
        ).assertIsDisplayed()
    }

    @Test
    fun `four player mode aligns all four independent dice areas to board-consistent corners`() {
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

        // Green Top-Left, Yellow Top-Right, Red Bottom-Left, Blue Bottom-Right
        val greenBounds = composeTestRule.onNode(
            hasTestTag("dice_area_green") and hasAnyAncestor(hasTestTag("corner_slot_top_left"))
        ).assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        val yellowBounds = composeTestRule.onNode(
            hasTestTag("dice_area_yellow") and hasAnyAncestor(hasTestTag("corner_slot_top_right"))
        ).assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        val redBounds = composeTestRule.onNode(
            hasTestTag("dice_area_red") and hasAnyAncestor(hasTestTag("corner_slot_bottom_left"))
        ).assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        val blueBounds = composeTestRule.onNode(
            hasTestTag("dice_area_blue") and hasAnyAncestor(hasTestTag("corner_slot_bottom_right"))
        ).assertIsDisplayed().fetchSemanticsNode().boundsInRoot

        val boardBounds = composeTestRule.onNodeWithTag("ludo_board_canvas")
            .getBoundsInRoot()
        val greenDp = composeTestRule.onNodeWithTag("dice_area_green").getBoundsInRoot()
        val yellowDp = composeTestRule.onNodeWithTag("dice_area_yellow").getBoundsInRoot()
        val redDp = composeTestRule.onNodeWithTag("dice_area_red").getBoundsInRoot()
        val blueDp = composeTestRule.onNodeWithTag("dice_area_blue").getBoundsInRoot()

        assertTrue("Green gap should be balanced (16-26dp), got ${boardBounds.top - greenDp.bottom}", (boardBounds.top - greenDp.bottom).value in 16f..26f)
        assertTrue("Yellow gap should be balanced (16-26dp), got ${boardBounds.top - yellowDp.bottom}", (boardBounds.top - yellowDp.bottom).value in 16f..26f)
        assertTrue("Red gap should be balanced (16-26dp), got ${redDp.top - boardBounds.bottom}", (redDp.top - boardBounds.bottom).value in 16f..26f)
        assertTrue("Blue gap should be balanced (16-26dp), got ${blueDp.top - boardBounds.bottom}", (blueDp.top - boardBounds.bottom).value in 16f..26f)

        assertTrue(greenBounds.right < yellowBounds.left)
        assertTrue(redBounds.right < blueBounds.left)
        assertTrue(greenBounds.bottom < redBounds.top)
        assertTrue(yellowBounds.bottom < blueBounds.top)

        // Confirm active panel follows each turn into its exact corner
        composeTestRule.runOnUiThread { currentState = fourPlayerGame.copy(currentPlayerIndex = 1) } // Green -> TL
        composeTestRule.waitForIdle()
        composeTestRule.onNode(
            hasTestTag("local_active_dice_panel") and hasAnyAncestor(hasTestTag("corner_slot_top_left"))
        ).assertIsDisplayed()

        composeTestRule.runOnUiThread { currentState = fourPlayerGame.copy(currentPlayerIndex = 2) } // Yellow -> TR
        composeTestRule.waitForIdle()
        composeTestRule.onNode(
            hasTestTag("local_active_dice_panel") and hasAnyAncestor(hasTestTag("corner_slot_top_right"))
        ).assertIsDisplayed()

        composeTestRule.runOnUiThread { currentState = fourPlayerGame.copy(currentPlayerIndex = 3) } // Blue -> BR
        composeTestRule.waitForIdle()
        composeTestRule.onNode(
            hasTestTag("local_active_dice_panel") and hasAnyAncestor(hasTestTag("corner_slot_bottom_right"))
        ).assertIsDisplayed()

        // Local Multiplayer Home Areas display Player 1..4 inside corresponding bases and zero Computer labels
        composeTestRule.onNode(
            hasText("Player 1") and hasAnyAncestor(hasTestTag("home_area_label_red"))
        ).assertIsDisplayed()
        composeTestRule.onNode(
            hasText("Player 2") and hasAnyAncestor(hasTestTag("home_area_label_green"))
        ).assertIsDisplayed()
        composeTestRule.onNode(
            hasText("Player 3") and hasAnyAncestor(hasTestTag("home_area_label_yellow"))
        ).assertIsDisplayed()
        composeTestRule.onNode(
            hasText("Player 4") and hasAnyAncestor(hasTestTag("home_area_label_blue"))
        ).assertIsDisplayed()
        assertEquals(
            0,
            composeTestRule.onAllNodes(
                hasText("Computer", substring = true, ignoreCase = true)
            ).fetchSemanticsNodes().size
        )
    }

    @Test
    @Config(sdk = [36], qualifiers = "w840dp-h480dp-land")
    fun `expanded landscape layout places dice panel inside each requested player corner pane`() {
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

        val boardBounds = composeTestRule.onNodeWithTag("ludo_board_canvas").getBoundsInRoot()
        val greenDp = composeTestRule.onNodeWithTag("dice_area_green").getBoundsInRoot()
        val yellowDp = composeTestRule.onNodeWithTag("dice_area_yellow").getBoundsInRoot()
        val redDp = composeTestRule.onNodeWithTag("dice_area_red").getBoundsInRoot()
        val blueDp = composeTestRule.onNodeWithTag("dice_area_blue").getBoundsInRoot()

        assertTrue("Landscape Green gap should be balanced (14-26dp), got ${boardBounds.left - greenDp.right}", (boardBounds.left - greenDp.right).value in 14f..26f)
        assertTrue("Landscape Red gap should be balanced (14-26dp), got ${boardBounds.left - redDp.right}", (boardBounds.left - redDp.right).value in 14f..26f)
        assertTrue("Landscape Yellow gap should be balanced (14-26dp), got ${yellowDp.left - boardBounds.right}", (yellowDp.left - boardBounds.right).value in 14f..26f)
        assertTrue("Landscape Blue gap should be balanced (14-26dp), got ${blueDp.left - boardBounds.right}", (blueDp.left - boardBounds.right).value in 14f..26f)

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
    fun `rolling dice and moving token preserves dice value and switches corner panel cleanly`() {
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

        // 1. Red rolls 6 -> AWAITING_TOKEN_SELECTION at Bottom-Left corner
        val rollSixEval = LudoRulesEngine.evaluateDiceRoll(initial, 6) as DiceEvaluation.ValidMovesAvailable
        composeTestRule.runOnUiThread {
            uiState = MatchUiState(gameState = rollSixEval.nextState, rollingFacePreview = 6)
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNode(
            hasTestTag("local_active_dice_panel") and hasAnyAncestor(hasTestTag("corner_slot_bottom_left"))
        ).assertIsDisplayed()
        composeTestRule.onNodeWithTag("dice_button").assertIsDisplayed().assertIsNotEnabled()

        // 2. Red deploys token 0 -> bonus turn stays on Red at Bottom-Left
        val deployedRed = LudoRulesEngine.executeMove(rollSixEval.nextState, 0).nextState
        composeTestRule.runOnUiThread {
            uiState = MatchUiState(gameState = deployedRed, rollingFacePreview = deployedRed.diceValue)
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNode(
            hasTestTag("local_active_dice_panel") and hasAnyAncestor(hasTestTag("corner_slot_bottom_left"))
        ).assertIsDisplayed()
        composeTestRule.onNodeWithTag("dice_button").assertIsDisplayed().assertIsEnabled()

        // 3. Red rolls 3 and moves token 0 -> turn switches to Yellow at Top-Right
        val rollThreeEval = LudoRulesEngine.evaluateDiceRoll(deployedRed, 3) as DiceEvaluation.ValidMovesAvailable
        val afterRedMove = LudoRulesEngine.executeMove(rollThreeEval.nextState, 0).nextState
        composeTestRule.runOnUiThread {
            uiState = MatchUiState(gameState = afterRedMove, rollingFacePreview = afterRedMove.diceValue)
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNode(
            hasTestTag("local_active_dice_panel") and hasAnyAncestor(hasTestTag("corner_slot_top_right"))
        ).assertIsDisplayed()
        composeTestRule.onNodeWithTag("dice_button").assertIsDisplayed().assertIsEnabled()
    }
}
