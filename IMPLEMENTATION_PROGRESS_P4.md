# NOVIA HOME — Implementation Progress P4

## Scope
P4 adds the outbound universal MQTT command path and tightens the component renderer's state behavior. The legacy local ESP transport remains available as a fallback when no explicit MQTT command binding exists.

## Implemented

### 1. Universal MQTT Command Dispatcher
- Added `protocol/UniversalMqttCommandDispatcher.kt`.
- Resolves a component command using the owning device ID (`deviceDbId`) and the dashboard's broker account.
- Requires the component to be enabled and writable.
- Rejects ambiguous duplicate command bindings rather than publishing to an arbitrary broker/topic.
- Validates publish topics (no `+` or `#`) and QoS (0–2).
- Supports retained messages and payload formats `JSON`, `NUMBER`/`NUMERIC`, `BOOLEAN`, `TEXT`/`RAW`.
- Supports explicit `payloadOn` / `payloadOff` and templated payload placeholders:
  - `{{value}}`
  - `{{valueJson}}`
  - `{{componentKey}}`
  - `{{timestamp}}`

### 2. MainActivity outbound integration
- Universal component writes now try the MQTT command dispatcher first.
- If no matching MQTT command binding is configured, the existing local ESP communication path is used.
- A failed configured MQTT publish is reported; it does not silently fall back and accidentally send the command to another transport.

### 3. Renderer state correction
- Removed the renderer's indefinite local switch override. Switch state now follows the latest reported telemetry rather than retaining a stale optimistic value forever.
- Added a safe slider range fallback for malformed/equal min/max values to avoid an invalid Compose range.

## Command binding configuration
Add a `commands` array to the panel's existing `configJson`. Example:

```json
{
  "deviceDbId": 7,
  "commands": [
    {
      "componentKey": "lamp",
      "publishTopic": "home/lamp/set",
      "payloadOn": "ON",
      "payloadOff": "OFF",
      "qos": 1,
      "retained": false
    },
    {
      "componentKey": "dimmer",
      "publishTopic": "home/dimmer/set",
      "payloadTemplate": "{\"value\":{{valueJson}}}",
      "qos": 0
    }
  ]
}
```

The panel's `payloadFormat` is used when no explicit on/off payload or template is supplied. `publishTopic` in the command entry overrides the panel-level publish topic.

## Important limitations / next work
- The panel editor does not yet provide a dedicated visual editor for the `commands` array; it currently relies on the existing `configJson` configuration path.
- There is no command acknowledgement/timeout state yet. A successful MQTT publish means the broker accepted the publish call, not that the physical device executed the command.
- P4 does not change the Room schema.
- Android build and device-level MQTT integration tests remain unverified because this environment does not have Gradle/Android SDK installed.

## Next milestone P5
- Add command pending/acknowledgement state and timeout handling.
- Add visual command-binding editor and validation.
- Complete end-to-end tests for multi-broker, same-topic isolation, inbound telemetry and outbound commands.
- Verify lifecycle ownership of MQTT sessions (move runtime out of composable ownership into an application/service or ViewModel boundary).
