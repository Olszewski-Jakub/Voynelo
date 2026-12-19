package com.sethlen.voynelo // pragma: allowlist secret

import com.sethlen.voynelo.shared.data.ScheduleRepository // pragma: allowlist secret
import com.sethlen.voynelo.shared.data.local.InMemoryFavouritesRepository // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.DeparturesQuery // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.GetRouteDeparturesFetchUseCase // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.GetStopDeparturesUseCase // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.GetStopDetailFetchUseCase // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.NearbyQuery // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.NearbyStopsResponse // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.RouteDeparturesResponse // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.RouteDetail // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.ScheduleDataSource // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.ScheduleFetch // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.ScheduledDeparture // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.SearchResponse // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.StopDeparturesResponse // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.StopDetail // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.TripDetail // pragma: allowlist secret
import com.sethlen.voynelo.ui.favourites.FavouritesUiState // pragma: allowlist secret
import com.sethlen.voynelo.ui.favourites.FavouritesViewModel // pragma: allowlist secret
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

@OptIn(ExperimentalCoroutinesApi::class)
class FavouritesViewModelTest {
    private val dispatcher = UnconfinedTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun cachedFavouriteStopShowsRemainingDepartureAndFetchTime() =
        runTest {
            val favourites = InMemoryFavouritesRepository()
            favourites.addStop(
                stopId = "xx-aurora.transit/schedules/aurora:college-green",
                name = "College Green",
            )
            val vm =
                FavouritesViewModel(
                    favouritesRepository = favourites,
                    getStopDepartures = GetStopDeparturesUseCase(FakeFavouriteSchedule()),
                    getRouteDepartures = GetRouteDeparturesFetchUseCase(FakeFavouriteSchedule()),
                    getStopDetail = GetStopDetailFetchUseCase(FakeFavouriteSchedule()),
                    clock = Clock.fixed(Instant.parse("2026-12-19T16:00:00Z"), ZoneOffset.UTC),
                )

            val state = vm.state.value as FavouritesUiState.Content
            val board = state.stopBoards.getValue("xx-aurora.transit/schedules/aurora:college-green")
            assertEquals("23:45:00", board.next?.departureTime)
            assertTrue(board.fromCache)
            assertEquals(1_700_000_000_000L, board.fetchedAtEpochMs)
            assertEquals("Europe/Dublin", board.timeZone)
        }

    @Test
    fun failedFavouriteBoardDoesNotInventADeparture() =
        runTest {
            val favourites = InMemoryFavouritesRepository()
            favourites.addStop(
                stopId = "xx-aurora.transit/schedules/aurora:college-green",
                name = "College Green",
            )
            val vm =
                FavouritesViewModel(
                    favouritesRepository = favourites,
                    getStopDepartures = GetStopDeparturesUseCase(FakeFavouriteSchedule(fail = true)),
                    getRouteDepartures = GetRouteDeparturesFetchUseCase(FakeFavouriteSchedule(fail = true)),
                    getStopDetail = GetStopDetailFetchUseCase(FakeFavouriteSchedule(fail = true)),
                    clock = Clock.fixed(Instant.parse("2026-12-19T16:00:00Z"), ZoneOffset.UTC),
                )

            val state = vm.state.value as FavouritesUiState.Content
            val board = state.stopBoards.getValue("xx-aurora.transit/schedules/aurora:college-green")
            assertTrue(board.unavailable)
            assertNull(board.next)
            assertEquals(0L, board.fetchedAtEpochMs)
        }

