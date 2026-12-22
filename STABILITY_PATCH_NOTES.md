# NOVIA HOME APK v2.2.11-rc2 — Connection Status Patch

This is a source-level candidate based on the user-tested v2.2.10 baseline and the v2.2.11-rc1 stability patch. It is not a compiled or device-tested release.

## Applied changes

1. Added shared relay Virtual Pin validation:
   - Exactly one pin per configured relay.
   - Rejects empty or malformed pins.
   - Rejects duplicate pins (numeric normalization also catches V01 vs V1).
   - Detects whether a device's relay mappings overlap V4–V23, the N2 timer/schedule range.
2. Applied the same format/uniqueness validation in the Blynk HTTPS adapter so invalid mappings cannot bypass the configuration form. Generic devices may still use V4–V23 for relays; in that case the APK disables the N2 automation panel for that device instead of breaking relay connectivity.
3. A Blynk relay-data poll counts as successful only when its response can be parsed as a valid ON/OFF relay state.
4. The local ESP32 dashboard remains a fallback source for relay/energy telemetry only when the last valid Blynk relay read is older than 15 seconds. It never determines ESP32-to-Blynk connection status.
5. Schedule writes now disable the schedule first, update both time fields, and re-enable only after both writes succeed. A failed intermediate write leaves the schedule disabled instead of running a partially updated schedule.
6. Cleans up the per-device last-success timestamp when a device is deleted.
7. Bumped the candidate version to 2.2.11-rc1 (versionCode 25) to distinguish the stability patch from the tested v2.2.10 baseline.
8. Added the official Blynk `isHardwareConnected` endpoint as the sole source of ESP32-to-Blynk connectivity status. A valid `true` means online; a valid `false` means the device is offline. A failed/invalid API response is shown as Cloud/API unavailable, not as device offline.
9. Added a separate 15-second status polling loop. A newly-added device stays unverified until the first valid status response. Relay datastream reads and local-dashboard fallback no longer overwrite connection status.
10. Monitoring UI now distinguishes Online, Offline, Cloud/API unavailable, and Not yet verified, and shows the last online time recorded during the current app session.
11. Bumped this follow-up candidate to 2.2.11-rc2 (versionCode 26).

## Not changed / requires firmware integration test

- Timer/schedule pin contract was cross-checked against the latest supplied N2 Backup & Restore V1 firmware source: V4–V7 timer commands, V8–V11 ON minute, V12–V15 OFF minute, V16–V19 enable, and V20–V23 six-field CSV status. Firmware publishes status every 10 seconds and on reconnect. The firmware supports four automation channels; the APK mirrors that limit.
- Multi-step schedule writes are still separate HTTPS updates, but the APK now uses a disable-update-reenable fail-safe sequence. True atomicity still requires firmware-side staging/commit support.
- Countdown restoration behavior after process death.
- Power Monitor remains an estimate from configured watts and observed relay states, not an actual power meter.
- Cleartext HTTP policy for local ESP32 access. Tightening it needs a tested Android network-security configuration so local dashboard access is not broken.
- Last-online timestamp is currently session-only and is reset when the app process restarts; it does not alter the device configuration database.
- MQTT protocol adapters. The APK remains HTTPS-only; legacy MQTT records are retained for compatibility and are not live MQTT transports.

## Validation status

- Static source review: performed.
- Pure Kotlin relay-pin validator compile/test: performed separately.
- Official endpoint contract checked against Blynk documentation: `GET /external/api/isHardwareConnected?token=...`, returning literal `true` or `false`.
- Android Gradle build: not run in this environment (archive has no Gradle wrapper and no installed Gradle binary; the CI workflow can run `gradle assembleDebug`).
- Physical device / Blynk / ESP32 integration test: not performed.

## Recommended rc2 device test

1. Add/configure an ESP32 that is not powered or is not connected to the router. It must not show Online; after the first valid Blynk status response it should show Offline.
2. Connect that ESP32 to Wi-Fi/Blynk. Within the next status poll (nominally 15 seconds), it should show Online.
3. Disconnect the ESP32 from the router while the phone remains online. Blynk should report `false`; the APK should show Offline after the next poll.
4. Keep the ESP32 online but disable the phone's internet. The APK should show Cloud/API unavailable, not ESP32 Offline.
5. Restore phone internet. The status should recover automatically without changing any device configuration.
6. Verify relay read/control, local dashboard fallback, timer, schedule, and Power Monitor remain functional.
