# Novia Home — Stage 3D: Component Registry & Discovery

## Perubahan
- Menambahkan panel Komponen Universal yang selalu terlihat pada dashboard perangkat terpilih.
- Menambahkan aksi Auto Discovery yang meminta `state/capabilities`, lalu menyimpan hasilnya melalui `ComponentRepository.applyDiscovery`.
- Menambahkan form Manual Add untuk ID, nama, tipe, satuan, dan status writable.
- Discovery tidak menimpa konfigurasi komponen yang sumber registrasinya MANUAL.
- Menghubungkan stream `state/components` dan `state/telemetry` dari sesi MQTT setelah discovery berhasil; data disimpan ke Room sehingga renderer Stage 3C dapat menampilkan nilai terbaru.
- Kartu relay lama dan jalur MQTT relay/timer/schedule tidak diubah.

## Batas kompatibilitas
- Auto Discovery memerlukan firmware yang benar-benar mempublikasikan payload capability pada `state/capabilities` setelah menerima permintaan discovery.
- Telemetry universal memerlukan firmware mengirim `state/components` dan/atau `state/telemetry` sesuai payload Stage 3B.
- Manual Add mendaftarkan metadata lokal di aplikasi; ini tidak otomatis membuat sensor/aktuator fisik atau menambahkan dukungan universal pada firmware.
- Perintah komponen writable tetap memakai MQTT `cmd/component`; belum ditambahkan fallback AP lokal universal. Jalur relay legacy AP fallback tetap tidak berubah.
- Stream telemetry mulai dikoleksi setelah Auto Discovery sukses. Jika perangkat hanya didaftarkan manual, lakukan Auto Discovery sekali untuk membuka sesi MQTT dan mengaktifkan penerimaan stream.

## Validasi
- Arsip ZIP diuji dengan `unzip -t`.
- Pemeriksaan sumber dilakukan; build Gradle belum dijalankan karena proyek tidak menyertakan Gradle Wrapper dan lingkungan ini tidak memiliki instalasi Gradle.
