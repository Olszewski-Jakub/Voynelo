package com.sethlen.voynelo.shared.data.local // pragma: allowlist secret

import android.content.Context
import androidx.room.Room
import androidx.room.RoomDatabase

fun favouritesDatabaseBuilder(context: Context): RoomDatabase.Builder<VoyneloDatabase> { // pragma: allowlist secret
    val appContext = context.applicationContext
    val dbFile = appContext.getDatabasePath(LOCAL_DB_FILENAME)
    return Room.databaseBuilder(
        context = appContext,
        name = dbFile.absolutePath,
    ) {
        VoyneloDatabaseConstructor.initialize() // pragma: allowlist secret
    }.addMigrations(FAVOURITE_DESTINATIONS_MIGRATION_1_2)
}

fun inMemoryVoyneloDatabaseBuilder(context: Context): RoomDatabase.Builder<VoyneloDatabase> = // pragma: allowlist secret
    Room.inMemoryDatabaseBuilder(context.applicationContext) {
        VoyneloDatabaseConstructor.initialize() // pragma: allowlist secret
    }
