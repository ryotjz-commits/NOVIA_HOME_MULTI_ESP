# NOVIA HOME Android — MQTT-only cleanup 2.4.5

## Changes

- Removed the HTTPS cloud adapter and its source file.
- Removed the protocol chooser and legacy credential/Virtual Pin fields from the device form and Android entity.
- Replaced the generic multi-protocol factory with a single MQTT adapter factory.
- Removed old automation pseudo-pin mapping from the app's runtime path. Timer, cancel, schedule, and automation-state reads now use explicit channel-based MQTT methods.
- Schedule save now sends one complete schedule command rather than a series of separate channel-field writes.
- Removed obsolete Blynk-specific migration/history documents and refreshed the Android/Firmware README files.
- Added Room migration 3→4 to remove old integration columns and the protocol selector column while retaining MQTT device settings and relay history.
- Firmware active source was already MQTT-only. Its NVS initialization intentionally removes old cloud-token and relay-mapping keys so obsolete credentials are purged from existing devices.

## Database migration behavior

Existing MQTT device rows retain their broker host, port, username, encrypted password, client ID, TLS setting, topic setting, relay names, and monitoring interval. Old non-MQTT rows are retained as device records but receive empty MQTT host/username/password fields and the EMQX TLS port default; configure their MQTT broker credentials before use.

## Verification

- Static search: no active Blynk adapter, UI, protocol selector, or Virtual Pin automation code remains in Android source.
- Room 3→4 SQL was exercised against a representative SQLite database containing one MQTT row and one old non-MQTT row; MQTT settings were preserved and obsolete fields were removed.
- Kotlin parser check reported no syntax diagnostics. A full Android Gradle build was not run because Gradle/Gradle Wrapper is not available in this environment.
- Firmware functional source was not changed in this cleanup; its build and hardware integration still require CI and device testing.
