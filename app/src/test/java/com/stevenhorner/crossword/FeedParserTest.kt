package com.stevenhorner.crossword

import com.stevenhorner.crossword.data.FeedParser
import com.stevenhorner.crossword.model.Difficulty
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class FeedParserTest {
    private fun puzzle(id: String, clues: String = GOOD_CLUES, rows: String = "\"CAT\",\"A#O\",\"BEE\"", difficulty: String = "easy") = """
        {"id":"$id","title":"T $id","difficulty":"$difficulty","added":"2026-12-18",
         "rows":[$rows],"clues":{$clues}}
    """

    private fun feed(vararg puzzles: String, version: Int = 1) =
        """{"version":$version,"puzzles":[${puzzles.joinToString(",")}]}"""

    @Test
    fun parsesValidFeed() {
        val r = FeedParser.parse(feed(puzzle("a"), puzzle("b", difficulty = "Hard")))
        assertTrue(r.usable)
        assertEquals(emptyList<String>(), r.errors)
        assertEquals(listOf("a", "b"), r.puzzles.map { it.id })
        assertEquals(Difficulty.HARD, r.puzzles[1].difficulty)
        assertEquals(LocalDate.of(2026, 12, 18), r.puzzles[0].added)
    }

    @Test
    fun skipsBadPuzzlesButKeepsGoodOnes() {
        val r = FeedParser.parse(
            feed(
                puzzle("missing-clue", clues = "\"CAT\":\"x\",\"BEE\":\"x\",\"CAB\":\"x\""),
                puzzle("extra-clue", clues = "$GOOD_CLUES,\"DOG\":\"x\""),
                puzzle("ragged", rows = "\"CAT\",\"A#\",\"BEE\""),
                puzzle("bad-difficulty", difficulty = "extreme"),
                puzzle("good"),
                puzzle("good"), // duplicate id
            )
        )
        assertTrue(r.usable)
        assertEquals(listOf("good"), r.puzzles.map { it.id })
        assertTrue(r.errors.any { it.startsWith("puzzle missing-clue") && "TOE" in it })
        assertTrue(r.errors.any { it.startsWith("puzzle extra-clue") && "DOG" in it })
        assertTrue(r.errors.any { it.startsWith("puzzle ragged") })
        assertTrue(r.errors.any { it.startsWith("puzzle bad-difficulty") })
        assertTrue(r.errors.any { it.startsWith("puzzle good") && "already used" in it })
    }

    @Test
    fun rejectsIdsUsedByBuiltInPuzzles() {
        val r = FeedParser.parse(feed(puzzle("mini-01")), reservedIds = setOf("mini-01"))
        assertTrue(r.puzzles.isEmpty())
        assertEquals(1, r.errors.size)
    }

    @Test
    fun brokenOrTooNewFeedIsUnusable() {
        assertFalse(FeedParser.parse("{not json").usable)
        assertFalse(FeedParser.parse("""{"puzzles":[]}""").usable)
        assertFalse(FeedParser.parse(feed(puzzle("a"), version = FeedParser.FORMAT_VERSION + 1)).usable)
    }

    @Test
    fun lowercaseGridAndAnswersAreAccepted() {
        val r = FeedParser.parse(
            feed(puzzle("lc", rows = "\"cat\",\"a#o\",\"bee\"", clues = GOOD_CLUES.lowercase()))
        )
        assertEquals(emptyList<String>(), r.errors)
        assertEquals("CAT", r.puzzles.single().rows.first())
    }

    companion object {
        const val GOOD_CLUES = "\"CAT\":\"Pet\",\"BEE\":\"Buzzer\",\"CAB\":\"Taxi\",\"TOE\":\"Digit\""
    }
}
