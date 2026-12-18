package com.stevenhorner.crossword.data

import com.stevenhorner.crossword.model.Puzzle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/**
 * All playable puzzles: the built-in set plus any downloaded from the feed.
 *
 * The last good feed is cached in [cacheFile], so feed puzzles stay playable offline and
 * appear instantly on the next launch while a fresh copy downloads in the background.
 */
class PuzzleRepository(
    private val cacheFile: File,
    private val download: suspend () -> String,
    private val builtIn: List<Puzzle> = Puzzles.all,
) {
    enum class Status { IDLE, REFRESHING, OK, FAILED }

    private val _puzzles = MutableStateFlow(builtIn)
    val puzzles: StateFlow<List<Puzzle>> = _puzzles.asStateFlow()

    private val _status = MutableStateFlow(Status.IDLE)
    val status: StateFlow<Status> = _status.asStateFlow()

    private val builtInIds = builtIn.map { it.id }.toSet()

    /** Loads the cached feed, if any. Cheap enough to call on the main thread at startup. */
    fun loadCached() {
        val text = runCatching { cacheFile.takeIf { it.exists() }?.readText() }.getOrNull() ?: return
        apply(FeedParser.parse(text, builtInIds))
    }

    /**
     * Downloads the feed. On success the cache is replaced and the puzzle list updated.
     * @return how many puzzles are new since the previous list, or null if the download failed.
     */
    suspend fun refresh(): Int? {
        _status.value = Status.REFRESHING
        val text = try {
            withContext(Dispatchers.IO) { download() }
        } catch (e: Exception) {
            _status.value = Status.FAILED
            return null
        }
        val result = FeedParser.parse(text, builtInIds)
        if (!result.usable) {
            // Keep what we had: a broken or too-new feed shouldn't wipe out cached puzzles.
            _status.value = Status.FAILED
            return null
        }
        val before = _puzzles.value.map { it.id }.toSet()
        apply(result)
        withContext(Dispatchers.IO) {
            runCatching {
                val tmp = File(cacheFile.parentFile, cacheFile.name + ".tmp")
                tmp.writeText(text)
                tmp.renameTo(cacheFile)
            }
        }
        _status.value = Status.OK
        return _puzzles.value.count { it.id !in before }
    }

    private fun apply(result: FeedParser.Result) {
        if (!result.usable) return
        _puzzles.value = builtIn + result.puzzles
    }

    companion object {
        /** Plain HTTPS GET with short timeouts. */
        fun httpGet(url: String): String {
            val conn = URL(url).openConnection() as HttpURLConnection
            try {
                conn.connectTimeout = 10_000
                conn.readTimeout = 15_000
                conn.useCaches = false
                conn.setRequestProperty("Accept", "application/json")
                val code = conn.responseCode
                if (code != HttpURLConnection.HTTP_OK) throw java.io.IOException("HTTP $code")
                return conn.inputStream.bufferedReader().use { it.readText() }
            } finally {
                conn.disconnect()
            }
        }
    }
}
