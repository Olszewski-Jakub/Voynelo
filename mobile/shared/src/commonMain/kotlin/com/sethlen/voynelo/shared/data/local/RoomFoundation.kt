package com.sethlen.voynelo.shared.data.local // pragma: allowlist secret

import androidx.room.Entity
import androidx.room.PrimaryKey

/** Room schema version for favourites + schedule cache. */
const val LOCAL_DB_VERSION = 2 // pragma: allowlist secret

const val LOCAL_DB_FILENAME = "local_transit.db" // pragma: allowlist secret

@Entity(tableName = "favourite_stops")
data class FavouriteStopEntity(
    @PrimaryKey val stopId: String,
    val name: String,
    val providerId: String? = null,
    val feedId: String? = null,
    val sortOrder: Int = 0,
    val savedAtEpochMs: Long,
)

@Entity(tableName = "favourite_routes")
data class FavouriteRouteEntity(
    @PrimaryKey val routeId: String,
    val shortName: String? = null,
    val longName: String? = null,
    val providerId: String? = null,
    val feedId: String? = null,
    val sortOrder: Int = 0,
    val savedAtEpochMs: Long,
)

@Entity(tableName = "favourite_destinations")
data class FavouriteDestinationEntity(
    @PrimaryKey val destinationId: String,
    val name: String,
    val stopId: String? = null,
    val lat: Double? = null,
    val lon: Double? = null,
    val sortOrder: Int = 0,
    val savedAtEpochMs: Long,
)
