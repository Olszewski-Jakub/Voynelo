package com.sethlen.voynelo.realtime // pragma: allowlist secret

import com.sethlen.voynelo.TestSupport // pragma: allowlist secret
import com.sethlen.voynelo.TestSupport.registerDatasource // pragma: allowlist secret
import com.sethlen.voynelo.TestSupport.registerRegionConfig // pragma: allowlist secret
import com.sethlen.voynelo.api.v1.NearbyDeparturesEnricher // pragma: allowlist secret
import com.sethlen.voynelo.ingestion.GtfsImportRequest // pragma: allowlist secret
import com.sethlen.voynelo.ingestion.GtfsSnapshotImporter // pragma: allowlist secret
import com.sethlen.voynelo.ingestion.NearbyStop // pragma: allowlist secret
import com.sethlen.voynelo.ingestion.NearbyStopsResponse // pragma: allowlist secret
import org.assertj.core.api.Assertions.assertThat
import org.hamcrest.Matchers.containsString
import org.hamcrest.Matchers.hasItem
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.http.MediaType
import org.springframework.test.context.ActiveProfiles
import org.springframework.test.context.DynamicPropertyRegistry
import org.springframework.test.context.DynamicPropertySource
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.get
import org.testcontainers.junit.jupiter.Container
import org.testcontainers.junit.jupiter.Testcontainers
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Testcontainers(disabledWithoutDocker = true)
class GtfsRtDeparturesIT {
    @Autowired
    lateinit var mockMvc: MockMvc

    @Autowired
    lateinit var importer: GtfsSnapshotImporter

    @Autowired
    lateinit var loader: RealtimeFeedLoader

    @Autowired
    lateinit var store: RealtimeFeedStore

    @Autowired
    lateinit var mergeService: DeparturesMergeService

    @Autowired
    lateinit var nearbyEnricher: NearbyDeparturesEnricher

    @Autowired
    lateinit var scheduleQueryService: com.sethlen.voynelo.ingestion.ScheduleQueryService // pragma: allowlist secret

    private val auroraZip =
        TestSupport.repoRoot.resolve("fixtures/synthetic/aurora/dist/aurora-gtfs.zip").toAbsolutePath() // pragma: allowlist secret

    private val gtfsrtDir =
        TestSupport.repoRoot.resolve("fixtures/synthetic/aurora/gtfsrt").toAbsolutePath() // pragma: allowlist secret

    @BeforeEach
    fun importFixtures() { // pragma: allowlist secret
        store.clear()
        importer.importSnapshot(
            GtfsImportRequest(
                providerId = "xx-aurora.transit",
                feedId = "schedules",
                sourceUriOrPath = auroraZip.toString(),
                versionLabel = "it-aurora-rt",
            ),
        )
        loader.load(
            RealtimeLoadRequest(
                providerId = "xx-aurora.transit",
                feedId = "trip-updates",
                entityType = "trip-update",
                staticFeedRef = "schedules",
                sourceUriOrPath = gtfsrtDir.resolve("trip_updates.pb").toString(),
                maxAgeSeconds = 120,
            ),
        )
        loader.load(
            RealtimeLoadRequest(
                providerId = "xx-aurora.transit",
                feedId = "vehicle-positions",
                entityType = "vehicle-position",
                staticFeedRef = "schedules",
                sourceUriOrPath = gtfsrtDir.resolve("vehicle_positions.pb").toString(),
                maxAgeSeconds = 90,
            ),
        )
        loader.load(
            RealtimeLoadRequest(
                providerId = "xx-aurora.transit",
                feedId = "service-alerts",
                entityType = "alert",
                staticFeedRef = "schedules",
                sourceUriOrPath = gtfsrtDir.resolve("service_alerts.pb").toString(),
                maxAgeSeconds = 600,
            ),
        )
    }

