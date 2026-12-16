package com.sethlen.voynelo.config // pragma: allowlist secret

import jakarta.validation.constraints.NotBlank
import org.springframework.boot.context.properties.ConfigurationProperties
import org.springframework.validation.annotation.Validated
import java.time.Instant

@Validated
@ConfigurationProperties(prefix = "voynelo") // pragma: allowlist secret
data class VoyneloProperties( // pragma: allowlist secret
    @field:NotBlank val env: String = "local",
    @field:NotBlank val dataMode: String = "fixture", // pragma: allowlist secret
    val enableLivePolling: Boolean = false, // pragma: allowlist secret
    @field:NotBlank val defaultRegion: String = "ie",
    val regionConfigDir: String = "config/regions",
    val syncRegistryOnStartup: Boolean = true,
    /**
     * When true, exposes `/v1/internal/feed-health` with per-feed diagnostics.
     * Defaults to true only for local env via application-local.yml; never enable in public prod.
     */
    val exposeFeedHealthDetails: Boolean = false, // pragma: allowlist secret
    val scheduleImport: ScheduleImportProperties = ScheduleImportProperties(),
    val realtime: RealtimeProperties = RealtimeProperties(),
    val vehicleHistory: VehicleHistoryProperties = VehicleHistoryProperties(),
)

data class ScheduleImportProperties(
    /** When true and dataMode is fixture, import configured local GTFS sources on startup. */ // pragma: allowlist secret
    val onStartup: Boolean = true, // pragma: allowlist secret
    val sources: List<ScheduleImportSourceProperties> = emptyList(),
)

data class ScheduleImportSourceProperties(
    @field:NotBlank val providerId: String = "",
    @field:NotBlank val feedId: String = "",
    /** Filesystem path or file: URI under trusted roots (fixtures/, config/). */ // pragma: allowlist secret
    @field:NotBlank val path: String = "",
    val versionLabel: String? = null,
)

data class RealtimeProperties(
    /**
     * When true and dataMode is fixture with live polling off, load local GTFS-RT // pragma: allowlist secret
     * protobuf files declared in the region registry on startup.
     */
    val onStartup: Boolean = true, // pragma: allowlist secret
    /**
     * Optional fixed instant for freshness evaluation (fixture demos / tests). // pragma: allowlist secret
     * When null, wall-clock time is used. Aurora synthetic packs use header
     * timestamp 2024-12-16T12:00:00Z — pin near that for deterministic STALE checks.
     */
    val evaluationInstant: Instant? = null, // pragma: allowlist secret
    /**
     * When true with enableLivePolling and NTA_API_KEY, fetch allowlisted HTTPS
     * GTFS-RT feeds once at startup into the in-memory store. Not a continuous poller.
     */
    val liveOneShot: Boolean = false, // pragma: allowlist secret
)

data class VehicleHistoryProperties(
    /** When true, persist public vehicle samples from trusted RT loads. */
    val enabled: Boolean = true,
    /** Bounded retention for public vehicle observations (days). */
    val retentionDays: Int = 14,
    /** Purge expired rows once on startup after RT import. */
    val purgeOnStartup: Boolean = true,
)
