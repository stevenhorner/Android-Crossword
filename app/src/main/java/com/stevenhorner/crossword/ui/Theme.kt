package com.stevenhorner.crossword.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight

private val Light = lightColorScheme(
    primary = Color(0xFF1F3A68),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD6E3FF),
    onPrimaryContainer = Color(0xFF0E1F3D),
    secondary = Color(0xFF5A6273),
    secondaryContainer = Color(0xFFE2E6F0),
    tertiary = Color(0xFFB86E00),
    tertiaryContainer = Color(0xFFFFD999),
    onTertiaryContainer = Color(0xFF2E1A00),
    background = Color(0xFFF6F4EF),
    surface = Color(0xFFFFFFFF),
    surfaceVariant = Color(0xFFE9E6DF),
    surfaceContainer = Color(0xFFF1EEE7),
    surfaceContainerHigh = Color(0xFFE8E4DC),
    surfaceContainerHighest = Color(0xFFDDD9D0),
    onSurface = Color(0xFF1B1C1F),
    onSurfaceVariant = Color(0xFF5E5D59),
    outline = Color(0xFFB5B1A8),
    outlineVariant = Color(0xFFD5D1C8),
)

private val Dark = darkColorScheme(
    primary = Color(0xFFAFC6FF),
    onPrimary = Color(0xFF0E2550),
    primaryContainer = Color(0xFF2A4677),
    onPrimaryContainer = Color(0xFFD6E3FF),
    secondary = Color(0xFFBFC6D6),
    secondaryContainer = Color(0xFF3A4150),
    tertiary = Color(0xFFFFBA4A),
    tertiaryContainer = Color(0xFF7A4B00),
    onTertiaryContainer = Color(0xFFFFE2B8),
    background = Color(0xFF121316),
    surface = Color(0xFF1C1D21),
    surfaceVariant = Color(0xFF2C2D32),
    surfaceContainer = Color(0xFF1F2024),
    surfaceContainerHigh = Color(0xFF292A2F),
    surfaceContainerHighest = Color(0xFF34353A),
    onSurface = Color(0xFFE4E2DD),
    onSurfaceVariant = Color(0xFFB0AEA8),
    outline = Color(0xFF5C5B57),
    outlineVariant = Color(0xFF3E3D3A),
)

/** Extra colours that Material's scheme doesn't cover. */
@Immutable
data class CrosswordColors(
    val success: Color,
    val successContainer: Color,
    val onSuccessContainer: Color,
    val block: Color,
    val easy: Color,
    val medium: Color,
    val hard: Color,
    val confetti: List<Color>,
)

private val LightExtra = CrosswordColors(
    success = Color(0xFF2E7D4F),
    successContainer = Color(0xFFC9EFD6),
    onSuccessContainer = Color(0xFF0B2E19),
    block = Color(0xFF1B1C1F),
    easy = Color(0xFF2E7D4F),
    medium = Color(0xFF9A5C00),
    hard = Color(0xFFB3261E),
    confetti = listOf(
        Color(0xFF1F3A68), Color(0xFFFFB300), Color(0xFFE53935),
        Color(0xFF43A047), Color(0xFF1E88E5), Color(0xFF8E24AA),
    ),
)

private val DarkExtra = CrosswordColors(
    success = Color(0xFF7AD9A0),
    successContainer = Color(0xFF1D4A30),
    onSuccessContainer = Color(0xFFC9EFD6),
    block = Color(0xFF050506),
    easy = Color(0xFF7AD9A0),
    medium = Color(0xFFFFBA4A),
    hard = Color(0xFFFF8A80),
    confetti = listOf(
        Color(0xFFAFC6FF), Color(0xFFFFCA28), Color(0xFFFF7043),
        Color(0xFF66BB6A), Color(0xFF42A5F5), Color(0xFFBA68C8),
    ),
)

private val LocalCrosswordColors = staticCompositionLocalOf { LightExtra }

object CrosswordTheme {
    val colors: CrosswordColors
        @Composable @ReadOnlyComposable get() = LocalCrosswordColors.current
}

private val AppTypography = Typography().run {
    copy(
        headlineMedium = headlineMedium.copy(fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold),
        headlineSmall = headlineSmall.copy(fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold),
        titleLarge = titleLarge.copy(fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold),
    )
}

/**
 * @param largeText makes all text 30% bigger, on top of the phone's own font-size setting.
 *   The grid letters are sized to their squares, so they stay put.
 */
@Composable
fun CrosswordTheme(largeText: Boolean = false, content: @Composable () -> Unit) {
    val dark = isSystemInDarkTheme()
    val base = LocalDensity.current
    val density = if (largeText) Density(base.density, base.fontScale * 1.3f) else base
    CompositionLocalProvider(
        LocalCrosswordColors provides if (dark) DarkExtra else LightExtra,
        LocalDensity provides density,
    ) {
        MaterialTheme(
            colorScheme = if (dark) Dark else Light,
            typography = AppTypography,
            content = content,
        )
    }
}

fun formatTime(seconds: Long): String = "%d:%02d".format(seconds / 60, seconds % 60)
