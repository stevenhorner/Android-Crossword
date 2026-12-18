package com.stevenhorner.crossword.ui

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

private val Light = lightColorScheme(
    primary = Color(0xFF2B5BA8),
    secondary = Color(0xFF55606F),
    tertiary = Color(0xFFB4690E),
)
private val Dark = darkColorScheme(
    primary = Color(0xFFAAC7FF),
    secondary = Color(0xFFBDC7D9),
    tertiary = Color(0xFFFFB874),
)

@Composable
fun CrosswordTheme(content: @Composable () -> Unit) {
    val dark = isSystemInDarkTheme()
    val scheme = when {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ->
            if (dark) dynamicDarkColorScheme(LocalContext.current) else dynamicLightColorScheme(LocalContext.current)
        dark -> Dark
        else -> Light
    }
    MaterialTheme(colorScheme = scheme, content = content)
}

fun formatTime(seconds: Long): String = "%d:%02d".format(seconds / 60, seconds % 60)
