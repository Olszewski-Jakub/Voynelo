package com.sethlen.voynelo.shared.data.local // pragma: allowlist secret

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "cached_nearby")
data class CachedNearbyEntity(
    @PrimaryKey val queryKey: String,
    val payloadJson: String,
    val fetchedAtEpochMs: Long,
)

@Entity(tableName = "cached_departures")
data class CachedDeparturesEntity(
    @PrimaryKey val queryKey: String,
    val payloadJson: String,
    val fetchedAtEpochMs: Long,
)
