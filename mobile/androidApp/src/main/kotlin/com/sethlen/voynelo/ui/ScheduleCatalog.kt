package com.sethlen.voynelo.ui // pragma: allowlist secret

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.sethlen.voynelo.shared.domain.ScheduleCopy // pragma: allowlist secret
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
    val cacheFetched = stringResource(R.string.cache_fetched_at)
    return ScheduleCopy(
        noRemainingDeparture = stringResource(R.string.nearby_no_remaining),
        due = stringResource(R.string.nearby_due),
        inOneMinute = stringResource(R.string.nearby_in_one_min),
        inMinutes = { count -> String.format(Locale.US, inMinutes, count) },
        cancelledWord = stringResource(R.string.nearby_cancelled_word),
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
        trimmed.endsWith(" GPS vehicle(s) omitted because they were outside the bbox.") -> {
            val count = trimmed.substringBefore(' ').toIntOrNull()
            if (count != null) stringResource(R.string.vehicles_omitted_outside_bbox, count) else raw
        }
        trimmed.startsWith("Vehicle list truncated at ") && trimmed.endsWith(" markers.") -> {
            val count = trimmed.removePrefix("Vehicle list truncated at ").removeSuffix(" markers.").toIntOrNull()
            if (count != null) stringResource(R.string.vehicles_list_truncated, count) else raw
        }
        trimmed.endsWith(" alerts feed(s) marked STALE; those alerts were withheld.") -> {
            val count = trimmed.substringBefore(' ').toIntOrNull()
            if (count != null) stringResource(R.string.alerts_stale_feeds_withheld, count) else raw
        }
        trimmed.startsWith("Alert list truncated at ") && trimmed.endsWith(".") -> {
            val count = trimmed.removePrefix("Alert list truncated at ").removeSuffix(".").toIntOrNull()
            if (count != null) stringResource(R.string.alerts_list_truncated, count) else raw
        }
        else -> raw
    }
}
