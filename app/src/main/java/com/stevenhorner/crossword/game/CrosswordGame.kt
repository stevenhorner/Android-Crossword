package com.stevenhorner.crossword.game

import com.stevenhorner.crossword.model.Direction
import com.stevenhorner.crossword.model.Entry
import com.stevenhorner.crossword.model.Layout

/** Pure game rules. Every operation returns a new [GameState]. */
class CrosswordGame(val layout: Layout) {

    fun newState(): GameState = GameState(
        puzzleId = layout.puzzle.id,
        letters = layout.solution.map { if (it == '#') '#' else ' ' }.joinToString(""),
        cursor = layout.firstCell,
    )

    fun currentEntry(s: GameState): Entry =
        layout.entryAt(s.cursor, s.direction) ?: layout.entryAt(s.cursor, s.direction.other())!!

    /** Tap on a cell: move there, or toggle direction if it is already selected. */
    fun select(s: GameState, cell: Int): GameState {
        if (cell !in 0 until layout.size || layout.isBlock(cell)) return s
        if (cell == s.cursor) {
            val other = s.direction.other()
            return if (layout.entryAt(cell, other) != null) s.copy(direction = other) else s
        }
        val dir = if (layout.entryAt(cell, s.direction) != null) s.direction else s.direction.other()
        return s.copy(cursor = cell, direction = dir)
    }

    fun toggleDirection(s: GameState): GameState = select(s, s.cursor)

    fun selectEntry(s: GameState, entry: Entry): GameState {
        val target = entry.cells.firstOrNull { s.letters[it] == ' ' } ?: entry.cells.first()
        return s.copy(cursor = target, direction = entry.direction)
    }

    fun type(s: GameState, ch: Char): GameState {
        if (s.solved || !ch.isLetter()) return s
        val i = s.cursor
        var next = s
        if (i !in s.revealed) {
            next = s.copy(letters = s.letters.replaceAt(i, ch.uppercaseChar()), wrong = s.wrong - i)
        }
        next = advance(next)
        return markSolved(next)
    }

    fun backspace(s: GameState): GameState {
        if (s.solved) return s
        val i = s.cursor
        if (s.letters[i] != ' ' && i !in s.revealed) {
            return s.copy(letters = s.letters.replaceAt(i, ' '), wrong = s.wrong - i)
        }
        val cells = currentEntry(s).cells
        val pos = cells.indexOf(i)
        if (pos <= 0) return s
        val prev = cells[pos - 1]
        return if (prev in s.revealed) s.copy(cursor = prev)
        else s.copy(cursor = prev, letters = s.letters.replaceAt(prev, ' '), wrong = s.wrong - prev)
    }

    /** After typing: go to the next empty cell in the word, else the next word with a gap. */
    private fun advance(s: GameState): GameState {
        val entry = currentEntry(s)
        val pos = entry.cells.indexOf(s.cursor)
        entry.cells.drop(pos + 1).firstOrNull { s.letters[it] == ' ' }?.let { return s.copy(cursor = it) }
        entry.cells.take(pos).firstOrNull { s.letters[it] == ' ' }?.let { return s.copy(cursor = it) }
        // Word complete: move on to the next entry that still has an empty cell.
        val start = layout.entries.indexOf(entry)
        for (k in 1..layout.entries.size) {
            val e = layout.entries[(start + k) % layout.entries.size]
            val empty = e.cells.firstOrNull { s.letters[it] == ' ' } ?: continue
            return s.copy(cursor = empty, direction = e.direction)
        }
        // Grid full: step forward within the word if possible.
        return if (pos + 1 < entry.cells.size) s.copy(cursor = entry.cells[pos + 1]) else s
    }

    fun nextEntry(s: GameState, delta: Int = 1): GameState {
        val entries = layout.entries
        val idx = entries.indexOf(currentEntry(s))
        val e = entries[((idx + delta) % entries.size + entries.size) % entries.size]
        return selectEntry(s, e)
    }

    private fun cellsIn(s: GameState, scope: Scope): List<Int> = when (scope) {
        Scope.LETTER -> listOf(s.cursor)
        Scope.WORD -> currentEntry(s).cells
        Scope.PUZZLE -> (0 until layout.size).filter { !layout.isBlock(it) }
    }

    /** Flag filled-in letters that don't match the solution. */
    fun check(s: GameState, scope: Scope): GameState {
        val bad = cellsIn(s, scope).filter { s.letters[it] != ' ' && s.letters[it] != layout.solution[it] }
        return s.copy(wrong = s.wrong + bad)
    }

    fun reveal(s: GameState, scope: Scope): GameState {
        if (s.solved) return s
        val cells = cellsIn(s, scope).filter { s.letters[it] != layout.solution[it] }
        if (cells.isEmpty()) return s
        val chars = s.letters.toCharArray()
        cells.forEach { chars[it] = layout.solution[it] }
        return markSolved(s.copy(letters = String(chars), revealed = s.revealed + cells, wrong = s.wrong - cells.toSet()))
    }

    fun reset(s: GameState): GameState = newState().copy(direction = s.direction)

    fun isFull(s: GameState) = ' ' !in s.letters
    fun isCorrect(s: GameState) = s.letters == layout.solution

    private fun markSolved(s: GameState) = if (isCorrect(s)) s.copy(solved = true) else s

    /** Fraction of non-block cells filled, 0..1. */
    fun progress(s: GameState): Float {
        val open = layout.solution.count { it != '#' }
        return s.letters.count { it != ' ' && it != '#' }.toFloat() / open
    }

    private fun String.replaceAt(i: Int, c: Char) = substring(0, i) + c + substring(i + 1)
}
