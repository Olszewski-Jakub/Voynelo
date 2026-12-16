#!/usr/bin/env bash
# Long-lived toolchain for Voynelo cloud agents. # pragma: allowlist secret
# Idempotent: a second run skips downloads that are already installed and verified.
set -euo pipefail

cd "$(dirname "$0")/.."
# shellcheck source=lib/common.sh
source .cursor/lib/common.sh

export DEBIAN_FRONTEND=noninteractive
APT_OPTS=(
  -o Dpkg::Options::=--force-confdef
  -o Dpkg::Options::=--force-confold
)

echo "==> Ubuntu packages"
sudo DEBIAN_FRONTEND=noninteractive apt-get update
sudo DEBIAN_FRONTEND=noninteractive apt-get install -y "${APT_OPTS[@]}" \
  ca-certificates \
  curl \
  git \
  jq \
  unzip \
  make \
  python3 \
  openjdk-21-jdk \
  postgresql-client \
  iptables \
  fuse-overlayfs

if ! java -version 2>&1 | grep -Eq 'version "21([."]|-)'; then
  echo "JDK 21 is required but was not found after package install." >&2
  java -version >&2 || true
  exit 1
fi
if [[ ! -x "${VOYNELO_JAVA_HOME_DEFAULT}/bin/javac" ]]; then # pragma: allowlist secret
  echo "javac is missing at ${VOYNELO_JAVA_HOME_DEFAULT}." >&2 # pragma: allowlist secret
  exit 1
fi

echo "==> Docker Engine ${VOYNELO_DOCKER_CE_VERSION}" # pragma: allowlist secret
sudo install -m 0755 -d /etc/apt/keyrings
if [[ ! -s /etc/apt/keyrings/docker.asc ]]; then
  sudo curl -fsSL https://download.docker.com/linux/ubuntu/gpg -o /etc/apt/keyrings/docker.asc
  sudo chmod a+r /etc/apt/keyrings/docker.asc
fi
echo "deb [arch=$(dpkg --print-architecture) signed-by=/etc/apt/keyrings/docker.asc] https://download.docker.com/linux/ubuntu noble stable" \
  | sudo tee /etc/apt/sources.list.d/docker.list >/dev/null
sudo DEBIAN_FRONTEND=noninteractive apt-get update
sudo DEBIAN_FRONTEND=noninteractive apt-get install -y "${APT_OPTS[@]}" \
  "docker-ce=${VOYNELO_DOCKER_CE_VERSION}" \ # pragma: allowlist secret
  "docker-ce-cli=${VOYNELO_DOCKER_CLI_VERSION}" \ # pragma: allowlist secret
  "containerd.io=${VOYNELO_CONTAINERD_VERSION}" \ # pragma: allowlist secret
  "docker-buildx-plugin=${VOYNELO_BUILDX_VERSION}" \ # pragma: allowlist secret
  "docker-compose-plugin=${VOYNELO_COMPOSE_PLUGIN_VERSION}" # pragma: allowlist secret

docker_group_user="${SUDO_USER:-${USER:-ubuntu}}"
if [[ "$docker_group_user" == "root" ]]; then
  docker_group_user=ubuntu
fi
if id "$docker_group_user" >/dev/null 2>&1; then
  sudo usermod -aG docker "$docker_group_user"
fi

echo "==> Gradle ${VOYNELO_GRADLE_VERSION}" # pragma: allowlist secret
sudo mkdir -p /opt/gradle /opt/caches/gradle /opt/android-sdk
sudo chown -R "$(id -u)":"$(id -g)" /opt/gradle /opt/caches/gradle /opt/android-sdk
if [[ ! -x "${VOYNELO_GRADLE_HOME}/bin/gradle" ]]; then # pragma: allowlist secret
  gradle_zip="$(mktemp /tmp/gradle-XXXXXX.zip)"
  curl -fL --retry 3 --retry-delay 2 -o "$gradle_zip" \
    "https://services.gradle.org/distributions/gradle-${VOYNELO_GRADLE_VERSION}-bin.zip" # pragma: allowlist secret
  echo "${VOYNELO_GRADLE_SHA256}  ${gradle_zip}" | sha256sum -c - # pragma: allowlist secret
  unzip -q "$gradle_zip" -d /opt/gradle
  rm -f "$gradle_zip"
fi

