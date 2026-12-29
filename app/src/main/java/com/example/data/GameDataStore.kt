package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.game.AiDifficulty
import com.example.game.AppThemeMode
import com.example.game.GameSettings
import com.example.game.LudoGameState
import com.example.game.PlayerColor
import com.example.game.PlayerState
import com.example.game.SnakesGameState
import com.example.game.SnakesPlayerState
import com.example.game.SnakesTurnPhase
import com.example.game.TokenState
import com.example.game.TurnPhase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.ludoDataStore: DataStore<Preferences> by preferencesDataStore(name = "ludo_master_prefs")

internal fun escapeJsonString(value: String): String = buildString {
    value.forEach { ch ->
        when (ch) {
            '\\' -> append("\\\\")
            '"' -> append("\\\"")
            '\n' -> append("\\n")
            '\r' -> append("\\r")
            '\t' -> append("\\t")
            else -> append(ch)
        }
    }
}

internal class MiniJsonParser(private val src: String) {
    private var pos = 0

    fun parseObject(): Map<String, Any?> {
        skipWhitespace()
        expect('{')
        val result = linkedMapOf<String, Any?>()
        skipWhitespace()
        if (peek() == '}') {
            pos++
            return result
        }
        while (true) {
            skipWhitespace()
            val key = parseString()
            skipWhitespace()
            expect(':')
            val value = parseValue()
            result[key] = value
            skipWhitespace()
            when (peek()) {
                ',' -> pos++
                '}' -> {
                    pos++
                    return result
                }
                else -> error("Expected ',' or '}' at $pos")
            }
        }
    }

    private fun parseArray(): List<Any?> {
        expect('[')
        val list = mutableListOf<Any?>()
        skipWhitespace()
        if (peek() == ']') {
            pos++
            return list
        }
        while (true) {
            list.add(parseValue())
            skipWhitespace()
            when (peek()) {
                ',' -> pos++
                ']' -> {
                    pos++
                    return list
                }
                else -> error("Expected ',' or ']' at $pos")
            }
        }
    }

    private fun parseValue(): Any? {
        skipWhitespace()
        return when (val ch = peek()) {
            '{' -> parseObject()
            '[' -> parseArray()
            '"' -> parseString()
            't' -> {
                expectWord("true")
                true
            }
            'f' -> {
                expectWord("false")
                false
            }
            'n' -> {
                expectWord("null")
                null
            }
            '-', in '0'..'9' -> parseInt()
            else -> error("Unexpected char '$ch' at $pos")
        }
    }

    private fun parseString(): String {
        expect('"')
        val sb = StringBuilder()
        while (pos < src.length) {
            val ch = src[pos++]
            when (ch) {
                '"' -> return sb.toString()
                '\\' -> {
                    val esc = src[pos++]
                    when (esc) {
                        '"' -> sb.append('"')
                        '\\' -> sb.append('\\')
                        '/' -> sb.append('/')
                        'n' -> sb.append('\n')
                        'r' -> sb.append('\r')
                        't' -> sb.append('\t')
                        else -> sb.append(esc)
                    }
                }
                else -> sb.append(ch)
            }
        }
        error("Unterminated string")
    }

    private fun parseInt(): Int {
        val start = pos
        if (src[pos] == '-') pos++
        while (pos < src.length && src[pos].isDigit()) pos++
        return src.substring(start, pos).toInt()
    }

    private fun expectWord(word: String) {
        if (!src.startsWith(word, pos)) error("Expected $word at $pos")
        pos += word.length
    }

    private fun expect(expected: Char) {
        if (pos >= src.length || src[pos] != expected) error("Expected '$expected' at $pos")
        pos++
    }

    private fun peek(): Char {
        if (pos >= src.length) error("Unexpected EOF")
        return src[pos]
    }

    private fun skipWhitespace() {
        while (pos < src.length && src[pos].isWhitespace()) pos++
    }
}

/**
 * Pure Kotlin serializer/deserializer for LudoGameState so it works identically on Android,
 * Robolectric, and plain JVM unit tests without org.json stub issues or reflection.
 */
object GameStateJsonCodec {

