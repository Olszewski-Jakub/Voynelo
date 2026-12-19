package com.sethlen.voynelo.realtime // pragma: allowlist secret

import org.slf4j.LoggerFactory

/**
 * Credential-gated one-shot HTTPS GTFS-RT import helper (no continuous poller).
 */
class LiveRtOneShotImporter(
    private val fetcher: LiveRtHttpFetcher,
    private val loadBytes: (RealtimeLoadRequest, ByteArray, String) -> Unit,
    private val getenv: (String) -> String? = System::getenv,
) {
    private val log = LoggerFactory.getLogger(javaClass)

    data class Target(
        val providerId: String,
        val feedId: String,
        val url: String,
        val entityType: String? = null,
        val staticFeedRef: String? = null,
        val maxAgeSeconds: Int? = null,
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
    )

    fun importAll(targets: List<Target>): List<Outcome> =
        targets.map { target -> importOne(target) }

    fun importOne(target: Target): Outcome {
        val envName = target.secretEnv?.trim().orEmpty()
        val apiKey =
            if (envName.isNotEmpty()) {
                getenv(envName)?.trim().orEmpty()
            } else {
                ""
            }
        if (envName.isNotEmpty() && apiKey.isEmpty()) {
            log.warn(
                "Live one-shot NOT RUN for {}/{} — env {} unset",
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
            loadBytes(
                RealtimeLoadRequest(
                    providerId = target.providerId,
                    feedId = target.feedId,
                    entityType = target.entityType,
                    staticFeedRef = target.staticFeedRef,
                    sourceUriOrPath = target.url,
                    maxAgeSeconds = target.maxAgeSeconds,
                ),
                result.bytes,
                result.url,
            )
            Outcome(target.providerId, target.feedId, Status.LOADED, bytes = result.bytes.size)
        } catch (ex: Exception) {
            log.error(
                "Live one-shot failed for {}/{}: {}",
                target.providerId,
                target.feedId,
                ex.message,
                ex,
            )
            Outcome(target.providerId, target.feedId, Status.FAILED, ex.message)
        }
    }
}
