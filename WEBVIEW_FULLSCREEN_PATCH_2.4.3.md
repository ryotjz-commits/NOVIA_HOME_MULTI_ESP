# NOVIA HOME 2.4.3 – WebView Fullscreen

- Saat mode WebView lokal aktif, top app bar APK disembunyikan.
- Header informasi "Dashboard ESP32 Lokal", URL/IP, status, Refresh, dan Ubah IP di atas WebView dihapus.
- Bottom navigation APK tetap tersembunyi selama mode WebView.
- WebView memakai seluruh area konten aplikasi; dashboard asli dari firmware ESP32 tetap ditampilkan apa adanya.
- Gestur pembuka navigation drawer tetap dinonaktifkan saat mode lokal aktif (patch 2.4.2).
- Tombol Back Android tetap digunakan untuk kembali dalam riwayat halaman WebView, lalu keluar dari mode lokal jika tidak ada riwayat.
- Tidak mengubah komunikasi MQTT TLS, Blynk, timer, jadwal, atau dashboard firmware ESP32.

Build APK belum dijalankan di lingkungan ini. Jalankan GitHub Actions untuk memverifikasi kompilasi dan uji pada perangkat.
