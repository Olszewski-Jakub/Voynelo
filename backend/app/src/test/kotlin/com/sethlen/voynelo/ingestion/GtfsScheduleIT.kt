package com.sethlen.voynelo.ingestion // pragma: allowlist secret

import com.sethlen.voynelo.TestSupport // pragma: allowlist secret
import com.sethlen.voynelo.TestSupport.registerDatasource // pragma: allowlist secret
import com.sethlen.voynelo.TestSupport.registerRegionConfig // pragma: allowlist secret
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.hamcrest.Matchers.greaterThan
import org.hamcrest.Matchers.hasItem
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.http.MediaType
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.test.context.ActiveProfiles
import org.springframework.test.context.DynamicPropertyRegistry
import org.springframework.test.context.DynamicPropertySource
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.get
import org.springframework.transaction.support.TransactionTemplate
import org.testcontainers.junit.jupiter.Container
import org.testcontainers.junit.jupiter.Testcontainers
import java.time.LocalDate

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Testcontainers(disabledWithoutDocker = true)
class GtfsScheduleIT {
    @Autowired
    lateinit var mockMvc: MockMvc

    @Autowired
    lateinit var importer: GtfsSnapshotImporter

    @Autowired
    lateinit var scheduleQueryService: ScheduleQueryService

    @Autowired
    lateinit var jdbcTemplate: JdbcTemplate

    @Autowired
    lateinit var transactionTemplate: TransactionTemplate

    private val fixtureZip = // pragma: allowlist secret
        TestSupport.repoRoot.resolve("fixtures/synthetic/aurora/dist/aurora-gtfs.zip").toAbsolutePath() // pragma: allowlist secret

    @BeforeEach
    fun importFixture() { // pragma: allowlist secret
        importer.importSnapshot(
            GtfsImportRequest(
                providerId = "xx-aurora.transit",
                feedId = "schedules",
                sourceUriOrPath = fixtureZip.toString(), // pragma: allowlist secret
                versionLabel = "it-aurora-pack",
            ),
        )
    }

    @Test
    fun `nearby returns distance sorted stops from aurora pack`() {
        mockMvc
            .get("/v1/stops/nearby") {
                param("lat", "53.34440")
                param("lon", "-6.25970")
                param("radiusM", "2000")
                accept = MediaType.APPLICATION_JSON
            }.andExpect {
                status { isOk() }
                jsonPath("$.stops.length()") { value(greaterThan(1)) }
                jsonPath("$.stops[0].name") { value("Aurora College Green") }
                jsonPath("$.stops[0].distanceM") { value(0.0) }
                jsonPath("$.stops[0].timeZone") { value("Europe/Dublin") }
                jsonPath("$.stops[0].platformCode") { value("CG1") }
                jsonPath("$.stops[0].stopCode") { value("SYN-CG") }
                jsonPath("$.stops[0].translatedStopName") { value("Coláiste Aurora (SYNTHETIC)") }
                jsonPath("$.stops[0].snapshotId") { value(org.hamcrest.Matchers.not(org.hamcrest.Matchers.blankOrNullString())) }
            }

        val nearbyBody =
            mockMvc
                .get("/v1/stops/nearby") {
                    param("lat", "53.34440")
                    param("lon", "-6.25970")
                    param("radiusM", "2000")
                    accept = MediaType.APPLICATION_JSON
                }.andReturn()
                .response
                .contentAsString
        val nearbyJson = com.fasterxml.jackson.databind.ObjectMapper().readTree(nearbyBody)
        val next = nearbyJson["stops"][0]["nextDeparture"]
        if (next != null && !next.isNull) {
            assertThat(next["departureTime"].asText()).isNotBlank()
            assertThat(next.path("arrivalTime").asText(null)).isEqualTo(next["departureTime"].asText())
            assertThat(next["freshness"].asText()).isIn("SCHEDULED", "LIVE_OPERATOR", "PREDICTED", "STALE", "CANCELLED", "UNKNOWN")
            assertThat(next["minutesUntil"].asInt()).isGreaterThanOrEqualTo(0)
            assertThat(next["routeId"].asText()).contains("aurora:")
            if ("gtfs-schedule".equals(next.path("provenance").asText(null))) {
                assertThat(next.path("sourceTimestamp").isMissingNode() || next.path("sourceTimestamp").isNull()).isTrue()
                assertThat(next.path("receivedAt").isMissingNode() || next.path("receivedAt").isNull()).isTrue()
            }
            assertThat(next.path("platformCode").asText(null)).isEqualTo("CG1")
            if ("B1".equals(next.path("routeShortName").asText(null))) {
                assertThat(next.path("color").asText(null)).isEqualTo("1F6FEB")
                assertThat(next.path("textColor").asText(null)).isEqualTo("FFFFFF")
                assertThat(next.path("agencyName").asText(null)).isEqualTo("Aurora Transit (SYNTHETIC DEMO)")
                assertThat(next.path("agencyUrl").asText(null)).isEqualTo("https://example.invalid/aurora")
                assertThat(next.path("agencyLang").asText(null)).isEqualTo("en")
                assertThat(next.path("serviceStartDate").asText(null)).isEqualTo("2026-01-01")
                assertThat(next.path("serviceEndDate").asText(null)).isEqualTo("2026-12-31")
                assertThat(next.path("serviceDays").isArray).isTrue()
                assertThat(next.path("serviceDays").size()).isGreaterThan(0)
                if (next.path("tripId").asText("").endsWith("aurora:bus1:owl:out")) {
                    assertThat(next.path("serviceDays").map { it.asText() })
                        .containsExactly("monday", "tuesday", "wednesday", "thursday", "friday", "saturday")
                    assertThat(next.path("addedServiceDates").isNull).isTrue()
                    assertThat(next.path("removedServiceDates").isNull).isTrue()
                }
            }
        }
    }

