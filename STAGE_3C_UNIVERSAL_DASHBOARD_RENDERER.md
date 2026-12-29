# Novia Home — Stage 3C Universal Dashboard Renderer

## Scope
- Adds a universal component renderer to the existing Home dashboard.
- Keeps `PremiumRelayDashboard` and all legacy relay widgets untouched.
- Reads enabled component definitions from Room `device_components` and latest persisted readings from `component_telemetry`.
- Supports SWITCH and DIMMER controls, plus read-only numeric/text presentation for sensor and measurement component types.
- Uses the Stage 3B `DeviceCommunicationManager.writeComponent()` command path for writable components.

## Files changed
- `app/src/main/java/com/noviahome/multiesp/DeviceDatabase.kt`
  - Adds `observeEnabledForDevice()` and `observeLatestForDevice()` DAO queries; no schema version change.
- `app/src/main/java/com/noviahome/multiesp/ui/component/UniversalComponentRenderer.kt`
  - New type-aware Compose renderer.
- `app/src/main/java/com/noviahome/multiesp/MainActivity.kt`
  - Observes component definitions/telemetry for the selected device and appends the universal panel below the legacy relay dashboard.

## Compatibility
- No MQTT topic, relay API, timer, schedule, local AP, database entity, or migration contract was changed.
- Legacy relay controls remain the original `PremiumRelayDashboard` and `setRelay()` flow.
- Universal controls use `writeComponent()` and therefore require Stage 3B-compatible firmware capability support.

## Runtime notes
- The panel appears only when enabled component records exist for the selected device.
- Sensor values display the latest persisted telemetry record. Live MQTT ingestion must persist incoming telemetry to `component_telemetry` for automatic refresh; the renderer does not fabricate readings.
- Auto-discovered/manual component registration remains managed by the Stage 3A/3B registry path.

## Validation
- Source-level integration and archive integrity checks performed.
- Android Gradle build was not run in this environment because the source archive has no Gradle wrapper and no Gradle installation is available.
