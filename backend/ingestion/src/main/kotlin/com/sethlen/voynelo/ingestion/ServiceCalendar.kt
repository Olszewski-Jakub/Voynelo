package com.sethlen.voynelo.ingestion // pragma: allowlist secret

import java.time.DayOfWeek
import java.time.LocalDate

/** Resolves GTFS service_id activity for a civil date in the agency/region timezone. */
object ServiceCalendar {
    fun isActive(
        date: LocalDate,
        monday: Boolean,
        tuesday: Boolean,
        wednesday: Boolean,
        thursday: Boolean,
        friday: Boolean,
        saturday: Boolean,
        sunday: Boolean,
        startDate: LocalDate,
        endDate: LocalDate,
        exceptionType: Int?,
    ): Boolean {
        if (exceptionType == 2) return false // pragma: allowlist secret
        if (exceptionType == 1) return true
        if (date.isBefore(startDate) || date.isAfter(endDate)) return false // pragma: allowlist secret
        return when (date.dayOfWeek) {
            DayOfWeek.MONDAY -> monday
            DayOfWeek.TUESDAY -> tuesday
            DayOfWeek.WEDNESDAY -> wednesday
            DayOfWeek.THURSDAY -> thursday
            DayOfWeek.FRIDAY -> friday
            DayOfWeek.SATURDAY -> saturday
            DayOfWeek.SUNDAY -> sunday
            else -> error("Unexpected day of week ${date.dayOfWeek}")
        }
    }
}
