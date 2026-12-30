# Audit & Patch MQTT Recovery — 2026-12-31

## Temuan pada Android

1. `MqttManager.connect()` memakai `future.get()` tanpa timeout. Koneksi broker yang menggantung dapat menahan percobaan awal dan menunda pemulihan.
2. Proses SUBSCRIBE/UNSUBSCRIBE dan PUBLISH juga tidak memiliki batas waktu sehingga state koneksi dapat tampak macet.
3. Sesudah subscribe, aplikasi hanya menunggu pesan state/retained. Tidak ada permintaan snapshot eksplisit dari ESP32.
4. `MqttForegroundService` hanya menjaga foreground notification; objek `MqttManager` tetap dibuat oleh `MainActivity`. Service bukan pemilik koneksi MQTT.
5. `AppRepository.values` adalah StateFlow memori dan mulai kosong setelah proses aplikasi dibuat ulang. Karena itu dashboard memerlukan state MQTT baru dari broker/perangkat setelah startup.

## Temuan pada firmware

Firmware sudah mempublikasikan relay dan automation sebagai retained ketika MQTT tersambung, serta setiap 60 detik. Topic yang didefinisikan adalah:
- `novia/{deviceId}/state/relay`
- `novia/{deviceId}/state/automation`
- `novia/{deviceId}/state/status`

Namun belum ada command untuk meminta snapshot secara eksplisit dari aplikasi.

## Patch

- Tambahkan timeout 15 detik untuk connect MQTT, 10 detik untuk subscribe/publish, dan timeout lebih singkat untuk unsubscribe/disconnect.
- Setelah subscribe state topics, Android mengirim `novia/{deviceId}/cmd/sync` satu kali per siklus koneksi/subscription.
- Firmware menerima `cmd/sync` lalu menerbitkan ulang relay, automation, dan status sebagai retained.
- Android tidak menghentikan foreground service hanya karena koneksi awal gagal; retry manager tetap diberi kesempatan berjalan.

## Kontrak topic

Aplikasi harus mempunyai Subscribe Topic konkret seperti `novia/esp1/state/relay` dan/atau `novia/esp1/state/automation`. Prefix sebelum `/state/` dipakai untuk membentuk `novia/esp1/cmd/sync`.

## Batas verifikasi

Patch telah diperiksa secara statis. Build Gradle dan kompilasi firmware belum dijalankan pada toolchain Android/Arduino di lingkungan ini. Uji pada broker dan perangkat fisik tetap diperlukan.
