package com.stevenhorner.crossword.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.stevenhorner.crossword.data.Puzzles

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PuzzleListScreen(vm: CrosswordViewModel, onOpen: (String) -> Unit) {
    val revision by vm.revision.collectAsState()
    val summaries = remember(revision) { Puzzles.all.associate { it.id to vm.summary(it.id) } }
    val solvedCount = summaries.values.count { it?.solved == true }

    Scaffold(
        topBar = { TopAppBar(title = { Text("Crossword") }) },
    ) { padding ->
        LazyColumn(
            contentPadding = PaddingValues(
                start = 16.dp, end = 16.dp,
                top = padding.calculateTopPadding() + 8.dp,
                bottom = padding.calculateBottomPadding() + 16.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Text(
                    "$solvedCount of ${Puzzles.all.size} solved",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            items(Puzzles.all, key = { it.id }) { puzzle ->
                val summary = summaries[puzzle.id]
                Card(onClick = { onOpen(puzzle.id) }, modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(puzzle.title, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "${puzzle.width}×${puzzle.height} · ${puzzle.difficulty.label}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            when {
                                summary?.solved == true -> {
                                    Text(formatTime(summary.seconds), style = MaterialTheme.typography.bodyMedium)
                                    Spacer(Modifier.width(8.dp))
                                    Icon(
                                        Icons.Filled.CheckCircle, contentDescription = "Solved",
                                        tint = if (summary.usedReveal) MaterialTheme.colorScheme.outline
                                        else MaterialTheme.colorScheme.primary,
                                    )
                                }
                                summary != null && summary.progress > 0f ->
                                    Text("In progress", style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                        if (summary != null && !summary.solved && summary.progress > 0f) {
                            Spacer(Modifier.padding(top = 8.dp))
                            LinearProgressIndicator(
                                progress = { summary.progress },
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            }
        }
    }
}
