#!/usr/bin/env bash
# pragma: allowlist secret
# Regenerate fixtures/synthetic/aurora/osm/aurora-tiny.osm.pbf from the XML source. # pragma: allowlist secret
# Requires osmium-tool locally. OTP 2.x consumes PBF only.
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
XML="$ROOT/fixtures/synthetic/aurora/osm/aurora-tiny.osm" # pragma: allowlist secret
PBF="$ROOT/fixtures/synthetic/aurora/osm/aurora-tiny.osm.pbf" # pragma: allowlist secret
if ! command -v osmium >/dev/null 2>&1; then
  echo "osmium not found. Install osmium-tool, then re-run." >&2
  exit 1
fi
osmium cat "$XML" -o "$PBF" --overwrite
wc -c "$XML" "$PBF"