    @Test
    fun `departures merge delay and surface cancel`() {
        val weekday =
            mergeService.stopDepartures(
                stopId = "xx-aurora.transit/schedules/aurora:trinity",
                serviceDate = LocalDate.of(2026, 3, 16),
            )
        assertThat(weekday.realtimeApplied).isTrue()
        val delayed =
            weekday.departures.single { it.tripId.endsWith("aurora:bus1:wd:out") }
        assertThat(delayed.delaySeconds).isEqualTo(180)
        assertThat(delayed.freshness).isEqualTo("LIVE_OPERATOR")
        assertThat(delayed.departureTimeSeconds)
            .isEqualTo(delayed.scheduledDepartureTimeSeconds!! + 180)
        assertThat(delayed.plannedDepartureAt).isEqualTo(java.time.Instant.parse("2026-03-16T08:06:00Z"))
        assertThat(delayed.estimatedDepartureAt).isEqualTo(java.time.Instant.parse("2026-03-16T08:09:00Z"))

        val saturday =
            mergeService.stopDepartures(
                stopId = "xx-aurora.transit/schedules/aurora:college-green",
                serviceDate = LocalDate.of(2026, 3, 21),
            )
        val cancelled =
            saturday.departures.single { it.tripId.endsWith("aurora:bus1:sa:out") }
        assertThat(cancelled.freshness).isEqualTo("CANCELLED")
        assertThat(cancelled.estimatedDepartureAt).isNull()
        assertThat(saturday.freshness).isEqualTo("SCHEDULED")
        assertThat(saturday.departures.any { it.freshness != "CANCELLED" }).isTrue()

        mockMvc
            .get("/v1/stops/xx-aurora.transit/schedules/aurora:trinity/departures") {
                param("serviceDate", "2026-03-16")
                accept = MediaType.APPLICATION_JSON
            }.andExpect {
                status { isOk() }
                jsonPath("$.realtimeApplied") { value(true) }
                jsonPath("$.providerId") { value("xx-aurora.transit") }
                jsonPath("$.feedId") { value("schedules") }
                jsonPath("$.departures[0].stopId") { value("xx-aurora.transit/schedules/aurora:trinity") }
                jsonPath("$.departures[?(@.tripId=~/.*bus1:wd:out/)].delaySeconds") {
                    value(hasItem(180))
                }
            }

        mockMvc
            .get("/v1/trips/xx-aurora.transit/schedules/aurora:bus1:wd:out") {
                param("serviceDate", "2026-12-18")
                accept = MediaType.APPLICATION_JSON
            }.andExpect {
                status { isOk() }
                jsonPath("$.freshness") { value("LIVE_OPERATOR") }
                jsonPath("$.operatesOnServiceDate") { value(true) }
                jsonPath("$.color") { value("1F6FEB") }
                jsonPath("$.textColor") { value("FFFFFF") }
                jsonPath("$.stopTimes[1].departureTime") { value("08:06:00") }
                jsonPath("$.stopTimes[1].delaySeconds") { value(180) }
                jsonPath("$.stopTimes[1].estimatedDepartureAt") { value("2026-12-18T08:09:00Z") }
                jsonPath("$.stopTimes[1].sourceTimestamp") { exists() }
                jsonPath("$.stopTimes[1].receivedAt") { exists() }
            }

        mockMvc
            .get("/v1/trips/xx-aurora.transit/schedules/aurora:bus1:sa:out") {
                param("serviceDate", "2026-12-19")
                accept = MediaType.APPLICATION_JSON
            }.andExpect {
                status { isOk() }
                jsonPath("$.freshness") { value("CANCELLED") }
                jsonPath("$.operatesOnServiceDate") { value(true) }
                jsonPath("$.stopTimes[0].estimatedDepartureAt") { doesNotExist() }
                jsonPath("$.stopTimes[0].sourceTimestamp") { exists() }
                jsonPath("$.stopTimes[0].pickupType") { value(0) }
                jsonPath("$.stopTimes[0].dropOffType") { value(1) }
            }

        mockMvc
            .get("/v1/trips/xx-aurora.transit/schedules/aurora:bus1:wd:out") {
                param("serviceDate", "2026-12-19")
                accept = MediaType.APPLICATION_JSON
            }.andExpect {
                status { isOk() }
                jsonPath("$.operatesOnServiceDate") { value(false) } // pragma: allowlist secret
                jsonPath("$.freshness") { value("SCHEDULED") }
                jsonPath("$.stopTimes[1].departureTime") { value("08:06:00") }
                jsonPath("$.stopTimes[1].estimatedDepartureAt") { doesNotExist() }
            }

        mockMvc
            .get("/v1/routes/xx-aurora.transit/schedules/aurora:bus1") {
                param("serviceDate", "2026-12-18")
                accept = MediaType.APPLICATION_JSON
            }.andExpect {
                status { isOk() }
                jsonPath("$.directions[?(@.tripId=='aurora:bus1:wd:out')].freshness") { value(hasItem("LIVE_OPERATOR")) }
                jsonPath("$.directions[?(@.tripId=='aurora:bus1:wd:out')].stops[0].departureTime") { value(hasItem("08:00:00")) }
                jsonPath("$.directions[?(@.tripId=='aurora:bus1:wd:out')].stops[0].delaySeconds") { value(hasItem(180)) }
                jsonPath("$.directions[?(@.tripId=='aurora:bus1:wd:out')].stops[0].estimatedDepartureAt") {
                    value(hasItem("2026-12-18T08:03:00Z"))
                }
                jsonPath("$.directions[?(@.tripId=='aurora:bus1:wd:out')].stops[0].sourceTimestamp") { exists() }
            }

        mockMvc
            .get("/v1/routes/xx-aurora.transit/schedules/aurora:bus1") {
                param("serviceDate", "2026-12-19")
                accept = MediaType.APPLICATION_JSON
            }.andExpect {
                status { isOk() }
                jsonPath("$.directions[0].tripId") { value("aurora:bus1:sa:out") }
                jsonPath("$.directions[0].freshness") { value("CANCELLED") }
                jsonPath("$.directions[0].stops[0].freshness") { value("CANCELLED") }
                jsonPath("$.directions[0].stops[0].departureTime") { value("09:00:00") }
                jsonPath("$.directions[0].stops[0].estimatedDepartureAt") { doesNotExist() }
                jsonPath("$.directions[0].stops[0].sourceTimestamp") { exists() }
                jsonPath("$.directions[0].stops[0].pickupType") { value(0) }
                jsonPath("$.directions[0].stops[0].dropOffType") { value(1) }
                jsonPath("$.directions[0].stops[1].stopHeadsign") { value("Harbour via Trinity (SYNTHETIC STOP)") }
            }
    }

