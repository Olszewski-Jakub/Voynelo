package com.sethlen.voynelo.data // pragma: allowlist secret

/**
 * Freshness labels returned by schedule/realtime APIs.
 * Android never invents LIVE/PREDICTED values — it only displays what the API sends.
 */
enum class FreshnessKind {
    SCHEDULED,
    LIVE_OPERATOR,
    PREDICTED,
    STALE,
    UNKNOWN,
    CANCELLED,
}

fun parseFreshness(raw: String?): FreshnessKind =
    when (raw?.uppercase()) {
        "SCHEDULED" -> FreshnessKind.SCHEDULED
        "LIVE_OPERATOR" -> FreshnessKind.LIVE_OPERATOR
        "PREDICTED" -> FreshnessKind.PREDICTED
        "STALE" -> FreshnessKind.STALE
        "CANCELLED" -> FreshnessKind.CANCELLED
        else -> FreshnessKind.UNKNOWN
    }

fun FreshnessKind.userLabel(): String =
    when (this) {
        FreshnessKind.SCHEDULED -> "Scheduled"
        FreshnessKind.LIVE_OPERATOR -> "Live (operator)"
        FreshnessKind.PREDICTED -> "Predicted"
        FreshnessKind.STALE -> "Stale"
        FreshnessKind.UNKNOWN -> "Unknown"
        FreshnessKind.CANCELLED -> "Cancelled"
    }
