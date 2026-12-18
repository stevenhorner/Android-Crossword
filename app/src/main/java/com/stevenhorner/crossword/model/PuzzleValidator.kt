package com.stevenhorner.crossword.model

/** Checks a puzzle is playable. Used for built-in puzzles (in tests) and for every feed puzzle. */
object PuzzleValidator {
    const val MIN_SIZE = 3
    const val MAX_SIZE = 15

    /** Returns a list of problems; empty means the puzzle is valid. */
    fun problems(p: Puzzle): List<String> {
        val out = mutableListOf<String>()
        if (p.id.isBlank()) out += "missing id"
        if (p.title.isBlank()) out += "missing title"
        if (p.rows.isEmpty()) return out + "no rows"
        val width = p.rows.first().length
        if (p.rows.any { it.length != width }) return out + "rows are not all the same length"
        if (width !in MIN_SIZE..MAX_SIZE || p.rows.size !in MIN_SIZE..MAX_SIZE) {
            return out + "grid must be between ${MIN_SIZE}x$MIN_SIZE and ${MAX_SIZE}x$MAX_SIZE"
        }
        val bad = p.rows.joinToString("").filter { it != '#' && it !in 'A'..'Z' }.toSet()
        if (bad.isNotEmpty()) return out + "grid may only use A-Z and #, found: ${bad.joinToString("")}"

        val layout = try {
            Layout(p)
        } catch (e: IllegalStateException) {
            return out + (e.message ?: "invalid grid")
        } catch (e: IllegalArgumentException) {
            return out + (e.message ?: "invalid grid")
        }
        if (layout.entries.isEmpty()) return out + "grid has no words"

        val answers = layout.entries.map { it.answer }
        answers.groupingBy { it }.eachCount().filter { it.value > 1 }.keys.forEach {
            out += "answer $it appears more than once"
        }
        val unused = p.clues.keys - answers.toSet()
        if (unused.isNotEmpty()) out += "clues for answers not in the grid: ${unused.sorted().joinToString()}"
        p.clues.filterValues { it.isBlank() }.keys.forEach { out += "empty clue for $it" }

        val covered = layout.entries.flatMap { it.cells }.toSet()
        val orphans = (0 until layout.size).filter { !layout.isBlock(it) && it !in covered }
        if (orphans.isNotEmpty()) {
            out += "squares not in any word at " + orphans.joinToString { "row ${layout.row(it) + 1} col ${layout.col(it) + 1}" }
        }
        return out
    }
}
