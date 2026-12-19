package com.sethlen.voynelo.shared.domain // pragma: allowlist secret

/**
 * Visible timestamp for cached schedule boards.
 * A missing or non-positive fetch time stays unavailable; it is never invented.
 */
fun cachedScheduleTimestampLabel(
    fetchedAtEpochMs: Long,
    timeZone: String?,
    copy: ScheduleCopy = ScheduleCopy(),
): String {
    if (fetchedAtEpochMs <= 0L) {
        return copy.cacheUnavailable
    }
    val zoneId = timeZone?.trim().orEmpty().ifBlank { "UTC" }
    return try {
        val formatted = formatEpochMs(fetchedAtEpochMs, zoneId)
        copy.cacheFetched(formatted, zoneId)
    } catch (_: Throwable) {
        val formatted = formatEpochMs(fetchedAtEpochMs, "UTC")
        copy.cacheFetched(formatted, "UTC")
    }
}

internal expect fun formatEpochMs(
    epochMs: Long,
    zoneId: String,
): String
