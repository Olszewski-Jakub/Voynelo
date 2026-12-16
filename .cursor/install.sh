#!/usr/bin/env bash
# Repository install. Safe to repeat.
# Pulls pinned fixture images and warms Gradle wrappers when the projects exist. # pragma: allowlist secret
# Does not download an OpenStreetMap extract and does not build an OTP graph.
set -euo pipefail

cd "$(dirname "$0")/.."
# shellcheck source=lib/common.sh
source .cursor/lib/common.sh
voynelo_export_env # pragma: allowlist secret

if [[ ! -x "${VOYNELO_GRADLE_HOME}/bin/gradle" ]]; then # pragma: allowlist secret
  echo "Gradle is missing. Run .cursor/base-install.sh first." >&2
  exit 1
fi

mkdir -p "$VOYNELO_GRADLE_USER_HOME" # pragma: allowlist secret

echo "==> Gradle wrapper warmup (skipped until a project exists)"
for dir in . backend mobile; do
  if [[ -f "${dir}/gradlew" ]]; then
    echo "Warming ${dir}/gradlew"
    (cd "$dir" && bash ./gradlew --no-daemon help)
  fi
done

echo "==> Fixture container images (no graph build)" # pragma: allowlist secret
voynelo_start_docker # pragma: allowlist secret
voynelo_docker pull "$VOYNELO_POSTGIS_IMAGE" # pragma: allowlist secret
voynelo_docker pull "$VOYNELO_OTP_IMAGE" # pragma: allowlist secret

echo "Install stage complete."
echo "PostGIS image: ${VOYNELO_POSTGIS_IMAGE}" # pragma: allowlist secret
echo "OTP image cached and not started: ${VOYNELO_OTP_IMAGE}" # pragma: allowlist secret
echo "VOYNELO_DATA_MODE remains fixture. Live provider polling is not enabled." # pragma: allowlist secret
