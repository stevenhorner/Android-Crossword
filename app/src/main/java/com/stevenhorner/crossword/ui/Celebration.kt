package com.stevenhorner.crossword.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

/** Star rating for a solve: 3 with no help, 2 with a few revealed letters, 1 otherwise. */
fun starsFor(revealed: Int): Int = when {
    revealed == 0 -> 3
    revealed <= 3 -> 2
    else -> 1
}

@Composable
fun SolvedOverlay(
    puzzleTitle: String,
    level: String,
    seconds: Long?,
    revealed: Int,
    solvedCount: Int,
    total: Int,
    hasNext: Boolean,
    onNext: () -> Unit,
    onAllPuzzles: () -> Unit,
    onDismiss: () -> Unit,
) {
    val extra = CrosswordTheme.colors
    val stars = starsFor(revealed)

    val scrim = remember { Animatable(0f) }
    val cardScale = remember { Animatable(0.6f) }
    LaunchedEffect(Unit) {
        scrim.animateTo(1f, tween(250))
    }
    LaunchedEffect(Unit) {
        delay(120)
        cardScale.animateTo(1f, spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessLow))
    }

    Box(
        Modifier
            .fillMaxSize()
            .graphicsLayer { alpha = scrim.value }
            .background(Color.Black.copy(alpha = 0.5f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Card(
            shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 12.dp),
            modifier = Modifier
                .padding(28.dp)
                .widthIn(max = 380.dp)
                .graphicsLayer {
                    scaleX = cardScale.value
                    scaleY = cardScale.value
                    alpha = ((cardScale.value - 0.6f) / 0.4f).coerceIn(0f, 1f)
                }
                // Swallow taps so tapping the card doesn't dismiss it.
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {},
                ),
        ) {
            Column(
                Modifier.padding(horizontal = 24.dp, vertical = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Badge(stars == 3)
                Spacer(Modifier.height(20.dp))
                Text(
                    if (stars == 3) "Perfect solve!" else "Puzzle solved!",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    puzzleTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(16.dp))
                StarRow(stars)
                Spacer(Modifier.height(20.dp))
                Row(
                    Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surfaceContainer, RoundedCornerShape(16.dp))
                        .padding(vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                    if (seconds != null) Stat(formatTime(seconds), "Time")
                    Stat(revealed.toString(), "Letters shown")
                    Stat("$solvedCount/$total", "$level done")
                }
                Spacer(Modifier.height(24.dp))
                if (hasNext) {
                    Button(onClick = onNext, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
                        Text("Next $level puzzle", style = MaterialTheme.typography.titleMedium)
                    }
                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(onClick = onAllPuzzles, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
                        Text("Back to home", style = MaterialTheme.typography.titleMedium)
                    }
                } else {
                    Text(
                        "You've finished every $level puzzle!",
                        style = MaterialTheme.typography.bodyLarge,
                        color = extra.success,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(Modifier.height(12.dp))
                    Button(onClick = onAllPuzzles, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
                        Text("Back to home", style = MaterialTheme.typography.titleMedium)
                    }
                }
                TextButton(onClick = onDismiss) { Text("View grid") }
            }
        }
        Confetti(Modifier.fillMaxSize(), extra.confetti)
    }
}

@Composable
private fun Badge(perfect: Boolean) {
    val extra = CrosswordTheme.colors
    val pulse by rememberInfiniteTransition(label = "pulse").animateFloat(
        initialValue = 1f, targetValue = 1.08f,
        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
        label = "pulse",
    )
    Box(contentAlignment = Alignment.Center) {
        Box(
            Modifier
                .size(104.dp)
                .scale(pulse)
                .background(extra.successContainer.copy(alpha = 0.5f), CircleShape),
        )
        Box(
            Modifier
                .size(80.dp)
                .background(if (perfect) MaterialTheme.colorScheme.tertiary else extra.success, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                Icons.Filled.Star, contentDescription = null,
                tint = Color.White, modifier = Modifier.size(48.dp),
            )
        }
    }
}

@Composable
private fun StarRow(stars: Int) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        for (i in 0 until 3) {
            val scale = remember { Animatable(0f) }
            LaunchedEffect(Unit) {
                delay(450L + i * 180L)
                scale.animateTo(1f, spring(dampingRatio = 0.4f, stiffness = Spring.StiffnessMedium))
            }
            Icon(
                Icons.Filled.Star,
                contentDescription = if (i < stars) "Star earned" else "Star not earned",
                tint = if (i < stars) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.outlineVariant,
                modifier = Modifier.size(if (i == 1) 46.dp else 38.dp).scale(scale.value),
            )
        }
    }
}

@Composable
private fun Stat(value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

private class Piece(
    val x: Float, val delay: Float, val speed: Float, val sway: Float, val swayFreq: Float,
    val phase: Float, val spin: Float, val w: Float, val h: Float, val color: Color, val round: Boolean,
)

/** Falling confetti that plays once (about 4 seconds) and then disappears. */
@Composable
fun Confetti(modifier: Modifier, colors: List<Color>, count: Int = 140) {
    val pieces = remember {
        val r = Random(System.nanoTime())
        List(count) {
            Piece(
                x = r.nextFloat(),
                delay = r.nextFloat() * 0.9f,
                speed = 0.35f + r.nextFloat() * 0.35f,
                sway = 0.01f + r.nextFloat() * 0.03f,
                swayFreq = 1.5f + r.nextFloat() * 2.5f,
                phase = r.nextFloat() * 2f * PI.toFloat(),
                spin = (r.nextFloat() - 0.5f) * 720f,
                w = 6f + r.nextFloat() * 8f,
                h = 10f + r.nextFloat() * 10f,
                color = colors[r.nextInt(colors.size)],
                round = r.nextInt(4) == 0,
            )
        }
    }
    var t by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) {
        val start = withFrameNanos { it }
        while (t < 4.5f) {
            t = (withFrameNanos { it } - start) / 1e9f
        }
    }
    if (t >= 4.5f) return
    val density = androidx.compose.ui.platform.LocalDensity.current.density
    Canvas(modifier) {
        val fade = if (t > 3.5f) (4.5f - t).coerceIn(0f, 1f) else 1f
        for (p in pieces) {
            val life = t - p.delay
            if (life < 0f) continue
            val y = (-0.05f + life * p.speed) * size.height
            if (y > size.height + 40f) continue
            val x = (p.x + sin(life * p.swayFreq + p.phase) * p.sway) * size.width
            val c = p.color.copy(alpha = fade)
            rotate(p.spin * life, pivot = Offset(x, y)) {
                if (p.round) {
                    drawCircle(c, radius = p.w * density / 2f, center = Offset(x, y))
                } else {
                    drawRect(
                        c,
                        topLeft = Offset(x - p.w * density / 2f, y - p.h * density / 2f),
                        size = Size(p.w * density, p.h * density),
                    )
                }
            }
        }
    }
}

