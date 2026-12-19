package com.stevenhorner.crossword.ui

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
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.IconButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.stevenhorner.crossword.model.Difficulty
import com.stevenhorner.crossword.model.Puzzle

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PuzzleListScreen(vm: CrosswordViewModel, onOpen: (String) -> Unit, onBack: () -> Unit) {
    val revision by vm.revision.collectAsState()
    val puzzles by vm.puzzles.collectAsState()
    val settings by vm.settings.collectAsState()
    val summaries = remember(revision, puzzles) { puzzles.associate { it.id to vm.summary(it) } }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
                title = { Text("All puzzles", style = MaterialTheme.typography.titleLarge) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
            )
        },
    ) { padding ->
        LazyColumn(
            contentPadding = PaddingValues(
                start = 16.dp, end = 16.dp,
                top = padding.calculateTopPadding(),
                bottom = padding.calculateBottomPadding() + 24.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            for (difficulty in Difficulty.entries) {
                val group = puzzles.filter { it.difficulty == difficulty }
                if (group.isEmpty()) continue
                item(key = "header-${difficulty.name}") {
                    SectionHeader(difficulty, group.count { summaries[it.id]?.solved == true }, group.size)
                }
                items(group, key = { it.id }) { puzzle ->
                    val summary = summaries[puzzle.id]
                    PuzzleCard(
                        puzzle, summary,
                        isNew = vm.isNew(puzzle, summary),
                        showTime = settings.showTimer,
                        onClick = { onOpen(puzzle.id) },
                    )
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
private fun PuzzleCard(puzzle: Puzzle, summary: PuzzleSummary?, isNew: Boolean, showTime: Boolean, onClick: () -> Unit) {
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
                        solved && showTime -> "Solved in ${formatTime(summary!!.seconds)}"
                        solved -> "Solved"
                        summary != null && summary.progress > 0f ->
                            "${(summary.progress * 100).toInt()}% filled" +
                                if (showTime) " · ${formatTime(summary.seconds)}" else ""
                        else -> "${puzzle.width}×${puzzle.height} · Not started"
                    },
                    style = MaterialTheme.typography.bodyMedium,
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
