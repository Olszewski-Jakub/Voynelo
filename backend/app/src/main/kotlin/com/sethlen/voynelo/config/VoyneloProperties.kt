package com.sethlen.voynelo.config // pragma: allowlist secret

import jakarta.validation.constraints.NotBlank
import org.springframework.boot.context.properties.ConfigurationProperties
import org.springframework.validation.annotation.Validated

@Validated
@ConfigurationProperties(prefix = "voynelo") // pragma: allowlist secret
data class VoyneloProperties( // pragma: allowlist secret
    @field:NotBlank val env: String = "local",
    @field:NotBlank val dataMode: String = "fixture", // pragma: allowlist secret
    val enableLivePolling: Boolean = false, // pragma: allowlist secret
    @field:NotBlank val defaultRegion: String = "ie",
    val regionConfigDir: String = "config/regions",
    val syncRegistryOnStartup: Boolean = true,
)
