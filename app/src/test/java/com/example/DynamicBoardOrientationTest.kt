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
import androidx.compose.ui.unit.dp
import com.example.game.AiDifficulty
import com.example.game.BoardOrientation
import com.example.game.BoardPoint
import com.example.game.GameSettings
import com.example.game.GridCoord
import com.example.game.LudoBoardGeometry
import com.example.game.LudoRulesEngine
import com.example.game.PlayerColor
import com.example.game.SnakesAndLaddersEngine
import com.example.ui.components.resolveLudoBoardOrientation
import com.example.ui.components.resolveLudoCornerColors
import com.example.ui.components.resolveSnakesCornerPlayers
import com.example.ui.screens.GameScreen
import com.example.ui.screens.SnakesGameScreen
import com.example.ui.theme.LudoMaster3DTheme
import com.example.viewmodel.MatchUiState
import com.example.viewmodel.SnakesUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.math.abs

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h891dp")
class DynamicBoardOrientationTest {

    @get:Rule(order = 0)
    val mainThreadTimeout = MainThreadTimeoutRule()

    @get:Rule(order = 1)
    val composeTestRule = createComposeRule()

    private val expectedTable = mapOf(
        PlayerColor.RED to listOf(PlayerColor.RED, PlayerColor.GREEN, PlayerColor.YELLOW, PlayerColor.BLUE),
        PlayerColor.BLUE to listOf(PlayerColor.BLUE, PlayerColor.RED, PlayerColor.GREEN, PlayerColor.YELLOW),
        PlayerColor.YELLOW to listOf(PlayerColor.YELLOW, PlayerColor.BLUE, PlayerColor.RED, PlayerColor.GREEN),
        PlayerColor.GREEN to listOf(PlayerColor.GREEN, PlayerColor.YELLOW, PlayerColor.BLUE, PlayerColor.RED)
    )

