package com.sethlen.voynelo.api.v1 // pragma: allowlist secret

import com.sethlen.voynelo.ingestion.ScheduleQueryService // pragma: allowlist secret
import com.sethlen.voynelo.ingestion.SearchResponse // pragma: allowlist secret
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.tags.Tag
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/v1")
@Tag(name = "Search")
class SearchController(
    private val scheduleQueryService: ScheduleQueryService,
) {
    @GetMapping("/search")
    @Operation(
        summary = "Search published stops and routes by name or id",
        description =
            "Prefers published snapshots for the default region's providers when any exist; " +
                "otherwise falls back to other published snapshots. " +
                "Stops and routes are each capped by limit (1 to 100). " +
                "stopOffset and routeOffset skip earlier matches in each list. " +
                "stopsTruncated and routesTruncated are true when more matches exist past that page. " +
                "Each stop includes the published platform when the snapshot has one. Missing platform stays null. " +
                "Each route includes the route agency timezone. A stop timezone is published only when the serving agencies agree, or when the snapshot has one agency. A stop served by agencies with different timezones leaves the stop timezone null. " +
                "Each route includes the published GTFS colour when it is six hex digits. Blank or invalid colour stays null. " +
                "Each route includes the published agency name when the route agency is in the snapshot. Missing name stays null. " +
                "Each route includes the agency URL when it is http or https. Blank, missing, and other schemes stay null. Each route includes published GTFS agency_lang when the stored value is nonblank and has no whitespace. Missing stays null. The API does not invent a language from feed_info. " +
                "Each stop includes translatedStopName when the snapshot publishes an Irish stop_name translation that differs from the published name. Search also matches that published translation. A missing or identical translation stays null. " +
                "Each stop and route includes the published snapshot id. Missing stays null.",
    )
    fun search(
        @RequestParam q: String,
        @RequestParam(defaultValue = "25") limit: Int,
        @RequestParam(defaultValue = "0") stopOffset: Int,
        @RequestParam(defaultValue = "0") routeOffset: Int,
    ): SearchResponse = scheduleQueryService.search(q, limit, stopOffset, routeOffset)
}
