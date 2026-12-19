#!/usr/bin/env python3
"""Validate SYNTHETIC Aurora GTFS-Realtime protobuf packs."""

from __future__ import annotations

import pathlib
import sys

from google.transit import gtfs_realtime_pb2 as rt

ROOT = pathlib.Path(__file__).resolve().parents[1]
DIR = ROOT / "fixtures" / "synthetic" / "aurora" / "gtfsrt"  # pragma: allowlist secret
HEADER_TS = 1_734_364_800
STALE_TS = 1_734_278_400


def fail(msg: str) -> None:
    print(f"FAIL  {msg}")
    raise SystemExit(1)


def ok(msg: str) -> None:
    print(f"PASS  {msg}")


def load(name: str) -> rt.FeedMessage:
    path = DIR / name
    if not path.is_file():
        fail(f"missing {path.relative_to(ROOT)}")
    raw = path.read_bytes()
    if not raw:
        fail(f"empty {name}")
    feed = rt.FeedMessage()
    feed.ParseFromString(raw)
    return feed


def main() -> int:
    tu = load("trip_updates.pb")
    if tu.header.timestamp != HEADER_TS:
        fail(f"trip_updates header timestamp {tu.header.timestamp}")
    ids = {e.id for e in tu.entity}
    if "aurora:tu:bus1:wd:out:delay" not in ids:
        fail("missing delayed trip update entity")
    if "aurora:tu:bus1:sa:out:cancel" not in ids:
        fail("missing cancelled trip update entity")
    cancelled = next(e for e in tu.entity if e.id.endswith(":cancel"))
    if cancelled.trip_update.trip.schedule_relationship != rt.TripDescriptor.CANCELED:
        fail("cancel entity not CANCELED")
    for entity in tu.entity:
        if entity.trip_update.trip.HasField("start_date"):
            fail(f"{entity.id} still pins start_date {entity.trip_update.trip.start_date}")
    ok(f"trip_updates.pb entities={len(tu.entity)}")

    stale = load("trip_updates_stale.pb")
    if stale.header.timestamp != STALE_TS:
        fail("stale pack header timestamp incorrect")
    for entity in stale.entity:
        if entity.trip_update.trip.HasField("start_date"):
            fail(f"stale {entity.id} still pins start_date {entity.trip_update.trip.start_date}")
    ok("trip_updates_stale.pb stale header")

    vp = load("vehicle_positions.pb")
    with_gps = next(e for e in vp.entity if e.id == "aurora:vp:bus1:wd:out")
    no_gps = next(e for e in vp.entity if e.id.endswith(":no-gps"))
    if not with_gps.vehicle.HasField("position"):
        fail("expected GPS on aurora:vp:bus1:wd:out")
    if no_gps.vehicle.HasField("position"):
        fail("no-gps vehicle must omit position (do not invent coordinates)")
    for entity in vp.entity:
        if entity.vehicle.trip.HasField("start_date"):
            fail(f"{entity.id} still pins start_date {entity.vehicle.trip.start_date}")
    ok(f"vehicle_positions.pb entities={len(vp.entity)} (gps + no-gps)")

    alerts = load("service_alerts.pb")
    if not alerts.entity:
        fail("service_alerts empty")
    a = alerts.entity[0].alert
    if a.effect != rt.Alert.STOP_MOVED:
        fail("expected STOP_MOVED effect")
    if not a.active_period:
        fail("service alert must publish an active period")
    period = a.active_period[0]
    if period.start != 1_767_225_600 or period.end != 1_798_761_600:
        fail("demo alert active period must cover the 2026 Aurora calendar year")
    ok(f"service_alerts.pb entities={len(alerts.entity)}")
    print("Aurora GTFS-RT synthetic pack validation OK")
    return 0


if __name__ == "__main__":
    sys.exit(main())
