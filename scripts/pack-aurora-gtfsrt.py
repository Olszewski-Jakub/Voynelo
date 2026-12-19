#!/usr/bin/env python3
"""Generate labelled SYNTHETIC Aurora GTFS-Realtime protobuf messages.

Not live provider data. Deterministic timestamps for CI.
"""

from __future__ import annotations

import pathlib
import sys

from google.transit import gtfs_realtime_pb2 as rt

ROOT = pathlib.Path(__file__).resolve().parents[1]
OUT = ROOT / "fixtures" / "synthetic" / "aurora" / "gtfsrt"  # pragma: allowlist secret

# Fixed Unix times (Europe/Dublin labels documented in README; values are UTC epoch).
HEADER_TS = 1_734_364_800  # 2024-12-16T16:00:00Z
STALE_TS = 1_734_278_400  # 2024-12-15T16:00:00Z — intentionally old
# Labelled demo alert stays active across the published Aurora calendar year.
ALERT_ACTIVE_START = 1_767_225_600  # 2026-01-01T00:00:00Z
ALERT_ACTIVE_END = 1_798_761_600  # 2027-01-01T00:00:00Z


def write(path: pathlib.Path, msg: rt.FeedMessage) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_bytes(msg.SerializeToString())
    print(f"wrote {path.relative_to(ROOT)} ({path.stat().st_size} bytes)")


def trip_updates() -> rt.FeedMessage:
    feed = rt.FeedMessage()
    feed.header.gtfs_realtime_version = "2.0"
    feed.header.incrementality = rt.FeedHeader.FULL_DATASET
    feed.header.timestamp = HEADER_TS

    # Delayed weekday outbound: +180s at Trinity and Harbour.
    delayed = feed.entity.add()
    delayed.id = "aurora:tu:bus1:wd:out:delay"
    tu = delayed.trip_update
    tu.trip.trip_id = "aurora:bus1:wd:out"
    tu.trip.route_id = "aurora:bus1"
    tu.trip.direction_id = 0
    # Omit start_date so the labelled delay applies on each weekday this trip runs.
    # A fixed March date would hide the demo delay from the default board after that day.
    tu.trip.schedule_relationship = rt.TripDescriptor.SCHEDULED
    tu.timestamp = HEADER_TS
    for stop_id, seq, delay in (
        ("aurora:trinity", 2, 180),
        ("aurora:harbour", 3, 180),
    ):
        stu = tu.stop_time_update.add()
        stu.stop_sequence = seq
        stu.stop_id = stop_id
        stu.arrival.delay = delay
        stu.departure.delay = delay
        stu.schedule_relationship = rt.TripUpdate.StopTimeUpdate.SCHEDULED

    # Cancelled Saturday outbound.
    cancelled = feed.entity.add()
    cancelled.id = "aurora:tu:bus1:sa:out:cancel"
    ctu = cancelled.trip_update
    ctu.trip.trip_id = "aurora:bus1:sa:out"
    ctu.trip.route_id = "aurora:bus1"
    # Omit start_date so the labelled cancellation applies on each Saturday this trip runs.
    ctu.trip.schedule_relationship = rt.TripDescriptor.CANCELED
    ctu.timestamp = HEADER_TS

    return feed


def trip_updates_stale() -> rt.FeedMessage:
    """Same delayed entity but header timestamp is intentionally stale."""
    feed = trip_updates()
    feed.header.timestamp = STALE_TS
    for entity in feed.entity:
        if entity.HasField("trip_update"):
            entity.trip_update.timestamp = STALE_TS
    return feed


def vehicle_positions() -> rt.FeedMessage:
    feed = rt.FeedMessage()
    feed.header.gtfs_realtime_version = "2.0"
    feed.header.incrementality = rt.FeedHeader.FULL_DATASET
    feed.header.timestamp = HEADER_TS

    # Vehicle with real coordinates (College Green–Trinity corridor).
    with_gps = feed.entity.add()
    with_gps.id = "aurora:vp:bus1:wd:out"
    vp = with_gps.vehicle
    vp.trip.trip_id = "aurora:bus1:wd:out"
    vp.trip.route_id = "aurora:bus1"
    # Omit start_date so the labelled GPS vehicle can appear on dates this trip runs.
    vp.trip.schedule_relationship = rt.TripDescriptor.SCHEDULED
    vp.vehicle.id = "aurora:vehicle:1001"
    vp.vehicle.label = "SYNTH-1001"
    vp.position.latitude = 53.34410
    vp.position.longitude = -6.25720
    vp.position.bearing = 85.0
    vp.current_stop_sequence = 2
    vp.stop_id = "aurora:trinity"
    vp.current_status = rt.VehiclePosition.IN_TRANSIT_TO
    vp.timestamp = HEADER_TS
    vp.occupancy_status = rt.VehiclePosition.FEW_SEATS_AVAILABLE

    # Matched trip but NO GPS — must not invent a map marker.
    no_gps = feed.entity.add()
    no_gps.id = "aurora:vp:tram1:wd:out:no-gps"
    vp2 = no_gps.vehicle
    vp2.trip.trip_id = "aurora:tram1:wd:out"
    vp2.trip.route_id = "aurora:tram1"
    vp2.vehicle.id = "aurora:vehicle:2002"
    vp2.vehicle.label = "SYNTH-2002"
    vp2.current_stop_sequence = 1
    vp2.stop_id = "aurora:college-green"
    vp2.current_status = rt.VehiclePosition.STOPPED_AT
    vp2.timestamp = HEADER_TS
    # deliberately omit position

    return feed


def service_alerts() -> rt.FeedMessage:
    feed = rt.FeedMessage()
    feed.header.gtfs_realtime_version = "2.0"
    feed.header.incrementality = rt.FeedHeader.FULL_DATASET
    feed.header.timestamp = HEADER_TS

    alert_entity = feed.entity.add()
    alert_entity.id = "aurora:alert:harbour-works"
    alert = alert_entity.alert
    period = alert.active_period.add()
    period.start = ALERT_ACTIVE_START
    period.end = ALERT_ACTIVE_END
    informed = alert.informed_entity.add()
    informed.route_id = "aurora:bus1"
    informed.stop_id = "aurora:harbour"
    alert.cause = rt.Alert.CONSTRUCTION
    alert.effect = rt.Alert.STOP_MOVED
    header = alert.header_text.translation.add()
    header.language = "en"
    header.text = "SYNTHETIC: Harbour Terminal temporary stop relocation"
    desc = alert.description_text.translation.add()
    desc.language = "en"
    desc.text = (
        "Demo disruption only. Harbour Terminal boardings move 80m east "
        "for synthetic construction works. Not a real operator alert."
    )
    return feed


def main() -> int:
    write(OUT / "trip_updates.pb", trip_updates())
    write(OUT / "trip_updates_stale.pb", trip_updates_stale())
    write(OUT / "vehicle_positions.pb", vehicle_positions())
    write(OUT / "service_alerts.pb", service_alerts())
    return 0


if __name__ == "__main__":
    sys.exit(main())
