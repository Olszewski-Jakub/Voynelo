package com.sethlen.voynelo.shared // pragma: allowlist secret

import com.sethlen.voynelo.shared.data.EpochClock // pragma: allowlist secret
import com.sethlen.voynelo.shared.data.local.InMemoryFavouritesRepository // pragma: allowlist secret
import com.sethlen.voynelo.shared.data.local.ScheduleCachePolicy // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.ScheduleDataSource // pragma: allowlist secret
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse // pragma: allowlist secret
import kotlin.test.assertNull
import kotlin.test.assertTrue

class FavouritesRepositoryTest {
    private val clock = EpochClock { 1_700_000_000_000L }

    @Test
    fun `add list remove stop favourites locally`() =
        runTest {
            val repo = InMemoryFavouritesRepository(clock)
            repo.addStop(
                stopId = "xx-aurora/transit/aurora:harbour",
                name = "Aurora Harbour",
                providerId = "xx-aurora",
                feedId = "transit",
            )
            val listed = repo.listStops()
            assertEquals(1, listed.size)
            assertEquals("Aurora Harbour", listed.first().name)
            assertTrue(repo.isStopFavourite("xx-aurora/transit/aurora:harbour"))
            repo.removeStop("xx-aurora/transit/aurora:harbour")
            assertFalse(repo.isStopFavourite("xx-aurora/transit/aurora:harbour")) // pragma: allowlist secret
            assertTrue(repo.listStops().isEmpty())
        }

    @Test
    fun `route favourites reorder without server sync`() =
        runTest {
            val repo = InMemoryFavouritesRepository(clock)
            repo.addRoute("xx-aurora/transit/aurora:bus1", shortName = "B1", longName = "Harbour Loop")
            repo.addRoute("xx-aurora/transit/aurora:tram1", shortName = "T1", longName = "Quay Line")
            repo.reorderRoutes(
                listOf("xx-aurora/transit/aurora:tram1", "xx-aurora/transit/aurora:bus1"),
            )
            assertEquals(
                listOf("xx-aurora/transit/aurora:tram1", "xx-aurora/transit/aurora:bus1"),
                repo.listRoutes().map { it.routeId },
            )
            val observed = repo.observeRoutes().first()
            assertEquals("T1", observed.first().shortName)
        }

    @Test
    fun `destination favourites reorder without server sync`() =
        runTest {
            val repo = InMemoryFavouritesRepository(clock)
            repo.addDestination(
                destinationId = "xx-aurora/transit/aurora:harbour",
                name = "Aurora Harbour",
                stopId = "xx-aurora/transit/aurora:harbour",
                lat = 53.34750,
                lon = -6.25000,
            )
            repo.addDestination(
                destinationId = "xx-aurora/transit/aurora:college-green",
                name = "Aurora College Green",
                stopId = "xx-aurora/transit/aurora:college-green",
                lat = 53.34440,
                lon = -6.25970,
            )
            repo.reorderDestinations(
                listOf(
                    "xx-aurora/transit/aurora:college-green",
                    "xx-aurora/transit/aurora:harbour",
                ),
            )
            assertEquals(
                listOf(
                    "xx-aurora/transit/aurora:college-green",
                    "xx-aurora/transit/aurora:harbour",
                ),
                repo.listDestinations().map { it.destinationId },
            )
            assertTrue(repo.isDestinationFavourite("xx-aurora/transit/aurora:harbour"))
            repo.removeDestination("xx-aurora/transit/aurora:harbour")
            assertFalse(repo.isDestinationFavourite("xx-aurora/transit/aurora:harbour")) // pragma: allowlist secret
        }

    @Test
    fun `observeStops emits after add`() =
        runTest {
            val repo = InMemoryFavouritesRepository(clock)
            repo.addStop("s1", "Stop One")
            assertEquals(listOf("s1"), repo.observeStops().first().map { it.stopId })
        }

    @Test
    fun `toggle stop favourite add then remove locally`() =
        runTest {
            val repo = InMemoryFavouritesRepository(clock)
            val stopId = "xx-aurora/transit/aurora:harbour"
            // Mirrors FavouritesIosFacade.toggleStop — local only, no server.
            if (!repo.isStopFavourite(stopId)) {
                repo.addStop(stopId, "Aurora Harbour")
            }
            assertTrue(repo.isStopFavourite(stopId))
            if (repo.isStopFavourite(stopId)) {
                repo.removeStop(stopId)
            }
            assertFalse(repo.isStopFavourite(stopId)) // pragma: allowlist secret
            assertTrue(repo.listStops().isEmpty())
        }

    @Test
    fun `cache policy marks soft ttl as cache and hard as stale`() {
        val policy =
            ScheduleCachePolicy(
                nearbySoftTtlMs = 1_000,
                nearbyHardTtlMs = 5_000,
                departuresSoftTtlMs = 500,
                departuresHardTtlMs = 2_000,
            )
        val fetched = 1_000L
        assertEquals(ScheduleDataSource.CACHE, policy.classifyNearby(fetched, fetched + 500))
        assertEquals(ScheduleDataSource.STALE, policy.classifyNearby(fetched, fetched + 3_000))
        assertNull(policy.classifyNearby(fetched, fetched + 6_000))
        assertEquals(ScheduleDataSource.CACHE, policy.classifyDepartures(fetched, fetched + 100))
        assertEquals(ScheduleDataSource.STALE, policy.classifyDepartures(fetched, fetched + 1_000))
        assertNull(policy.classifyDepartures(fetched, fetched + 3_000))
    }

    @Test
    fun `cache policy never invents data on clock skew`() {
        assertEquals(
            ScheduleDataSource.CACHE,
            ScheduleCachePolicy.classify(
                fetchedAtEpochMs = 2_000,
                nowEpochMs = 1_000,
                softTtlMs = 100,
                hardTtlMs = 200,
            ),
        )
    }
}
