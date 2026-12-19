package com.stevenhorner.crossword.ui

import android.app.Application
import android.os.SystemClock
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.stevenhorner.crossword.BuildConfig
import com.stevenhorner.crossword.data.ProgressStore
import com.stevenhorner.crossword.data.PuzzlePicker
import com.stevenhorner.crossword.data.PuzzleRepository
import com.stevenhorner.crossword.data.Settings
import com.stevenhorner.crossword.data.SettingsStore
import com.stevenhorner.crossword.game.CrosswordGame
import com.stevenhorner.crossword.game.GameState
import com.stevenhorner.crossword.game.Scope
import com.stevenhorner.crossword.model.Difficulty
import com.stevenhorner.crossword.model.Entry
import com.stevenhorner.crossword.model.Layout
import com.stevenhorner.crossword.model.Puzzle
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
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

/** One level's button on the home screen. */
data class LevelInfo(val difficulty: Difficulty, val solved: Int, val total: Int, val next: Puzzle?, val resuming: Boolean)

/** Today's puzzle on the home screen. */
data class DailyInfo(val puzzle: Puzzle, val started: Boolean, val solved: Boolean)

data class HomeInfo(val daily: DailyInfo?, val levels: List<LevelInfo>)

enum class Screen { HOME, ALL_PUZZLES }

class CrosswordViewModel(app: Application) : AndroidViewModel(app) {
    private val store = ProgressStore(app)
    private val settingsStore = SettingsStore(app)
    private val repository = PuzzleRepository(
        cacheFile = File(app.filesDir, "feed.json"),
        download = { PuzzleRepository.httpGet(BuildConfig.FEED_URL) },
    )

    val puzzles: StateFlow<List<Puzzle>> = repository.puzzles

    private val _settings = MutableStateFlow(settingsStore.load())
    val settings: StateFlow<Settings> = _settings.asStateFlow()

    private val _screen = MutableStateFlow(Screen.HOME)
    val screen: StateFlow<Screen> = _screen.asStateFlow()

    var game: CrosswordGame? = null
        private set

    private val _state = MutableStateFlow<GameState?>(null)
    val state: StateFlow<GameState?> = _state.asStateFlow()

    /** Bumped whenever progress is saved, so the lists can refresh. */
    private val _revision = MutableStateFlow(0)
    val revision: StateFlow<Int> = _revision.asStateFlow()

    val home: StateFlow<HomeInfo> = combine(puzzles, _revision) { p, _ -> buildHome(p) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, buildHome(puzzles.value))

    private var lastFeedCheck = 0L

    init {
        repository.loadCached()
    }

    /**
     * Quietly checks the feed for new puzzles, at most every 15 minutes. New puzzles simply
     * show up in the counts; nothing pops up either way.
     */
    fun refreshFeed() {
        val now = SystemClock.elapsedRealtime()
        if (lastFeedCheck != 0L && now - lastFeedCheck < 15 * 60_000) return
        lastFeedCheck = now
        viewModelScope.launch {
            if (repository.refresh() == null) lastFeedCheck = 0L // try again next time
        }
    }

    // ---- Settings ----

    private fun updateSettings(f: (Settings) -> Settings) {
        val next = f(_settings.value)
        _settings.value = next
        settingsStore.save(next)
    }

    fun setLargeText(on: Boolean) = updateSettings { it.copy(largeText = on) }
    fun setShowTimer(on: Boolean) = updateSettings { it.copy(showTimer = on) }
    fun markHelpSeen() = updateSettings { it.copy(seenHelp = true) }

    // ---- Navigation ----

    fun showAllPuzzles() { _screen.value = Screen.ALL_PUZZLES }
    fun showHome() { _screen.value = Screen.HOME }

    // ---- Puzzle choice ----

    private fun puzzle(id: String): Puzzle? = puzzles.value.firstOrNull { it.id == id }

    private fun status(id: String): PuzzlePicker.Status? {
        val s = store.load(id) ?: return null
        return PuzzlePicker.Status(started = s.letters.any { it != ' ' && it != '#' }, solved = s.solved)
    }

    private fun buildHome(all: List<Puzzle>): HomeInfo {
        val statuses = all.associate { it.id to status(it.id) }
        val levels = Difficulty.entries.map { d ->
            val group = all.filter { it.difficulty == d }
            val next = PuzzlePicker.nextIn(d, all, statuses::get)
            LevelInfo(
                difficulty = d,
                solved = group.count { statuses[it.id]?.solved == true },
                total = group.size,
                next = next,
                resuming = next != null && statuses[next.id]?.started == true,
            )
        }
        val today = LocalDate.now()
        val daily = PuzzlePicker.daily(today, settingsStore.daily, all, statuses::get)?.let { p ->
            if (settingsStore.daily != today to p.id) settingsStore.daily = today to p.id
            val st = statuses[p.id]
            DailyInfo(p, started = st?.started == true, solved = st?.solved == true)
        }
        return HomeInfo(daily, levels)
    }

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

    /** Solved and total puzzles at the same level as [puzzleId]. */
    fun levelProgress(puzzleId: String): Pair<Int, Int> {
        val level = puzzle(puzzleId)?.difficulty ?: return 0 to 0
        val group = puzzles.value.filter { it.difficulty == level }
        return group.count { store.load(it.id)?.solved == true } to group.size
    }

    /** The next puzzle at the same level as [currentId], or null if that level is finished. */
    fun nextInLevel(currentId: String): Puzzle? {
        val level = puzzle(currentId)?.difficulty ?: return null
        return PuzzlePicker.nextIn(level, puzzles.value, ::status, exclude = currentId)
    }

    fun openNext() {
        val current = _state.value?.puzzleId ?: return
        val next = nextInLevel(current) ?: return
        close()
        open(next.id)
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

    // ---- Playing ----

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
    fun reveal(scope: Scope) = update { reveal(it, scope) }
    fun reset() = update { reset(it) }

    /** Marks wrong letters in the whole puzzle and returns a plain-English result. */
    fun checkPuzzle(): String {
        update { check(it, Scope.PUZZLE) }
        val s = _state.value ?: return ""
        val filled = s.letters.count { it != ' ' && it != '#' }
        val wrong = s.wrong.size
        return when {
            filled == 0 -> "Fill in some letters first, then tap Check."
            wrong == 0 -> "Everything you've filled in so far is right."
            wrong == 1 -> "1 letter isn't right yet. It's marked in red."
            else -> "$wrong letters aren't right yet. They're marked in red."
        }
    }

    /** Called once per second while the puzzle screen is visible. */
    fun tick() = update { if (it.solved) it else it.copy(elapsedSeconds = it.elapsedSeconds + 1) }
}
