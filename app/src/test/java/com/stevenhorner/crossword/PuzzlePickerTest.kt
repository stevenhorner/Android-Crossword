package com.stevenhorner.crossword

import com.stevenhorner.crossword.data.PuzzlePicker
import com.stevenhorner.crossword.data.PuzzlePicker.Status
import com.stevenhorner.crossword.model.Difficulty
import com.stevenhorner.crossword.model.Puzzle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class PuzzlePickerTest {
    private fun p(id: String, d: Difficulty) = Puzzle(id, id, d, listOf("AB", "CD"), emptyMap())

    private val easy = (1..3).map { p("e$it", Difficulty.EASY) }
    private val hard = (1..2).map { p("h$it", Difficulty.HARD) }
    private val all = easy + hard

    private val solved = Status(started = true, solved = true)
    private val underWay = Status(started = true, solved = false)

    @Test
    fun nextInLevelPrefersAPuzzleAlreadyUnderWay() {
        val status = mapOf("e1" to solved, "e3" to underWay)
        assertEquals("e3", PuzzlePicker.nextIn(Difficulty.EASY, all, status::get)?.id)
    }

    @Test
    fun nextInLevelSkipsSolvedAndExcluded() {
        val status = mapOf("e1" to solved)
        assertEquals("e3", PuzzlePicker.nextIn(Difficulty.EASY, all, status::get, exclude = "e2")?.id)
        assertEquals("h1", PuzzlePicker.nextIn(Difficulty.HARD, all, status::get)?.id)
    }

    @Test
    fun nextInLevelIsNullWhenTheLevelIsFinished() {
        val status = easy.associate { it.id to solved }
        assertNull(PuzzlePicker.nextIn(Difficulty.EASY, all, status::get))
        assertNull(PuzzlePicker.nextIn(Difficulty.MEDIUM, all, status::get))
    }

    @Test
    fun dailyKeepsTodaysChoiceEvenOnceSolved() {
        val today = LocalDate.of(2026, 12, 18)
        val status = mapOf("h2" to solved)
        assertEquals("h2", PuzzlePicker.daily(today, today to "h2", all, status::get)?.id)
    }

    @Test
    fun dailyPicksAFreshEasierPuzzleOnANewDay() {
        val today = LocalDate.of(2026, 12, 18)
        val status = mapOf("e1" to solved, "e2" to underWay)
        val pick = PuzzlePicker.daily(today, today.minusDays(1) to "e1", all, status::get)
        assertEquals("e3", pick?.id)
        // Same answer all day long, so the card doesn't change under the player.
        assertEquals(pick, PuzzlePicker.daily(today, null, all, status::get))
    }

    @Test
    fun dailyVariesByDateAndFallsBackWhenEasyLevelsAreDone() {
        val status = easy.associate { it.id to solved }
        val a = PuzzlePicker.daily(LocalDate.of(2026, 1, 1), null, all, status::get)
        val b = PuzzlePicker.daily(LocalDate.of(2026, 1, 2), null, all, status::get)
        assertEquals(setOf("h1", "h2"), setOf(a?.id, b?.id))
        assertNotEquals(a, b)
        assertNull(PuzzlePicker.daily(LocalDate.of(2026, 1, 1), null, all, all.associate { it.id to solved }::get))
    }
}
