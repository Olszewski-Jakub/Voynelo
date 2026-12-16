package com.sethlen.voynelo.api.v1 // pragma: allowlist secret

import com.sethlen.voynelo.routing.RoutingEngine // pragma: allowlist secret
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.tags.Tag
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/v1")
@Tag(name = "Routing")
class RoutingStatusController(
    private val routingEngine: RoutingEngine,
) {
    @GetMapping("/routing/status")
    @Operation(summary = "Routing engine availability (does not invent itineraries)")
    fun status() = routingEngine.health()
}
