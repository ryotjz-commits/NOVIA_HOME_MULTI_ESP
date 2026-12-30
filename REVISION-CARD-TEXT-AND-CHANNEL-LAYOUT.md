# Revisi Dashboard — Teks Kartu dan Badge Channel

## Perubahan
- Menambahkan pengaturan **Ukuran teks kartu** terpisah dari ukuran teks aplikasi.
- Skala teks kartu disimpan pada SharedPreferences (`card_text_scale`) dan dipulihkan saat aplikasi dibuka kembali.
- Pengaturan memengaruhi tipografi di dalam kartu Dashboard tanpa mengubah ukuran teks menu dan halaman lain.
- Badge channel CH1/CH2/CH3 sekarang ditampilkan pada baris tersendiri, diberi lebar minimum, dan teks dipaksa satu baris agar tidak terpecah vertikal.
- Nama tipe komponen dibatasi satu baris dengan ellipsis supaya tidak mendorong badge channel menjadi terlalu sempit.

## Catatan verifikasi
Perubahan telah diperiksa secara statis pada source. Build Gradle belum dijalankan di lingkungan ini, jadi tetap perlu diuji melalui build APK.
