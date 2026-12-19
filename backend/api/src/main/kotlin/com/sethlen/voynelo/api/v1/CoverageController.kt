package com.sethlen.voynelo.api.v1 // pragma: allowlist secret

import com.sethlen.voynelo.ingestion.PublishedFeedInfoQuery // pragma: allowlist secret
import com.sethlen.voynelo.registry.CoverageSnapshot // pragma: allowlist secret
import com.sethlen.voynelo.registry.ProviderRegistry // pragma: allowlist secret
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.tags.Tag
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/v1")
@Tag(name = "Coverage")
class CoverageController(
    private val providerRegistry: ProviderRegistry,
    private val publishedFeedInfoQuery: PublishedFeedInfoQuery,
) {
    @GetMapping("/coverage")
    @Operation(
        summary = "Configured transport coverage by region and provider",
        description =
            "publishedSchedules copies GTFS feed_info from published schedule snapshots. " +
                "A missing feed_info row stays absent. publisherUrl is returned only when it is http or https. " +
                "This is published schedule metadata, not live verification.",
    )
    fun coverage(): CoverageSnapshot =
        providerRegistry.coverage().copy(publishedSchedules = publishedFeedInfoQuery.publishedSchedules())
}
