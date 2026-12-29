# NOVIA HOME — Implementation Progress P13

## Universal MQTT Runtime Diagnostics & Reliability

P13 builds on the P12 runtime lifecycle and adds broker-scoped operational diagnostics.

### Implemented

1. Added `BrokerDiagnostics` state per broker account:
   - desired and active subscription topic sets;
   - received MQTT message count;
   - decoded value count;
   - unmatched message count;
   - component telemetry rejection count;
   - subscribe and unsubscribe error counts;
   - publish success and failure counts;
   - last received-message timestamp and latest diagnostic error.
2. Added bounded `DiagnosticEvent` stream (last 300 events) with severity, action, optional topic, timestamp, and detail.
3. Instrumented connect/reconnect loss, binding updates, subscribe/unsubscribe, inbound decoding, telemetry persistence, publish, and pipeline rejection paths.
4. Added a broker-scoped diagnostics section to `UniversalMqttRuntimeDialog` showing active/desired subscriptions, counters, latest error, active topics, and recent events.
5. Connected `UniversalMqttComponentPipeline.ProcessingReport` to runtime diagnostics so rejected component telemetry is visible.
6. Corrected subscription application to use the per-topic configured QoS (rather than always using the default QoS).
7. Diagnostics and event history are cleared when a broker account is permanently removed. Data remains isolated by broker account ID.

### Files changed

- `app/src/main/java/com/noviahome/multiesp/protocol/UniversalMqttRuntime.kt`
- `app/src/main/java/com/noviahome/multiesp/MainActivity.kt`
- `app/src/main/java/com/noviahome/multiesp/ui/broker/UniversalMqttRuntimeDialog.kt`

### Verification and limitations

- Source-level review performed for the changed runtime, Compose diagnostics UI, and pipeline callback.
- ZIP integrity checked with `unzip -t`.
- Android Gradle build and device/emulator execution were not performed because the environment does not provide the required Android SDK/Gradle build setup.
- Live MQTT broker tests (ACL denial, network loss/reconnect, retained messages, QoS 0/1/2, simultaneous brokers) remain required before production use.
- Diagnostics are in-memory and bounded; they are not a persistent audit database and reset when the app runtime is recreated. The log intentionally stores topic and error details, not message payloads or broker credentials.
- `activeTopics` reflects successful client subscribe calls as reported by the Paho API; it is not an independent broker-side confirmation of ACL acceptance. A live broker test is needed to validate end-to-end delivery.

### Architecture continuity

The architecture remains:

`Broker Account → Device → Component Registry → MQTT Runtime → Telemetry / Command`

MONITOR, JADWAL, TIMER, and ENERGI remain dynamic capability views over shared components. P13 does not introduce a parallel MQTT subsystem or change the database schema.
