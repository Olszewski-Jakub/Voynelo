#!/usr/bin/env python3
"""Referential-integrity and schema sanity checks for Aurora synthetic GTFS.

Exits 0 on success, 1 on validation failure. Does not hit the network.
"""
from __future__ import annotations

import csv
import sys
from collections import defaultdict
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
GTFS_DIR = ROOT / "fixtures" / "synthetic" / "aurora" / "gtfs"  # pragma: allowlist secret

REQUIRED_FILES = (
    "agency.txt",
    "stops.txt",
    "routes.txt",
    "trips.txt",
    "stop_times.txt",
    "calendar.txt",
    "calendar_dates.txt",
    "shapes.txt",
    "feed_info.txt",
    "translations.txt",
)


def fail(msg: str) -> None:
    print(f"FAIL  {msg}", file=sys.stderr)


def load_table(name: str) -> list[dict[str, str]]:
    path = GTFS_DIR / name
    with path.open(newline="", encoding="utf-8") as fh:
        reader = csv.DictReader(fh)
        if reader.fieldnames is None:
            raise ValueError(f"{name}: missing header")
        rows = [{k: (v or "").strip() for k, v in row.items()} for row in reader]
    return rows


def _haversine_m(a: tuple[float, float], b: tuple[float, float]) -> float:
    import math

    lat1, lon1 = math.radians(a[0]), math.radians(a[1])
    lat2, lon2 = math.radians(b[0]), math.radians(b[1])
    dlat = lat2 - lat1
    dlon = lon2 - lon1
    h = math.sin(dlat / 2) ** 2 + math.cos(lat1) * math.cos(lat2) * math.sin(dlon / 2) ** 2
    return 2 * 6371000 * math.asin(min(1.0, math.sqrt(h)))


def parse_gtfs_time(value: str) -> int | None:
    parts = value.split(":")
    if len(parts) != 3:
        return None
    try:
        h, m, s = (int(p) for p in parts)
    except ValueError:
        return None
    if m < 0 or m > 59 or s < 0 or s > 59 or h < 0:
        return None
    return h * 3600 + m * 60 + s