    @Test
    fun `search and route return fixture data`() { // pragma: allowlist secret
        mockMvc
            .get("/v1/search") {
                param("q", "Harbour")
                accept = MediaType.APPLICATION_JSON
            }.andExpect {
                status { isOk() }
                jsonPath("$.stops[0].name") { value("Aurora Harbour Terminal") }
                jsonPath("$.stops[0].platformCode") { value(org.hamcrest.Matchers.nullValue()) }
                jsonPath("$.stops[0].stopCode") { value("SYN-HARBOUR") }
                jsonPath("$.stops[0].timeZone") { value("Europe/Dublin") }
                jsonPath("$.stops[0].snapshotId") { value(org.hamcrest.Matchers.not(org.hamcrest.Matchers.blankOrNullString())) }
                jsonPath("$.routes[0].shortName") { value("T1") }
                jsonPath("$.routes[0].snapshotId") { value(org.hamcrest.Matchers.not(org.hamcrest.Matchers.blankOrNullString())) }
                jsonPath("$.routes[0].timeZone") { value("Europe/Dublin") }
                jsonPath("$.stopsTruncated") { value(false) } // pragma: allowlist secret
                jsonPath("$.routesTruncated") { value(false) } // pragma: allowlist secret
            }


        mockMvc
            .get("/v1/search") {
                param("q", "SYN-CG")
                accept = MediaType.APPLICATION_JSON
            }.andExpect {
                status { isOk() }
                jsonPath("$.stops.length()") { value(1) }
                jsonPath("$.stops[0].name") { value("Aurora College Green") }
                jsonPath("$.stops[0].stopCode") { value("SYN-CG") }
                jsonPath("$.stops[0].translatedStopName") { value("Coláiste Aurora (SYNTHETIC)") }
            }

        mockMvc
            .get("/v1/search") {
                param("q", "Coláiste")
                accept = MediaType.APPLICATION_JSON
            }.andExpect {
                status { isOk() }
                jsonPath("$.stops.length()") { value(1) }
                jsonPath("$.stops[0].name") { value("Aurora College Green") }
                jsonPath("$.stops[0].translatedStopName") { value("Coláiste Aurora (SYNTHETIC)") }
            }

        mockMvc
            .get("/v1/search") {
                param("q", "a")
                param("limit", "1")
                accept = MediaType.APPLICATION_JSON
            }.andExpect {
                status { isOk() }
                jsonPath("$.stops.length()") { value(1) }
                jsonPath("$.routes.length()") { value(1) }
                jsonPath("$.stopsTruncated") { value(true) }
                jsonPath("$.routesTruncated") { value(true) }
                jsonPath("$.stops[0].name") { value("Aurora College Green") }
                jsonPath("$.stops[0].platformCode") { value("CG1") }
                jsonPath("$.stops[0].stopCode") { value("SYN-CG") }
                jsonPath("$.stops[0].externalId") { value("aurora:college-green") }
                jsonPath("$.routes[0].shortName") { value("B1") }
                jsonPath("$.routes[0].externalId") { value("aurora:bus1") }
                jsonPath("$.routes[0].agencyName") { value("Aurora Transit (SYNTHETIC DEMO)") }
                jsonPath("$.routes[0].agencyUrl") { value("https://example.invalid/aurora") }
                jsonPath("$.routes[0].agencyLang") { value("en") }
                jsonPath("$.routes[0].color") { value("1F6FEB") }
                jsonPath("$.routes[0].textColor") { value("FFFFFF") }
            }

        mockMvc
            .get("/v1/search") {
                param("q", "a")
                param("limit", "1")
                param("stopOffset", "1")
                param("routeOffset", "1")
                accept = MediaType.APPLICATION_JSON
            }.andExpect {
                status { isOk() }
                jsonPath("$.stops.length()") { value(1) }
                jsonPath("$.routes.length()") { value(1) }
                jsonPath("$.stops[0].name") { value("Aurora Harbour Terminal") }
                jsonPath("$.routes[0].shortName") { value("T1") }
                jsonPath("$.routes[0].agencyUrl") { value("https://example.invalid/aurora") }
                jsonPath("$.routes[0].agencyLang") { value("en") }
                jsonPath("$.stopsTruncated") { value(true) }
                jsonPath("$.routesTruncated") { value(false) } // pragma: allowlist secret
            }

        mockMvc
            .get("/v1/search") {
                param("q", "a")
                param("limit", "1")
                param("stopOffset", "10001")
                accept = MediaType.APPLICATION_JSON
            }.andExpect {
                status { isBadRequest() }
            }

        mockMvc
            .get("/v1/routes/xx-aurora.transit/schedules/aurora:bus1") {
                accept = MediaType.APPLICATION_JSON
            }.andExpect {
                status { isOk() }
                jsonPath("$.shortName") { value("B1") }
                jsonPath("$.longName") { value("College Green City Loop (SYNTHETIC)") }
                jsonPath("$.agencyId") { value("aurora") }
                jsonPath("$.agencyName") { value("Aurora Transit (SYNTHETIC DEMO)") }
                jsonPath("$.agencyUrl") { value("https://example.invalid/aurora") }
                jsonPath("$.agencyLang") { value("en") }
                jsonPath("$.id") { value("xx-aurora.transit/schedules/aurora:bus1") }
                jsonPath("$.routeType") { value(3) }
                jsonPath("$.mode") { value("BUS") }
                jsonPath("$.timeZone") { value("Europe/Dublin") }
                jsonPath("$.color") { value("1F6FEB") }
                jsonPath("$.textColor") { value("FFFFFF") }
                jsonPath("$.directions.length()") { value(greaterThan(0)) }
                jsonPath("$.directions[0].stops.length()") { value(greaterThan(0)) }
                jsonPath("$.directions[0].shape.length()") { value(greaterThan(1)) }
                jsonPath("$.directions[0].shape[0].shapeDistTraveled") { value(0.0) }
                jsonPath("$.directionsTruncated") { value(false) } // pragma: allowlist secret
            }

        mockMvc
            .get("/v1/routes/xx-aurora.transit/schedules/aurora:bus1") {
                accept = MediaType.APPLICATION_JSON
                param("serviceDate", "2026-12-19")
            }.andExpect {
                status { isOk() }
                jsonPath("$.directions[0].stops[0].name") { value("Aurora College Green") }
                jsonPath("$.directions[0].stops[0].platformCode") { value("CG1") }
                jsonPath("$.directions[0].stops[0].stopCode") { value("SYN-CG") }
                jsonPath("$.directions[0].stops[0].translatedStopName") { value("Coláiste Aurora (SYNTHETIC)") }
                jsonPath("$.directions[0].stops[0].pickupType") { value(0) }
                jsonPath("$.directions[0].stops[0].dropOffType") { value(1) }
                jsonPath("$.directions[0].stops[0].stopHeadsign") { value(org.hamcrest.Matchers.nullValue()) }
                jsonPath("$.directions[0].stops[1].stopHeadsign") { value("Harbour via Trinity (SYNTHETIC STOP)") }
                jsonPath("$.directions[0].tripId") { value("aurora:bus1:sa:out") }
                jsonPath("$.directions[0].tripShortName") { value("SYN-SA-OUT") }
                jsonPath("$.directions[0].blockId") { value("SYN-BLOCK-B1") }
                jsonPath("$.directions[0].wheelchairAccessible") { value(1) }
                jsonPath("$.directions[0].bikesAllowed") { value(1) }
                jsonPath("$.directions[0].serviceDays[0]") { value("saturday") }
                jsonPath("$.directions[0].serviceDays.length()") { value(1) }
                jsonPath("$.directions[0].serviceStartDate") { value("2026-01-01") }
                jsonPath("$.directions[0].serviceEndDate") { value("2026-12-31") }
                jsonPath("$.directions[0].removedServiceDates[0]") { value("2026-03-28") }
                jsonPath("$.directions[0].addedServiceDates") { value(org.hamcrest.Matchers.nullValue()) }
                jsonPath("$.directions[0].stops[0].timepoint") { value(0) }
                jsonPath("$.directions[0].stops[1].timepoint") { value(1) }
                jsonPath("$.directions[0].stops[0].departureTime") { value("09:00:00") }
                jsonPath("$.directions[0].stops[0].plannedDepartureAt") { value("2026-12-19T09:00:00Z") }
                jsonPath("$.directions[0].stops[0].timeZone") { value("Europe/Dublin") }
                jsonPath("$.directions[0].freshness") { value("SCHEDULED") }
                jsonPath("$.directions[0].stops[0].freshness") { value("SCHEDULED") }
                jsonPath("$.directions[0].stops[0].provenance") { value("gtfs-schedule") }
                jsonPath("$.directions[0].stops[0].estimatedDepartureAt") { doesNotExist() }
                jsonPath("$.directions[0].stops[0].sourceTimestamp") { doesNotExist() }
                jsonPath("$.directions[0].stops[1].platformCode") { value(org.hamcrest.Matchers.nullValue()) }
            }

        val detail = scheduleQueryService.routeById("xx-aurora.transit/schedules/aurora:bus1")
        val stopNames = detail.directions.flatMap { direction -> direction.stops.map { it.name } }
        assertThat(stopNames).contains("Aurora College Green", "Aurora Trinity Gate", "Aurora Harbour Terminal")
        assertThat(detail.directions.any { it.shape.size >= 2 }).isTrue()
        assertThat(detail.directions.all { direction -> direction.shape.all { it.lat.isFinite() && it.lon.isFinite() } }).isTrue()
        assertThat(detail.directions.map { it.canonicalTripId })
            .allMatch { it.startsWith("xx-aurora.transit/schedules/") }

        assertThat(detail.directions.size).isGreaterThan(1)
        val firstDirectionTrip = detail.directions.first().tripId
        val secondDirectionTrip = detail.directions[1].tripId
        val firstShapeSequence = detail.directions.first().shape[1].sequence
        val firstShapeDist = detail.directions.first().shape[1].shapeDistTraveled
        val firstStopSequence = detail.directions.first().stops[1].stopSequence
        assertThat(detail.directions.first().stops.size).isGreaterThan(1)
        mockMvc
            .get("/v1/routes/xx-aurora.transit/schedules/aurora:bus1") {
                accept = MediaType.APPLICATION_JSON
                param("stopOffset", "1")
            }.andExpect {
                status { isOk() }
                jsonPath("$.directions[0].tripId") { value(firstDirectionTrip) }
                jsonPath("$.directions[0].stops[0].stopSequence") { value(firstStopSequence) }
                jsonPath("$.directions[0].stopsTruncated") { value(false) } // pragma: allowlist secret
            }
        mockMvc
            .get("/v1/routes/xx-aurora.transit/schedules/aurora:bus1") {
                accept = MediaType.APPLICATION_JSON
                param("stopOffset", "10001")
            }.andExpect {
                status { isBadRequest() }
            }
        mockMvc
            .get("/v1/routes/xx-aurora.transit/schedules/aurora:bus1") {
                accept = MediaType.APPLICATION_JSON
                param("directionOffset", "1")
            }.andExpect {
                status { isOk() }
                jsonPath("$.directions[0].tripId") { value(secondDirectionTrip) }
                jsonPath("$.directionsTruncated") { value(false) } // pragma: allowlist secret
            }
        mockMvc
            .get("/v1/routes/xx-aurora.transit/schedules/aurora:bus1") {
                accept = MediaType.APPLICATION_JSON
                param("shapeOffset", "1")
            }.andExpect {
                status { isOk() }
                jsonPath("$.directions[0].tripId") { value(firstDirectionTrip) }
                jsonPath("$.directions[0].shape[0].sequence") { value(firstShapeSequence) }
                jsonPath("$.directions[0].shape[0].shapeDistTraveled") { value(firstShapeDist) }
            }
        mockMvc
            .get("/v1/routes/xx-aurora.transit/schedules/aurora:bus1") {
                accept = MediaType.APPLICATION_JSON
                param("directionOffset", "10001")
            }.andExpect {
                status { isBadRequest() }
            }
        mockMvc
            .get("/v1/trips/xx-aurora.transit/schedules/aurora:bus1:owl:out") {
                accept = MediaType.APPLICATION_JSON
                param("serviceDate", "2026-12-19")
                param("shapeOffset", "1")
            }.andExpect {
                status { isOk() }
                jsonPath("$.shape[0].sequence") { value(2) }
                jsonPath("$.shape[0].shapeDistTraveled") { value(285.0) }
                jsonPath("$.shapeTruncated") { value(false) } // pragma: allowlist secret
            }
        mockMvc
            .get("/v1/trips/xx-aurora.transit/schedules/aurora:bus1:owl:out") {
                accept = MediaType.APPLICATION_JSON
                param("shapeOffset", "10001")
            }.andExpect {
                status { isBadRequest() }
            }

        mockMvc
            .get("/v1/routes/xx-aurora.transit/schedules/aurora:bus1") {
                accept = MediaType.APPLICATION_JSON
                param("serviceDate", "2026-12-18")
            }.andExpect {
                status { isOk() }
                jsonPath("$.serviceDate") { value("2026-12-18") }
                jsonPath("$.directions[?(@.headsign=='Harbour via Trinity')].tripId") {
                    value(hasItem("aurora:bus1:wd:out"))
                }
                jsonPath("$.directions[?(@.headsign=='Harbour via Trinity')].operatesOnServiceDate") {
                    value(hasItem(true))
                }
            }

        mockMvc
            .get("/v1/routes/xx-aurora.transit/schedules/aurora:tram1") {
                accept = MediaType.APPLICATION_JSON
                param("serviceDate", "2026-12-18")
            }.andExpect {
                status { isOk() }
                jsonPath("$.directions[0].wheelchairAccessible") { value(1) }
                jsonPath("$.directions[0].bikesAllowed") { value(2) }
            }

        mockMvc
            .get("/v1/routes/xx-aurora.transit/schedules/aurora:bus1") {
                accept = MediaType.APPLICATION_JSON
                param("serviceDate", "2026-12-19")
            }.andExpect {
                status { isOk() }
                jsonPath("$.directions[?(@.headsign=='Harbour via Trinity')].tripId") {
                    value(hasItem("aurora:bus1:sa:out"))
                }
                jsonPath("$.directions[?(@.headsign=='College Green via Museum')].operatesOnServiceDate") {
                    value(hasItem(false)) // pragma: allowlist secret
                }
            }
    }

