# Sistem pembaruan N2 IOT melalui GitHub Release

Aplikasi memeriksa endpoint GitHub API `releases/latest` pada repository `ryotjz-commits/NOVIA_HOME_MULTI_ESP`. APK hanya ditawarkan jika tag Release lebih tinggi dari `versionName` lokal. Pemeriksaan tidak memerlukan token untuk repository publik.

## Cara menerbitkan update

1. Pastikan tag versi baru lebih tinggi dari release sebelumnya. Workflow menghitung `versionCode` dari tag `MAJOR.MINOR.PATCH` agar selalu meningkat; `versionName` APK release juga diambil langsung dari tag.
2. Buat satu Android release keystore dan simpan dengan aman. Jangan commit file keystore ke repository.
3. Pada GitHub repository, buka **Settings → Secrets and variables → Actions**, lalu buat secrets:
   - `N2_KEYSTORE_BASE64`: isi file `.jks` yang sudah di-Base64.
   - `N2_KEYSTORE_PASSWORD`: password keystore.
   - `N2_KEY_ALIAS`: alias key.
   - `N2_KEY_PASSWORD`: password key.
4. Buat dan push tag yang sama dengan versi, misalnya `v1.0.2`:
   `git tag v1.0.2 && git push origin v1.0.2`
5. Workflow **Android Release** membangun APK release bertanda tangan dan melampirkannya ke GitHub Release.
6. Pengguna membuka Pengaturan → Pembaruan aplikasi → Periksa update → Unduh & pasang pembaruan.

## Peringatan tanda tangan Android

Android hanya mengizinkan update di atas aplikasi terpasang jika `applicationId` dan sertifikat penandatangan sama. Keystore release harus disimpan permanen dan dipakai untuk seluruh rilis berikutnya. Jika APK yang saat ini terpasang ditandatangani dengan debug key atau keystore lain, APK release baru tidak dapat dipasang sebagai update langsung. Lakukan migrasi satu kali: ekspor backup JSON, hapus aplikasi lama, pasang APK Release pertama, lalu pulihkan backup. Setelah itu seluruh update harus memakai keystore release yang sama.

## Perilaku dan batasan

- Hanya GitHub Release stabil terbaru yang diperiksa; tag commit biasa bukan update.
- Asset APK harus dilampirkan ke Release. Workflow release otomatis melakukannya.
- Jika tidak ada APK asset, aplikasi menampilkan Release tetapi tidak menawarkan unduhan.
- Unduhan memakai Android DownloadManager. Pemasangan tetap melalui installer Android dan memerlukan izin "Install unknown apps" untuk aplikasi ini.
- API GitHub dapat membatasi permintaan; aplikasi menampilkan pesan kegagalan dan pengguna dapat mencoba lagi.
- Jangan pernah mengganti atau kehilangan release keystore. Simpan backup offline yang aman.

## Membuat keystore pertama kali

Jika belum memiliki keystore, buat satu kali pada komputer tepercaya yang memiliki Java `keytool`:

```bash
keytool -genkeypair -v -keystore n2-release.jks -alias n2release -keyalg RSA -keysize 2048 -validity 10000
base64 -w 0 n2-release.jks
```

Salin hasil Base64 ke secret `N2_KEYSTORE_BASE64`, lalu isi password dan alias pada tiga secret lainnya. Simpan file `.jks` dan password di dua tempat aman yang terpisah. Jangan kirim keystore atau password melalui chat publik, issue, atau commit repository.

## Validasi integritas APK

- Aplikasi membaca digest SHA-256 asset APK dari GitHub Releases API.
- Setelah DownloadManager menyelesaikan unduhan, aplikasi menghitung ulang SHA-256 file lokal.
- Installer Android hanya dibuka jika hash cocok. Jika digest tidak tersedia atau hash berbeda, pemasangan otomatis dibatalkan.
- Halaman Settings juga memeriksa release secara otomatis ketika dibuka; tombol pemeriksaan manual tetap tersedia.
