#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
source .cursor/lib/common.sh
voynelo_export_env # pragma: allowlist secret
echo "==> Backend check"
(cd backend && ./gradlew check --no-daemon)
echo "==> Mobile shared tests + Android debug APK"
(cd mobile && ./gradlew :shared:testDebugUnitTest :androidApp:assembleDebug --no-daemon)
echo "==> English string catalogs"
bash scripts/check-string-catalogs.sh
echo "==> verify-dev-environment (toolchain)"
bash scripts/verify-dev-environment.sh
echo "Verify complete."
