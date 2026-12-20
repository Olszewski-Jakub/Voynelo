package com.sethlen.voynelo.api.v1 // pragma: allowlist secret

import com.sethlen.voynelo.realtime.AlertQueryService // pragma: allowlist secret
import com.sethlen.voynelo.realtime.ServiceAlertsResponse // pragma: allowlist secret
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.tags.Tag
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/v1")
@Tag(name = "Alerts")
class AlertsController(
    private val alertQueryService: AlertQueryService,
) {
    @GetMapping("/alerts/{providerId}/{feedId}")
    @Operation(
        summary = "Service alerts from trusted local GTFS-RT",
        description =
            "Synthetic/local protobuf only. STALE feeds withhold alerts. " +
                "An alert whose active period does not include the current time is omitted. " +
                "Each returned alert carries provenance gtfs-rt-service-alert. " +
                "Informed routes and stops copy a published short name, mode, colour, or stop name only when the schedule match exists. An informed stop also copies a published Irish stop_name translation when it differs from the published name. An informed stop also copies the published GTFS stop_id as externalId. A blank or unmatched id stays null. " +
                "An informed route includes the agency URL when it is http or https. Blank, missing, and other schemes stay null. An informed route includes published GTFS agency_lang when the stored value is nonblank and has no whitespace. Missing stays null. " +
                "Live NTA polling is disabled; coverage is not claimed.",
    )
    fun alerts(
        @PathVariable providerId: String,
        @PathVariable feedId: String,
    ): ServiceAlertsResponse = alertQueryService.alerts(providerId, feedId)
}
