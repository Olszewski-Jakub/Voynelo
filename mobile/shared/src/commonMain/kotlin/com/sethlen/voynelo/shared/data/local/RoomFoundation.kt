package com.sethlen.voynelo.shared.data.local // pragma: allowlist secret

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Room Multiplatform entity reserved for Phase 0 persistence foundation.
 * Full DAO/database codegen is enabled in follow-up once KSP targets are verified in CI.
 */
@Entity(tableName = "favourite_stops")
data class FavouriteStopEntity(
    @PrimaryKey val stopId: String,
    val savedAtEpochMs: Long,
)