    @Test
    fun `route timetable lists operating trips and merges cancellation`() {
        mockMvc
            .get("/v1/routes/xx-aurora.transit/schedules/aurora:bus1/departures") {
                param("serviceDate", "2026-12-19")
                accept = MediaType.APPLICATION_JSON
            }.andExpect {
                status { isOk() }
                jsonPath("$.routeShortName") { value("B1") }
                jsonPath("$.externalId") { value("aurora:bus1") }
                jsonPath("$.snapshotId") { value(org.hamcrest.Matchers.not(org.hamcrest.Matchers.blankOrNullString())) }
                jsonPath("$.providerId") { value("xx-aurora.transit") }
                jsonPath("$.feedId") { value("schedules") }
                jsonPath("$.serviceDate") { value("2026-12-19") }
                jsonPath("$.departures[0].departureTime") { value("09:00:00") }
                jsonPath("$.departures[0].freshness") { value("CANCELLED") }
                jsonPath("$.departures[0].stopName") { value("Aurora College Green") }
                jsonPath("$.departures[0].platformCode") { value("CG1") }
                jsonPath("$.departures[0].stopCode") { value("SYN-CG") }
                jsonPath("$.departures[0].translatedStopName") { value("Coláiste Aurora (SYNTHETIC)") }
                jsonPath("$.departures[0].agencyName") { value("Aurora Transit (SYNTHETIC DEMO)") }
                jsonPath("$.departures[0].agencyUrl") { value("https://example.invalid/aurora") }
                jsonPath("$.departures[0].agencyLang") { value("en") }
                jsonPath("$.departures[0].serviceDays[0]") { value("saturday") }
                jsonPath("$.departures[0].serviceDays.length()") { value(1) }
                jsonPath("$.departures[0].serviceStartDate") { value("2026-01-01") }
                jsonPath("$.departures[0].removedServiceDates[0]") { value("2026-03-28") }
                jsonPath("$.departures[0].addedServiceDates") { value(org.hamcrest.Matchers.nullValue()) }
                jsonPath("$.departures[1].serviceDays.length()") { value(6) }
                jsonPath("$.departures[1].removedServiceDates") { value(org.hamcrest.Matchers.nullValue()) }
                jsonPath("$.departures[0].tripShortName") { value("SYN-SA-OUT") }
                jsonPath("$.departures[0].blockId") { value("SYN-BLOCK-B1") }
                jsonPath("$.departures[0].timepoint") { value(0) }
                jsonPath("$.departures[0].wheelchairAccessible") { value(1) }
                jsonPath("$.departures[0].bikesAllowed") { value(1) }
                jsonPath("$.departures[0].directionId") { value(0) }
                jsonPath("$.departures[0].dropOffType") { value(1) }
                jsonPath("$.departures[0].headsign") { value("Harbour via Trinity") }
                jsonPath("$.departures[0].timeZone") { value("Europe/Dublin") }
                jsonPath("$.departures[0].sourceTimestamp") { exists() }
                jsonPath("$.departures[1].timeZone") { value("Europe/Dublin") }
                jsonPath("$.departures[1].departureTime") { value("23:45:00") }
                jsonPath("$.departures[1].tripId") { value("xx-aurora.transit/schedules/aurora:bus1:owl:out") }
                jsonPath("$.departures[1].tripShortName") { value("SYN-OWL") }
                jsonPath("$.departures[1].blockId") { value("SYN-BLOCK-B1") }
                jsonPath("$.departures[1].timepoint") { value(1) }
            }

        mockMvc
            .get("/v1/routes/xx-aurora.transit/schedules/aurora:bus1/departures") {
                param("serviceDate", "2026-12-20")
                accept = MediaType.APPLICATION_JSON
            }.andExpect {
                status { isOk() }
                jsonPath("$.departures.length()") { value(0) }
                jsonPath("$.externalId") { value("aurora:bus1") }
                jsonPath("$.snapshotId") { value(org.hamcrest.Matchers.not(org.hamcrest.Matchers.blankOrNullString())) }
                jsonPath("$.providerId") { value("xx-aurora.transit") }
                jsonPath("$.feedId") { value("schedules") }
            }

        mockMvc
            .get("/v1/routes/xx-aurora.transit/schedules/aurora:bus1/departures") {
                param("serviceDate", "2026-12-19")
                param("limit", "1")
                param("offset", "1")
                accept = MediaType.APPLICATION_JSON
            }.andExpect {
                status { isOk() }
                jsonPath("$.departures.length()") { value(1) }
                jsonPath("$.departures[0].departureTime") { value("23:45:00") }
            }
    }

