# Mode Lokal WebView

- Menu **Lokal** menyediakan input alamat IPv4 ESP32/ESP8266, opsional dengan port.
- Tombol Hubungkan membuka `http://<IP>` di WebView internal.
- Alamat IP terakhir disimpan pada SharedPreferences.
- Saat WebView terbuka, tampilan APK dibuat penuh: toolbar dan gesture drawer dinonaktifkan agar swipe hanya menggulir halaman web.
- Satu tombol panah kembali di atas WebView (dan tombol Back Android) menutup mode lokal dan kembali ke halaman APK sebelumnya; navigasi riwayat WebView tidak mengambil alih tombol kembali.
- Implementasi ini tidak mengubah alur MQTT, timer, schedule, database, atau monitoring MQTT.

Perangkat Android harus berada pada jaringan yang dapat menjangkau IP ESP. Dashboard HTTP firmware harus aktif pada alamat/port tersebut.