    fun encode(state: LudoGameState): String = buildString {
        append("{")
        append("\"matchId\":\"").append(escapeJsonString(state.matchId)).append("\",")
        append("\"skipsRemaining\":").append(state.skipsRemaining).append(",")
        append("\"currentPlayerIndex\":").append(state.currentPlayerIndex).append(",")
        append("\"turnPhase\":\"").append(state.turnPhase.name).append("\",")
        append("\"diceValue\":").append(state.diceValue).append(",")
        append("\"consecutiveSixes\":").append(state.consecutiveSixes).append(",")
        append("\"difficulty\":\"").append(state.difficulty.name).append("\",")
        append("\"isLocalMultiplayer\":").append(state.isLocalMultiplayer).append(",")
        if (state.winner != null) {
            append("\"winner\":\"").append(state.winner.name).append("\",")
        } else {
            append("\"winner\":null,")
        }
        append("\"statusMessage\":\"").append(escapeJsonString(state.statusMessage)).append("\",")
        append("\"turnCount\":").append(state.turnCount).append(",")
        append("\"captureCount\":").append(state.captureCount).append(",")
        append("\"validTokenIds\":[").append(state.validTokenIds.joinToString(",")).append("],")
        append("\"players\":[")
        state.players.forEachIndexed { pIdx, player ->
            if (pIdx > 0) append(",")
            append("{")
            append("\"color\":\"").append(player.color.name).append("\",")
            append("\"name\":\"").append(escapeJsonString(player.name)).append("\",")
            append("\"isHuman\":").append(player.isHuman).append(",")
            append("\"tokens\":[")
            player.tokens.forEachIndexed { tIdx, token ->
                if (tIdx > 0) append(",")
                append("{\"id\":").append(token.id).append(",\"progress\":").append(token.progress).append("}")
            }
            append("]}")
        }
        append("]}")
    }

    fun decode(json: String): LudoGameState? {
        return try {
            val parsed = MiniJsonParser(json).parseObject()
            val winnerVal = parsed["winner"] as? String
            val winner = winnerVal?.takeIf { it.isNotEmpty() }?.let { PlayerColor.valueOf(it) }
            val rawPhase = TurnPhase.valueOf(parsed["turnPhase"] as String)
            if (winner != null || rawPhase == TurnPhase.GAME_OVER) return null

            @Suppress("UNCHECKED_CAST")
            val rawPlayers = parsed["players"] as List<Map<String, Any?>>
            val players = rawPlayers.map { pMap ->
                val color = PlayerColor.valueOf(pMap["color"] as String)
                val name = pMap["name"] as String
                val isHuman = pMap["isHuman"] as Boolean
                @Suppress("UNCHECKED_CAST")
                val rawTokens = pMap["tokens"] as List<Map<String, Any?>>
                val tokens = rawTokens.map { tMap ->
                    TokenState(
                        id = (tMap["id"] as Number).toInt(),
                        color = color,
                        progress = (tMap["progress"] as Number).toInt()
                    )
                }
                PlayerState(color = color, name = name, isHuman = isHuman, tokens = tokens)
            }
            if (players.size !in 2..4) return null

            @Suppress("UNCHECKED_CAST")
            val validIds = (parsed["validTokenIds"] as? List<Number>)?.map { it.toInt() } ?: emptyList()

            val recoveredPhase = when (rawPhase) {
                TurnPhase.ROLLING_DICE -> TurnPhase.AWAITING_ROLL
                TurnPhase.ANIMATING_MOVE ->
                    if (validIds.isNotEmpty()) TurnPhase.AWAITING_TOKEN_SELECTION else TurnPhase.AWAITING_ROLL
                else -> rawPhase
            }
            val isLocal = (parsed["isLocalMultiplayer"] as? Boolean)
                ?: (players.count { it.isHuman } > 1)
            val defaultSkips = if (isLocal) 0 else com.example.game.LudoRulesEngine.MAX_SKIPS_PER_MATCH
            val decodedSkips = (parsed["skipsRemaining"] as? Number)?.toInt()
                ?.coerceIn(0, com.example.game.LudoRulesEngine.MAX_SKIPS_PER_MATCH)
                ?: defaultSkips
            val decodedMatchId = (parsed["matchId"] as? String)?.takeIf { it.isNotBlank() }
                ?: java.util.UUID.randomUUID().toString()

            LudoGameState(
                players = players,
                currentPlayerIndex = (parsed["currentPlayerIndex"] as Number).toInt().coerceIn(0, players.lastIndex),
                turnPhase = recoveredPhase,
                diceValue = (parsed["diceValue"] as Number).toInt().coerceIn(1, 6),
                consecutiveSixes = (parsed["consecutiveSixes"] as? Number)?.toInt() ?: 0,
                validTokenIds = validIds,
                difficulty = AiDifficulty.valueOf(parsed["difficulty"] as String),
                isLocalMultiplayer = isLocal,
                winner = null,
                statusMessage = (parsed["statusMessage"] as? String).orEmpty(),
                turnCount = (parsed["turnCount"] as? Number)?.toInt() ?: 1,
                captureCount = (parsed["captureCount"] as? Number)?.toInt() ?: 0,
                isPaused = false,
                matchId = decodedMatchId,
                skipsRemaining = decodedSkips
            )
        } catch (_: Exception) {
            null
        }
    }
}

