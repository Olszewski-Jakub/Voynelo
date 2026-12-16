#!/usr/bin/env bash
# Long-lived toolchain for Voynelo cloud agents.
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
if [[ ! -x "${VOYNELO_JAVA_HOME_DEFAULT}/bin/javac" ]]; then
  echo "javac is missing at ${VOYNELO_JAVA_HOME_DEFAULT}." >&2
  exit 1
fi

echo "==> Docker Engine ${VOYNELO_DOCKER_CE_VERSION}"
sudo install -m 0755 -d /etc/apt/keyrings
if [[ ! -s /etc/apt/keyrings/docker.asc ]]; then
  sudo curl -fsSL https://download.docker.com/linux/ubuntu/gpg -o /etc/apt/keyrings/docker.asc
  sudo chmod a+r /etc/apt/keyrings/docker.asc
fi
echo "deb [arch=$(dpkg --print-architecture) signed-by=/etc/apt/keyrings/docker.asc] https://download.docker.com/linux/ubuntu noble stable" \
  | sudo tee /etc/apt/sources.list.d/docker.list >/dev/null
sudo DEBIAN_FRONTEND=noninteractive apt-get update
sudo DEBIAN_FRONTEND=noninteractive apt-get install -y "${APT_OPTS[@]}" \
  "docker-ce=${VOYNELO_DOCKER_CE_VERSION}" \
  "docker-ce-cli=${VOYNELO_DOCKER_CLI_VERSION}" \
  "containerd.io=${VOYNELO_CONTAINERD_VERSION}" \
  "docker-buildx-plugin=${VOYNELO_BUILDX_VERSION}" \
  "docker-compose-plugin=${VOYNELO_COMPOSE_PLUGIN_VERSION}"

docker_group_user="${SUDO_USER:-${USER:-ubuntu}}"
if [[ "$docker_group_user" == "root" ]]; then
  docker_group_user=ubuntu
fi
if id "$docker_group_user" >/dev/null 2>&1; then
  sudo usermod -aG docker "$docker_group_user"
fi

echo "==> Gradle ${VOYNELO_GRADLE_VERSION}"
sudo mkdir -p /opt/gradle /opt/caches/gradle /opt/android-sdk
sudo chown -R "$(id -u)":"$(id -g)" /opt/gradle /opt/caches/gradle /opt/android-sdk
if [[ ! -x "${VOYNELO_GRADLE_HOME}/bin/gradle" ]]; then
  gradle_zip="$(mktemp /tmp/gradle-XXXXXX.zip)"
  curl -fL --retry 3 --retry-delay 2 -o "$gradle_zip" \
    "https://services.gradle.org/distributions/gradle-${VOYNELO_GRADLE_VERSION}-bin.zip"
  echo "${VOYNELO_GRADLE_SHA256}  ${gradle_zip}" | sha256sum -c -
  unzip -q "$gradle_zip" -d /opt/gradle
  rm -f "$gradle_zip"
fi

echo "==> Android command-line tools ${VOYNELO_CMDLINE_TOOLS_REVISION}"
voynelo_export_env
cmdline_props="${VOYNELO_ANDROID_HOME}/cmdline-tools/latest/source.properties"
if ! grep -q "Pkg.Revision=${VOYNELO_CMDLINE_TOOLS_REVISION}" "$cmdline_props" 2>/dev/null; then
  tools_zip="$(mktemp /tmp/android-cmdline-XXXXXX.zip)"
  tools_dir="$(mktemp -d /tmp/android-cmdline-XXXXXX)"
  curl -fL --retry 3 --retry-delay 2 -o "$tools_zip" "$VOYNELO_CMDLINE_TOOLS_URL"
  echo "${VOYNELO_CMDLINE_TOOLS_SHA256}  ${tools_zip}" | sha256sum -c -
  unzip -q "$tools_zip" -d "$tools_dir"
  rm -rf "${VOYNELO_ANDROID_HOME}/cmdline-tools/latest"
  mkdir -p "${VOYNELO_ANDROID_HOME}/cmdline-tools"
  mv "$tools_dir/cmdline-tools" "${VOYNELO_ANDROID_HOME}/cmdline-tools/latest"
  rm -rf "$tools_zip" "$tools_dir"
fi

echo "==> Android SDK platforms and build-tools"
android_bin="${VOYNELO_ANDROID_HOME}/cmdline-tools/latest/bin/android"
for pkg in "${VOYNELO_ANDROID_PACKAGES[@]}"; do
  if voynelo_android_package_present "$pkg"; then
    echo "Android package present: ${pkg}"
    continue
  fi
  "$android_bin" --no-metrics sdk install --sdk="$VOYNELO_ANDROID_HOME" "$pkg"
  if ! voynelo_android_package_present "$pkg"; then
    echo "Android package was not installed: ${pkg}" >&2
    exit 1
  fi
done

echo "==> Persistent caches and login-shell environment"
mkdir -p "$VOYNELO_GRADLE_USER_HOME"
cat > "${VOYNELO_GRADLE_USER_HOME}/gradle.properties" <<'EOF'
org.gradle.caching=true
org.gradle.daemon=false
org.gradle.parallel=true
org.gradle.welcome=never
org.gradle.jvmargs=-Xmx2g -Dfile.encoding=UTF-8
EOF

sudo tee /etc/profile.d/voynelo-dev.sh >/dev/null <<'EOF'
# Voynelo development environment. Sourced by login shells.
export JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64
export ANDROID_HOME=/opt/android-sdk
export ANDROID_SDK_ROOT=/opt/android-sdk
export GRADLE_USER_HOME=/opt/caches/gradle
export PATH="${JAVA_HOME}/bin:/opt/gradle/gradle-9.9.4/bin:${ANDROID_HOME}/cmdline-tools/latest/bin:${ANDROID_HOME}/platform-tools:${PATH}"
EOF
sudo chmod 644 /etc/profile.d/voynelo-dev.sh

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
if [[ -x "${VOYNELO_ANDROID_HOME}/platform-tools/adb" ]]; then
  sudo ln -sfn "${VOYNELO_ANDROID_HOME}/platform-tools/adb" /usr/local/bin/adb
fi

echo "==> Base install complete"
java -version
gradle --version
python3 --version
sdkmanager --version
android sdk list --sdk="$ANDROID_HOME"
docker --version
docker compose version
