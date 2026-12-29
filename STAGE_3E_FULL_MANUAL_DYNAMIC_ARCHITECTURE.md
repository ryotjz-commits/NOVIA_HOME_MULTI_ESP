# Novia Home — Stage 3E: Full Manual Dynamic Component Manager

## Keputusan arsitektur
- Registrasi komponen dikendalikan oleh pengguna melalui aplikasi.
- Auto Discovery tidak lagi menjadi langkah wajib dan tombol discovery di dashboard dihilangkan.
- Registry lokal menjadi sumber konfigurasi utama untuk nama, tipe, satuan, writable, dan pemetaan channel.
- Database Room v5 yang sudah ada digunakan kembali; tidak ada perubahan schema atau penghapusan data.

## Implementasi
- Component Manager menampilkan daftar komponen per perangkat.
- Tambah, edit nama/tipe/satuan/writable/channel, dan hapus komponen.
- ID komponen bersifat tetap saat edit untuk menjaga referensi telemetry.
- `channelIndex` disimpan pada kolom yang sudah tersedia.
- Command MQTT `cmd/component` tidak lagi memerlukan capability discovery; payload membawa `componentId`, `componentType`, `channelIndex`, `value`, dan requestId melalui mekanisme ACK yang sudah ada.
- Switch memperbarui tampilan secara lokal saat ditekan.
- Dashboard relay legacy, timer, schedule, MQTT reconnect, dan AP fallback relay tidak diubah.

## Kontrak firmware yang diperlukan
Firmware harus menerima `cmd/component` dengan `action=set`, memvalidasi `componentId`, `componentType`, `channelIndex`, dan `value`, menjalankan output/sumber data sesuai mapping, lalu membalas ACK dengan `requestId` dan `ok`. Untuk switch/dimmer yang dipetakan ke relay, firmware perlu memetakan `channelIndex` ke output yang benar. Stage ini mengirim metadata mapping dari aplikasi, tetapi tidak mengubah firmware.

## Batas validasi
- ZIP diperiksa integritasnya dengan `unzip -t`.
- Build Gradle belum dijalankan karena tidak ada Gradle Wrapper maupun instalasi Gradle di lingkungan kerja.
- Pengujian end-to-end command universal memerlukan firmware yang mendukung kontrak `cmd/component` di atas.
