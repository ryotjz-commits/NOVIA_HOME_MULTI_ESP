# NOVIA HOME — Multi ESP Controller — v2.2.8

## v2.2.8 – Five accent color themes

- Added five selectable accent palettes in App Settings: Lime, Cyan, Pink, Orange, and Purple, matching the supplied visual reference.
- Accent selection is saved in the existing `novia_appearance` SharedPreferences under `accent_theme`; it is independent from System / Light / Dark appearance mode.
- Applied the selected accent to the Material color scheme so primary controls, selected navigation, indicators, and accent-based cards update together.
- Kept the existing Adaptive appearance preference and all device/relay functionality unchanged.
- No Room schema migration, Blynk HTTPS, relay, monitoring, timer, schedule, energy engine, or local dashboard logic changes.
- Settings content is scrollable to keep the new palette selector usable on smaller screens.
- Version metadata updated to 2.2.8 (versionCode 22).

## v2.2.7 – Device card header refinement

- Reorganized the device card header vertically so the device title, location, and connection status no longer compete for horizontal space.
- Kept device edit/delete actions and all device functionality unchanged.
- Version metadata updated to 2.2.7 (versionCode 21).

## v2.2.6 – Refined bottom navigation

- Removed the redundant Control tab; relay controls remain on Home.
- Bottom navigation order: Home, Monitor, Jadwal, Timer, Energi.
- Version metadata updated to 2.2.6 (versionCode 20).

## v2.2.5 – Adaptive spacious UI foundation

- Kept Adaptive theme behavior: System / Light / Dark preference remains persisted in the existing appearance preferences.
- Increased Home dashboard spacing, card padding, corner radii, and summary-card readability.
- Added the fleet summary card to the Home screen so device and active-relay status are visible before the relay controls.
- Kept existing navigation destinations and all relay callbacks unchanged.
- No Room schema, credential, Blynk HTTPS, polling, timer, schedule, Power Monitor, or local dashboard logic changes.
- Version metadata updated to 2.2.5 (versionCode 19).

## v2.2.4 – HTTPS-only APK communication

- APK operational communication is now exclusively Blynk Cloud Device HTTPS API.
- Removed the Paho MQTT dependency and MQTT adapter implementations from the APK.
- MQTT protocol choices and MQTT connection forms are removed from the configuration UI.
- Existing Room database MQTT columns and legacy protocol identifiers are retained; no database schema migration or column deletion is performed.
- Existing legacy records are routed through the HTTPS adapter. Verify each device's Blynk Auth Token and Virtual Pin values; legacy standalone-MQTT records must be updated with valid Blynk credentials/pins before they can communicate.
- Legacy Blynk regional hostnames are reused only when the stored hostname ends in `.blynk.cloud`; standalone broker addresses are never treated as Blynk HTTPS hosts.
- Blynk MQTT Data Converter, if used by the ESP32/Blynk firmware side, remains outside the APK. The APK itself does not open an MQTT connection.
- Version metadata updated to 2.2.4 (versionCode 18).


## v2.2.3 – Premium minimalist dashboard

- Replaced the compact relay list on the Home tab with a premium card-based dashboard.
- Added a device overview panel with connection indication, active relay count, and known-state count.
- Relay controls are arranged in a two-column card layout with clearer channel labels and state feedback.
- Renamed the primary navigation destinations to **Home** and **Energi** for a cleaner smart-home experience.
- Kept relay command callbacks, optimistic UI behavior, communication adapters, polling, timer, schedule, and firmware integration unchanged.
- Preserved the saved System / Light / Dark appearance selection from v2.2.2.

Android application foundation for dynamic multi-device ESP32 management.

## v1.5.0 changes

- Added persistent relay activity history in Room (command requests and observed state changes).
- Added a dashboard history dialog with recent events and a clear-history action.
- Added Room migration 2→3 to create indexed relay event storage without destructive migration.
- History is capped to the latest 300 events in the observation query; older events remain stored until manually cleared or pruned.

## v1.6.0 changes

- Added a distinct **Blynk MQTT Data Converter** configuration mode.
- In converter mode, ESP32 uses Blynk MQTT credentials and custom converter topics, while Android uses Blynk Device HTTPS API for datastream control/readback. This avoids opening a second MQTT session with the same device Auth Token.
- Converter mapping is stored per relay in `mqttTopics` as `DatastreamName|commandTopic` pairs; `blynkVirtualPins` stores the corresponding Virtual Pins used by the app's HTTPS API.
- The selected regional host is also used as the HTTPS API host in converter mode.
- Standard Blynk MQTT Device API and standalone MQTT remain separate modes.

