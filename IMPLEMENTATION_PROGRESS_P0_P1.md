# NOVIA HOME — Implementation Progress P0/P1

Date: 2026-12-29
Baseline: `NOVIA_HOME_STAGE3H_UNIVERSAL_MQTT_RUNTIME_PAYLOAD_ENGINE.zip`

## What changed

The first implementation patch hardens `UniversalMqttRuntime.kt` while preserving the existing public `connect`, `publish`, `disconnect`, `disconnectAll`, `connectionStates`, and `messages` surfaces.

1. Removed duplicate initial subscription: initial and reconnect subscription are owned by Paho `connectComplete`.
2. Added desired-vs-active subscription tracking per broker account.
3. Added `updateSubscriptions(accountId, panels)` to apply panel topic changes without reconnecting.
4. Reconnect clears the active subscription cache so desired subscriptions are restored on reconnect.
5. Added synchronized StateFlow updates to avoid lost map/list updates when callbacks from multiple brokers arrive concurrently.
6. Kept sessions isolated by account ID.
7. Added publish-topic validation that rejects MQTT wildcard characters `+` and `#`.
8. Added bounded message history (500 entries), retaining the existing latest-value-per-account/topic behavior.
9. Ensured a failed connection attempt removes and closes its partially-created client.

## Important integration note

`updateSubscriptions()` is now available but the existing UI/configuration flow must call it after a panel's subscribe topic changes. This patch does not yet introduce the universal Topic Binding database or route incoming messages into persisted component state. Those remain the next implementation stages.

## Build and verification status

- Archive integrity: checked after packaging.
- Source structure: inspected.
- Kotlin/Android compilation: NOT verified. The environment has Java and Kotlin CLI, but no Gradle executable, no Gradle Wrapper in the supplied archive, and no Android SDK configured.
- Broker/device integration tests: NOT run.
- This is an implementation patch, not a release APK.

## Next steps

1. Add/restore a reproducible Gradle Wrapper and Android SDK build environment.
2. Wire panel CRUD events to `updateSubscriptions()`.
3. Introduce explicit topic bindings (broker, device, component, direction, topic, QoS, payload mapping).
4. Route `messages` through a payload parser and component state repository.
5. Add unit tests for topic synchronization, reconnect, multi-broker isolation, payload parsing, and publish validation.
