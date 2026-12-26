# NOVIA HOME — MQTT-only Android Client

## Arsitektur

- MQTT over TLS/EMQX adalah satu-satunya jalur komunikasi cloud.
- Android menggunakan Eclipse Paho MQTT 3.1.1.
- Topic dasar: `novia/{deviceId}`.
- Perintah: `novia/{deviceId}/cmd/relay`, `/cmd/timer`, dan `/cmd/schedule`.
- Status dan ACK diterima melalui `novia/{deviceId}/state/#`.
- Dashboard AP ESP32 tetap menjadi jalur kontrol lokal ketika broker atau internet tidak tersedia.
- Timer, jadwal, relay fisik, dan dashboard lokal tetap dieksekusi firmware; Android hanya mengirim perintah dan menampilkan status.

## Fitur Android

- Registry perangkat ESP32 menggunakan Room.
- Kredensial MQTT disimpan terenkripsi AES-GCM melalui Android Keystore.
- Monitoring relay, riwayat aktivitas, widget, timer, jadwal, dan pemantauan energi.
- Satu implementasi adapter MQTT; tidak ada pemilih protokol atau adapter cloud alternatif.
- Database migration 3→4 menghapus kolom kredensial lama yang tidak lagi dipakai. Record perangkat lama yang bukan MQTT dikonversi menjadi record MQTT dengan kredensial broker kosong; isi ulang host, username, dan password broker sebelum digunakan.

## Firmware yang kompatibel

Gunakan firmware N2 IOT MQTT-only. Device ID di aplikasi harus sama persis dengan `mqtt_device` di firmware (huruf kecil, angka, tanda hubung; maksimal 24 karakter).

## Build

Buka proyek di Android Studio dengan JDK 17 dan Android SDK 35, lalu jalankan:

```bash
gradle assembleDebug
```

Repository ini tidak menyertakan Gradle Wrapper. Workflow GitHub Actions tersedia untuk membangun APK debug.

## Status verifikasi

Perubahan ini merupakan revisi source. Jalankan build CI/Android Studio dan uji migrasi database pada perangkat yang sudah memiliki database versi sebelumnya. Setelah build berhasil, uji MQTT reconnect, ACK, kontrol relay, timer, jadwal, widget, serta fallback AP lokal sebelum memasang sebagai versi harian.