    @Test
    fun `stop detail returns published fields and serving routes`() {
        mockMvc
            .get("/v1/stops/xx-aurora.transit/schedules/aurora:college-green") {
                accept = MediaType.APPLICATION_JSON
            }.andExpect {
                status { isOk() }
                jsonPath("$.name") { value("Aurora College Green") }
                jsonPath("$.timeZone") { value("Europe/Dublin") }
                jsonPath("$.lat") { value(53.34440) }
                jsonPath("$.lon") { value(-6.25970) }
                jsonPath("$.platformCode") { value("CG1") }
                jsonPath("$.stopCode") { value("SYN-CG") }
                jsonPath("$.translatedStopName") { value("Coláiste Aurora (SYNTHETIC)") }
                jsonPath("$.externalId") { value("aurora:college-green") }
                jsonPath("$.snapshotId") { value(org.hamcrest.Matchers.not(org.hamcrest.Matchers.blankOrNullString())) }
                jsonPath("$.routes.length()") { value(greaterThan(0)) }
                jsonPath("$.routes[0].id") { value(org.hamcrest.Matchers.containsString("aurora:")) }
                jsonPath("$.routes[0].externalId") { value("aurora:bus1") }
                jsonPath("$.routes[0].providerId") { value("xx-aurora.transit") }
                jsonPath("$.routes[0].feedId") { value("schedules") }
                jsonPath("$.routes[0].shortName") { value("B1") }
                jsonPath("$.routes[0].agencyName") { value("Aurora Transit (SYNTHETIC DEMO)") }
                jsonPath("$.routes[0].agencyUrl") { value("https://example.invalid/aurora") }
                jsonPath("$.routes[0].agencyLang") { value("en") }
                jsonPath("$.routes[0].mode") { value("BUS") }
                jsonPath("$.routes[0].timeZone") { value("Europe/Dublin") }
                jsonPath("$.routes[0].color") { value("1F6FEB") }
                jsonPath("$.routes[0].textColor") { value("FFFFFF") }
                jsonPath("$.routesTruncated") { value(false) } // pragma: allowlist secret
            }

        mockMvc
            .get("/v1/stops/xx-aurora.transit/schedules/aurora:college-green") {
                accept = MediaType.APPLICATION_JSON
                param("routeOffset", "1")
            }.andExpect {
                status { isOk() }
                jsonPath("$.routes.length()") { value(1) }
                jsonPath("$.routes[0].shortName") { value("T1") }
                jsonPath("$.routes[0].agencyUrl") { value("https://example.invalid/aurora") }
                jsonPath("$.routes[0].agencyLang") { value("en") }
                jsonPath("$.routesTruncated") { value(false) } // pragma: allowlist secret
            }

        mockMvc
            .get("/v1/stops/xx-aurora.transit/schedules/aurora:college-green") {
                accept = MediaType.APPLICATION_JSON
                param("routeOffset", "10001")
            }.andExpect {
                status { isBadRequest() }
            }

        mockMvc
            .get("/v1/stops/xx-aurora.transit/schedules/aurora:harbour") {
                accept = MediaType.APPLICATION_JSON
            }.andExpect {
                status { isOk() }
                jsonPath("$.name") { value("Aurora Harbour Terminal") }
                jsonPath("$.platformCode") { value(org.hamcrest.Matchers.nullValue()) }
            }

        mockMvc
            .get("/v1/stops/xx-aurora.transit/schedules/aurora:missing-stop") {
                accept = MediaType.APPLICATION_JSON
            }.andExpect {
                status { isNotFound() }
            }
    }

