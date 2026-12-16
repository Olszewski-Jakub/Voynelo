package com.sethlen.voynelo.api.v1 // pragma: allowlist secret

import com.sethlen.voynelo.persistence.FeedHealthService // pragma: allowlist secret
import com.sethlen.voynelo.registry.FeedHealthSummary // pragma: allowlist secret
import io.swagger.v3.oas.annotations.Hidden
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.tags.Tag
import org.springframework.beans.factory.annotation.Value
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

/**
 * Local/dev diagnostics for feed health. Not a public admin surface.
 * Gated by `voynelo.expose-feed-health-details` (enabled in application-local.yml). // pragma: allowlist secret
 */
@RestController
@RequestMapping("/v1/internal")
@Tag(name = "Feed health (local/dev)")
@Hidden
class FeedHealthController(
    private val feedHealthService: FeedHealthService,
    @Value("\${voynelo.expose-feed-health-details:false}") // pragma: allowlist secret
    private val exposeFeedHealthDetails: Boolean,
    @Value("\${voynelo.enable-live-polling:false}") // pragma: allowlist secret
    private val enableLivePolling: Boolean,
) {
    @GetMapping("/feed-health")
    @Operation(summary = "Per-feed health diagnostics (local/dev only)")
    fun feedHealth(): ResponseEntity<FeedHealthSummary> {
        if (!exposeFeedHealthDetails) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).build()
        }
        return ResponseEntity.ok(feedHealthService.summary(livePollingEnabled = enableLivePolling))
    }
}
