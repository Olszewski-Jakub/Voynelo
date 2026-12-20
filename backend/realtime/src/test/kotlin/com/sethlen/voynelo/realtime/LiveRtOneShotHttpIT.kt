package com.sethlen.voynelo.realtime // pragma: allowlist secret

import com.sethlen.voynelo.registry.FeedImportStatusReporter // pragma: allowlist secret
import com.sethlen.voynelo.registry.NoOpVehicleHistoryRecorder // pragma: allowlist secret
import com.sun.net.httpserver.HttpServer
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import java.net.InetSocketAddress
import java.nio.file.Files
import java.nio.file.Path
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import java.util.concurrent.Executors

/**
 * End-to-end one-shot path: HTTP (NTA-style auth header) → fetcher → importer → feed store.
 * Uses synthetic Aurora GTFS-RT bytes (labelled fixtures) over loopback — not a live NTA call. // pragma: allowlist secret
 */
class LiveRtOneShotHttpIT {
    private val repoRoot: Path =
        Path.of("").toAbsolutePath().let { start ->
            generateSequence(start) { it.parent }.first { candidate ->
                candidate.resolve("config/regions").toFile().isDirectory
            }
        }

    private val fixtureBytes: ByteArray = // pragma: allowlist secret
        Files.readAllBytes(repoRoot.resolve("fixtures/synthetic/aurora/gtfsrt/trip_updates.pb")) // pragma: allowlist secret

    private lateinit var server: HttpServer
    private var port: Int = 0

    private object NoOpReporter : FeedImportStatusReporter {
        override fun recordStarted(
            providerId: String,
            feedId: String,
        ) = Unit

        override fun recordSucceeded(
            providerId: String,
            feedId: String,
            sourceTimestamp: Instant?,
            receivedAt: Instant,
        ) = Unit

        override fun recordFailed(
            providerId: String,
            feedId: String,
            errorMessage: String,
            receivedAt: Instant,
        ) = Unit

        override fun markDisabled(
            providerId: String,
            feedId: String,
        ) = Unit
    }

    @BeforeEach
    fun startServer() {
        server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.executor = Executors.newCachedThreadPool()
        server.createContext("/gtfsr/v2/TripUpdates") { exchange ->
            val key = exchange.requestHeaders.getFirst("Ocp-Apim-Subscription-Key")
            if (key != "test-nta-key") {
                exchange.sendResponseHeaders(401, -1)
                exchange.close()
                return@createContext
            }
            exchange.responseHeaders.add("Content-Type", "application/x-protobuf")
            exchange.sendResponseHeaders(200, fixtureBytes.size.toLong()) // pragma: allowlist secret
            exchange.responseBody.use { it.write(fixtureBytes) } // pragma: allowlist secret
        }
        server.start()
        port = server.address.port
    }

    @AfterEach
    fun stopServer() {
        server.stop(0)
    }

    @Test
    fun `one-shot HTTP import loads GTFS-RT trip updates into the store`() {
        val clock = Clock.fixed(Instant.parse("2024-12-16T16:00:30Z"), ZoneOffset.UTC)
        val store = RealtimeFeedStore()
        val loader =
            RealtimeFeedLoader(
                source = TrustedRtFeedSource(TrustedRtFeedSource.defaultTrustedRoots(repoRoot)),
                parser = GtfsRtFeedParser(clock),
                store = store,
                reporter = NoOpReporter,
                clock = clock,
                vehicleHistory = NoOpVehicleHistoryRecorder(),
            )
        val fetcher =
            LiveRtHttpFetcher(
                livePollingEnabled = true, // pragma: allowlist secret
                allowedHosts = setOf("127.0.0.1"),
                permitHttpHosts = setOf("127.0.0.1"),
            )
        val importer =
            LiveRtOneShotImporter(
                fetcher = fetcher,
                loadBytes = { req, bytes, uri -> loader.loadBytes(req, bytes, uri) },
                getenv = { if (it == "NTA_API_KEY") "test-nta-key" else null },
            )

        val outcome =
            importer.importOne(
                LiveRtOneShotImporter.Target(
                    providerId = "ie.nta",
                    feedId = "trip-updates",
                    url = "http://127.0.0.1:$port/gtfsr/v2/TripUpdates",
                    entityType = "trip-update",
                    secretEnv = "NTA_API_KEY",
                    authHeader = "Ocp-Apim-Subscription-Key",
                ),
            )

        assertThat(outcome.status).isEqualTo(LiveRtOneShotImporter.Status.LOADED)
        assertThat(outcome.bytes).isEqualTo(fixtureBytes.size) // pragma: allowlist secret
        val feed = store.get("ie.nta", "trip-updates")
        assertThat(feed).isNotNull
        assertThat(feed!!.tripUpdates).isNotEmpty
    }
}