    @Test
    fun `trip detail returns published stop times including overnight hours`() {
        mockMvc
            .get("/v1/trips/xx-aurora.transit/schedules/aurora:bus1:owl:out") {
                accept = MediaType.APPLICATION_JSON
                param("serviceDate", "2026-12-19")
            }.andExpect {
                status { isOk() }
                jsonPath("$.id") { value("xx-aurora.transit/schedules/aurora:bus1:owl:out") }
                jsonPath("$.routeId") { value("xx-aurora.transit/schedules/aurora:bus1") }
                jsonPath("$.routeExternalId") { value("aurora:bus1") }
                jsonPath("$.routeShortName") { value("B1") }
                jsonPath("$.agencyId") { value("aurora") }
                jsonPath("$.agencyName") { value("Aurora Transit (SYNTHETIC DEMO)") }
                jsonPath("$.agencyUrl") { value("https://example.invalid/aurora") }
                jsonPath("$.agencyLang") { value("en") }
                jsonPath("$.tripShortName") { value("SYN-OWL") }
                jsonPath("$.blockId") { value("SYN-BLOCK-B1") }
                jsonPath("$.wheelchairAccessible") { value(1) }
                jsonPath("$.bikesAllowed") { value(1) }
                jsonPath("$.serviceDays[0]") { value("monday") }
                jsonPath("$.serviceDays.length()") { value(6) }
                jsonPath("$.serviceStartDate") { value("2026-01-01") }
                jsonPath("$.serviceEndDate") { value("2026-12-31") }
                jsonPath("$.addedServiceDates") { value(org.hamcrest.Matchers.nullValue()) }
                jsonPath("$.removedServiceDates") { value(org.hamcrest.Matchers.nullValue()) }
                jsonPath("$.mode") { value("BUS") }
                jsonPath("$.serviceDate") { value("2026-12-19") }
                jsonPath("$.freshness") { value("SCHEDULED") }
                jsonPath("$.stopTimes.length()") { value(4) }
                jsonPath("$.stopTimes[0].plannedDepartureAt") { value("2026-12-19T23:45:00Z") }
                jsonPath("$.stopTimes[0].platformCode") { value("CG1") }
                jsonPath("$.stopTimes[0].stopCode") { value("SYN-CG") }
                jsonPath("$.stopTimes[0].translatedStopName") { value("Coláiste Aurora (SYNTHETIC)") }
                jsonPath("$.stopTimes[0].pickupType") { value(0) }
                jsonPath("$.stopTimes[0].dropOffType") { value(0) }
                jsonPath("$.stopTimes[0].stopHeadsign") { value(org.hamcrest.Matchers.nullValue()) }
                jsonPath("$.stopTimes[0].timepoint") { value(1) }
                jsonPath("$.stopTimes[0].timeZone") { value("Europe/Dublin") }
                jsonPath("$.stopTimes[0].sourceTimestamp") { doesNotExist() }
                jsonPath("$.stopTimes[3].departureTime") { value("25:15:00") }
                jsonPath("$.stopTimes[3].pickupType") { value(1) }
                jsonPath("$.stopTimes[3].timepoint") { value(0) }
                jsonPath("$.stopTimes[3].dropOffType") { value(0) }
                jsonPath("$.stopTimes[3].plannedDepartureAt") { value("2026-12-20T01:15:00Z") }
                jsonPath("$.shapeId") { value("aurora:shape:bus1:owl") }
                jsonPath("$.shape.length()") { value(greaterThan(1)) }
                jsonPath("$.shape[2].lat") { value(53.34560) }
                jsonPath("$.shape[2].lon") { value(-6.26400) }
                jsonPath("$.shape[0].shapeDistTraveled") { value(0.0) }
                jsonPath("$.shape[2].shapeDistTraveled") { value(420.0) }
                jsonPath("$.operatesOnServiceDate") { value(true) }
            }

        mockMvc
            .get("/v1/trips/xx-aurora.transit/schedules/aurora:bus1:owl:out") {
                accept = MediaType.APPLICATION_JSON
                param("serviceDate", "2026-12-19")
                param("stopOffset", "1")
            }.andExpect {
                status { isOk() }
                jsonPath("$.stopTimes.length()") { value(3) }
                jsonPath("$.stopTimes[0].name") { value("Aurora Temple Quay") }
                jsonPath("$.stopTimes[0].departureTime") { value("23:52:00") }
                jsonPath("$.stopTimesTruncated") { value(false) } // pragma: allowlist secret
            }

        mockMvc
            .get("/v1/trips/xx-aurora.transit/schedules/aurora:bus1:owl:out") {
                accept = MediaType.APPLICATION_JSON
                param("serviceDate", "2026-12-19")
                param("stopOffset", "10001")
            }.andExpect {
                status { isBadRequest() }
            }

        mockMvc
            .get("/v1/trips/xx-aurora.transit/schedules/aurora:bus1:wd:out") {
                accept = MediaType.APPLICATION_JSON
                param("serviceDate", "2026-12-19")
            }.andExpect {
                status { isOk() }
                jsonPath("$.operatesOnServiceDate") { value(false) } // pragma: allowlist secret
                jsonPath("$.freshness") { value("SCHEDULED") }
            }

        mockMvc
            .get("/v1/trips/xx-aurora.transit/schedules/aurora:bus1:wd:out") {
                accept = MediaType.APPLICATION_JSON
                param("serviceDate", "2026-12-25")
            }.andExpect {
                status { isOk() }
                jsonPath("$.operatesOnServiceDate") { value(false) } // pragma: allowlist secret
                jsonPath("$.serviceException") { value(2) }
                jsonPath("$.removedServiceDates[0]") { value("2026-12-25") }
                jsonPath("$.addedServiceDates") { value(org.hamcrest.Matchers.nullValue()) }
            }

        mockMvc
            .get("/v1/trips/xx-aurora.transit/schedules/aurora:bus1:dst:out") {
                accept = MediaType.APPLICATION_JSON
                param("serviceDate", "2026-03-28")
            }.andExpect {
                status { isOk() }
                jsonPath("$.operatesOnServiceDate") { value(true) }
                jsonPath("$.serviceException") { value(1) }
                jsonPath("$.serviceDays") { value(org.hamcrest.Matchers.nullValue()) }
                jsonPath("$.serviceStartDate") { value(org.hamcrest.Matchers.nullValue()) }
                jsonPath("$.serviceEndDate") { value(org.hamcrest.Matchers.nullValue()) }
                jsonPath("$.addedServiceDates[0]") { value("2026-03-28") }
                jsonPath("$.removedServiceDates") { value(org.hamcrest.Matchers.nullValue()) }
            }

        mockMvc
            .get("/v1/trips/xx-aurora.transit/schedules/aurora:bus1:sa:out") {
                accept = MediaType.APPLICATION_JSON
                param("serviceDate", "2026-12-19")
            }.andExpect {
                status { isOk() }
                jsonPath("$.serviceException") { value(org.hamcrest.Matchers.nullValue()) }
                jsonPath("$.removedServiceDates[0]") { value("2026-03-28") }
            }

        mockMvc
            .get("/v1/trips/xx-aurora.transit/schedules/missing-trip") {
                accept = MediaType.APPLICATION_JSON
            }.andExpect {
                status { isNotFound() }
            }
    }

