# NOVIA HOME — Stage 3B Universal Communication Engine

## Compatibility policy

Stage 3B is additive. Existing MQTT command/state topics and payloads are unchanged:

- `novia/{deviceId}/cmd/relay`
- `novia/{deviceId}/cmd/timer`
- `novia/{deviceId}/cmd/schedule`
- `novia/{deviceId}/state/relay`
- `novia/{deviceId}/state/automation`
- `novia/{deviceId}/state/status`
- `novia/{deviceId}/state/ack`

The adapter continues subscribing to `novia/{deviceId}/state/#`. The existing ACK correlation and QoS 0 behavior are reused.

## Optional universal MQTT contract (firmware counterpart required)

| Direction | Topic | Payload shape |
|---|---|---|
| ESP32 -> app | `.../state/capabilities` | `{ "schemaVersion": 1, "components": [{"id":"temp_1","type":"TEMPERATURE","name":"Suhu","unit":"°C","writable":false,"enabled":true,"min":-20,"max":100,"sortOrder":0}] }` |
| ESP32 -> app | `.../state/components` | `{ "components": [{"id":"switch_1","value":true,"unit":"","timestamp":1730000000000,"quality":"GOOD"}] }` |
| ESP32 -> app | `.../state/telemetry` | `{ "items": [{"id":"temp_1","value":28.5,"unit":"°C","timestamp":1730000000000,"quality":"GOOD"}] }` |
| app -> ESP32 | `.../cmd/component` | `{ "action":"discover", "requestId":"..." }` or `{ "action":"set", "componentId":"dimmer_1", "value":65, "requestId":"..." }` |
| ESP32 -> app | `.../state/ack` | Existing `{ "requestId":"...", "ok":true }` contract |

The command ACK must be sent only after the firmware has validated/accepted the request. Capability and state documents should be published retained; telemetry can be non-retained or retained according to sampling policy. Use stable component IDs, not display names. `timestamp` is Unix epoch milliseconds. `quality` defaults to `GOOD`.

## App API added

- `DeviceCommunicationManager.discoverComponents(device)`
- `DeviceCommunicationManager.writeComponent(device, componentKey, value)`
- `componentValueUpdates(deviceId)` shared flow
- `componentTelemetryUpdates(deviceId)` shared flow

`discoverComponents` waits for the command ACK and a capability document (up to 5 seconds). `writeComponent` requires a discovered, enabled, writable component and validates numeric min/max limits. No generic AP HTTP fallback is attempted because the current ESP32 AP firmware only documents relay/timer/schedule endpoints; inventing `/api/component` would falsely imply firmware support.

## Deliberate non-changes

- Relay, timer, and schedule payloads/topics are untouched.
- Relay index/channel validation remains CH1–CH4.
- No firmware change is included in this Android-only stage.
- UI rendering and persistence of live updates are not wired in this stage; those belong to subsequent integration work.

## Validation status

Static source review completed. This environment did not contain Gradle or a Gradle wrapper, so Android compilation and broker/device integration tests remain pending in GitHub Actions and on hardware. Generic commands will only work after ESP32 firmware implements the optional contract above; existing relay operation remains on the legacy contract.
