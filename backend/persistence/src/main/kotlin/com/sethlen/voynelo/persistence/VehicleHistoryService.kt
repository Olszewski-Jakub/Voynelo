package com.sethlen.voynelo.persistence // pragma: allowlist secret

import com.sethlen.voynelo.registry.PublicVehicleHistorySample // pragma: allowlist secret
import com.sethlen.voynelo.registry.VehicleHistoryRecorder // pragma: allowlist secret
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.sql.Timestamp
import java.time.Clock
import java.time.temporal.ChronoUnit

@Service
@ConditionalOnProperty(prefix = "voynelo.vehicle-history", name = ["enabled"], havingValue = "true", matchIfMissing = true) // pragma: allowlist secret
class VehicleHistoryService(
    private val jdbc: JdbcTemplate,
    private val clock: Clock = Clock.systemUTC(),
) : VehicleHistoryRecorder {
    @Transactional
    override fun record(samples: List<PublicVehicleHistorySample>) {
        if (samples.isEmpty()) return
        val sql =
            """
            INSERT INTO vehicle_observation_history (
              provider_id, feed_id, entity_id, vehicle_id, vehicle_label,
              trip_external_id, route_external_id, latitude, longitude, bearing,
              freshness, source_timestamp, received_at, recorded_at
            ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            """.trimIndent()
        val now = Timestamp.from(clock.instant())
        jdbc.batchUpdate(
            sql,
            samples.map { s ->
                arrayOf<Any?>(
                    s.providerId,
                    s.feedId,
                    s.entityId,
                    s.vehicleId,
                    s.vehicleLabel,
                    s.tripExternalId,
                    s.routeExternalId,
                    s.latitude,
                    s.longitude,
                    s.bearing,
                    s.freshness,
                    s.sourceTimestamp?.let(Timestamp::from),
                    Timestamp.from(s.receivedAt),
                    now,
                )
            },
        )
    }

    @Transactional
    override fun purgeOlderThanDays(retentionDays: Int): Int {
        require(retentionDays >= 1) { "retentionDays must be >= 1" }
        val cutoff = Timestamp.from(clock.instant().minus(retentionDays.toLong(), ChronoUnit.DAYS))
        return jdbc.update(
            "DELETE FROM vehicle_observation_history WHERE received_at < ?",
            cutoff,
        )
    }

    fun count(): Long =
        jdbc.queryForObject("SELECT COUNT(*) FROM vehicle_observation_history", Long::class.java) ?: 0L
}
