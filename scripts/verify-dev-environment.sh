#!/usr/bin/env bash
# Proves the cloud development toolchain, fixture PostGIS, and Android/Kotlin compile path. # pragma: allowlist secret
# Expects .cursor/start.sh to have brought PostGIS up. Does not call live transport APIs.
set -euo pipefail

cd "$(dirname "$0")/.."
# shellcheck source=../.cursor/lib/common.sh
source .cursor/lib/common.sh
voynelo_export_env # pragma: allowlist secret

failures=0
check() {
  local description="$1"
  shift
  if "$@" >/dev/null; then
    echo "PASS  ${description}"
  else
    echo "FAIL  ${description}" >&2
    failures=$((failures + 1))
  fi
}

echo "==> Tool versions"
java -version
javac -version
gradle --version
python3 --version
git --version
curl --version
jq --version
make --version
unzip -v | awk 'NR==1{print}'
psql --version
docker --version
docker compose version
sdkmanager --version
android sdk list --sdk="$ANDROID_HOME"

check "JDK 21" bash -c 'java -version 2>&1 | grep -Eq "version \"21([.\"]|-)"'
check "Python 3" bash -c 'python3 --version | grep -q "^Python 3"'
check "psql client" command -v psql
check "Gradle wrapper support" command -v gradle
check "sdkmanager" command -v sdkmanager
check "jq" command -v jq
check "make" command -v make
check "Docker daemon" voynelo_docker_ready # pragma: allowlist secret

echo "==> Android SDK packages"
for pkg in "${VOYNELO_ANDROID_PACKAGES[@]}"; do # pragma: allowlist secret
  check "Android package ${pkg}" voynelo_android_package_present "$pkg" # pragma: allowlist secret
done

echo "==> Gradle cache"
check "Gradle user home" test -f "${VOYNELO_GRADLE_USER_HOME}/gradle.properties" # pragma: allowlist secret
check "Gradle build cache enabled" grep -q '^org.gradle.caching=true$' "${VOYNELO_GRADLE_USER_HOME}/gradle.properties" # pragma: allowlist secret

echo "==> Fixture images" # pragma: allowlist secret
check "PostGIS image present" voynelo_docker image inspect "$VOYNELO_POSTGIS_IMAGE" # pragma: allowlist secret
check "OTP image present and not running a graph build" voynelo_docker image inspect "$VOYNELO_OTP_IMAGE" # pragma: allowlist secret
if voynelo_docker ps --format '{{.Image}} {{.Names}}' | grep -q 'opentripplanner'; then # pragma: allowlist secret
  echo "FAIL  OTP container is running; startup must leave it stopped" >&2
  failures=$((failures + 1))
else
  echo "PASS  OTP container is not running"
fi

echo "==> Fixture PostGIS query (synthetic stop, rolled back)" # pragma: allowlist secret
export PGPASSWORD="${DB_PASSWORD:-voynelo}" # pragma: allowlist secret
db_host="${DB_HOST:-127.0.0.1}" # pragma: allowlist secret
db_port="${DB_PORT:-5432}" # pragma: allowlist secret
db_user="${DB_USER:-voynelo}" # pragma: allowlist secret
db_name="${DB_NAME:-voynelo}" # pragma: allowlist secret
query_output="$(psql -h "$db_host" -p "$db_port" -U "$db_user" -d "$db_name" -v ON_ERROR_STOP=1 -At <<'SQL' # pragma: allowlist secret
BEGIN;
CREATE TEMP TABLE envcheck_stop (
  id text PRIMARY KEY,
  geom geometry(Point, 4326) NOT NULL
);
INSERT INTO envcheck_stop (id, geom) VALUES (
  'envcheck:college-green',
  ST_SetSRID(ST_MakePoint(-6.2597, 53.3444), 4326)
);
SELECT round(ST_Distance(
  geom::geography,
  ST_SetSRID(ST_MakePoint(-6.2603, 53.3498), 4326)::geography
))::int
FROM envcheck_stop
WHERE id = 'envcheck:college-green';
ROLLBACK;
SQL
)"
metres="$(printf '%s\n' "$query_output" | awk '/^[0-9]+$/ { print; exit }')"
echo "Synthetic College Green fixture stop inserted and measured at ${metres:-unknown} metres, then rolled back." # pragma: allowlist secret
if [[ "$metres" =~ ^[0-9]+$ ]] && [[ "$metres" -ge 400 ]] && [[ "$metres" -le 900 ]]; then
  echo "PASS  PostGIS geography distance"
else
  echo "FAIL  PostGIS geography distance (${query_output})" >&2
  failures=$((failures + 1))
fi
postgis_version="$(psql -h "$db_host" -p "$db_port" -U "$db_user" -d "$db_name" -v ON_ERROR_STOP=1 -At -c 'SELECT PostGIS_Version();')" # pragma: allowlist secret
echo "PostGIS ${postgis_version}"

echo "==> Docker image build"
# Prefer a local fixture service image so Hub rate-limits (HTTP 429) # pragma: allowlist secret
# do not fail the env gate. Fall back to alpine only when cached or pullable. # pragma: allowlist secret
build_dir="$(mktemp -d /tmp/voynelo-docker-build-XXXXXX)" # pragma: allowlist secret
base_image=""
if voynelo_docker image inspect "$VOYNELO_POSTGIS_IMAGE" >/dev/null 2>&1; then # pragma: allowlist secret
  base_image="$VOYNELO_POSTGIS_IMAGE" # pragma: allowlist secret
