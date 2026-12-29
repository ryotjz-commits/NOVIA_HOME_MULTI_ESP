# NOVIA HOME — Implementation Progress P3

## Scope
P3 connects generic MQTT decoding to the existing Room component/telemetry repository through an explicit, configurable topic-binding layer.

## Implemented
- Added `UniversalMqttTopicBindingResolver`.
  - Reads `deviceDbId` from a panel's `configJson`.
  - Supports optional `bindings` mapping from incoming `sourceKey` to registered `componentKey`.
  - Keeps topic matching and payload decoding independent from N2/relay conventions.
- Added `UniversalMqttComponentPipeline`.
  - Resolves each decoded value against the originating panel.
  - Persists valid values through `ComponentRepository`.
  - Returns accepted/rejected counts and diagnostic messages.
- Extended `ComponentRepository.recordMqttValue`.
  - Checks that the target component exists and is enabled.
  - Stores numeric values in `valueNumber`; all values retain a textual representation in `valueText`.
  - Uses the existing Room telemetry table; no database schema migration was needed.
- Connected the pipeline to `UniversalMqttRuntime`.
  - The Paho callback remains non-blocking; persistence runs in an IO coroutine scope.
  - Runtime keeps raw message and decoded-value streams for diagnostics/UI.
- Wired `NoviaApp` to create the pipeline from the shared Room database and pass it to the runtime.

## Panel config contract
Example `configJson` for a panel:

```json
{
  "deviceDbId": 12,
  "componentKey": "temperature",
  "unit": "°C",
  "valuePath": "data.temperature",
  "bindings": [
    { "sourceKey": "temperature", "targetKey": "room_temp" }
  ]
}
```

`deviceDbId` must point to an existing ESP device row. `targetKey` must already exist in `device_components` for that device. When `bindings` is omitted, the decoded component key is used directly.

## Important boundaries
- P3 currently persists incoming MQTT values into `component_telemetry`; latest-value UI can observe the existing telemetry DAO.
- The panel editor does not yet provide dedicated form controls for `deviceDbId`/`bindings`; they can currently be supplied through `configJson`.
- The pipeline does not yet auto-create component definitions from arbitrary messages. This avoids silently creating incorrect device capabilities.
- Outbound command dispatch, capability discovery, telemetry retention policy, and full renderer integration remain future work.

## Verification
- Source-level review and archive integrity checks performed.
- Android Gradle build and instrumentation/unit tests were not run: this source environment has no configured Android SDK/Gradle wrapper.
