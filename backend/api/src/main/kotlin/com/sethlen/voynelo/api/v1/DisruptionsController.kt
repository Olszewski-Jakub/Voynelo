package com.sethlen.voynelo.api.v1 // pragma: allowlist secret

import com.sethlen.voynelo.realtime.AlertQueryService // pragma: allowlist secret
import com.sethlen.voynelo.realtime.DisruptionsResponse // pragma: allowlist secret
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.tags.Tag
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/v1")
@Tag(name = "Disruptions")
class DisruptionsController(
    private val alertQueryService: AlertQueryService,
) {
    @GetMapping("/disruptions")
    @Operation(
        summary = "Service disruptions from trusted local GTFS-RT alerts",
        description =
            "Aggregates loaded service-alerts feeds. Prefers loaded default-region alert feeds and " +
                "otherwise falls back to other loaded feeds, including the labelled Aurora demo. " +
                "An unloaded feed is UNKNOWN and unavailable, not all-clear. STALE feeds withhold alerts. " +
                "An alert whose active period does not include the current time is omitted. " +
                "Each returned alert carries provenance gtfs-rt-service-alert. " +
                "Informed routes and stops copy a published short name, mode, colour, or stop name only when the schedule match exists. An informed stop also copies a published Irish stop_name translation when it differs from the published name. An informed stop also copies the published GTFS stop_id as externalId. A blank or unmatched id stays null. " +
                "An informed route includes the agency URL when it is http or https. Blank, missing, and other schemes stay null. An informed route includes published GTFS agency_lang when the stored value is nonblank and has no whitespace. Missing stays null.",
    )
    fun disruptions(
        @RequestParam(required = false) routeId: String?, // pragma: allowlist secret
        @RequestParam(required = false) stopId: String?, // pragma: allowlist secret
    ): DisruptionsResponse = alertQueryService.disruptions(routeId, stopId)
}
