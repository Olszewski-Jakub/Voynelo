package com.sethlen.voynelo.api // pragma: allowlist secret

import com.sethlen.voynelo.TestSupport // pragma: allowlist secret
import com.sethlen.voynelo.TestSupport.registerDatasource // pragma: allowlist secret
import com.sethlen.voynelo.TestSupport.registerRegionConfig // pragma: allowlist secret
import com.sethlen.voynelo.persistence.FeedHealthService // pragma: allowlist secret
import com.sethlen.voynelo.registry.FeedOperationalStatus // pragma: allowlist secret
import org.assertj.core.api.Assertions.assertThat
import org.hamcrest.Matchers.greaterThanOrEqualTo
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.http.MediaType
import org.springframework.test.context.ActiveProfiles
import org.springframework.test.context.DynamicPropertyRegistry
import org.springframework.test.context.DynamicPropertySource
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.get
import org.testcontainers.junit.jupiter.Container
import org.testcontainers.junit.jupiter.Testcontainers

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Testcontainers(disabledWithoutDocker = true)
class FeedHealthIT {
    @Autowired
    lateinit var mockMvc: MockMvc

    @Autowired
    lateinit var feedHealthService: FeedHealthService

    @Test
    fun `exposed feed health lists feeds while live polling is off`() {
        mockMvc
            .get("/v1/internal/feed-health") {
                accept = MediaType.APPLICATION_JSON
            }.andExpect {
                status { isOk() }
                jsonPath("$.livePollingEnabled") { value(false) } // pragma: allowlist secret
                jsonPath("$.feeds.length()") { value(greaterThanOrEqualTo(1)) }
                jsonPath("$.notes") { exists() }
            }

        val snapshots = feedHealthService.listAll()
        assertThat(snapshots).isNotEmpty
        assertThat(snapshots.any { it.status == FeedOperationalStatus.DISABLED }).isTrue()
    }

    @Test
    fun `import status reporter updates health rows`() {
        val target = feedHealthService.listAll().first()
        feedHealthService.markDisabled(target.providerId, target.feedId)

        feedHealthService.recordSucceeded(target.providerId, target.feedId)
        val afterSuccess = feedHealthService.find(target.providerId, target.feedId)!!
        assertThat(afterSuccess.status).isEqualTo(FeedOperationalStatus.HEALTHY)
        assertThat(afterSuccess.lastSuccessAt).isNotNull()
        // Freshness threshold comes from manifest maxAge when configured.
        assertThat(afterSuccess.freshnessThresholdSeconds == null || afterSuccess.freshnessThresholdSeconds!! > 0)
            .isTrue()

        feedHealthService.recordFailed(target.providerId, target.feedId, "synthetic failure")
        val afterFail = feedHealthService.find(target.providerId, target.feedId)!!
        assertThat(afterFail.status).isEqualTo(FeedOperationalStatus.DEGRADED)
        assertThat(afterFail.consecutiveFailures).isEqualTo(1)
        assertThat(afterFail.lastErrorMessage).isEqualTo("synthetic failure")

        feedHealthService.markDisabled(target.providerId, target.feedId)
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
            registry.add("voynelo.expose-feed-health-details") { "true" } // pragma: allowlist secret
        }
    }
}
