# pragma: allowlist secret
#!/usr/bin/env bash
# Serve the pre-built xx-aurora OTP tiny graph on 127.0.0.1:8081 (GraphQL).
set -euo pipefail

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
GRAPH_DIR="${OTP_GRAPH_DIR:-$ROOT/data/graphs/aurora}"
IMAGE="${OTP_IMAGE:-opentripplanner/opentripplanner:2.10.0}"
PORT="${OTP_HOST_PORT:-8081}"

if [[ ! -f "$GRAPH_DIR/graph.obj" ]]; then
  echo "No graph.obj at $GRAPH_DIR — run: make build-otp-graph-aurora" >&2
  exit 1
fi

echo "==> Serving Aurora OTP graph from $GRAPH_DIR on 127.0.0.1:${PORT}"
echo "    GraphQL: http://127.0.0.1:${PORT}/otp/gtfs/v1"
echo "    Health : http://127.0.0.1:${PORT}/otp/actuators/health"

exec docker run --rm \
  --name voynelo-otp-aurora  # pragma: allowlist secret \
  -e JAVA_TOOL_OPTIONS="${OTP_SERVE_JAVA_OPTS:--Xmx2G}" \
  -p "127.0.0.1:${PORT}:8080" \
  -v "$GRAPH_DIR:/var/opentripplanner" \
  "$IMAGE" --load --serve
