package com.stevenhorner.crossword.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.stevenhorner.crossword.model.Difficulty

@Composable
fun HomeScreen(vm: CrosswordViewModel) {
    val home by vm.home.collectAsState()
    val settings by vm.settings.collectAsState()
    var showHelp by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }

    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "Crossword",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(start = 4.dp).weight(1f),
            )
            TopButton(Icons.Filled.Info, "Help") { showHelp = true }
            TopButton(Icons.Filled.Settings, "Settings") { showSettings = true }
        }

        home.daily?.let { DailyCard(it, onPlay = { vm.open(it.puzzle.id) }) }

        Text(
            "Or choose a level",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 4.dp, top = 8.dp),
        )
        for (level in home.levels) {
            if (level.total == 0) continue
            LevelCard(level, onPlay = { level.next?.let { vm.open(it.id) } })
        }

        Spacer(Modifier.height(4.dp))
        HomeButton(Icons.AutoMirrored.Filled.List, "See all puzzles", vm::showAllPuzzles, Modifier.fillMaxWidth())
    }

    // The first time the app opens, explain how to play.
    if (showHelp || !settings.seenHelp) {
        HowToPlayDialog(onDismiss = { showHelp = false; vm.markHelpSeen() })
    }
    if (showSettings) {
        SettingsDialog(
            settings = settings,
            onLargeText = vm::setLargeText,
            onShowTimer = vm::setShowTimer,
            onDismiss = { showSettings = false },
        )
    }
}

@Composable
private fun DailyCard(daily: DailyInfo, onPlay: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val dark = isSystemInDarkTheme()
    val bg = if (dark) cs.primaryContainer else cs.primary
    val onBg = if (dark) cs.onPrimaryContainer else cs.onPrimary
    val accent = if (dark) cs.tertiary else cs.tertiaryContainer
    val onAccent = if (dark) Color(0xFF2E1A00) else cs.onTertiaryContainer
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = bg),
        modifier = Modifier.fillMaxWidth(),
        onClick = onPlay,
    ) {
        Column(Modifier.padding(20.dp)) {
            Text(
                "TODAY'S PUZZLE",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = onBg.copy(alpha = 0.8f),
            )
            Spacer(Modifier.height(4.dp))
            Text(daily.puzzle.title, style = MaterialTheme.typography.headlineSmall, color = onBg)
            Text(
                "${daily.puzzle.difficulty.label} · ${daily.puzzle.width}×${daily.puzzle.height} grid",
                style = MaterialTheme.typography.bodyLarge,
                color = onBg.copy(alpha = 0.8f),
            )
            Spacer(Modifier.height(16.dp))
            if (daily.solved) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = accent, modifier = Modifier.size(28.dp))
                    Spacer(Modifier.width(10.dp))
                    Text(
                        "Solved! A new puzzle arrives tomorrow.",
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = onBg,
                    )
                }
            } else {
                Button(
                    onClick = onPlay,
                    colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = onAccent),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
                ) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        if (daily.started) "Carry on" else "Play today's puzzle",
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
            }
        }
    }
}

private fun Difficulty.description(): String = when (this) {
    Difficulty.EASY -> "Small grid, gentle clues"
    Difficulty.MEDIUM -> "Small grid, trickier clues"
    Difficulty.HARD -> "Bigger grid, more to solve"
}

@Composable
private fun LevelCard(level: LevelInfo, onPlay: () -> Unit) {
    val color = when (level.difficulty) {
        Difficulty.EASY -> CrosswordTheme.colors.easy
        Difficulty.MEDIUM -> CrosswordTheme.colors.medium
        Difficulty.HARD -> CrosswordTheme.colors.hard
    }
    val finished = level.next == null
    val onColor = if (isSystemInDarkTheme()) Color(0xFF121316) else Color.White
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier.fillMaxWidth(),
        onClick = onPlay,
        enabled = !finished,
    ) {
        Row(Modifier.height(IntrinsicSize.Min)) {
            Box(Modifier.width(8.dp).fillMaxHeight().background(color))
            Column(Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        level.difficulty.label,
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        "${level.solved} of ${level.total} done",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Text(
                    level.difficulty.description(),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(10.dp))
                LinearProgressIndicator(
                    progress = { if (level.total == 0) 0f else level.solved.toFloat() / level.total },
                    color = color,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    strokeCap = StrokeCap.Round,
                    gapSize = 0.dp,
                    drawStopIndicator = {},
                    modifier = Modifier.fillMaxWidth().height(8.dp),
                )
                Spacer(Modifier.height(14.dp))
                if (finished) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = color, modifier = Modifier.size(26.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            "All done. Well played!",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                } else {
                    Button(
                        onClick = onPlay,
                        colors = ButtonDefaults.buttonColors(containerColor = color, contentColor = onColor),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                    ) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            if (level.resuming) "Carry on" else "Play ${level.difficulty.label}",
                            style = MaterialTheme.typography.titleMedium,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeButton(icon: ImageVector, label: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    OutlinedButton(onClick = onClick, modifier = modifier.heightIn(min = 56.dp)) {
        Icon(icon, contentDescription = null)
        Spacer(Modifier.width(8.dp))
        Text(label, style = MaterialTheme.typography.titleMedium)
    }
}

/** An icon with its name written underneath, so nobody has to guess what it does. */
@Composable
private fun TopButton(icon: ImageVector, label: String, onClick: () -> Unit) {
    Column(
        Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .widthIn(min = 64.dp)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(28.dp))
        Text(label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
    }
}
