package com.sethlen.voynelo.ui // pragma: allowlist secret

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.sethlen.voynelo.R // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.ScheduledDeparture // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.publishedPlatformLabel // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.publishedOvernightPlanned // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.publishedFreshnessLabel // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.publishedModeLabel // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.departureBoardTimeLabel // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.departureCountdownLabel // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.departureCountdownMinutes // pragma: allowlist secret
import com.sethlen.voynelo.ui.search.SearchStopNext // pragma: allowlist secret
import com.sethlen.voynelo.ui.scheduleCopy // pragma: allowlist secret

@Composable
fun searchNextDepartureLine(state: SearchStopNext?): String? {
    return when (state) {
        null -> null
        SearchStopNext.Loading -> stringResource(R.string.search_next_loading)
        SearchStopNext.Unavailable -> stringResource(R.string.search_next_unavailable)
        is SearchStopNext.Ready -> {
            val next = state.next ?: return stringResource(R.string.nearby_no_remaining)
            val route = next.routeShortName?.takeIf { it.isNotBlank() } ?: next.routeId.substringAfterLast('/')
            val headsign = next.headsign?.takeIf { it.isNotBlank() } ?: next.stopHeadsign?.takeIf { it.isNotBlank() }
            val routeLabel = listOfNotNull(route, publishedModeLabel(next.mode, scheduleCopy()), headsign).joinToString(" · ")
            val clock =
                departureBoardTimeLabel(
                    departureTime = next.departureTime,
                    scheduledDepartureTime = next.scheduledDepartureTime,
                    delaySeconds = next.delaySeconds,
                    freshness = next.freshness,
                    copy = scheduleCopy(),
                )
            val countdown =
                departureCountdownLabel(
                    departureCountdownMinutes(
                        freshness = next.freshness,
                        plannedDepartureAt = next.plannedDepartureAt,
                        estimatedDepartureAt = next.estimatedDepartureAt,
                        nowEpochMs = System.currentTimeMillis(),
                    ),
                    scheduleCopy(),
                )
            val time = if (countdown == null) clock else "$countdown · $clock"
            stringResource(R.string.search_next_departure, routeLabel, time, publishedFreshnessLabel(next.freshness, scheduleCopy()))
        }
    }
}

@Composable
fun stopDepartureLine(state: SearchStopNext?, serviceDate: String?): String? {
    val dated = serviceDate?.trim()?.takeIf { it.isNotEmpty() } ?: return searchNextDepartureLine(state)
    return when (state) {
        null -> null
        SearchStopNext.Loading -> stringResource(R.string.stop_dated_loading, dated)
        SearchStopNext.Unavailable -> stringResource(R.string.stop_dated_unavailable, dated)
        is SearchStopNext.Ready -> {
            val next = state.next ?: return stringResource(R.string.stop_dated_none, dated)
            val route = next.routeShortName?.takeIf { it.isNotBlank() } ?: next.routeId.substringAfterLast('/')
            val headsign = next.headsign?.takeIf { it.isNotBlank() } ?: next.stopHeadsign?.takeIf { it.isNotBlank() }
            val routeLabel = listOfNotNull(route, publishedModeLabel(next.mode, scheduleCopy()), headsign).joinToString(" · ")
            val clock =
                departureBoardTimeLabel(
                    departureTime = next.departureTime,
                    scheduledDepartureTime = next.scheduledDepartureTime,
                    delaySeconds = next.delaySeconds,
                    freshness = next.freshness,
                    copy = scheduleCopy(),
                )
            val countdown =
                departureCountdownLabel(
                    departureCountdownMinutes(
                        freshness = next.freshness,
                        plannedDepartureAt = next.plannedDepartureAt,
                        estimatedDepartureAt = next.estimatedDepartureAt,
                        nowEpochMs = System.currentTimeMillis(),
                    ),
                    scheduleCopy(),
                )
            val time = if (countdown == null) clock else "$countdown · $clock"
            stringResource(R.string.stop_dated_departure, dated, routeLabel, time, publishedFreshnessLabel(next.freshness, scheduleCopy()))
        }
    }
}

