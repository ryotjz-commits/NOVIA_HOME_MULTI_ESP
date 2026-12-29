# NOVIA HOME — Implementation Progress P2

Date: 2026-12-29

## Implemented in this pass

### 1. Broker-wide subscription synchronization
- `MainActivity` now observes broker accounts, dashboards, and panels together.
- Every broker receives the union of subscribe topics from all dashboards belonging to that account.
- Panel add/edit/delete changes update desired subscriptions without requiring a manual reconnect.
- A dashboard's edits no longer accidentally remove subscriptions belonging to another dashboard on the same broker.
- Deleting a broker account closes its session and clears its in-memory subscriptions, bindings, message history, and connection state.

### 2. Generic MQTT payload decoder
- Added `UniversalMqttMessageDecoder` as a transport-independent decoding layer.
- Supports JSON object payloads with `value`, JSON arrays under `components` or `values`, and scalar text/number/boolean payloads.
- Supports optional panel `configJson` keys: `componentKey`, `valuePath`, and `unit`.
- Supports MQTT topic filters with `+` and `#` for matching incoming messages.
- Decoder does not impose N2 relay topic names or a relay-only payload format.

### 3. Runtime decoded-value stream
- Runtime retains raw message history for diagnostics.
- Runtime additionally exposes `decodedValues` as a `StateFlow` for component/dashboard consumption.
- Decoded values are associated with broker account, dashboard, panel, topic, component key, unit, and receive timestamp.
- The runtime dialog displays the latest decoded component value beside the raw RX payload.
- In-memory histories are bounded to avoid unbounded growth.

## Current architecture status

`MQTT transport -> account-wide subscriptions -> panel/topic matching -> generic payload decoder -> decoded component-value StateFlow -> runtime UI`

This is an integrated first data path, not yet the final persistence/rendering pipeline.

## Remaining work to reach the target architecture

1. Add a first-class Topic Binding model rather than relying only on panel `configJson`.
2. Add a Payload Codec registry for JSON, scalar, boolean, custom paths, and future formats.
3. Route decoded values into a durable component state repository and Room telemetry/event tables.
4. Connect the component registry/capability discovery path to the same state repository.
5. Connect command dispatch and payload builders to writable component definitions.
6. Replace UI-owned runtime construction with an application/service or ViewModel lifecycle owner; define foreground/background connection policy.
7. Add automated unit/instrumentation tests and run a full Android Gradle build.

## Verification limits

- Source-level compiler parsing was attempted with the installed Kotlin CLI. No syntax/`expecting` diagnostics were found in the edited sources.
- The CLI check cannot resolve Android, Compose, Room, Paho, or coroutine dependencies and therefore is not a valid project compilation.
- The archive integrity is checked separately after packaging.
- A real Android Gradle build and device/broker integration test remain outstanding because this environment does not contain the project's Gradle wrapper, Gradle installation, or configured Android SDK.
