package com.sethlen.voynelo.persistence // pragma: allowlist secret

import com.sethlen.voynelo.TestSupport // pragma: allowlist secret
import com.sethlen.voynelo.TestSupport.registerDatasource // pragma: allowlist secret
import com.sethlen.voynelo.TestSupport.registerRegionConfig // pragma: allowlist secret
import com.sethlen.voynelo.registry.PublicVehicleHistorySample // pragma: allowlist secret
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.test.context.ActiveProfiles
import org.springframework.test.context.DynamicPropertyRegistry
import org.springframework.test.context.DynamicPropertySource
import org.testcontainers.junit.jupiter.Container
import org.testcontainers.junit.jupiter.Testcontainers
import java.sql.Timestamp
import java.time.Instant

@SpringBootTest
@ActiveProfiles("test")
@Testcontainers(disabledWithoutDocker = true)
class VehicleHistoryIT {
    @Autowired
    lateinit var history: VehicleHistoryService

    @Autowired
    lateinit var jdbc: JdbcTemplate

    @Test
    fun `records public samples and purges by retention without inventing GPS`() {
        history.record(
            listOf(
                PublicVehicleHistorySample(
                    providerId = "xx-aurora.transit",
                    feedId = "vehicle-positions",
                    entityId = "veh-1",
                    vehicleId = "bus-1",
                    vehicleLabel = "B1",
                    tripExternalId = "trip-1",
                    routeExternalId = "B1",
                    latitude = 53.34,
                    longitude = -6.26,
                    bearing = 90f,
                    freshness = "LIVE_OPERATOR",
                    sourceTimestamp = Instant.parse("2024-12-16T12:00:00Z"),
                    receivedAt = Instant.parse("2024-12-16T12:00:05Z"),
                ),
                PublicVehicleHistorySample(
                    providerId = "xx-aurora.transit",
                    feedId = "vehicle-positions",
                    entityId = "veh-2-no-gps",
                    vehicleId = "bus-2",
                    vehicleLabel = null,
                    tripExternalId = null,
                    routeExternalId = null,
                    latitude = null,
                    longitude = null,
                    bearing = null,
                    freshness = "LIVE_OPERATOR",
                    sourceTimestamp = Instant.parse("2024-12-16T12:00:00Z"),
                    receivedAt = Instant.parse("2024-12-16T12:00:05Z"),
                ),
            ),
        )

        val withGps =
            jdbc.queryForObject(
                """
                SELECT COUNT(*) FROM vehicle_observation_history
                WHERE entity_id = 'veh-1' AND latitude IS NOT NULL AND longitude IS NOT NULL
                """.trimIndent(),
                Long::class.java,
            )
        val withoutGps =
            jdbc.queryForObject(
                """
                SELECT COUNT(*) FROM vehicle_observation_history
                WHERE entity_id = 'veh-2-no-gps' AND latitude IS NULL AND longitude IS NULL
                """.trimIndent(),
                Long::class.java,
            )
        assertThat(withGps).isEqualTo(1)
        assertThat(withoutGps).isEqualTo(1)

        // application-test.yml pins evaluation clock to 2024-12-16; insert relative to that.
        val expired = Timestamp.from(Instant.parse("2024-11-01T00:00:00Z"))
        jdbc.update(
            """
            INSERT INTO vehicle_observation_history (
              provider_id, feed_id, entity_id, freshness, received_at, recorded_at
            ) VALUES (?, ?, ?, ?, ?, ?)
            """.trimIndent(),
            "xx-aurora.transit",
            "vehicle-positions",
            "old",
            "STALE",
            expired,
            expired,
        )
        val deleted = history.purgeOlderThanDays(14)
        assertThat(deleted).isGreaterThanOrEqualTo(1)
        val remainingOld =
            jdbc.queryForObject(
                "SELECT COUNT(*) FROM vehicle_observation_history WHERE entity_id = 'old'",
                Long::class.java,
            )
        assertThat(remainingOld).isEqualTo(0)
    }

    companion object {
        @Container
        @JvmStatic
        val postgres = TestSupport.postgisContainer()

        @JvmStatic
        @DynamicPropertySource
        fun props(registry: DynamicPropertyRegistry) {
            registry.registerDatasource(postgres)
            registry.registerRegionConfig()
            registry.add("voynelo.realtime.on-startup") { "false" } // pragma: allowlist secret
            registry.add("voynelo.schedule-import.on-startup") { "false" } // pragma: allowlist secret
            registry.add("voynelo.vehicle-history.enabled") { "true" } // pragma: allowlist secret
            registry.add("voynelo.vehicle-history.purge-on-startup") { "false" } // pragma: allowlist secret
        }
    }
}
