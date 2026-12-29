# P17 — Universal Configuration Integrity & Migration Engine

## Scope implemented

- Accepts the current `novia-home-universal` v1 document.
- Adds a compatibility migration for the initial unversioned v0 shape: fills `version=1` and optional broker/device defaults before normal validation.
- Preview reports migration notes and endpoint conflicts separately; it also scans literal topic-like config fields and warns when the same literal topic appears in multiple components. Wildcard/template topics are not treated as literal collisions.
- Preview remains read-only. Apply reparses/revalidates immediately before writing and creates broker, default dashboard, devices and components in one Room transaction. A failed transaction rolls back all imported rows.
- UI displays migration notes, conflict details and dry-run status.
- Existing credential rejection and the 1 MB input limit remain in force.

## Deliberate safety boundaries

- Import remains **additive-only**. Merge/overwrite/skip are not enabled in P17 because safe merge needs stable cross-install identity and explicit per-record semantics; silently merging by display name or device ID could attach components to the wrong device.
- Backup-before-apply is not claimed: the current export API is broker-scoped and an imported broker endpoint conflict prevents an in-place restore. A proper backup/restore workflow needs a separate snapshot identity and restore policy.
- Runtime sessions are not modified by this importer. It inserts new broker accounts and owned records; it does not mutate active broker/device/component rows. Runtime reconnection behavior still needs device/emulator verification.
- Topic collision scan is advisory only because some MQTT designs intentionally share topics and the schema does not define a universal direction/ownership policy.

## Validation status

Static source checks and ZIP integrity are performed for this delivery. Android compilation, Room runtime transaction tests, migration fixtures, and MQTT integration tests require an Android SDK/build environment and are not claimed here.
