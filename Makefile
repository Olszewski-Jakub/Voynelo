.PHONY: bootstrap dev test verify smoke down help

ROOT := $(abspath $(dir $(lastword $(MAKEFILE_LIST))))
export JAVA_HOME ?= /usr/lib/jvm/java-21-openjdk-amd64
export ANDROID_HOME ?= /opt/android-sdk
export ANDROID_SDK_ROOT ?= $(ANDROID_HOME)
export GRADLE_USER_HOME ?= /opt/caches/gradle

help:
	@echo "Voynelo Phase 0 targets:" # pragma: allowlist secret
	@echo "  make bootstrap  - toolchain checks + gradle wrapper warm + compose pull"
	@echo "  make dev        - start PostGIS (fixture mode); OTP not started" # pragma: allowlist secret
	@echo "  make test       - backend + shared KMP + Android unit tests"
	@echo "  make verify     - test + Android assembleDebug + migration/API checks"
	@echo "  make smoke      - start deps, run backend, hit /v1/coverage"
	@echo "  make down       - stop Compose services"

bootstrap:
	bash "$(ROOT)/scripts/bootstrap.sh"

dev:
	bash "$(ROOT)/.cursor/start.sh"

test:
	cd "$(ROOT)/backend" && ./gradlew test --no-daemon
	cd "$(ROOT)/mobile" && ./gradlew :shared:testDebugUnitTest :androidApp:testDebugUnitTest --no-daemon

verify:
	bash "$(ROOT)/scripts/verify.sh"

smoke:
	bash "$(ROOT)/scripts/smoke.sh"

down:
	cd "$(ROOT)" && docker compose down
