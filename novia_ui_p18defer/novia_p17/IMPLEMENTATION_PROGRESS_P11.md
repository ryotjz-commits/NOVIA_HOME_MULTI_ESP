# NOVIA HOME — Implementation Progress P11

## Status
Implemented source changes for Universal Component MQTT Binding.

## Changed files
- `DeviceDatabase.kt`: added `DeviceComponentDao.getForDevice()` for runtime subscription assembly.
- `component/ComponentRepository.kt`: exposes device component lookup and enforces broker ownership before MQTT telemetry persistence.
- `protocol/ComponentMqttBinding.kt`: new component-owned inbound/outbound MQTT contract, validation, and decoder envelope adapter.
- `protocol/UniversalMqttTopicBindingResolver.kt`: supports fixed target component keys for component-owned subscriptions.
- `protocol/UniversalMqttComponentPipeline.kt`: passes broker account identity to repository ownership validation.
- `protocol/UniversalMqttCommandDispatcher.kt`: added component-owned publish, payload template, QoS, retained, and acknowledgement path.
- `MainActivity.kt`: merges legacy dashboard subscriptions with component-owned subscriptions for each isolated broker account and prefers component-owned command binding before legacy fallback.
- `COMPONENT_MQTT_BINDING_P11.md`: contract and limitations.

## Compatibility
Legacy MQTT dashboard/panel bindings remain supported. No Room schema migration was introduced. Component bindings are stored in the existing `DeviceComponentEntity.configJson`.

## Verification
Source files and call sites were inspected. ZIP integrity is checked separately. Android compilation and runtime integration tests were not run because Gradle/Android SDK are unavailable in the current environment.
