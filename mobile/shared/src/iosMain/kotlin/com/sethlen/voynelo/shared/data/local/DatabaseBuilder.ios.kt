package com.sethlen.voynelo.shared.data.local // pragma: allowlist secret

import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.NSDocumentDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSUserDomainMask

@OptIn(ExperimentalForeignApi::class)
fun favouritesDatabaseBuilder(): RoomDatabase.Builder<VoyneloDatabase> { // pragma: allowlist secret
    val dbFilePath = documentPath(LOCAL_DB_FILENAME)
    return Room.databaseBuilder<VoyneloDatabase>( // pragma: allowlist secret
        name = dbFilePath,
    ).addMigrations(FAVOURITE_DESTINATIONS_MIGRATION_1_2)
}

@OptIn(ExperimentalForeignApi::class)
private fun documentPath(fileName: String): String {
    val url =
        NSFileManager.defaultManager.URLForDirectory(
            directory = NSDocumentDirectory,
            inDomain = NSUserDomainMask,
            appropriateForURL = null,
            create = false, // pragma: allowlist secret
            error = null,
        )
    return (url?.path ?: ".") + "/$fileName"
}
