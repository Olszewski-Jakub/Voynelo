package com.sethlen.voynelo.api.v1 // pragma: allowlist secret

import com.sethlen.voynelo.realtime.BboxVehiclePositionsResponse // pragma: allowlist secret
import com.sethlen.voynelo.realtime.VehiclePositionsResponse // pragma: allowlist secret
import com.sethlen.voynelo.realtime.VehicleQueryService // pragma: allowlist secret
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.tags.Tag
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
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
                "STALE feeds yield an empty vehicle list. A start_date that does not match the " +
                "agency service date is omitted. A trip that does not operate that day is omitted. " +
                "Mode, headsign, and route short name are copied only from a published schedule match. " +
                "Trip short name is copied only from a published trip match. " +
                "Agency name is copied from the matched trip or route when the snapshot publishes one. Missing name stays null. " +
                "Agency URL is copied from that match when it is http or https. Blank, missing, and other schemes stay null. Agency language is copied from that match when the stored GTFS agency_lang is nonblank and has no whitespace. Missing stays null. " +
                "Published route colour is copied only from that schedule match when it is six hex digits. " +
                "Live NTA polling is disabled.",
    )
    fun vehicles(
        @PathVariable providerId: String,
        @PathVariable feedId: String,
    ): VehiclePositionsResponse = vehicleQueryService.positions(providerId, feedId)

    @GetMapping("/vehicles")
    @Operation(
        summary = "Viewport vehicle positions from trusted local GTFS-RT",
        description =
            "bbox is required as minLat,minLon,maxLat,maxLon. Returns only GPS markers inside the box. " +
                "Missing GPS means no marker. STALE feeds withhold markers. A start_date that does not " +
                "match the agency service date is omitted. A trip that does not operate that day is omitted. " +
                "Mode, headsign, and route short name are copied only from a published schedule match. " +
                "Trip short name is copied only from a published trip match. " +
                "Agency name is copied from the matched trip or route when the snapshot publishes one. Missing name stays null. " +
                "Agency URL is copied from that match when it is http or https. Blank, missing, and other schemes stay null. Agency language is copied from that match when the stored GTFS agency_lang is nonblank and has no whitespace. Missing stays null. " +
                "Published route colour is copied only from that schedule match when it is six hex digits. " +
                "Prefers loaded default-region vehicle feeds and otherwise falls back to other loaded feeds, " +
                "including the labelled Aurora demo.",
    )
    fun vehiclesInBbox(
        @RequestParam bbox: String,
        @RequestParam(required = false) routeId: String?, // pragma: allowlist secret
    ): BboxVehiclePositionsResponse = vehicleQueryService.positionsInBbox(bbox, routeId)
}
