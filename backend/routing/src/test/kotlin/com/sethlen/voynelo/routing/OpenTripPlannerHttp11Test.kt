package com.sethlen.voynelo.routing // pragma: allowlist secret

import com.fasterxml.jackson.module.kotlin.jacksonObjectMapper
import com.sun.net.httpserver.HttpServer
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.web.client.RestClient
import java.net.InetSocketAddress
import java.time.Instant
import java.util.concurrent.atomic.AtomicReference

class OpenTripPlannerHttp11Test {
    @Test
    fun `plan posts GraphQL over HTTP 1_1 without an h2c upgrade`() {
        val seenUpgrade = AtomicReference<String?>(null)
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.createContext("/otp/actuators/health") { exchange ->
            seenUpgrade.compareAndSet(null, exchange.requestHeaders.getFirst("Upgrade"))
            val body = """{"status":"UP"}""".toByteArray()
            exchange.sendResponseHeaders(200, body.size.toLong())
            exchange.responseBody.use { it.write(body) }
        }
        server.createContext("/otp/gtfs/v1") { exchange ->
            seenUpgrade.set(exchange.requestHeaders.getFirst("Upgrade"))
            val requestBody = exchange.requestBody.readBytes()
            check(requestBody.isNotEmpty())
            val body =
                """
                {"data":{"plan":{"itineraries":[{"duration":840,"numberOfTransfers":0,"legs":[{"mode":"BUS","duration":840,"from":{"name":"Aurora College Green"},"to":{"name":"Aurora Harbour Terminal"}}]}]}}}
                """.trimIndent().toByteArray()
            exchange.sendResponseHeaders(200, body.size.toLong())
            exchange.responseBody.use { it.write(body) }
        }
        server.start()
        try {
            val port = server.address.port
            val engine =
                OpenTripPlannerRoutingEngine(
                    OpenTripPlannerProperties(enabled = true, baseUrl = "http://127.0.0.1:$port"),
                    RestClient.builder(),
                    jacksonObjectMapper(),
                )
            val result =
                engine.plan(
                    JourneyPlanRequest(
                        fromLat = 53.34440,
                        fromLon = -6.25970,
                        toLat = 53.34750,
                        toLon = -6.25000,
                        departAt = Instant.parse("2026-12-19T09:00:00Z"),
                    ),
                )
            assertThat(seenUpgrade.get()).isNull()
            assertThat(result).isInstanceOf(JourneyPlanResult.Itineraries::class.java)
            val itineraries = result as JourneyPlanResult.Itineraries
            assertThat(itineraries.itineraries).hasSize(1)
            assertThat(itineraries.itineraries.single().legs.single().mode).isEqualTo("BUS")
        } finally {
            server.stop(0)
        }
    }
}
