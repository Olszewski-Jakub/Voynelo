package com.sethlen.voynelo.api.v1 // pragma: allowlist secret

import com.sethlen.voynelo.realtime.VehiclePositionsResponse // pragma: allowlist secret
import com.sethlen.voynelo.realtime.VehicleQueryService // pragma: allowlist secret
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.tags.Tag
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/v1")
@Tag(name = "Vehicles")
class VehiclesController(
    private val vehicleQueryService: VehicleQueryService,
) {
    @GetMapping("/vehicles/{providerId}/{feedId}")
    @Operation(
        summary = "Vehicle positions from trusted local GTFS-RT",
        description =
            "Returns only entities that include GPS coordinates. Missing position means no marker. " +
                "STALE feeds yield an empty vehicle list. Live NTA polling is disabled.",
    )
    fun vehicles(
        @PathVariable providerId: String,
        @PathVariable feedId: String,
    ): VehiclePositionsResponse = vehicleQueryService.positions(providerId, feedId)
}
