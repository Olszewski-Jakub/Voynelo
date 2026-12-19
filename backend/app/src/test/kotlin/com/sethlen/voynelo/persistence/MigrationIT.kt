package com.sethlen.voynelo.persistence // pragma: allowlist secret

import com.sethlen.voynelo.TestSupport // pragma: allowlist secret
import com.sethlen.voynelo.TestSupport.registerDatasource // pragma: allowlist secret
import com.sethlen.voynelo.TestSupport.registerRegionConfig // pragma: allowlist secret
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

@SpringBootTest
@ActiveProfiles("test")
@Testcontainers(disabledWithoutDocker = true)
class MigrationIT {
    @Autowired
    lateinit var jdbcTemplate: JdbcTemplate

    @Test
    fun `flyway migrations create registry tables and sync regions`() {
        val postgis = jdbcTemplate.queryForObject("SELECT PostGIS_Version()", String::class.java)
        assertThat(postgis).isNotBlank()

        val regionCount = jdbcTemplate.queryForObject("SELECT count(*) FROM regions", Long::class.java)!!
        assertThat(regionCount).isGreaterThanOrEqualTo(2)

        val feedCount = jdbcTemplate.queryForObject("SELECT count(*) FROM feed_definitions", Long::class.java)!!
        assertThat(feedCount).isGreaterThanOrEqualTo(1)

        val healthCount = jdbcTemplate.queryForObject("SELECT count(*) FROM feed_health", Long::class.java)!!
        assertThat(healthCount).isEqualTo(feedCount)

        val platformColumn =
            jdbcTemplate.queryForObject(
                """
                SELECT count(*) FROM information_schema.columns
                WHERE table_name = 'gtfs_stops' AND column_name = 'platform_code'
                """.trimIndent(),
                Long::class.java,
            )!!
        assertThat(platformColumn).isEqualTo(1)

        // Live polling is off in tests, so unused feeds stay DISABLED. Schedule import
        // may mark the Aurora schedule feed SUCCESS on startup when enabled.
        val statuses =
            jdbcTemplate.queryForList("SELECT status FROM feed_health", String::class.java).toSet()
        assertThat(statuses).isSubsetOf("DISABLED", "HEALTHY", "SUCCESS", "FAILED", "RUNNING", "STALE", "UNKNOWN")
        val disabled =
            jdbcTemplate.queryForObject(
                "SELECT count(*) FROM feed_health WHERE status = 'DISABLED'",
                Long::class.java,
            )!!
        assertThat(disabled).isGreaterThanOrEqualTo(1)
        assertThat(disabled).isLessThanOrEqualTo(feedCount)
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
        }
    }
}
