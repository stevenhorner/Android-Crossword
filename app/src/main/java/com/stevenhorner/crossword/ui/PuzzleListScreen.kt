package com.stevenhorner.crossword.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.stevenhorner.crossword.model.Difficulty
import com.stevenhorner.crossword.model.Puzzle

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PuzzleListScreen(vm: CrosswordViewModel, onOpen: (String) -> Unit) {
    val revision by vm.revision.collectAsState()
    val puzzles by vm.puzzles.collectAsState()
    val refreshing by vm.userRefreshing.collectAsState()
    val summaries = remember(revision, puzzles) { puzzles.associate { it.id to vm.summary(it) } }
    val solvedCount = summaries.values.count { it?.solved == true }
    val total = puzzles.size
    // Resume a puzzle in progress first, otherwise start the first unsolved one.
    val playPuzzle = puzzles.firstOrNull { summaries[it.id]?.let { s -> !s.solved && s.progress > 0f } == true }
        ?: puzzles.firstOrNull { summaries[it.id]?.solved != true }
    val resuming = playPuzzle != null && (summaries[playPuzzle.id]?.progress ?: 0f) > 0f

    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(Unit) {
        vm.messages.collect { snackbar.showSnackbar(it) }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        PullToRefreshBox(
            isRefreshing = refreshing,
            onRefresh = { vm.refreshFeed(userRequested = true) },
            modifier = Modifier.padding(top = padding.calculateTopPadding()),
        ) {
            LazyColumn(
                contentPadding = PaddingValues(
                    start = 16.dp, end = 16.dp,
                    top = 12.dp,
                    bottom = padding.calculateBottomPadding() + 24.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                item {
                    Text(
                        "Crossword",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.padding(start = 4.dp, bottom = 4.dp),
                    )
                }
                item {
                    HeroCard(
                        solved = solvedCount, total = total,
                        playLabel = when {
                            playPuzzle == null -> null
                            resuming -> "Continue: ${playPuzzle.title}"
                            else -> "Play: ${playPuzzle.title}"
                        },
                        onPlay = { playPuzzle?.let { onOpen(it.id) } },
                    )
                }
                for (difficulty in Difficulty.entries) {
                    val group = puzzles.filter { it.difficulty == difficulty }
                    if (group.isEmpty()) continue
                    item(key = "header-${difficulty.name}") {
                        SectionHeader(difficulty, group.count { summaries[it.id]?.solved == true }, group.size)
                    }
                    items(group, key = { it.id }) { puzzle ->
                        val summary = summaries[puzzle.id]
                        PuzzleCard(puzzle, summary, isNew = vm.isNew(puzzle, summary), onClick = { onOpen(puzzle.id) })
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroCard(solved: Int, total: Int, playLabel: String?, onPlay: () -> Unit) {
    val fraction by animateFloatAsState(
        targetValue = if (total == 0) 0f else solved.toFloat() / total,
        animationSpec = tween(800),
        label = "progress",
    )
    val cs = MaterialTheme.colorScheme
    val dark = isSystemInDarkTheme()
    val heroBg = if (dark) cs.primaryContainer else cs.primary
    val onHero = if (dark) cs.onPrimaryContainer else cs.onPrimary
    val accent = if (dark) cs.tertiary else cs.tertiaryContainer
    val onAccent = if (dark) Color(0xFF2E1A00) else cs.onTertiaryContainer
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = heroBg),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.size(84.dp)) {
                    val track = onHero.copy(alpha = 0.2f)
                    val arc = accent
                    Canvas(Modifier.size(84.dp)) {
                        val stroke = 9.dp.toPx()
                        val inset = stroke / 2
                        val arcSize = Size(size.width - stroke, size.height - stroke)
                        drawArc(track, 0f, 360f, false, Offset(inset, inset), arcSize, style = Stroke(stroke))
                        drawArc(
                            arc, -90f, 360f * fraction, false, Offset(inset, inset), arcSize,
                            style = Stroke(stroke, cap = StrokeCap.Round),
                        )
                    }
                    Text(
                        "$solved/$total",
                        style = MaterialTheme.typography.titleLarge,
                        color = onHero,
                    )
                }
                Spacer(Modifier.width(18.dp))
                Column {
                    Text(
                        when {
                            solved == total -> "All puzzles solved!"
                            solved == 0 -> "Ready to play?"
                            else -> "Nice progress"
                        },
                        style = MaterialTheme.typography.titleLarge,
                        color = onHero,
                    )
                    Text(
                        "$solved of $total puzzles solved",
                        style = MaterialTheme.typography.bodyMedium,
                        color = onHero.copy(alpha = 0.8f),
                    )
                }
            }
            if (playLabel != null) {
                Spacer(Modifier.height(16.dp))
                Button(
                    onClick = onPlay,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accent,
                        contentColor = onAccent,
                    ),
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                ) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(playLabel, style = MaterialTheme.typography.titleSmall, maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun SectionHeader(difficulty: Difficulty, solved: Int, total: Int) {
    val color = difficultyColor(difficulty)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(start = 4.dp, top = 14.dp, bottom = 2.dp),
    ) {
        Box(Modifier.size(10.dp).background(color, CircleShape))
        Spacer(Modifier.width(8.dp))
        Text(
            difficulty.label.uppercase(),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = color,
        )
        Spacer(Modifier.weight(1f))
        Text(
            "$solved/$total",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun difficultyColor(d: Difficulty): Color = when (d) {
    Difficulty.EASY -> CrosswordTheme.colors.easy
    Difficulty.MEDIUM -> CrosswordTheme.colors.medium
    Difficulty.HARD -> CrosswordTheme.colors.hard
}

@Composable
private fun PuzzleCard(puzzle: Puzzle, summary: PuzzleSummary?, isNew: Boolean, onClick: () -> Unit) {
    val extra = CrosswordTheme.colors
    val solved = summary?.solved == true
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            GridThumbnail(puzzle, summary)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(puzzle.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    if (isNew) {
                        Spacer(Modifier.width(8.dp))
                        NewBadge()
                    }
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    when {
                        solved -> "Solved in ${formatTime(summary!!.seconds)}"
                        summary != null && summary.progress > 0f ->
                            "${(summary.progress * 100).toInt()}% filled · ${formatTime(summary.seconds)}"
                        else -> "${puzzle.width}×${puzzle.height} · Not started"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (solved) extra.success else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (solved) {
                val stars = starsFor(summary!!.revealed)
                Row {
                    repeat(3) { i ->
                        Icon(
                            Icons.Filled.Star, contentDescription = null,
                            tint = if (i < stars) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.outlineVariant,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }
    }
}

/** Tiny picture of the grid: black squares, filled cells shaded, all green when solved. */
@Composable
private fun GridThumbnail(puzzle: Puzzle, summary: PuzzleSummary?) {
    val extra = CrosswordTheme.colors
    val dark = isSystemInDarkTheme()
    val empty = if (dark) MaterialTheme.colorScheme.surfaceContainerHighest else MaterialTheme.colorScheme.surfaceContainer
    val filled = if (dark) MaterialTheme.colorScheme.primary.copy(alpha = 0.6f) else MaterialTheme.colorScheme.primaryContainer
    val solvedColor = extra.successContainer
    val solution = remember(puzzle.id) { puzzle.rows.joinToString("") }
    val letters = summary?.letters?.takeIf { it.length == solution.length }
    val solved = summary?.solved == true
    Canvas(
        Modifier
            .size(56.dp)
            .background(extra.block, RoundedCornerShape(8.dp))
            .padding(3.dp),
    ) {
        val cw = size.width / puzzle.width
        val ch = size.height / puzzle.height
        val gap = 1.dp.toPx()
        for (i in solution.indices) {
            if (solution[i] == '#') continue
            val r = i / puzzle.width
            val c = i % puzzle.width
            val color = when {
                solved -> solvedColor
                letters != null && letters[i] != ' ' -> filled
                else -> empty
            }
            drawRoundRect(
                color,
                topLeft = Offset(c * cw + gap / 2, r * ch + gap / 2),
                size = Size(cw - gap, ch - gap),
                cornerRadius = CornerRadius(1.5.dp.toPx()),
            )
        }
    }
}

@Composable
private fun NewBadge() {
    Box(
        Modifier
            .background(MaterialTheme.colorScheme.tertiary, RoundedCornerShape(50))
            .padding(horizontal = 8.dp, vertical = 2.dp),
    ) {
        Text(
            "NEW",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onTertiary,
        )
    }
}
