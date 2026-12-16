# ADR 0007 — Linux and macOS verification responsibilities

## Status

Accepted (Phase 0)

## Context

Cursor Linux agents cannot run Xcode.

## Decision

- Linux verifies backend, PostGIS, shared KMP (Android/JVM), Android APK, smoke
- macOS GitHub Actions verifies Kotlin/Native iOS framework + Xcode project
- Document iOS as configured vs verified distinctly

## Consequences

- PR must not claim iOS success from Linux alone
- `.github/workflows/ios.yml` is required evidence path
