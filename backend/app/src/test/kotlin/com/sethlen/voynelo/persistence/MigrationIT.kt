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

        val disabled =
            jdbcTemplate.queryForObject(
                "SELECT count(*) FROM feed_health WHERE status = 'DISABLED'",
                Long::class.java,
            )!!
        assertThat(disabled).isEqualTo(feedCount)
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
