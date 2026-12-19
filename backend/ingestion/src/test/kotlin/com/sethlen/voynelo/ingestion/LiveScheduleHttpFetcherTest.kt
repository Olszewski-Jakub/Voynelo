package com.sethlen.voynelo.ingestion // pragma: allowlist secret

import com.sun.net.httpserver.HttpServer
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import java.net.InetSocketAddress
import java.util.concurrent.Executors

class LiveScheduleHttpFetcherTest {
    private lateinit var server: HttpServer
    private var port: Int = 0

    @BeforeEach
    fun startServer() {
        server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.executor = Executors.newCachedThreadPool()
        server.createContext("/ok") { exchange ->
            val body = byteArrayOf(0x50, 0x4B, 0x03, 0x04, 1, 2, 3)
            exchange.sendResponseHeaders(200, body.size.toLong())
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
        val fetcher = LiveScheduleHttpFetcher(livePollingEnabled = false) // pragma: allowlist secret
        assertThatThrownBy {
            fetcher.fetch("https://www.transportforireland.ie/transitData/Data/GTFS_All.zip")
        }.hasMessageContaining("live polling flag")
    }

    @Test
    fun `rejects non-https unknown hosts and credentialed urls`() {
        val fetcher = LiveScheduleHttpFetcher(livePollingEnabled = true) // pragma: allowlist secret
        assertThatThrownBy { fetcher.fetch("http://www.transportforireland.ie/x") }
            .hasMessageContaining("https")
        assertThatThrownBy { fetcher.fetch("https://evil.example/x") }
            .hasMessageContaining("allowlist")
        assertThatThrownBy { fetcher.fetch("https://user:pass@www.transportforireland.ie/x") }
            .hasMessageContaining("credentials")
    }

    @Test
    fun `fetches allowlisted loopback zip bytes`() {
        val fetcher =
            LiveScheduleHttpFetcher(
                livePollingEnabled = true, // pragma: allowlist secret
                allowedHosts = setOf("127.0.0.1"),
                permitHttpHosts = setOf("127.0.0.1"),
            )
        val result = fetcher.fetch(url = "http://127.0.0.1:$port/ok")
        assertThat(result.statusCode).isEqualTo(200)
        assertThat(result.bytes.take(2)).containsExactly(0x50.toByte(), 0x4B.toByte())
    }

    @Test
    fun `enforces size bound`() {
        val fetcher =
            LiveScheduleHttpFetcher(
                livePollingEnabled = true, // pragma: allowlist secret
                allowedHosts = setOf("127.0.0.1"),
                permitHttpHosts = setOf("127.0.0.1"),
                maxBytes = 8,
            )
        assertThatThrownBy {
            fetcher.fetch(url = "http://127.0.0.1:$port/huge")
        }.hasMessageContaining("size bound")
    }
}