object SnakesStateJsonCodec {

    fun encode(state: SnakesGameState): String = buildString {
        append("{")
        append("\"matchId\":\"").append(escapeJsonString(state.matchId)).append("\",")
        append("\"currentPlayerIndex\":").append(state.currentPlayerIndex).append(",")
        append("\"turnPhase\":\"").append(state.turnPhase.name).append("\",")
        append("\"diceValue\":").append(state.diceValue).append(",")
        append("\"consecutiveSixes\":").append(state.consecutiveSixes).append(",")
        if (state.winner != null) {
            append("\"winner\":\"").append(state.winner.name).append("\",")
        } else {
            append("\"winner\":null,")
        }
        append("\"statusMessage\":\"").append(escapeJsonString(state.statusMessage)).append("\",")
        append("\"turnCount\":").append(state.turnCount).append(",")
        append("\"laddersClimbed\":").append(state.laddersClimbed).append(",")
        append("\"snakesHit\":").append(state.snakesHit).append(",")
        append("\"players\":[")
        state.players.forEachIndexed { idx, p ->
            if (idx > 0) append(",")
            append("{")
            append("\"color\":\"").append(p.color.name).append("\",")
            append("\"name\":\"").append(escapeJsonString(p.name)).append("\",")
            append("\"isHuman\":").append(p.isHuman).append(",")
            append("\"position\":").append(p.position)
            append("}")
        }
        append("]}")
    }

    fun decode(json: String): SnakesGameState? {
        return try {
            val parsed = MiniJsonParser(json).parseObject()
            val winnerVal = parsed["winner"] as? String
            val winner = winnerVal?.takeIf { it.isNotEmpty() }?.let { PlayerColor.valueOf(it) }
            val rawPhase = SnakesTurnPhase.valueOf(parsed["turnPhase"] as String)
            if (winner != null || rawPhase == SnakesTurnPhase.GAME_OVER) return null

            @Suppress("UNCHECKED_CAST")
            val rawPlayers = parsed["players"] as List<Map<String, Any?>>
            if (rawPlayers.size !in 2..4) return null

            var assignedHuman = false
            val players = rawPlayers.mapIndexed { idx, pMap ->
                val rawIsHuman = (pMap["isHuman"] as? Boolean) ?: (idx == 0)
                val normalizedHuman = rawIsHuman && !assignedHuman
                if (normalizedHuman) assignedHuman = true
                SnakesPlayerState(
                    color = PlayerColor.valueOf(pMap["color"] as String),
                    name = pMap["name"] as String,
                    isHuman = normalizedHuman,
                    position = (pMap["position"] as Number).toInt().coerceIn(0, 100)
                )
            }.let { list ->
                if (list.any { it.isHuman }) list else list.mapIndexed { idx, p ->
                    p.copy(isHuman = idx == 0)
                }
            }

            val recoveredPhase = when (rawPhase) {
                SnakesTurnPhase.ROLLING_DICE,
                SnakesTurnPhase.AWAITING_MOVE_DECISION,
                SnakesTurnPhase.ANIMATING_MOVE -> SnakesTurnPhase.AWAITING_ROLL
                else -> rawPhase
            }
            val decodedMatchId = (parsed["matchId"] as? String)?.takeIf { it.isNotBlank() }
                ?: java.util.UUID.randomUUID().toString()

            SnakesGameState(
                players = players,
                currentPlayerIndex = (parsed["currentPlayerIndex"] as Number).toInt().coerceIn(0, players.lastIndex),
                turnPhase = recoveredPhase,
                diceValue = (parsed["diceValue"] as Number).toInt().coerceIn(1, 6),
                consecutiveSixes = (parsed["consecutiveSixes"] as? Number)?.toInt() ?: 0,
                winner = null,
                statusMessage = (parsed["statusMessage"] as? String).orEmpty(),
                turnCount = (parsed["turnCount"] as? Number)?.toInt() ?: 1,
                laddersClimbed = (parsed["laddersClimbed"] as? Number)?.toInt() ?: 0,
                snakesHit = (parsed["snakesHit"] as? Number)?.toInt() ?: 0,
                isPaused = false,
                matchId = decodedMatchId
            )
        } catch (_: Exception) {
            null
        }
    }
}

