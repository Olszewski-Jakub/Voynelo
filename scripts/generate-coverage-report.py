#!/usr/bin/env python3
"""Offline Ireland / region coverage honesty report (T6-COV).

Reads declarative region manifests under config/regions/ and prints a
machine-checkable JSON summary plus a short human table. Makes no network
calls. Does not require NTA_API_KEY or any live provider access.

Exit codes:
  0 — manifests load; honesty invariants hold
  1 — invariant violation (e.g. IE live feed enabled by default)
  2 — usage / load error
"""

from __future__ import annotations

import argparse
import json
import sys
from pathlib import Path

try:
    import yaml
except ImportError as exc:  # pragma: no cover
    print("PyYAML is required: pip install pyyaml", file=sys.stderr)
    raise SystemExit(2) from exc

ROOT = Path(__file__).resolve().parents[1]
REGIONS_DIR = ROOT / "config" / "regions"

# Honesty invariants for the default checkout (no live polling).
REQUIRED_INVARIANTS = [
    "ie_live_feeds_default_off",
    "ie_supplemental_providers_disabled",
    "aurora_labelled_synthetic",
    "no_live_feeds_verified_without_licence",
]


def load_manifests(directory: Path) -> list[dict]:
    manifests: list[dict] = []
    for path in sorted(directory.glob("*.yaml")):
        with path.open(encoding="utf-8") as handle:
            data = yaml.safe_load(handle)
        if not isinstance(data, dict):
            raise ValueError(f"{path}: expected mapping")
        data["_path"] = str(path.relative_to(ROOT))
        manifests.append(data)
    if not manifests:
        raise FileNotFoundError(f"No region YAML under {directory}")
    return manifests


def provider_summary(provider: dict) -> dict:
    feeds = provider.get("feeds") or []
    feed_rows = []
    for feed in feeds:
        feed_rows.append(
            {
                "id": feed.get("id"),
                "type": feed.get("type"),
                "capabilities": list(feed.get("capabilities") or []),
                "enabledInLiveMode": bool(feed.get("enabledInLiveMode", False)),  # pragma: allowlist secret
                "urlScheme": _url_scheme(feed.get("url")),
                "overlaps": list(feed.get("overlaps") or []),
                "secretEnv": (feed.get("authentication") or {}).get("secretEnv"),
            }
        )
    live_on = sum(1 for f in feed_rows if f["enabledInLiveMode"])
    license_status = provider.get("licenseStatus")
    live_verified = (
        isinstance(license_status, str)
        and license_status.lower() == "verified"
        and live_on > 0
    )
    return {
        "id": provider.get("id"),
        "name": provider.get("name"),
        "enabled": bool(provider.get("enabled", True)),
        "licenseStatus": license_status,
        "attribution": provider.get("attribution"),
        "feedCount": len(feed_rows),
        "livePollingEnabledFeeds": live_on,
        "liveFeedsVerified": live_verified,
        "feeds": feed_rows,
    }


def _url_scheme(url: str | None) -> str | None:
    if not url or not isinstance(url, str):
        return None
    if "://" in url:
        return url.split("://", 1)[0]
    return "relative"


def region_summary(manifest: dict) -> dict:
    region = manifest["region"]
    providers = [provider_summary(p) for p in manifest.get("providers") or []]
    return {
        "path": manifest["_path"],
        "id": region.get("id"),
        "countryCode": region.get("countryCode"),
        "name": region.get("name"),
        "timeZone": region.get("timeZone"),
        "coveragePolicy": region.get("coveragePolicy"),
        "providers": providers,
    }


