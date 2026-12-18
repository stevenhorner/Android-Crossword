package com.stevenhorner.crossword.game

import com.stevenhorner.crossword.model.Direction

/**
 * Snapshot of a player's progress on one puzzle.
 *
 * @param letters the player's grid, one char per cell: '#' for blocks, ' ' for empty.
 */
data class GameState(
    val puzzleId: String,
    val letters: String,
    val cursor: Int,
    val direction: Direction = Direction.ACROSS,
    val wrong: Set<Int> = emptySet(),
    val revealed: Set<Int> = emptySet(),
    val elapsedSeconds: Long = 0,
    val solved: Boolean = false,
)

enum class Scope { LETTER, WORD, PUZZLE }
