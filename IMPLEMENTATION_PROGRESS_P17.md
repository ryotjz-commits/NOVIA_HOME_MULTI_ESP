# IMPLEMENTATION PROGRESS — P17

## Completed
1. Added v0 (unversioned) to v1 schema normalization.
2. Added migration notes to import preview.
3. Added structured endpoint conflict reporting.
4. Added advisory duplicate literal MQTT topic detection across imported components.
5. Kept preview read-only and apply atomic through Room `withTransaction`.
6. Apply reparses the source and rechecks broker endpoints inside the transaction, preventing preview/apply drift from bypassing the conflict guard.
7. Updated import dialog copy and preview rendering.

## Not included / deferred safely
- Merge and Skip strategies: deferred until stable identity and conflict semantics are defined.
- Pre-import backup and restore: deferred; current export is per-broker and not a transactionally paired restore snapshot.
- Runtime hot-reload/reconnect tests: not available in this environment.

## Verification
- Source-level assertions: pending final packaging check.
- ZIP integrity: checked during packaging.
- Android Gradle build: not run; Android SDK/Gradle build environment is unavailable here.