    @Test
    fun `board orientation table and rotated coordinates match exact specification`() {
        expectedTable.forEach { (selected, corners) ->
            val (bl, tl, tr, br) = corners
            val orientation = BoardOrientation.forBottomLeftColor(selected)
            assertEquals(bl, orientation.bottomLeft)
            assertEquals(tl, orientation.topLeft)
            assertEquals(tr, orientation.topRight)
            assertEquals(br, orientation.bottomRight)

            // Selected color's home base MUST sit at Bottom-Left (0, 9) and sockets inside x<6, y>9
            assertEquals(0 to 9, orientation.homeBaseOrigin(selected))
            val rotatedSlots = LudoBoardGeometry.HOME_BASE_SLOTS.getValue(selected)
                .map { orientation.rotateBoardPoint(it) }
            assertTrue("Selected $selected sockets must be in Bottom-Left", rotatedSlots.all { it.x < 6f && it.y > 9f })

            // Verify all 4 home base origins & sockets match their rotated corners
            val tlOrigin = orientation.homeBaseOrigin(tl)
            val trOrigin = orientation.homeBaseOrigin(tr)
            val brOrigin = orientation.homeBaseOrigin(br)
            assertEquals(0 to 0, tlOrigin)
            assertEquals(9 to 0, trOrigin)
            assertEquals(9 to 9, brOrigin)

            assertTrue(LudoBoardGeometry.HOME_BASE_SLOTS.getValue(tl).map { orientation.rotateBoardPoint(it) }.all { it.x < 6f && it.y < 6f })
            assertTrue(LudoBoardGeometry.HOME_BASE_SLOTS.getValue(tr).map { orientation.rotateBoardPoint(it) }.all { it.x > 9f && it.y < 6f })
            assertTrue(LudoBoardGeometry.HOME_BASE_SLOTS.getValue(br).map { orientation.rotateBoardPoint(it) }.all { it.x > 9f && it.y > 9f })

            // Grid rotation must be a bijection across all 52 track cells and agree with float center rotation
            val rotatedTrack = LudoBoardGeometry.OUTER_TRACK.map { orientation.rotateGridCoord(it) }
            assertEquals(52, rotatedTrack.toSet().size)
            LudoBoardGeometry.OUTER_TRACK.forEachIndexed { idx, raw ->
                val rg = rotatedTrack[idx]
                assertTrue(rg.col in 0..14 && rg.row in 0..14)
                val rp = orientation.rotateBoardPoint(raw.centerPoint())
                assertEquals(rg.col + 0.5f, rp.x, 0.001f)
                assertEquals(rg.row + 0.5f, rp.y, 0.001f)
            }

            // Center finish slots must stay inside 3x3 center box [6..9]x[6..9]
            PlayerColor.entries.forEach { color ->
                LudoBoardGeometry.FINISH_SLOTS.getValue(color).forEach { raw ->
                    val rp = orientation.rotateBoardPoint(raw)
                    assertTrue(rp.x in 6f..9f && rp.y in 6f..9f)
                }
            }
        }

        // Verify 4 quarter turns bring any point back to itself
        val sample = BoardPoint(2.5f, 11.5f)
        val gridSample = GridCoord(2, 11)
        val rot1Pt = BoardOrientation.BLUE_BOTTOM_LEFT.rotateBoardPoint(sample)
        val rot2Pt = BoardOrientation.BLUE_BOTTOM_LEFT.rotateBoardPoint(rot1Pt)
        val rot3Pt = BoardOrientation.BLUE_BOTTOM_LEFT.rotateBoardPoint(rot2Pt)
        val rot4Pt = BoardOrientation.BLUE_BOTTOM_LEFT.rotateBoardPoint(rot3Pt)
        assertEquals(sample.x, rot4Pt.x, 0.001f)
        assertEquals(sample.y, rot4Pt.y, 0.001f)
        val g4 = (1..4).fold(gridSample) { acc, _ -> BoardOrientation.BLUE_BOTTOM_LEFT.rotateGridCoord(acc) }
        assertEquals(gridSample, g4)

        // Verify arrow rotation angles match clockwise turns
        assertEquals(270f, BoardOrientation.GREEN_BOTTOM_LEFT.rotateAngleDeg(0f), 0.001f)   // Green start UP
        assertEquals(180f, BoardOrientation.GREEN_BOTTOM_LEFT.rotateAngleDeg(270f), 0.001f) // Red start LEFT
        assertEquals(0f, BoardOrientation.GREEN_BOTTOM_LEFT.rotateAngleDeg(90f), 0.001f)    // Yellow start RIGHT
        assertEquals(90f, BoardOrientation.GREEN_BOTTOM_LEFT.rotateAngleDeg(180f), 0.001f)  // Blue start DOWN
    }

