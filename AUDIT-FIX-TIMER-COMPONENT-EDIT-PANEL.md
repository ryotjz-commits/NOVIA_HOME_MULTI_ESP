# N2 IOT — Fix komponen hilang setelah edit TIMER

## Penyebab
`AppDao.saveComponent()` sebelumnya memakai `@Insert(onConflict = REPLACE)`. Pada SQLite, REPLACE dapat menghapus baris komponen lama lalu memasukkan baris baru. Tabel `panels` memiliki foreign key ke `components` dengan `ON DELETE CASCADE`, sehingga panel yang terhubung ikut terhapus ketika komponen diedit/disimpan.

Akibatnya komponen masih tersimpan, tetapi panel dashboard-nya hilang. Bug ini dapat mengenai semua tipe komponen, bukan hanya TIMER.

## Perbaikan
Mengganti penyimpanan komponen menjadi Room `@Upsert`. Saat ID komponen sudah ada, Room memperbarui baris yang ada tanpa menghapus induk terlebih dahulu, sehingga relasi panel tetap utuh. Saat ID baru, komponen tetap dimasukkan seperti biasa.

## Dampak
- Edit dan simpan komponen TIMER tidak lagi menghapus panel yang sudah ada.
- Edit komponen jenis lain juga mendapat perlindungan yang sama.
- Tidak mengubah skema database, sehingga tidak memerlukan migrasi versi Room.
- Tidak mengubah broker EMQX, kredensial, topic MQTT, firmware, atau payload timer.
- Tidak menghapus/mengubah data akun, Topic Group, komponen, maupun panel yang sudah ada.

## Verifikasi
Periksa skenario: buat komponen dan panel → edit komponen yang sama (ID tetap) → simpan → pastikan panel masih muncul dan konfigurasi terbaru digunakan. Build Android dan uji perangkat tetap perlu dilakukan.
