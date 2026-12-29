# Novia Home — Stage 3A Universal Data Architecture

## Scope
- Add a universal component registry and persistence models.
- Support both `AUTO_DISCOVERY` and `MANUAL` registration.
- Mirror existing relay configuration into the registry during Room migration 4 → 5.
- Keep `esp_devices`, `relay_events`, relay UI state, and all existing MQTT command/state topics unchanged.

## Room v5 tables
- `device_components`: component identity, type, display name, units, writable/range metadata, registration source, and extensible JSON config.
- `component_telemetry`: typed numeric/text observations with timestamp and quality.
- `component_events`: generic component event history.

The migration is additive. Existing relay rows are retained and copied into `device_components` as `SWITCH` entries (`relay_1`, `relay_2`, ...), with the existing comma-separated relay names carried into the new registry. It does not issue MQTT commands or alter firmware.

## Hybrid registration behavior
- Manual entries are inserted as `MANUAL` and are not overwritten by discovery refreshes.
- Discovery inserts unknown component keys as `AUTO_DISCOVERY`.
- Discovery may refresh existing auto-discovered or migration-seeded metadata.
- Duplicate keys are rejected/ignored by the unique `(deviceDbId, componentKey)` index.

## Deliberately not included in Stage 3A
- MQTT capability discovery topics or generic component commands.
- Local AP generic component endpoints.
- Dashboard renderer or changes to the existing relay UI.
- Firmware changes. Those are later stages and require a coordinated protocol contract.
