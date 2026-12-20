package com.sethlen.voynelo.persistence // pragma: allowlist secret

import com.sethlen.voynelo.domain.ProviderId // pragma: allowlist secret
import com.sethlen.voynelo.registry.FeedHealthQuery // pragma: allowlist secret
import com.sethlen.voynelo.registry.FeedHealthSnapshot // pragma: allowlist secret
import com.sethlen.voynelo.registry.FeedHealthSummary // pragma: allowlist secret
import com.sethlen.voynelo.registry.FeedImportStatusReporter // pragma: allowlist secret
import com.sethlen.voynelo.registry.FeedOperationalStatus // pragma: allowlist secret
import com.sethlen.voynelo.registry.ProviderRegistry // pragma: allowlist secret
import io.micrometer.core.instrument.Counter
import io.micrometer.core.instrument.MeterRegistry
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.jdbc.core.RowMapper
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.sql.Timestamp
import java.time.Instant

@Service
class FeedHealthService(
    private val jdbcTemplate: JdbcTemplate,
    private val providerRegistry: ProviderRegistry,
    meterRegistry: MeterRegistry,
) : FeedImportStatusReporter, FeedHealthQuery {
    private val importSuccessCounter: Counter =
        Counter.builder("voynelo.feed.import.success") // pragma: allowlist secret
            .description("Successful feed import or poll outcomes")
            .register(meterRegistry)

    private val importFailureCounter: Counter =
        Counter.builder("voynelo.feed.import.failure") // pragma: allowlist secret
            .description("Failed feed import or poll outcomes")
            .register(meterRegistry)

    init {
        FeedOperationalStatus.entries.forEach { status ->
            meterRegistry.gauge(
                "voynelo.feed.health.status", // pragma: allowlist secret
                listOf(io.micrometer.core.instrument.Tag.of("status", status.name.lowercase())),
                this,
            ) { service ->
                service.countByStatus(status).toDouble()
            }
        }
        meterRegistry.gauge(
            "voynelo.feed.live_enabled", // pragma: allowlist secret
            this,
        ) { service ->
            service.providerRegistry.allRegions()
                .asSequence()
                .flatMap { it.providers.asSequence() }
                .flatMap { it.feeds.asSequence() }
                .count { it.enabledInLiveMode } // pragma: allowlist secret
                .toDouble()
        }
    }

    fun summary(livePollingEnabled: Boolean): FeedHealthSummary {
        val feeds = listAll()
        return FeedHealthSummary(
            feeds = feeds,
            countsByStatus = feeds.groupingBy { it.status.name }.eachCount(),
            livePollingEnabled = livePollingEnabled,
            notes =
                listOf(
                    "Feed health rows are seeded as UNKNOWN until ingestion reports an outcome.",
                    "Public /actuator/health stays UP when live polling is disabled.",
                    "Detailed feed health is for local/dev diagnostics only.",
                ),
        )
    }

    override fun listAll(): List<FeedHealthSnapshot> =
        jdbcTemplate.query(
            """
            SELECT provider_id, feed_id, status, last_success_at, last_failure_at,
                   last_error_message, consecutive_failures, source_timestamp, received_at, updated_at
            FROM feed_health
            ORDER BY provider_id, feed_id
            """.trimIndent(),
            rowMapper,
        )

    override fun find(
        providerId: String,
        feedId: String,
    ): FeedHealthSnapshot? =
        jdbcTemplate.query(
            """
            SELECT provider_id, feed_id, status, last_success_at, last_failure_at,
                   last_error_message, consecutive_failures, source_timestamp, received_at, updated_at
            FROM feed_health
            WHERE provider_id = ? AND feed_id = ?
            """.trimIndent(),
            rowMapper,
            providerId,
            feedId,
        ).firstOrNull()

    @Transactional
    override fun recordStarted(
        providerId: String,
        feedId: String,
    ) {
        ensureRow(providerId, feedId)
        jdbcTemplate.update(
            """
            UPDATE feed_health
            SET status = CASE WHEN status = 'DISABLED' THEN 'DISABLED' ELSE 'UNKNOWN' END,
                updated_at = now()
            WHERE provider_id = ? AND feed_id = ?
            """.trimIndent(),
            providerId,
            feedId,
        )
    }

    @Transactional
    override fun recordSucceeded(
        providerId: String,
        feedId: String,
        sourceTimestamp: Instant?,
        receivedAt: Instant,
    ) {
        ensureRow(providerId, feedId)
        jdbcTemplate.update(
            """
            UPDATE feed_health
            SET status = 'HEALTHY',
                last_success_at = ?,
                consecutive_failures = 0,
                last_error_message = NULL,
                source_timestamp = ?,
                received_at = ?,
                updated_at = now()
            WHERE provider_id = ? AND feed_id = ?
            """.trimIndent(),
            Timestamp.from(receivedAt),
            sourceTimestamp?.let(Timestamp::from),
            Timestamp.from(receivedAt),
            providerId,
            feedId,
        )
        importSuccessCounter.increment()
    }

    @Transactional
    override fun recordFailed(
        providerId: String,
        feedId: String,
        errorMessage: String,
        receivedAt: Instant,
    ) {
        ensureRow(providerId, feedId)
        val safeMessage = errorMessage.take(2000)
        jdbcTemplate.update(
            """
            UPDATE feed_health
            SET status = CASE
                    WHEN consecutive_failures + 1 >= 3 THEN 'FAILED'
                    ELSE 'DEGRADED'
                END,
                last_failure_at = ?,
                last_error_message = ?,
                consecutive_failures = consecutive_failures + 1,
                received_at = ?,
                updated_at = now()
            WHERE provider_id = ? AND feed_id = ?
            """.trimIndent(),
            Timestamp.from(receivedAt),
            safeMessage,
            Timestamp.from(receivedAt),
            providerId,
            feedId,
        )
        importFailureCounter.increment()
    }

    @Transactional
    override fun markDisabled(
        providerId: String,
        feedId: String,
    ) {
        ensureRow(providerId, feedId)
        jdbcTemplate.update(
            """
            UPDATE feed_health
            SET status = 'DISABLED', updated_at = now()
            WHERE provider_id = ? AND feed_id = ?
            """.trimIndent(),
            providerId,
            feedId,
        )
    }

    private fun ensureRow(
        providerId: String,
        feedId: String,
    ) {
        jdbcTemplate.update(
            """
            INSERT INTO feed_health (provider_id, feed_id, status, updated_at)
            VALUES (?, ?, 'UNKNOWN', now())
            ON CONFLICT (provider_id, feed_id) DO NOTHING
            """.trimIndent(),
            providerId,
            feedId,
        )
    }

    private fun countByStatus(status: FeedOperationalStatus): Long =
        jdbcTemplate.queryForObject(
            "SELECT COUNT(*) FROM feed_health WHERE status = ?",
            Long::class.java,
            status.name,
        ) ?: 0L

    private val rowMapper =
        RowMapper { rs, _ ->
            val providerId = rs.getString("provider_id")
            val feedId = rs.getString("feed_id")
            val registered = providerRegistry.findFeed(ProviderId(providerId), feedId)
            FeedHealthSnapshot(
                providerId = providerId,
                feedId = feedId,
                status = FeedOperationalStatus.fromDb(rs.getString("status")),
                lastSuccessAt = rs.getTimestamp("last_success_at")?.toInstant(),
                lastFailureAt = rs.getTimestamp("last_failure_at")?.toInstant(),
                lastErrorMessage = rs.getString("last_error_message"),
                consecutiveFailures = rs.getInt("consecutive_failures"),
                sourceTimestamp = rs.getTimestamp("source_timestamp")?.toInstant(),
                receivedAt = rs.getTimestamp("received_at")?.toInstant(),
                updatedAt = rs.getTimestamp("updated_at")?.toInstant(),
                freshnessThresholdSeconds = registered?.freshnessThresholdSeconds(),
                enabledInLiveMode = registered?.enabledInLiveMode ?: false, // pragma: allowlist secret
            )
        }
}

/** No-op reporter for unit tests that do not need persistence. */
class NoOpFeedImportStatusReporter : FeedImportStatusReporter {
    override fun recordStarted(
        providerId: String,
        feedId: String,
    ) = Unit

    override fun recordSucceeded(
        providerId: String,
        feedId: String,
        sourceTimestamp: Instant?,
        receivedAt: Instant,
    ) = Unit

    override fun recordFailed(
        providerId: String,
        feedId: String,
        errorMessage: String,
        receivedAt: Instant,
    ) = Unit

    override fun markDisabled(
        providerId: String,
        feedId: String,
    ) = Unit
}
