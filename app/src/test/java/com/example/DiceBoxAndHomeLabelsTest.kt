package com.example

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.dp
import com.example.game.AiDifficulty
import com.example.game.GameSettings
import com.example.game.LudoRulesEngine
import com.example.game.PlayerColor
import com.example.game.TurnPhase
import com.example.ui.screens.GameScreen
import com.example.ui.theme.LudoMaster3DTheme
import com.example.viewmodel.MatchUiState
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TestRule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h891dp")
class DiceBoxAndHomeLabelsTest {

    @get:Rule
    val timeoutRule: TestRule = MainThreadTimeoutRule(45)

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `all four dice display boxes keep identical fixed size during rolling and faces 1 to 6`() {
        val baseGame = LudoRulesEngine.createNewGame(4, PlayerColor.RED, AiDifficulty.MEDIUM)
        var uiState by mutableStateOf(MatchUiState(gameState = baseGame))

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

        val boxTags = listOf(
            "dice_display_box_red",
            "dice_display_box_blue",
            "dice_display_box_green",
            "dice_display_box_yellow"
        )
        val initialBoxSizes = boxTags.associateWith { tag ->
            val b = composeTestRule.onNodeWithTag(tag).getBoundsInRoot()
            (b.right - b.left).value to (b.bottom - b.top).value
        }
        val redCardInitial = composeTestRule.onNodeWithTag("dice_panel_card_red").getBoundsInRoot()
        val initialRedCardW = (redCardInitial.right - redCardInitial.left).value
        val initialRedCardH = (redCardInitial.bottom - redCardInitial.top).value

        // All 4 dice display boxes must have identical fixed width & height
        val refSize = initialBoxSizes.getValue("dice_display_box_red")
        initialBoxSizes.forEach { (tag, size) ->
            assertTrue("$tag width ${size.first} must match ${refSize.first}", abs(size.first - refSize.first) <= 0.5f)
            assertTrue("$tag height ${size.second} must match ${refSize.second}", abs(size.second - refSize.second) <= 0.5f)
            assertTrue("$tag must be square", abs(size.first - size.second) <= 0.5f)
        }

        // Test rolling frames + every face 1..6 + bonus/pick token phase changes
        for (face in 1..6) {
            composeTestRule.runOnUiThread {
                uiState = MatchUiState(
                    gameState = baseGame.copy(
                        currentPlayerIndex = 0,
                        diceValue = face,
                        turnPhase = TurnPhase.ROLLING_DICE
                    ),
                    isDiceRolling = true,
                    rollId = face.toLong(),
                    activeRollResult = face,
                    activeRollOwnerColor = PlayerColor.RED,
                    rollingFacePreview = face,
                    playerDiceValues = mapOf(
                        PlayerColor.RED to face,
                        PlayerColor.BLUE to face,
                        PlayerColor.YELLOW to face,
                        PlayerColor.GREEN to face
                    )
                )
            }
            composeTestRule.waitForIdle()
            boxTags.forEach { tag ->
                val b = composeTestRule.onNodeWithTag(tag).getBoundsInRoot()
                val w = (b.right - b.left).value
                val h = (b.bottom - b.top).value
                assertTrue("Rolling face $face resized $tag width: $w vs ${refSize.first}", abs(w - refSize.first) <= 0.5f)
                assertTrue("Rolling face $face resized $tag height: $h vs ${refSize.second}", abs(h - refSize.second) <= 0.5f)
            }

            // Locked token-selection phase with longer status text ("Pick a Token")
            composeTestRule.runOnUiThread {
                uiState = MatchUiState(
                    gameState = baseGame.copy(
                        currentPlayerIndex = 0,
                        diceValue = face,
                        consecutiveSixes = if (face == 6) 1 else 0,
                        turnPhase = TurnPhase.AWAITING_TOKEN_SELECTION
                    ),
                    isDiceRolling = false,
                    rollId = face.toLong(),
                    activeRollResult = face,
                    activeRollOwnerColor = PlayerColor.RED,
                    isFinalFaceLocked = true,
                    rollingFacePreview = face,
                    playerDiceValues = mapOf(
                        PlayerColor.RED to face,
                        PlayerColor.BLUE to ((face % 6) + 1),
                        PlayerColor.YELLOW to (((face + 1) % 6) + 1),
                        PlayerColor.GREEN to (((face + 2) % 6) + 1)
                    )
                )
            }
            composeTestRule.waitForIdle()
            boxTags.forEach { tag ->
                val b = composeTestRule.onNodeWithTag(tag).getBoundsInRoot()
                val w = (b.right - b.left).value
                val h = (b.bottom - b.top).value
                assertTrue("Face $face resized $tag width: $w vs ${refSize.first}", abs(w - refSize.first) <= 0.5f)
                assertTrue("Face $face resized $tag height: $h vs ${refSize.second}", abs(h - refSize.second) <= 0.5f)
            }
            val redCardAfter = composeTestRule.onNodeWithTag("dice_panel_card_red").getBoundsInRoot()
            assertTrue(
                "Red card width shifted on face $face: ${(redCardAfter.right - redCardAfter.left).value} vs $initialRedCardW",
                abs((redCardAfter.right - redCardAfter.left).value - initialRedCardW) <= 0.5f
            )
            assertTrue(
                "Red card height shifted on face $face: ${(redCardAfter.bottom - redCardAfter.top).value} vs $initialRedCardH",
                abs((redCardAfter.bottom - redCardAfter.top).value - initialRedCardH) <= 0.5f
            )
            assertTrue(
                "Red card shifted horizontally on face $face: ${redCardAfter.left.value} vs ${redCardInitial.left.value}",
                abs(redCardAfter.left.value - redCardInitial.left.value) <= 0.5f
            )
        }
    }

