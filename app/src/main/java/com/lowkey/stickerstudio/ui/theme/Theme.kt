package com.lowkey.stickerstudio.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkColorScheme = darkColorScheme(
    primary = accent,
    onPrimary = bg,
    secondary = panelSelected,
    onSecondary = Color.White,
    background = bg,
    onBackground = Color.White,
    surface = panel,
    onSurface = Color.White,
    surfaceVariant = panelSelected,
    onSurfaceVariant = textDim,
    error = danger,
    onError = Color.White
)

@Composable
fun StickerStudioTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DarkColorScheme,
        typography = AppTypography,
        content = content
    )
}
