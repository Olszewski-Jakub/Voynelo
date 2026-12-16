# pragma: allowlist secret
#!/usr/bin/env bash
# Build the xx-aurora OTP tiny graph from synthetic GTFS + synthetic OSM.
# Does NOT download Geofabrik / Ireland OSM. Offline and deterministic inputs.
set -euo pipefail

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
GRAPH_DIR="${OTP_GRAPH_DIR:-$ROOT/data/graphs/aurora}"
IMAGE="${OTP_IMAGE:-opentripplanner/opentripplanner:2.10.0}"
GTFS_ZIP="$ROOT/fixtures/synthetic/aurora/dist/aurora-gtfs.zip" # pragma: allowlist secret
OSM="$ROOT/fixtures/synthetic/aurora/osm/aurora-tiny.osm.pbf" # pragma: allowlist secret
OSM_XML="$ROOT/fixtures/synthetic/aurora/osm/aurora-tiny.osm" # pragma: allowlist secret
CFG_DIR="$ROOT/infra/otp/aurora"

echo "==> Aurora OTP tiny graph build"
echo "    graph dir : $GRAPH_DIR"
echo "    image     : $IMAGE"

if [[ ! -f "$GTFS_ZIP" ]]; then
  echo "Missing GTFS zip; packing aurora feed first" >&2
  bash "$ROOT/scripts/pack-aurora-gtfs.sh"
fi
if [[ ! -f "$OSM" ]]; then
  echo "Missing synthetic OSM PBF: $OSM (OTP 2.x requires PBF, not XML)" >&2
  exit 1
fi

mkdir -p "$GRAPH_DIR"
rm -f "$GRAPH_DIR/graph.obj" "$GRAPH_DIR"/*.obj 2>/dev/null || true

cp -f "$GTFS_ZIP" "$GRAPH_DIR/aurora-gtfs.zip"
cp -f "$OSM" "$GRAPH_DIR/aurora-tiny.osm.pbf"
# Keep human-editable XML alongside for inspection (OTP reads PBF only).
if [[ -f "$OSM_XML" ]]; then
  cp -f "$OSM_XML" "$GRAPH_DIR/aurora-tiny.osm"
fi
cp -f "$CFG_DIR/build-config.json" "$GRAPH_DIR/build-config.json"
cp -f "$CFG_DIR/otp-config.json" "$GRAPH_DIR/otp-config.json"
cp -f "$CFG_DIR/router-config.json" "$GRAPH_DIR/router-config.json"

# Marker so operators know this is demo, not Ireland.
cat >"$GRAPH_DIR/README.txt" <<EOF
Voynelo xx-aurora OTP tiny graph (SYNTHETIC / DEMO). # pragma: allowlist secret
Built from fixtures/synthetic/aurora GTFS + OSM. # pragma: allowlist secret
Not a nationwide Ireland graph. Do not claim live NTA coverage.
EOF

echo "==> Input sizes"
wc -c "$GRAPH_DIR/aurora-gtfs.zip" "$GRAPH_DIR/aurora-tiny.osm" | sed 's|^|    |'

echo "==> Building graph with $IMAGE (may take a minute)"
# OTP container working directory is /var/opentripplanner
docker run --rm \
  --name voynelo-otp-build-aurora  # pragma: allowlist secret \
  -e JAVA_TOOL_OPTIONS="${OTP_BUILD_JAVA_OPTS:--Xmx2G}" \
  -v "$GRAPH_DIR:/var/opentripplanner" \
  "$IMAGE" --build --save

if [[ ! -f "$GRAPH_DIR/graph.obj" ]]; then
  echo "graph.obj was not produced in $GRAPH_DIR" >&2
  ls -la "$GRAPH_DIR" >&2 || true
  exit 1
fi

echo "==> Build complete"
ls -lh "$GRAPH_DIR/graph.obj" | sed 's|^|    |'
echo "Serve with: make serve-otp-aurora"
echo "Or:        docker compose --profile otp up otp"
