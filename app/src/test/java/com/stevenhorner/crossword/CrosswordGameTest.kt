package com.stevenhorner.crossword

import com.stevenhorner.crossword.game.CrosswordGame
import com.stevenhorner.crossword.game.Scope
import com.stevenhorner.crossword.model.Difficulty
import com.stevenhorner.crossword.model.Direction
import com.stevenhorner.crossword.model.Layout
import com.stevenhorner.crossword.model.Puzzle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CrosswordGameTest {
    // A 3x3 with a block in the middle:
    //  C A T
    //  A # O
    //  B E E
    private val puzzle = Puzzle(
        id = "t", title = "Test", difficulty = Difficulty.EASY,
        rows = listOf("CAT", "A#O", "BEE"),
        clues = mapOf("CAT" to "c1", "BEE" to "c2", "CAB" to "c3", "TOE" to "c4"),
    )
    private val game = CrosswordGame(Layout(puzzle))

    @Test
    fun numbering() {
        val l = game.layout
        assertEquals(1, l.numbers[0])
        assertEquals(2, l.numbers[2])
        assertEquals(3, l.numbers[6])
        assertEquals(listOf("1A", "3A", "1D", "2D"), l.entries.map { it.label })
    }

    @Test
    fun typingAdvancesAndJumpsToNextWord() {
        var s = game.newState()
        s = game.type(s, 'c')
        assertEquals('C', s.letters[0])
        assertEquals(1, s.cursor)
        s = game.type(s, 'a'); s = game.type(s, 't')
        // 1A done: jump to 3A's first empty cell.
        assertEquals(6, s.cursor)
        assertEquals(Direction.ACROSS, s.direction)
    }

    @Test
    fun tapSameCellTogglesDirection() {
        var s = game.newState()
        s = game.select(s, 0)
        assertEquals(Direction.DOWN, s.direction)
        // Cell 3 is only in a down word, so selecting it forces DOWN.
        s = game.select(s.copy(direction = Direction.ACROSS), 3)
        assertEquals(Direction.DOWN, s.direction)
    }

    @Test
    fun backspaceClearsThenMovesBack() {
        var s = game.newState()
        s = game.type(s, 'C')
        s = game.backspace(s) // cursor at 1 (empty): move back and clear 0
        assertEquals(0, s.cursor)
        assertEquals(' ', s.letters[0])
    }

    @Test
    fun checkAndRevealAndSolve() {
        var s = game.newState()
        s = game.type(s, 'X')
        s = game.check(s, Scope.PUZZLE)
        assertEquals(setOf(0), s.wrong)
        s = game.reveal(s, Scope.PUZZLE)
        assertTrue(s.solved)
        assertTrue(s.wrong.isEmpty())
        assertEquals(game.layout.solution, s.letters)
    }

    @Test
    fun solvingByTyping() {
        var s = game.newState()
        "CATBEE".forEach { s = game.type(s, it) }
        assertFalse(s.solved)
        s = game.selectEntry(s, game.layout.entries.first { it.label == "1D" })
        assertEquals(3, s.cursor) // first empty cell of CAB
        s = game.type(s, 'A')
        s = game.selectEntry(s, game.layout.entries.first { it.label == "2D" })
        s = game.type(s, 'O')
        assertTrue(s.solved)
    }

    @Test
    fun nextEntryWraps() {
        var s = game.newState()
        s = game.nextEntry(s, -1)
        assertEquals("2D", game.currentEntry(s).label)
        s = game.nextEntry(s, 1)
        assertEquals("1A", game.currentEntry(s).label)
    }
}
