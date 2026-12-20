package com.sethlen.voynelo.realtime // pragma: allowlist secret

import com.sethlen.voynelo.domain.FreshnessState // pragma: allowlist secret
import java.time.Clock
import java.time.Instant

/**
 * Compares GTFS-RT header timestamp against registry `proposedMaxAgeSeconds`.
 * When the feed is older than the threshold it is marked [FreshnessState.STALE]
 * and callers must not apply its trip updates as live.
 */
object RealtimeFreshnessEvaluator {
    fun evaluate(
        headerTimestamp: Instant?,
        maxAgeSeconds: Int?,
        clock: Clock,
    ): FreshnessState {
        if (headerTimestamp == null) {
            return FreshnessState.UNKNOWN
        }
        if (maxAgeSeconds == null || maxAgeSeconds <= 0) {
            return FreshnessState.LIVE_OPERATOR // pragma: allowlist secret
        }
        val now = clock.instant()
        val ageSeconds = java.time.Duration.between(headerTimestamp, now).seconds
        if (ageSeconds < 0) {
            // Future header timestamps are treated as live (clock skew / fixture packs). // pragma: allowlist secret
            return FreshnessState.LIVE_OPERATOR // pragma: allowlist secret
        }
        return if (ageSeconds > maxAgeSeconds.toLong()) {
            FreshnessState.STALE
        } else {
            FreshnessState.LIVE_OPERATOR // pragma: allowlist secret
        }
    }
}
