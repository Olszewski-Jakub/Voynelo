package com.sethlen.voynelo.shared.data.local // pragma: allowlist secret

import com.sethlen.voynelo.shared.data.EpochClock // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.FavouriteRoute // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.FavouriteStop // pragma: allowlist secret
import com.sethlen.voynelo.shared.data.platformEpochClock // pragma: allowlist secret
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

interface FavouritesRepository {
    fun observeStops(): Flow<List<FavouriteStop>>

    fun observeRoutes(): Flow<List<FavouriteRoute>>

    suspend fun listStops(): List<FavouriteStop>

    suspend fun listRoutes(): List<FavouriteRoute>

    suspend fun addStop(
        stopId: String,
        name: String,
        providerId: String? = null,
        feedId: String? = null,
    )

    suspend fun removeStop(stopId: String)

    suspend fun addRoute(
        routeId: String,
        shortName: String? = null,
        longName: String? = null,
        providerId: String? = null,
        feedId: String? = null,
    )

    suspend fun removeRoute(routeId: String)

    suspend fun reorderStops(orderedIds: List<String>)

    suspend fun reorderRoutes(orderedIds: List<String>)

    suspend fun isStopFavourite(stopId: String): Boolean

    suspend fun isRouteFavourite(routeId: String): Boolean
}

class RoomFavouritesRepository(
    private val dao: FavouritesDao,
    private val clock: EpochClock = platformEpochClock(),
) : FavouritesRepository {
    override fun observeStops(): Flow<List<FavouriteStop>> =
        dao.observeStops().map { rows -> rows.map { it.toDomain() } }

    override fun observeRoutes(): Flow<List<FavouriteRoute>> =
        dao.observeRoutes().map { rows -> rows.map { it.toDomain() } }

    override suspend fun listStops(): List<FavouriteStop> = dao.listStops().map { it.toDomain() }

    override suspend fun listRoutes(): List<FavouriteRoute> = dao.listRoutes().map { it.toDomain() }

    override suspend fun addStop(
        stopId: String,
        name: String,
        providerId: String?,
        feedId: String?,
    ) {
        val sort = dao.maxStopSortOrder() + 1
        dao.upsertStop(
            FavouriteStopEntity(
                stopId = stopId,
                name = name,
                providerId = providerId,
                feedId = feedId,
                sortOrder = sort,
                savedAtEpochMs = clock.now(),
            ),
        )
    }

    override suspend fun removeStop(stopId: String) {
        dao.deleteStop(stopId)
    }

    override suspend fun addRoute(
        routeId: String,
        shortName: String?,
        longName: String?,
        providerId: String?,
        feedId: String?,
    ) {
        val sort = dao.maxRouteSortOrder() + 1
        dao.upsertRoute(
            FavouriteRouteEntity(
                routeId = routeId,
                shortName = shortName,
                longName = longName,
                providerId = providerId,
                feedId = feedId,
                sortOrder = sort,
                savedAtEpochMs = clock.now(),
            ),
        )
    }

    override suspend fun removeRoute(routeId: String) {
        dao.deleteRoute(routeId)
    }

    override suspend fun reorderStops(orderedIds: List<String>) {
        dao.reorderStopsByIds(orderedIds)
    }

    override suspend fun reorderRoutes(orderedIds: List<String>) {
        dao.reorderRoutesByIds(orderedIds)
    }

    override suspend fun isStopFavourite(stopId: String): Boolean = dao.isStopFavourite(stopId)

    override suspend fun isRouteFavourite(routeId: String): Boolean = dao.isRouteFavourite(routeId)
}

/**
 * Synthetic / test store mirroring the Room favourites schema.
 * Privacy-first: process-local only, never uploaded.
 */
