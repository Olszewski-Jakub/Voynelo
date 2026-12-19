package com.sethlen.voynelo.realtime // pragma: allowlist secret

import com.google.transit.realtime.GtfsRealtime
import com.sethlen.voynelo.domain.FreshnessState // pragma: allowlist secret
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.format.DateTimeFormatter

/**
 * Parses a GTFS-RT [GtfsRealtime.FeedMessage] from trusted local bytes.
 * Does not invent vehicle positions when GPS is absent.
 */
class GtfsRtFeedParser(
    private val clock: Clock = Clock.systemUTC(),
) {
    fun parse(
        bytes: ByteArray,
        providerId: String,
        feedId: String,
        entityType: String?,
        staticFeedRef: String?,
        sourceUri: String,
        maxAgeSeconds: Int?,
        receivedAt: Instant = clock.instant(),
    ): ParsedRtFeed {
        val message = GtfsRealtime.FeedMessage.parseFrom(bytes)
        val headerTs =
            if (message.header.hasTimestamp() && message.header.timestamp > 0L) {
                Instant.ofEpochSecond(message.header.timestamp)
            } else {
                null
            }
        val freshness = RealtimeFreshnessEvaluator.evaluate(headerTs, maxAgeSeconds, clock)

        val tripUpdates = mutableListOf<TripUpdateObservation>()
        val vehicles = mutableListOf<VehicleObservation>()
        val alerts = mutableListOf<AlertObservation>()

        for (entity in message.entityList) {
            when {
                entity.hasTripUpdate() && accepts(entityType, "trip-update", "trip_update") ->
                    tripUpdates += mapTripUpdate(entity)
                entity.hasVehicle() && accepts(entityType, "vehicle-position", "vehicle_position", "vehicle") ->
                    vehicles += mapVehicle(entity)
                entity.hasAlert() && accepts(entityType, "alert", "service-alert", "service_alert") ->
                    alerts += mapAlert(entity)
            }
        }

        return ParsedRtFeed(
            providerId = providerId,
            feedId = feedId,
            entityType = entityType,
            staticFeedRef = staticFeedRef,
            sourceUri = sourceUri,
            headerTimestamp = headerTs,
            receivedAt = receivedAt,
            maxAgeSeconds = maxAgeSeconds,
            freshness = freshness,
            tripUpdates = tripUpdates,
            vehicles = vehicles,
            alerts = alerts,
        )
    }

    private fun accepts(
        configured: String?,
        vararg aliases: String,
    ): Boolean {
        if (configured.isNullOrBlank()) return true
        val normalized = configured.lowercase().replace('_', '-')
        return aliases.any { it.lowercase().replace('_', '-') == normalized }
    }

    private fun mapTripUpdate(entity: GtfsRealtime.FeedEntity): TripUpdateObservation {
        val tu = entity.tripUpdate
        val trip = tu.trip
        return TripUpdateObservation(
            entityId = entity.id,
            tripExternalId = trip.tripId,
            routeExternalId = trip.routeId.takeIf { it.isNotBlank() },
            startDate = parseStartDate(trip.startDate),
            scheduleRelationship = trip.scheduleRelationship.name,
            stopTimeUpdates =
                tu.stopTimeUpdateList.map { stu ->
                    StopTimeUpdateObservation(
                        stopExternalId = stu.stopId.takeIf { it.isNotBlank() },
                        stopSequence = if (stu.hasStopSequence()) stu.stopSequence else null,
                        arrivalDelaySeconds =
                            if (stu.hasArrival() && stu.arrival.hasDelay()) stu.arrival.delay else null,
                        departureDelaySeconds =
                            if (stu.hasDeparture() && stu.departure.hasDelay()) stu.departure.delay else null,
                        scheduleRelationship =
                            if (stu.hasScheduleRelationship()) stu.scheduleRelationship.name else null,
                    )
                },
            entityTimestamp =
                if (tu.hasTimestamp() && tu.timestamp > 0L) Instant.ofEpochSecond(tu.timestamp) else null,
        )
    }

    private fun mapVehicle(entity: GtfsRealtime.FeedEntity): VehicleObservation {
        val vp = entity.vehicle
        val trip = if (vp.hasTrip()) vp.trip else null
        val position =
            if (vp.hasPosition() &&
                vp.position.hasLatitude() &&
                vp.position.hasLongitude()
            ) {
                VehiclePositionObservation(
                    latitude = vp.position.latitude.toDouble(),
                    longitude = vp.position.longitude.toDouble(),
                )
            } else {
                null
            }
        return VehicleObservation(
            entityId = entity.id,
            tripExternalId = trip?.tripId?.takeIf { it.isNotBlank() },
            routeExternalId = trip?.routeId?.takeIf { it.isNotBlank() },
            startDate = trip?.startDate?.let { parseStartDate(it) },
            vehicleId = if (vp.hasVehicle()) vp.vehicle.id.takeIf { it.isNotBlank() } else null,
            vehicleLabel = if (vp.hasVehicle()) vp.vehicle.label.takeIf { it.isNotBlank() } else null,
            position = position,
            bearing =
                if (vp.hasPosition() && vp.position.hasBearing()) {
                    vp.position.bearing
                } else {
                    null
                },
            currentStopSequence = if (vp.hasCurrentStopSequence()) vp.currentStopSequence else null,
            stopExternalId = vp.stopId.takeIf { it.isNotBlank() },
            currentStatus = if (vp.hasCurrentStatus()) vp.currentStatus.name else null,
            entityTimestamp =
                if (vp.hasTimestamp() && vp.timestamp > 0L) Instant.ofEpochSecond(vp.timestamp) else null,
        )
    }

    private fun mapAlert(entity: GtfsRealtime.FeedEntity): AlertObservation {
        val alert = entity.alert
        val periods =
            alert.activePeriodList.map { period ->
                AlertActivePeriod(
                    start =
                        if (period.hasStart() && period.start > 0L) {
                            Instant.ofEpochSecond(period.start)
                        } else {
                            null
                        },
                    end =
                        if (period.hasEnd() && period.end > 0L) {
                            Instant.ofEpochSecond(period.end)
                        } else {
                            null
                        },
                )
            }
        val period = periods.firstOrNull()
        return AlertObservation(
            entityId = entity.id,
            cause = if (alert.hasCause()) alert.cause.name else null,
            effect = if (alert.hasEffect()) alert.effect.name else null,
            headerText = firstTranslation(alert.headerText),
            descriptionText = firstTranslation(alert.descriptionText),
            informedRouteExternalIds =
                alert.informedEntityList.mapNotNull { it.routeId.takeIf(String::isNotBlank) }.distinct(),
            informedStopExternalIds =
                alert.informedEntityList.mapNotNull { it.stopId.takeIf(String::isNotBlank) }.distinct(),
            activeStart = period?.start,
            activeEnd = period?.end,
            activePeriods = periods,
        )
    }

    private fun firstTranslation(text: GtfsRealtime.TranslatedString?): String? {
        if (text == null || text.translationCount == 0) return null
        return text.getTranslation(0).text.takeIf { it.isNotBlank() }
    }

    private fun parseStartDate(raw: String?): LocalDate? {
        if (raw.isNullOrBlank()) return null
        return LocalDate.parse(raw, START_DATE)
    }

    companion object {
        private val START_DATE = DateTimeFormatter.BASIC_ISO_DATE
    }
}
