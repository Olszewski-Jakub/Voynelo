package com.sethlen.voynelo.realtime // pragma: allowlist secret

import com.sun.net.httpserver.HttpServer
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import java.net.InetSocketAddress
import java.util.concurrent.Executors

class LiveRtOneShotImporterTest {
    private lateinit var server: HttpServer
    private var port: Int = 0
    private val loaded = mutableListOf<Triple<String, ByteArray, String>>()

    @BeforeEach
    fun startServer() {
        server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.executor = Executors.newCachedThreadPool()
        server.createContext("/tu") { exchange ->
            val key = exchange.requestHeaders.getFirst("Ocp-Apim-Subscription-Key")
            val body = if (key == "good-key") byteArrayOf(10, 2, 8, 1) else byteArrayOf()
            val status = if (key == "good-key") 200 else 401
            exchange.sendResponseHeaders(status, body.size.toLong())
            exchange.responseBody.use { it.write(body) }
        }
        server.start()
        port = server.address.port
    }

    @AfterEach
    fun stopServer() {
        server.stop(0)
    }

    private fun importer(env: Map<String, String>): LiveRtOneShotImporter {
        val fetcher =
            LiveRtHttpFetcher(
                livePollingEnabled = true, // pragma: allowlist secret
                allowedHosts = setOf("127.0.0.1"),
                permitHttpHosts = setOf("127.0.0.1"),
            )
        return LiveRtOneShotImporter(
            fetcher = fetcher,
            loadBytes = { req, bytes, uri -> loaded += Triple(req.feedId, bytes, uri) },
            getenv = { env[it] },
        )
    }

    @Test
    fun `skips when secret env missing`() {
        val outcome =
            importer(emptyMap()).importOne(
                LiveRtOneShotImporter.Target(
                    providerId = "ie.nta",
                    feedId = "trip-updates",
                    url = "http://127.0.0.1:$port/tu",
                    secretEnv = "NTA_API_KEY",
                    authHeader = "Ocp-Apim-Subscription-Key",
                ),
            )
        assertThat(outcome.status).isEqualTo(LiveRtOneShotImporter.Status.SKIPPED_MISSING_KEY)
        assertThat(loaded).isEmpty()
    }

    @Test
    fun `loads bytes when key present`() {
        val outcome =
            importer(mapOf("NTA_API_KEY" to "good-key")).importOne(
                LiveRtOneShotImporter.Target(
                    providerId = "ie.nta",
                    feedId = "trip-updates",
                    url = "http://127.0.0.1:$port/tu",
                    secretEnv = "NTA_API_KEY",
                    authHeader = "Ocp-Apim-Subscription-Key",
                ),
            )
        assertThat(outcome.status).isEqualTo(LiveRtOneShotImporter.Status.LOADED)
        assertThat(outcome.bytes).isEqualTo(4)
        assertThat(loaded).hasSize(1)
        assertThat(loaded.single().first).isEqualTo("trip-updates")
    }

    @Test
    fun `reports http error on bad key`() {
        val outcome =
            importer(mapOf("NTA_API_KEY" to "bad")).importOne(
                LiveRtOneShotImporter.Target(
                    providerId = "ie.nta",
                    feedId = "trip-updates",
                    url = "http://127.0.0.1:$port/tu",
                    secretEnv = "NTA_API_KEY",
                    authHeader = "Ocp-Apim-Subscription-Key",
                ),
            )
        assertThat(outcome.status).isEqualTo(LiveRtOneShotImporter.Status.HTTP_ERROR)
        assertThat(loaded).isEmpty()
    }
}
