#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
# Keep all agent sessions in fixture mode unless the operator intentionally enables live access.
export VOYNELO_DATA_MODE=fixture
if [[ -f compose.yaml || -f compose.yml || -f docker-compose.yml || -f docker-compose.yaml ]]; then
  if ! command -v docker >/dev/null; then
    echo "Docker required for Compose; complete Cursor setup." >&2; exit 1
  fi
  if ! docker info >/dev/null 2>&1; then
    sudo service docker start
  fi
  docker compose version
  # The default Compose profile must contain only local fixture-mode dependencies.
  # Production/full-Ireland services belong in explicit opt-in profiles.
  VOYNELO_DATA_MODE=fixture docker compose up -d --wait
else
  echo "Bootstrap repo: Compose not yet generated (phase 0)."
fi