class InMemoryFavouritesRepository(
    private val clock: EpochClock = platformEpochClock(),
) : FavouritesRepository {
    private val mutex = Mutex()
    private val stops = MutableStateFlow<List<FavouriteStopEntity>>(emptyList())
    private val routes = MutableStateFlow<List<FavouriteRouteEntity>>(emptyList())

    override fun observeStops(): Flow<List<FavouriteStop>> =
        stops.map { rows -> rows.sortedWith(compareBy({ it.sortOrder }, { it.savedAtEpochMs })).map { it.toDomain() } }

    override fun observeRoutes(): Flow<List<FavouriteRoute>> =
        routes.map { rows -> rows.sortedWith(compareBy({ it.sortOrder }, { it.savedAtEpochMs })).map { it.toDomain() } }

    override suspend fun listStops(): List<FavouriteStop> =
        mutex.withLock {
            stops.value.sortedWith(compareBy({ it.sortOrder }, { it.savedAtEpochMs })).map { it.toDomain() }
        }

    override suspend fun listRoutes(): List<FavouriteRoute> =
        mutex.withLock {
            routes.value.sortedWith(compareBy({ it.sortOrder }, { it.savedAtEpochMs })).map { it.toDomain() }
        }

    override suspend fun addStop(
        stopId: String,
        name: String,
        providerId: String?,
        feedId: String?,
    ) {
        mutex.withLock {
            val without = stops.value.filterNot { it.stopId == stopId }
            val sort = (without.maxOfOrNull { it.sortOrder } ?: -1) + 1
            stops.value =
                without +
                    FavouriteStopEntity(
                        stopId = stopId,
                        name = name,
                        providerId = providerId,
                        feedId = feedId,
                        sortOrder = sort,
                        savedAtEpochMs = clock.now(),
                    )
        }
    }

    override suspend fun removeStop(stopId: String) {
        mutex.withLock {
            stops.value = stops.value.filterNot { it.stopId == stopId }
        }
    }

    override suspend fun addRoute(
        routeId: String,
        shortName: String?,
        longName: String?,
        providerId: String?,
        feedId: String?,
    ) {
        mutex.withLock {
            val without = routes.value.filterNot { it.routeId == routeId }
            val sort = (without.maxOfOrNull { it.sortOrder } ?: -1) + 1
            routes.value =
                without +
                    FavouriteRouteEntity(
                        routeId = routeId,
                        shortName = shortName,
                        longName = longName,
                        providerId = providerId,
                        feedId = feedId,
                        sortOrder = sort,
                        savedAtEpochMs = clock.now(),
                    )
        }
    }

    override suspend fun removeRoute(routeId: String) {
        mutex.withLock {
            routes.value = routes.value.filterNot { it.routeId == routeId }
        }
    }

    override suspend fun reorderStops(orderedIds: List<String>) {
        mutex.withLock {
            val byId = stops.value.associateBy { it.stopId }
            stops.value =
                orderedIds.mapIndexedNotNull { index, id ->
                    byId[id]?.copy(sortOrder = index)
                }
        }
    }

    override suspend fun reorderRoutes(orderedIds: List<String>) {
        mutex.withLock {
            val byId = routes.value.associateBy { it.routeId }
            routes.value =
                orderedIds.mapIndexedNotNull { index, id ->
                    byId[id]?.copy(sortOrder = index)
                }
        }
    }

    override suspend fun isStopFavourite(stopId: String): Boolean =
        mutex.withLock { stops.value.any { it.stopId == stopId } }

    override suspend fun isRouteFavourite(routeId: String): Boolean =
        mutex.withLock { routes.value.any { it.routeId == routeId } }
}

internal fun FavouriteStopEntity.toDomain() =
    FavouriteStop(
        stopId = stopId,
        name = name,
        providerId = providerId,
        feedId = feedId,
        sortOrder = sortOrder,
        savedAtEpochMs = savedAtEpochMs,
    )

internal fun FavouriteRouteEntity.toDomain() =
    FavouriteRoute(
        routeId = routeId,
        shortName = shortName,
        longName = longName,
        providerId = providerId,
        feedId = feedId,
        sortOrder = sortOrder,
        savedAtEpochMs = savedAtEpochMs,
    )
