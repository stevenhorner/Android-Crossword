package com.stevenhorner.crossword.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.key.utf16CodePoint
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.stevenhorner.crossword.game.CrosswordGame
import com.stevenhorner.crossword.game.GameState
import com.stevenhorner.crossword.game.Scope
import com.stevenhorner.crossword.model.Direction
import com.stevenhorner.crossword.model.Entry
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PuzzleScreen(vm: CrosswordViewModel, onBack: () -> Unit) {
    val state by vm.state.collectAsState()
    val s = state ?: return
    val game = vm.game ?: return
    val entry = game.currentEntry(s)

    // Timer: runs only while the screen is resumed and the puzzle is unsolved.
    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(s.puzzleId, s.solved) {
        if (s.solved) return@LaunchedEffect
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (true) {
                delay(1000)
                vm.tick()
            }
        }
    }

    // Show the "solved" dialog when the puzzle goes from unsolved to solved.
    var wasSolved by rememberSaveable(s.puzzleId) { mutableStateOf(s.solved) }
    var showSolved by rememberSaveable(s.puzzleId) { mutableStateOf(false) }
    LaunchedEffect(s.solved) {
        if (s.solved && !wasSolved) showSolved = true
        wasSolved = s.solved
    }

    var menuOpen by remember { mutableStateOf(false) }
    var confirmReset by remember { mutableStateOf(false) }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }

    Scaffold(
        modifier = Modifier
            .focusRequester(focus)
            .focusable()
            .onKeyEvent { e -> handleKey(e.type, e.key, e.utf16CodePoint, vm) },
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(game.layout.puzzle.title)
                        Text(
                            formatTime(s.elapsedSeconds) + if (s.solved) " · Solved" else "",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = { menuOpen = true }) {
                        Icon(Icons.Filled.MoreVert, contentDescription = "Options")
                    }
                    DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                        listOf(
                            "Check letter" to { vm.check(Scope.LETTER) },
                            "Check word" to { vm.check(Scope.WORD) },
                            "Check puzzle" to { vm.check(Scope.PUZZLE) },
                            "Reveal letter" to { vm.reveal(Scope.LETTER) },
                            "Reveal word" to { vm.reveal(Scope.WORD) },
                            "Reveal puzzle" to { vm.reveal(Scope.PUZZLE) },
                            "Reset puzzle" to { confirmReset = true },
                        ).forEachIndexed { i, (label, action) ->
                            if (i == 3 || i == 6) HorizontalDivider()
                            DropdownMenuItem(
                                text = { Text(label) },
                                onClick = { menuOpen = false; action() },
                            )
                        }
                    }
                },
            )
        },
    ) { padding ->
        Column(
            Modifier
                .padding(top = padding.calculateTopPadding())
                .fillMaxSize(),
        ) {
            Grid(
                game, s, entry,
                onCellTap = vm::select,
                modifier = Modifier
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .align(Alignment.CenterHorizontally)
                    .widthIn(max = 420.dp)
                    .heightIn(max = 420.dp)
                    .aspectRatio(game.layout.width.toFloat() / game.layout.height),
            )
            ClueBar(
                entry,
                onPrev = vm::prevEntry,
                onNext = vm::nextEntry,
                onToggle = vm::toggleDirection,
            )
            ClueLists(game, s, entry, onSelect = vm::selectEntry, modifier = Modifier.weight(1f))
            Keyboard(onKey = vm::type, onBackspace = vm::backspace)
        }
    }

    if (showSolved) {
        AlertDialog(
            onDismissRequest = { showSolved = false },
            confirmButton = { TextButton(onClick = { showSolved = false }) { Text("Nice") } },
            dismissButton = { TextButton(onClick = { showSolved = false; onBack() }) { Text("More puzzles") } },
            title = { Text("Solved!") },
            text = {
                Text(
                    if (s.revealed.isEmpty()) "You finished in ${formatTime(s.elapsedSeconds)}."
                    else "Finished in ${formatTime(s.elapsedSeconds)}, with ${s.revealed.size} letter(s) revealed."
                )
            },
        )
    }
    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            confirmButton = {
                TextButton(onClick = { confirmReset = false; vm.reset(); wasSolved = false }) { Text("Reset") }
            },
            dismissButton = { TextButton(onClick = { confirmReset = false }) { Text("Cancel") } },
            title = { Text("Reset puzzle?") },
            text = { Text("This clears all your letters and the timer.") },
        )
    }
}

private fun handleKey(type: KeyEventType, key: Key, codePoint: Int, vm: CrosswordViewModel): Boolean {
    if (type != KeyEventType.KeyDown) return false
    when (key) {
        Key.Backspace, Key.Delete -> vm.backspace()
        Key.Tab, Key.Enter -> vm.nextEntry()
        Key.Spacebar -> vm.toggleDirection()
        else -> {
            val c = codePoint.toChar()
            if (c in 'a'..'z' || c in 'A'..'Z') vm.type(c) else return false
        }
    }
    return true
}

