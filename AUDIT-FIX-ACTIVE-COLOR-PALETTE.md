# Audit & koreksi — palet warna aktif komponen (30-12-2026)

## Temuan
1. Editor komponen memang memiliki `colorActive`, tetapi pilihan warna lama hanya lima nilai.
2. Setiap pilihan ditampilkan sebagai teks `●` biasa melalui `FilterChip`; warna teks tidak mengikuti warna yang dipilih. Akibatnya palet terlihat seperti titik seragam dan pengguna tidak dapat membedakan warna.
3. Kartu dashboard membaca `activeColor` dari hasil query Room, tetapi renderer sebelumnya memakai `MaterialTheme.colorScheme.primary` untuk indikator aktif dan track Switch. Warna yang dipilih di editor tersimpan, namun tidak benar-benar diterapkan ke tampilan dashboard.

## Koreksi
- Mengganti kontrol warna menjadi swatch bulat berwarna yang bisa digulir horizontal.
- Menambahkan 12 pilihan warna: biru, cyan, teal, hijau, lime, kuning, oranye, merah, pink, magenta, ungu, dan slate.
- Warna terpilih diberi outline dan tanda centang; kode HEX ditampilkan di bawah palet.
- Renderer dashboard sekarang menggunakan `panel.activeColor` saat komponen aktif, termasuk border, ikon, teks status, dan track Switch.
- Warna nonaktif tetap mengikuti tema aplikasi agar kontras tetap terjaga.

## Berkas yang diubah
`app/src/main/java/com/noviahome/multiesp/ui/N2App.kt`

## Catatan verifikasi
Perubahan kode sudah diterapkan pada source. Build Gradle dan uji langsung pada perangkat Android tetap perlu dijalankan untuk memastikan tidak ada masalah yang hanya muncul pada toolchain/perangkat pengguna.
