package com.sethlen.voynelo.registry // pragma: allowlist secret

import java.time.Instant

/**
 * Operational feed health statuses persisted in `feed_health`.
 * Distinct from domain [com.sethlen.voynelo.domain.FreshnessState], which classifies observations. // pragma: allowlist secret
 */
enum class FeedOperationalStatus {
    UNKNOWN,
    HEALTHY,
    DEGRADED,
    FAILED,
    DISABLED,
    ;

    companion object {
        fun fromDb(raw: String): FeedOperationalStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) }
                ?: error("Unknown feed health status '$raw'")
    }
}

data class FeedHealthSnapshot(
    val providerId: String,
    val feedId: String,
    val status: FeedOperationalStatus,
    val lastSuccessAt: Instant?,
    val lastFailureAt: Instant?,
    val lastErrorMessage: String?,
    val consecutiveFailures: Int,
    val sourceTimestamp: Instant?,
    val receivedAt: Instant?,
    val updatedAt: Instant?,
    val freshnessThresholdSeconds: Int?,
    val enabledInLiveMode: Boolean, // pragma: allowlist secret
)

/**
 * Hook for GTFS import / realtime pollers (owned by ingestion) to report outcomes
 * without coupling registry validation to the ingestion module.
 */
interface FeedImportStatusReporter {
    fun recordStarted(
        providerId: String,
        feedId: String,
    )

    fun recordSucceeded(
        providerId: String,
        feedId: String,
        sourceTimestamp: Instant? = null,
        receivedAt: Instant = Instant.now(),
    )

    fun recordFailed(
        providerId: String,
        feedId: String,
        errorMessage: String,
        receivedAt: Instant = Instant.now(),
    )

    fun markDisabled(
        providerId: String,
        feedId: String,
    )
}

interface FeedHealthQuery {
    fun listAll(): List<FeedHealthSnapshot>

    fun find(
        providerId: String,
        feedId: String,
    ): FeedHealthSnapshot?
}

data class FeedHealthSummary(
    val feeds: List<FeedHealthSnapshot>,
    val countsByStatus: Map<String, Int>,
    val livePollingEnabled: Boolean,
    val notes: List<String>,
)
