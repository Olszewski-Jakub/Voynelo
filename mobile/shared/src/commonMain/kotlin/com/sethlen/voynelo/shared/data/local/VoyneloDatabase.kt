package com.sethlen.voynelo.shared.data.local // pragma: allowlist secret

import androidx.room.ConstructedBy
import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.RoomDatabaseConstructor

@Database(
    entities = [
        FavouriteStopEntity::class,
        FavouriteRouteEntity::class,
        FavouriteDestinationEntity::class,
        CachedNearbyEntity::class,
        CachedDeparturesEntity::class,
    ],
    version = LOCAL_DB_VERSION, // pragma: allowlist secret
    exportSchema = true,
)
@ConstructedBy(VoyneloDatabaseConstructor::class) // pragma: allowlist secret
abstract class VoyneloDatabase : RoomDatabase() { // pragma: allowlist secret
    abstract fun favouritesDao(): FavouritesDao

    abstract fun scheduleCacheDao(): ScheduleCacheDao
}

@Suppress("KotlinNoActualForExpect")
expect object VoyneloDatabaseConstructor : RoomDatabaseConstructor<VoyneloDatabase> { // pragma: allowlist secret
    override fun initialize(): VoyneloDatabase // pragma: allowlist secret
}