    @Test
    fun `current board keeps previous overnight departure after midnight`() {
        val afterMidnight = Clock.fixed(Instant.parse("2026-12-20T00:02:00Z"), ZoneOffset.UTC)
        val board =
            mergeService.stopDepartures(
                stopId = "xx-aurora.transit/schedules/aurora:trinity",
                clock = afterMidnight,
            )
        assertThat(board.serviceDate).isEqualTo(LocalDate.of(2026, 12, 20))
        val overnight = board.departures.single { it.departureTime == "24:05:00" }
        assertThat(overnight.serviceDate).isEqualTo(LocalDate.of(2026, 12, 19))
        assertThat(overnight.plannedDepartureAt).isEqualTo(Instant.parse("2026-12-20T00:05:00Z"))
        assertThat(overnight.pickupType).isEqualTo(0)
        assertThat(overnight.dropOffType).isEqualTo(0)
        assertThat(overnight.directionId).isEqualTo(0)

        val harbourAfterMidnight =
            mergeService.stopDepartures(
                stopId = "xx-aurora.transit/schedules/aurora:harbour",
                clock = afterMidnight,
            )
        assertThat(harbourAfterMidnight.departures.none { it.departureTime == "25:15:00" }).isTrue()

        val sundayOnly =
            mergeService.stopDepartures(
                stopId = "xx-aurora.transit/schedules/aurora:trinity",
                serviceDate = LocalDate.of(2026, 12, 20),
            )
        assertThat(sundayOnly.departures).isEmpty()

        val later =
            mergeService.stopDepartures(
                stopId = "xx-aurora.transit/schedules/aurora:trinity",
                clock = Clock.fixed(Instant.parse("2026-12-20T00:10:00Z"), ZoneOffset.UTC),
            )
        assertThat(later.departures.none { it.departureTime == "24:05:00" }).isTrue()
    }

