# Novia Home UI Refactor - Stage 2

## Scope
This stage extracts the remaining page-level UI composables from `MainActivity.kt` into dedicated Kotlin source files. The visual implementation, parameters, callbacks, and underlying application/business logic are intentionally preserved.

## Files extracted

- `ui/local/LocalWebViewScreen.kt` — local ESP32 WebView screen and WebView lifecycle handling.
- `ui/monitoring/FleetMonitoringOverview.kt` — fleet-level monitoring overview.
- `ui/monitoring/DeviceMonitoringPanel.kt` — per-device monitoring panel and monitoring metric component.
- `ui/energy/PowerMonitorPanel.kt` — power monitoring UI, metrics, and relay watt configuration row.
- `ui/automation/AutomationPanel.kt` — timer/schedule UI, automation status components, and countdown helpers.
- `ui/history/HistoryDialog.kt` — relay activity history dialog.

## MainActivity changes

`MainActivity.kt` imports the extracted composables and continues to own the existing application-level state, data subscriptions, navigation, and callback wiring. The extracted composables receive their existing data and callbacks; no MQTT/AP, database, relay, timer, schedule, or power engine implementation was rewritten.

## Compatibility notes

- Public-to-file composables used by `MainActivity.kt` are `internal` so they can be called across the new UI packages.
- Shared UI helpers used by more than one extracted file are `internal`.
- The automation status summary is imported by the device monitoring screen.
- No visual redesign is included in Stage 2.

## Validation

The ZIP structure and source extraction were checked. Android Gradle compilation has not been executed in this environment; run the repository's GitHub Actions workflow (`N2 Smart Multi-ESP APK Build`) and then perform device regression tests before treating this stage as verified.
