# N2 IOT MQTT — Dynamic Dashboard

Aplikasi Android berbasis MQTT. Dashboard **kosong saat instalasi** dan seluruh akun, Topic Group, komponen, topic, payload, JSON path, QoS, serta susunan tile dibuat manual oleh pengguna. Tidak ada relay/card contoh yang dibuat otomatis.

## Komunikasi
- MQTT 3.1.1 melalui broker; TLS dapat diaktifkan pada akun.
- Publish dan Subscribe ditentukan per komponen.
- QoS 0/1/2, retained publish, wildcard subscription MQTT (`+` dan `#`).
- Status/payload masuk dipetakan ke widget melalui JSON path. Path mendukung object dan array, misalnya `$.ch1` atau `$.channels[0].timerActive`.
- Komponen tidak mengasumsikan relay. Pengguna memilih tipe dan mengisi topic/payload secara manual.

## Kontrak firmware N2 Smart yang disertakan
Untuk Device ID `esp1` (ubah sesuai konfigurasi firmware):

| Arah | Topic |
|---|---|
| Android → ESP32 | `novia/esp1/cmd/relay` |
| Android → ESP32 | `novia/esp1/cmd/timer` |
| Android → ESP32 | `novia/esp1/cmd/schedule` |
| ESP32 → Android | `novia/esp1/state/relay` |
| ESP32 → Android | `novia/esp1/state/automation` |
| ESP32 → Android | `novia/esp1/state/status` |
| ESP32 → Android | `novia/esp1/state/ack` |

Firmware saat ini menerima command JSON untuk `relay`, `timer`, dan `schedule`. Widget MQTT generik dapat dipakai untuk perangkat lain bila perangkat/broker tujuan memang menyediakan topic dan payload yang dikonfigurasi. Widget generik tidak menambahkan kemampuan baru ke firmware ESP32 dengan sendirinya.

## Setup manual
1. Tambahkan akun broker. Isi host, port, username/password, dan aktifkan TLS sesuai konfigurasi broker. Firmware N2 Smart bawaan memakai EMQX TLS port `8883`.
2. Buat Topic Group, misalnya base topic `novia/esp1`.
3. Tambahkan widget dari Dashboard. Pilih tipe, isi publish/subscribe topic, payload, JSON path, QoS, retained, ikon, dan ukuran.
4. Hubungkan akun MQTT.

## Batasan verifikasi
ZIP source telah diperiksa dan dikoreksi. Build APK penuh dan uji komunikasi broker/perangkat fisik belum dijalankan pada lingkungan ini.


## Pembaruan aplikasi

Aplikasi dapat memeriksa GitHub Release terbaru melalui **Pengaturan → Pembaruan aplikasi**. Untuk menerbitkan APK update, ikuti panduan [UPDATE-GITHUB-RELEASE.md](UPDATE-GITHUB-RELEASE.md). Rilis harus memakai tag `vMAJOR.MINOR.PATCH` dan keystore Android release yang sama untuk setiap versi.

## Stabilization Phase 2

- MQTT reconnect is now initiated by `MqttForegroundService`; the service restores all saved brokers after startup/recreation.
- Broker passwords are encrypted at rest with AES-GCM and an Android Keystore key.
- Last received component values are cached with Preferences DataStore and restored on app relaunch.
- GitHub APK downloads are checked against the release asset SHA-256 digest before opening the Android installer.

See `AUDIT-PHASE2-SECURITY-MQTT-RECOVERY-2026-12-31.md` for limitations and test requirements. JSON exports still contain broker passwords in plaintext so they can be restored on another device; protect backup files accordingly.
