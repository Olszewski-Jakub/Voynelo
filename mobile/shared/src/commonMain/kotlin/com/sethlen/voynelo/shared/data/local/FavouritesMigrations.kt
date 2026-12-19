package com.sethlen.voynelo.shared.data.local // pragma: allowlist secret

import androidx.room.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

/** Adds local destination favourites without dropping existing stop/route favourites. */
val FAVOURITE_DESTINATIONS_MIGRATION_1_2 =
    object : Migration(1, 2) {
        override fun migrate(connection: SQLiteConnection) {
            connection.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `favourite_destinations` (
                  `destinationId` TEXT NOT NULL,
                  `name` TEXT NOT NULL,
                  `stopId` TEXT,
                  `lat` REAL,
                  `lon` REAL,
                  `sortOrder` INTEGER NOT NULL,
                  `savedAtEpochMs` INTEGER NOT NULL,
                  PRIMARY KEY(`destinationId`)
                )
                """.trimIndent(),
            )
        }
    }
