package com.stevenhorner.crossword.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.stevenhorner.crossword.BuildConfig
import com.stevenhorner.crossword.data.ProgressStore
import com.stevenhorner.crossword.data.PuzzleRepository
import com.stevenhorner.crossword.game.CrosswordGame
import com.stevenhorner.crossword.game.GameState
import com.stevenhorner.crossword.game.Scope
import com.stevenhorner.crossword.model.Entry
import com.stevenhorner.crossword.model.Layout
import com.stevenhorner.crossword.model.Puzzle
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File
import java.time.LocalDate

/** Summary shown on the puzzle list. */
data class PuzzleSummary(
    val progress: Float,
    val solved: Boolean,
    val seconds: Long,
    val revealed: Int,
    val letters: String,
)

class CrosswordViewModel(app: Application) : AndroidViewModel(app) {
    private val store = ProgressStore(app)
    private val repository = PuzzleRepository(
        cacheFile = File(app.filesDir, "feed.json"),
        download = { PuzzleRepository.httpGet(BuildConfig.FEED_URL) },
    )

    val puzzles: StateFlow<List<Puzzle>> = repository.puzzles

    /** True only while a pull-to-refresh is running; the launch-time check stays silent. */
    private val _userRefreshing = MutableStateFlow(false)
    val userRefreshing: StateFlow<Boolean> = _userRefreshing.asStateFlow()

    /** One-off messages for the list screen, e.g. "2 new puzzles". */
    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    var game: CrosswordGame? = null
        private set

    private val _state = MutableStateFlow<GameState?>(null)
    val state: StateFlow<GameState?> = _state.asStateFlow()

    /** Bumped whenever progress is saved, so the list can refresh. */
    private val _revision = MutableStateFlow(0)
    val revision: StateFlow<Int> = _revision.asStateFlow()

    init {
        repository.loadCached()
        refreshFeed(userRequested = false)
    }

    /** Checks the feed for new puzzles. Only a pull-to-refresh reports failures to the player. */
    fun refreshFeed(userRequested: Boolean) {
        viewModelScope.launch {
            if (userRequested) _userRefreshing.value = true
            val added = try {
                repository.refresh()
            } finally {
                if (userRequested) _userRefreshing.value = false
            }
            when {
                added == null && userRequested -> _messages.tryEmit("Couldn't check for new puzzles")
                added != null && added > 0 -> _messages.tryEmit(if (added == 1) "1 new puzzle added" else "$added new puzzles added")
                added == 0 && userRequested -> _messages.tryEmit("You're up to date")
            }
        }
    }

    private fun puzzle(id: String): Puzzle? = puzzles.value.firstOrNull { it.id == id }

    fun summary(puzzle: Puzzle): PuzzleSummary? {
        val s = store.load(puzzle.id) ?: return null
        val g = CrosswordGame(Layout(puzzle))
        if (s.letters.length != g.layout.size) return null
        return PuzzleSummary(g.progress(s), s.solved, s.elapsedSeconds, s.revealed.size, s.letters)
    }

    /** A feed puzzle added in the last two weeks that the player hasn't started. */
    fun isNew(puzzle: Puzzle, summary: PuzzleSummary?): Boolean {
        val added = puzzle.added ?: return false
        val fresh = !added.isBefore(LocalDate.now().minusDays(14))
        return fresh && (summary == null || summary.progress == 0f)
    }

    fun solvedCount(): Int = puzzles.value.count { store.load(it.id)?.solved == true }

    /** The next unsolved puzzle after [currentId], wrapping around; null if all are solved. */
    fun nextUnsolvedId(currentId: String): String? {
        val all = puzzles.value
        val start = all.indexOfFirst { it.id == currentId }
        return (1..all.size).map { all[(start + it).mod(all.size)] }
            .firstOrNull { it.id != currentId && store.load(it.id)?.solved != true }?.id
    }

    fun openNext() {
        val current = _state.value?.puzzleId ?: return
        val next = nextUnsolvedId(current) ?: return
        close()
        open(next)
    }

    fun open(puzzleId: String) {
        val p = puzzle(puzzleId) ?: return
        val g = CrosswordGame(Layout(p))
        game = g
        val saved = store.load(puzzleId)?.takeIf { it.letters.length == g.layout.size }
        _state.value = saved ?: g.newState()
    }

    fun close() {
        _state.value?.let(store::save)
        _state.value = null
        game = null
        _revision.value++
    }

    private inline fun update(f: CrosswordGame.(GameState) -> GameState) {
        val g = game ?: return
        val s = _state.value ?: return
        val next = g.f(s)
        if (next != s) {
            _state.value = next
            store.save(next)
        }
    }

    fun select(cell: Int) = update { select(it, cell) }
    fun selectEntry(entry: Entry) = update { selectEntry(it, entry) }
    fun toggleDirection() = update { toggleDirection(it) }
    fun type(ch: Char) = update { type(it, ch) }
    fun backspace() = update { backspace(it) }
    fun nextEntry() = update { nextEntry(it, 1) }
    fun prevEntry() = update { nextEntry(it, -1) }
    fun check(scope: Scope) = update { check(it, scope) }
    fun reveal(scope: Scope) = update { reveal(it, scope) }
    fun reset() = update { reset(it) }

    /** Called once per second while the puzzle screen is visible. */
    fun tick() = update { if (it.solved) it else it.copy(elapsedSeconds = it.elapsedSeconds + 1) }
}
