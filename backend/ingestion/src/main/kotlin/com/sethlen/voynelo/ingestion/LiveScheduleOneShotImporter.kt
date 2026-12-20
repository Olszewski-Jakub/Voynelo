package com.sethlen.voynelo.ingestion // pragma: allowlist secret

import org.slf4j.LoggerFactory
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardOpenOption

/**
 * Credential-gated one-shot HTTPS GTFS Schedule import helper (no continuous poller).
 * Downloads an allowlisted ZIP into [cacheDir] (must be a trusted GTFS root) then imports locally.
 */
class LiveScheduleOneShotImporter(
    private val fetcher: LiveScheduleHttpFetcher,
    private val cacheDir: Path,
    private val importSnapshot: (GtfsImportRequest) -> GtfsImportResult,
    private val getenv: (String) -> String? = System::getenv,
    private val requiredSecretEnv: String = "NTA_API_KEY",
) {
    private val log = LoggerFactory.getLogger(javaClass)

    data class Target(
        val providerId: String,
        val feedId: String,
        val url: String,
        val secretEnv: String? = null,
        val authHeader: String? = null,
    )

    enum class Status {
        LOADED,
        SKIPPED_MISSING_KEY,
        HTTP_ERROR,
        FAILED,
    }

    data class Outcome(
        val providerId: String,
        val feedId: String,
        val status: Status,
        val detail: String? = null,
        val bytes: Int = 0,
        val snapshotId: String? = null,
    )

    fun importAll(targets: List<Target>): List<Outcome> = targets.map { importOne(it) }

    fun importOne(target: Target): Outcome {
        val envName = (target.secretEnv ?: requiredSecretEnv).trim()
        val apiKey = if (envName.isNotEmpty()) getenv(envName)?.trim().orEmpty() else ""
        if (envName.isNotEmpty() && apiKey.isEmpty()) {
            log.warn(
                "Live schedule one-shot NOT RUN for {}/{} — env {} unset",
                target.providerId,
                target.feedId,
                envName,
            )
            return Outcome(target.providerId, target.feedId, Status.SKIPPED_MISSING_KEY, envName)
        }
        return try {
            val result =
                fetcher.fetch(
                    url = target.url,
                    apiKey = apiKey.ifEmpty { null },
                    apiKeyHeader = target.authHeader,
                )
            if (result.statusCode !in 200..299) {
                return Outcome(
                    target.providerId,
                    target.feedId,
                    Status.HTTP_ERROR,
                    "HTTP ${result.statusCode}",
                    result.bytes.size,
                )
            }
            require(isZipMagic(result.bytes)) {
                "Live schedule payload is not a ZIP archive"
            }
            val cacheRoot = cacheDir.toAbsolutePath().normalize()
            Files.createDirectories(cacheRoot)
            val zipPath = cacheRoot.resolve(safeFileName(target.providerId, target.feedId)).normalize()
            require(zipPath.startsWith(cacheRoot)) {
                "Refusing to write live schedule ZIP outside cache dir"
            }
            Files.write(
                zipPath,
                result.bytes,
                StandardOpenOption.CREATE,
                StandardOpenOption.TRUNCATE_EXISTING,
                StandardOpenOption.WRITE,
            )
            val imported =
                importSnapshot(
                    GtfsImportRequest(
                        providerId = target.providerId,
                        feedId = target.feedId,
                        sourceUriOrPath = zipPath.toAbsolutePath().normalize().toString(),
                        versionLabel = "live-one-shot",
                    ),
                )
            Outcome(
                target.providerId,
                target.feedId,
                Status.LOADED,
                bytes = result.bytes.size,
                snapshotId = imported.snapshotId.toString(),
            )
        } catch (ex: Exception) {
            log.error(
                "Live schedule one-shot failed for {}/{}: {}",
                target.providerId,
                target.feedId,
                ex.message,
                ex,
            )
            Outcome(target.providerId, target.feedId, Status.FAILED, ex.message)
        }
    }

    companion object {
        fun isZipMagic(bytes: ByteArray): Boolean =
            bytes.size >= 4 &&
                bytes[0] == 0x50.toByte() &&
                bytes[1] == 0x4B.toByte() &&
                (bytes[2] == 0x03.toByte() || bytes[2] == 0x05.toByte() || bytes[2] == 0x07.toByte()) &&
                (bytes[3] == 0x04.toByte() || bytes[3] == 0x06.toByte() || bytes[3] == 0x08.toByte())

        fun safeFileName(
            providerId: String,
            feedId: String,
        ): String {
            fun clean(raw: String): String {
                val cleaned = raw.replace(Regex("[^A-Za-z0-9._-]"), "_")
                require(cleaned.isNotBlank()) { "provider/feed id produced an empty cache name" }
                return cleaned
            }
            return "${clean(providerId)}_${clean(feedId)}.zip"
        }
    }
}
