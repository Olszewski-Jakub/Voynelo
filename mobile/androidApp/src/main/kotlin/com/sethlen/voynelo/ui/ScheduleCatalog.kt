package com.sethlen.voynelo.ui // pragma: allowlist secret

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.sethlen.voynelo.shared.domain.ScheduleCopy // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.extractPublishedErrorMessage as sharedExtractPublishedErrorMessage // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.userFacingHttpDetail // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.userFacingNetworkDetail // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.userFacingParseDetail // pragma: allowlist secret
import com.sethlen.voynelo.R // pragma: allowlist secret
import java.util.Locale

@Composable
fun scheduleCopy(): ScheduleCopy {
    val inMinutes = stringResource(R.string.nearby_in_minutes)
    val cancelledScheduled = stringResource(R.string.departure_cancelled_scheduled)
    val scheduled = stringResource(R.string.departure_scheduled)
    val delayMinutes = stringResource(R.string.delay_minutes)
    val delayMinutesSeconds = stringResource(R.string.delay_minutes_seconds)
    val delaySeconds = stringResource(R.string.delay_seconds)
    val planned = stringResource(R.string.planned_named)
    val estimated = stringResource(R.string.estimated_named)
    val plannedEstimated = stringResource(R.string.planned_estimated)
    val platform = stringResource(R.string.platform_named)
    val stopCode = stringResource(R.string.stop_code_value)
    val stopHeadsign = stringResource(R.string.stop_headsign_value)
    val blockId = stringResource(R.string.block_id_value)
    val wheelchairAccessible = stringResource(R.string.wheelchair_accessible)
    val wheelchairNotAccessible = stringResource(R.string.wheelchair_not_accessible)
    val bikesAllowed = stringResource(R.string.bikes_allowed)
    val bikesNotAllowed = stringResource(R.string.bikes_not_allowed)
    val provenance = stringResource(R.string.provenance_named)
    val cacheFetched = stringResource(R.string.cache_fetched_at)
    return ScheduleCopy(
        noRemainingDeparture = stringResource(R.string.nearby_no_remaining),
        due = stringResource(R.string.nearby_due),
        inOneMinute = stringResource(R.string.nearby_in_one_min),
        inMinutes = { count -> String.format(Locale.US, inMinutes, count) },
        cancelledWord = stringResource(R.string.nearby_cancelled_word),
        freshnessScheduled = stringResource(R.string.freshness_scheduled),
        freshnessLiveOperator = stringResource(R.string.freshness_live_operator),
        freshnessPredicted = stringResource(R.string.freshness_predicted),
        freshnessStale = stringResource(R.string.freshness_stale),
        freshnessUnknown = stringResource(R.string.freshness_unknown),
        freshnessCancelled = stringResource(R.string.freshness_cancelled),
        modeTram = stringResource(R.string.mode_tram),
        modeSubway = stringResource(R.string.mode_subway),
        modeRail = stringResource(R.string.mode_rail),
        modeBus = stringResource(R.string.mode_bus),
        modeFerry = stringResource(R.string.mode_ferry),
        modeCableTram = stringResource(R.string.mode_cable_tram),
        modeAerialLift = stringResource(R.string.mode_aerial_lift),
        modeFunicular = stringResource(R.string.mode_funicular),
        modeTrolleybus = stringResource(R.string.mode_trolleybus),
        modeMonorail = stringResource(R.string.mode_monorail),
        modeCoach = stringResource(R.string.mode_coach),
        modeWalk = stringResource(R.string.mode_walk),
        causeUnknown = stringResource(R.string.cause_unknown),
        causeOther = stringResource(R.string.cause_other),
        causeTechnical = stringResource(R.string.cause_technical),
        causeStrike = stringResource(R.string.cause_strike),
        causeDemonstration = stringResource(R.string.cause_demonstration),
        causeAccident = stringResource(R.string.cause_accident),
        causeHoliday = stringResource(R.string.cause_holiday),
        causeWeather = stringResource(R.string.cause_weather),
        causeMaintenance = stringResource(R.string.cause_maintenance),
        causeConstruction = stringResource(R.string.cause_construction),
        causePolice = stringResource(R.string.cause_police),
        causeMedical = stringResource(R.string.cause_medical),
        effectNoService = stringResource(R.string.effect_no_service),
        effectReduced = stringResource(R.string.effect_reduced),
        effectDelays = stringResource(R.string.effect_delays),
        effectDetour = stringResource(R.string.effect_detour),
        effectAdditional = stringResource(R.string.effect_additional),
        effectModified = stringResource(R.string.effect_modified),
        effectOther = stringResource(R.string.effect_other),
        effectUnknown = stringResource(R.string.effect_unknown),
        effectStopMoved = stringResource(R.string.effect_stop_moved),
        effectNone = stringResource(R.string.effect_none),
        effectAccessibility = stringResource(R.string.effect_accessibility),
        statusIncoming = stringResource(R.string.status_incoming),
        statusStopped = stringResource(R.string.status_stopped),
        statusInTransit = stringResource(R.string.status_in_transit),
        cancelledScheduled = { time -> String.format(Locale.US, cancelledScheduled, time) },
        scheduled = { time -> String.format(Locale.US, scheduled, time) },
        delayOneMinute = stringResource(R.string.delay_one_minute),
        delayMinutes = { count -> String.format(Locale.US, delayMinutes, count) },
        delayMinutesSeconds = { minutes, seconds -> String.format(Locale.US, delayMinutesSeconds, minutes, seconds) },
        delaySeconds = { seconds -> String.format(Locale.US, delaySeconds, seconds) },
        planned = { instant -> String.format(Locale.US, planned, instant) },
        estimated = { instant -> String.format(Locale.US, estimated, instant) },
        plannedEstimated = { plannedAt, estimatedAt -> String.format(Locale.US, plannedEstimated, plannedAt, estimatedAt) },
        platform = { code -> String.format(Locale.US, platform, code) },
        stopCode = { code -> String.format(Locale.US, stopCode, code) },
        stopHeadsign = { value -> String.format(Locale.US, stopHeadsign, value) },
        blockId = { value -> String.format(Locale.US, blockId, value) },
        timepointApproximate = stringResource(R.string.timepoint_approximate),
        wheelchairAccessible = wheelchairAccessible,
        wheelchairNotAccessible = wheelchairNotAccessible,
        bikesAllowed = bikesAllowed,
        bikesNotAllowed = bikesNotAllowed,
        serviceAdded = stringResource(R.string.service_added),
        serviceRemoved = stringResource(R.string.service_removed),
        pickupNone = stringResource(R.string.pickup_none),
        pickupPhone = stringResource(R.string.pickup_phone),
        pickupCoordinate = stringResource(R.string.pickup_coordinate),
        dropOffNone = stringResource(R.string.drop_off_none),
        dropOffPhone = stringResource(R.string.drop_off_phone),
        dropOffCoordinate = stringResource(R.string.drop_off_coordinate),
        provenance = { token -> String.format(Locale.US, provenance, token) },
        cacheUnavailable = stringResource(R.string.cache_timestamp_unavailable),
        cacheFetched = { formatted, zone -> String.format(Locale.US, cacheFetched, formatted, zone) },
    )
}

