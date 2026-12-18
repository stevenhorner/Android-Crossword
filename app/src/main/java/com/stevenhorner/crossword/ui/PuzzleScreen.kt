package com.stevenhorner.crossword.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.key.utf16CodePoint
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import android.view.HapticFeedbackConstants
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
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
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PuzzleScreen(vm: CrosswordViewModel, onBack: () -> Unit) {
    val state by vm.state.collectAsState()
    val settings by vm.settings.collectAsState()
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

    // When the puzzle goes from unsolved to solved: play the grid wave, then celebrate.
    // A puzzle that was already solved when opened shows the finished grid with no fanfare.
    val wave = remember(s.puzzleId) { Animatable(if (s.solved) 1f else 0f) }
    var wasSolved by rememberSaveable(s.puzzleId) { mutableStateOf(s.solved) }
    var showSolved by rememberSaveable(s.puzzleId) { mutableStateOf(false) }
    LaunchedEffect(s.puzzleId, s.solved) {
        if (s.solved && !wasSolved) {
            wasSolved = true
            wave.snapTo(0f)
            wave.animateTo(1f, tween(1100, easing = FastOutSlowInEasing))
            showSolved = true
        } else if (!s.solved) {
            wasSolved = false
            wave.snapTo(0f)
        }
    }

    var helpOpen by remember { mutableStateOf(false) }
    var howToPlay by remember { mutableStateOf(false) }
    var confirm by remember { mutableStateOf<HelpAction?>(null) }
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }

    Box(Modifier.fillMaxSize()) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            modifier = Modifier
                .focusRequester(focus)
                .focusable()
                .onKeyEvent { e -> handleKey(e.type, e.key, e.utf16CodePoint, vm) },
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
                    title = {
                        Text(
                            game.layout.puzzle.title,
                            style = MaterialTheme.typography.titleLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                    },
                    actions = {
                        if (settings.showTimer) TimerChip(s.elapsedSeconds, s.solved)
                        if (!s.solved) {
                            TextButton(onClick = {
                                val message = vm.checkPuzzle()
                                scope.launch {
                                    snackbar.currentSnackbarData?.dismiss()
                                    snackbar.showSnackbar(message)
                                }
                            }) { Text("Check", style = MaterialTheme.typography.titleMedium) }
                        }
                        TextButton(onClick = { helpOpen = true }) {
                            Text("Help", style = MaterialTheme.typography.titleMedium)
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
                    game, s, entry, wave.value,
                    onCellTap = vm::select,
                    modifier = Modifier
                        .padding(horizontal = 20.dp, vertical = 8.dp)
                        .align(Alignment.CenterHorizontally)
                        .widthIn(max = 440.dp)
                        .heightIn(max = 440.dp)
                        .aspectRatio(game.layout.width.toFloat() / game.layout.height),
                )
                Spacer(Modifier.height(8.dp))
                AnimatedContent(
                    targetState = s.solved,
                    transitionSpec = {
                        (fadeIn() + slideInVertically { it / 2 }) togetherWith (fadeOut() + slideOutVertically { -it / 2 })
                    },
                    label = "clueBar",
                ) { solved ->
                    if (solved) SolvedBanner(s.elapsedSeconds.takeIf { settings.showTimer }, s.revealed.size, onClick = { showSolved = true })
                    else ClueBar(
                        entry,
                        onPrev = vm::prevEntry,
                        onNext = vm::nextEntry,
                        onToggle = vm::toggleDirection,
                    )
                }
                ClueLists(game, s, entry, onSelect = vm::selectEntry, modifier = Modifier.weight(1f))
                Keyboard(enabled = !s.solved, onKey = vm::type, onBackspace = vm::backspace)
            }
        }

        // Messages sit just above the keyboard so they never cover the keys.
        SnackbarHost(
            snackbar,
            Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = KeyboardHeight),
        )

        if (showSolved) {
            val (solvedCount, total) = vm.levelProgress(s.puzzleId)
            SolvedOverlay(
                puzzleTitle = game.layout.puzzle.title,
                level = game.layout.puzzle.difficulty.label,
                seconds = s.elapsedSeconds.takeIf { settings.showTimer },
                revealed = s.revealed.size,
                solvedCount = solvedCount,
                total = total,
                hasNext = vm.nextInLevel(s.puzzleId) != null,
                onNext = { showSolved = false; vm.openNext() },
                onAllPuzzles = { showSolved = false; vm.showHome(); onBack() },
                onDismiss = { showSolved = false },
            )
        }
    }

    if (helpOpen) {
        HelpDialog(
            onPick = { action ->
                helpOpen = false
                if (action == HelpAction.HOW_TO_PLAY) howToPlay = true else confirm = action
            },
            onDismiss = { helpOpen = false },
        )
    }
    if (howToPlay) HowToPlayDialog(onDismiss = { howToPlay = false })
    confirm?.let { action ->
        val starsNote = "This may lower your stars for this puzzle."
        val (title, message, button) = when (action) {
            HelpAction.SHOW_LETTER -> Triple("Show this letter?", "The highlighted square will be filled in. $starsNote", "Show letter")
            HelpAction.SHOW_WORD -> Triple("Show this answer?", "The highlighted answer, ${entry.label.toSpokenLabel()}, will be filled in. $starsNote", "Show answer")
            HelpAction.SHOW_ALL -> Triple("Show all the answers?", "Every square will be filled in and the puzzle will be finished.", "Show all")
            else -> Triple("Start again?", "This clears all your letters from this puzzle.", "Start again")
        }
        ConfirmDialog(
            title = title,
            message = message,
            confirmLabel = button,
            onConfirm = {
                confirm = null
                when (action) {
                    HelpAction.SHOW_LETTER -> vm.reveal(Scope.LETTER)
                    HelpAction.SHOW_WORD -> vm.reveal(Scope.WORD)
                    HelpAction.SHOW_ALL -> vm.reveal(Scope.PUZZLE)
                    else -> vm.reset()
                }
            },
            onDismiss = { confirm = null },
        )
    }
}