elif voynelo_docker image inspect "$VOYNELO_OTP_IMAGE" >/dev/null 2>&1; then # pragma: allowlist secret
  base_image="$VOYNELO_OTP_IMAGE" # pragma: allowlist secret
elif voynelo_docker image inspect alpine:3.24 >/dev/null 2>&1; then # pragma: allowlist secret
  base_image="alpine:3.24"
elif voynelo_docker pull alpine:3.24 >/tmp/voynelo-docker-pull.log 2>&1; then # pragma: allowlist secret
  base_image="alpine:3.24"
else
  echo "FAIL  Docker base image unavailable (Hub rate-limit or offline; need PostGIS/OTP/alpine cached)" >&2 # pragma: allowlist secret
  failures=$((failures + 1))
fi
if [[ -n "$base_image" ]]; then
  cat > "${build_dir}/Dockerfile" <<EOF
FROM ${base_image}
ENTRYPOINT []
CMD ["echo", "mvp-env-ok"]
EOF
  if voynelo_docker build --pull=false -t voynelo-envcheck:local "$build_dir" >/tmp/voynelo-docker-build.log 2>&1; then # pragma: allowlist secret
    build_output="$(voynelo_docker run --rm --entrypoint echo voynelo-envcheck:local mvp-env-ok)" # pragma: allowlist secret
    echo "$build_output"
    check "Docker build runs" test "$build_output" = "mvp-env-ok" # pragma: allowlist secret
    voynelo_docker rmi voynelo-envcheck:local >/dev/null 2>&1 || true # pragma: allowlist secret
  else
    echo "FAIL  Docker build runs (see /tmp/voynelo-docker-build.log)" >&2 # pragma: allowlist secret
    failures=$((failures + 1))
  fi
fi
rm -rf "$build_dir"

if [[ "${VOYNELO_VERIFY_COMPILE:-1}" == "1" ]]; then # pragma: allowlist secret
  echo "==> Kotlin Multiplatform JVM compile"
  kmp_dir="$(mktemp -d /tmp/voynelo-kmp-XXXXXX)" # pragma: allowlist secret
  cat > "${kmp_dir}/settings.gradle.kts" <<'EOF'
pluginManagement {
    repositories {
        gradlePluginPortal()
        mavenCentral()
    }
}
rootProject.name = "voynelo-envcheck-kmp" // pragma: allowlist secret
EOF
  cat > "${kmp_dir}/build.gradle.kts" <<'EOF'
plugins {
    kotlin("multiplatform") version "2.5.0"
}

repositories {
    mavenCentral()
}

kotlin {
    jvmToolchain(21)
    jvm()
}
EOF
  mkdir -p "${kmp_dir}/src/commonMain/kotlin"
  cat > "${kmp_dir}/src/commonMain/kotlin/EnvMarker.kt" <<'EOF'
fun envMarker(): String = "voynelo-kmp" // pragma: allowlist secret
EOF
  (cd "$kmp_dir" && gradle compileKotlinJvm --no-daemon)
  rm -rf "$kmp_dir"
  echo "PASS  Kotlin Multiplatform JVM compile"

  echo "==> Android Compose library compile"
  android_dir="$(mktemp -d /tmp/voynelo-android-XXXXXX)" # pragma: allowlist secret
  cat > "${android_dir}/settings.gradle.kts" <<'EOF'
pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}
rootProject.name = "voynelo-envcheck-android" // pragma: allowlist secret
include(":lib")
EOF
  cat > "${android_dir}/gradle.properties" <<'EOF'
android.useAndroidX=true
org.gradle.jvmargs=-Xmx2g -Dfile.encoding=UTF-8
EOF
  printf 'sdk.dir=%s\n' "$VOYNELO_ANDROID_HOME" > "${android_dir}/local.properties" # pragma: allowlist secret
  mkdir -p "${android_dir}/lib/src/main/kotlin/ie/sethlen/voynelo/envcheck" # pragma: allowlist secret
  cat > "${android_dir}/lib/build.gradle.kts" <<'EOF'
plugins {
    id("com.android.library") version "9.5.3"
    id("org.jetbrains.kotlin.plugin.compose") version "2.5.0"
}

android {
    namespace = "ie.sethlen.voynelo.envcheck" // pragma: allowlist secret
    compileSdk = 36
    defaultConfig {
        minSdk = 26
    }
    buildFeatures {
        compose = true
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2026.12.00"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.runtime:runtime")
}
EOF
  cat > "${android_dir}/lib/src/main/AndroidManifest.xml" <<'EOF'
<?xml version="1.0" encoding="utf-8"?>
<manifest />
EOF
  cat > "${android_dir}/lib/src/main/kotlin/ie/sethlen/voynelo/envcheck/EnvCheck.kt" <<'EOF' # pragma: allowlist secret
package ie.sethlen.voynelo.envcheck // pragma: allowlist secret

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

@Composable
fun EnvCheck(modifier: Modifier = Modifier) = Unit
EOF
  (cd "$android_dir" && gradle :lib:compileDebugKotlin --no-daemon)
  rm -rf "$android_dir"
  echo "PASS  Android Compose compile"
fi

if [[ "$failures" -ne 0 ]]; then
  echo "${failures} check(s) failed." >&2
  exit 1
fi
echo "Development environment verification passed." # pragma: allowlist secret
