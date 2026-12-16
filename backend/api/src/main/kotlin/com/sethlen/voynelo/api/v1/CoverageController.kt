package com.sethlen.voynelo.api.v1 // pragma: allowlist secret

import com.sethlen.voynelo.registry.CoverageSnapshot // pragma: allowlist secret
import com.sethlen.voynelo.registry.ProviderRegistry // pragma: allowlist secret
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.tags.Tag
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/v1")
@Tag(name = "Coverage")
class CoverageController(
    private val providerRegistry: ProviderRegistry,
) {
    @GetMapping("/coverage")
    @Operation(summary = "Configured transport coverage by region and provider")
    fun coverage(): CoverageSnapshot = providerRegistry.coverage()
}