    @Test
    fun cachedFavouriteRouteShowsRemainingDepartureAndFetchTime() =
        runTest {
            val favourites = InMemoryFavouritesRepository()
            favourites.addRoute(
                routeId = "xx-aurora.transit/schedules/aurora:bus1",
                shortName = "B1",
                longName = "College Green City Loop",
            )
            val schedule = FakeFavouriteSchedule()
            val vm =
                FavouritesViewModel(
                    favouritesRepository = favourites,
                    getStopDepartures = GetStopDeparturesUseCase(schedule),
                    getRouteDepartures = GetRouteDeparturesFetchUseCase(schedule),
                    getStopDetail = GetStopDetailFetchUseCase(schedule),
                    clock = Clock.fixed(Instant.parse("2026-12-19T16:00:00Z"), ZoneOffset.UTC),
                )

            val state = vm.state.value as FavouritesUiState.Content
            val board = state.routeBoards.getValue("xx-aurora.transit/schedules/aurora:bus1")
            assertEquals("23:45:00", board.next?.departureTime)
            assertEquals("Harbour", board.next?.headsign)
            assertTrue(board.fromCache)
            assertEquals(1_700_000_000_000L, board.fetchedAtEpochMs)
            assertEquals("Europe/Dublin", board.timeZone)
        }

    @Test
    fun publishedFavouriteStopKeepsDetailCoordinates() =
        runTest {
            val favourites = InMemoryFavouritesRepository()
            favourites.addStop(
                stopId = "xx-aurora.transit/schedules/aurora:college-green",
                name = "College Green",
            )
            val schedule = FakeFavouriteSchedule(stopLat = 53.3444, stopLon = -6.2597)
            val vm =
                FavouritesViewModel(
                    favouritesRepository = favourites,
                    getStopDepartures = GetStopDeparturesUseCase(schedule),
                    getRouteDepartures = GetRouteDeparturesFetchUseCase(schedule),
                    getStopDetail = GetStopDetailFetchUseCase(schedule),
                    clock = Clock.fixed(Instant.parse("2026-12-19T16:00:00Z"), ZoneOffset.UTC),
                )

            val state = vm.state.value as FavouritesUiState.Content
            val coordinate = state.stopCoordinates.getValue("xx-aurora.transit/schedules/aurora:college-green")
            assertEquals(53.3444, coordinate.first, 0.0)
            assertEquals(-6.2597, coordinate.second, 0.0)
        }

    @Test
    fun missingFavouriteStopCoordinatesStayOffTheMap() =
        runTest {
            val favourites = InMemoryFavouritesRepository()
            favourites.addStop(
                stopId = "xx-aurora.transit/schedules/aurora:college-green",
                name = "College Green",
            )
            val schedule = FakeFavouriteSchedule(stopLat = 91.0, stopLon = -6.2597)
            val vm =
                FavouritesViewModel(
                    favouritesRepository = favourites,
                    getStopDepartures = GetStopDeparturesUseCase(schedule),
                    getRouteDepartures = GetRouteDeparturesFetchUseCase(schedule),
                    getStopDetail = GetStopDetailFetchUseCase(schedule),
                    clock = Clock.fixed(Instant.parse("2026-12-19T16:00:00Z"), ZoneOffset.UTC),
                )

            val state = vm.state.value as FavouritesUiState.Content
            assertTrue(state.stopCoordinates.isEmpty())
        }
}

