# NOVIA HOME — Pengaturan Ukuran Teks & Warna Ikuti Tema

## Pengaturan ukuran teks
- Menambahkan pengaturan skala teks pada halaman Pengaturan.
- Rentang skala 85%–130%, dengan preset Kecil (90%), Normal (100%), dan Besar (115%).
- Nilai disimpan pada SharedPreferences `n2_theme_preferences` dengan key `text_scale`.
- Skala diterapkan ke Material Typography (headline, title, body, dan label), termasuk line height.

## Warna komponen mengikuti tema
- Menambahkan switch terpisah untuk warna aktif dan warna nonaktif pada Editor Komponen.
- Mode ikut tema disimpan pada kolom warna yang sudah ada menggunakan sentinel `@THEME_ACTIVE` dan `@THEME_INACTIVE`; tidak mengubah skema Room sehingga tidak membutuhkan migrasi database.
- Saat aktif, warna mengikuti `MaterialTheme.colorScheme.primary`.
- Saat nonaktif, warna mengikuti `MaterialTheme.colorScheme.onSurfaceVariant`.
- Jika switch dimatikan, pilihan palet dan HEX manual tetap tersedia.

## Catatan pengujian
Perubahan telah diperiksa secara statis. Build Gradle belum dijalankan di lingkungan ini. Uji pada perangkat: ubah ukuran teks, restart aplikasi, edit komponen dan aktifkan/nonaktifkan kedua switch warna tema, lalu ubah Light/Dark untuk memastikan warna ikut berubah.
