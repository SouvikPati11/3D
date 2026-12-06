package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.game.AiDifficulty
import com.example.game.AppThemeMode
import com.example.game.GameSettings
import com.example.game.LudoGameState
import com.example.game.PlayerColor
import com.example.game.PlayerState
import com.example.game.TokenState
import com.example.game.TurnPhase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.ludoDataStore: DataStore<Preferences> by preferencesDataStore(name = "ludo_master_prefs")

/**
 * Pure Kotlin serializer/deserializer for LudoGameState so it works identically on Android,
 * Robolectric, and plain JVM unit tests without org.json stub issues or reflection.
 */
object GameStateJsonCodec {

    fun encode(state: LudoGameState): String = buildString {
        append("{")
        append("\"currentPlayerIndex\":").append(state.currentPlayerIndex).append(",")
        append("\"turnPhase\":\"").append(state.turnPhase.name).append("\",")
        append("\"diceValue\":").append(state.diceValue).append(",")
        append("\"consecutiveSixes\":").append(state.consecutiveSixes).append(",")
        append("\"difficulty\":\"").append(state.difficulty.name).append("\",")
        if (state.winner != null) {
            append("\"winner\":\"").append(state.winner.name).append("\",")
        } else {
            append("\"winner\":null,")
        }
        append("\"statusMessage\":\"").append(escapeJson(state.statusMessage)).append("\",")
        append("\"turnCount\":").append(state.turnCount).append(",")
        append("\"captureCount\":").append(state.captureCount).append(",")
        append("\"validTokenIds\":[").append(state.validTokenIds.joinToString(",")).append("],")
        append("\"players\":[")
        state.players.forEachIndexed { pIdx, player ->
            if (pIdx > 0) append(",")
            append("{")
            append("\"color\":\"").append(player.color.name).append("\",")
            append("\"name\":\"").append(escapeJson(player.name)).append("\",")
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

            LudoGameState(
                players = players,
                currentPlayerIndex = (parsed["currentPlayerIndex"] as Number).toInt().coerceIn(0, players.lastIndex),
                turnPhase = recoveredPhase,
                diceValue = (parsed["diceValue"] as Number).toInt().coerceIn(1, 6),
                consecutiveSixes = (parsed["consecutiveSixes"] as? Number)?.toInt() ?: 0,
                validTokenIds = validIds,
                difficulty = AiDifficulty.valueOf(parsed["difficulty"] as String),
                winner = null,
                statusMessage = (parsed["statusMessage"] as? String).orEmpty(),
                turnCount = (parsed["turnCount"] as? Number)?.toInt() ?: 1,
                captureCount = (parsed["captureCount"] as? Number)?.toInt() ?: 0,
                isPaused = false
            )
        } catch (_: Exception) {
            null
        }
    }

    private fun escapeJson(value: String): String = buildString {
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

    private class MiniJsonParser(private val src: String) {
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
}

class GameDataStore(private val context: Context) {

    private object Keys {
        val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        val VIBRATION_ENABLED = booleanPreferencesKey("vibration_enabled")
        val DEFAULT_PLAYER_COUNT = intPreferencesKey("default_player_count")
        val DEFAULT_DIFFICULTY = stringPreferencesKey("default_difficulty")
        val DEFAULT_HUMAN_COLOR = stringPreferencesKey("default_human_color")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val SAVED_MATCH_JSON = stringPreferencesKey("saved_match_json")
    }

    val settingsFlow: Flow<GameSettings> = context.ludoDataStore.data.map { prefs ->
        val difficultyName = prefs[Keys.DEFAULT_DIFFICULTY] ?: AiDifficulty.MEDIUM.name
        val colorName = prefs[Keys.DEFAULT_HUMAN_COLOR] ?: PlayerColor.RED.name
        val themeModeName = prefs[Keys.THEME_MODE] ?: AppThemeMode.SYSTEM_DEFAULT.name
        GameSettings(
            soundEnabled = prefs[Keys.SOUND_ENABLED] ?: true,
            vibrationEnabled = prefs[Keys.VIBRATION_ENABLED] ?: true,
            defaultPlayerCount = (prefs[Keys.DEFAULT_PLAYER_COUNT] ?: 4).coerceIn(2, 4),
            defaultDifficulty = runCatching { AiDifficulty.valueOf(difficultyName) }.getOrDefault(AiDifficulty.MEDIUM),
            defaultHumanColor = runCatching { PlayerColor.valueOf(colorName) }.getOrDefault(PlayerColor.RED),
            themeMode = runCatching { AppThemeMode.valueOf(themeModeName) }.getOrDefault(AppThemeMode.SYSTEM_DEFAULT)
        )
    }

    val savedGameFlow: Flow<LudoGameState?> = context.ludoDataStore.data.map { prefs ->
        val json = prefs[Keys.SAVED_MATCH_JSON]
        if (json.isNullOrBlank()) null else GameStateJsonCodec.decode(json)
    }

    suspend fun updateSoundEnabled(enabled: Boolean) {
        context.ludoDataStore.edit { it[Keys.SOUND_ENABLED] = enabled }
    }

    suspend fun updateVibrationEnabled(enabled: Boolean) {
        context.ludoDataStore.edit { it[Keys.VIBRATION_ENABLED] = enabled }
    }

    suspend fun updateThemeMode(mode: AppThemeMode) {
        context.ludoDataStore.edit { it[Keys.THEME_MODE] = mode.name }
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
}
