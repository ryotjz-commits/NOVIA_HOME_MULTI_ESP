# N2 IOT MQTT

Project Android native Kotlin + Jetpack Compose, package `com.noviahome.multiesp`.

## Membuka dan build
1. Buka folder `N2IotMqtt` menggunakan Android Studio versi yang mendukung AGP 8.7.3.
2. Gunakan JDK 17 dan Android SDK Platform 35.
3. Tunggu Gradle Sync, lalu jalankan konfigurasi `app` pada perangkat/emulator Android 8.0+.

## Arsitektur
- `data/local`: Room entities, DAO, database.
- `data/repository`: seeder contoh, aliran data, parsing JSON state.
- `mqtt`: satu HiveMQ MQTT 3.1.1 async client per akun, publish/subscribe, reconnect bertahap.
- `service`: notifikasi foreground service.
- `ui`: dashboard Compose, akun, log, pengaturan, editor komponen dasar.

## Catatan implementasi
- Seeder hanya berjalan saat database akun kosong. Empat switch contoh dibuat dengan payload dan JSONPath per channel.
- Data konfigurasi utama tersimpan di Room. Kredensial broker saat ini disimpan sebagai kolom Room biasa; sebelum distribusi produksi, pindahkan password ke penyimpanan terenkripsi Android Keystore.
- Form komponen awal sudah dinamis berdasarkan tipe untuk payload/JSONPath dan memilih Topic Group yang tersedia. Pengelolaan CRUD lengkap Topic Group, drag-and-drop/resize tile, export/import JSON, preferensi tema persisten, WebSocket transport, QoS subscribe per komponen, serta form akun lengkap merupakan pekerjaan lanjutan yang belum diimplementasikan pada starter ini.
- Foreground service telah disediakan; integrasikan lifecycle start/stop service dan permintaan izin notifikasi pada alur Connect sebelum penggunaan background jangka panjang.
- HiveMQ Java client berjalan dengan TCP dan TLS. `useWebSocket` disimpan di model untuk kompatibilitas konfigurasi, tetapi transport WebSocket belum diaktifkan di starter ini.
- MQTT host/topic/payload berasal dari Room/form, bukan dari konstanta runtime. Data contoh hanya berasal dari seeder.

## Dependencies utama
Jetpack Compose Material 3, Navigation Compose, Room, Coroutines/Flow, DataStore, Gson, HiveMQ MQTT Client.

## Upgrade lanjutan

- Form komponen dinamis: tipe komponen, icon, warna, publish/subscribe topic, payload, JSONPath, value ON/OFF, QoS, retained, range/unit, ukuran tile, dan preview langsung.
- Dashboard: drag tile ke atas/bawah untuk mengubah urutan; menu tile menyediakan ukuran 1x1, 2x1, 1x2, dan 2x2. Tile 2x1/2x2 memakai span penuh pada grid dua kolom.
- Backup/restore: Settings menyediakan ekspor dan impor JSON untuk akun, topic group, komponen, dan panel. Restore memvalidasi relasi dan mengganti konfigurasi lokal.
- MQTT WebSocket: opsi WebSocket pada pembuatan akun; HiveMQ memakai path `/mqtt`. Port awal 80 untuk WebSocket dan 1883 untuk TCP MQTT.

Catatan: build belum dapat diverifikasi pada lingkungan ini karena Gradle/Android SDK tidak tersedia dan project awal tidak menyertakan Gradle Wrapper. Jalankan Gradle Sync dan `assembleDebug` pada Android Studio dengan JDK 17. API WebSocket HiveMQ dan kompatibilitas plugin perlu diverifikasi saat build pertama.
