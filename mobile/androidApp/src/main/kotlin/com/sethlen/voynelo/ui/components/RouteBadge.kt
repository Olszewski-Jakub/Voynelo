package com.sethlen.voynelo.ui.components // pragma: allowlist secret

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/**
 * Shows a route short name with the published GTFS colour when that colour parses.
 * A missing or invalid colour stays unpainted; the label itself is never invented.
 */
@Composable
fun RouteBadge(
    label: String,
    color: String?,
    textColor: String?,
    modifier: Modifier = Modifier,
) {
    val background = publishedHexColor(color)
    if (background == null) {
        Text(label, modifier = modifier, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        return
    }
    val foreground = publishedHexColor(textColor) ?: if (background.luminance() > 0.55f) Color.Black else Color.White
    Text(
        label,
        modifier =
            modifier
                .background(background, RoundedCornerShape(6.dp))
                .padding(horizontal = 8.dp, vertical = 2.dp),
        color = foreground,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
    )
}

internal fun publishedHexColor(raw: String?): Color? {
    val hex = raw?.trim()?.removePrefix("#") ?: return null
    if (hex.length != 6) return null
    val value = hex.toIntOrNull(16) ?: return null
    return Color(0xFF000000.toInt() or value)
}