    @Test
    fun `home areas show Computer 1, 2, 3 inside Green, Yellow, Blue and none inside Red`() {
        val game = LudoRulesEngine.createNewGame(4, PlayerColor.RED, AiDifficulty.MEDIUM)
        composeTestRule.setContent {
            LudoMaster3DTheme {
                GameScreen(
                    uiState = MatchUiState(gameState = game),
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

        val board = composeTestRule.onNodeWithTag("ludo_board_canvas").getBoundsInRoot()
        val midX = (board.left + board.right) / 2f
        val midY = (board.top + board.bottom) / 2f

        val greenLabel = composeTestRule.onNode(
            hasText("Computer 1") and hasAnyAncestor(hasTestTag("home_area_label_green"))
        ).assertIsDisplayed().getBoundsInRoot()
        val yellowLabel = composeTestRule.onNode(
            hasText("Computer 2") and hasAnyAncestor(hasTestTag("home_area_label_yellow"))
        ).assertIsDisplayed().getBoundsInRoot()
        val blueLabel = composeTestRule.onNode(
            hasText("Computer 3") and hasAnyAncestor(hasTestTag("home_area_label_blue"))
        ).assertIsDisplayed().getBoundsInRoot()
        val redLabel = composeTestRule.onNode(
            hasText("You") and hasAnyAncestor(hasTestTag("home_area_label_red"))
        ).assertIsDisplayed().getBoundsInRoot()

        // No Computer label inside Red (bottom-left human home area)
        assertEquals(
            0,
            composeTestRule.onAllNodes(
                hasText("Computer", substring = true, ignoreCase = true) and
                    hasAnyAncestor(hasTestTag("home_area_label_red"))
            ).fetchSemanticsNodes().size
        )
        composeTestRule.onNode(
            hasText("You") and hasAnyAncestor(hasTestTag("dice_area_red"))
        ).assertDoesNotExist()
        listOf("dice_area_red", "dice_area_green", "dice_area_yellow", "dice_area_blue").forEach { areaTag ->
            listOf("Computer 1", "Computer 2", "Computer 3", "You", "Wait").forEach { forbidden ->
                assertEquals(
                    "Dice box $areaTag must not contain '$forbidden'",
                    0,
                    composeTestRule.onAllNodes(
                        hasText(forbidden, substring = true, ignoreCase = true) and
                            hasAnyAncestor(hasTestTag(areaTag))
                    ).fetchSemanticsNodes().size
                )
            }
        }
        assertEquals(0, composeTestRule.onAllNodesWithTag("roll_dice_button").fetchSemanticsNodes().size)

        // Verify exact quadrant containment, top/bottom band placement & non-clipping inside the board
        val greenBaseMidY = board.top + (board.bottom - board.top) * (3f / 15f)
        val yellowBaseMidY = board.top + (board.bottom - board.top) * (3f / 15f)
        val blueBaseMidY = board.top + (board.bottom - board.top) * (12f / 15f)
        val redBaseMidY = board.top + (board.bottom - board.top) * (12f / 15f)
        assertTrue("Computer 1 must be in top band of top-left Green base", greenLabel.left >= board.left && greenLabel.right < midX && greenLabel.top >= board.top && greenLabel.bottom < greenBaseMidY)
        assertTrue("Computer 2 must be in top band of top-right Yellow base", yellowLabel.left > midX && yellowLabel.right <= board.right && yellowLabel.top >= board.top && yellowLabel.bottom < yellowBaseMidY)
        assertTrue("Computer 3 must be in bottom band of bottom-right Blue base", blueLabel.left > midX && blueLabel.right <= board.right && blueLabel.top > blueBaseMidY && blueLabel.bottom <= board.bottom)
        assertTrue("You must be in bottom band of bottom-left Red base", redLabel.left >= board.left && redLabel.right < midX && redLabel.top > redBaseMidY && redLabel.bottom <= board.bottom)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w320dp-h640dp")
    fun `compact phone keeps computer home labels inside board and dice boxes uniformly sized`() {
        val game = LudoRulesEngine.createNewGame(4, PlayerColor.RED, AiDifficulty.MEDIUM)
        composeTestRule.setContent {
            LudoMaster3DTheme {
                GameScreen(
                    uiState = MatchUiState(gameState = game),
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

        composeTestRule.onNode(hasText("Computer 1") and hasAnyAncestor(hasTestTag("home_area_label_green"))).assertIsDisplayed()
        composeTestRule.onNode(hasText("Computer 2") and hasAnyAncestor(hasTestTag("home_area_label_yellow"))).assertIsDisplayed()
        composeTestRule.onNode(hasText("Computer 3") and hasAnyAncestor(hasTestTag("home_area_label_blue"))).assertIsDisplayed()
        composeTestRule.onNode(hasText("You") and hasAnyAncestor(hasTestTag("home_area_label_red"))).assertIsDisplayed()
        val board = composeTestRule.onNodeWithTag("ludo_board_canvas").getBoundsInRoot()
        listOf("home_area_label_green", "home_area_label_yellow", "home_area_label_blue", "home_area_label_red").forEach { tag ->
            val b = composeTestRule.onNodeWithTag(tag).getBoundsInRoot()
            assertTrue("$tag clipped horizontally on compact screen", b.left >= board.left && b.right <= board.right)
            assertTrue("$tag clipped vertically on compact screen", b.top >= board.top && b.bottom <= board.bottom)
        }
        val redBox = composeTestRule.onNodeWithTag("dice_display_box_red").getBoundsInRoot()
        val greenBox = composeTestRule.onNodeWithTag("dice_display_box_green").getBoundsInRoot()
        assertTrue(abs((redBox.right - redBox.left).value - (greenBox.right - greenBox.left).value) <= 0.5f)
        assertTrue(abs((redBox.bottom - redBox.top).value - (greenBox.bottom - greenBox.top).value) <= 0.5f)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w840dp-h480dp-land")
    fun `landscape wide screen keeps computer labels inside home areas without overlap`() {
        val game = LudoRulesEngine.createNewGame(4, PlayerColor.RED, AiDifficulty.MEDIUM)
        composeTestRule.setContent {
            LudoMaster3DTheme {
                GameScreen(
                    uiState = MatchUiState(gameState = game),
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

        val board = composeTestRule.onNodeWithTag("ludo_board_canvas").getBoundsInRoot()
        listOf(
            "home_area_label_green" to "Computer 1",
            "home_area_label_yellow" to "Computer 2",
            "home_area_label_blue" to "Computer 3",
            "home_area_label_red" to "You"
        ).forEach { (tag, text) ->
            val b = composeTestRule.onNode(hasText(text) and hasAnyAncestor(hasTestTag(tag)))
                .assertIsDisplayed()
                .getBoundsInRoot()
            assertTrue("$tag must remain inside board", b.left >= board.left && b.right <= board.right && b.top >= board.top && b.bottom <= board.bottom)
        }
        assertEquals(
            0,
            composeTestRule.onAllNodes(
                hasText("Computer", substring = true, ignoreCase = true) and
                    hasAnyAncestor(hasTestTag("home_area_label_red"))
            ).fetchSemanticsNodes().size
        )
    }

    @Test
    fun `full turn sequence Red Blue Yellow Green Red shows dice only for active player`() {
        val baseGame = LudoRulesEngine.createNewGame(4, PlayerColor.RED, AiDifficulty.MEDIUM)
        var uiState by mutableStateOf(MatchUiState(gameState = baseGame))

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

        val cycle = listOf(
            0 to (PlayerColor.RED to "dice_button"),
            1 to (PlayerColor.BLUE to "dice_blue"),
            2 to (PlayerColor.YELLOW to "dice_yellow"),
            3 to (PlayerColor.GREEN to "dice_green"),
            0 to (PlayerColor.RED to "dice_button")
        )
        val allDiceTags = listOf("dice_button", "dice_blue", "dice_yellow", "dice_green")

        cycle.forEach { (playerIndex, expected) ->
            val (activeColor, activeDiceTag) = expected
            composeTestRule.runOnUiThread {
                uiState = MatchUiState(
                    gameState = baseGame.copy(
                        currentPlayerIndex = playerIndex,
                        turnPhase = TurnPhase.AWAITING_ROLL
                    ),
                    playerDiceValues = mapOf(
                        PlayerColor.RED to 2,
                        PlayerColor.BLUE to 4,
                        PlayerColor.YELLOW to 5,
                        PlayerColor.GREEN to 3
                    )
                )
            }
            composeTestRule.waitForIdle()

            // Active dice MUST be displayed inside the matching color's Dice Display Box
            composeTestRule.onNode(
                hasTestTag(activeDiceTag) and
                    hasAnyAncestor(hasTestTag("dice_display_box_${activeColor.name.lowercase()}"))
            ).assertIsDisplayed()

            // All other 3 players' dice MUST be completely hidden
            allDiceTags.filter { it != activeDiceTag }.forEach { hiddenTag ->
                assertEquals(
                    "Inactive dice '$hiddenTag' must be hidden on $activeColor turn",
                    0,
                    composeTestRule.onAllNodesWithTag(hiddenTag).fetchSemanticsNodes().size
                )
            }

            // No extra Roll/Wait button or forbidden labels inside any Dice Display Box
            assertEquals(0, composeTestRule.onAllNodesWithTag("roll_dice_button").fetchSemanticsNodes().size)
            listOf("dice_area_red", "dice_area_blue", "dice_area_yellow", "dice_area_green").forEach { area ->
                listOf("Computer 1", "Computer 2", "Computer 3", "You", "Wait").forEach { forbidden ->
                    assertEquals(
                        "Found '$forbidden' inside $area on $activeColor turn",
                        0,
                        composeTestRule.onAllNodes(
                            hasText(forbidden, substring = true, ignoreCase = true) and
                                hasAnyAncestor(hasTestTag(area))
                        ).fetchSemanticsNodes().size
                    )
                }
            }
        }
    }
}
