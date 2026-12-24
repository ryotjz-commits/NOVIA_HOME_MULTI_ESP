# Koreksi Kompatibilitas Novia Home APK ↔ N2 Firmware

Tanggal: 24 Desember 2026

## Perubahan

1. `MqttBrokerAdapter.kt`: ketika menerima `state/automation`, APK memperbarui cache target timer dari properti `timerTarget` firmware. Target dihapus dari cache jika timer tidak aktif.
2. `MqttBrokerAdapter.kt`: pembacaan status otomatisasi legacy (V20–V23) memakai target dari state firmware, sehingga layar timer dapat pulih setelah aplikasi reconnect/restart.
3. `DeviceCommunicationManager.kt`: jika pengiriman timer MQTT gagal menunggu ACK, APK terlebih dahulu memeriksa retained state MQTT. Jika firmware sudah menunjukkan timer aktif dengan target yang diminta dan sisa waktu positif, APK tidak mengirim timer yang sama lagi melalui AP. Ini mengurangi risiko timer ter-reset ketika ACK hilang/terlambat.
4. Fallback AP untuk relay, cancel timer, dan jadwal dipertahankan. Tidak mengubah mapping Virtual Pin legacy, topic MQTT, maupun endpoint AP.

## Batasan dan verifikasi

Pemeriksaan source dan konsistensi perubahan dilakukan. Build Gradle/Android tidak dapat dijalankan karena Gradle wrapper tidak disertakan dan executable Gradle tidak tersedia di lingkungan audit. Pengujian broker dan perangkat fisik tetap diperlukan. Jalankan GitHub Actions sebelum distribusi APK.