data class AdCapPersistence(
    val completedMatchCount: Int = 0,
    val lastInterstitialAtMs: Long = 0L
)

sealed interface WalletTransactionResult {
    data class Success(
        val delta: Int,
        val newBalance: Int,
        val matchId: String
    ) : WalletTransactionResult

    data class AlreadyProcessed(
        val recordedDelta: Int,
        val currentBalance: Int,
        val matchId: String
    ) : WalletTransactionResult

    data class Failure(
        val message: String,
        val cause: Throwable? = null
    ) : WalletTransactionResult
}

class GameDataStore(private val context: Context) {

    companion object {
        const val MATCH_WIN_COINS = 100
        const val PAID_ENTRY_WIN_COINS = 200
        const val ZERO_ENTRY_WIN_COINS = 100
        const val REWARDED_AD_BONUS_COINS = 100
        const val MATCH_LOSS_COINS_PENALTY = 0
        const val MATCH_ENTRY_FEE_COINS = 100
    }

    private object Keys {
        val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        val MUSIC_ENABLED = booleanPreferencesKey("music_enabled")
        val VIBRATION_ENABLED = booleanPreferencesKey("vibration_enabled")
        val DEFAULT_PLAYER_COUNT = intPreferencesKey("default_player_count")
        val DEFAULT_DIFFICULTY = stringPreferencesKey("default_difficulty")
        val DEFAULT_HUMAN_COLOR = stringPreferencesKey("default_human_color")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val SAVED_MATCH_JSON = stringPreferencesKey("saved_match_json")
        val SAVED_SNAKES_JSON = stringPreferencesKey("saved_snakes_json")
        val COINS_BALANCE = intPreferencesKey("coins_balance")
        val UNLOCKED_THEMES = stringPreferencesKey("unlocked_board_themes")
        val SELECTED_BOARD_THEME = stringPreferencesKey("selected_board_theme")
        val AGE_GATE_COMPLETED = booleanPreferencesKey("age_gate_completed")
        val IS_OVER_AGE_LIMIT = booleanPreferencesKey("is_over_age_limit")
        val COMPLETED_MATCH_COUNT = intPreferencesKey("completed_match_count")
        val LAST_INTERSTITIAL_AT_MS = longPreferencesKey("last_interstitial_at_ms")
        val PROCESSED_MATCH_IDS = stringPreferencesKey("processed_match_ids")
        val PROCESSED_MATCH_LEDGER = stringPreferencesKey("processed_match_ledger")
        val CLAIMED_BONUS_MATCH_IDS = stringPreferencesKey("claimed_bonus_match_ids")
        val CHARGED_ENTRY_MATCH_IDS = stringPreferencesKey("charged_entry_match_ids")
        val ENTRY_FEE_LEDGER = stringPreferencesKey("entry_fee_ledger")
    }

