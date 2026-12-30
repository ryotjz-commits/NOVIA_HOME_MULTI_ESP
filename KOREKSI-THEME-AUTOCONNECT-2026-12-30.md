# Koreksi Theme Toggle dan MQTT Auto-connect

## Perbaikan
1. Tombol tema header sekarang mengubah `themeMode` ke `Light` atau `Dark`, bukan hanya mengubah state `darkMode` yang tidak dipakai ketika mode tema bukan System.
2. Ikon tombol mengikuti mode tema aktif.
3. Saat MainActivity membuat AppViewModel, aplikasi membaca seluruh akun broker tersimpan setelah reset status koneksi, menjalankan foreground service, lalu mencoba menyambungkan setiap broker.
4. Jika tidak ada broker yang berhasil tersambung, foreground service dihentikan.

## Pengujian yang harus dilakukan
- Header: tekan tema berulang, pastikan Light/Dark berganti dan tetap setelah aplikasi dibuka ulang.
- Broker: simpan minimal satu akun, tutup aplikasi sepenuhnya lalu buka kembali; broker harus mencoba connect otomatis.
- Uji broker offline: aplikasi harus tetap terbuka dan status akun menunjukkan gagal/terputus, bukan crash.
- Uji lebih dari satu akun: semua akun tersimpan harus dicoba satu per satu.

Catatan: koneksi otomatis dipicu ketika pengguna membuka aplikasi kembali. Android dapat menghentikan proses aplikasi; ini bukan jaminan koneksi persisten setelah force-stop atau reboot perangkat. Build Gradle belum diverifikasi pada lingkungan ini.