/** "3A" becomes "3 Across", which reads better in a sentence. */
private fun String.toSpokenLabel(): String =
    dropLast(1) + if (endsWith("A")) " Across" else " Down"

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
private fun TimerChip(seconds: Long, solved: Boolean) {
    val extra = CrosswordTheme.colors
    Box(
        Modifier
            .background(
                if (solved) extra.successContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                RoundedCornerShape(50),
            )
            .padding(horizontal = 12.dp, vertical = 6.dp),
    ) {
        Text(
            formatTime(seconds),
            style = MaterialTheme.typography.labelLarge,
            fontFamily = FontFamily.Monospace,
            color = if (solved) extra.onSuccessContainer else MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun Grid(
    game: CrosswordGame,
    s: GameState,
    entry: Entry,
    wave: Float,
    onCellTap: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val layout = game.layout
    val colors = MaterialTheme.colorScheme
    val extra = CrosswordTheme.colors
    val wordCells = if (s.solved) emptySet() else entry.cells.toSet()
    val shape = RoundedCornerShape(12.dp)
    val span = (layout.width + layout.height - 2).coerceAtLeast(1)
    // In dark mode, lift empty squares a shade so they stand apart from the black blocks.
    val cellBase = if (isSystemInDarkTheme()) colors.surfaceContainerHighest else colors.surface
    BoxWithConstraints(
        modifier
            .shadow(8.dp, shape)
            .clip(shape)
            .background(extra.block)
            .border(2.dp, extra.block, shape),
    ) {
        val cell = maxWidth / layout.width
        val letterSize = with(LocalDensity.current) { (cell * 0.52f).toSp() }
        val numberSize = with(LocalDensity.current) { (cell * 0.2f).toSp() }
        Column {
            for (r in 0 until layout.height) {
                Row {
                    for (c in 0 until layout.width) {
                        val i = r * layout.width + c
                        if (layout.isBlock(i)) {
                            Box(Modifier.size(cell).background(extra.block))
                            continue
                        }
                        // Each cell's slice of the diagonal solve wave, 0..1.
                        val local = ((wave - (r + c).toFloat() / span * 0.6f) / 0.4f).coerceIn(0f, 1f)
                        val bump = if (local in 0f..1f) sin(local * PI).toFloat() else 0f
                        val bg = when {
                            s.solved -> lerp(cellBase, extra.successContainer, local)
                            i == s.cursor -> colors.tertiaryContainer
                            i in wordCells -> colors.primaryContainer
                            else -> cellBase
                        }
                        val letter = s.letters[i].takeIf { it != ' ' }?.toString() ?: ""
                        val textColor = when {
                            s.solved && local > 0.5f -> extra.onSuccessContainer
                            i in s.wrong -> colors.error
                            i in s.revealed -> colors.primary
                            else -> colors.onSurface
                        }
                        Box(
                            Modifier
                                .size(cell)
                                .padding(0.5.dp)
                                .graphicsLayer {
                                    val sc = 1f + 0.12f * bump
                                    scaleX = sc; scaleY = sc
                                }
                                .background(bg)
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
                                    fontWeight = FontWeight.Medium,
                                    color = colors.onSurfaceVariant,
                                    modifier = Modifier.padding(start = 4.dp, top = 2.dp),
                                )
                            }
                            Text(
                                letter,
                                fontSize = letterSize,
                                fontWeight = FontWeight.Bold,
                                color = textColor,
                                modifier = Modifier.align(Alignment.Center).padding(top = 4.dp),
                            )
                            // Corner dot marks wrong or revealed letters without relying on colour alone.
                            val dot = when {
                                i in s.wrong -> colors.error
                                i in s.revealed && !s.solved -> colors.primary
                                else -> null
                            }
                            if (dot != null) {
                                Box(
                                    Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(4.dp)
                                        .size(cell * 0.11f)
                                        .background(dot, CircleShape),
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
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
        shape = RoundedCornerShape(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.heightIn(min = 60.dp)) {
            IconButton(onClick = onPrev) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous clue")
            }
            Row(
                Modifier
                    .weight(1f)
                    .clickable(onClick = onToggle)
                    .padding(vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier
                        .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(8.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                ) {
                    Text(
                        entry.label,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                }
                Spacer(Modifier.width(10.dp))
                Text(
                    entry.clue,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
            IconButton(onClick = onNext) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next clue")
            }
        }
    }
}

@Composable
private fun SolvedBanner(seconds: Long?, revealed: Int, onClick: () -> Unit) {
    val extra = CrosswordTheme.colors
    val stars = starsFor(revealed)
    Surface(
        color = extra.successContainer,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
        shape = RoundedCornerShape(16.dp),
        onClick = onClick,
    ) {
        Row(
            Modifier.heightIn(min = 60.dp).padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                if (seconds != null) "Solved in ${formatTime(seconds)}" else "Solved!",
                style = MaterialTheme.typography.titleMedium,
                color = extra.onSuccessContainer,
                modifier = Modifier.weight(1f),
            )
            repeat(3) { i ->
                Icon(
                    Icons.Filled.Star,
                    contentDescription = null,
                    tint = if (i < stars) MaterialTheme.colorScheme.tertiary else extra.onSuccessContainer.copy(alpha = 0.25f),
                    modifier = Modifier.size(24.dp),
                )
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
    Row(modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp)) {
        for (dir in Direction.entries) {
            LazyColumn(Modifier.weight(1f)) {
                item {
                    Text(
                        if (dir == Direction.ACROSS) "ACROSS" else "DOWN",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                    )
                }
                items(game.layout.entries.filter { it.direction == dir }, key = { it.label }) { e ->
                    val filled = e.cells.all { s.letters[it] != ' ' }
                    val bg = when {
                        s.solved -> Color.Transparent
                        e == current -> MaterialTheme.colorScheme.primaryContainer
                        e == crossing -> MaterialTheme.colorScheme.surfaceVariant
                        else -> Color.Transparent
                    }
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 2.dp, vertical = 1.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(bg)
                            .clickable { onSelect(e) }
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                    ) {
                        Text(
                            e.number.toString(),
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.widthIn(min = 22.dp),
                        )
                        Text(
                            e.clue,
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (filled) MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
                            else MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }
        }
    }
}

private val KeyHeight = 56.dp
private val KeyboardHeight = KeyHeight * 3 + 8.dp * 2 + 16.dp

@Composable
private fun Keyboard(enabled: Boolean, onKey: (Char) -> Unit, onBackspace: () -> Unit) {
    val rows = listOf("QWERTYUIOP", "ASDFGHJKL", "ZXCVBNM")
    val view = LocalView.current
    // A short buzz on each key, so it's clear the tap registered (follows the phone's setting).
    val buzz = { view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP) }
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 4.dp, vertical = 8.dp)
                .graphicsLayer { alpha = if (enabled) 1f else 0.4f },
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            rows.forEachIndexed { index, row ->
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                ) {
                    if (index == 1) Spacer(Modifier.weight(0.5f))
                    row.forEach { ch -> KeyButton(ch.toString(), Modifier.weight(1f), enabled) { buzz(); onKey(ch) } }
                    if (index == 1) Spacer(Modifier.weight(0.5f))
                    if (index == 2) {
                        KeyButton(
                            "⌫", Modifier.weight(1.5f), enabled,
                            description = "Backspace", accent = true, onClick = { buzz(); onBackspace() },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun KeyButton(
    label: String,
    modifier: Modifier,
    enabled: Boolean,
    description: String? = null,
    accent: Boolean = false,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(8.dp)
    Box(
        modifier
            .padding(horizontal = 2.5.dp)
            .height(KeyHeight)
            .shadow(1.dp, shape)
            .background(
                if (accent) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surface,
                shape,
            )
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f), shape)
            .clickable(enabled = enabled, onClick = onClick)
            .then(if (description != null) Modifier.semantics { contentDescription = description } else Modifier),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label,
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}
