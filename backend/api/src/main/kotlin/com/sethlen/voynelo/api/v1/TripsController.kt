package com.sethlen.voynelo.api.v1 // pragma: allowlist secret

import com.sethlen.voynelo.domain.CanonicalId // pragma: allowlist secret
import com.sethlen.voynelo.ingestion.TripDetailResponse // pragma: allowlist secret
import com.sethlen.voynelo.realtime.TripDetailMergeService // pragma: allowlist secret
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
    private val tripDetailMergeService: TripDetailMergeService,
) {
    @GetMapping("/trips/{providerId}/{feedId}/{externalId}")
    @Operation(
        summary = "Trip detail from the published schedule snapshot",
        description =
                "Canonical trip id is providerId/feedId/externalId. Returns published stop times " +
                "and GTFS shape points. Missing shapes stay empty. A fresh matching trip update " +
                "adds official delay, estimated ISO times, or cancellation when the trip operates " +
                "on the requested service date. Published times stay unchanged. " +
                "Stale trip updates are rejected. serviceDate defaults to the route agency local date. The trip timezone is the route agency timezone. " +
                "Stop times are returned 400 at a time. stopOffset skips earlier stops. " +
                "stopTimesTruncated is true when more stop times exist past this page. " +
                "Shape points are returned 4000 at a time. shapeOffset skips earlier points. " +
                "Each shape point includes published GTFS shape_dist_traveled when the stored value is finite and not negative. Missing, negative, or non-finite stays null. The API does not invent a distance or a unit. " +
                "shapeTruncated is true when more shape points exist past this page. " +
                "Each stop time includes the published platform when the snapshot has one. Missing platform stays null. " +
                "Each stop time includes the agency timezone used to interpret its published clocks. " +
                "A stop updated by a fresh trip update also carries that observation time and receipt time. Schedule-only stops leave those times absent. " +
                "The trip includes the published route colour when it is six hex digits. Blank or invalid colour stays null. " +
                "agencyName is the published operator name when the route agency is in the snapshot. Missing name stays null. agencyUrl is the published operator URL when it is http or https. Blank, missing, and other schemes stay null. agencyLang is the published GTFS agency_lang when the stored value is nonblank and has no whitespace. Missing stays null. The API does not invent a language from feed_info. Each stop time includes the published stop headsign when the snapshot has one. Blank or missing stays null. Each stop time includes published GTFS pickup_type and drop_off_type when the value is 0 to 3. Missing or unknown stays null. The trip includes the published GTFS block_id when the trip has one. Blank or missing stays null. The trip includes wheelchair_accessible and bikes_allowed when the value is 1 or 2. Blank, 0, and unknown stay null. Each stop time includes published GTFS timepoint 0 or 1. Blank, missing, or unknown stays null. The trip includes published GTFS calendar_dates exception_type 1 or 2 for the requested service date. A missing exception stays null. The trip includes published calendar weekdays and start and end dates when the snapshot has a calendar row. A missing calendar row stays null. The trip includes published calendar_dates type 1 dates as addedServiceDates and type 2 dates as removedServiceDates, at most 40 dates. A missing list stays null. serviceExceptionsTruncated is true when more stored exception dates exist.",
    )
    fun trip(
        @PathVariable providerId: String,
        @PathVariable feedId: String,
        @PathVariable externalId: String,
        @RequestParam(required = false) // pragma: allowlist secret
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
        serviceDate: LocalDate?,
        @RequestParam(defaultValue = "0") stopOffset: Int,
        @RequestParam(defaultValue = "0") shapeOffset: Int,
    ): TripDetailResponse {
        val id = CanonicalId.of(providerId, feedId, externalId).value
        return tripDetailMergeService.tripById(id, serviceDate, stopOffset, shapeOffset)
    }
}
