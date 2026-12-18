package com.stevenhorner.crossword.data

import com.stevenhorner.crossword.model.Difficulty
import com.stevenhorner.crossword.model.Puzzle
import com.stevenhorner.crossword.model.PuzzleValidator
import org.json.JSONException
import org.json.JSONObject
import java.time.LocalDate
import java.time.format.DateTimeParseException

/**
 * Reads the puzzle feed (see puzzles/README.md for the format).
 *
 * Invalid puzzles are skipped and reported in [Result.errors] rather than failing the whole
 * feed, so one typo can't take every new puzzle away from players.
 */
object FeedParser {
    /** Highest feed format this app understands. */
    const val FORMAT_VERSION = 1

    data class Result(val puzzles: List<Puzzle>, val errors: List<String>, val usable: Boolean = true)

    /** @param reservedIds ids already in use (the built-in puzzles); feed puzzles may not reuse them. */
    fun parse(json: String, reservedIds: Set<String> = emptySet()): Result {
        val root = try {
            JSONObject(json)
        } catch (e: JSONException) {
            return Result(emptyList(), listOf("feed is not valid JSON: ${e.message}"), usable = false)
        }
        val version = root.optInt("version", -1)
        if (version < 1) return Result(emptyList(), listOf("feed is missing \"version\""), usable = false)
        if (version > FORMAT_VERSION) {
            return Result(emptyList(), listOf("feed version $version is newer than this app supports"), usable = false)
        }
        val array = root.optJSONArray("puzzles")
            ?: return Result(emptyList(), listOf("feed is missing \"puzzles\""), usable = false)

        val puzzles = mutableListOf<Puzzle>()
        val errors = mutableListOf<String>()
        val seen = reservedIds.toMutableSet()
        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i)
            if (obj == null) {
                errors += "puzzle #${i + 1}: not an object"
                continue
            }
            val label = obj.optString("id").ifBlank { "#${i + 1}" }
            val puzzle = try {
                read(obj)
            } catch (e: Exception) {
                errors += "puzzle $label: ${e.message}"
                continue
            }
            if (!seen.add(puzzle.id)) {
                errors += "puzzle $label: id is already used"
                continue
            }
            val problems = PuzzleValidator.problems(puzzle)
            if (problems.isNotEmpty()) {
                errors += problems.map { "puzzle $label: $it" }
                continue
            }
            puzzles += puzzle
        }
        return Result(puzzles, errors)
    }

    private fun read(o: JSONObject): Puzzle {
        val id = o.optString("id").trim()
        require(id.isNotEmpty()) { "missing \"id\"" }
        val difficulty = when (o.optString("difficulty").lowercase()) {
            "easy" -> Difficulty.EASY
            "medium" -> Difficulty.MEDIUM
            "hard" -> Difficulty.HARD
            else -> throw IllegalArgumentException("difficulty must be easy, medium or hard")
        }
        val rowsJson = o.optJSONArray("rows") ?: throw IllegalArgumentException("missing \"rows\"")
        val rows = List(rowsJson.length()) { rowsJson.getString(it).trim().uppercase() }
        val cluesJson = o.optJSONObject("clues") ?: throw IllegalArgumentException("missing \"clues\"")
        val clues = cluesJson.keys().asSequence().associate { it.trim().uppercase() to cluesJson.getString(it).trim() }
        val added = o.optString("added").takeIf { it.isNotBlank() }?.let {
            try {
                LocalDate.parse(it)
            } catch (e: DateTimeParseException) {
                throw IllegalArgumentException("\"added\" must be a date like 2026-12-18")
            }
        }
        return Puzzle(
            id = id,
            title = o.optString("title").trim(),
            difficulty = difficulty,
            rows = rows,
            clues = clues,
            added = added,
        )
    }
}