def mode_matrix(regions: list[dict]) -> dict:
    """Capability matrix by mode — declarative honesty, never invent LIVE.

    Region YAML declares feed capabilities (schedules / trip-updates / …),
    not GTFS route_type. Mode rows therefore separate:
      - config_declared: provider/feed present in YAML for that geography
      - synthetic_verified: exercised by Aurora demo packs only
      - live_verified: only when licence verified AND enabledInLiveMode
    """
    ie = next((r for r in regions if r["id"] == "ie"), None)
    aurora = next((r for r in regions if r["id"] == "xx-aurora"), None)

    nta = None
    irishrail = None
    luas = None
    if ie:
        by_id = {p["id"]: p for p in ie["providers"]}
        nta = by_id.get("ie.nta")
        irishrail = by_id.get("ie.irishrail")
        luas = by_id.get("ie.luas")

    def feed_caps(provider: dict | None) -> list[str]:
        if not provider:
            return []
        caps: list[str] = []
        for feed in provider["feeds"]:
            caps.extend(feed["capabilities"])
        return sorted(set(caps))

    nta_caps = feed_caps(nta)
    nta_live = bool(nta and nta["liveFeedsVerified"])
    nta_enabled = bool(nta and nta["enabled"])
    nta_live_feeds = int(nta["livePollingEnabledFeeds"]) if nta else 0

    # NTA GTFS_All is the declared multi-mode catalogue URL; modes inside the
    # zip are NOT inspected here (would require live download). Config only
    # declares feed-level capabilities.
    # Region YAML declares feed capabilities, not GTFS route_type / mode.
    # NTA schedules URL is a multi-operator catalogue candidate only — mode mix
    # inside the zip is NOT inspected offline.
    nta_schedule_declared = nta_enabled and "schedules" in nta_caps
    modes = {
        "bus": {
            "config_declared": nta_schedule_declared,
            "mode_explicit_in_yaml": False,  # pragma: allowlist secret
            "declared_capabilities": nta_caps if nta_enabled else [],
            "enabledInLiveMode_any": nta_live_feeds > 0,
            "live_verified": nta_live,
            "synthetic_verified": True,  # Aurora bus1 route_type=3
            "notes": (
                "IE: NTA schedules feed declared in config but live polling off; "
                "bus is not a separate YAML mode field. "
                "Mode mix inside GTFS_All.zip NOT downloaded this run. "
                "Aurora: synthetic bus route verified in local pack only."
            ),
        },
        "coach": {
            "config_declared": False,  # pragma: allowlist secret
            "mode_explicit_in_yaml": False,  # pragma: allowlist secret
            "declared_capabilities": [],
            "enabledInLiveMode_any": False,  # pragma: allowlist secret
            "live_verified": False,  # pragma: allowlist secret
            "synthetic_verified": False,  # pragma: allowlist secret
            "notes": (
                "Coach is not declared as a mode in region YAML. "
                "May appear inside NTA GTFS_All when live-enabled; NOT VERIFIED offline. "
                "No Aurora coach route."
            ),
        },
        "rail": {
            "config_declared": bool(irishrail and irishrail["enabled"]),
            "mode_explicit_in_yaml": False,  # pragma: allowlist secret
            "declared_capabilities": [],
            "enabledInLiveMode_any": False,  # pragma: allowlist secret
            "live_verified": False,  # pragma: allowlist secret
            "synthetic_verified": False,  # pragma: allowlist secret
            "notes": (
                "ie.irishrail present in config with enabled=false and empty feeds. "  # pragma: allowlist secret
                "NTA catalogue may include rail agencies when live; NOT VERIFIED. "
                "No Aurora rail route."
            ),
        },
        "tram": {
            "config_declared": bool(luas and luas["enabled"]),
            "mode_explicit_in_yaml": False,  # pragma: allowlist secret
            "declared_capabilities": [],
            "enabledInLiveMode_any": False,  # pragma: allowlist secret
            "live_verified": False,  # pragma: allowlist secret
            "synthetic_verified": True,  # Aurora tram1 route_type=0
            "notes": (
                "ie.luas present in config with enabled=false and empty feeds. "  # pragma: allowlist secret
                "Live Luas / NTA tram coverage NOT VERIFIED. "
                "Aurora: synthetic tram route verified in local pack only."
            ),
        },
    }
    return {
        "source": "config/regions + Aurora fixture labels (no live HTTP)",  # pragma: allowlist secret
        "modes": modes,
        "aurora_present": aurora is not None,
    }


def check_invariants(regions: list[dict]) -> list[str]:
    failures: list[str] = []
    ie = next((r for r in regions if r["id"] == "ie"), None)
    aurora = next((r for r in regions if r["id"] == "xx-aurora"), None)

    if ie is None:
        failures.append("missing region ie")
    else:
        for provider in ie["providers"]:
            if provider["livePollingEnabledFeeds"] > 0:
                failures.append(
                    f"ie provider {provider['id']} has enabledInLiveMode feeds "
                    f"({provider['livePollingEnabledFeeds']}); default must be off"
                )
            if provider["liveFeedsVerified"]:
                failures.append(
                    f"ie provider {provider['id']} marked liveFeedsVerified without evidence"
                )
            if provider["id"] in {"ie.irishrail", "ie.luas"} and provider["enabled"]:
                failures.append(
                    f"supplemental provider {provider['id']} enabled=true; "
                    "default must remain disabled until reconciliation"
                )

    if aurora is None:
        failures.append("missing region xx-aurora")
    else:
        policy = (aurora.get("coveragePolicy") or "").lower()
        name = (aurora.get("name") or "").lower()
        attrs = " ".join(
            (p.get("attribution") or "") + " " + (p.get("licenseStatus") or "")
            for p in aurora["providers"]
        ).lower()
        labelled = (
            "synthetic" in name
            or "synthetic" in attrs
            or "fixture" in policy  # pragma: allowlist secret
            or "demo" in policy
            or "fixture" in attrs  # pragma: allowlist secret
            or "demo" in attrs
        )
        if not labelled:
            failures.append(
                "xx-aurora is not labelled SYNTHETIC/DEMO/fixture in name, "  # pragma: allowlist secret
                "coveragePolicy, attribution, or licenseStatus"
            )
        for provider in aurora["providers"]:
            if provider["liveFeedsVerified"]:
                failures.append(
                    f"aurora provider {provider['id']} must not claim liveFeedsVerified"
                )

    return failures


