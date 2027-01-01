# Mode Lokal WebView

- Menambahkan menu **Lokal** pada navigasi aplikasi.
- Pengguna memasukkan alamat IPv4 ESP32/ESP8266, opsional dengan port.
- Tombol Hubungkan membuka `http://<IP>` di WebView internal.
- Alamat IP terakhir disimpan secara lokal pada SharedPreferences.
- Tombol muat ulang tersedia dan tombol kembali Android mengikuti riwayat WebView.
- Implementasi ini tidak mengubah alur MQTT, timer, schedule, database, atau monitoring MQTT.

Catatan: perangkat Android harus berada pada jaringan yang dapat menjangkau alamat IP ESP. Dashboard HTTP firmware harus aktif pada alamat/port tersebut.
