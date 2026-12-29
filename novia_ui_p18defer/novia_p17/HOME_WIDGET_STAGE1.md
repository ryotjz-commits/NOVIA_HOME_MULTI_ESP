# N2 IOT Home Screen Widget — Stage 1

This source adds an Android home-screen widget to the MQTT/AP-fallback APK.

## Widget controls
- Four relay channels: direct ON and OFF buttons.
- Quick timer: set relay ON for 15 minutes, OFF for 15 minutes, or cancel the timer.
- Schedule: show the current ON/OFF times and enable/disable the schedule without replacing the configured times.
- Refresh status and open the full app for editing detailed timer durations and schedule times.

## Communication
- MQTT is attempted first for MQTT_BROKER devices.
- If MQTT is unavailable, relay and automation status reads fall back to the ESP32 local AP address saved by the app (default `192.168.4.1`).
- Widget relay, timer and schedule actions use the same device communication manager and AP fallback path as the APK.
- The widget follows the device currently selected in the app. If no selected device ID is available, it uses the first configured device.
- Firmware is unchanged.

## Install the widget
1. Build and install the updated APK (version `2.4.0-home-widget`, versionCode `31`).
2. Long-press an empty area of the Android home screen.
3. Open **Widgets**, find **Novia Home / N2 IOT Control**, then drag it to the home screen.
4. Resize the widget if the launcher clips the lower rows.
5. Tap refresh once to load the current ESP32 state.

The quick timer buttons use a fixed 15-minute preset. Use **Buka** to configure custom timer durations and schedule times in the full app.