    @Test
    fun `current board hides past departures and keeps a still-future delay`() {
        val saturdayAfternoon =
            mergeService.stopDepartures(
                stopId = "xx-aurora.transit/schedules/aurora:college-green",
                clock = Clock.fixed(Instant.parse("2026-12-19T14:30:00Z"), ZoneOffset.UTC),
            )
        assertThat(saturdayAfternoon.departures.map { it.departureTime }).containsExactly("23:45:00")
        assertThat(saturdayAfternoon.departures.none { it.freshness == "CANCELLED" }).isTrue()
        assertThat(saturdayAfternoon.freshness).isEqualTo("SCHEDULED")

        val saturdayTimetable =
            mergeService.stopDepartures(
                stopId = "xx-aurora.transit/schedules/aurora:college-green",
                serviceDate = LocalDate.of(2026, 12, 19),
            )
        assertThat(saturdayTimetable.departures.any { it.freshness == "CANCELLED" }).isTrue()
        assertThat(saturdayTimetable.stopCode).isEqualTo("SYN-CG")
        assertThat(saturdayTimetable.departures).allMatch { it.stopCode == "SYN-CG" }

        val justAfterSchedule =
            mergeService.stopDepartures(
                stopId = "xx-aurora.transit/schedules/aurora:college-green",
                clock = Clock.fixed(Instant.parse("2026-12-18T08:01:00Z"), ZoneOffset.UTC),
            )
        val delayed = justAfterSchedule.departures.single { it.tripId.endsWith("aurora:bus1:wd:out") }
        assertThat(delayed.freshness).isEqualTo("LIVE_OPERATOR")
        assertThat(delayed.departureTime).isEqualTo("08:03:00")
        assertThat(delayed.scheduledDepartureTime).isEqualTo("08:00:00")

        val afterEstimate =
            mergeService.stopDepartures(
                stopId = "xx-aurora.transit/schedules/aurora:college-green",
                clock = Clock.fixed(Instant.parse("2026-12-18T08:04:00Z"), ZoneOffset.UTC),
            )
        assertThat(afterEstimate.departures.none { it.tripId.endsWith("aurora:bus1:wd:out") }).isTrue()

        val nearbyJustAfterSchedule =
            nearbyEnricher.enrich(
                collegeGreenNearby(),
                Clock.fixed(Instant.parse("2026-12-18T08:01:00Z"), ZoneOffset.UTC),
            )
        val nearbyDelayed = nearbyJustAfterSchedule.stops.single().nextDeparture
        assertThat(nearbyDelayed).isNotNull
        assertThat(nearbyDelayed!!.tripId).endsWith("aurora:bus1:wd:out")
        assertThat(nearbyDelayed.departureTime).isEqualTo("08:03:00")
        assertThat(nearbyDelayed.freshness).isEqualTo("LIVE_OPERATOR")
        assertThat(nearbyDelayed.delaySeconds).isEqualTo(180)
        assertThat(nearbyDelayed.sourceTimestamp).isEqualTo(Instant.parse("2024-12-16T16:00:00Z"))
        assertThat(nearbyDelayed.receivedAt).isEqualTo(Instant.parse("2024-12-16T16:00:30Z"))
        assertThat(nearbyDelayed.platformCode).isEqualTo("CG1")
        assertThat(nearbyDelayed.agencyName).isEqualTo("Aurora Transit (SYNTHETIC DEMO)")
        assertThat(nearbyDelayed.agencyUrl).isEqualTo("https://example.invalid/aurora")
        assertThat(nearbyDelayed.agencyLang).isEqualTo("en")
        assertThat(nearbyDelayed.serviceDays).containsExactly("monday", "tuesday", "wednesday", "thursday", "friday")
        assertThat(nearbyDelayed.serviceStartDate).isEqualTo("2026-01-01")
        assertThat(nearbyDelayed.serviceEndDate).isEqualTo("2026-12-31")
        assertThat(nearbyDelayed.addedServiceDates).isNull()
        assertThat(nearbyDelayed.removedServiceDates).containsExactly("2026-12-25")

        val nearbyAfterEstimate =
            nearbyEnricher.enrich(
                collegeGreenNearby(),
                Clock.fixed(Instant.parse("2026-12-18T08:04:00Z"), ZoneOffset.UTC),
            )
        assertThat(nearbyAfterEstimate.stops.single().nextDeparture!!.tripId)
            .doesNotEndWith("aurora:bus1:wd:out")
    }

