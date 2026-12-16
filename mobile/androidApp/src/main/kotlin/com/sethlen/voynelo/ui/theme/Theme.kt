package com.sethlen.voynelo.ui.theme // pragma: allowlist secret

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Every role is set explicitly: unset roles fall back to the M3 baseline purple palette,
// which leaked into navigation bars, banners and containers in both modes.
internal val LightColors: ColorScheme =
    lightColorScheme(
        primary = TealDeep,
        onPrimary = Color.White,
        primaryContainer = Cloud,
        onPrimaryContainer = TealDeep,
        inversePrimary = Aqua,
        secondary = TealContainer,
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFCCF5EE),
        onSecondaryContainer = TealDeep,
        tertiary = AmberDeep,
        onTertiary = Color.White,
        tertiaryContainer = Color(0xFFFFE8C2),
        onTertiaryContainer = Color(0xFF3D2600),
        background = Mist,
        onBackground = Ink,
        surface = Color.White,
        onSurface = Ink,
        surfaceVariant = Color(0xFFDCE8E6),
        onSurfaceVariant = Color(0xFF3F4F4C),
        surfaceTint = TealDeep,
        inverseSurface = Color(0xFF253331),
        inverseOnSurface = Color(0xFFEAF2F0),
        error = Danger,
        onError = Color.White,
        errorContainer = Color(0xFFF9DEDC),
        onErrorContainer = Color(0xFF410E0B),
        outline = Color(0xFF6F7F7C),
        outlineVariant = Color(0xFFBFCBC8),
        scrim = Color.Black,
        surfaceBright = Color.White,
        surfaceDim = Color(0xFFD5DEDC),
        surfaceContainerLowest = Color.White,
        surfaceContainerLow = Color(0xFFF5FAF9),
        surfaceContainer = Color(0xFFEEF5F3),
        surfaceContainerHigh = Color(0xFFE8F0EE),
        surfaceContainerHighest = Color(0xFFE2EBE9),
    )

internal val DarkColors: ColorScheme =
    darkColorScheme(
        primary = Aqua,
        onPrimary = TealDeep,
        primaryContainer = TealContainer,
        onPrimaryContainer = Aqua,
        inversePrimary = TealDeep,
        secondary = Aqua,
        onSecondary = TealDeep,
        secondaryContainer = Color(0xFF1E4A46),
        onSecondaryContainer = Color(0xFFCCF5EE),
        tertiary = AmberSoft,
        onTertiary = Color(0xFF452B00),
        tertiaryContainer = Color(0xFF4A3200),
        onTertiaryContainer = Color(0xFFFFDDB0),
        background = Color(0xFF041F1D),
        onBackground = Color(0xFFE7F3F1),
        surface = Color(0xFF0A2E2B),
        onSurface = Color(0xFFE7F3F1),
        surfaceVariant = Color(0xFF1F3B38),
        onSurfaceVariant = Color(0xFFB8CCC8),
        surfaceTint = Aqua,
        inverseSurface = Color(0xFFE7F3F1),
        inverseOnSurface = Color(0xFF253331),
        error = Color(0xFFF2B8B5),
        onError = Color(0xFF601410),
        errorContainer = Color(0xFF8C1D18),
        onErrorContainer = Color(0xFFF9DEDC),
        outline = Color(0xFF829693),
        outlineVariant = Color(0xFF3A4F4C),
        scrim = Color.Black,
        surfaceBright = Color(0xFF1F4A46),
        surfaceDim = Color(0xFF041F1D),
        surfaceContainerLowest = Color(0xFF031816),
        surfaceContainerLow = Color(0xFF082724),
        surfaceContainer = Color(0xFF0C2F2C),
        surfaceContainerHigh = Color(0xFF143836),
        surfaceContainerHighest = Color(0xFF1C4340),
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