## v1.4.0 changes

- MQTT adapters now use Paho's extended callback and restore subscriptions after automatic reconnect. This is required because both adapters use clean MQTT sessions.
- Device communication sessions are serialized per device to avoid duplicate adapter creation when monitoring and user controls happen at the same time.
- Network operations for different devices no longer share one global lock, so a slow broker does not block all other device sessions.
- Communication sessions are removed when their Room device records disappear.
- Version metadata updated to 1.4.0 (versionCode 6).

## Capabilities retained from v1.3.0

- Room-backed dynamic device registry without a hard-coded 10-device UI limit.
- AES-GCM credential storage backed by Android Keystore.
- Per-device protocol selection: Blynk Device HTTPS API, Blynk Device MQTT API, Blynk MQTT Data Converter, or standalone MQTT broker.
- Individually editable relay names and per-relay Virtual Pin / MQTT topic mappings.
- Dashboard relay ON/OFF controls. A command being accepted is not treated as confirmation of physical relay state.
- Per-device monitoring interval and actual state parsing from recognized payloads (`1/0`, `true/false`, `on/off`, `high/low`).
- MQTT 3.1.1, optional TLS for standalone broker, QoS 1 commands, and automatic reconnect.

## Configuration mapping

- Blynk HTTPS: one Virtual Pin per relay, e.g. `V0,V1,V2,V3`.
- Blynk Device MQTT: one Blynk Datastream name per relay, e.g. `Relay1,Relay2`.
- Blynk MQTT Data Converter: Virtual Pins per relay for APK HTTPS access, plus `DatastreamName|commandTopic` mapping per relay for the cloud converter.
- Standalone MQTT: comma-separated `command-topic|status-topic` pairs, one pair per relay.
- MQTT command payloads sent by the app: `1` (ON), `0` (OFF).
- Firmware must publish the resulting physical relay state to the configured status topic/datastream. Broker delivery acknowledgement alone is not physical-state confirmation.

## Important limitations / test requirements

- The connection indicator is inferred from successful relay-status reads; it is not a dedicated heartbeat or Last Will protocol.
- MQTT subscriptions are restored after Paho automatic reconnect. Actual broker behavior still needs testing with the user's broker and ESP32 firmware.
- Blynk Device MQTT uses username `device`, password = device Auth Token, TLS, and the configured server/port. Do not run two simultaneous MQTT client sessions using the same Blynk device Auth Token.
- Blynk server/region configuration must match the user's Blynk device region.
- Monitoring currently runs while the Android application process is active. It is not a guaranteed always-on background service.
- Physical relay behavior, network stability, and credential handling must be tested on real hardware before production use.

## Build

Open the project in Android Studio with JDK 17 and Android SDK 35, then run `gradle assembleDebug` (or import the project and use the Gradle task). The repository does not include a Gradle wrapper. CI workflow is configured to build a debug APK with Gradle 8.9.


## v1.6.0 limitations

- Converter mode assumes the user's Blynk Data Converter script updates the configured datastreams and publishes matching custom command topics. The APK does not execute the converter script.
- ESP32 firmware must publish actual relay state through the converter uplink topic; the app reads the corresponding Blynk Virtual Pin.
- The uplink JSON topic and JSON field mapping remain configured in the Blynk Console script and ESP32 firmware, not in the APK.
- Example converter mapping for the four relays from the supplied script: `Lampu Luar|novia/lampu1/set,lampu tengah|novia/lampu2/set,Lampu kamar|novia/lampu3/set,Kipas Angin|novia/kipas/set`; Virtual Pins might be `V0,V1,V2,V3` only if those are the pins assigned to the corresponding Blynk datastreams.
- Example uplink JSON topic `novia/status` and fields `l1`, `l2`, `l3`, `k1` remain defined in the user's converter script/ESP32 firmware.
- Build and physical-device integration must be verified in CI and on hardware.

## v1.5.0 limitations

