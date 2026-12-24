# NOVIA HOME 2.4.1 – WebView Lokal Stabilitas

## Perubahan
- Mempertahankan dashboard web bawaan ESP32 di dalam WebView; tidak membuat ulang UI dashboard di Android.
- Menambahkan indikator status pemuatan/koneksi lokal.
- Menambahkan tombol refresh dan coba lagi tanpa keluar dari mode lokal.
- Menangani kegagalan jaringan utama dan respons HTTP error pada halaman utama.
- Tombol Back menelusuri riwayat halaman WebView terlebih dahulu; kembali ke dashboard APK jika riwayat habis.
- Membersihkan WebView saat layar lokal dilepas untuk mengurangi risiko kebocoran resource.
- Membatasi navigasi halaman ke host dan port HTTP ESP32 yang dikonfigurasi.
- Tidak menambahkan Local AP fallback otomatis. Alamat IP tetap dapat diisi manual dan disimpan seperti sebelumnya.

## Kompatibilitas
- Tidak mengubah adapter MQTT EMQX TLS, Blynk HTTPS, database Room, timer, jadwal, widget, atau protokol relay.
- WebView tetap menggunakan dashboard yang disediakan firmware ESP32.

## Verifikasi
- Pemeriksaan source statis dilakukan.
- Build Gradle belum dijalankan di lingkungan ini karena Gradle executable/Gradle Wrapper tidak tersedia. Jalankan `gradle assembleDebug` melalui workflow GitHub Actions sebelum memasang APK.
- Uji perangkat tetap diperlukan: buka dashboard, navigasi internal, Back, refresh, ubah IP, putus/sambung Wi-Fi, dan keluar/masuk mode lokal berulang kali.
