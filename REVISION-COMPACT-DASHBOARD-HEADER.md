# NOVIA HOME – Compact Dashboard Header

## Perubahan
- Menghapus label `BROKER` yang berdiri sendiri.
- Menggabungkan judul `Perangkat`, filter broker, dan jumlah tile ke dalam satu baris.
- Filter broker dipindahkan ke dropdown ringkas; pilihan `Semua` dan seluruh akun tetap tersedia.
- Mengganti judul `Panel perangkat` menjadi `Perangkat`.
- Mengurangi padding vertikal area atas dashboard agar kartu perangkat tampil lebih dekat ke header aplikasi.

## Batas perubahan
Hanya tata letak header Dashboard yang diubah. Navigasi sidebar, data broker, MQTT, kontrol komponen, timer, schedule, dan editor komponen tidak diubah.

## Verifikasi
Source telah diperbarui. Kompilasi Gradle belum dapat dijalankan pada lingkungan ini karena executable `gradle` tidak tersedia. Jalankan Build Debug APK untuk verifikasi akhir.