    private fun collegeGreenNearby() =
        NearbyStopsResponse(
            lat = 53.3444,
            lon = -6.2597,
            radiusM = 2000,
            stops =
                listOf(
                    NearbyStop(
                        id = "xx-aurora.transit/schedules/aurora:college-green",
                        externalId = "aurora:college-green",
                        name = "Aurora College Green",
                        lat = 53.3444,
                        lon = -6.2597,
                        distanceM = 0.0,
                        providerId = "xx-aurora.transit",
                        feedId = "schedules",
                        timeZone = "Europe/Dublin",
                    ),
                ),
        )

    @Test
    fun `stale trip updates are rejected`() {
        store.clear()
        loader.load(
            RealtimeLoadRequest(
                providerId = "xx-aurora.transit",
                feedId = "trip-updates",
                entityType = "trip-update",
                staticFeedRef = "schedules",
                sourceUriOrPath = gtfsrtDir.resolve("trip_updates_stale.pb").toString(),
                maxAgeSeconds = 120,
            ),
        )

        val rejected =
            mergeService.stopDepartures(
                stopId = "xx-aurora.transit/schedules/aurora:trinity",
                serviceDate = LocalDate.of(2026, 3, 16),
            )
        assertThat(rejected.realtimeApplied).isFalse() // pragma: allowlist secret
        assertThat(rejected.realtimeStaleRejected).isTrue()
        assertThat(rejected.freshness).isEqualTo("STALE")
        val row = rejected.departures.single { it.tripId.endsWith("aurora:bus1:wd:out") }
        assertThat(row.delaySeconds).isNull()
        assertThat(row.freshness).isEqualTo("SCHEDULED")
    }

