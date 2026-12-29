# NOVIA HOME — Implementation Progress P15

## Universal MQTT Configuration Import & Validation

### Implemented
1. Added a versioned JSON transfer contract (`NOVIA_HOME_UNIVERSAL_CONFIG`, schema version 1).
2. Added broker-scoped export of device and component definitions, including component `configJson` and MQTT binding configuration.
3. Added validation for document size, format/version, required device/component fields, duplicate device IDs and component keys, JSON config objects, numeric ranges, MQTT topic field types, publish wildcard misuse, and QoS 0–2.
4. Added a read-only import preview reporting device/component create and update counts for the selected target broker.
5. Added transactional merge import into an explicitly selected existing broker account.
6. Device matching is scoped to the target broker and external `deviceId`; component matching is scoped to device and `componentKey`.
7. Existing components are updated or inserted; merge does not delete absent records.
8. Broker credentials, encrypted credentials, telemetry, and event history are excluded from export. Existing encrypted device credential fields are preserved during updates.
9. Added Room DAO lookups needed for broker-scoped export/import. No database schema migration.

### Main source changes
- `app/src/main/java/com/noviahome/multiesp/DeviceDatabase.kt`
- `app/src/main/java/com/noviahome/multiesp/component/UniversalConfigTransfer.kt`
- `UNIVERSAL_CONFIG_IMPORT_EXPORT_P15.md`

### Verification
- Source paths and API wiring inspected.
- ZIP integrity checked with `unzip -t`.
- Android Gradle build and device/emulator tests were not run because this environment does not provide a verified Android SDK/Gradle build setup.
- Import/export round-trip, rollback-on-failure, and cross-broker negative tests remain required before production use.

### Explicit scope boundary
P15 provides the import/export/validation engine and a read-only preview API. It does not yet include a Compose file picker, preview/confirm screen, dashboard/panel transfer, or scheduler/timer execution-state transfer.

### Architecture continuity
`Broker Account → Device → Component Registry → MQTT Binding → Universal MQTT Runtime`

MONITOR, JADWAL, TIMER, and ENERGI remain capability-driven views over the shared component registry.
