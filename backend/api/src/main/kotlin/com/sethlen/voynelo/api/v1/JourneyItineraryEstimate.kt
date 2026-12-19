package com.sethlen.voynelo.api.v1 // pragma: allowlist secret

import java.time.Duration
import java.time.Instant

/**
 * Itinerary arrival estimate from the final leg only.
 * A missing or cancelled final-leg estimate stays absent. Walk time after a
 * delayed transit leg is not shifted without its own official estimate.
 */
internal fun itineraryEstimate(
    startTime: String?,
    legs: List<JourneyLegHttp>,
): JourneyItineraryEstimate? {
    val last = legs.lastOrNull() ?: return null
    if (last.freshness == "CANCELLED") return null
    val estimatedEnd = last.estimatedEndTime?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    val start = startTime?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    val startInstant = runCatching { Instant.parse(start) }.getOrNull() ?: return null
    val endInstant = runCatching { Instant.parse(estimatedEnd) }.getOrNull() ?: return null
    if (!endInstant.isAfter(startInstant)) return null
    return JourneyItineraryEstimate(
        estimatedEndTime = estimatedEnd,
        estimatedDurationSeconds = Duration.between(startInstant, endInstant).seconds,
    )
}

internal data class JourneyItineraryEstimate(
    val estimatedEndTime: String,
    val estimatedDurationSeconds: Long,
)