    @Test
    fun `vehicles omit no-gps and alerts surface harbour works`() {
        mockMvc
            .get("/v1/vehicles/xx-aurora.transit/vehicle-positions") {
                accept = MediaType.APPLICATION_JSON
            }.andExpect {
                status { isOk() }
                jsonPath("$.vehicles.length()") { value(expectedGpsVehicles()) }
                if (expectedGpsVehicles() == 1) {
                    jsonPath("$.vehicles[0].vehicleId") { value("aurora:vehicle:1001") }
                    jsonPath("$.vehicles[0].routeShortName") { value("B1") }
                    jsonPath("$.vehicles[0].routeLongName") { value("College Green City Loop (SYNTHETIC)") }
                    jsonPath("$.vehicles[0].mode") { value("BUS") }
                    jsonPath("$.vehicles[0].headsign") { value("Harbour via Trinity") }
                    jsonPath("$.vehicles[0].agencyName") { value("Aurora Transit (SYNTHETIC DEMO)") }
                    jsonPath("$.vehicles[0].agencyUrl") { value("https://example.invalid/aurora") }
                    jsonPath("$.vehicles[0].agencyLang") { value("en") }
                    jsonPath("$.vehicles[0].provenance") { value("gtfs-rt-vehicle-position") }
                } else {
                    jsonPath("$.notes") { value(hasItem(containsString("does not operate on the service date"))) }
                }
                jsonPath("$.freshness") { value("LIVE_OPERATOR") }
            }

        mockMvc
            .get("/v1/alerts/xx-aurora.transit/service-alerts") {
                accept = MediaType.APPLICATION_JSON
            }.andExpect {
                status { isOk() }
                jsonPath("$.alerts.length()") { value(1) }
                jsonPath("$.alerts[0].effect") { value("STOP_MOVED") }
                jsonPath("$.alerts[0].cause") { value("CONSTRUCTION") }
                jsonPath("$.alerts[0].provenance") { value("gtfs-rt-service-alert") }
                jsonPath("$.alerts[0].informedRoutes[0].externalId") { value("aurora:bus1") }
                jsonPath("$.alerts[0].informedStops[0].externalId") { value("aurora:harbour") }
            }
    }

