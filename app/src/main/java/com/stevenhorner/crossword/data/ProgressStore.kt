package com.stevenhorner.crossword.data

import android.content.Context
import androidx.core.content.edit
import com.stevenhorner.crossword.game.GameState
import com.stevenhorner.crossword.model.Direction

/** Saves each puzzle's progress in SharedPreferences. */
class ProgressStore(context: Context) {
    private val prefs = context.getSharedPreferences("progress", Context.MODE_PRIVATE)

    fun load(puzzleId: String): GameState? {
        val letters = prefs.getString("$puzzleId.letters", null) ?: return null
        return GameState(
            puzzleId = puzzleId,
            letters = letters,
            cursor = prefs.getInt("$puzzleId.cursor", 0),
            direction = Direction.entries[prefs.getInt("$puzzleId.direction", 0)],
            wrong = decode(prefs.getString("$puzzleId.wrong", "")),
            revealed = decode(prefs.getString("$puzzleId.revealed", "")),
            elapsedSeconds = prefs.getLong("$puzzleId.time", 0),
            solved = prefs.getBoolean("$puzzleId.solved", false),
        )
    }

    fun save(s: GameState) {
        prefs.edit {
            putString("${s.puzzleId}.letters", s.letters)
            putInt("${s.puzzleId}.cursor", s.cursor)
            putInt("${s.puzzleId}.direction", s.direction.ordinal)
            putString("${s.puzzleId}.wrong", s.wrong.joinToString(","))
            putString("${s.puzzleId}.revealed", s.revealed.joinToString(","))
            putLong("${s.puzzleId}.time", s.elapsedSeconds)
            putBoolean("${s.puzzleId}.solved", s.solved)
        }
    }

    private fun decode(s: String?): Set<Int> =
        s.orEmpty().split(',').mapNotNull { it.toIntOrNull() }.toSet()
}