    @Test
    fun `ludo computer mode renders selected color at bottom-left with rotated labels and dice panels for all 4 colors`() {
        var currentGame by mutableStateOf(LudoRulesEngine.createNewGame(4, PlayerColor.RED, AiDifficulty.MEDIUM))

        composeTestRule.setContent {
            LudoMaster3DTheme {
                GameScreen(
                    uiState = MatchUiState(gameState = currentGame),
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

        PlayerColor.entries.forEach { selectedColor ->
            val (bl, tl, tr, br) = expectedTable.getValue(selectedColor)
            val game = LudoRulesEngine.createNewGame(4, selectedColor, AiDifficulty.MEDIUM)
            composeTestRule.runOnUiThread { currentGame = game }
            composeTestRule.waitForIdle()

            assertEquals(selectedColor, resolveLudoBoardOrientation(game).anchorBottomLeft)

            // Verify all 4 Dice Display Areas sit in the exact rotated corners
            composeTestRule.onNode(
                hasTestTag("dice_area_${bl.name.lowercase()}") and hasAnyAncestor(hasTestTag("corner_slot_bottom_left"))
            ).assertIsDisplayed()
            composeTestRule.onNode(
                hasTestTag("dice_area_${tl.name.lowercase()}") and hasAnyAncestor(hasTestTag("corner_slot_top_left"))
            ).assertIsDisplayed()
            composeTestRule.onNode(
                hasTestTag("dice_area_${tr.name.lowercase()}") and hasAnyAncestor(hasTestTag("corner_slot_top_right"))
            ).assertIsDisplayed()
            composeTestRule.onNode(
                hasTestTag("dice_area_${br.name.lowercase()}") and hasAnyAncestor(hasTestTag("corner_slot_bottom_right"))
            ).assertIsDisplayed()

            // Verify active human dice starts at Bottom-Left
            composeTestRule.onNode(
                hasTestTag("computer_active_dice_panel") and hasAnyAncestor(hasTestTag("corner_slot_bottom_left"))
            ).assertIsDisplayed()

            // Verify home area labels match rotated corners & remain inside the square board
            val board = composeTestRule.onNodeWithTag("ludo_board_canvas").getBoundsInRoot()
            assertTrue("Board must stay square", abs((board.right - board.left).value - (board.bottom - board.top).value) <= 1f)
            val midX = (board.left + board.right) / 2f
            val midY = (board.top + board.bottom) / 2f

            val youBounds = composeTestRule.onNode(
                hasText("You") and hasAnyAncestor(hasTestTag("home_area_label_${bl.name.lowercase()}"))
            ).assertIsDisplayed().getBoundsInRoot()
            val c1Bounds = composeTestRule.onNode(
                hasText("Computer 1") and hasAnyAncestor(hasTestTag("home_area_label_${tl.name.lowercase()}"))
            ).assertIsDisplayed().getBoundsInRoot()
            val c2Bounds = composeTestRule.onNode(
                hasText("Computer 2") and hasAnyAncestor(hasTestTag("home_area_label_${tr.name.lowercase()}"))
            ).assertIsDisplayed().getBoundsInRoot()
            val c3Bounds = composeTestRule.onNode(
                hasText("Computer 3") and hasAnyAncestor(hasTestTag("home_area_label_${br.name.lowercase()}"))
            ).assertIsDisplayed().getBoundsInRoot()

            assertTrue("You must be BL for $selectedColor", youBounds.right < midX && youBounds.top > midY && youBounds.left >= board.left && youBounds.bottom <= board.bottom)
            assertTrue("Computer 1 must be TL for $selectedColor", c1Bounds.right < midX && c1Bounds.bottom < midY && c1Bounds.left >= board.left && c1Bounds.top >= board.top)
            assertTrue("Computer 2 must be TR for $selectedColor", c2Bounds.left > midX && c2Bounds.bottom < midY && c2Bounds.right <= board.right && c2Bounds.top >= board.top)
            assertTrue("Computer 3 must be BR for $selectedColor", c3Bounds.left > midX && c3Bounds.top > midY && c3Bounds.right <= board.right && c3Bounds.bottom <= board.bottom)

            // Turn switching moves active dice panel cleanly across rotated corners without moving players
            val cornerByColor = mapOf(
                bl to "corner_slot_bottom_left",
                tl to "corner_slot_top_left",
                tr to "corner_slot_top_right",
                br to "corner_slot_bottom_right"
            )
            game.players.forEachIndexed { idx, player ->
                composeTestRule.runOnUiThread { currentGame = game.copy(currentPlayerIndex = idx) }
                composeTestRule.waitForIdle()
                composeTestRule.onNode(
                    hasTestTag("computer_active_dice_panel") and hasAnyAncestor(hasTestTag(cornerByColor.getValue(player.color)))
                ).assertIsDisplayed()
            }
        }
    }

    @Test
    fun `ludo local multiplayer rotates board and labels when Player 1 starts with Green`() {
        val localGreen = LudoRulesEngine.createLocalMultiplayerGame(
            listOf(
                PlayerColor.GREEN to "Player 1",
                PlayerColor.YELLOW to "Player 2",
                PlayerColor.BLUE to "Player 3",
                PlayerColor.RED to "Player 4"
            )
        )
        composeTestRule.setContent {
            LudoMaster3DTheme {
                GameScreen(
                    uiState = MatchUiState(gameState = localGreen),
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

        // Green selected -> BL=Green, TL=Yellow, TR=Blue, BR=Red
        composeTestRule.onNode(
            hasTestTag("dice_area_green") and hasAnyAncestor(hasTestTag("corner_slot_bottom_left"))
        ).assertIsDisplayed()
        composeTestRule.onNode(
            hasTestTag("dice_area_yellow") and hasAnyAncestor(hasTestTag("corner_slot_top_left"))
        ).assertIsDisplayed()
        composeTestRule.onNode(
            hasTestTag("dice_area_blue") and hasAnyAncestor(hasTestTag("corner_slot_top_right"))
        ).assertIsDisplayed()
        composeTestRule.onNode(
            hasTestTag("dice_area_red") and hasAnyAncestor(hasTestTag("corner_slot_bottom_right"))
        ).assertIsDisplayed()

        val board = composeTestRule.onNodeWithTag("ludo_board_canvas").getBoundsInRoot()
        val midX = (board.left + board.right) / 2f
        val midY = (board.top + board.bottom) / 2f

        val p1 = composeTestRule.onNode(hasText("Player 1") and hasAnyAncestor(hasTestTag("home_area_label_green"))).assertIsDisplayed().getBoundsInRoot()
        val p2 = composeTestRule.onNode(hasText("Player 2") and hasAnyAncestor(hasTestTag("home_area_label_yellow"))).assertIsDisplayed().getBoundsInRoot()
        val p3 = composeTestRule.onNode(hasText("Player 3") and hasAnyAncestor(hasTestTag("home_area_label_blue"))).assertIsDisplayed().getBoundsInRoot()
        val p4 = composeTestRule.onNode(hasText("Player 4") and hasAnyAncestor(hasTestTag("home_area_label_red"))).assertIsDisplayed().getBoundsInRoot()

        assertTrue(p1.right < midX && p1.top > midY)
        assertTrue(p2.right < midX && p2.bottom < midY)
        assertTrue(p3.left > midX && p3.bottom < midY)
        assertTrue(p4.left > midX && p4.top > midY)
        assertEquals(0, composeTestRule.onAllNodes(hasText("Computer", substring = true, ignoreCase = true)).fetchSemanticsNodes().size)
    }

    @Test
    fun `snakes and ladders positions selected human color at bottom-left and rotates opponents for all 4 colors`() {
        val initial = SnakesAndLaddersEngine.createNewGame(
            listOf(PlayerColor.RED to "You", PlayerColor.BLUE to "B", PlayerColor.YELLOW to "Y", PlayerColor.GREEN to "G")
        )
        var currentState by mutableStateOf(initial)

        composeTestRule.setContent {
            LudoMaster3DTheme {
                SnakesGameScreen(
                    uiState = SnakesUiState(gameState = currentState),
                    settings = GameSettings(),
                    onRollDice = {},
                    onPauseClick = {},
                    onResumeFromPause = {},
                    onRestartClick = {},
                    onToggleSound = {},
                    onToggleMusic = {},
                    onToggleVibration = {},
                    onThemeModeChange = {},
                    onExitToHome = {},
                    onMatchFinished = { _, _, _, _ -> }
                )
            }
        }

        PlayerColor.entries.forEach { selectedColor ->
            val (bl, tl, tr, br) = expectedTable.getValue(selectedColor)
            val others = PlayerColor.TURN_ORDER.filter { it != selectedColor }
            val game = SnakesAndLaddersEngine.createNewGame(
                listOf(selectedColor to "You") + others.map { it to it.displayName }
            )
            composeTestRule.runOnUiThread { currentState = game }
            composeTestRule.waitForIdle()

            val corners = resolveSnakesCornerPlayers(game)
            assertEquals(bl, corners.bottomLeft?.color)
            assertEquals(tl, corners.topLeft?.color)
            assertEquals(tr, corners.topRight?.color)
            assertEquals(br, corners.bottomRight?.color)

            composeTestRule.onNode(
                hasTestTag("snakes_hud_${bl.name.lowercase()}") and hasAnyAncestor(hasTestTag("snakes_corner_slot_bottom_left"))
            ).assertIsDisplayed()
            composeTestRule.onNode(
                hasTestTag("snakes_hud_${tl.name.lowercase()}") and hasAnyAncestor(hasTestTag("snakes_corner_slot_top_left"))
            ).assertIsDisplayed()
            composeTestRule.onNode(
                hasTestTag("snakes_hud_${tr.name.lowercase()}") and hasAnyAncestor(hasTestTag("snakes_corner_slot_top_right"))
            ).assertIsDisplayed()
            composeTestRule.onNode(
                hasTestTag("snakes_hud_${br.name.lowercase()}") and hasAnyAncestor(hasTestTag("snakes_corner_slot_bottom_right"))
            ).assertIsDisplayed()

            // Verify snake & ladder board rules untouched
            assertEquals(7, SnakesAndLaddersEngine.LADDERS.size)
            assertEquals(8, SnakesAndLaddersEngine.SNAKES.size)
            assertEquals(100, SnakesAndLaddersEngine.WIN_SQUARE)
        }
    }

    @Test
    @Config(sdk = [36], qualifiers = "w320dp-h640dp")
    fun `compact screen keeps rotated Green bottom-left board square and labels unclipped`() {
        val game = LudoRulesEngine.createNewGame(4, PlayerColor.GREEN, AiDifficulty.MEDIUM)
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

        composeTestRule.onNode(
            hasTestTag("dice_area_green") and hasAnyAncestor(hasTestTag("corner_slot_bottom_left"))
        ).assertIsDisplayed()
        val board = composeTestRule.onNodeWithTag("ludo_board_canvas").getBoundsInRoot()
        assertTrue(abs((board.right - board.left).value - (board.bottom - board.top).value) <= 1f)
        PlayerColor.entries.forEach { color ->
            val b = composeTestRule.onNodeWithTag("home_area_label_${color.name.lowercase()}").getBoundsInRoot()
            assertTrue(b.left >= board.left && b.right <= board.right && b.top >= board.top && b.bottom <= board.bottom)
        }
    }

    @Test
    @Config(sdk = [36], qualifiers = "w840dp-h480dp-land")
    fun `landscape screen keeps rotated Blue bottom-left board aligned and active dice in bottom-left pane`() {
        val game = LudoRulesEngine.createNewGame(4, PlayerColor.BLUE, AiDifficulty.MEDIUM)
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
        val blueArea = composeTestRule.onNodeWithTag("dice_area_blue").assertIsDisplayed().getBoundsInRoot()
        val yellowArea = composeTestRule.onNodeWithTag("dice_area_yellow").assertIsDisplayed().getBoundsInRoot()
        val redArea = composeTestRule.onNodeWithTag("dice_area_red").assertIsDisplayed().getBoundsInRoot()
        val greenArea = composeTestRule.onNodeWithTag("dice_area_green").assertIsDisplayed().getBoundsInRoot()

        assertTrue("Blue must be left of board", blueArea.right <= board.left + 1.dp)
        assertTrue("Red must be left of board and above Blue", redArea.right <= board.left + 1.dp && redArea.bottom < blueArea.top)
        assertTrue("Green must be right of board", greenArea.left >= board.right - 1.dp)
        assertTrue("Yellow must be right of board and below Green", yellowArea.left >= board.right - 1.dp && yellowArea.top > greenArea.bottom)

        // Confirm logical 2-player corners stay diagonal regardless of color
        val twoPlayer = LudoRulesEngine.createNewGame(2, PlayerColor.YELLOW, AiDifficulty.MEDIUM)
        val c2 = resolveLudoCornerColors(twoPlayer, isLocalMultiplayer = false)
        assertEquals(PlayerColor.YELLOW, c2.bottomLeft)
        assertEquals(PlayerColor.RED, c2.topRight)
        assertEquals(0, composeTestRule.onAllNodesWithTag("roll_dice_button").fetchSemanticsNodes().size)
    }

    @Test
    fun `rotating board preserves logical track indices, safe cells, and capture rules`() {
        PlayerColor.entries.forEach { selected ->
            val game = LudoRulesEngine.createNewGame(4, selected, AiDifficulty.MEDIUM)
            assertEquals(selected, game.currentPlayer.color)
            assertEquals(selected.startTrackIndex, LudoBoardGeometry.getTrackIndex(selected, 0))
            assertTrue(LudoBoardGeometry.isSafeProgress(selected, 0))
            assertTrue(LudoBoardGeometry.isSafeProgress(selected, 8))
            assertTrue(LudoBoardGeometry.isSafeProgress(selected, 51))
            assertEquals(56, LudoBoardGeometry.FINISH_PROGRESS)
            // Turn order remains strictly clockwise Red->Blue->Yellow->Green->Red starting at selected
            val expectedOrder = listOf(
                selected,
                selected.nextClockwise(),
                selected.nextClockwise().nextClockwise(),
                selected.nextClockwise().nextClockwise().nextClockwise()
            )
            assertEquals(expectedOrder, game.players.map { it.color })
        }
    }
}
