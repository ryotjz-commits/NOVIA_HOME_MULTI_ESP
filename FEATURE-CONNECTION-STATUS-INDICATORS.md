# Indikator koneksi APK / MQTT / ESP

Menambahkan baris indikator visual pada area aplikasi (disembunyikan ketika WebView Lokal fullscreen):

- **APK**: status jaringan aktif Android melalui `ConnectivityManager`. Ini menunjukkan HP memiliki koneksi jaringan, bukan status proses aplikasi.
- **MQTT**: `Online` jika minimal satu akun broker berstatus `CONNECTED` dari `MqttManager`/Room; selain itu `Offline`.
- **ESP**: dihitung dari Topic Group yang memiliki komponen Subscribe Topic dengan pola `/state/`. Setiap pesan pada topic `/state/` memperbarui waktu laporan terakhir perangkat. Perangkat dianggap `Online` jika ada laporan dalam 150 detik terakhir; jika tidak, `Offline`. Untuk beberapa perangkat, indikator menampilkan jumlah online/total.

Firmware N2 yang menerbitkan state secara periodik (sekitar 60 detik) akan terdeteksi tanpa menambah topic atau mengubah firmware. Pastikan setiap perangkat memiliki setidaknya satu komponen yang subscribe ke state topic-nya. Nilai dashboard yang tersimpan/cache tidak dipakai sebagai bukti perangkat online.

Perubahan hanya menambahkan indikator UI dan pencatatan waktu pesan state; tidak mengubah format MQTT, command, timer, schedule, atau database schema.
