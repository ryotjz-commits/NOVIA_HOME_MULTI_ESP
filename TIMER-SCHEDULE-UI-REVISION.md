# N2 IOT — Revisi UI TIMER dan SCHEDULE

## TIMER
- Pengaturan channel 1–4.
- Durasi diinput sebagai menit dan detik; aplikasi membangkitkan payload JSON firmware.
- Target akhir dapat dipilih ON atau OFF.
- Tombol dashboard Mulai, Jeda, Lanjut, dan Batal tetap menggunakan protokol firmware terbaru.
- Batas durasi mengikuti firmware: 1–604800000 ms (maksimal 7 hari).
- Publish topic: `novia/{deviceId}/cmd/timer`.

## SCHEDULE
- Komponen baru dengan pemilih waktu Android untuk waktu ON dan OFF.
- Channel 1–4 dan toggle aktif/nonaktif.
- Payload otomatis menggunakan `channel`, `enabled`, `onMinute`, `offMinute`.
- `onMinute` dan `offMinute` dihitung sebagai menit sejak tengah malam (0–1439), sesuai parser firmware.
- Jadwal harian; tidak ada pemilih hari karena firmware belum menyediakan parameter hari.
- Publish topic: `novia/{deviceId}/cmd/schedule`.
- Subscribe topic perlu diarahkan ke `novia/{deviceId}/state/automation`; JSONPath dibuat berdasarkan channel.

## Kompatibilitas dan batas verifikasi
- Tidak ada perubahan skema Room/database.
- Payload disimpan pada kolom komponen yang sudah ada.
- Konfigurasi Topic Group, publish topic, subscribe topic, dan alur komponen/panel yang ada tetap dipakai.
- Source ZIP telah diperiksa integritasnya. Build APK belum dapat dijalankan di lingkungan ini karena Gradle/Android SDK tidak tersedia; lakukan build dan uji perangkat sebelum instalasi produksi.