private class FakeFavouriteSchedule(
    private val fail: Boolean = false, // pragma: allowlist secret
    private val stopLat: Double? = null,
    private val stopLon: Double? = null,
) : ScheduleRepository {
    override suspend fun nearbyStops(query: NearbyQuery): Result<ScheduleFetch<NearbyStopsResponse>> =
        Result.failure(UnsupportedOperationException())

    override suspend fun search(
        q: String,
        limit: Int,
        stopOffset: Int,
        routeOffset: Int,
    ): Result<SearchResponse> = Result.failure(UnsupportedOperationException())

    override suspend fun routeDetail(
        providerId: String,
        feedId: String,
        externalId: String,
        serviceDate: String?,
        directionOffset: Int,
        shapeOffset: Int,
        stopOffset: Int,
    ): Result<RouteDetail> = Result.failure(UnsupportedOperationException())

    override suspend fun routeDepartures(
        providerId: String,
        feedId: String,
        externalId: String,
        serviceDate: String?,
    ): Result<RouteDeparturesResponse> = routeDeparturesFetch(providerId, feedId, externalId, serviceDate).map { it.data }

    override suspend fun routeDeparturesFetch(
        providerId: String,
        feedId: String,
        externalId: String,
        serviceDate: String?,
    ): Result<ScheduleFetch<RouteDeparturesResponse>> {
        if (fail) return Result.failure(UnsupportedOperationException("offline"))
        return Result.success(
            ScheduleFetch(
                data =
                    RouteDeparturesResponse(
                        routeId = "xx-aurora.transit/schedules/aurora:bus1",
                        routeShortName = "B1",
                        serviceDate = "2026-12-19",
                        timeZone = "Europe/Dublin",
                        freshness = "SCHEDULED",
                        departures =
                            listOf(
                                ScheduledDeparture(
                                    tripId = "aurora:bus1:sa:out",
                                    routeId = "xx-aurora.transit/schedules/aurora:bus1",
                                    routeShortName = "B1",
                                    headsign = "Harbour",
                                    departureTime = "09:00:00",
                                    departureTimeSeconds = 9 * 3600,
                                    stopSequence = 1,
                                    serviceId = "aurora:saturday",
                                    freshness = "CANCELLED",
                                ),
                                ScheduledDeparture(
                                    tripId = "aurora:bus1:owl:out",
                                    routeId = "xx-aurora.transit/schedules/aurora:bus1",
                                    routeShortName = "B1",
                                    headsign = "Harbour",
                                    departureTime = "23:45:00",
                                    departureTimeSeconds = 23 * 3600 + 45 * 60,
                                    stopSequence = 1,
                                    serviceId = "aurora:saturday",
                                    freshness = "SCHEDULED",
                                ),
                            ),
                    ),
                source = ScheduleDataSource.CACHE,
                fetchedAtEpochMs = 1_700_000_000_000L,
            ),
        )
    }

    override suspend fun tripDetail(
        providerId: String,
        feedId: String,
        externalId: String,
        serviceDate: String?,
        stopOffset: Int,
        shapeOffset: Int,
    ): Result<TripDetail> = Result.failure(UnsupportedOperationException())

    override suspend fun stopDetail(
        providerId: String,
        feedId: String,
        externalId: String,
        routeOffset: Int,
    ): Result<StopDetail> {
        if (fail || stopLat == null || stopLon == null) {
            return Result.failure(UnsupportedOperationException())
        }
        return Result.success(
            StopDetail(
                id = "xx-aurora.transit/schedules/aurora:college-green",
                externalId = "aurora:college-green",
                name = "College Green",
                lat = stopLat,
                lon = stopLon,
                providerId = "xx-aurora.transit",
                feedId = "schedules",
            ),
        )
    }

    override suspend fun stopDepartures(query: DeparturesQuery): Result<ScheduleFetch<StopDeparturesResponse>> {
        if (fail) return Result.failure(UnsupportedOperationException("offline"))
        return Result.success(
            ScheduleFetch(
                data =
                    StopDeparturesResponse(
                        stopId = "xx-aurora.transit/schedules/aurora:college-green",
                        stopName = "College Green",
                        serviceDate = "2026-12-19",
                        timeZone = "Europe/Dublin",
                        freshness = "SCHEDULED",
                        departures =
                            listOf(
                                ScheduledDeparture(
                                    tripId = "aurora:bus1:sa:out",
                                    routeId = "xx-aurora.transit/schedules/aurora:bus1",
                                    routeShortName = "B1",
                                    headsign = "Harbour",
                                    departureTime = "09:00:00",
                                    departureTimeSeconds = 9 * 3600,
                                    stopSequence = 1,
                                    serviceId = "aurora:saturday",
                                    freshness = "CANCELLED",
                                ),
                                ScheduledDeparture(
                                    tripId = "aurora:bus1:owl:out",
                                    routeId = "xx-aurora.transit/schedules/aurora:bus1",
                                    routeShortName = "B1",
                                    headsign = "Harbour",
                                    departureTime = "23:45:00",
                                    departureTimeSeconds = 23 * 3600 + 45 * 60,
                                    stopSequence = 1,
                                    serviceId = "aurora:saturday",
                                    freshness = "SCHEDULED",
                                ),
                            ),
                    ),
                source = ScheduleDataSource.CACHE,
                fetchedAtEpochMs = 1_700_000_000_000L,
            ),
        )
    }
}
