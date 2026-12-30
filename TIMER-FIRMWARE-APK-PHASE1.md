# N2 IOT — Sinkronisasi APK dengan firmware Timer Pause/Resume (Phase 1)

## Perubahan APK
- Widget `TIMER` kini menyediakan Mulai, Jeda, Lanjut, dan Batal.
- Semua aksi dikirim melalui Publish Topic komponen yang dikonfigurasi pengguna.
- Untuk Jeda/Lanjut/Batal, APK memakai konfigurasi JSON pada Payload ON sebagai basis, mengganti `action`, lalu membuat `requestId` baru.
- Batal memakai Payload OFF sebagai basis bila diisi; bila kosong, memakai Payload ON.
- Tidak ada perubahan Room schema/database dan tidak mengubah tipe komponen lain.

## Konfigurasi komponen TIMER
Publish Topic wajib diarahkan ke:

`novia/{deviceId}/cmd/timer`

Ganti `{deviceId}` dengan Device ID persis seperti yang terdaftar di firmware.

Payload ON contoh (channel 1, timer 10 menit, target relay ON):

```json
{"channel":1,"action":"start","durationMs":600000,"target":1}
```

Payload OFF contoh:

```json
{"channel":1,"action":"cancel"}
```

APK akan mengisi/mengganti `requestId` secara otomatis. Channel valid 1–4, durasi 1–604800000 ms, target 0 atau 1.

## Status timer (opsional)
Untuk menampilkan sisa waktu dari state firmware, atur Subscribe Topic:

`novia/{deviceId}/state/automation`

JSONPath contoh untuk channel 1:

`$.channels[0].remainingMs`

Channel 2–4 memakai indeks `[1]`, `[2]`, `[3]`. Nilai yang tampil adalah sisa waktu dalam milidetik. Firmware menerbitkan status otomatis dan retained.

## Catatan
- Firmware saat ini tetap memakai empat channel fisik; ini bukan scheduler bebas untuk seluruh komponen MQTT.
- Jeda/Lanjut hanya berlaku untuk timer aktif yang sesuai channel.
- ACK firmware berada di `novia/{deviceId}/state/ack`; APK phase ini belum memiliki tampilan ACK khusus.
