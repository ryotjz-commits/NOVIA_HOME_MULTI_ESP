# NOVIA HOME MULTI ESP — Stabilization Patch

## Perubahan dalam patch ini

1. **Toggle MQTT dinormalisasi**: status dibandingkan secara trim/case-insensitive, mendukung nilai scalar angka (mis. `1` vs `1.0`) dan boolean/teks umum (`true`, `ON`, `yes`, `aktif`). Tombol menentukan payload ON/OFF dari status aktual yang terakhir diterima.
2. **Warna komponen dipisahkan**: editor kini menyediakan palet untuk warna ON dan OFF, input HEX bebas, serta validasi HEX 6 digit sebelum disimpan.
3. **Warna dashboard benar-benar memakai konfigurasi**: ikon, teks status, border, dan track/thumb saklar menggunakan `colorActive` atau `colorInactive`. Nilai warna lama/tidak valid memakai fallback agar tidak membuat crash.
4. **Tema disimpan**: mode System/Light/Dark dan accent disimpan pada SharedPreferences dan dipulihkan saat aplikasi dibuka lagi.
5. **Foreground service dihubungkan dengan aksi koneksi**: layanan mulai ketika pengguna meminta koneksi MQTT, tetap aktif selama minimal satu broker tersambung, dan dihentikan setelah semua koneksi diputus/reset/restore. Service memakai `START_NOT_STICKY`; setelah proses aplikasi dihentikan sistem, pengguna perlu membuka aplikasi dan menyambung ulang.
6. **Reset dan restore menutup sesi MQTT terlebih dahulu**: mencegah sesi broker lama terus berjalan menggunakan konfigurasi yang telah dihapus/diganti.
7. **Permission connected-device**: menambahkan `CHANGE_NETWORK_STATE` dan `CHANGE_WIFI_STATE` sebagai prasyarat foreground service connected-device pada perangkat Android modern.

## Batasan yang masih perlu diuji

- Build Gradle/APK belum dapat dijalankan di lingkungan audit ini karena project tidak menyertakan Gradle Wrapper dan executable Gradle tidak tersedia.
- Belum ada pengujian broker MQTT nyata, firmware ESP32, TLS/WebSocket, reconnect saat jaringan berpindah, atau pengujian perangkat Android OEM.
- Auto-connect setelah proses aplikasi benar-benar dihentikan/reboot belum ditambahkan. Pengguna perlu membuka aplikasi dan menekan Hubungkan lagi. Ini disengaja agar tidak mengaktifkan broker secara diam-diam tanpa preferensi auto-connect yang eksplisit.
- Kredensial broker masih berada di Room dan ikut backup JSON dalam bentuk biasa. Sebelum distribusi publik, perlu migrasi penyimpanan rahasia ke Android Keystore/Encrypted storage serta desain backup yang meminta persetujuan pengguna.
- Database masih Room schema v1. Penambahan field baru harus disertai migration; patch ini tidak menambah kolom database.
- Timer dan schedule masih membutuhkan uji kompatibilitas payload dengan firmware ESP32 yang digunakan.

## Pengujian manual wajib

1. Buat broker dan topic group; sambungkan broker.
2. Uji status switch dengan payload `1/0`, `true/false`, `ON/OFF`, dan nilai ON khusus.
3. Ubah warna aktif/nonaktif per komponen, simpan, tutup editor, lalu pastikan dashboard memakai warna tersebut.
4. Masukkan HEX salah dan pastikan aplikasi menolak penyimpanan.
5. Ubah tema System/Light/Dark, tutup paksa aplikasi, lalu buka ulang dan pastikan pilihan tema pulih.
6. Hubungkan dua broker; putuskan satu per satu dan pastikan foreground notification baru hilang setelah koneksi terakhir diputus.
7. Uji reset data dan restore backup saat broker sedang tersambung.
8. Uji timer, schedule, QoS 0/1/2, retained, TLS dan WebSocket dengan broker serta firmware target.
