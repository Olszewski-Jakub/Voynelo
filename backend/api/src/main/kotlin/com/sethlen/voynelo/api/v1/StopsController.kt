package com.sethlen.voynelo.api.v1 // pragma: allowlist secret

import com.sethlen.voynelo.domain.CanonicalId // pragma: allowlist secret
import com.sethlen.voynelo.ingestion.NearbyStopsResponse // pragma: allowlist secret
import com.sethlen.voynelo.ingestion.ScheduleQueryService // pragma: allowlist secret
import com.sethlen.voynelo.ingestion.StopDeparturesResponse // pragma: allowlist secret
import com.sethlen.voynelo.ingestion.StopDetailResponse // pragma: allowlist secret
import com.sethlen.voynelo.realtime.DeparturesMergeService // pragma: allowlist secret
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
@Tag(name = "Stops")
class StopsController(
    private val scheduleQueryService: ScheduleQueryService,
    private val departuresMergeService: DeparturesMergeService,
    private val nearbyDeparturesEnricher: NearbyDeparturesEnricher,
) {
    @GetMapping("/stops/nearby")
    @Operation(
        summary = "Nearest published stops by walking radius",
        description =
            "Prefers published snapshots for the default region's providers when any exist; " +
                "otherwise falls back to other published snapshots. Each stop includes the next " +
                "remaining departure for the current agency service date when one exists, " +
                "including a previous-day overnight trip whose GTFS time is still remaining after midnight. " +
                "Missing departures stay null; times are not invented. " +
                "The next departure includes the published platform of the boarded stop when the snapshot has one. Missing platform stays null. " +
                "The next departure includes the published drop-off type, stop headsign, trip direction, block id, timepoint, wheelchair access, and bike access when those values are published. Missing values stay null. The next departure includes published GTFS calendar_dates exception_type 1 or 2 for that trip on the row service date. A missing exception stays null. The next departure includes stored calendar weekdays as serviceDays, plus serviceStartDate and serviceEndDate, when the snapshot has a calendar row. A missing calendar row stays null. The next departure includes stored calendar_dates type 1 dates as addedServiceDates and type 2 dates as removedServiceDates. A missing list stays null. The API publishes at most 40 stored exception dates and sets serviceExceptionsTruncated when more exist. The API does not invent exception dates from the weekday calendar. The next departure includes the published arrival time at the boarded stop. A blank arrival stays null. " +
                "The next departure includes the published route colour when it is six hex digits. Blank or invalid colour stays null. The next departure includes the agency URL when it is http or https. Blank, missing, and other schemes stay null. The next departure includes published GTFS agency_lang when the stored value is nonblank and has no whitespace. Missing stays null. A stop time with published pickup_type 1 is not used as the next departure. " +
                "translatedStopName is the published Irish stop_name translation when the snapshot has one that differs from the published name. A missing or identical translation stays null. " +
                "Each stop includes the published snapshot id. Missing stays null.",
    )
    fun nearby(
        @RequestParam lat: Double,
        @RequestParam lon: Double,
        @RequestParam(defaultValue = "500") radiusM: Int,
        @RequestParam(defaultValue = "50") limit: Int,
    ): NearbyStopsResponse =
        nearbyDeparturesEnricher.enrich(scheduleQueryService.nearbyStops(lat, lon, radiusM, limit))

    @GetMapping("/stops/{providerId}/{feedId}/{externalId}")
    @Operation(
        summary = "Published stop detail",
        description =
            "Canonical stop id is providerId/feedId/externalId. Returns published stop fields " +
                "and routes that call at the stop. Missing coordinates stay null. platformCode is " +
                "returned when the snapshot publishes platform_code. Missing platform stays null. " +
                "Serving routes are ordered by short name and capped at 40. routeOffset skips earlier routes. " +
                "routesTruncated is true when more serving routes exist past this page. " +
                "The stop timezone is published only when the serving agencies agree, or when the snapshot has one agency. A stop served by agencies with different timezones leaves the stop timezone null. Each serving route includes that route agency timezone. " +
                "Each serving route includes the published GTFS colour when it is six hex digits. Blank or invalid colour stays null. " +
                "Each serving route includes the published agency name when the route agency is in the snapshot. Missing name stays null. " +
                "Each serving route includes the agency URL when it is http or https. Blank, missing, and other schemes stay null. Each serving route includes published GTFS agency_lang when the stored value is nonblank and has no whitespace. Missing stays null. The API does not invent a language from feed_info.",
    )
    fun stop(
        @PathVariable providerId: String,
        @PathVariable feedId: String,
        @PathVariable externalId: String,
        @RequestParam(defaultValue = "0") routeOffset: Int,
    ): StopDetailResponse {
        val id = CanonicalId.of(providerId, feedId, externalId).value
        return scheduleQueryService.stopById(id, routeOffset)
    }

    @GetMapping("/stops/{providerId}/{feedId}/{externalId}/departures")
    @Operation(
        summary = "Stop departures merging schedule and official GTFS-RT trip updates",
        description =
            "Canonical stop id is providerId/feedId/externalId (externalId may contain colons). " +
                "Applies trusted local trip updates when fresh; rejects STALE feeds; marks CANCELLED rows. " +
                "Board freshness is CANCELLED only when every remaining departure is cancelled. " +
                "When serviceDate and afterSeconds are omitted, past departures are hidden and previous-day overnight rows still remaining after midnight are included with their own serviceDate. " +
                "The current board scans later schedule pages when the first page is already past. " +
                "A delayed row stays until its predicted departure. An explicit serviceDate stays a single-day timetable and accepts offset to read later rows. " +
                "platformCode is the published stop platform when the snapshot has one. Missing platform stays null. " +
                "stopCode is the published GTFS stop code when the snapshot has one. Missing stop code stays null. " +
                "The board timezone is published only when the serving agencies agree, or when the snapshot has one agency. A stop served by agencies with different timezones leaves the board timezone null. Each departure row includes the route agency timezone used to interpret its clock. Blank timezone stays null. " +
                "Each departure row includes the published route colour when it is six hex digits. Blank or invalid colour stays null. " +
                "Each departure row includes the published agency name when the route agency is in the snapshot. Missing name stays null. " +
                "Each departure row includes the agency URL when it is http or https. Blank, missing, and other schemes stay null. Each departure row includes published GTFS agency_lang when the stored value is nonblank and has no whitespace. Missing stays null. " +
                "Each departure row includes the published GTFS trip short name when the trip has one. Missing name stays null. " +
                "Stop times with published pickup_type 1 are omitted because no pickup is available. Other pickup types stay on the board. " +
                "Each departure row includes the published pickup type when the value is 0 to 3. Missing or unknown stays null. " +
                "Each departure row includes the published drop-off type when the value is 0 to 3. Missing or unknown stays null. " +
                "Each departure row includes the published stop headsign when the boarded stop has one. Missing headsign stays null. " +
                "Each departure row includes the published trip direction when the trip has one. Missing direction stays null. Each departure row includes the published GTFS block_id when the trip has one. Blank or missing stays null. Each departure row includes the boarded stop timepoint when the value is 0 or 1. Blank, missing, or unknown stays null. Each departure row includes wheelchair_accessible and bikes_allowed when the trip value is 1 or 2. Blank, 0, and unknown stay null. Each departure row includes published GTFS calendar_dates exception_type 1 or 2 for that trip on the row service date. A missing exception stays null. Each departure row includes stored calendar weekdays as serviceDays, plus serviceStartDate and serviceEndDate, when the snapshot has a calendar row. A missing calendar row stays null. Each row includes stored calendar_dates type 1 dates as addedServiceDates and type 2 dates as removedServiceDates. A missing list stays null. The API publishes at most 40 stored exception dates and sets serviceExceptionsTruncated when more exist. The API does not invent exception dates from the weekday calendar. " +
                "Each departure row includes the boarded stop canonical id. Missing stays null. " +
                "The departure headsign is the published trip headsign. A blank trip headsign stays null. " +
                "Does not invent ETAs. Live NTA polling remains disabled.", // pragma: allowlist secret
    )
    fun departures(
        @PathVariable providerId: String,
        @PathVariable feedId: String,
        @PathVariable externalId: String,
        @RequestParam(required = false) // pragma: allowlist secret
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
        serviceDate: LocalDate?,
        @RequestParam(required = false) afterSeconds: Int?, // pragma: allowlist secret
        @RequestParam(defaultValue = "50") limit: Int,
        @RequestParam(defaultValue = "0") offset: Int,
    ): StopDeparturesResponse {
        val id = CanonicalId.of(providerId, feedId, externalId).value
        return departuresMergeService.stopDepartures(
            stopId = id,
            serviceDate = serviceDate,
            afterSeconds = afterSeconds,
            limit = limit,
            offset = offset,
        )
    }
}
