package com.sethlen.voynelo.realtime // pragma: allowlist secret

import com.sun.net.httpserver.HttpServer
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import java.net.InetSocketAddress
import java.util.concurrent.Executors

class LiveRtHttpFetcherTest {
    private lateinit var server: HttpServer
    private var port: Int = 0

    @BeforeEach
    fun startServer() {
        server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.executor = Executors.newCachedThreadPool()
        server.createContext("/ok") { exchange ->
            val key = exchange.requestHeaders.getFirst("Ocp-Apim-Subscription-Key")
            val body = if (key == "test-key") byteArrayOf(10, 1, 8) else byteArrayOf()
            val status = if (key == "test-key") 200 else 401
            exchange.sendResponseHeaders(status, body.size.toLong())
            exchange.responseBody.use { it.write(body) }
        }
        server.createContext("/huge") { exchange ->
            val body = ByteArray(64)
            exchange.sendResponseHeaders(200, body.size.toLong())
            exchange.responseBody.use { it.write(body) }
        }
        server.start()
        port = server.address.port
    }

    @AfterEach
    fun stopServer() {
        server.stop(0)
    }

    @Test
    fun `refuses fetch when live polling flag is off`() {
        val fetcher = LiveRtHttpFetcher(livePollingEnabled = false) // pragma: allowlist secret
        assertThatThrownBy {
            fetcher.fetch("https://api.nationaltransport.ie/gtfsr/v2/TripUpdates")
        }.hasMessageContaining("live polling flag")
    }

    @Test
    fun `rejects non-https unknown hosts and credentialed urls`() {
        val fetcher = LiveRtHttpFetcher(livePollingEnabled = true) // pragma: allowlist secret
        assertThatThrownBy { fetcher.fetch("http://api.nationaltransport.ie/x") }
            .hasMessageContaining("https")
        assertThatThrownBy { fetcher.fetch("https://evil.example/x") }
            .hasMessageContaining("allowlist")
        assertThatThrownBy { fetcher.fetch("https://user:pass@api.nationaltransport.ie/x") }
            .hasMessageContaining("credentials")
    }

    @Test
    fun `fetches allowlisted loopback with api key header`() {
        val fetcher =
            LiveRtHttpFetcher(
                livePollingEnabled = true, // pragma: allowlist secret
                allowedHosts = setOf("127.0.0.1"),
                permitHttpHosts = setOf("127.0.0.1"),
            )
        val result =
            fetcher.fetch(
                url = "http://127.0.0.1:$port/ok",
                apiKey = "test-key",
                apiKeyHeader = "Ocp-Apim-Subscription-Key",
            )
        assertThat(result.statusCode).isEqualTo(200)
        assertThat(result.bytes).hasSize(3)
    }

    @Test
    fun `requires key when header configured and enforces size bound`() {
        val fetcher =
            LiveRtHttpFetcher(
                livePollingEnabled = true, // pragma: allowlist secret
                allowedHosts = setOf("127.0.0.1"),
                permitHttpHosts = setOf("127.0.0.1"),
                maxBytes = 8,
            )
        assertThatThrownBy {
            fetcher.fetch(
                url = "http://127.0.0.1:$port/ok",
                apiKeyHeader = "Ocp-Apim-Subscription-Key",
            )
        }.hasMessageContaining("non-blank key")

        assertThatThrownBy {
            fetcher.fetch(url = "http://127.0.0.1:$port/huge")
        }.hasMessageContaining("size bound")
    }
}