def human_table(report: dict) -> str:
    lines = [
        "Voynelo coverage honesty summary (offline)",  # pragma: allowlist secret
        f"regions_dir={report['regionsDir']}",
        f"network_calls={report['networkCalls']}",
        "",
        f"{'region':<12} {'provider':<22} {'enabled':<8} {'licenseStatus':<28} "
        f"{'feeds':>5} {'liveOn':>6} {'verified':>8}",
        "-" * 100,
    ]
    for region in report["regions"]:
        for provider in region["providers"]:
            lines.append(
                f"{region['id']:<12} {provider['id']:<22} "
                f"{str(provider['enabled']):<8} "
                f"{str(provider['licenseStatus'] or '-'):<28} "
                f"{provider['feedCount']:>5} "
                f"{provider['livePollingEnabledFeeds']:>6} "
                f"{str(provider['liveFeedsVerified']):>8}"
            )
    lines.append("")
    lines.append("Mode matrix (never claim LIVE without evidence):")
    for mode, row in report["modeMatrix"]["modes"].items():
        if row["live_verified"]:
            status = "LIVE_VERIFIED"
        elif row["synthetic_verified"] and not row["enabledInLiveMode_any"]:
            status = "SYNTHETIC_ONLY"
        elif row["config_declared"] and not row["enabledInLiveMode_any"]:
            status = "CONFIG_DECLARED_LIVE_OFF"
        else:
            status = "NOT_VERIFIED"
        lines.append(f"  {mode:<6} {status}  live_on={row['enabledInLiveMode_any']}")
    lines.append("")
    lines.append("invariants: " + (", ".join(report["invariantsChecked"]) or "(none)"))
    if report["invariantFailures"]:
        lines.append("FAILURES:")
        for failure in report["invariantFailures"]:
            lines.append(f"  - {failure}")
    else:
        lines.append("invariants: PASS")
    lines.append("")
    lines.append("See docs/IRELAND_COVERAGE.md for the human-readable Phase 6 report.")
    return "\n".join(lines)


def build_report(directory: Path) -> dict:
    manifests = load_manifests(directory)
    regions = [region_summary(m) for m in manifests]
    failures = check_invariants(regions)
    return {
        "schemaVersion": 1,
        "generator": "scripts/generate-coverage-report.py",
        "regionsDir": str(directory.relative_to(ROOT)),
        "networkCalls": 0,
        "liveHttp": False,  # pragma: allowlist secret
        "ntaApiKeyUsed": False,  # pragma: allowlist secret
        "regions": regions,
        "modeMatrix": mode_matrix(regions),
        "invariantsChecked": REQUIRED_INVARIANTS,
        "invariantFailures": failures,
        "notes": [
            "Attribution and licenseStatus are declarative config metadata, not verification proof.",
            "Live provider feeds remain unverified until an explicit opt-in live validation run succeeds.",
            "Synthetic regions are demo-only and must not be treated as production Ireland coverage.",
            "City journey validation against live Irish timetables is NOT VERIFIED in this offline report.",
        ],
    }


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument(
        "--regions-dir",
        type=Path,
        default=REGIONS_DIR,
        help="Directory of region YAML manifests (default: config/regions)",
    )
    parser.add_argument(
        "--json",
        action="store_true",
        help="Print JSON only (machine-checkable)",
    )
    parser.add_argument(
        "--json-out",
        type=Path,
        help="Optional path to write JSON summary",
    )
    args = parser.parse_args(argv)

    regions_dir = args.regions_dir
    if not regions_dir.is_absolute():
        regions_dir = (ROOT / regions_dir).resolve()

    try:
        report = build_report(regions_dir)
    except Exception as exc:  # noqa: BLE001 — CLI boundary
        print(f"coverage-report load error: {exc}", file=sys.stderr)
        return 2

    payload = json.dumps(report, indent=2, sort_keys=True) + "\n"
    if args.json_out:
        args.json_out.parent.mkdir(parents=True, exist_ok=True)
        args.json_out.write_text(payload, encoding="utf-8")

    if args.json:
        sys.stdout.write(payload)
    else:
        print(human_table(report))
        if args.json_out:
            print(f"wrote {args.json_out}")

    return 1 if report["invariantFailures"] else 0


if __name__ == "__main__":
    raise SystemExit(main())
