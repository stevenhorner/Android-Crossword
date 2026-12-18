package com.stevenhorner.crossword.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.stevenhorner.crossword.data.Settings

/** A plain card-style dialog with a title, scrolling body and buttons at the bottom. */
@Composable
private fun SimpleDialog(
    title: String,
    onDismiss: () -> Unit,
    buttons: @Composable () -> Unit,
    body: @Composable () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.padding(20.dp).widthIn(max = 460.dp),
        ) {
            Column(Modifier.padding(24.dp)) {
                Text(title, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onSurface)
                Spacer(Modifier.height(16.dp))
                Column(
                    Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(18.dp),
                ) { body() }
                Spacer(Modifier.height(20.dp))
                buttons()
            }
        }
    }
}

@Composable
fun HowToPlayDialog(onDismiss: () -> Unit) {
    SimpleDialog(
        title = "How to play",
        onDismiss = onDismiss,
        buttons = {
            Button(onClick = onDismiss, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) {
                Text("Got it", style = MaterialTheme.typography.titleMedium)
            }
        },
    ) {
        Step(1, "Tap a square to choose where to write. The squares for that answer light up.") { PictureSquares() }
        Step(2, "Type the letters on the keyboard at the bottom of the screen.") { PictureKeys() }
        Step(3, "To switch between Across and Down, tap the same square again, or tap a clue.") { PictureClue() }
        Step(4, "Stuck? Tap Check to see which letters are wrong, or Help to show a letter.") { PictureButtons() }
    }
}

@Composable
private fun Step(number: Int, text: String, picture: @Composable () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier.size(36.dp).background(MaterialTheme.colorScheme.primary, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                number.toString(),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimary,
            )
        }
        Spacer(Modifier.width(14.dp))
        Column {
            Text(text, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
            Spacer(Modifier.height(8.dp))
            picture()
        }
    }
}

@Composable
private fun MiniSquare(letter: String, highlight: Int) {
    val cs = MaterialTheme.colorScheme
    Box(
        Modifier
            .size(34.dp)
            .background(
                when (highlight) {
                    2 -> cs.tertiaryContainer
                    1 -> cs.primaryContainer
                    else -> cs.surface
                },
            )
            .border(1.dp, CrosswordTheme.colors.block),
        contentAlignment = Alignment.Center,
    ) {
        Text(letter, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = cs.onSurface)
    }
}

@Composable
private fun PictureSquares() {
    Row {
        MiniSquare("C", 1); MiniSquare("", 2); MiniSquare("", 1); MiniSquare("", 1)
    }
}

@Composable
private fun PictureKeys() {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        for (k in listOf("C", "A", "T")) {
            Box(
                Modifier
                    .size(width = 32.dp, height = 40.dp)
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh, RoundedCornerShape(6.dp))
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(6.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Text(k, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun PictureClue() {
    Row(
        Modifier
            .background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(10.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(6.dp))
                .padding(horizontal = 6.dp, vertical = 2.dp),
        ) {
            Text("1 Down", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onPrimary)
        }
        Spacer(Modifier.width(8.dp))
        Text("Pet that purrs", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onPrimaryContainer)
    }
}

@Composable
private fun PictureButtons() {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        for (label in listOf("Check", "Help")) {
            Box(
                Modifier
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(50))
                    .padding(horizontal = 14.dp, vertical = 6.dp),
            ) {
                Text(label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            }
        }
    }
}

@Composable
fun SettingsDialog(
    settings: Settings,
    onLargeText: (Boolean) -> Unit,
    onShowTimer: (Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    SimpleDialog(
        title = "Settings",
        onDismiss = onDismiss,
        buttons = {
            Button(onClick = onDismiss, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) {
                Text("Done", style = MaterialTheme.typography.titleMedium)
            }
        },
    ) {
        SwitchRow("Larger text", "Makes the words in the app bigger.", settings.largeText, onLargeText)
        HorizontalDivider()
        SwitchRow("Show timer", "Shows how long each puzzle takes.", settings.showTimer, onShowTimer)
    }
}

@Composable
private fun SwitchRow(title: String, detail: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    // The whole row is the touch target, not just the small switch.
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(role = Role.Switch) { onChange(!checked) }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
            Text(detail, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.width(12.dp))
        Switch(checked = checked, onCheckedChange = null)
    }
}

/** What the player can ask for from the Help button. */
enum class HelpAction { SHOW_LETTER, SHOW_WORD, SHOW_ALL, START_AGAIN, HOW_TO_PLAY }

@Composable
fun HelpDialog(onPick: (HelpAction) -> Unit, onDismiss: () -> Unit) {
    SimpleDialog(
        title = "Need a hand?",
        onDismiss = onDismiss,
        buttons = {
            TextButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
                Text("Close", style = MaterialTheme.typography.titleMedium)
            }
        },
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            HelpButton("Show this letter") { onPick(HelpAction.SHOW_LETTER) }
            HelpButton("Show this answer") { onPick(HelpAction.SHOW_WORD) }
            HelpButton("Show all the answers") { onPick(HelpAction.SHOW_ALL) }
            HelpButton("Start this puzzle again") { onPick(HelpAction.START_AGAIN) }
            HelpButton("How to play") { onPick(HelpAction.HOW_TO_PLAY) }
        }
    }
}

@Composable
private fun HelpButton(label: String, onClick: () -> Unit) {
    OutlinedButton(onClick = onClick, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) {
        Text(label, style = MaterialTheme.typography.titleMedium)
    }
}

/** "Are you sure?" with a plain explanation, so a stray tap never spoils a puzzle. */
@Composable
fun ConfirmDialog(title: String, message: String, confirmLabel: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    SimpleDialog(
        title = title,
        onDismiss = onDismiss,
        buttons = {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f).heightIn(min = 56.dp)) {
                    Text("Cancel", style = MaterialTheme.typography.titleMedium)
                }
                Button(onClick = onConfirm, modifier = Modifier.weight(1f).heightIn(min = 56.dp)) {
                    Text(confirmLabel, style = MaterialTheme.typography.titleMedium)
                }
            }
        },
    ) {
        Text(message, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
    }
}
