# NOVIA HOME — Implementation Progress P16

## Universal Configuration Manager UI

P16 completes the user-facing file transfer workflow on top of P15's preview-first importer. The existing `novia-home-universal` schema remains the single import/export contract.

### Implemented

1. Added Android Storage Access Framework `OpenDocument` flow from HOME's Import JSON action.
2. JSON files are read through `ContentResolver`; the UI then opens the existing validation/preview dialog with the selected file content preloaded.
3. Added a bounded file read (1 MB) before parsing to avoid loading oversized configuration files into the import flow.
4. Kept manual JSON paste/edit support in the import dialog.
5. Added `UniversalConfigurationExporter`, exporting one selected broker and its owned devices/components using the exact schema accepted by `UniversalConfigurationImporter`.
6. Added per-broker Export JSON action in HOME's Broker Account Center.
7. Added Android Storage Access Framework `CreateDocument` flow to let the user choose the destination and filename.
8. Export includes broker endpoint metadata, device definitions, component metadata, capabilities/MQTT binding in component config, and sort order.
9. Export recursively strips `password`, `passwordEncrypted`, `secret`, `token`, `accessToken`, and `apiKey` fields from component config. Broker passwords and runtime telemetry/event history are never exported.
10. Export output is capped at the importer's 1 MB limit, preventing creation of a file that the same app cannot import due to size.
11. No database schema change or migration is required.

### Files changed / added

- `app/src/main/java/com/noviahome/multiesp/MainActivity.kt`
- `app/src/main/java/com/noviahome/multiesp/ui/broker/BrokerAccountCenterPanel.kt`
- `app/src/main/java/com/noviahome/multiesp/ui/broker/UniversalConfigurationImportDialog.kt`
- `app/src/main/java/com/noviahome/multiesp/config/UniversalConfigurationExporter.kt` (new)

### Workflow

- Import: HOME → Import JSON → Android file picker → validation/preview → explicit Apply.
- Export: HOME → broker card → Export JSON → Android save-file picker.
- Export is broker-scoped. It does not export other brokers, unassigned legacy devices, credentials, telemetry, or event history.
- Import creates broker/device/component records according to P15's additive, transactional import rules. A broker endpoint conflict is surfaced by preview and blocks apply; importing an export back into the same installation is therefore intentionally not a merge/restore operation.
- Broker credentials must be configured manually after import.

### Verification

- Reviewed all new call sites and function signatures for the file-picker/export wiring.
- Checked that exporter emits `schema: novia-home-universal`, `version: 1`, and the same broker/device/component field names consumed by `UniversalConfigurationImporter`.
- Checked that export does not read or serialize broker password fields and recursively strips sensitive component-config keys.
- Checked that the import read path and export output enforce the importer's 1 MB document limit.
- ZIP integrity checked after packaging.
- Android Gradle build, emulator tests, Android file-picker interaction, and end-to-end import/export round-trip were not run because Gradle/Android SDK are unavailable in this environment.

### Architecture continuity

`Broker Account → Device → Component Registry → MQTT Runtime → Telemetry / Command`

HOME remains the broker account center. Import/export is broker configuration transfer, not a parallel device registry. MONITOR, JADWAL, TIMER, and ENERGI remain dynamic capability views over the shared Component Registry.
