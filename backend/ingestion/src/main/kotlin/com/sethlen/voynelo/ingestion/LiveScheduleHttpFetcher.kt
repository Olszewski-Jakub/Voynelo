package com.sethlen.voynelo.ingestion // pragma: allowlist secret

import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.time.Duration

/**
 * Bounded, opt-in HTTPS fetch for GTFS Schedule ZIP payloads.
 *
 * Callers must pass [livePollingEnabled]=true. Host allowlist + size/timeout caps reduce
 * SSRF and quota risk. This is a one-shot fetcher — not a continuous poller.
 *
 * [permitHttpHosts] is test-only (empty in production) so loopback HTTP servers can exercise
 * the path without TLS.
 */
class LiveScheduleHttpFetcher(
    private val livePollingEnabled: Boolean, // pragma: allowlist secret
    private val allowedHosts: Set<String> = DEFAULT_ALLOWED_HOSTS,
    private val permitHttpHosts: Set<String> = emptySet(),
    private val maxBytes: Long = DEFAULT_MAX_BYTES,
    private val connectTimeout: Duration = Duration.ofSeconds(10),
    private val requestTimeout: Duration = Duration.ofSeconds(180),
    private val client: HttpClient =
        HttpClient
            .newBuilder()
            .connectTimeout(connectTimeout)
            .followRedirects(HttpClient.Redirect.NEVER)
            .build(),
) {
    data class FetchResult(
        val url: String,
        val statusCode: Int,
        val bytes: ByteArray,
        val contentType: String?,
    )

    fun fetch(
        url: String,
        apiKey: String? = null,
        apiKeyHeader: String? = null,
    ): FetchResult {
        require(livePollingEnabled) { // pragma: allowlist secret
            "Live HTTP fetch refused: live polling flag is not enabled"
        }
        val uri = URI.create(url.trim())
        val host = requireNotNull(uri.host?.lowercase()) { "Live fetch URL missing host" }
        val scheme = uri.scheme?.lowercase()
        val httpsOk = scheme == "https"
        val httpOk = scheme == "http" && host in permitHttpHosts
        require(httpsOk || httpOk) {
            "Live fetch requires https:// (or test-only http for permitHttpHosts); got $scheme"
        }
        require(uri.userInfo == null) { "Live fetch URL must not embed credentials" }
        require(host in allowedHosts) {
            "Host '$host' is not in the live-fetch allowlist"
        }

        val builder =
            HttpRequest
                .newBuilder(uri)
                .timeout(requestTimeout)
                .GET()
                .header("Accept", "application/zip, application/octet-stream, */*")
        val header = apiKeyHeader?.trim().orEmpty()
        val key = apiKey?.trim().orEmpty()
        if (header.isNotEmpty()) {
            require(key.isNotEmpty()) { "API key header '$header' requires a non-blank key value" }
            builder.header(header, key)
        }

        val response = client.send(builder.build(), HttpResponse.BodyHandlers.ofByteArray())
        val declaredLength = response.headers().firstValue("content-length").orElse(null)?.toLongOrNull()
        if (declaredLength != null) {
            require(declaredLength <= maxBytes) {
                "Live fetch payload exceeds size bound ($maxBytes bytes)"
            }
        }
        val body = response.body() ?: ByteArray(0)
        require(body.size.toLong() <= maxBytes) {
            "Live fetch payload exceeds size bound ($maxBytes bytes)"
        }
        return FetchResult(
            url = uri.toString(),
            statusCode = response.statusCode(),
            bytes = body,
            contentType = response.headers().firstValue("content-type").orElse(null),
        )
    }

    companion object {
        // Matches GtfsFeedSource compressed ZIP bound; TFI GTFS_All.zip exceeded 64 MiB on 19 Dec 2026.
        const val DEFAULT_MAX_BYTES: Long = 192L * 1024L * 1024L
        val DEFAULT_ALLOWED_HOSTS: Set<String> =
            setOf(
                "api.nationaltransport.ie",
                "www.transportforireland.ie",
                "transportforireland.ie",
            )
    }
}
