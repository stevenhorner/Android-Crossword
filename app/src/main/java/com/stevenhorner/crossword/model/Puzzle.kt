package com.stevenhorner.crossword.model

import java.time.LocalDate

/**
 * A crossword puzzle definition.
 *
 * @param rows the solution grid, one string per row. '#' marks a black square;
 *   every other character is the answer letter for that cell.
 * @param clues clue text keyed by answer word (each answer is unique within a puzzle).
 */
data class Puzzle(
    val id: String,
    val title: String,
    val difficulty: Difficulty,
    val rows: List<String>,
    val clues: Map<String, String>,
    /** When the puzzle was published in the feed; null for built-in puzzles. */
    val added: LocalDate? = null,
) {
    val height: Int get() = rows.size
    val width: Int get() = rows.first().length
}

enum class Difficulty(val label: String) { EASY("Easy"), MEDIUM("Medium"), HARD("Hard") }

enum class Direction {
    ACROSS, DOWN;

    fun other(): Direction = if (this == ACROSS) DOWN else ACROSS
    val suffix: String get() = if (this == ACROSS) "A" else "D"
}

/** One answer slot in the grid. [cells] are flat indices (row * width + col). */
data class Entry(
    val number: Int,
    val direction: Direction,
    val cells: List<Int>,
    val answer: String,
    val clue: String,
) {
    val label: String get() = "$number${direction.suffix}"
}

/** Derived layout of a puzzle: numbering and entries, computed once. */
class Layout(val puzzle: Puzzle) {
    val width = puzzle.width
    val height = puzzle.height
    val size = width * height
    val solution: String = puzzle.rows.joinToString("")

    val numbers = IntArray(size)
    val entries: List<Entry>
    private val acrossAt = IntArray(size) { -1 }
    private val downAt = IntArray(size) { -1 }

    init {
        require(puzzle.rows.all { it.length == width }) { "Puzzle ${puzzle.id} is not rectangular" }
        val across = mutableListOf<Entry>()
        val down = mutableListOf<Entry>()
        var next = 1
        for (r in 0 until height) for (c in 0 until width) {
            val i = r * width + c
            if (isBlock(i)) continue
            val startsAcross = (c == 0 || isBlock(i - 1)) && c + 1 < width && !isBlock(i + 1)
            val startsDown = (r == 0 || isBlock(i - width)) && r + 1 < height && !isBlock(i + width)
            if (!startsAcross && !startsDown) continue
            numbers[i] = next
            if (startsAcross) {
                val cells = generateSequence(i) { it + 1 }
                    .takeWhile { it < (r + 1) * width && !isBlock(it) }.toList()
                across += makeEntry(next, Direction.ACROSS, cells)
            }
            if (startsDown) {
                val cells = generateSequence(i) { it + width }
                    .takeWhile { it < size && !isBlock(it) }.toList()
                down += makeEntry(next, Direction.DOWN, cells)
            }
            next++
        }
        entries = across + down
        entries.forEachIndexed { idx, e ->
            val map = if (e.direction == Direction.ACROSS) acrossAt else downAt
            e.cells.forEach { map[it] = idx }
        }
    }

    private fun makeEntry(number: Int, dir: Direction, cells: List<Int>): Entry {
        val answer = cells.map { solution[it] }.joinToString("")
        val clue = puzzle.clues[answer]
            ?: error("Puzzle ${puzzle.id} has no clue for $answer")
        return Entry(number, dir, cells, answer, clue)
    }

    fun isBlock(i: Int) = solution[i] == '#'
    fun row(i: Int) = i / width
    fun col(i: Int) = i % width

    /** Index into [entries] of the entry through cell [i] in [dir], or -1. */
    fun entryIndexAt(i: Int, dir: Direction): Int =
        if (dir == Direction.ACROSS) acrossAt[i] else downAt[i]

    fun entryAt(i: Int, dir: Direction): Entry? = entryIndexAt(i, dir).takeIf { it >= 0 }?.let { entries[it] }

    val firstCell: Int get() = entries.first().cells.first()
}
