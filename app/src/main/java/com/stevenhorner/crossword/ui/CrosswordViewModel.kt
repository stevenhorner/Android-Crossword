package com.stevenhorner.crossword.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.stevenhorner.crossword.data.ProgressStore
import com.stevenhorner.crossword.data.Puzzles
import com.stevenhorner.crossword.game.CrosswordGame
import com.stevenhorner.crossword.game.GameState
import com.stevenhorner.crossword.game.Scope
import com.stevenhorner.crossword.model.Entry
import com.stevenhorner.crossword.model.Layout
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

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
    private val layouts = Puzzles.all.associate { it.id to Layout(it) }

    var game: CrosswordGame? = null
        private set

    private val _state = MutableStateFlow<GameState?>(null)
    val state: StateFlow<GameState?> = _state.asStateFlow()

    /** Bumped whenever progress is saved, so the list can refresh. */
    private val _revision = MutableStateFlow(0)
    val revision: StateFlow<Int> = _revision.asStateFlow()

    fun summary(puzzleId: String): PuzzleSummary? {
        val s = store.load(puzzleId) ?: return null
        val g = CrosswordGame(layouts.getValue(puzzleId))
        if (s.letters.length != g.layout.size) return null
        return PuzzleSummary(g.progress(s), s.solved, s.elapsedSeconds, s.revealed.size, s.letters)
    }

    fun solvedCount(): Int = Puzzles.all.count { store.load(it.id)?.solved == true }

    /** The next unsolved puzzle after [currentId], wrapping around; null if all are solved. */
    fun nextUnsolvedId(currentId: String): String? {
        val all = Puzzles.all
        val start = all.indexOfFirst { it.id == currentId }
        return (1..all.size).map { all[(start + it) % all.size] }
            .firstOrNull { it.id != currentId && store.load(it.id)?.solved != true }?.id
    }

    fun openNext() {
        val current = _state.value?.puzzleId ?: return
        val next = nextUnsolvedId(current) ?: return
        close()
        open(next)
    }

    fun open(puzzleId: String) {
        val g = CrosswordGame(layouts.getValue(puzzleId))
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
