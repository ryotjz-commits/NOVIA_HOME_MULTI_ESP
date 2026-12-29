# NOVIA HOME — Implementation Progress P14

## Universal MQTT Command & Telemetry End-to-End Reliability

P14 strengthens the command lifecycle and acknowledgement correlation on top of the P13 broker-scoped diagnostics. It keeps the existing architecture and does not introduce a parallel transport subsystem.

### Implemented

1. Added bounded broker-scoped `CommandTrace` state in `UniversalMqttRuntime` with command ID, publish topic, optional ACK topic, lifecycle state, timestamps, and diagnostic detail.
2. Added lifecycle visibility for commands requiring application ACK: `WAITING_ACK` → `PUBLISHED` → `ACKNOWLEDGED`, or `TIMEOUT` / `FAILED`.
3. Added `PUBLISHED_UNCONFIRMED` traces for successful MQTT publishes where no application-level ACK contract is configured. This explicitly avoids treating MQTT publish completion as proof of device execution.
4. Hardened ACK correlation:
   - ACK JSON carrying `commandId` is matched only to that exact pending command on the same broker and ACK topic.
   - A configured exact ACK payload can be used as fallback only when exactly one pending command matches.
   - An ACK with a different command ID cannot fall through to static-payload matching.
   - Ambiguous static ACK payloads do not acknowledge multiple commands.
5. Prevented a late publish-return callback from downgrading an already terminal `ACKNOWLEDGED`, `TIMEOUT`, or `FAILED` trace.
6. Added recent command lifecycle entries to the existing broker runtime diagnostics UI.
7. Command traces are bounded in memory and cleared when the owning broker account is permanently removed.
8. Preserved broker ownership validation for telemetry persistence in `ComponentRepository.recordMqttValue`; it verifies that the target device belongs to the account and that the target component exists and is enabled.

### Files changed

- `app/src/main/java/com/noviahome/multiesp/protocol/UniversalMqttRuntime.kt`
- `app/src/main/java/com/noviahome/multiesp/protocol/UniversalMqttCommandDispatcher.kt`
- `app/src/main/java/com/noviahome/multiesp/ui/broker/UniversalMqttRuntimeDialog.kt`

### Verification

- Reviewed command trace transitions and ACK matching paths at source level.
- Checked for conflict markers and malformed patch remnants.
- Verified the output ZIP archive with `unzip -t`.
- Android Gradle build, emulator/device tests, and live broker tests were not run in this environment. Therefore P14 is a source patch, not a claim of production-tested reliability.

### Remaining validation before production

- Exercise simultaneous commands sharing one ACK topic with unique `commandId` values.
- Exercise ambiguous static ACK payloads and confirm they time out rather than cross-acknowledge.
- Exercise broker disconnect during `WAITING_ACK`.
- Verify retained ACK behavior and device-side command ID echo contract.
- Verify telemetry end-to-end for valid, disabled, missing, and cross-broker component targets.
- Run QoS 0/1/2 and reconnect tests against a real broker and Android device.

### Architecture continuity

`Broker Account → Device → Component Registry → MQTT Runtime → Telemetry / Command`

MONITOR, JADWAL, TIMER, and ENERGI remain dynamic capability views over shared components. No database migration is introduced by P14.
