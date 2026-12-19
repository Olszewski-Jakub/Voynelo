package com.sethlen.voynelo.routing // pragma: allowlist secret

import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.ObjectMapper
import org.slf4j.LoggerFactory
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty
import org.springframework.boot.context.properties.EnableConfigurationProperties
import org.springframework.http.MediaType
import org.springframework.stereotype.Component
import org.springframework.http.client.JdkClientHttpRequestFactory
import org.springframework.web.client.RestClient
import org.springframework.web.client.RestClientException
import java.net.http.HttpClient
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/**
 * OTP2 GraphQL adapter. Never fabricates itineraries when OTP is down, disabled,
 * or returns an empty plan.
 */
@Component
@EnableConfigurationProperties(OpenTripPlannerProperties::class)
@ConditionalOnProperty(prefix = "voynelo.routing.otp", name = ["enabled"], havingValue = "true") // pragma: allowlist secret
class OpenTripPlannerRoutingEngine(
    private val properties: OpenTripPlannerProperties,
    restClientBuilder: RestClient.Builder,
    private val objectMapper: ObjectMapper,
) : RoutingEngine {
    private val log = LoggerFactory.getLogger(javaClass)
    // OTP 2.10 / Grizzly does not complete Java's default h2c upgrade and then
    // times out while reading the GraphQL POST body. Stay on HTTP/1.1.
    private val client =
        restClientBuilder
            .clone()
            .requestFactory(otpHttp11RequestFactory(properties))
            .baseUrl(properties.baseUrl.trimEnd('/'))
            .build()

    override fun health(): RoutingEngineHealth {
        return try {
            // Prefer ActuatorAPI; fall back to a cheap GraphQL ping when actuators are disabled.
            try {
                client.get().uri("/otp/actuators/health").retrieve().toBodilessEntity()
            } catch (actuatorEx: RestClientException) {
                client
                    .post()
                    .uri(OtpGtfsGraphQl.ENDPOINT)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body("""{"query":"{ __typename }"}""")
                    .retrieve()
                    .toBodilessEntity()
            }
            RoutingEngineHealth(
                available = true,
                engine = "opentripplanner",
                detail = "OTP reachable at ${properties.baseUrl}",
                checkedAt = Instant.now(),
            )
        } catch (ex: RestClientException) {
            log.info("OTP health check failed: {}", ex.message)
            RoutingEngineHealth(
                available = false, // pragma: allowlist secret
                engine = "opentripplanner",
                detail = "OTP unavailable: ${ex.message}",
                checkedAt = Instant.now(),
            )
        }
    }

    override fun plan(request: JourneyPlanRequest): JourneyPlanResult {
        val health = health()
        if (!health.available) {
            return JourneyPlanResult.Unavailable(
                "OpenTripPlanner is not available at ${properties.baseUrl}.",
            )
        }

        val payload = OtpGtfsGraphQl.planRequestBody(request, objectMapper)
        return try {
            val body =
                client
                    .post()
                    .uri(OtpGtfsGraphQl.ENDPOINT)
                    .contentType(MediaType.APPLICATION_JSON)
                    .header("OTPTimeout", properties.readTimeoutMs.toString())
                    .body(payload)
                    .retrieve()
                    .body(String::class.java)
                    ?: return JourneyPlanResult.Unavailable("OTP returned an empty GraphQL body.")

            OtpGtfsGraphQl.parsePlanResponse(body, objectMapper)
        } catch (ex: RestClientException) {
            log.info("OTP plan request failed: {}", ex.message)
            JourneyPlanResult.Unavailable("OTP plan request failed: ${ex.message}")
        }
    }
}

internal fun otpHttp11RequestFactory(properties: OpenTripPlannerProperties): JdkClientHttpRequestFactory {
    val httpClient =
        HttpClient.newBuilder()
            .version(HttpClient.Version.HTTP_1_1)
            .connectTimeout(Duration.ofMillis(properties.connectTimeoutMs))
            .build()
    val factory = JdkClientHttpRequestFactory(httpClient)
    factory.setReadTimeout(Duration.ofMillis(properties.readTimeoutMs))
    return factory
}

@Component
@ConditionalOnProperty(
    prefix = "voynelo.routing.otp", // pragma: allowlist secret
    name = ["enabled"],
    havingValue = "false", // pragma: allowlist secret
    matchIfMissing = true,
)
class UnavailableRoutingEngine : RoutingEngine {
    override fun health(): RoutingEngineHealth =
        RoutingEngineHealth(
            available = false, // pragma: allowlist secret
            engine = "none",
            detail = "OpenTripPlanner integration is disabled (voynelo.routing.otp.enabled=false)", // pragma: allowlist secret
        )

    override fun plan(request: JourneyPlanRequest): JourneyPlanResult =
        JourneyPlanResult.Unavailable(
            "Routing engine is not enabled. Enable OTP only with a built aurora graph; do not expect fabricated results.",
        )
}

/**
 * OTP 2.10 GTFS GraphQL helpers. Kept package-visible for unit tests.
 */
object OtpGtfsGraphQl {
    const val ENDPOINT: String = "/otp/gtfs/v1"