    val settingsFlow: Flow<GameSettings> = context.ludoDataStore.data.map { prefs ->
        val difficultyName = prefs[Keys.DEFAULT_DIFFICULTY] ?: AiDifficulty.MEDIUM.name
        val colorName = prefs[Keys.DEFAULT_HUMAN_COLOR] ?: PlayerColor.RED.name
        val themeModeName = prefs[Keys.THEME_MODE] ?: AppThemeMode.LIGHT.name
        val unlockedRaw = prefs[Keys.UNLOCKED_THEMES] ?: "classic_wood"
        val unlockedSet = unlockedRaw.split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .toMutableSet()
            .apply { add("classic_wood") }
        val processedSet = (prefs[Keys.PROCESSED_MATCH_IDS] ?: "")
            .split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .toSet()
        val claimedBonusSet = (prefs[Keys.CLAIMED_BONUS_MATCH_IDS] ?: "")
            .split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .toSet()
        val chargedEntrySet = (prefs[Keys.CHARGED_ENTRY_MATCH_IDS] ?: "")
            .split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .toSet()

        GameSettings(
            soundEnabled = prefs[Keys.SOUND_ENABLED] ?: true,
            musicEnabled = prefs[Keys.MUSIC_ENABLED] ?: false,
            vibrationEnabled = prefs[Keys.VIBRATION_ENABLED] ?: true,
            defaultPlayerCount = (prefs[Keys.DEFAULT_PLAYER_COUNT] ?: 4).coerceIn(2, 4),
            defaultDifficulty = runCatching { AiDifficulty.valueOf(difficultyName) }.getOrDefault(AiDifficulty.MEDIUM),
            defaultHumanColor = runCatching { PlayerColor.valueOf(colorName) }.getOrDefault(PlayerColor.RED),
            themeMode = runCatching { AppThemeMode.valueOf(themeModeName) }.getOrDefault(AppThemeMode.LIGHT),
            coinsBalance = (prefs[Keys.COINS_BALANCE] ?: 0).coerceAtLeast(0),
            unlockedBoardThemes = unlockedSet,
            selectedBoardTheme = prefs[Keys.SELECTED_BOARD_THEME] ?: "classic_wood",
            ageGateCompleted = prefs[Keys.AGE_GATE_COMPLETED] ?: false,
            isOverAgeLimit = prefs[Keys.IS_OVER_AGE_LIMIT] ?: false,
            processedMatchIds = processedSet,
            claimedResultBonusMatchIds = claimedBonusSet,
            chargedEntryMatchIds = chargedEntrySet
        )
    }

    val savedGameFlow: Flow<LudoGameState?> = context.ludoDataStore.data.map { prefs ->
        val json = prefs[Keys.SAVED_MATCH_JSON]
        if (json.isNullOrBlank()) null else GameStateJsonCodec.decode(json)
    }

    val savedSnakesGameFlow: Flow<SnakesGameState?> = context.ludoDataStore.data.map { prefs ->
        val json = prefs[Keys.SAVED_SNAKES_JSON]
        if (json.isNullOrBlank()) null else SnakesStateJsonCodec.decode(json)
    }

    val adCapPersistenceFlow: Flow<AdCapPersistence> = context.ludoDataStore.data.map { prefs ->
        AdCapPersistence(
            completedMatchCount = prefs[Keys.COMPLETED_MATCH_COUNT] ?: 0,
            lastInterstitialAtMs = prefs[Keys.LAST_INTERSTITIAL_AT_MS] ?: 0L
        )
    }

    suspend fun updateSoundEnabled(enabled: Boolean) {
        context.ludoDataStore.edit { it[Keys.SOUND_ENABLED] = enabled }
    }

    suspend fun updateMusicEnabled(enabled: Boolean) {
        context.ludoDataStore.edit { it[Keys.MUSIC_ENABLED] = enabled }
    }

    suspend fun updateVibrationEnabled(enabled: Boolean) {
        context.ludoDataStore.edit { it[Keys.VIBRATION_ENABLED] = enabled }
    }

