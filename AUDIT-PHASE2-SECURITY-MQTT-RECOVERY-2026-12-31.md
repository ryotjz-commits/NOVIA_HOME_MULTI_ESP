# NOVIA HOME MULTI ESP — Audit & Stabilization Phase 2

Tanggal: 31 Desember 2026

## Perubahan yang diterapkan

### 1. MQTT connection ownership
- `MqttForegroundService` sekarang menjadi entry point pemulihan koneksi broker.
- Service memuat seluruh akun tersimpan melalui repository dan meminta `MqttManager` menyambungkan broker satu per satu.
- Service menggunakan `START_STICKY` agar Android dapat membuat ulang service setelah proses dihentikan sistem.
- Service tidak memutus koneksi MQTT dari `onDestroy`, karena manager hidup pada scope `Application` dan mungkin masih dipakai UI.
- ViewModel tidak lagi membuat koneksi MQTT secara langsung; ViewModel hanya meminta service dimulai.
- `MqttManager.connect()` memakai mutex per akun agar dua permintaan koneksi untuk akun yang sama tidak saling memutus.

Catatan: Android tetap dapat membatasi atau menghentikan foreground service berdasarkan kebijakan baterai/vendor, force-stop, atau tindakan pengguna. `START_STICKY` bukan jaminan koneksi 24/7. Saat aplikasi dibuka kembali, service akan memulihkan koneksi.

### 2. Enkripsi password broker
- Password broker yang disimpan baru dienkripsi menggunakan AES-256-GCM.
- Kunci dibuat dan disimpan pada Android Keystore; kunci tidak disimpan di database.
- Format database menggunakan penanda `n2enc:v1:` agar nilai terenkripsi dapat dikenali.
- Password lama yang masih plaintext dimigrasikan menjadi terenkripsi ketika akun dibaca melalui repository.
- MQTT manager mendekripsi password hanya saat autentikasi broker.
- Restore backup mengenkripsi kembali password sebelum memasukkannya ke database.

Penting: file JSON hasil ekspor masih berisi password plaintext agar backup dapat dipindahkan dan dipulihkan. Simpan file backup secara privat. Jika Android Keystore dihapus/di-reset, password terenkripsi pada database lama tidak dapat dipulihkan tanpa backup.

### 3. Snapshot dashboard
- Nilai komponen terakhir disimpan menggunakan Preferences DataStore.
- Ketika proses aplikasi dimulai ulang, nilai terakhir dipulihkan sebelum snapshot baru dari broker masuk.
- Nilai cache adalah snapshot terakhir, bukan bukti perangkat sedang online. Status koneksi MQTT tetap menjadi indikator online/offline.
- Reset seluruh data lokal juga menghapus snapshot dashboard.

### 4. Verifikasi APK update
- Informasi digest SHA-256 dari GitHub Release dibaca bersama asset APK.
- APK yang selesai diunduh diverifikasi terhadap digest SHA-256 sebelum installer Android dibuka.
- Jika GitHub tidak menyediakan digest atau hash tidak cocok, pemasangan otomatis dibatalkan.

## File yang berubah
- `N2Application.kt`
- `data/repository/AppRepository.kt`
- `mqtt/MqttManager.kt`
- `service/MqttForegroundService.kt`
- `ui/AppViewModel.kt`
- `ui/N2App.kt`
- `update/GithubUpdateManager.kt`
- `AndroidManifest.xml`
- Tambahan `security/CredentialVault.kt`

## Pemeriksaan yang dilakukan
- Memeriksa seluruh perubahan source dan referensi konstruktor.
- Memastikan satu-satunya pembuatan `MqttManager` menggunakan `CredentialVault`.
- Memeriksa XML manifest dan integritas ZIP.

## Belum dapat diklaim lulus
Build Gradle, unit test Android, tes broker MQTT, uji restart proses, dan uji pemasangan APK belum dijalankan pada perangkat/toolchain Android. Jalankan workflow Android CI atau `gradle testDebugUnitTest assembleDebug` sebelum memasang hasil ini sebagai build produksi.
