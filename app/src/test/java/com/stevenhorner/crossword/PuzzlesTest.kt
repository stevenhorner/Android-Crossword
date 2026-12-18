package com.stevenhorner.crossword

import com.stevenhorner.crossword.data.Puzzles
import com.stevenhorner.crossword.model.Layout
import com.stevenhorner.crossword.model.PuzzleValidator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PuzzlesTest {

    @Test
    fun puzzleIdsAreUnique() {
        assertEquals(Puzzles.all.size, Puzzles.all.map { it.id }.toSet().size)
    }

    @Test
    fun everyPuzzleBuildsAndEveryClueIsUsed() {
        for (p in Puzzles.all) {
            val layout = Layout(p) // throws if an entry has no clue
            val answers = layout.entries.map { it.answer }
            assertEquals("${p.id}: duplicate answers", answers.size, answers.toSet().size)
            assertEquals("${p.id}: unused clues", p.clues.keys, answers.toSet())
            assertTrue("${p.id}: letters only", layout.solution.all { it == '#' || it in 'A'..'Z' })
        }
    }

    @Test
    fun everyPuzzlePassesTheValidator() {
        for (p in Puzzles.all) {
            assertEquals("${p.id}: ${PuzzleValidator.problems(p)}", emptyList<String>(), PuzzleValidator.problems(p))
        }
    }

    @Test
    fun everyOpenCellIsInAWord() {
        for (p in Puzzles.all) {
            val layout = Layout(p)
            val covered = layout.entries.flatMap { it.cells }.toSet()
            for (i in 0 until layout.size) {
                if (!layout.isBlock(i)) assertTrue("${p.id}: cell $i not in any entry", i in covered)
            }
        }
    }
}
