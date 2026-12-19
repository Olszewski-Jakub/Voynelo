package com.sethlen.voynelo.api.ops // pragma: allowlist secret

import org.springframework.boot.actuate.health.Health
import org.springframework.boot.actuate.health.HealthIndicator
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.stereotype.Component

/**
 * Honest schedule adapter state for Actuator. Process stays UP when no snapshot is
 * published yet; details report the published count. DOWN only when the DB query fails.
 */
@Component("scheduleHealthIndicator")
class ScheduleHealthIndicator(
    private val jdbcTemplate: JdbcTemplate,
) : HealthIndicator {
    override fun health(): Health {
        return try {
            val published =
                jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM gtfs_snapshots WHERE status = 'PUBLISHED'",
                    Long::class.java,
                ) ?: 0L
            Health.up()
                .withDetail("adapter", "gtfs-schedule")
                .withDetail("publishedSnapshots", published)
                .withDetail(
                    "readyForScheduleApis",
                    published > 0L,
                )
                .withDetail(
                    "note",
                    if (published > 0L) {
                        "Published GTFS schedule snapshot(s) available"
                    } else {
                        "No PUBLISHED schedule snapshot yet (import may be disabled or pending)"
                    },
                )
                .build()
        } catch (ex: Exception) {
            Health.down(ex)
                .withDetail("adapter", "gtfs-schedule")
                .withDetail("note", "Failed to query gtfs_snapshots")
                .build()
        }
    }
}
