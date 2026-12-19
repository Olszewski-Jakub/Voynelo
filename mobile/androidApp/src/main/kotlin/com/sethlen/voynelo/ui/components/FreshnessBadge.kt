package com.sethlen.voynelo.ui.components // pragma: allowlist secret

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import com.sethlen.voynelo.R // pragma: allowlist secret
import com.sethlen.voynelo.data.FreshnessKind // pragma: allowlist secret

data class BadgeColors(
    val container: Color,
    val content: Color,
)

/**
 * Freshness colours are explicit (not theme roles) so every pair can be contrast-tested
 * in both modes. The text label always carries the meaning; colour is secondary.
 */
fun freshnessBadgeColors(
    kind: FreshnessKind,
    dark: Boolean,
): BadgeColors =
    if (dark) {
        when (kind) {
            FreshnessKind.LIVE_OPERATOR -> BadgeColors(Color(0xFF0F5C57), Color(0xFFB8F7EC))
            FreshnessKind.PREDICTED -> BadgeColors(Color(0xFF23395F), Color(0xFFD6E2FF))
            FreshnessKind.SCHEDULED -> BadgeColors(Color(0xFF22302E), Color(0xFFD3DEDC))
            FreshnessKind.STALE -> BadgeColors(Color(0xFF4A3200), Color(0xFFFFDDB0))
            FreshnessKind.CANCELLED -> BadgeColors(Color(0xFF601410), Color(0xFFF9DEDC))
            FreshnessKind.UNKNOWN -> BadgeColors(Color(0xFF1F2A29), Color(0xFFC3CFCD))
        }
    } else {
        when (kind) {
            FreshnessKind.LIVE_OPERATOR -> BadgeColors(Color(0xFFCCF5EE), Color(0xFF073F3C))
            FreshnessKind.PREDICTED -> BadgeColors(Color(0xFFDDE7FF), Color(0xFF1A3A7A))
            FreshnessKind.SCHEDULED -> BadgeColors(Color(0xFFE6ECEB), Color(0xFF33413F))
            FreshnessKind.STALE -> BadgeColors(Color(0xFFFFE8C2), Color(0xFF5C3700))
            FreshnessKind.CANCELLED -> BadgeColors(Color(0xFFF9DEDC), Color(0xFF8C1D18))
            FreshnessKind.UNKNOWN -> BadgeColors(Color(0xFFECEFEE), Color(0xFF3F4F4C))
        }
    }

@Composable
fun FreshnessKind.catalogLabel(): String =
    stringResource(
        when (this) {
            FreshnessKind.SCHEDULED -> R.string.freshness_scheduled
            FreshnessKind.LIVE_OPERATOR -> R.string.freshness_live_operator
            FreshnessKind.PREDICTED -> R.string.freshness_predicted
            FreshnessKind.STALE -> R.string.freshness_stale
            FreshnessKind.CANCELLED -> R.string.freshness_cancelled
            FreshnessKind.UNKNOWN -> R.string.freshness_unknown
        },
    )

@Composable
fun FreshnessBadge(
    kind: FreshnessKind,
    modifier: Modifier = Modifier,
) {
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val colors = freshnessBadgeColors(kind, dark)
    val label = kind.catalogLabel()
    val accessibility = stringResource(R.string.freshness_accessibility, label)
    Surface(
        color = colors.container,
        contentColor = colors.content,
        shape = RoundedCornerShape(4.dp),
        modifier = modifier.clearAndSetSemantics { contentDescription = accessibility },
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
        )
    }
}