    @Test
    fun `departures include overnight times and DST calendar bridge`() {
        val weekday =
            scheduleQueryService.stopDepartures(
                stopId = "xx-aurora.transit/schedules/aurora:college-green",
                serviceDate = LocalDate.of(2026, 3, 16), // Monday
            )
        assertThat(weekday.timeZone).isEqualTo("Europe/Dublin")
        assertThat(weekday.departures.map { it.departureTime })
            .contains("08:00:00", "08:10:00", "23:45:00")
        assertThat(weekday.freshness).isEqualTo("SCHEDULED")
        assertThat(weekday.platformCode).isEqualTo("CG1")
        assertThat(weekday.stopCode).isEqualTo("SYN-CG")
        assertThat(weekday.departures).allMatch { it.platformCode == "CG1" }
        assertThat(weekday.departures).allMatch { it.stopCode == "SYN-CG" }
        assertThat(weekday.departures).allMatch { it.timeZone == "Europe/Dublin" }
        assertThat(weekday.departures).allMatch { it.sourceTimestamp == null }

        val trinitySaturday =
            scheduleQueryService.stopDepartures(
                stopId = "xx-aurora.transit/schedules/aurora:trinity",
                serviceDate = LocalDate.of(2026, 12, 19),
            )
        val trinitySaturdayB1 = trinitySaturday.departures.first { it.departureTime == "09:06:00" }
        assertThat(trinitySaturdayB1.headsign).isEqualTo("Harbour via Trinity")
        assertThat(trinitySaturdayB1.stopHeadsign).isEqualTo("Harbour via Trinity (SYNTHETIC STOP)")
        assertThat(trinitySaturdayB1.dropOffType).isEqualTo(0)

        val trinityOwl =
            scheduleQueryService.stopDepartures(
                stopId = "xx-aurora.transit/schedules/aurora:trinity",
                serviceDate = LocalDate.of(2026, 3, 16),
            )
        assertThat(trinityOwl.departures.map { it.departureTime }).contains("24:05:00")
        assertThat(
            trinityOwl.departures.first { it.departureTime == "24:05:00" }.departureTimeSeconds,
        ).isEqualTo(24 * 3600 + 5 * 60)
        val harbourOwl =
            scheduleQueryService.stopDepartures(
                stopId = "xx-aurora.transit/schedules/aurora:harbour",
                serviceDate = LocalDate.of(2026, 3, 16),
            )
        assertThat(harbourOwl.platformCode).isNull()
        assertThat(harbourOwl.stopCode).isEqualTo("SYN-HARBOUR")
        assertThat(harbourOwl.departures.map { it.departureTime }).doesNotContain("25:15:00")
        assertThat(harbourOwl.departures).allMatch { it.pickupType == null || it.pickupType != 1 }

        val dstBridge =
            scheduleQueryService.stopDepartures(
                stopId = "xx-aurora.transit/schedules/aurora:college-green",
                serviceDate = LocalDate.of(2026, 3, 28),
            )
        // saturday removed, dst-bridge added (calendar_dates-only service)
        assertThat(dstBridge.departures.map { it.tripId }.none { it.contains(":sa:") }).isTrue()
        assertThat(dstBridge.departures.any { it.tripId.endsWith("aurora:bus1:dst:out") }).isTrue()
        assertThat(dstBridge.departures.first { it.tripId.endsWith("aurora:bus1:dst:out") }.serviceException).isEqualTo(1)
        assertThat(dstBridge.departures.first { it.tripId.endsWith("aurora:bus1:dst:out") }.serviceDays).isNull()
        assertThat(dstBridge.departures.first { it.tripId.endsWith("aurora:bus1:dst:out") }.addedServiceDates)
            .containsExactly("2026-03-28")
        assertThat(dstBridge.departures.first { it.tripId.endsWith("aurora:bus1:dst:out") }.removedServiceDates).isNull()
        assertThat(dstBridge.departures.first { it.tripId.endsWith("aurora:bus1:owl:out") }.serviceException).isNull()
        assertThat(dstBridge.departures.first { it.tripId.endsWith("aurora:bus1:owl:out") }.addedServiceDates).isNull()
        assertThat(dstBridge.departures.first { it.tripId.endsWith("aurora:bus1:owl:out") }.removedServiceDates).isNull()
        assertThat(dstBridge.departures.first { it.tripId.endsWith("aurora:bus1:owl:out") }.serviceDays)
            .containsExactly("monday", "tuesday", "wednesday", "thursday", "friday", "saturday")

        val saturdayFirst =
            scheduleQueryService.stopDepartures(
                stopId = "xx-aurora.transit/schedules/aurora:college-green",
                serviceDate = LocalDate.of(2026, 12, 19),
                limit = 1,
            )
        val saturdaySecond =
            scheduleQueryService.stopDepartures(
                stopId = "xx-aurora.transit/schedules/aurora:college-green",
                serviceDate = LocalDate.of(2026, 12, 19),
                limit = 1,
                offset = 1,
            )
        assertThat(saturdayFirst.departures).hasSize(1)
        assertThat(saturdayFirst.departures.single().dropOffType).isEqualTo(1)
        assertThat(saturdayFirst.departures.single().directionId).isEqualTo(0)
        assertThat(saturdayFirst.departures.single().headsign).isEqualTo("Harbour via Trinity")
        assertThat(saturdayFirst.departures.single().stopHeadsign).isNull()
        assertThat(saturdaySecond.departures).hasSize(1)
        assertThat(saturdaySecond.departures.single().dropOffType).isEqualTo(0)
        assertThat(saturdaySecond.departures.single().departureTimeSeconds)
            .isGreaterThan(saturdayFirst.departures.single().departureTimeSeconds)
        assertThat(saturdaySecond.departures.single().departureTime).isEqualTo("23:45:00")

        mockMvc
            .get("/v1/stops/xx-aurora.transit/schedules/aurora:college-green/departures") {
                param("serviceDate", "2026-12-19")
                param("limit", "1")
                param("offset", "1")
                accept = MediaType.APPLICATION_JSON
            }.andExpect {
                status { isOk() }
                jsonPath("$.departures[0].departureTime") { value("23:45:00") }
                jsonPath("$.stopCode") { value("SYN-CG") }
                jsonPath("$.externalId") { value("aurora:college-green") }
                jsonPath("$.snapshotId") { value(org.hamcrest.Matchers.not(org.hamcrest.Matchers.blankOrNullString())) }
                jsonPath("$.providerId") { value("xx-aurora.transit") }
                jsonPath("$.feedId") { value("schedules") }
                jsonPath("$.translatedStopName") { value("Coláiste Aurora (SYNTHETIC)") }
                jsonPath("$.departures[0].stopId") { value("xx-aurora.transit/schedules/aurora:college-green") }
                jsonPath("$.departures[0].stopCode") { value("SYN-CG") }
                jsonPath("$.departures[0].agencyName") { value("Aurora Transit (SYNTHETIC DEMO)") }
                jsonPath("$.departures[0].agencyUrl") { value("https://example.invalid/aurora") }
                jsonPath("$.departures[0].agencyLang") { value("en") }
                jsonPath("$.departures[0].serviceDays[0]") { value("monday") }
                jsonPath("$.departures[0].serviceDays.length()") { value(6) }
                jsonPath("$.departures[0].serviceStartDate") { value("2026-01-01") }
                jsonPath("$.departures[0].serviceEndDate") { value("2026-12-31") }
                jsonPath("$.departures[0].addedServiceDates") { value(org.hamcrest.Matchers.nullValue()) }
                jsonPath("$.departures[0].removedServiceDates") { value(org.hamcrest.Matchers.nullValue()) }
                jsonPath("$.departures[0].tripShortName") { value("SYN-OWL") }
                jsonPath("$.departures[0].blockId") { value("SYN-BLOCK-B1") }
                jsonPath("$.departures[0].timepoint") { value(1) }
                jsonPath("$.departures[0].wheelchairAccessible") { value(1) }
                jsonPath("$.departures[0].bikesAllowed") { value(1) }
                jsonPath("$.departures[0].directionId") { value(0) }
                jsonPath("$.departures[0].dropOffType") { value(0) }
                jsonPath("$.departures[0].color") { value("1F6FEB") }
                jsonPath("$.departures[0].textColor") { value("FFFFFF") }
            }

        mockMvc
            .get("/v1/stops/xx-aurora.transit/schedules/aurora:college-green/departures") {
                param("offset", "1")
                accept = MediaType.APPLICATION_JSON
            }.andExpect {
                status { isBadRequest() }
            }

        mockMvc
            .get("/v1/stops/xx-aurora.transit/schedules/aurora:trinity/departures") {
                param("serviceDate", "2026-03-16")
                accept = MediaType.APPLICATION_JSON
            }.andExpect {
                status { isOk() }
                jsonPath("$.departures[?(@.departureTime=='24:05:00')].departureTimeSeconds") {
                    value(hasItem(24 * 3600 + 5 * 60))
                }
            }

        mockMvc
            .get("/v1/stops/xx-aurora.transit/schedules/aurora:harbour/departures") {
                param("serviceDate", "2026-03-16")
                accept = MediaType.APPLICATION_JSON
            }.andExpect {
                status { isOk() }
                jsonPath("$.stopCode") { value("SYN-HARBOUR") }
                jsonPath("$.departures[?(@.departureTime=='25:15:00')].departureTime") { doesNotExist() }
            }
    }

