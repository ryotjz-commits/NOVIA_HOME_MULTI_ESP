# NOVIA HOME APK v2.2.11-rc1 — Stability Patch

This is a source-level stability candidate based on the supplied v2.2.10 Theme Studio CompileFix archive. It is not a compiled or device-tested release.

## Applied changes

1. Added shared relay Virtual Pin validation:
   - Exactly one pin per configured relay.
   - Rejects empty or malformed pins.
   - Rejects duplicate pins (numeric normalization also catches V01 vs V1).
   - Detects whether a device's relay mappings overlap V4–V23, the N2 timer/schedule range.
2. Applied the same format/uniqueness validation in the Blynk HTTPS adapter so invalid mappings cannot bypass the configuration form. Generic devices may still use V4–V23 for relays; in that case the APK disables the N2 automation panel for that device instead of breaking relay connectivity.
3. A Blynk poll counts as successful only when its response can be parsed as a valid ON/OFF relay state.
4. The local ESP32 dashboard is now a fallback status source only when the last valid Blynk read is older than 15 seconds. This prevents concurrent Blynk/local readers from repeatedly overwriting one another while allowing local fallback after a Blynk outage.
5. Schedule writes now disable the schedule first, update both time fields, and re-enable only after both writes succeed. A failed intermediate write leaves the schedule disabled instead of running a partially updated schedule.
6. Cleans up the per-device last-success timestamp when a device is deleted.
7. Bumped the candidate version to 2.2.11-rc1 (versionCode 25) to distinguish this source patch from the tested v2.2.10 baseline.

## Not changed / requires firmware integration test

- Timer/schedule pin contract was cross-checked against the latest supplied N2 Backup & Restore V1 firmware source: V4–V7 timer commands, V8–V11 ON minute, V12–V15 OFF minute, V16–V19 enable, and V20–V23 six-field CSV status. Firmware publishes status every 10 seconds and on reconnect. The firmware supports four automation channels; the APK mirrors that limit.
- Multi-step schedule writes are still separate HTTPS updates, but the APK now uses a disable-update-reenable fail-safe sequence. True atomicity still requires firmware-side staging/commit support.
- Countdown restoration behavior after process death.
- Power Monitor remains an estimate from configured watts and observed relay states, not an actual power meter.
- Cleartext HTTP policy for local ESP32 access. Tightening it needs a tested Android network-security configuration so local dashboard access is not broken.
- MQTT protocol adapters. The APK remains HTTPS-only; legacy MQTT records are retained for compatibility and are not live MQTT transports.

## Validation status

- Static source review: performed.
- Pure Kotlin relay-pin validator compile/test: performed separately.
- Android Gradle build: not run in this environment (archive has no Gradle wrapper; the CI workflow can run `gradle assembleDebug`).
- Physical device / Blynk / ESP32 integration test: not performed.