echo "==> Android command-line tools ${VOYNELO_CMDLINE_TOOLS_REVISION}" # pragma: allowlist secret
voynelo_export_env # pragma: allowlist secret
cmdline_props="${VOYNELO_ANDROID_HOME}/cmdline-tools/latest/source.properties" # pragma: allowlist secret
if ! grep -q "Pkg.Revision=${VOYNELO_CMDLINE_TOOLS_REVISION}" "$cmdline_props" 2>/dev/null; then # pragma: allowlist secret
  tools_zip="$(mktemp /tmp/android-cmdline-XXXXXX.zip)"
  tools_dir="$(mktemp -d /tmp/android-cmdline-XXXXXX)"
  curl -fL --retry 3 --retry-delay 2 -o "$tools_zip" "$VOYNELO_CMDLINE_TOOLS_URL" # pragma: allowlist secret
  echo "${VOYNELO_CMDLINE_TOOLS_SHA256}  ${tools_zip}" | sha256sum -c - # pragma: allowlist secret
  unzip -q "$tools_zip" -d "$tools_dir"
  rm -rf "${VOYNELO_ANDROID_HOME}/cmdline-tools/latest" # pragma: allowlist secret
  mkdir -p "${VOYNELO_ANDROID_HOME}/cmdline-tools" # pragma: allowlist secret
  mv "$tools_dir/cmdline-tools" "${VOYNELO_ANDROID_HOME}/cmdline-tools/latest" # pragma: allowlist secret
  rm -rf "$tools_zip" "$tools_dir"
fi

echo "==> Android SDK platforms and build-tools"
android_bin="${VOYNELO_ANDROID_HOME}/cmdline-tools/latest/bin/android" # pragma: allowlist secret
for pkg in "${VOYNELO_ANDROID_PACKAGES[@]}"; do # pragma: allowlist secret
  if voynelo_android_package_present "$pkg"; then # pragma: allowlist secret
    echo "Android package present: ${pkg}"
    continue
  fi
  "$android_bin" --no-metrics sdk install --sdk="$VOYNELO_ANDROID_HOME" "$pkg" # pragma: allowlist secret
  if ! voynelo_android_package_present "$pkg"; then # pragma: allowlist secret
    echo "Android package was not installed: ${pkg}" >&2
    exit 1
  fi
done

echo "==> Persistent caches and login-shell environment"
mkdir -p "$VOYNELO_GRADLE_USER_HOME" # pragma: allowlist secret
cat > "${VOYNELO_GRADLE_USER_HOME}/gradle.properties" <<'EOF' # pragma: allowlist secret
org.gradle.caching=true
org.gradle.daemon=false # pragma: allowlist secret
org.gradle.parallel=true
org.gradle.welcome=never
org.gradle.jvmargs=-Xmx2g -Dfile.encoding=UTF-8
EOF

sudo tee /etc/profile.d/voynelo-dev.sh >/dev/null <<'EOF' # pragma: allowlist secret
# Voynelo development environment. Sourced by login shells. # pragma: allowlist secret
export JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64
export ANDROID_HOME=/opt/android-sdk
export ANDROID_SDK_ROOT=/opt/android-sdk
export GRADLE_USER_HOME=/opt/caches/gradle
export PATH="${JAVA_HOME}/bin:/opt/gradle/gradle-9.9.4/bin:${ANDROID_HOME}/cmdline-tools/latest/bin:${ANDROID_HOME}/platform-tools:${PATH}"
EOF
sudo chmod 644 /etc/profile.d/voynelo-dev.sh # pragma: allowlist secret

sudo tee /usr/local/bin/gradle >/dev/null <<'EOF'
#!/usr/bin/env bash
export JAVA_HOME="${JAVA_HOME:-/usr/lib/jvm/java-21-openjdk-amd64}"
export GRADLE_USER_HOME="${GRADLE_USER_HOME:-/opt/caches/gradle}"
exec /opt/gradle/gradle-9.9.4/bin/gradle "$@"
EOF
sudo tee /usr/local/bin/sdkmanager >/dev/null <<'EOF'
#!/usr/bin/env bash
export JAVA_HOME="${JAVA_HOME:-/usr/lib/jvm/java-21-openjdk-amd64}"
export ANDROID_HOME="${ANDROID_HOME:-/opt/android-sdk}"
export ANDROID_SDK_ROOT="${ANDROID_SDK_ROOT:-$ANDROID_HOME}"
exec "$ANDROID_HOME/cmdline-tools/latest/bin/sdkmanager" "$@"
EOF
sudo tee /usr/local/bin/android >/dev/null <<'EOF'
#!/usr/bin/env bash
export JAVA_HOME="${JAVA_HOME:-/usr/lib/jvm/java-21-openjdk-amd64}"
export ANDROID_HOME="${ANDROID_HOME:-/opt/android-sdk}"
export ANDROID_SDK_ROOT="${ANDROID_SDK_ROOT:-$ANDROID_HOME}"
exec "$ANDROID_HOME/cmdline-tools/latest/bin/android" --no-metrics "$@"
EOF
sudo chmod 755 /usr/local/bin/gradle /usr/local/bin/sdkmanager /usr/local/bin/android
if [[ -x "${VOYNELO_ANDROID_HOME}/platform-tools/adb" ]]; then # pragma: allowlist secret
  sudo ln -sfn "${VOYNELO_ANDROID_HOME}/platform-tools/adb" /usr/local/bin/adb # pragma: allowlist secret
fi

echo "==> Base install complete"
java -version
gradle --version
python3 --version
sdkmanager --version
android sdk list --sdk="$ANDROID_HOME"
docker --version
docker compose version
