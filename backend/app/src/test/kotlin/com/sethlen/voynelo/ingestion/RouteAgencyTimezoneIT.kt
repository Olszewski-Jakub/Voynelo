package com.sethlen.voynelo.ingestion // pragma: allowlist secret

import com.sethlen.voynelo.TestSupport // pragma: allowlist secret
import com.sethlen.voynelo.TestSupport.registerDatasource // pragma: allowlist secret
import com.sethlen.voynelo.TestSupport.registerRegionConfig // pragma: allowlist secret
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.test.context.ActiveProfiles
import org.springframework.test.context.DynamicPropertyRegistry
import org.springframework.test.context.DynamicPropertySource
import org.testcontainers.junit.jupiter.Container
import org.testcontainers.junit.jupiter.Testcontainers
import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import java.time.LocalDate

/**
 * Two agencies in one synthetic schedule can publish different timezones.
 * Route and trip clocks use the route agency. A stop served by both agencies
 * leaves the stop timezone unpublished. The pack is imported only into this
 * Testcontainers database under the registered schedule feed. It is not Ireland coverage.
 */
@SpringBootTest
@ActiveProfiles("test")
@Testcontainers(disabledWithoutDocker = true)
class RouteAgencyTimezoneIT {
    @Autowired
    lateinit var importer: GtfsSnapshotImporter

    @Autowired
    lateinit var scheduleQueryService: ScheduleQueryService

    @Test
    fun `route and trip timezones follow the route agency`() {
        val cacheDir = TestSupport.repoRoot.resolve("data/live-cache")
        Files.createDirectories(cacheDir)
        val pack = cacheDir.resolve("generated-agency-timezone-gtfs.zip")
        writePack(pack)
        val result =
            importer.importSnapshot(
                GtfsImportRequest(
                    providerId = "ie.nta",
                    feedId = "schedules",
                    sourceUriOrPath = pack.toAbsolutePath().normalize().toString(),
                    versionLabel = "generated-agency-timezone",
                ),
            )
        assertThat(result.status).isEqualTo("PUBLISHED")

        val date = LocalDate.parse("2026-12-19")
        val west = scheduleQueryService.routeById("ie.nta/schedules/west-route", date)
        val east = scheduleQueryService.routeById("ie.nta/schedules/east-route", date)
        assertThat(west.timeZone).isEqualTo("Europe/Dublin")
        assertThat(east.timeZone).isEqualTo("Europe/London")
        assertThat(west.agencyUrl).isEqualTo("https://example.invalid/west")
        assertThat(east.agencyUrl).isNull()
        assertThat(west.agencyLang).isNull()
        assertThat(east.agencyLang).isNull()
        assertThat(west.directions.single().stops).allMatch { it.timeZone == "Europe/Dublin" }
        assertThat(east.directions.single().stops).allMatch { it.timeZone == "Europe/London" }

        val westTrip = scheduleQueryService.tripById("ie.nta/schedules/west-trip", date)
        val eastTrip = scheduleQueryService.tripById("ie.nta/schedules/east-trip", date)
        assertThat(west.agencyUrl).isEqualTo("https://example.invalid/west")
        assertThat(east.agencyUrl).isNull()
        assertThat(westTrip.agencyUrl).isEqualTo("https://example.invalid/west")
        assertThat(eastTrip.agencyUrl).isNull()
        assertThat(westTrip.timeZone).isEqualTo("Europe/Dublin")
        assertThat(eastTrip.timeZone).isEqualTo("Europe/London")

        val westStop = scheduleQueryService.stopById("ie.nta/schedules/west-stop")
        val shared = scheduleQueryService.stopById("ie.nta/schedules/shared-stop")
        assertThat(westStop.timeZone).isEqualTo("Europe/Dublin")
        assertThat(westStop.translatedStopName).isNull()
        assertThat(westStop.routes.single().timeZone).isEqualTo("Europe/Dublin")
        assertThat(westStop.routes.single().agencyUrl).isEqualTo("https://example.invalid/west")
        assertThat(westStop.routes.single().agencyLang).isNull()
        assertThat(shared.timeZone).isNull()
        assertThat(shared.routes.map { it.timeZone }).containsExactlyInAnyOrder("Europe/Dublin", "Europe/London")
        assertThat(shared.routes.single { it.timeZone == "Europe/Dublin" }.agencyUrl).isEqualTo("https://example.invalid/west")
        assertThat(shared.routes.single { it.timeZone == "Europe/London" }.agencyUrl).isNull()
        val searched = scheduleQueryService.search("west", 10)
        assertThat(searched.routes.single { it.id.endsWith("west-route") }.agencyUrl)
            .isEqualTo("https://example.invalid/west")
        assertThat(searched.routes.single { it.id.endsWith("west-route") }.agencyLang).isNull()
        val searchedEast = scheduleQueryService.search("east", 10)
        assertThat(searchedEast.routes.single { it.id.endsWith("east-route") }.agencyUrl).isNull()

        val westBoard = scheduleQueryService.stopDepartures("ie.nta/schedules/west-stop", date)
        val sharedBoard = scheduleQueryService.stopDepartures("ie.nta/schedules/shared-stop", date)
        assertThat(westBoard.timeZone).isEqualTo("Europe/Dublin")
        assertThat(westBoard.departures.single().timeZone).isEqualTo("Europe/Dublin")
        assertThat(westBoard.departures.single().agencyUrl).isEqualTo("https://example.invalid/west")
        assertThat(westBoard.departures.single().agencyLang).isNull()
        assertThat(westBoard.departures.single().serviceDays)
            .containsExactly("monday", "tuesday", "wednesday", "thursday", "friday", "saturday", "sunday")
        assertThat(westBoard.departures.single().serviceStartDate).isEqualTo("2024-01-01")
        assertThat(westBoard.departures.single().serviceEndDate).isEqualTo("2027-12-31")
        assertThat(westBoard.departures.single().addedServiceDates).isNull()
        assertThat(westBoard.departures.single().removedServiceDates).isNull()
        assertThat(sharedBoard.departures.single { it.timeZone == "Europe/Dublin" }.agencyUrl).isEqualTo("https://example.invalid/west")
        assertThat(sharedBoard.departures.single { it.timeZone == "Europe/London" }.agencyUrl).isNull()
        assertThat(sharedBoard.timeZone).isNull()
        assertThat(sharedBoard.departures.map { it.timeZone }).containsExactlyInAnyOrder("Europe/Dublin", "Europe/London")
        assertThat(sharedBoard.departures).allMatch { it.plannedDepartureAt != null }
    }