    @Test
    fun `failed import does not publish partial snapshot`() {
        val before =
            jdbcTemplate.queryForObject(
                "SELECT count(*) FROM gtfs_snapshots WHERE status = 'PUBLISHED'",
                Long::class.java,
            )!!

        assertThatThrownBy {
            transactionTemplate.execute {
                val emptyDir = TestSupport.repoRoot.resolve("fixtures/synthetic/aurora").resolve("empty-gtfs-it") // pragma: allowlist secret
                emptyDir.toFile().mkdirs()
                try {
                    importer.importSnapshot(
                        GtfsImportRequest(
                            providerId = "xx-aurora.transit",
                            feedId = "schedules",
                            sourceUriOrPath = emptyDir.toString(),
                            versionLabel = "should-fail",
                        ),
                    )
                } finally {
                    emptyDir.toFile().deleteRecursively()
                }
            }
        }.isInstanceOf(IllegalArgumentException::class.java)

        val published =
            jdbcTemplate.queryForObject(
                "SELECT count(*) FROM gtfs_snapshots WHERE status = 'PUBLISHED'",
                Long::class.java,
            )!!
        assertThat(published).isEqualTo(before)

        val draftOrFailed =
            jdbcTemplate.queryForObject(
                "SELECT count(*) FROM gtfs_snapshots WHERE version_label = 'should-fail'",
                Long::class.java,
            )!!
        assertThat(draftOrFailed).isZero()

        val nearby = scheduleQueryService.nearbyStops(53.34440, -6.25970, 500)
        assertThat(nearby.stops).isNotEmpty()
    }

