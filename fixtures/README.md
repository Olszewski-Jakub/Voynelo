# Fixtures <!-- pragma: allowlist secret -->

All data under this directory is **synthetic** unless a file explicitly documents a redistributable external licence.

- `synthetic/` — invented operators, stops and feeds for deterministic tests
- Never point default CI or `make test` at live provider APIs

## Aurora schedule pack (Phase 1)

Complete labelled GTFS for region `xx-aurora` lives under
`synthetic/aurora/gtfs/`. Build and validate: <!-- pragma: allowlist secret -->

```bash
make pack-aurora-gtfs
make validate-aurora-gtfs
```

See `synthetic/aurora/README.md` and `synthetic/aurora/LICENCE.md`. <!-- pragma: allowlist secret -->
Realtime protobuf remains Phase 2; tiny OSM extract remains Phase 3 notes only.
