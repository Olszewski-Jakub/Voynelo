package com.sethlen.voynelo.ui.theme // pragma: allowlist secret

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColors =
    lightColorScheme(
        primary = TealDeep,
        onPrimary = Color.White,
        primaryContainer = Cloud,
        onPrimaryContainer = TealDeep,
        secondary = Aqua,
        onSecondary = TealDeep,
        background = Mist,
        onBackground = Ink,
        surface = Color.White,
        onSurface = Ink,
        error = Danger,
    )

private val DarkColors =
    darkColorScheme(
        primary = Aqua,
        onPrimary = TealDeep,
        primaryContainer = TealContainer,
        onPrimaryContainer = Aqua,
        secondary = Aqua,
        onSecondary = TealDeep,
        background = Color(0xFF041F1D),
        onBackground = Color(0xFFE7F3F1),
        surface = Color(0xFF0A2E2B),
        onSurface = Color(0xFFE7F3F1),
        error = Color(0xFFF2B8B5),
    )

@Composable
fun VoyneloTheme( // pragma: allowlist secret
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        content = content,
    )
}
