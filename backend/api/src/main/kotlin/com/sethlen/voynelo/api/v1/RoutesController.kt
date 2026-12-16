package com.sethlen.voynelo.api.v1 // pragma: allowlist secret

import com.sethlen.voynelo.domain.CanonicalId // pragma: allowlist secret
import com.sethlen.voynelo.ingestion.RouteDetailResponse // pragma: allowlist secret
import com.sethlen.voynelo.ingestion.ScheduleQueryService // pragma: allowlist secret
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.tags.Tag
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/v1")
@Tag(name = "Routes")
class RoutesController(
    private val scheduleQueryService: ScheduleQueryService,
) {
    @GetMapping("/routes/{providerId}/{feedId}/{externalId}")
    @Operation(
        summary = "Route detail from the published schedule snapshot",
        description = "Canonical route id is providerId/feedId/externalId.",
    )
    fun route(
        @PathVariable providerId: String,
        @PathVariable feedId: String,
        @PathVariable externalId: String,
    ): RouteDetailResponse {
        val id = CanonicalId.of(providerId, feedId, externalId).value
        return scheduleQueryService.routeById(id)
    }
}
