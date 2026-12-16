#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
source .cursor/lib/common.sh
voynelo_export_env # pragma: allowlist secret
echo "==> Bootstrap Phase 0"
bash scripts/verify-dev-environment.sh || {
  echo "Environment verification reported issues; continuing bootstrap of project wrappers." >&2
}
if [[ -x backend/gradlew ]]; then
  (cd backend && ./gradlew --no-daemon help)
fi
if [[ -x mobile/gradlew ]]; then
  (cd mobile && ./gradlew --no-daemon help)
fi
voynelo_start_docker # pragma: allowlist secret
voynelo_docker pull "$VOYNELO_POSTGIS_IMAGE" # pragma: allowlist secret
voynelo_docker pull "$VOYNELO_OTP_IMAGE" # pragma: allowlist secret
echo "Bootstrap complete."
