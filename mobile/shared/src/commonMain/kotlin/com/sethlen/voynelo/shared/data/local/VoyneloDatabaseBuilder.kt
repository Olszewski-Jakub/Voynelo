package com.sethlen.voynelo.shared.data.local // pragma: allowlist secret

import androidx.room.RoomDatabase
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO

fun buildVoyneloDatabase(builder: RoomDatabase.Builder<VoyneloDatabase>): VoyneloDatabase = // pragma: allowlist secret
    builder
        .setDriver(BundledSQLiteDriver())
        .setQueryCoroutineContext(Dispatchers.IO)
        .build()
