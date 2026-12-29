# Stage 3H — Universal MQTT Runtime & Payload Engine

## Scope
- Adds a separate generic MQTT 3.1.1 runtime for user-created broker accounts.
- Supports independent broker sessions keyed by local broker-account ID.
- Subscribes to the configured panel Sub Topic values for the selected dashboard.
- Publishes each panel's configured payload to its independent Topic (Publish).
- Displays latest received raw payload per account and topic.
- Supports broker TLS/TCP, optional username/password, custom client ID, automatic reconnect, QoS 0 for subscriptions and configurable QoS at runtime publish API.
- Does not impose N2 IOT topic names, JSON shape, or requestId/ACK contract.

## UI
Drawer > Universal MQTT Runtime. Select a dashboard, connect/disconnect its broker, inspect received panel payloads, and test configured ON/OFF/value publishes.

## Compatibility
The existing N2 IOT `MqttBrokerAdapter` and legacy relay/timer/schedule paths are not replaced. The generic runtime uses its own Paho client instances and account IDs.

## Limitations / next stage
- Runtime publish UI currently sends panel payloadOn/payloadOff as configured; advanced controls (slider, color picker, combo/radio, datetime) need type-specific editors and value serialization.
- Received payloads are shown raw. JSONPath/state parsing, retained/QoS editor settings, offline queue, and persisted telemetry are future work.
- Broker sessions are in-memory and should be reconnected after process restart.
- Validate broker ACLs and firmware topic/payload compatibility during device testing.
