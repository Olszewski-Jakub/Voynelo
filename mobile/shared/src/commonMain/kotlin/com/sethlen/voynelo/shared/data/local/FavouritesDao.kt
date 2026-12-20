package com.sethlen.voynelo.shared.data.local // pragma: allowlist secret

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface FavouritesDao {
    @Query("SELECT * FROM favourite_stops ORDER BY sortOrder ASC, savedAtEpochMs ASC")
    fun observeStops(): Flow<List<FavouriteStopEntity>>

    @Query("SELECT * FROM favourite_routes ORDER BY sortOrder ASC, savedAtEpochMs ASC")
    fun observeRoutes(): Flow<List<FavouriteRouteEntity>>

    @Query("SELECT * FROM favourite_destinations ORDER BY sortOrder ASC, savedAtEpochMs ASC")
    fun observeDestinations(): Flow<List<FavouriteDestinationEntity>>

    @Query("SELECT * FROM favourite_stops ORDER BY sortOrder ASC, savedAtEpochMs ASC")
    suspend fun listStops(): List<FavouriteStopEntity>

    @Query("SELECT * FROM favourite_routes ORDER BY sortOrder ASC, savedAtEpochMs ASC")
    suspend fun listRoutes(): List<FavouriteRouteEntity>

    @Query("SELECT * FROM favourite_destinations ORDER BY sortOrder ASC, savedAtEpochMs ASC")
    suspend fun listDestinations(): List<FavouriteDestinationEntity>

    @Query("SELECT EXISTS(SELECT 1 FROM favourite_stops WHERE stopId = :stopId)")
    suspend fun isStopFavourite(stopId: String): Boolean

    @Query("SELECT EXISTS(SELECT 1 FROM favourite_routes WHERE routeId = :routeId)")
    suspend fun isRouteFavourite(routeId: String): Boolean

    @Query("SELECT EXISTS(SELECT 1 FROM favourite_destinations WHERE destinationId = :destinationId)")
    suspend fun isDestinationFavourite(destinationId: String): Boolean

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertStop(entity: FavouriteStopEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRoute(entity: FavouriteRouteEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDestination(entity: FavouriteDestinationEntity)

    @Query("DELETE FROM favourite_stops WHERE stopId = :stopId")
    suspend fun deleteStop(stopId: String)

    @Query("DELETE FROM favourite_routes WHERE routeId = :routeId")
    suspend fun deleteRoute(routeId: String)

    @Query("DELETE FROM favourite_destinations WHERE destinationId = :destinationId")
    suspend fun deleteDestination(destinationId: String)

    @Update
    suspend fun updateStops(entities: List<FavouriteStopEntity>)

    @Update
    suspend fun updateRoutes(entities: List<FavouriteRouteEntity>)

    @Update
    suspend fun updateDestinations(entities: List<FavouriteDestinationEntity>)

    @Query("SELECT COALESCE(MAX(sortOrder), -1) FROM favourite_stops")
    suspend fun maxStopSortOrder(): Int

    @Query("SELECT COALESCE(MAX(sortOrder), -1) FROM favourite_routes")
    suspend fun maxRouteSortOrder(): Int

    @Query("SELECT COALESCE(MAX(sortOrder), -1) FROM favourite_destinations")
    suspend fun maxDestinationSortOrder(): Int

    @Transaction
    suspend fun reorderStopsByIds(orderedIds: List<String>) {
        val existing = listStops().associateBy { it.stopId }
        val updated =
            orderedIds.mapIndexedNotNull { index, id ->
                existing[id]?.copy(sortOrder = index)
            }
        if (updated.isNotEmpty()) {
            updateStops(updated)
        }
    }

    @Transaction
    suspend fun reorderRoutesByIds(orderedIds: List<String>) {
        val existing = listRoutes().associateBy { it.routeId }
        val updated =
            orderedIds.mapIndexedNotNull { index, id ->
                existing[id]?.copy(sortOrder = index)
            }
        if (updated.isNotEmpty()) {
            updateRoutes(updated)
        }
    }

    @Transaction
    suspend fun reorderDestinationsByIds(orderedIds: List<String>) {
        val existing = listDestinations().associateBy { it.destinationId }
        val updated =
            orderedIds.mapIndexedNotNull { index, id ->
                existing[id]?.copy(sortOrder = index)
            }
        if (updated.isNotEmpty()) {
            updateDestinations(updated)
        }
    }
}
