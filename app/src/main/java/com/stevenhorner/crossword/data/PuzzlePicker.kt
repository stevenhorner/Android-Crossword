package com.stevenhorner.crossword.data

import com.stevenhorner.crossword.model.Difficulty
import com.stevenhorner.crossword.model.Puzzle
import java.time.LocalDate

/** Decides which puzzle to offer next. Free of Android so it can be unit tested. */
object PuzzlePicker {
    /** How far the player has got with one puzzle. */
    data class Status(val started: Boolean, val solved: Boolean)

    /**
     * The puzzle to play at [level]: one already under way, else the first unsolved one.
     * Returns null when every puzzle at that level is solved.
     */
    fun nextIn(
        level: Difficulty,
        puzzles: List<Puzzle>,
        status: (String) -> Status?,
        exclude: String? = null,
    ): Puzzle? {
        val group = puzzles.filter { it.difficulty == level && it.id != exclude }
        return group.firstOrNull { status(it.id)?.let { s -> s.started && !s.solved } == true }
            ?: group.firstOrNull { status(it.id)?.solved != true }
    }

    /**
     * Today's puzzle. Keeps [previous] when it was picked today, so the choice holds all day.
     * Otherwise picks one the player hasn't started, preferring Easy and Medium, chosen from
     * the date. Falls back to any unsolved puzzle; null only when everything is solved.
     */
    fun daily(
        today: LocalDate,
        previous: Pair<LocalDate, String>?,
        puzzles: List<Puzzle>,
        status: (String) -> Status?,
    ): Puzzle? {
        if (previous != null && previous.first == today) {
            puzzles.firstOrNull { it.id == previous.second }?.let { return it }
        }
        val fresh = puzzles.filter { status(it.id)?.started != true && status(it.id)?.solved != true }
        val pool = fresh.filter { it.difficulty != Difficulty.HARD }
            .ifEmpty { fresh }
            .ifEmpty { puzzles.filter { status(it.id)?.solved != true } }
        if (pool.isEmpty()) return null
        return pool[(today.toEpochDay().mod(pool.size.toLong())).toInt()]
    }
}
