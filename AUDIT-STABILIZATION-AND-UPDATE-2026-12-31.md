# Audit stabilisasi dan sistem update — 2026-12-31

## Perubahan pada source

### Siklus hidup dan MQTT
- Repository, Room DAO, dan MQTT manager sekarang dibuat satu kali per proses melalui `N2Application`. Activity recreation tidak lagi membuat MQTT client dan collector baru.
- Startup hanya mencoba koneksi untuk akun yang belum tersambung; koneksi aktif tidak diputus hanya karena Activity dibuat ulang.
- Status Room tidak di-reset setiap kali ViewModel dibuat, karena hal itu dapat menampilkan status DISCONNECTED sementara koneksi proses masih aktif.
- Collector MQTT menangani kegagalan satu pesan tanpa berhenti permanen, dan tetap meneruskan `CancellationException`.

### Penyimpanan dan backup
- Riwayat MQTT dibatasi hingga 2.000 entri; payload/topik log disimpan dengan batas panjang agar log tidak tumbuh tanpa kendali.
- Impor backup dibatasi 5 MB, jumlah record dibatasi, relasi diperiksa, dan ID duplikat ditolak sebelum database lama diganti.
- Penggantian data tetap dilakukan di transaksi Room.

### Update GitHub
- Tambah pemeriksaan GitHub Releases API untuk repository `ryotjz-commits/NOVIA_HOME_MULTI_ESP`.
- UI Pengaturan menampilkan versi lokal, versi release, tanggal rilis, changelog, dan status pemeriksaan.
- APK diunduh menggunakan Android DownloadManager dan diteruskan ke installer Android; tidak ada pemasangan diam-diam.
- Hanya URL HTTPS pada host `github.com` yang diterima untuk unduhan APK.
- Tambah workflow `Android Release` untuk membangun APK bertanda tangan dan menerbitkan GitHub Release ketika tag `vMAJOR.MINOR.PATCH` didorong.
- Versi APK release mengikuti tag Git. `versionCode` dihitung monotonik dari `MAJOR.MINOR.PATCH`; format tag dibatasi ke `vMAJOR.MINOR.PATCH`.

## Hal yang harus disiapkan pemilik repository

Workflow release memerlukan GitHub Actions secrets `N2_KEYSTORE_BASE64`, `N2_KEYSTORE_PASSWORD`, `N2_KEY_ALIAS`, dan `N2_KEY_PASSWORD`. Keystore wajib sama untuk seluruh rilis. Kehilangan atau penggantian keystore menyebabkan Android menolak update di atas instalasi lama.

Buat tag versi, misalnya `v1.0.2`, setelah menaikkan `versionCode`, lalu push tag tersebut. Workflow akan membuat GitHub Release beserta APK.

## Temuan / batasan yang masih perlu perhatian

1. MQTT manager kini hidup pada lingkup Application, tetapi foreground service belum menjadi pemilik koneksi MQTT. Service masih berupa penjaga proses/notifikasi; pemulihan setelah proses dihentikan sistem tetap mengandalkan startup aplikasi berikutnya.
2. Kredensial broker masih tersimpan di Room tanpa enkripsi tingkat database. File backup JSON juga memuat username/password; simpan backup secara privat dan jangan unggah ke repository publik.
3. TLS MQTT masih bergantung pada konfigurasi akun dan sertifikat broker. Jangan gunakan koneksi tanpa TLS melalui jaringan yang tidak dipercaya.
4. Update checker memakai GitHub Releases, bukan setiap commit. Push ke branch belum menjadi update yang dapat dipasang sampai ada tag dan GitHub Release dengan APK.
5. APK update hanya bisa dipasang di atas aplikasi yang sudah ada jika `applicationId`, `versionCode`, dan sertifikat penandatangan sesuai. Instalasi debug dari key yang berbeda mungkin perlu dihapus dahulu.

## Verifikasi

- Pemeriksaan statis pada source dan konfigurasi dilakukan setelah patch.
- Tes unit perbandingan versi ditambahkan.
- Build Android penuh, tes unit Gradle, uji instalasi update, uji MQTT broker, dan pengujian perangkat ESP32 belum dapat dijalankan pada lingkungan ini karena toolchain Android/Gradle dan perangkat/broker tidak tersedia. CI GitHub perlu dijalankan setelah ZIP di-commit.
6. ZIP/repository yang diaudit ini hanya berisi source Android; source firmware ESP32 tidak ikut di dalamnya. Karena itu implementasi `cmd/sync` pada firmware dan kontrak topic/payload aktual perangkat belum dapat diverifikasi dari paket ini. Jika firmware tidak menangani `novia/{deviceId}/cmd/sync`, status dashboard tetap menunggu retained state atau laporan periodik perangkat.
7. Nilai widget (`AppRepository.values`) masih merupakan state memori, bukan snapshot Room. Saat proses Android dibuat ulang, nilainya kosong sementara sampai broker/perangkat mengirim ulang state.
