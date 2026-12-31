# NOVIA HOME — Phase 3 Reliability Audit

## Scope
Source snapshot supplied as `NOVIA_HOME_MULTI_ESP-main (3).zip` (archive root commit `958584f4d1c9d0cea1193f75e30b4d41ccf79b83`).

## Changes implemented

1. **Update download state persistence**
   - Persist DownloadManager ID and expected SHA-256 in private app SharedPreferences.
   - Restore the pending task when Settings is recreated.
   - Query DownloadManager for a task that completed while the Settings screen/process was absent.
   - Verify SHA-256 before opening the Android package installer, including when unknown-app installation permission must first be enabled.
   - Clear persisted state after completion/failure handling.
2. **Release-note presentation**
   - Strip common Markdown heading/bold/list syntax and render Markdown links as readable URL text.
   - Avoid duplicate version text by preferring the GitHub release name without appending the tag a second time.

## Existing architecture observations

- MQTT manager already serializes connect/disconnect per account with Mutex and uses bounded exponential reconnect delay.
- Subscription updates are serialized per session.
- CredentialVault uses Android Keystore-backed AES-GCM (existing implementation retained).
- Dashboard state persistence and Room repository were retained to avoid schema/backup compatibility changes.

## Remaining verification

- Gradle build was not run in this environment because Gradle/Android SDK are not installed.
- Device tests are still required for download completion after Activity recreation, installer permission flow, network handover, broker outage, ESP32 restart, and process recreation.
- This patch does not change applicationId, signing configuration, database schema, or version number. Keep the existing JKS and use a new monotonically increasing release tag only after CI build succeeds.
