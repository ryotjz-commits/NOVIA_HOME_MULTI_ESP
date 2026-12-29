# NOVIA HOME 2.4.5 - Widget MQTT-only build correction FIX1

## Root cause
The home-screen widget still contained references to retired protocol-specific APIs / old device protocol fields in the build revision reported by CI. Those references became invalid after the MQTT-only cleanup.

## Correction
- The widget no longer imports or instantiates `MqttBrokerAdapter` / `ProtocolAdapterFactory` directly.
- Widget relay and automation reads now go through `DeviceCommunicationManager`, the same MQTT-first communication layer used by the app.
- The manager remains responsible for local ESP32 AP fallback.
- Removed the widget's unused direct local command client and retry delay.
- Widget actions already use `DeviceCommunicationManager` and remain unchanged.

## Validation
- Static source scan: widget has no references to `MQTT_BROKER`, `writeAutomationPin`, `readAutomationPin`, or `EspDeviceEntity.protocol`.
- Gradle build was not run in this environment because neither `gradlew` nor a system `gradle` executable is present. Run `gradle assembleDebug` in CI to confirm compilation.
