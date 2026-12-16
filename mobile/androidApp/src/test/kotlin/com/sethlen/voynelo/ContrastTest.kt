package com.sethlen.voynelo // pragma: allowlist secret

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.sethlen.voynelo.data.FreshnessKind // pragma: allowlist secret
import com.sethlen.voynelo.ui.components.freshnessBadgeColors // pragma: allowlist secret
import com.sethlen.voynelo.ui.theme.DarkColors // pragma: allowlist secret
import com.sethlen.voynelo.ui.theme.LightColors // pragma: allowlist secret
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** WCAG 2.x AA: 4.5:1 for normal-size text. */
class ContrastTest {
    private fun contrast(
        a: Color,
        b: Color,
    ): Double {
        val la = a.luminance().toDouble()
        val lb = b.luminance().toDouble()
        return (maxOf(la, lb) + 0.05) / (minOf(la, lb) + 0.05)
    }

    private fun assertAa(
        label: String,
        fg: Color,
        bg: Color,
    ) {
        val ratio = contrast(fg, bg)
        assertTrue("$label contrast %.2f < 4.5".format(ratio), ratio >= 4.5)
    }

    @Test
    fun freshnessBadgesMeetAaInBothModes() {
        for (dark in listOf(false, true)) { // pragma: allowlist secret
            FreshnessKind.entries.forEach { kind ->
                val colors = freshnessBadgeColors(kind, dark)
                assertAa("$kind dark=$dark", colors.content, colors.container)
            }
        }
    }

    @Test
    fun liveAndScheduledBadgesAreVisuallyDistinct() {
        for (dark in listOf(false, true)) { // pragma: allowlist secret
            val live = freshnessBadgeColors(FreshnessKind.LIVE_OPERATOR, dark)
            val scheduled = freshnessBadgeColors(FreshnessKind.SCHEDULED, dark)
            val stale = freshnessBadgeColors(FreshnessKind.STALE, dark)
            val cancelled = freshnessBadgeColors(FreshnessKind.CANCELLED, dark)
            assertNotEquals(live.container, scheduled.container)
            assertNotEquals(live.container, stale.container)
            assertNotEquals(stale.container, cancelled.container)
        }
    }

    @Test
    fun themeRolePairsMeetAaInBothModes() {
        mapOf("light" to LightColors, "dark" to DarkColors).forEach { (mode, scheme) ->
            rolePairs(scheme).forEach { (name, pair) ->
                assertAa("$mode $name", pair.first, pair.second)
            }
        }
    }

    private fun rolePairs(s: ColorScheme): Map<String, Pair<Color, Color>> =
        mapOf(
            "onPrimary/primary" to (s.onPrimary to s.primary),
            "onPrimaryContainer/primaryContainer" to (s.onPrimaryContainer to s.primaryContainer),
            "onSecondaryContainer/secondaryContainer" to (s.onSecondaryContainer to s.secondaryContainer),
            "onTertiaryContainer/tertiaryContainer" to (s.onTertiaryContainer to s.tertiaryContainer),
            "onErrorContainer/errorContainer" to (s.onErrorContainer to s.errorContainer),
            "onBackground/background" to (s.onBackground to s.background),
            "onSurface/surface" to (s.onSurface to s.surface),
            "onSurfaceVariant/surface" to (s.onSurfaceVariant to s.surface),
            "onSurfaceVariant/background" to (s.onSurfaceVariant to s.background),
            "onSurfaceVariant/surfaceContainer" to (s.onSurfaceVariant to s.surfaceContainer),
            "onSurface/surfaceContainer" to (s.onSurface to s.surfaceContainer),
            "error/surface" to (s.error to s.surface),
            "tertiary/surface" to (s.tertiary to s.surface),
            "primary/surface" to (s.primary to s.surface),
            "primary/background" to (s.primary to s.background),
        )
}
