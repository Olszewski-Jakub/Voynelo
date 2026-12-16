#!/usr/bin/env bash
# Per-boot services. Idempotent: Docker and Compose are started only when needed.
# Fixture mode only. OTP is not started and no national routing graph is built. # pragma: allowlist secret
set -euo pipefail

cd "$(dirname "$0")/.."
# shellcheck source=lib/common.sh
source .cursor/lib/common.sh
voynelo_export_env # pragma: allowlist secret

export VOYNELO_DATA_MODE=fixture # pragma: allowlist secret
export VOYNELO_ENABLE_LIVE_POLLING=false # pragma: allowlist secret

if [[ ! -f compose.yaml && ! -f compose.yml && ! -f docker-compose.yml && ! -f docker-compose.yaml ]]; then
  echo "No Compose file is present. Fixture services were not started." >&2 # pragma: allowlist secret
  exit 1
fi

voynelo_start_docker # pragma: allowlist secret
voynelo_docker compose version # pragma: allowlist secret
# Default services only. The otp profile is opt-in and is not started here.
VOYNELO_DATA_MODE=fixture voynelo_docker compose up -d --wait # pragma: allowlist secret
voynelo_docker compose ps # pragma: allowlist secret
echo "Fixture PostGIS is up. OpenTripPlanner was not started and no graph was built." # pragma: allowlist secret
echo "Inspect the cached OTP image with: docker compose --profile otp run --rm --no-deps otp --help"
