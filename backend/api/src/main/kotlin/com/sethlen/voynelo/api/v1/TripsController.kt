package com.sethlen.voynelo.api.v1 // pragma: allowlist secret

import com.sethlen.voynelo.domain.CanonicalId // pragma: allowlist secret
import com.sethlen.voynelo.ingestion.ScheduleQueryService // pragma: allowlist secret
import com.sethlen.voynelo.ingestion.TripDetailResponse // pragma: allowlist secret
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.tags.Tag
import org.springframework.format.annotation.DateTimeFormat
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import java.time.LocalDate

@RestController
@RequestMapping("/v1")
@Tag(name = "Trips")
class TripsController(
    private val scheduleQueryService: ScheduleQueryService,
) {
    @GetMapping("/trips/{providerId}/{feedId}/{externalId}")
    @Operation(
        summary = "Trip detail from the published schedule snapshot",
        description =
            "Canonical trip id is providerId/feedId/externalId. Returns published stop times " +
                "and GTFS shape points. Missing shapes stay empty. Live trip updates are not merged. " +
                "serviceDate defaults to the agency local date. Stop times include planned ISO instants; " +
                "estimated times stay null because live trip updates are not merged.",
    )
    fun trip(
        @PathVariable providerId: String,
        @PathVariable feedId: String,
        @PathVariable externalId: String,
        @RequestParam(required = false) // pragma: allowlist secret
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
        serviceDate: LocalDate?,
    ): TripDetailResponse {
        val id = CanonicalId.of(providerId, feedId, externalId).value
        return scheduleQueryService.tripById(id, serviceDate)
    }
}
