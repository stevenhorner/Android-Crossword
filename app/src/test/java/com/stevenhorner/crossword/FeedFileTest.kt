package com.stevenhorner.crossword

import com.stevenhorner.crossword.data.FeedParser
import com.stevenhorner.crossword.data.Puzzles
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.fail
import org.junit.Test
import java.io.File

/**
 * Checks the published feed in puzzles/feed.json. CI runs this on every change, so a broken
 * puzzle is caught before it reaches players.
 */
class FeedFileTest {
    private val feedFile = listOf(File("../puzzles/feed.json"), File("puzzles/feed.json")).first { it.exists() }

    @Test
    fun everyFeedPuzzleIsValid() {
        val text = feedFile.readText()
        val result = FeedParser.parse(text, reservedIds = Puzzles.all.map { it.id }.toSet())
        if (!result.usable || result.errors.isNotEmpty()) {
            fail("puzzles/feed.json has problems:\n" + result.errors.joinToString("\n") { "  - $it" })
        }
        val count = JSONObject(text).getJSONArray("puzzles").length()
        assertEquals(count, result.puzzles.size)
    }

    @Test
    fun everyFeedPuzzleHasAnAddedDate() {
        val missing = FeedParser.parse(feedFile.readText()).puzzles.filter { it.added == null }.map { it.id }
        if (missing.isNotEmpty()) fail("feed puzzles need an \"added\" date: ${missing.joinToString()}")
    }

    @Test
    fun noCluesLeftAsTodo() {
        val todo = FeedParser.parse(feedFile.readText()).puzzles.flatMap { p ->
            p.clues.filterValues { it.equals("TODO", ignoreCase = true) }.keys.map { "${p.id}: $it" }
        }
        if (todo.isNotEmpty()) fail("these clues still say TODO:\n" + todo.joinToString("\n") { "  - $it" })
    }
}
