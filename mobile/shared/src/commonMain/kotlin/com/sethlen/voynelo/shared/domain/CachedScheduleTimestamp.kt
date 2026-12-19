package com.sethlen.voynelo.shared.domain // pragma: allowlist secret

/**
 * Visible timestamp for cached schedule boards.
 * A missing or non-positive fetch time stays unavailable; it is never invented.
 */
fun cachedScheduleTimestampLabel(
    fetchedAtEpochMs: Long,
    timeZone: String?,
): String {
    if (fetchedAtEpochMs <= 0L) {
        return "Cache timestamp unavailable"
    }
    val zoneId = timeZone?.trim().orEmpty().ifBlank { "UTC" }
    return try {
        val formatted = formatEpochMs(fetchedAtEpochMs, zoneId)
        "Cached departures fetched at $formatted $zoneId"
    } catch (_: Throwable) {
        val formatted = formatEpochMs(fetchedAtEpochMs, "UTC")
        "Cached departures fetched at $formatted UTC"
    }
}

internal expect fun formatEpochMs(
    epochMs: Long,
    zoneId: String,
): String
