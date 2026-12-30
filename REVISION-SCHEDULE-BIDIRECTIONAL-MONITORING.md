# Revisi N2 IOT — SCHEDULE dua arah dan Monitoring

## Perubahan source
- Menambahkan jenis komponen `SCHEDULE` dengan pemilih waktu ON/OFF, channel 1–4, dan toggle aktif.
- Payload command dibentuk otomatis sesuai protokol firmware: `channel`, `enabled`, `onMinute`, `offMinute`.
- Saat komponen SCHEDULE disimpan, aplikasi mengirim konfigurasi ke Publish Topic komponen.
- Status `state/automation` dibaca melalui Subscribe Topic komponen dan JSONPath channel yang dipilih (`$.channels[index]`).
- Status dari ESP32 disimpan kembali ke konfigurasi lokal agar saat editor dibuka, nilai jadwal mengikuti ESP32 (ESP32 sebagai sumber kebenaran).
- Menambahkan tab bawah Monitoring yang menampilkan semua komponen terkonfigurasi, termasuk relay/switch, timer, dan schedule berdasarkan data MQTT yang masuk.
- Database Room tidak diubah; tidak ada migrasi skema.

## Persyaratan sinkronisasi firmware
ESP32 harus menerbitkan objek status automation ke topic `novia/{deviceId}/state/automation` saat boot, setelah konfigurasi schedule berubah, dan secara periodik/ketika status berubah. Objek tiap channel harus memuat `channel`, `scheduleEnabled`, `scheduleOn`, `scheduleOff`, dan `windowActive`. Tanpa publikasi status dari ESP32, APK tidak dapat mengetahui perubahan jadwal yang dilakukan langsung di firmware.

## Catatan verifikasi
ZIP sumber telah diperiksa integritasnya. Build Android belum dijalankan di lingkungan ini karena Gradle/Android SDK tidak tersedia. Uji runtime wajib dilakukan pada broker dan firmware aktual.
