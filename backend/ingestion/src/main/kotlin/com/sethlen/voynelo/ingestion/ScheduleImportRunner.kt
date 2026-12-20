package com.sethlen.voynelo.ingestion // pragma: allowlist secret

import org.slf4j.LoggerFactory
import org.springframework.boot.ApplicationArguments
import org.springframework.boot.ApplicationRunner
import org.springframework.core.annotation.Order
import org.springframework.stereotype.Component

/**
 * Imports configured local GTFS schedule sources after registry sync.
 * Remote/live downloads are never performed here.
 */
@Component
@Order(200)
class ScheduleImportRunner(
    private val properties: ScheduleImportRuntimeProperties,
    private val importer: GtfsSnapshotImporter,
) : ApplicationRunner {
    private val log = LoggerFactory.getLogger(javaClass)

    override fun run(args: ApplicationArguments) {
        if (!properties.enabled) {
            log.info("Schedule import on startup disabled")
            return
        }
        if (properties.sources.isEmpty()) {
            log.info("No schedule import sources configured")
            return
        }
        properties.sources.forEach { source ->
            try {
                val result =
                    importer.importSnapshot(
                        GtfsImportRequest(
                            providerId = source.providerId,
                            feedId = source.feedId,
                            sourceUriOrPath = source.path,
                            versionLabel = source.versionLabel,
                        ),
                    )
                log.info(
                    "Imported schedule snapshot {} for {}/{} stats={}",
                    result.snapshotId,
                    source.providerId,
                    source.feedId,
                    result.stats,
                )
            } catch (ex: Exception) {
                log.error(
                    "Failed to import schedule for {}/{} from {}: {}",
                    source.providerId,
                    source.feedId,
                    source.path,
                    ex.message,
                    ex,
                )
                throw ex
            }
        }
    }
}

data class ScheduleImportRuntimeProperties(
    val enabled: Boolean,
    val sources: List<ScheduleImportSource>,
)

data class ScheduleImportSource(
    val providerId: String,
    val feedId: String,
    val path: String,
    val versionLabel: String? = null,
)
