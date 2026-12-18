package com.stevenhorner.crossword

import com.stevenhorner.crossword.data.PuzzleRepository
import com.stevenhorner.crossword.model.Difficulty
import com.stevenhorner.crossword.model.Puzzle
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.IOException

class PuzzleRepositoryTest {
    @get:Rule val tmp = TemporaryFolder()

    private val builtIn = listOf(
        Puzzle(
            "built-in", "Built in", Difficulty.EASY, listOf("CAT", "A#O", "BEE"),
            mapOf("CAT" to "c", "BEE" to "b", "CAB" to "c", "TOE" to "t"),
        ),
    )

    private fun feed(vararg ids: String) = """{"version":1,"puzzles":[${
        ids.joinToString(",") {
            """{"id":"$it","title":"$it","difficulty":"easy","rows":["CAT","A#O","BEE"],
               "clues":{"CAT":"c","BEE":"b","CAB":"c","TOE":"t"}}"""
        }
    }]}"""

    @Test
    fun refreshAddsFeedPuzzlesAndCachesThem() = runBlocking {
        val cache = tmp.root.resolve("feed.json")
        val repo = PuzzleRepository(cache, download = { feed("f1", "f2") }, builtIn = builtIn)
        assertEquals(listOf("built-in"), repo.puzzles.value.map { it.id })

        assertEquals(2, repo.refresh())
        assertEquals(listOf("built-in", "f1", "f2"), repo.puzzles.value.map { it.id })
        assertTrue(cache.exists())

        // A new app launch with no network still has the feed puzzles from the cache.
        val offline = PuzzleRepository(cache, download = { throw IOException("offline") }, builtIn = builtIn)
        offline.loadCached()
        assertEquals(listOf("built-in", "f1", "f2"), offline.puzzles.value.map { it.id })
        assertNull(offline.refresh())
        assertEquals(3, offline.puzzles.value.size)
        assertEquals(PuzzleRepository.Status.FAILED, offline.status.value)
    }

    @Test
    fun brokenFeedKeepsPreviousPuzzles() = runBlocking {
        val cache = tmp.root.resolve("feed.json")
        var body = feed("f1")
        val repo = PuzzleRepository(cache, download = { body }, builtIn = builtIn)
        repo.refresh()
        body = "{oops"
        assertNull(repo.refresh())
        assertEquals(listOf("built-in", "f1"), repo.puzzles.value.map { it.id })
        assertTrue(cache.readText().contains("f1"))
    }

    @Test
    fun countsOnlyNewPuzzles() = runBlocking {
        var body = feed("f1")
        val repo = PuzzleRepository(tmp.root.resolve("feed.json"), download = { body }, builtIn = builtIn)
        assertEquals(1, repo.refresh())
        assertEquals(0, repo.refresh())
        body = feed("f1", "f2", "f3")
        assertEquals(2, repo.refresh())
    }
}
