# Novia Home MQTT Migration – Stage 1

## Implemented
- Added Eclipse Paho MQTT 3.1.1 client (`org.eclipse.paho:org.eclipse.paho.client.mqttv3:1.2.5`).
- `MQTT_BROKER` now creates a real MQTT adapter; Blynk HTTPS remains available only for legacy device records.
- EMQX TLS connection uses the configured host/port/username/password and Android's trusted system CA roots.
- Subscribes to `novia/{deviceId}/state/#` and sends relay/timer/schedule commands to `novia/{deviceId}/cmd/{relay,timer,schedule}`.
- Waits up to 6 seconds for firmware `state/ack` correlated by `requestId`.
- Parses retained `state/relay`, `state/status`, and `state/automation` messages.
- Maps the existing timer/schedule screen's legacy pin calls to the firmware MQTT JSON command schema.
- Adds direct local AP HTTP fallback for relay, timer and schedule commands and relay/automation reads when MQTT transport is unavailable.
- Uses the retained firmware online/offline status to decide fallback: if the ESP32 itself is online but an ACK is missing, it does not send a duplicate local timer command; if the broker is reachable but the ESP32 is offline, it tries the local AP.
- Keeps Room schema and encrypted credential storage unchanged; Blynk columns remain for legacy compatibility.

## Required device settings
- Protocol: `MQTT Broker (EMQX)`.
- Device ID must exactly match the firmware MQTT device ID (`mqtt_device`), lowercase letters/numbers/hyphens, 1–24 chars.
- Broker host: same EMQX host configured in firmware.
- Port: `8883` with TLS enabled for EMQX Cloud.
- Username/password: same credentials configured in firmware.
- Client ID: optional; leave blank to generate a unique client ID.
- Local AP IP: configure the app's existing ESP32 local IP setting (normally `192.168.4.1`).

## Firmware protocol contract
- Subscribe: `novia/{deviceId}/cmd/#`
- Publish: `novia/{deviceId}/state/relay`, `/status`, `/automation`, `/ack`
- Relay payload: `{"requestId":"...","channel":1,"state":1}`
- Timer payload: `{"requestId":"...","channel":1,"action":"start","target":true,"durationMs":60000}`; cancel uses `action:"cancel"`.
- Schedule payload: `{"requestId":"...","channel":1,"enabled":true,"onMinute":420,"offMinute":1320}`

## Delivery semantics / limitations
Firmware uses PubSubClient QoS 0. The `requestId` ACK is application-level command confirmation, not MQTT QoS 1 or exactly-once delivery. If the broker connection is still up but the ACK times out, the app reports failure rather than sending a potentially duplicate local timer command. A later retained state update can reconcile the displayed state.

The firmware state payload does not currently publish the timer target (ON/OFF) in `state/automation`; after a fresh app process/session, the timer target display may default to OFF until the user sets a new timer. Timer execution itself remains firmware-owned and is unaffected.

## Build status
Source changes only. This workspace has no Gradle wrapper and no installed Gradle executable, so Android compilation has **not** been run here. Run `:app:assembleDebug` in Android Studio or your configured CI before installing on the phone.


## Stage 1.1 diagnostic correction (2026-12-24)
- When editing a legacy Blynk device and switching it to MQTT, do not reuse the old database defaults (1883/TLS off) or Blynk hostname. Default the EMQX Cloud form to the configured EMQX hostname, port 8883, TLS on.
- Removed the 15-second retry gate that masked the first connection failure with the generic text `Broker belum tersedia`. The actual connection failure is now returned to the UI.
- Added specific diagnostics for rejected username/password, broker ACL/authorization, unavailable broker, invalid client ID, and TCP/TLS connection failure.
- Host normalization accepts a hostname pasted with `ssl://`, `mqtts://`, `tcp://`, or `mqtt://` prefixes.
- This is a source correction; Android build and live broker connection still require GitHub Actions and on-device verification.


## Stage 1.2 — AP local fallback correction

- Removed the stale MQTT online/LWT state as a gate for local fallback. A router can disappear while the MQTT client still reports a cached connection/status.
- If a relay command or MQTT ACK fails, the APK now attempts the ESP32 local AP HTTP endpoint directly.
- Local relay-state reads and MQTT automation commands/reads also attempt local AP fallback after a cloud failure.
- If both MQTT and AP fail for relay commands, the error now reports both causes.
- Version: 2.3.2-mqtt-ap-fallback (versionCode 30).
- Firmware endpoint contract checked against the Stage 1 firmware: POST `/api/relay?ch=0..3&state=0|1`; AP address defaults to `192.168.4.1`.
