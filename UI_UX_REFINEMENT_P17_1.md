# NOVIA HOME — UI/UX Refinement P17.1

## Arah visual
Mempertahankan identitas N2 HOME: electric blue sebagai aksen utama, navy untuk area brand/navigasi, dan permukaan netral agar informasi mudah dibaca. Tidak mengubah arsitektur P17 atau memulai P18.

## Perubahan
1. HOME / Broker Account Center:
   - Judul dan deskripsi dipadatkan agar fungsi halaman lebih cepat dipahami.
   - Kartu broker menampilkan ikon cloud, endpoint, dan label koneksi berbahasa Indonesia.
   - Status koneksi dibuat sebagai pill visual dengan ikon berbeda untuk terhubung dan tidak terhubung.
   - Jumlah workspace dan panel dipisahkan menjadi metrik ringkas.
   - CTA utama `Buka workspace` dibuat lebih jelas; Export tetap tersedia sebagai aksi sekunder.
2. Universal Component Renderer:
   - Setiap komponen mendapat ikon semantik sesuai jenisnya.
   - Status switch menggunakan label Aktif/Nonaktif dan menampilkan `Mengirim…` ketika command pending.
   - Komponen read-only diberi label agar batas kontrol jelas.
   - Nilai dimmer ditampilkan sebagai nilai utama yang lebih mudah dipindai.

## Batas perubahan
- Tidak ada perubahan database/schema.
- Tidak ada perubahan MQTT topic, payload, command routing, atau runtime.
- Tidak ada perubahan capability registry.
- Tidak ada P18 (merge/backup/migration engine) yang dikerjakan.

## Verifikasi
- Source checks: memastikan label status dan komponen helper terpasang.
- ZIP integrity: diperiksa setelah packaging.
- Build Android dan uji perangkat belum dilakukan karena Android SDK/Gradle build environment tidak tersedia pada sesi ini.