- Command history records that the app submitted a command; it does not imply the physical relay changed. State-change history is recorded only when polling observes a different recognized state from a previously known state.
- Events are local to the Android app and are removed when their device record is deleted.
- Grouping by room and push notifications are not included in this release.

## v1.6.1 – Blynk MQTT Data Converter form fix

- Converter mode now validates the APK's HTTPS Virtual Pins as V0, V1, V2, V3 (one per relay).
- The custom MQTT mapping field is optional because the APK's Converter mode uses Blynk HTTPS API; the Data Converter script in Blynk Console performs Datastream-to-custom-topic mapping.
- Selecting Converter mode keeps/defaults the Virtual Pin list to V0..Vn rather than replacing it with Relay1..RelayN.
- The device form displays a specific validation hint when a required field is missing, instead of leaving SIMPAN disabled without explanation.
- Blynk region host defaults to sgp1.blynk.cloud, port 8883 and TLS enabled.

## v1.7.0 – Modern dashboard & monitoring

- Refreshed dashboard palette with a cleaner modern dark/light appearance.
- Added a per-device monitoring panel showing inferred connection state, protocol, configured polling interval, number of relays with known state, and last polling time.
- Added explicit explanatory status text: connectivity is inferred from successful relay-status reads and is not a dedicated Blynk heartbeat.
- Existing Timer and Jadwal controls remain available in their dedicated tabs. Timer and schedule commands still depend on compatible ESP32 firmware/datastream mappings.
- Monitoring remains active while the Android app process is active; it is not an always-on background service. Interval polling is clamped to at least 5 seconds per device.


## v1.8.0 – Tab monitoring dan countdown otomatisasi

- Monitoring koneksi dipindahkan ke tab tersendiri setelah Kontrol, Timer, dan Jadwal.
- Ringkasan perangkat tetap berada di tab Kontrol agar halaman monitoring lebih fokus.
- Tab Timer menampilkan status aktif/nonaktif, target akhir ON/OFF, dan countdown setelah perintah timer berhasil diterima. Countdown timer berjalan selama layar fitur terbuka; status timer lokal tidak dipulihkan setelah aplikasi ditutup atau perangkat berganti.
- Tab Jadwal menampilkan status aktif/nonaktif dan countdown menuju aksi ON/OFF berikutnya berdasarkan jam lokal perangkat Android.
- Countdown jadwal merupakan estimasi sisi aplikasi dari waktu yang tersimpan; eksekusi jadwal tetap dilakukan oleh firmware ESP32.


## Timer dan jadwal dengan firmware N2 IOT
- Timer Android memakai menit, bukan detik; rentang 1–10080 menit (maksimal 7 hari).
- APK mengirim perintah `ON,minutes` / `OFF,minutes` ke V4–V7. Firmware N2 IOT harus menggunakan kontrak yang sama.
- V16–V19 menjadi input enable jadwal (`0`/`1`). Status otomatisasi dibaca dari V20–V23 sebagai CSV `scheduleEnabled,timerActive,remainingSeconds,timerTarget,onMinute,offMinute`; buat V20–V23 sebagai datastream String/Text.
- Blynk MQTT Device dan standalone MQTT diaktifkan melalui adapter masing-masing; fitur Timer/Jadwal berbasis pin Blynk HTTPS tersedia pada Blynk HTTPS dan Blynk MQTT Data Converter.

### Pemetaan datastream Blynk yang diperlukan firmware N2 IOT
| Pin | Fungsi | Tipe |
|---|---|---|
| V0–V3 | Relay CH1–CH4 | Integer |
| V4–V7 | Timer `ON,menit` / `OFF,menit` / `CANCEL` | String |
| V8–V11 | Waktu ON dalam menit sejak tengah malam | Integer |
| V12–V15 | Waktu OFF dalam menit sejak tengah malam | Integer |
| V16–V19 | Enable jadwal 0/1 | Integer |
| V20–V23 | Status otomatisasi CSV | String |

V20–V23 harus dibuat sebagai datastream String/Text dan dipisahkan dari V16–V19 agar perintah enable jadwal tidak tertimpa data status.


## UI/UX v2.2.6

- Bottom navigation simplified to: Home, Monitor, Jadwal, Timer, Energi.
- The separate Kontrol destination was removed; relay control remains on Home.
- Device edit/delete actions remain available from the Home device card.
- Monitoring, schedule, timer, and energy destinations are mapped to their existing screens.