@Composable
private fun Grid(
    game: CrosswordGame,
    s: GameState,
    entry: Entry,
    onCellTap: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val layout = game.layout
    val colors = MaterialTheme.colorScheme
    val wordCells = entry.cells.toSet()
    BoxWithConstraints(modifier.border(2.dp, colors.onSurface)) {
        val cell = maxWidth / layout.width
        val letterSize = with(LocalDensity.current) { (cell * 0.55f).toSp() }
        val numberSize = with(LocalDensity.current) { (cell * 0.22f).toSp() }
        Column {
            for (r in 0 until layout.height) {
                Row {
                    for (c in 0 until layout.width) {
                        val i = r * layout.width + c
                        if (layout.isBlock(i)) {
                            Box(Modifier.size(cell).background(colors.onSurface))
                            continue
                        }
                        val bg = when {
                            i == s.cursor -> colors.tertiaryContainer
                            i in wordCells -> colors.primaryContainer.copy(alpha = 0.6f)
                            s.solved -> colors.secondaryContainer.copy(alpha = 0.4f)
                            else -> colors.surface
                        }
                        val letter = s.letters[i].takeIf { it != ' ' }?.toString() ?: ""
                        val textColor = when {
                            i in s.wrong -> colors.error
                            i in s.revealed -> colors.primary
                            else -> colors.onSurface
                        }
                        Box(
                            Modifier
                                .size(cell)
                                .background(bg)
                                .border(0.5.dp, colors.outline)
                                .clickable { onCellTap(i) }
                                .semantics {
                                    contentDescription = buildString {
                                        if (layout.numbers[i] > 0) append("${layout.numbers[i]}, ")
                                        append(if (letter.isEmpty()) "empty" else letter)
                                    }
                                },
                        ) {
                            if (layout.numbers[i] > 0) {
                                Text(
                                    layout.numbers[i].toString(),
                                    fontSize = numberSize,
                                    lineHeight = numberSize,
                                    color = colors.onSurface,
                                    modifier = Modifier.padding(start = 3.dp, top = 1.dp),
                                )
                            }
                            Text(
                                letter,
                                fontSize = letterSize,
                                fontWeight = FontWeight.SemiBold,
                                color = textColor,
                                modifier = Modifier.align(Alignment.Center).padding(top = 4.dp),
                            )
                            if (i in s.wrong) {
                                // Corner dot marks wrong letters without relying on colour alone.
                                Box(
                                    Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(3.dp)
                                        .size(cell * 0.12f)
                                        .background(colors.error, RoundedCornerShape(50)),
                                )
                            } else if (i in s.revealed) {
                                Box(
                                    Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(3.dp)
                                        .size(cell * 0.12f)
                                        .background(colors.primary, RoundedCornerShape(50)),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ClueBar(entry: Entry, onPrev: () -> Unit, onNext: () -> Unit, onToggle: () -> Unit) {
    Surface(
        color = MaterialTheme.colorScheme.primaryContainer,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
        shape = RoundedCornerShape(8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onPrev) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous clue")
            }
            Text(
                "${entry.label}  ${entry.clue}",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier
                    .weight(1f)
                    .clickable(onClick = onToggle)
                    .padding(vertical = 12.dp),
            )
            IconButton(onClick = onNext) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next clue")
            }
        }
    }
}

@Composable
private fun ClueLists(
    game: CrosswordGame,
    s: GameState,
    current: Entry,
    onSelect: (Entry) -> Unit,
    modifier: Modifier = Modifier,
) {
    val crossing = game.layout.entryAt(s.cursor, current.direction.other())
    Row(modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp)) {
        for (dir in Direction.entries) {
            LazyColumn(Modifier.weight(1f)) {
                item {
                    Text(
                        if (dir == Direction.ACROSS) "ACROSS" else "DOWN",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(8.dp),
                    )
                }
                items(game.layout.entries.filter { it.direction == dir }, key = { it.label }) { e ->
                    val filled = e.cells.all { s.letters[it] != ' ' }
                    val bg = when (e) {
                        current -> MaterialTheme.colorScheme.primaryContainer
                        crossing -> MaterialTheme.colorScheme.surfaceVariant
                        else -> Color.Transparent
                    }
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .background(bg, RoundedCornerShape(6.dp))
                            .clickable { onSelect(e) }
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                    ) {
                        Text(
                            e.number.toString(),
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.widthIn(min = 20.dp),
                        )
                        Text(
                            e.clue,
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (filled) MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                            else MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun Keyboard(onKey: (Char) -> Unit, onBackspace: () -> Unit) {
    val rows = listOf("QWERTYUIOP", "ASDFGHJKL", "ZXCVBNM")
    Surface(color = MaterialTheme.colorScheme.surfaceContainerHigh) {
        Column(
            Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 3.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            rows.forEachIndexed { index, row ->
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                ) {
                    if (index == 1) Spacer(Modifier.weight(0.5f))
                    row.forEach { ch -> KeyButton(ch.toString(), Modifier.weight(1f)) { onKey(ch) } }
                    if (index == 1) Spacer(Modifier.weight(0.5f))
                    if (index == 2) KeyButton("⌫", Modifier.weight(1.5f), description = "Backspace", onClick = onBackspace)
                }
            }
        }
    }
}

@Composable
private fun KeyButton(label: String, modifier: Modifier, description: String? = null, onClick: () -> Unit) {
    Box(
        modifier
            .padding(horizontal = 2.dp)
            .height(48.dp)
            .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(6.dp))
            .clickable(onClick = onClick)
            .then(if (description != null) Modifier.semantics { contentDescription = description } else Modifier),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, fontSize = 18.sp, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center)
    }
}
