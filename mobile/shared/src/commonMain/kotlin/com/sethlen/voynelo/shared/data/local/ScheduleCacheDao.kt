package com.sethlen.voynelo.shared.data.local // pragma: allowlist secret

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface ScheduleCacheDao {
    @Query("SELECT * FROM cached_nearby WHERE queryKey = :queryKey LIMIT 1")
    suspend fun getNearby(queryKey: String): CachedNearbyEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putNearby(entity: CachedNearbyEntity)

    @Query("SELECT * FROM cached_departures WHERE queryKey = :queryKey LIMIT 1")
    suspend fun getDepartures(queryKey: String): CachedDeparturesEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putDepartures(entity: CachedDeparturesEntity)

    @Query("DELETE FROM cached_nearby")
    suspend fun clearNearby()

    @Query("DELETE FROM cached_departures")
    suspend fun clearDepartures()
}
