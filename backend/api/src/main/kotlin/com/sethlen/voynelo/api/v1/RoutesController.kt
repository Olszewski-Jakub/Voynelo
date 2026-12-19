package com.sethlen.voynelo.api.v1 // pragma: allowlist secret

import com.sethlen.voynelo.domain.CanonicalId // pragma: allowlist secret
import com.sethlen.voynelo.ingestion.RouteDeparturesResponse // pragma: allowlist secret
import com.sethlen.voynelo.ingestion.RouteDetailResponse // pragma: allowlist secret
import com.sethlen.voynelo.realtime.DeparturesMergeService // pragma: allowlist secret
import com.sethlen.voynelo.realtime.RouteDetailMergeService // pragma: allowlist secret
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
@Tag(name = "Routes")
class RoutesController(
    private val departuresMergeService: DeparturesMergeService,
    private val routeDetailMergeService: RouteDetailMergeService,
) {
    @GetMapping("/routes/{providerId}/{feedId}/{externalId}")
    @Operation(
        summary = "Route detail from the published schedule snapshot",
        description =
            "Canonical route id is providerId/feedId/externalId. Representative trips are chosen " +
                "from patterns that operate on the requested service date when one exists. " +
                "serviceDate defaults to the route agency local date. The route timezone is the route agency timezone. " +
                "agencyName is the published operator name when the route agency is in the snapshot. Missing name stays null. " +
                "agencyUrl is the published operator URL when it is http or https. Blank, missing, and other schemes stay null. agencyLang is the published GTFS agency_lang when the stored value is nonblank and has no whitespace. Missing stays null. The API does not invent a language from feed_info. " +
                "Each direction includes the representative trip's published GTFS trip short name when that trip has one. Missing name stays null. Each direction includes the representative trip's published GTFS block_id when that trip has one. Blank or missing stays null. Each direction includes wheelchair_accessible and bikes_allowed when the representative trip value is 1 or 2. Blank, 0, and unknown stay null. Each direction includes published GTFS calendar_dates exception_type 1 or 2 for the representative trip on the requested service date. A missing exception stays null. Each direction includes published calendar weekdays and start and end dates when the representative trip has a calendar row. A missing calendar row stays null. Each direction includes the representative trip published calendar_dates type 1 dates as addedServiceDates and type 2 dates as removedServiceDates, at most 40 dates. A missing list stays null. serviceExceptionsTruncated is true when more stored exception dates exist. " +
                "Directions are returned 12 at a time. directionOffset skips earlier patterns. " +
                "Shape points are returned 4000 at a time. shapeOffset skips earlier points on each returned pattern. " +
                "Each shape point includes published GTFS shape_dist_traveled when the stored value is finite and not negative. Missing, negative, or non-finite stays null. The API does not invent a distance or a unit. " +
                "Stop calls are returned 400 at a time. stopOffset skips earlier stops on each returned pattern. " +
                "directionsTruncated, shapeTruncated, and stopsTruncated stay true when more published rows exist past this page. " +
                "Each pattern stop includes the published platform and published arrival or departure time when the snapshot has them. Missing values stay null. GTFS times beyond 24:00 stay on the service date. Each pattern stop includes the published stop headsign when the snapshot has one. Blank or missing stays null. Each pattern stop includes published GTFS pickup_type and drop_off_type when the value is 0 to 3. Missing or unknown stays null. Each pattern stop includes published GTFS timepoint 0 or 1. Blank, missing, or unknown stays null. " +
                "Each pattern stop includes the agency timezone used to interpret its published clocks. " +
                "A fresh matching trip update adds official delay, estimated ISO times, or cancellation when the representative trip operates on the requested service date. Published times stay unchanged. Stale trip updates are rejected. " +
                "A stop updated by that trip update also carries the observation time and receipt time. Schedule-only stops leave those times absent. " +
                "The route includes the published GTFS colour when it is six hex digits. Blank or invalid colour stays null.",
    )
    fun route(
        @PathVariable providerId: String,
        @PathVariable feedId: String,
        @PathVariable externalId: String,
        @RequestParam(required = false) // pragma: allowlist secret
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
        serviceDate: LocalDate?,
        @RequestParam(defaultValue = "0") directionOffset: Int,
        @RequestParam(defaultValue = "0") shapeOffset: Int,
        @RequestParam(defaultValue = "0") stopOffset: Int,
    ): RouteDetailResponse {
        val id = CanonicalId.of(providerId, feedId, externalId).value
        return routeDetailMergeService.routeById(id, serviceDate, directionOffset, shapeOffset, stopOffset)
    }

    @GetMapping("/routes/{providerId}/{feedId}/{externalId}/departures")
    @Operation(
        summary = "Route timetable for trips that operate on the service date",
        description =
            "Each row is the first published departure of a trip on this route that operates on the service date and allows pickup. A first stop with pickup_type 1 is skipped. " +
                "serviceDate defaults to the route agency local date. The timetable keeps the full day, including trips that have already departed. " +
                "Official trip updates are merged when the feed is fresh. Stale feeds stay schedule-only. Does not invent ETAs. " +
                "Each row includes the published platform of the first stop when the snapshot has one. Missing platform stays null. " +
                "Each row includes the published stop code of the first stop when the snapshot has one. Missing stop code stays null. " +
                "Each row includes the agency timezone used to interpret its departure clock. Blank timezone stays null. " +
                "Each row includes the published route colour when it is six hex digits. Blank or invalid colour stays null. " +
                "Each row includes the published agency name when the route agency is in the snapshot. Missing name stays null. " +
                "Each row includes the agency URL when it is http or https. Blank, missing, and other schemes stay null. Each row includes published GTFS agency_lang when the stored value is nonblank and has no whitespace. Missing stays null. " +
                "Each row includes the published GTFS trip short name when the trip has one. Missing name stays null. Each row includes the published GTFS block_id when the trip has one. Blank or missing stays null. Each row includes the boarded stop timepoint when the value is 0 or 1. Blank, missing, or unknown stays null. Each row includes wheelchair_accessible and bikes_allowed when the trip value is 1 or 2. Blank, 0, and unknown stay null. Each row includes published GTFS calendar_dates exception_type 1 or 2 for that trip on the timetable service date. A missing exception stays null. Each row includes stored calendar weekdays as serviceDays, plus serviceStartDate and serviceEndDate, when the snapshot has a calendar row. A missing calendar row stays null. Each row includes stored calendar_dates type 1 dates as addedServiceDates and type 2 dates as removedServiceDates. A missing list stays null. The API publishes at most 40 stored exception dates and sets serviceExceptionsTruncated when more exist. The API does not invent exception dates from the weekday calendar. " +
                "Each row includes the first boardable stop's published drop-off type and stop headsign when those values are published. " +
                "Each row includes the published trip direction when the trip has one. Missing values stay null.",
    )
    fun departures(
        @PathVariable providerId: String,
        @PathVariable feedId: String,
        @PathVariable externalId: String,
        @RequestParam(required = false) // pragma: allowlist secret
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
        serviceDate: LocalDate?,
        @RequestParam(defaultValue = "50") limit: Int,
        @RequestParam(defaultValue = "0") offset: Int,
    ): RouteDeparturesResponse {
        val id = CanonicalId.of(providerId, feedId, externalId).value
        return departuresMergeService.routeDepartures(
            routeId = id,
            serviceDate = serviceDate,
            limit = limit,
            offset = offset,
        )
    }
}
