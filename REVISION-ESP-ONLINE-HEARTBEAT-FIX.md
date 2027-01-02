# ESP Online Indicator Correction

- Retained MQTT state replay is no longer treated as a live ESP heartbeat.
- Only live state-topic messages (including replies to the app's explicit state-sync request) refresh `deviceLastSeen`.
- Device identity is keyed by account ID + base topic, so two devices with the same display name are not merged.
- Header indicator always reports `ONLINE x/y`, where x is the number of devices with a live heartbeat in the last 150 seconds and y is the number of configured device topic groups with a state subscription.
- `0/2 ONLINE` means two devices are configured and zero are currently online. `2/2 ONLINE` means both are online.
