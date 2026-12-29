# NOVIA HOME — Implementation Progress P15

## Universal MQTT Configuration Import & Validation

P15 introduces a versioned, preview-first JSON import path for the existing universal architecture. It imports broker accounts, their devices, and device-owned components without adding a parallel registry or runtime.

### Implemented

1. Added `UniversalConfigurationImporter` with schema identifier `novia-home-universal`, version `1`.
2. Added structural validation for root arrays, broker/device/component keys, broker references, device identity, known component types, capabilities, numeric ranges, channel indices, and MQTT topic/QoS binding contracts.
3. Added credential safety: `password` and `passwordEncrypted` fields are rejected recursively anywhere in the imported document. Imported broker accounts have no password and require credentials to be configured separately.
4. Added preview output with broker/device/component counts, warnings, and validation errors.
5. Added existing broker endpoint conflict detection during preview and a second check during apply to avoid stale-preview collisions.
6. Added atomic Room transaction application: broker accounts and default dashboards, broker-owned devices, then device-owned components. Any failure aborts the complete import.
7. Added HOME `Import JSON` entry point and a dialog for pasting JSON, validating/previewing, then explicitly applying.
8. Added DAO lookup methods for broker endpoint and device identity conflict checks. No entity schema changed and no Room migration is required.
9. Added `UNIVERSAL_CONFIG_SCHEMA_V1.md` with schema example and rules.

### Files changed

- `app/src/main/java/com/noviahome/multiesp/DeviceDatabase.kt`
- `app/src/main/java/com/noviahome/multiesp/config/UniversalConfigurationImporter.kt`
- `app/src/main/java/com/noviahome/multiesp/ui/broker/UniversalConfigurationImportDialog.kt`
- `app/src/main/java/com/noviahome/multiesp/ui/broker/BrokerAccountCenterPanel.kt`
- `app/src/main/java/com/noviahome/multiesp/MainActivity.kt`

### Important behavior and limitations

- P15 import is additive-only; it does not update or merge existing broker/device/component records.
- Passwords are intentionally not imported. Broker credentials must be entered through the existing broker account manager after import.
- The current UI accepts pasted JSON text. A native document picker and export flow are not included in P15.
- Preview detects an already configured broker endpoint; apply repeats the conflict check inside the transaction. Existing device identity collisions under newly created brokers are not possible when endpoint conflict policy is respected, and are also checked during apply.
- Unknown optional fields are ignored; unsupported schema versions are rejected.

### Verification

- Source-level review of import parsing, reference checks, binding validation, and transaction boundaries.
- Checked for merge conflict markers and malformed patch remnants.
- Verified output ZIP integrity with `unzip -t`.
- Android Gradle build and emulator/device tests were not run because this environment does not provide Gradle/Android SDK. Therefore this is a source patch, not a claim of a compiled or production-tested APK.

### Architecture continuity

`Broker Account → Device → Component Registry → MQTT Runtime → Telemetry / Command`

MONITOR, JADWAL, TIMER, and ENERGI remain dynamic capability views over the shared Component Registry.