    private fun writePack(target: java.nio.file.Path) {
        ZipOutputStream(Files.newOutputStream(target)).use { zip ->
            fun entry(name: String, body: String) {
                zip.putNextEntry(ZipEntry(name))
                zip.write(body.toByteArray(StandardCharsets.UTF_8))
                zip.closeEntry()
            }
            entry(
                "agency.txt",
                "agency_id,agency_name,agency_url,agency_timezone\n" +
                    "WEST,West Agency,https://example.invalid/west,Europe/Dublin\n" +
                    "EAST,East Agency,javascript:alert(1),Europe/London\n",
            )
            entry(
                "stops.txt",
                "stop_id,stop_name,stop_lat,stop_lon\n" +
                    "west-stop,West Stop,53.34000,-6.26000\n" +
                    "east-stop,East Stop,53.35000,-6.25000\n" +
                    "shared-stop,Shared Stop,53.34500,-6.25500\n",
            )
            entry(
                "routes.txt",
                "route_id,agency_id,route_short_name,route_type\n" +
                    "west-route,WEST,W1,3\n" +
                    "east-route,EAST,E1,3\n",
            )
            entry(
                "trips.txt",
                "route_id,service_id,trip_id\n" +
                    "west-route,WK,west-trip\n" +
                    "east-route,WK,east-trip\n",
            )
            entry(
                "calendar.txt",
                "service_id,monday,tuesday,wednesday,thursday,friday,saturday,sunday,start_date,end_date\n" +
                    "WK,1,1,1,1,1,1,1,20240101,20271231\n",
            )
            entry(
                "stop_times.txt",
                "trip_id,arrival_time,departure_time,stop_id,stop_sequence\n" +
                    "west-trip,09:00:00,09:00:00,west-stop,1\n" +
                    "west-trip,09:10:00,09:10:00,shared-stop,2\n" +
                    "east-trip,10:00:00,10:00:00,east-stop,1\n" +
                    "east-trip,10:10:00,10:10:00,shared-stop,2\n",
            )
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
