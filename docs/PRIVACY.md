# Privacy notes (Ireland MVP) <!-- pragma: allowlist secret -->

**Status:** DRAFT product privacy posture — not a legal privacy policy.  
**Updated:** 16 December 2026 (Europe/Dublin)

## Defaults

- No user registration or accounts
- Favourites and recent UI state stay on-device (Room / local store); no server sync
- Precise travel histories are not collected by default
- Location permission is optional; denial keeps the selected stop or the labelled demo origin
- Device location, when granted, is a one-shot Nearby or Plan origin held in memory — not logged as a travel history and not uploaded as a user track

## What the backend stores

- Published schedule snapshots and optional synthetic or opt-in realtime feeds
- Public vehicle observation history with bounded retention (default 14 days)
- Operational metrics/logs without query strings or Authorization headers

## Gaps / human follow-ups before store publish

- Formal privacy policy and store listing copy
- Data-protection review for any future analytics
- Confirm map tile provider terms (OpenFreeMap is demo-only today)
- Live NTA enablement remains credential- and licence-gated