    @Test
    fun `bbox vehicles and disruptions aliases stay honest`() {
        mockMvc
            .get("/v1/vehicles") {
                param("bbox", "53.34000,-6.27000,53.35000,-6.24000")
                accept = MediaType.APPLICATION_JSON
            }.andExpect {
                status { isOk() }
                jsonPath("$.vehicles.length()") { value(expectedGpsVehicles()) }
                if (expectedGpsVehicles() == 1) {
                    jsonPath("$.vehicles[0].vehicleId") { value("aurora:vehicle:1001") }
                    jsonPath("$.vehicles[0].routeShortName") { value("B1") }
                    jsonPath("$.vehicles[0].routeLongName") { value("College Green City Loop (SYNTHETIC)") }
                    jsonPath("$.vehicles[0].mode") { value("BUS") }
                    jsonPath("$.vehicles[0].headsign") { value("Harbour via Trinity") }
                    jsonPath("$.vehicles[0].agencyName") { value("Aurora Transit (SYNTHETIC DEMO)") }
                    jsonPath("$.vehicles[0].agencyUrl") { value("https://example.invalid/aurora") }
                    jsonPath("$.vehicles[0].agencyLang") { value("en") }
                    jsonPath("$.vehicles[0].provenance") { value("gtfs-rt-vehicle-position") }
                } else {
                    jsonPath("$.notes") { value(hasItem(containsString("does not operate on the service date"))) }
                }
                jsonPath("$.freshness") { value("LIVE_OPERATOR") }
            }

        mockMvc
            .get("/v1/vehicles") {
                param("bbox", "51.00000,-10.00000,51.10000,-9.90000")
                accept = MediaType.APPLICATION_JSON
            }.andExpect {
                status { isOk() }
                jsonPath("$.vehicles.length()") { value(0) }
            }

        mockMvc
            .get("/v1/vehicles") {
                accept = MediaType.APPLICATION_JSON
            }.andExpect {
                status { isBadRequest() }
            }

        mockMvc
            .get("/v1/vehicles") {
                param("bbox", "not-a-box")
                accept = MediaType.APPLICATION_JSON
            }.andExpect {
                status { isBadRequest() }
            }

        mockMvc
            .get("/v1/disruptions") {
                accept = MediaType.APPLICATION_JSON
            }.andExpect {
                status { isOk() }
                jsonPath("$.alerts.length()") { value(1) }
                jsonPath("$.alerts[0].effect") { value("STOP_MOVED") }
                jsonPath("$.alerts[0].sourceTimestamp") { value("2024-12-16T16:00:00Z") }
                jsonPath("$.alerts[0].receivedAt") { value("2024-12-16T16:00:30Z") }
                jsonPath("$.alerts[0].provenance") { value("gtfs-rt-service-alert") }
                jsonPath("$.alerts[0].informedRoutes[0].shortName") { value("B1") }
                jsonPath("$.alerts[0].informedRoutes[0].longName") { value("College Green City Loop (SYNTHETIC)") }
                jsonPath("$.alerts[0].informedRoutes[0].color") { value("1F6FEB") }
                jsonPath("$.alerts[0].informedRoutes[0].textColor") { value("FFFFFF") }
                jsonPath("$.alerts[0].informedRoutes[0].agencyName") { value("Aurora Transit (SYNTHETIC DEMO)") }
                jsonPath("$.alerts[0].informedRoutes[0].agencyUrl") { value("https://example.invalid/aurora") }
                jsonPath("$.alerts[0].informedRoutes[0].agencyLang") { value("en") }
                jsonPath("$.alerts[0].informedRoutes[0].externalId") { value("aurora:bus1") }
                jsonPath("$.alerts[0].informedStops[0].name") { value("Aurora Harbour Terminal") }
                jsonPath("$.alerts[0].informedStops[0].stopCode") { value("SYN-HARBOUR") }
                jsonPath("$.alerts[0].informedStops[0].translatedStopName") { value("Críochfort Cuain Aurora (SYNTHETIC)") }
                jsonPath("$.alerts[0].informedStops[0].externalId") { value("aurora:harbour") }
                jsonPath("$.freshness") { value("LIVE_OPERATOR") }
            }

        mockMvc
            .get("/v1/disruptions") {
                param("routeId", "aurora:tram1")
                accept = MediaType.APPLICATION_JSON
            }.andExpect {
                status { isOk() }
                jsonPath("$.alerts.length()") { value(0) }
                jsonPath("$.freshness") { value("LIVE_OPERATOR") }
            }
    }

    @Test
    fun `capabilities list live vehicles and disruptions without claiming live NTA`() {
        mockMvc
            .get("/v1/capabilities") {
                param("region", "xx-aurora")
                accept = MediaType.APPLICATION_JSON
            }.andExpect {
                status { isOk() }
                jsonPath("$.implemented") { value(hasItem("live_vehicles")) }
                jsonPath("$.implemented") { value(hasItem("disruptions")) }
                jsonPath("$.implemented") { value(hasItem("departures")) }
                jsonPath("$.notes") { value(hasItem(containsString("unverified"))) }
            }
    }

    private fun expectedGpsVehicles(): Int {
        val date = scheduleQueryService.currentServiceDate("xx-aurora.transit", "schedules")
        val operates =
            scheduleQueryService.tripOperates(
                "xx-aurora.transit",
                "schedules",
                "aurora:bus1:wd:out",
                date,
            )
        return if (operates == true) 1 else 0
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
            registry.add("voynelo.realtime.evaluation-instant") { "2024-12-16T16:00:30Z" } // pragma: allowlist secret
            registry.add("voynelo.realtime.on-startup") { "false" } // pragma: allowlist secret
        }
    }
}