def main() -> int:
    errors = 0

    if not GTFS_DIR.is_dir():
        fail(f"GTFS directory missing: {GTFS_DIR}")
        return 1

    for name in REQUIRED_FILES:
        if not (GTFS_DIR / name).is_file():
            fail(f"missing required table {name}")
            errors += 1
    if errors:
        return 1

    try:
        agencies = load_table("agency.txt")
        stops = load_table("stops.txt")
        routes = load_table("routes.txt")
        trips = load_table("trips.txt")
        stop_times = load_table("stop_times.txt")
        calendar = load_table("calendar.txt")
        calendar_dates = load_table("calendar_dates.txt")
        shapes = load_table("shapes.txt")
        feed_info = load_table("feed_info.txt")
        translations = load_table("translations.txt")
    except Exception as exc:  # noqa: BLE001 — report parse issues as FAIL
        fail(f"CSV parse error: {exc}")
        return 1

    agency_ids = {r["agency_id"] for r in agencies if r.get("agency_id")}
    stop_ids = {r["stop_id"] for r in stops if r.get("stop_id")}
    route_ids = {r["route_id"] for r in routes if r.get("route_id")}
    trip_ids = {r["trip_id"] for r in trips if r.get("trip_id")}
    calendar_services = {r["service_id"] for r in calendar if r.get("service_id")}
    added_services = {
        r["service_id"]
        for r in calendar_dates
        if r.get("exception_type") == "1" and r.get("service_id")
    }
    service_ids = calendar_services | added_services
    shape_ids = {r["shape_id"] for r in shapes if r.get("shape_id")}

    if not agencies:
        fail("agency.txt has no rows")
        errors += 1
    if not feed_info:
        fail("feed_info.txt has no rows")
        errors += 1
    else:
        version = feed_info[0].get("feed_version", "")
        publisher = feed_info[0].get("feed_publisher_name", "")
        if "SYNTHETIC" not in publisher.upper() and "DEMO" not in publisher.upper():
            fail("feed_info publisher must be labelled SYNTHETIC/DEMO")
            errors += 1
        if "synthetic" not in version.lower():
            fail("feed_version should include 'synthetic'")
            errors += 1

    translated_stops: set[str] = set()
    for row in translations:
        if row.get("table_name") != "stops" or row.get("field_name") != "stop_name":
            fail("translations must be stops stop_name rows")
            errors += 1
            continue
        if row.get("language") != "ga":
            fail("Aurora translations must use language ga")
            errors += 1
        stop_id = row.get("record_id", "")
        translation = row.get("translation", "")
        if stop_id not in stop_ids:
            fail(f"translation record_id {stop_id} is not a published stop")
            errors += 1
        if not translation or "SYNTHETIC" not in translation.upper():
            fail(f"translation for {stop_id} must be labelled SYNTHETIC")
            errors += 1
        if stop_id in translated_stops:
            fail(f"duplicate Irish translation for {stop_id}")
            errors += 1
        translated_stops.add(stop_id)
    if translated_stops != stop_ids:
        fail("every Aurora stop needs one labelled Irish stop_name translation")
        errors += 1

    # Stops: valid lat/lon near College Green canvas
    for stop in stops:
        sid = stop.get("stop_id", "")
        try:
            lat = float(stop["stop_lat"])
            lon = float(stop["stop_lon"])
        except (KeyError, ValueError):
            fail(f"stop {sid}: invalid lat/lon")
            errors += 1
            continue
        if not (-90.0 <= lat <= 90.0 and -180.0 <= lon <= 180.0):
            fail(f"stop {sid}: lat/lon out of range")
            errors += 1
        # Coherent tiny geography around College Green (53.34, -6.26)
        if not (53.33 <= lat <= 53.36 and -6.28 <= lon <= -6.24):
            fail(f"stop {sid}: outside expected Aurora demo bbox")
            errors += 1

    for route in routes:
        rid = route.get("route_id", "")
        aid = route.get("agency_id", "")
        if aid not in agency_ids:
            fail(f"route {rid}: agency_id {aid!r} missing from agency.txt")
            errors += 1
        try:
            rtype = int(route.get("route_type", ""))
        except ValueError:
            fail(f"route {rid}: invalid route_type")
            errors += 1
            continue
        if rtype not in {0, 1, 2, 3, 4, 5, 6, 7, 11, 12}:
            fail(f"route {rid}: unexpected route_type {rtype}")
            errors += 1

    route_types = {r.get("route_id"): int(r["route_type"]) for r in routes}
    if 3 not in route_types.values():
        fail("expected at least one bus route (route_type=3)")
        errors += 1
    if not any(t != 3 for t in route_types.values()):
        fail("expected at least one non-bus mode")
        errors += 1

    overnight_seen = False  # pragma: allowlist secret
    for trip in trips:
        tid = trip.get("trip_id", "")
        rid = trip.get("route_id", "")
        sid = trip.get("service_id", "")
        shape = trip.get("shape_id", "")
        if rid not in route_ids:
            fail(f"trip {tid}: route_id {rid!r} missing")
            errors += 1
        if sid not in service_ids:
            fail(f"trip {tid}: service_id {sid!r} not in calendar/calendar_dates")
            errors += 1
        if shape and shape not in shape_ids:
            fail(f"trip {tid}: shape_id {shape!r} missing from shapes.txt")
            errors += 1

    times_by_trip: dict[str, list[tuple[int, int, str]]] = defaultdict(list)
    for row in stop_times:
        tid = row.get("trip_id", "")
        stop_id = row.get("stop_id", "")
        if tid not in trip_ids:
            fail(f"stop_times: trip_id {tid!r} missing from trips.txt")
            errors += 1
        if stop_id not in stop_ids:
            fail(f"stop_times trip {tid}: stop_id {stop_id!r} missing")
            errors += 1
        try:
            seq = int(row["stop_sequence"])
        except (KeyError, ValueError):
            fail(f"stop_times trip {tid}: bad stop_sequence")
            errors += 1
            continue
        arr = parse_gtfs_time(row.get("arrival_time", ""))
        dep = parse_gtfs_time(row.get("departure_time", ""))
        if arr is None or dep is None:
            fail(f"stop_times trip {tid} seq {seq}: bad time")
            errors += 1
            continue
        if dep < arr:
            fail(f"stop_times trip {tid} seq {seq}: departure before arrival")
            errors += 1
        if arr >= 24 * 3600 or dep >= 24 * 3600:
            overnight_seen = True
        times_by_trip[tid].append((seq, arr, stop_id))

    for tid in trip_ids:
        rows = sorted(times_by_trip.get(tid, []), key=lambda x: x[0])
        if len(rows) < 2:
            fail(f"trip {tid}: need at least two stop_times")
            errors += 1
            continue
        seqs = [r[0] for r in rows]
        if seqs != sorted(set(seqs)):
            fail(f"trip {tid}: stop_sequence must be unique and increasing")
            errors += 1
        prev_arr = -1
        for seq, arr, _stop in rows:
            if arr < prev_arr:
                fail(f"trip {tid}: non-increasing arrival at sequence {seq}")
                errors += 1
            prev_arr = arr

    if not overnight_seen:
        fail("expected at least one stop_time with hour >= 24")
        errors += 1

    for row in calendar_dates:
        sid = row.get("service_id", "")
        date = row.get("date", "")
        et = row.get("exception_type", "")
        if et not in {"1", "2"}:
            fail(f"calendar_dates {sid}/{date}: bad exception_type {et!r}")
            errors += 1
        if et == "2" and sid not in calendar_services and sid not in added_services:
            # Removals should target a known service; allow calendar-only.
            if sid not in calendar_services:
                fail(f"calendar_dates removal for unknown service {sid!r}")
                errors += 1
        if len(date) != 8 or not date.isdigit():
            fail(f"calendar_dates: bad date {date!r}")
            errors += 1

    # DST bridge rows must be present for documentation contract
    dst_rows = [
        r
        for r in calendar_dates
        if r.get("date") == "20260328"
        and r.get("service_id") in {"aurora:saturday", "aurora:dst-bridge"}
    ]
    if len(dst_rows) < 2:
        fail("expected DST bridge calendar_dates on 20260328")
        errors += 1

    shape_points: dict[str, list[int]] = defaultdict(list)
    shape_coords: dict[str, list[tuple[float, float]]] = defaultdict(list)
    for row in shapes:
        sid = row.get("shape_id", "")
        try:
            seq = int(row["shape_pt_sequence"])
            lat = float(row["shape_pt_lat"])
            lon = float(row["shape_pt_lon"])
        except (KeyError, ValueError):
            fail(f"shapes {sid}: invalid row")
            errors += 1
            continue
        shape_points[sid].append(seq)
        shape_coords[sid].append((lat, lon))
    for sid, seqs in shape_points.items():
        if len(seqs) < 2:
            fail(f"shape {sid}: need at least two points")
            errors += 1
        if sorted(seqs) != seqs or len(set(seqs)) != len(seqs):
            fail(f"shape {sid}: shape_pt_sequence must be unique ascending")
            errors += 1

    # OTP 2.10 defaults maxStopToShapeSnapDistance to 150 m. A published trip
    # shape that misses a called stop is drawn as if the vehicle skipped it.
    stop_coords = {
        stop["stop_id"]: (float(stop["stop_lat"]), float(stop["stop_lon"]))
        for stop in stops
        if stop.get("stop_id") and stop.get("stop_lat") and stop.get("stop_lon")
    }
    max_snap_m = 150.0
    for trip in trips:
        tid = trip.get("trip_id", "")
        shape_id = trip.get("shape_id", "")
        if not shape_id:
            continue
        coords = shape_coords.get(shape_id) or []
        if not coords:
            continue
        for seq, _arr, stop_id in times_by_trip.get(tid, []):
            stop = stop_coords.get(stop_id)
            if stop is None:
                continue
            nearest = min(_haversine_m(stop, point) for point in coords)
            if nearest > max_snap_m:
                fail(
                    f"trip {tid} stop {stop_id} seq {seq}: "
                    f"{nearest:.0f} m from shape {shape_id}"
                )
                errors += 1

    if errors:
        print(f"validate-aurora-gtfs: {errors} error(s)", file=sys.stderr)
        return 1

    print("PASS  required tables present")
    print(f"PASS  agencies={len(agencies)} stops={len(stops)} routes={len(routes)} trips={len(trips)}")
    print(f"PASS  stop_times={len(stop_times)} shapes={len(shapes)} calendar_dates={len(calendar_dates)}")
    print("PASS  referential integrity + overnight times + DST bridge row")
    print(f"GTFS_DIR={GTFS_DIR}")
    return 0


if __name__ == "__main__":
    sys.exit(main())
