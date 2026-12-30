# Audit & Correction — Topic Group and Architecture

Tanggal: 30 Desember 2026

## Temuan utama

1. Dialog Topic Group menutup dirinya segera setelah memanggil `saveTopic`, sementara penyimpanan berjalan asynchronous di `viewModelScope`. Kegagalan database tidak ditampilkan kepada pengguna sehingga tampak seperti tombol Simpan tidak bekerja.
2. `saveTopic` sebelumnya memakai `OnConflictStrategy.REPLACE`. Pada Room/SQLite, REPLACE dapat menghapus baris lama sebelum memasukkan baris baru; untuk entitas yang memiliki relasi foreign key, perilaku ini berisiko mengaktifkan cascade delete.
3. Validasi nama group, base topic, dan keberadaan akun belum dilakukan di lapisan repository.
4. Proses restore backup menjalankan beberapa operasi hapus/simpan terpisah tanpa transaksi. Jika salah satu insert gagal, database dapat tertinggal dalam keadaan parsial.
5. Pemindahan urutan panel dilakukan melalui beberapa update terpisah, sehingga observer dapat melihat urutan sementara yang belum konsisten.

## Koreksi

- Dialog Topic Group sekarang tetap terbuka sampai operasi database benar-benar berhasil.
- Tombol simpan dinonaktifkan saat proses berjalan, ada indikator proses dan pesan error yang bisa dibaca.
- Repository memvalidasi akun induk, nama group wajib, nama duplikat per akun (case-insensitive), panjang field, spasi, wildcard `+`/`#`, dan segmen topic kosong.
- Insert Topic Group menggunakan `ABORT`, bukan `REPLACE`, untuk mencegah penggantian baris yang tidak disengaja.
- Restore backup dijalankan dalam satu transaksi database.
- Pengurutan ulang panel dijalankan dalam satu transaksi database.

## Batasan yang masih perlu ditangani pada tahap lanjutan

- Foreground service masih berupa kerangka dan belum menjadi pemilik tunggal session MQTT.
- Koneksi MQTT masih dimiliki oleh `MqttManager` yang dibuat oleh Activity; perlu dipindahkan ke application-scoped container agar tidak bergantung pada lifecycle Activity.
- Status koneksi broker perlu dipancarkan sebagai Flow dari satu sumber kebenaran, bukan hanya disimpan sebagai string status di Room.
- Perlu pengujian instrumentasi Room/foreign key dan pengujian broker nyata untuk reconnect, subscribe failure, duplicate topic, dan publish/ACK.
- Kredensial broker masih perlu dipindahkan ke penyimpanan terenkripsi.

## Validasi

- Struktur source diperiksa setelah perubahan.
- ZIP diperiksa dengan `unzip -t`.
- Build Gradle/Android belum dijalankan di lingkungan ini; jangan menganggap APK telah berhasil dibangun sampai CI atau build lokal selesai.
