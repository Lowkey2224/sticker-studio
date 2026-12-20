package com.lowkey.stickerstudio.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

// Placeholder – replaced by the full Material-3 dark theme in issue #6.
private val PlaceholderColorScheme = darkColorScheme()

@Composable
fun StickerStudioTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = PlaceholderColorScheme,
        content = content
    )
}
