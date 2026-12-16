# ADR 0002 — Kotlin Multiplatform with native UI

## Status

Accepted (Phase 0)

## Context

Product requires native SwiftUI and Jetpack Compose, shared business logic, and
no Flutter/React Native.

## Decision

Share domain/data/presentation logic in `mobile/shared` (Koin, Ktor, Room
foundation, Control). Keep UI in `androidApp` and `iosApp`.

## Compatibility notes

- Control: `at.florianschuster.control:control-core:2.1.0` verified at compile
  time and wired for coverage state.
- AGP 9.5.3 currently uses temporary `android.builtInKotlin=false` / <!-- pragma: allowlist secret -->
  `android.newDsl=false` flags until full migration to <!-- pragma: allowlist secret -->
  `com.android.kotlin.multiplatform.library`.
- Room entity is present; full KSP DAO codegen is deferred to keep Phase 0
  builds reliable across targets.