    @Test
    fun `coverage publishes aurora feed info`() {
        mockMvc
            .get("/v1/coverage") {
                accept = MediaType.APPLICATION_JSON
            }.andExpect {
                status { isOk() }
                jsonPath("$.publishedSchedules[?(@.providerId=='xx-aurora.transit')].feedId") {
                    value(hasItem("schedules"))
                }
                jsonPath("$.publishedSchedules[?(@.providerId=='xx-aurora.transit')].publisherName") {
                    value(hasItem("Aurora SYNTHETIC DEMO pack (not NTA)"))
                }
                jsonPath("$.publishedSchedules[?(@.providerId=='xx-aurora.transit')].publisherUrl") {
                    value(hasItem("https://example.invalid/aurora-transit"))
                }
                jsonPath("$.publishedSchedules[?(@.providerId=='xx-aurora.transit')].feedVersion") {
                    value(hasItem("aurora-gtfs-2026.1-synthetic"))
                }
                jsonPath("$.publishedSchedules[?(@.providerId=='xx-aurora.transit')].feedLang") {
                    value(hasItem("en"))
                }
                jsonPath("$.publishedSchedules[?(@.providerId=='xx-aurora.transit')].feedStartDate") {
                    value(hasItem("2026-01-01"))
                }
                jsonPath("$.publishedSchedules[?(@.providerId=='xx-aurora.transit')].feedEndDate") {
                    value(hasItem("2026-12-31"))
                }
                content { string(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("aurora-pack@example.invalid"))) }
            }
    }

    @Test
    fun `otp trip ids map to a unique published canonical trip`() {
        assertThat(scheduleQueryService.canonicalTripIdForOtpTrip("aurora:aurora:bus1:sa:out"))
            .isEqualTo("xx-aurora.transit/schedules/aurora:bus1:sa:out")
        assertThat(scheduleQueryService.canonicalTripIdForOtpTrip("aurora:bus1:sa:out"))
            .isEqualTo("xx-aurora.transit/schedules/aurora:bus1:sa:out")
        assertThat(scheduleQueryService.canonicalTripIdForOtpTrip("aurora:aurora:missing")).isNull()
        assertThat(scheduleQueryService.canonicalTripIdForOtpTrip(null)).isNull()
    }

    @Test
    fun `capabilities include schedule surfaces`() {
        mockMvc
            .get("/v1/capabilities") {
                param("region", "xx-aurora")
                accept = MediaType.APPLICATION_JSON
            }.andExpect {
                status { isOk() }
                jsonPath("$.implemented") { value(hasItem("nearby_stops")) }
                jsonPath("$.implemented") { value(hasItem("search")) }
                jsonPath("$.implemented") { value(hasItem("departures")) }
            }
    }

    companion object {
        @Container
        @JvmStatic
        val postgres = TestSupport.postgisContainer()

        @JvmStatic
        @DynamicPropertySource
        fun props(registry: DynamicPropertyRegistry) {
            registry.registerDatasource(postgres)
            registry.registerRegionConfig()
        }
    }
}
