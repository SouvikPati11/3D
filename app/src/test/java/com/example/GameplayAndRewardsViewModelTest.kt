package com.example

import android.app.Application
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import com.example.ads.UnityAdsManager
import com.example.data.WalletTransactionResult
import com.example.game.PlayerColor
import com.example.game.SnakesTurnPhase
import com.example.viewmodel.LudoViewModel
import com.example.viewmodel.SnakesViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TestRule
import org.junit.rules.Timeout
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLooper
import java.util.concurrent.TimeUnit

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class GameplayAndRewardsViewModelTest {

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
        UnityAdsManager.skipSdkInitializationForTesting = false
    }

    @Test
    fun `snakes ViewModel auto-executes Computer turn and ignores manual Human roll during Bot turn`() {
        val app = ApplicationProviderCompat.app()
        val vm = ViewModelProvider(
            viewModelStore,
            ViewModelProvider.AndroidViewModelFactory.getInstance(app)
        )[SnakesViewModel::class.java]
        vm.diceRoller = { 3 }
        vm.startNewMatch(listOf(PlayerColor.RED to "You", PlayerColor.GREEN to "Bot 1"))

        assertTrue(vm.uiState.value.gameState!!.currentPlayer.isHuman)

        // Human clicks Roll -> rolls 3 -> enters 3s decision window -> confirms move -> passes to Green
        vm.onRollDice()
        val decisionDeadlineNs = System.nanoTime() + TimeUnit.SECONDS.toNanos(10)
        while (System.nanoTime() < decisionDeadlineNs && !vm.uiState.value.isAwaitingMoveDecision) {
            Thread.sleep(20)
            ShadowLooper.idleMainLooper(60, TimeUnit.MILLISECONDS)
        }
        assertTrue("Human roll must open the move decision window", vm.uiState.value.isAwaitingMoveDecision)
        vm.confirmPendingMove()

        var observedBotTurn = false
        val deadlineNs = System.nanoTime() + TimeUnit.SECONDS.toNanos(15)
        while (System.nanoTime() < deadlineNs) {
            Thread.sleep(25)
            ShadowLooper.idleMainLooper(80, TimeUnit.MILLISECONDS)
            val state = vm.uiState.value.gameState!!
            if (state.currentPlayerIndex == 1 && !state.currentPlayer.isHuman) {
                observedBotTurn = true
                // Attempt manual Human click while Computer is active -> must be ignored
                val turnBeforeBlockedClick = state.turnCount
                vm.onRollDice()
                assertEquals(turnBeforeBlockedClick, vm.uiState.value.gameState!!.turnCount)
            }
            if (observedBotTurn && state.turnCount >= 3 && state.currentPlayer.isHuman && state.turnPhase == SnakesTurnPhase.AWAITING_ROLL) {
                break
            }
        }

        val finalState = vm.uiState.value.gameState!!
        assertTrue("Bot 1 turn must execute automatically", observedBotTurn)
        assertEquals(3, finalState.players[0].position)
        assertEquals(3, finalState.players[1].position)
        assertTrue(finalState.currentPlayer.isHuman)
        assertEquals(SnakesTurnPhase.AWAITING_ROLL, finalState.turnPhase)
        vm.exitToHome()
    }

    @Test
    fun `ludo ViewModel surfaces wallet error cleanly on invalid bonus and credits once on valid match`() {
        val app = ApplicationProviderCompat.app()
        val vm = ViewModelProvider(
            viewModelStore,
            ViewModelProvider.AndroidViewModelFactory.getInstance(app)
        )[LudoViewModel::class.java]
        ShadowLooper.idleMainLooper(50, TimeUnit.MILLISECONDS)

        runBlocking(Dispatchers.IO) {
            vm.dataStore.resetWalletAndMatchesForTesting()

            // Blank matchId returns Failure and exposes walletErrorMessage cleanly without crashing
            val badTx = vm.applyMatchAdBonus("")
            assertTrue(badTx is WalletTransactionResult.Failure)
            assertNotNull(vm.matchUiState.value.walletErrorMessage)

            // Valid matchId credits +100 once and clears error
            val okTx = vm.applyMatchAdBonus("vm_bonus_match_1")
            assertTrue(okTx is WalletTransactionResult.Success)
            assertNull(vm.matchUiState.value.walletErrorMessage)
            assertEquals(100, vm.dataStore.settingsFlow.first().coinsBalance)

            // Repeated attempt on same matchId is idempotent (no double credit)
            val dupTx = vm.applyMatchAdBonus("vm_bonus_match_1")
            assertTrue(dupTx is WalletTransactionResult.AlreadyProcessed)
            assertEquals(100, vm.dataStore.settingsFlow.first().coinsBalance)
        }
        vm.exitMatchToHome()
    }

    private object ApplicationProviderCompat {
        fun app(): Application = androidx.test.core.app.ApplicationProvider.getApplicationContext()
    }
}
