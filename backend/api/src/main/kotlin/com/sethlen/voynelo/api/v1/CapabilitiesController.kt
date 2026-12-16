package com.sethlen.voynelo.api.v1 // pragma: allowlist secret

import com.sethlen.voynelo.domain.RegionId // pragma: allowlist secret
import com.sethlen.voynelo.registry.ImplementedCapabilities // pragma: allowlist secret
import com.sethlen.voynelo.registry.ProviderRegistry // pragma: allowlist secret
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.tags.Tag
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/v1")
@Tag(name = "Capabilities")
class CapabilitiesController(
    private val providerRegistry: ProviderRegistry,
) {
    @GetMapping("/capabilities")
    @Operation(summary = "Honest capability surface for a region")
    fun capabilities(
        @RequestParam(required = false, defaultValue = "ie") region: String, // pragma: allowlist secret
    ): Map<String, Any?> {
        val regionId = RegionId(region)
        val registered = providerRegistry.findRegion(regionId)
            ?: throw IllegalArgumentException("Unknown region '$region'")
        return ImplementedCapabilities.forRegion(registered)
    }
}
