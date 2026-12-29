# NOVIA HOME P15 — Universal Configuration Import & Validation

## Purpose
P15 introduces a versioned JSON transfer contract for broker-scoped devices and components. It is an import/export engine, not a second runtime or a separate device registry.

## Format
- `format`: `NOVIA_HOME_UNIVERSAL_CONFIG`
- `schemaVersion`: `1`
- `broker`: informational source metadata only; import never creates or changes broker credentials.
- `devices[]`: device identity and display metadata.
- `devices[].components[]`: component definition, capability/config JSON, and MQTT binding under `config.mqtt`.

Example:

```json
{
  "format": "NOVIA_HOME_UNIVERSAL_CONFIG",
  "schemaVersion": 1,
  "broker": { "name": "Rumah", "host": "mqtt.example.net", "port": 8883, "tls": true },
  "devices": [{
    "deviceId": "esp32-livingroom",
    "name": "Living Room",
    "location": "Ruang keluarga",
    "relayCount": 1,
    "relayNames": "Lampu",
    "components": [{
      "key": "temperature",
      "type": "TEMPERATURE",
      "name": "Suhu",
      "unit": "°C",
      "writable": false,
      "enabled": true,
      "config": {
        "capabilities": ["monitor"],
        "mqtt": { "subscribeTopic": "home/livingroom/temperature", "valuePath": "value", "qos": 1 }
      }
    }]
  }]
}
```

## API
`component/UniversalConfigTransfer.kt` exposes:
- `validate(document)`: schema, required fields, duplicate device/component IDs, JSON config, numeric ranges, and MQTT QoS/publish wildcard checks.
- `export(database, accountId)`: exports only devices/components owned by the selected broker.
- `previewImport(database, accountId, document)`: read-only merge impact preview.
- `importMerge(database, accountId, document)`: atomic merge into an explicitly selected existing broker account using Room transaction.

## Safety and merge rules
- Import requires an existing target broker account ID. Source broker details are descriptive and never used to redirect import.
- No password, encrypted credential, telemetry history, or event history is exported.
- Existing device identity is matched by `(target broker account, deviceId)`.
- Existing components are matched by `(deviceDbId, componentKey)` and updated; missing components are inserted.
- Merge does not delete components absent from the file.
- Existing encrypted device credential fields are preserved during update; broker connection values are taken from the selected target account.
- A validation failure prevents writes. Database changes are wrapped in a single transaction.

## Limits / remaining work
- Schema v1 supports broker-scoped device/component definitions; dashboards/panels and automation runtime state are not transferred yet.
- The engine is exposed as a Kotlin API. A file-picker/preview/confirm screen and Android document-provider integration are not included in P15.
- No schema migration is required.
- Android Gradle build and real import/export round-trip tests still need to be run in an Android build environment.