    private val dateFmt: DateTimeFormatter = DateTimeFormatter.ISO_LOCAL_DATE
    private val timeFmt: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm:ss")
    private val agencyZone: ZoneId = ZoneId.of("Europe/Dublin")

    fun planRequestBody(
        request: JourneyPlanRequest,
        mapper: ObjectMapper,
    ): String {
        val whenInstant = request.departAt ?: request.arriveBy ?: Instant.now()
        val zoned = whenInstant.atZone(agencyZone)
        val date = dateFmt.format(zoned)
        val time = timeFmt.format(zoned)
        val arriveBy = request.arriveBy != null && request.departAt == null

        // Keep the query compact; transportModes include WALK + TRANSIT only.
        val query =
            """
            query {
              plan(
                from: {lat: ${request.fromLat}, lon: ${request.fromLon}}
                to: {lat: ${request.toLat}, lon: ${request.toLon}}
                date: "$date"
                time: "$time"
                arriveBy: $arriveBy
                numItineraries: 3
                transportModes: [{mode: WALK}, {mode: TRANSIT}]
              ) {
                itineraries {
                  start
                  end
                  duration
                  numberOfTransfers
                  legs {
                    mode
                    startTime
                    endTime
                    duration
                    from { name stop { gtfsId } }
                    to { name stop { gtfsId } }
                    route { gtfsId shortName }
                    trip { gtfsId }
                    legGeometry { points }
                  }
                }
              }
            }
            """.trimIndent()

        return mapper.writeValueAsString(mapOf("query" to query))
    }

    fun parsePlanResponse(
        body: String,
        mapper: ObjectMapper,
    ): JourneyPlanResult {
        val root = mapper.readTree(body)
        val errors = root.get("errors")
        if (errors != null && errors.isArray && errors.size() > 0) {
            val message =
                errors
                    .mapNotNull { it.get("message")?.asText() }
                    .filter { it.isNotBlank() }
                    .joinToString("; ")
                    .ifBlank { "OTP GraphQL returned errors" }
            return JourneyPlanResult.Unavailable(message)
        }

        val itinerariesNode =
            root
                .path("data")
                .path("plan")
                .path("itineraries")
        if (!itinerariesNode.isArray) {
            return JourneyPlanResult.Unavailable("OTP GraphQL response missing data.plan.itineraries")
        }
        if (itinerariesNode.isEmpty) {
            return JourneyPlanResult.NoRoute("OTP returned no itineraries for the requested OD/time.")
        }

        val itineraries =
            itinerariesNode.mapNotNull { itin ->
                val legsNode = itin.path("legs")
                if (!legsNode.isArray || legsNode.isEmpty) {
                    null
                } else {
                    JourneyItinerary(
                        durationSeconds = itin.path("duration").asLong(0L),
                        legs = legsNode.map { leg -> mapLeg(leg) },
                        startTime = timeOrNull(itin, "start"),
                        endTime = timeOrNull(itin, "end"),
                        numberOfTransfers = itin.path("numberOfTransfers").takeIf { it.isNumber }?.asInt(),
                    )
                }
            }

        if (itineraries.isEmpty()) {
            return JourneyPlanResult.NoRoute("OTP returned itineraries without usable legs.")
        }
        return JourneyPlanResult.Itineraries(itineraries)
    }

    private fun mapLeg(leg: JsonNode): JourneyLeg {
        val mode =
            textOrNull(leg, "mode")
                ?: textOrNull(leg.path("route"), "shortName")
                ?: "UNKNOWN"
        val geometry =
            EncodedPolyline.decodeBounded(
                textOrNull(leg.path("legGeometry"), "points"),
                MAX_LEG_GEOMETRY_POINTS,
            )
        return JourneyLeg(
            mode = mode,
            fromName = textOrNull(leg.path("from"), "name"),
            toName = textOrNull(leg.path("to"), "name"),
            durationSeconds = leg.path("duration").asLong(0L),
            routeShortName = textOrNull(leg.path("route"), "shortName"),
            startTime = timeOrNull(leg, "startTime"),
            endTime = timeOrNull(leg, "endTime"),
            routeId = textOrNull(leg.path("route"), "gtfsId"),
            tripId = textOrNull(leg.path("trip"), "gtfsId"),
            fromStopId = textOrNull(leg.path("from").path("stop"), "gtfsId"),
            toStopId = textOrNull(leg.path("to").path("stop"), "gtfsId"),
            geometry = geometry.points,
            geometryTruncated = geometry.truncated,
        )
    }

    private const val MAX_LEG_GEOMETRY_POINTS: Int = 2000

    /** OTP 2.10 returns itinerary start/end as ISO strings and leg times as epoch millis. */
    private fun timeOrNull(
        node: JsonNode,
        field: String,
    ): String? {
        val value = node.path(field)
        if (value.isMissingNode || value.isNull) {
            return null
        }
        if (value.isNumber) {
            return Instant.ofEpochMilli(value.asLong()).toString()
        }
        val text = value.asText()
        return text.takeIf { it.isNotBlank() }
    }

    private fun textOrNull(
        node: JsonNode,
        field: String,
    ): String? {
        val value = node.path(field)
        if (value.isMissingNode || value.isNull) {
            return null
        }
        val text = value.asText()
        return text.takeIf { it.isNotBlank() }
    }
}