@Composable
fun localizedKnownCopy(raw: String): String {
    val trimmed = raw.trim()
    return when {
        trimmed == stringResource(R.string.vehicles_zoom_in) || trimmed.contains("5 degrees") ->
            stringResource(R.string.vehicles_zoom_in)
        trimmed.contains("markers withheld") -> stringResource(R.string.vehicles_stale_withheld)
        trimmed.contains("visible map area") -> stringResource(R.string.vehicles_none_viewport)
        trimmed.startsWith("No fresh vehicle GPS within") -> {
            val radius = Regex("""within (\d+) m""").find(trimmed)?.groupValues?.get(1)?.toIntOrNull()
            if (radius != null) stringResource(R.string.vehicles_none_radius, radius) else trimmed
        }
        trimmed.startsWith("No GTFS-RT vehicle feed is loaded for ") -> {
            val operatorId = trimmed.removePrefix("No GTFS-RT vehicle feed is loaded for ").substringBefore('.')
            stringResource(R.string.vehicles_operator_withheld, operatorId)
        }
        trimmed == "Aurora vehicles (synthetic)" -> stringResource(R.string.vehicles_synthetic_label)
        trimmed == "Viewport vehicles" -> stringResource(R.string.vehicles_viewport_label)
        trimmed.endsWith(" vehicle positions") ->
            stringResource(R.string.vehicles_provider_positions, trimmed.removeSuffix(" vehicle positions"))
        trimmed.startsWith("SYNTHETIC / DEMO GTFS-RT vehicle-positions") ->
            stringResource(R.string.vehicles_synthetic_note)
        trimmed.startsWith("SYNTHETIC / DEMO GTFS-RT service-alerts") ->
            stringResource(R.string.alerts_synthetic_note)
        trimmed.startsWith("Positions from the loaded ie.nta") ->
            stringResource(R.string.vehicles_nta_note)
        trimmed.startsWith("Positions from the loaded ") -> {
            val provider = trimmed.removePrefix("Positions from the loaded ").substringBefore(" GTFS-RT")
            stringResource(R.string.vehicles_operator_note, provider)
        }
        trimmed.startsWith("No GTFS-RT vehicle-positions feed loaded") ->
            stringResource(R.string.vehicles_unloaded_viewport)
        trimmed == "Labelled synthetic demo pack. Not a live operator feed." ->
            stringResource(R.string.schedule_source_synthetic)
        trimmed.startsWith("Mixed published sources.") ->
            stringResource(R.string.schedule_source_mixed)
        trimmed.startsWith("Published operator schedule.") ->
            stringResource(R.string.schedule_source_operator)
        trimmed == "College Green (demo origin)" -> stringResource(R.string.demo_origin_label)
        trimmed == "Harbour Terminal (demo pin)" -> stringResource(R.string.demo_destination_label)
        trimmed.startsWith("No GTFS-RT service-alerts feed loaded") ->
            stringResource(R.string.alerts_unloaded_unavailable)
        trimmed.startsWith("Alerts from the loaded ") -> {
            val provider = trimmed.removePrefix("Alerts from the loaded ").substringBefore(" GTFS-RT")
            stringResource(R.string.alerts_loaded_note, provider)
        }
        trimmed == "No location fix available yet." -> stringResource(R.string.location_no_fix)
        trimmed == "Device location (one-shot)" -> stringResource(R.string.location_device_oneshot)
        trimmed == "One-shot device fix for this plan only. Not stored as travel history." ->
            stringResource(R.string.plan_oneshot_note)
        trimmed.startsWith("One-shot device fix") -> {
            val accuracy = Regex("""Accuracy about (\d+) m""").find(trimmed)?.groupValues?.get(1)?.toIntOrNull()
            if (accuracy != null) stringResource(R.string.location_oneshot_accuracy, accuracy) else trimmed
        }
        trimmed == "Aurora alerts (synthetic)" -> stringResource(R.string.alerts_synthetic_label)
        trimmed == "NTA vehicle positions" -> stringResource(R.string.vehicles_nta_label)
        trimmed == "Fixed demo pin — not live GPS." -> stringResource(R.string.nearby_demo_pin_note)
        trimmed.startsWith("Fixed demo pin — not live GPS.") -> {
            val rest = trimmed.removePrefix("Fixed demo pin — not live GPS.").trim()
            val pin = stringResource(R.string.nearby_demo_pin_note)
            if (rest.isEmpty()) pin else "$pin ${localizedKnownCopy(rest)}"
        }
        trimmed == "Published stop coordinates." -> stringResource(R.string.published_stop_coords)
        trimmed.startsWith("Stop coordinates from the published schedule. ") -> {
            val rest = trimmed.removePrefix("Stop coordinates from the published schedule. ").trim()
            stringResource(R.string.plan_stop_coords, localizedKnownCopy(rest))
        }
        trimmed == "Enter a Europe/Dublin time as HH:mm." -> stringResource(R.string.plan_clock_invalid)
        trimmed == "Enter a date as YYYY-MM-DD." -> stringResource(R.string.plan_date_invalid)
        trimmed.startsWith("No service-alerts feed is loaded for ") -> {
            val provider = trimmed.removePrefix("No service-alerts feed is loaded for ").substringBefore('.')
            stringResource(R.string.plan_alerts_unloaded_provider, provider)
        }
        trimmed.startsWith("Alerts requested for ") -> {
            val provider = trimmed.removePrefix("Alerts requested for ").substringBefore('.')
            stringResource(R.string.plan_alerts_requested, provider)
        }
        trimmed == "Search failed" -> stringResource(R.string.search_failed)
        trimmed == "Could not load disruptions" -> stringResource(R.string.disruptions_load_failed)
        trimmed == "Unknown failure" -> stringResource(R.string.unknown_failure)
        trimmed.startsWith("Your location (device, ±") -> {
            val accuracy = Regex("""±(\d+) m""").find(trimmed)?.groupValues?.get(1)?.toIntOrNull()
            if (accuracy != null) stringResource(R.string.location_device_accuracy, accuracy) else trimmed
        }
        trimmed == "Unknown location authorisation state." -> stringResource(R.string.location_unknown_auth)
        trimmed == "The device returned no valid location fix." -> stringResource(R.string.location_invalid_fix)
        trimmed == "Positions come from trusted local GTFS-RT protobuf only; live coverage is not claimed." ->
            stringResource(R.string.vehicles_local_protobuf_note)
        trimmed == "Alerts come from trusted local GTFS-RT protobuf only; live coverage is not claimed." ->
            stringResource(R.string.alerts_local_protobuf_note)
        trimmed == "bbox uses lat/lon order: minLat,minLon,maxLat,maxLon." ->
            stringResource(R.string.vehicles_bbox_order)
        trimmed == "Feed marked STALE against proposedMaxAgeSeconds; alerts withheld." ->
            stringResource(R.string.alerts_feed_stale_withheld)
        trimmed.endsWith(" vehicle entit(y/ies) omitted because GPS position was absent.") -> {
            val count = trimmed.substringBefore(' ').toIntOrNull()
            if (count != null) stringResource(R.string.vehicles_omitted_no_gps, count) else raw
        }
        trimmed.endsWith(" vehicle feed(s) marked STALE; those markers were withheld.") -> {
            val count = trimmed.substringBefore(' ').toIntOrNull()
            if (count != null) stringResource(R.string.vehicles_stale_feeds_withheld, count) else raw
        }
        trimmed.endsWith(" vehicle(s) omitted because start_date does not match the service date.") -> {
            val count = trimmed.substringBefore(' ').toIntOrNull()
            if (count != null) stringResource(R.string.vehicles_omitted_start_date, count) else raw
        }
        trimmed.endsWith(" vehicle(s) omitted because the trip does not operate on the service date.") -> {
            val count = trimmed.substringBefore(' ').toIntOrNull()
            if (count != null) stringResource(R.string.vehicles_omitted_not_operating, count) else raw
        }
        trimmed.endsWith(" GPS vehicle(s) omitted because they were outside the bbox.") -> {
            val count = trimmed.substringBefore(' ').toIntOrNull()
            if (count != null) stringResource(R.string.vehicles_omitted_outside_bbox, count) else raw
        }
        trimmed.startsWith("Vehicle list truncated at ") && trimmed.endsWith(" markers.") -> {
            val count = trimmed.removePrefix("Vehicle list truncated at ").removeSuffix(" markers.").toIntOrNull()
            if (count != null) stringResource(R.string.vehicles_list_truncated, count) else raw
        }
        trimmed.endsWith(" alert(s) omitted because the active period does not include the current time.") -> {
            val count = trimmed.substringBefore(' ').toIntOrNull()
            if (count != null) stringResource(R.string.alerts_omitted_outside_window, count) else raw
        }
        trimmed.endsWith(" alerts feed(s) marked STALE; those alerts were withheld.") -> {
            val count = trimmed.substringBefore(' ').toIntOrNull()
            if (count != null) stringResource(R.string.alerts_stale_feeds_withheld, count) else raw
        }
        trimmed.startsWith("Alert list truncated at ") && trimmed.endsWith(".") -> {
            val count = trimmed.removePrefix("Alert list truncated at ").removeSuffix(".").toIntOrNull()
            if (count != null) stringResource(R.string.alerts_list_truncated, count) else raw
        }
        trimmed == "Attribution and licenceStatus are declarative config metadata, not verification proof." ->
            stringResource(R.string.coverage_note_licence_metadata)
        trimmed == "Live provider feeds remain unverified until an explicit opt-in live validation run succeeds." ->
            stringResource(R.string.coverage_note_live_unverified)
        trimmed == "Synthetic regions are demo-only and must not be treated as production coverage." ->
            stringResource(R.string.coverage_note_synthetic_demo)
        trimmed == "Nearby, search and routes use published GTFS schedule snapshots." ->
            stringResource(R.string.capabilities_note_schedule)
        trimmed == "Departures and trip detail merge schedule with trusted local GTFS-RT trip updates when fresh; STALE falls back to schedule." ||
            trimmed == "Departures merge schedule with trusted local GTFS-RT trip updates when fresh; STALE falls back to schedule." ->
            stringResource(R.string.capabilities_note_departures)
        trimmed == "Journey planning is available via OTP when the routing engine is enabled; otherwise UNAVAILABLE." ->
            stringResource(R.string.capabilities_note_planning)
        trimmed == "Vehicle positions and service alerts use local GTFS-RT only; missing GPS omits markers (never invent GPS or ETAs)." ->
            stringResource(R.string.capabilities_note_vehicles)
        trimmed == "Live provider polling is disabled; live feeds remain unverified." ->
            stringResource(R.string.capabilities_note_polling_off)
        trimmed == "Licence/attribution strings are config metadata; synthetic packs are demo-only." ->
            stringResource(R.string.capabilities_note_licence_metadata)
        trimmed == "Favourites are local-only on mobile clients; no server-side account store." ->
            stringResource(R.string.capabilities_note_favourites_local)
        trimmed == "Live NTA polling is disabled; synthetic local packs only." ->
            stringResource(R.string.rt_polling_disabled_synthetic)
        trimmed == "Missing GPS means no vehicle marker." ->
            stringResource(R.string.vehicles_missing_gps_no_marker)
        trimmed == "Disruptions are unavailable, not all-clear." ->
            stringResource(R.string.alerts_unavailable_not_all_clear)
        trimmed == "No regions returned from coverage. Attribution is unavailable." ->
            stringResource(R.string.settings_no_regions)
        trimmed == "Could not load favourites" ->
            stringResource(R.string.could_not_load_favourites)
        trimmed == "Could not remove stop" ->
            stringResource(R.string.favourites_remove_stop_failed)
        trimmed == "Could not remove route" ->
            stringResource(R.string.favourites_remove_route_failed)
        trimmed == "Could not reorder stops" ->
            stringResource(R.string.favourites_reorder_stops_failed)
        trimmed == "Could not remove destination" ->
            stringResource(R.string.favourites_remove_destination_failed)
        trimmed == "Could not reorder destinations" ->
            stringResource(R.string.favourites_reorder_destinations_failed)
        trimmed == "Could not reorder routes" ->
            stringResource(R.string.favourites_reorder_routes_failed)
        trimmed ==
            "Favourites and recent history stay on this device. No account is required, and precise travel history is not uploaded by default." ->
            stringResource(R.string.settings_privacy_device)
        trimmed.startsWith("Capabilities for ") && trimmed.contains(" unavailable (") && trimmed.endsWith(").") -> {
            val region = trimmed.removePrefix("Capabilities for ").substringBefore(" unavailable (")
            val detail = trimmed.substringAfter(" unavailable (").removeSuffix(").")
            if (region.isNotEmpty() && detail.isNotEmpty()) {
                stringResource(R.string.settings_capabilities_unavailable, region, detail)
            } else {
                raw
            }
        }
        trimmed.startsWith("Invalid stop id: ") ->
            stringResource(R.string.invalid_stop_id, trimmed.removePrefix("Invalid stop id: "))
        trimmed.startsWith("Invalid trip id: ") ->
            stringResource(R.string.invalid_trip_id, trimmed.removePrefix("Invalid trip id: "))
        trimmed.startsWith("Invalid route id: ") ->
            stringResource(R.string.invalid_route_id, trimmed.removePrefix("Invalid route id: "))
        trimmed.startsWith("Invalid canonical id: ") ->
            stringResource(R.string.invalid_canonical_id, trimmed.removePrefix("Invalid canonical id: "))
        trimmed == "Network failure" -> stringResource(R.string.error_detail_network_failure)
        trimmed == "Unknown error" -> stringResource(R.string.error_detail_unknown)
        trimmed == "Not found" || trimmed == "Not Found" -> stringResource(R.string.error_detail_not_found)
        trimmed == "Resource not found" -> stringResource(R.string.error_detail_resource_not_found)
        trimmed == "Invalid request" || trimmed == "Bad Request" -> stringResource(R.string.error_detail_invalid_request)
        trimmed == "Unexpected server error" || trimmed == "Internal Server Error" ->
            stringResource(R.string.error_detail_unexpected_server)
        trimmed == "Invalid server response" -> stringResource(R.string.error_invalid_response)
        trimmed == "The server returned an error." -> stringResource(R.string.error_detail_server)
        trimmed == "The response could not be read." -> stringResource(R.string.error_detail_parse)
        trimmed.startsWith("Bad ") && trimmed.endsWith(" payload") -> stringResource(R.string.error_detail_parse)
        trimmed.startsWith("{") -> {
            val extracted = extractPublishedErrorMessage(trimmed)
            if (extracted != trimmed) localizedKnownCopy(extracted) else stringResource(R.string.error_detail_server)
        }
        else -> raw
    }
}

fun extractPublishedErrorMessage(raw: String): String = sharedExtractPublishedErrorMessage(raw)

@Composable
fun displayNetworkDetail(raw: String): String {
    userFacingNetworkDetail(raw)
    return stringResource(R.string.error_detail_network_failure)
}

@Composable
fun displayHttpDetail(raw: String): String {
    val detail = userFacingHttpDetail(raw)
    if (detail == "The server returned an error.") {
        return stringResource(R.string.error_detail_server)
    }
    return localizedKnownCopy(detail)
}

@Composable
fun displayParseDetail(raw: String): String {
    userFacingParseDetail(raw)
    return stringResource(R.string.error_detail_parse)
}