    suspend fun updateThemeMode(mode: AppThemeMode) {
        context.ludoDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun updateAgeGate(completed: Boolean, isOverAgeLimit: Boolean) {
        context.ludoDataStore.edit { prefs ->
            prefs[Keys.AGE_GATE_COMPLETED] = completed
            prefs[Keys.IS_OVER_AGE_LIMIT] = isOverAgeLimit
        }
    }

    suspend fun addCoins(delta: Int) {
        if (delta <= 0) return
        context.ludoDataStore.edit { prefs ->
            val current = (prefs[Keys.COINS_BALANCE] ?: 0).coerceAtLeast(0)
            prefs[Keys.COINS_BALANCE] = current + delta
        }
    }

    internal suspend fun resetWalletAndMatchesForTesting() {
        context.ludoDataStore.edit { prefs ->
            prefs.remove(Keys.COINS_BALANCE)
            prefs.remove(Keys.PROCESSED_MATCH_IDS)
            prefs.remove(Keys.PROCESSED_MATCH_LEDGER)
            prefs.remove(Keys.CLAIMED_BONUS_MATCH_IDS)
            prefs.remove(Keys.CHARGED_ENTRY_MATCH_IDS)
            prefs.remove(Keys.ENTRY_FEE_LEDGER)
        }
    }

    internal suspend fun clearAllPreferencesForTesting() {
        context.ludoDataStore.edit { prefs ->
            prefs.clear()
        }
    }

    /**
     * Automatically deducts up to [entryFee] (default 100) Points when a new match starts.
     * - Deducts only the available balance if balance < entryFee.
     * - Allows starting with 0 balance without blocking and never produces a negative balance.
     * - Enforces idempotency per [matchId] so duplicate calls for the same match are ignored.
     */
    suspend fun chargeMatchEntryFeeResult(
        matchId: String,
        entryFee: Int = MATCH_ENTRY_FEE_COINS
    ): WalletTransactionResult {
        if (matchId.isBlank() || entryFee <= 0) {
            return WalletTransactionResult.Failure("Invalid match entry fee request.")
        }
        return try {
            var feeResult: WalletTransactionResult? = null
            context.ludoDataStore.edit { prefs ->
                val ledgerMap = parseLedger(prefs[Keys.ENTRY_FEE_LEDGER])
                val existingIds = (prefs[Keys.CHARGED_ENTRY_MATCH_IDS] ?: "")
                    .split(",")
                    .map { it.trim() }
                    .filter { it.isNotEmpty() }
                    .toMutableList()
                val currentBalance = (prefs[Keys.COINS_BALANCE] ?: 0).coerceAtLeast(0)

                if (matchId in existingIds || matchId in ledgerMap) {
                    val recorded = ledgerMap[matchId] ?: 0
                    feeResult = WalletTransactionResult.AlreadyProcessed(
                        recordedDelta = recorded,
                        currentBalance = currentBalance,
                        matchId = matchId
                    )
                    return@edit
                }

                existingIds.add(matchId)
                val trimmedIds = if (existingIds.size > 80) existingIds.takeLast(80) else existingIds
                prefs[Keys.CHARGED_ENTRY_MATCH_IDS] = trimmedIds.joinToString(",")

                val deduction = minOf(currentBalance, entryFee).coerceAtLeast(0)
                val newBalance = (currentBalance - deduction).coerceAtLeast(0)
                val appliedDelta = newBalance - currentBalance
                prefs[Keys.COINS_BALANCE] = newBalance

                ledgerMap[matchId] = appliedDelta
                val trimmedLedger = ledgerMap.entries.toList().takeLast(80)
                prefs[Keys.ENTRY_FEE_LEDGER] = trimmedLedger.joinToString(",") { "${it.key}:${it.value}" }

                feeResult = WalletTransactionResult.Success(
                    delta = appliedDelta,
                    newBalance = newBalance,
                    matchId = matchId
                )
            }
            feeResult ?: WalletTransactionResult.Failure("Match entry fee update did not complete.")
        } catch (t: Throwable) {
            if (t is kotlinx.coroutines.CancellationException) throw t
            WalletTransactionResult.Failure(
                message = t.message ?: "Unable to deduct match entry fee.",
                cause = t
            )
        }
    }

    /**
     * Atomically settles a match outcome for Ludo or Snakes & Ladders under the unified coin economy:
     * - Paid entry (entry fee ledger < 0): win grants +200 coins.
     * - Zero entry (entry fee ledger == 0 or absent): win grants +100 coins.
     * - Loss: no additional deduction (entry fee already handled at match start; balance stays >= 0).
     * Strictly idempotent per [matchId].
     */
    suspend fun settleMatchWinOutcomeResult(
        matchId: String,
        humanWon: Boolean
    ): WalletTransactionResult {
        if (matchId.isBlank()) {
            return WalletTransactionResult.Failure("Missing unique match ID for wallet transaction.")
        }
        return try {
            var outcomeResult: WalletTransactionResult? = null
            context.ludoDataStore.edit { prefs ->
                val ledgerMap = parseLedger(prefs[Keys.PROCESSED_MATCH_LEDGER])
                val entryLedgerMap = parseLedger(prefs[Keys.ENTRY_FEE_LEDGER])
                val existingIds = (prefs[Keys.PROCESSED_MATCH_IDS] ?: "")
                    .split(",")
                    .map { it.trim() }
                    .filter { it.isNotEmpty() }
                    .toMutableList()
                val currentBalance = (prefs[Keys.COINS_BALANCE] ?: 0).coerceAtLeast(0)

                if (matchId in existingIds || matchId in ledgerMap) {
                    val recorded = ledgerMap[matchId] ?: 0
                    outcomeResult = WalletTransactionResult.AlreadyProcessed(
                        recordedDelta = recorded,
                        currentBalance = currentBalance,
                        matchId = matchId
                    )
                    return@edit
                }

                existingIds.add(matchId)
                val trimmedIds = if (existingIds.size > 80) existingIds.takeLast(80) else existingIds
                prefs[Keys.PROCESSED_MATCH_IDS] = trimmedIds.joinToString(",")

                val paidEntry = (entryLedgerMap[matchId] ?: 0) < 0
                val winReward = if (paidEntry) PAID_ENTRY_WIN_COINS else ZERO_ENTRY_WIN_COINS
                val rawNext = if (humanWon) {
                    currentBalance + winReward
                } else {
                    (currentBalance - MATCH_LOSS_COINS_PENALTY).coerceAtLeast(0)
                }
                val appliedDelta = rawNext - currentBalance
                prefs[Keys.COINS_BALANCE] = rawNext

                ledgerMap[matchId] = appliedDelta
                val trimmedLedger = ledgerMap.entries.toList().takeLast(80)
                prefs[Keys.PROCESSED_MATCH_LEDGER] = trimmedLedger.joinToString(",") { "${it.key}:${it.value}" }

                outcomeResult = WalletTransactionResult.Success(
                    delta = appliedDelta,
                    newBalance = rawNext,
                    matchId = matchId
                )
            }
            outcomeResult ?: WalletTransactionResult.Failure("Wallet transaction did not complete.")
        } catch (t: Throwable) {
            if (t is kotlinx.coroutines.CancellationException) throw t
            WalletTransactionResult.Failure(
                message = t.message ?: "Unable to update wallet balance. Please retry.",
                cause = t
            )
        }
    }

    /**
     * Compatibility wrapper delegating to [settleMatchWinOutcomeResult].
     */
    suspend fun settleComputerMatchOutcomeResult(
        matchId: String,
        humanWon: Boolean
    ): WalletTransactionResult = settleMatchWinOutcomeResult(matchId, humanWon)

    /**
     * Compatibility wrapper returning the signed coin delta (or 0 if already settled).
     */
    suspend fun settleComputerMatchOutcome(matchId: String, humanWon: Boolean): Int {
        return when (val res = settleComputerMatchOutcomeResult(matchId, humanWon)) {
            is WalletTransactionResult.Success -> res.delta
            is WalletTransactionResult.AlreadyProcessed -> 0
            is WalletTransactionResult.Failure -> 0
        }
    }

    /**
     * Atomically grants post-match rewarded ad bonus coins strictly once per [matchId].
     */
    suspend fun claimResultBonusForMatchResult(
        matchId: String,
        bonusCoins: Int
    ): WalletTransactionResult {
        if (matchId.isBlank() || bonusCoins <= 0) {
            return WalletTransactionResult.Failure("Invalid match bonus request.")
        }
        return try {
            var txResult: WalletTransactionResult? = null
            context.ludoDataStore.edit { prefs ->
                val claimed = (prefs[Keys.CLAIMED_BONUS_MATCH_IDS] ?: "")
                    .split(",")
                    .map { it.trim() }
                    .filter { it.isNotEmpty() }
                    .toMutableList()
                val currentBalance = (prefs[Keys.COINS_BALANCE] ?: 0).coerceAtLeast(0)
                if (matchId in claimed) {
                    txResult = WalletTransactionResult.AlreadyProcessed(
                        recordedDelta = bonusCoins,
                        currentBalance = currentBalance,
                        matchId = matchId
                    )
                    return@edit
                }
                claimed.add(matchId)
                val trimmed = if (claimed.size > 80) claimed.takeLast(80) else claimed
                prefs[Keys.CLAIMED_BONUS_MATCH_IDS] = trimmed.joinToString(",")

                val newBalance = currentBalance + bonusCoins
                prefs[Keys.COINS_BALANCE] = newBalance
                txResult = WalletTransactionResult.Success(
                    delta = bonusCoins,
                    newBalance = newBalance,
                    matchId = matchId
                )
            }
            txResult ?: WalletTransactionResult.Failure("Bonus claim did not complete.")
        } catch (t: Throwable) {
            if (t is kotlinx.coroutines.CancellationException) throw t
            WalletTransactionResult.Failure(
                message = t.message ?: "Unable to credit ad bonus coins. Please retry.",
                cause = t
            )
        }
    }

    /**
     * Grants post-match winner bonus coins strictly once per [matchId].
     */
    suspend fun claimResultBonusForMatch(matchId: String, bonusCoins: Int): Boolean {
        return claimResultBonusForMatchResult(matchId, bonusCoins) is WalletTransactionResult.Success
    }

    private fun parseLedger(raw: String?): LinkedHashMap<String, Int> {
        val map = linkedMapOf<String, Int>()
        if (raw.isNullOrBlank()) return map
        raw.split(",").forEach { entry ->
            val sep = entry.lastIndexOf(':')
            if (sep > 0 && sep < entry.lastIndex) {
                val id = entry.substring(0, sep).trim()
                val delta = entry.substring(sep + 1).trim().toIntOrNull()
                if (id.isNotEmpty() && delta != null) {
                    map[id] = delta
                }
            }
        }
        return map
    }

    suspend fun unlockAndSelectBoardTheme(themeId: String, cost: Int): Boolean {
        var success = false
        context.ludoDataStore.edit { prefs ->
            val currentUnlocked = (prefs[Keys.UNLOCKED_THEMES] ?: "classic_wood")
                .split(",")
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .toMutableSet()
                .apply { add("classic_wood") }

            if (themeId in currentUnlocked) {
                prefs[Keys.SELECTED_BOARD_THEME] = themeId
                success = true
            } else {
                val balance = (prefs[Keys.COINS_BALANCE] ?: 0).coerceAtLeast(0)
                if (balance >= cost) {
                    prefs[Keys.COINS_BALANCE] = balance - cost
                    currentUnlocked.add(themeId)
                    prefs[Keys.UNLOCKED_THEMES] = currentUnlocked.joinToString(",")
                    prefs[Keys.SELECTED_BOARD_THEME] = themeId
                    success = true
                }
            }
        }
        return success
    }

    suspend fun saveSetupDefaults(playerCount: Int, difficulty: AiDifficulty, humanColor: PlayerColor) {
        context.ludoDataStore.edit { prefs ->
            prefs[Keys.DEFAULT_PLAYER_COUNT] = playerCount.coerceIn(2, 4)
            prefs[Keys.DEFAULT_DIFFICULTY] = difficulty.name
            prefs[Keys.DEFAULT_HUMAN_COLOR] = humanColor.name
        }
    }

    suspend fun saveGameState(state: LudoGameState) {
        if (state.winner != null || state.turnPhase == TurnPhase.GAME_OVER) {
            clearSavedGame()
            return
        }
        val encoded = GameStateJsonCodec.encode(state)
        context.ludoDataStore.edit { prefs ->
            prefs[Keys.SAVED_MATCH_JSON] = encoded
        }
    }

    suspend fun loadSavedGameOnce(): LudoGameState? {
        return savedGameFlow.first()
    }

    suspend fun clearSavedGame() {
        context.ludoDataStore.edit { prefs ->
            prefs.remove(Keys.SAVED_MATCH_JSON)
        }
    }

    suspend fun saveSnakesGameState(state: SnakesGameState) {
        if (state.winner != null || state.turnPhase == SnakesTurnPhase.GAME_OVER) {
            clearSavedSnakesGame()
            return
        }
        val encoded = SnakesStateJsonCodec.encode(state)
        context.ludoDataStore.edit { prefs ->
            prefs[Keys.SAVED_SNAKES_JSON] = encoded
        }
    }

    suspend fun clearSavedSnakesGame() {
        context.ludoDataStore.edit { prefs ->
            prefs.remove(Keys.SAVED_SNAKES_JSON)
        }
    }

    suspend fun saveInterstitialStats(completedMatches: Int, lastShownAtMs: Long) {
        context.ludoDataStore.edit { prefs ->
            prefs[Keys.COMPLETED_MATCH_COUNT] = completedMatches
            prefs[Keys.LAST_INTERSTITIAL_AT_MS] = lastShownAtMs
        }
    }
}
