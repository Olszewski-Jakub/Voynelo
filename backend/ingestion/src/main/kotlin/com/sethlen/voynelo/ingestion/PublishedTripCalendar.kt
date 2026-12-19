package com.sethlen.voynelo.ingestion // pragma: allowlist secret

import java.time.LocalDate

/**
 * Published schedule calendar used to match a GTFS-RT trip instance to a service date.
 * A null operation result means the trip is not in the published snapshot.
 */
interface PublishedTripCalendar {
    fun currentServiceDate(
        providerId: String,
        feedId: String,
    ): LocalDate

    fun tripOperates(
        providerId: String,
        feedId: String,
        tripExternalId: String,
        serviceDate: LocalDate,
    ): Boolean?
}