@Composable
fun searchRouteNextDepartureLine(state: SearchStopNext?): String? {
    return when (state) {
        null -> null
        SearchStopNext.Loading -> stringResource(R.string.search_route_next_loading)
        SearchStopNext.Unavailable -> stringResource(R.string.search_route_next_unavailable)
        is SearchStopNext.Ready -> {
            val next = state.next ?: return stringResource(R.string.nearby_no_remaining)
            val stop = next.stopName?.takeIf { it.isNotBlank() } ?: next.stopId?.takeIf { it.isNotBlank() }
            val headsign = next.headsign?.takeIf { it.isNotBlank() } ?: next.stopHeadsign?.takeIf { it.isNotBlank() }
            val from = listOfNotNull(stop, publishedModeLabel(next.mode, scheduleCopy()), headsign).joinToString(" · ").ifBlank { next.routeId.substringAfterLast('/') }
            val clock =
                departureBoardTimeLabel(
                    departureTime = next.departureTime,
                    scheduledDepartureTime = next.scheduledDepartureTime,
                    delaySeconds = next.delaySeconds,
                    freshness = next.freshness,
                    copy = scheduleCopy(),
                )
            val countdown =
                departureCountdownLabel(
                    departureCountdownMinutes(
                        freshness = next.freshness,
                        plannedDepartureAt = next.plannedDepartureAt,
                        estimatedDepartureAt = next.estimatedDepartureAt,
                        nowEpochMs = System.currentTimeMillis(),
                    ),
                    scheduleCopy(),
                )
            val time = if (countdown == null) clock else "$countdown · $clock"
            val line = stringResource(R.string.search_route_next_departure, from, time, publishedFreshnessLabel(next.freshness, scheduleCopy()))
            val platform = publishedPlatformLabel(next.platformCode, scheduleCopy())
            if (platform == null) line else "$line · $platform"
        }
    }
}

@Composable
fun stopRouteDepartureLine(
    state: SearchStopNext?,
    departure: ScheduledDeparture?,
    serviceDate: String?,
    boardComplete: Boolean,
): String? {
    val dated = serviceDate?.trim()?.takeIf { it.isNotEmpty() }
    return when (state) {
        null -> null
        SearchStopNext.Loading ->
            if (dated == null) {
                stringResource(R.string.search_next_loading)
            } else {
                stringResource(R.string.stop_dated_loading, dated)
            }
        SearchStopNext.Unavailable ->
            if (dated == null) {
                stringResource(R.string.search_next_unavailable)
            } else {
                stringResource(R.string.stop_dated_unavailable, dated)
            }
        is SearchStopNext.Ready -> {
            val next = departure
            if (next == null) {
                return if (!boardComplete) {
                    stringResource(R.string.stop_route_next_unlisted)
                } else if (dated == null) {
                    stringResource(R.string.nearby_no_remaining)
                } else {
                    stringResource(R.string.stop_dated_none, dated)
                }
            }
            val headsign = next.headsign?.takeIf { it.isNotBlank() } ?: next.stopHeadsign?.takeIf { it.isNotBlank() }
            val clock =
                departureBoardTimeLabel(
                    departureTime = next.departureTime,
                    scheduledDepartureTime = next.scheduledDepartureTime,
                    delaySeconds = next.delaySeconds,
                    freshness = next.freshness,
                    copy = scheduleCopy(),
                )
            val countdown =
                departureCountdownLabel(
                    departureCountdownMinutes(
                        freshness = next.freshness,
                        plannedDepartureAt = next.plannedDepartureAt,
                        estimatedDepartureAt = next.estimatedDepartureAt,
                        nowEpochMs = System.currentTimeMillis(),
                    ),
                    scheduleCopy(),
                )
            val time = if (countdown == null) clock else "$countdown · $clock"
            val mode = publishedModeLabel(next.mode, scheduleCopy())
            val detail = listOfNotNull(time, mode, headsign).joinToString(" · ")
            if (dated == null) {
                stringResource(R.string.stop_route_next_departure, detail, publishedFreshnessLabel(next.freshness, scheduleCopy()))
            } else {
                stringResource(R.string.stop_route_dated_departure, dated, detail, publishedFreshnessLabel(next.freshness, scheduleCopy()))
            }
        }
    }
}

fun departureOvernightPlanned(departure: ScheduledDeparture?): String? =
    publishedOvernightPlanned(departure?.departureTime, departure?.plannedDepartureAt)

fun searchNextOvernightPlanned(state: SearchStopNext?): String? =
    departureOvernightPlanned((state as? SearchStopNext.Ready)?.next)

