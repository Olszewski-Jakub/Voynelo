package com.sethlen.voynelo.domain // pragma: allowlist secret

/**
 * Provenance-aware freshness classification for observations and departures.
 * Never invent live data; STALE and UNKNOWN are first-class states.
 */
enum class FreshnessState {
    SCHEDULED,
    LIVE_OPERATOR,
    PREDICTED,
    STALE,
    UNKNOWN,
    CANCELLED,
}
