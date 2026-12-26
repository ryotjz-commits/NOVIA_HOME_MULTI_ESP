# NOVIA HOME 2.4.6 — Dynamic Brand Name

## Perubahan
- Nama brand default dashboard menjadi **N2 HOME**.
- Nama brand pada TopAppBar/header dan header sidebar menggunakan satu state yang sama.
- Menu **Identitas Dashboard** ditambahkan pada sidebar.
- Nama dapat diedit hingga 24 karakter; spasi berlebih dirapikan.
- Nama disimpan pada SharedPreferences (`novia_brand`) sehingga tetap ada setelah aplikasi ditutup dan dibuka kembali.
- Tidak mengubah komunikasi MQTT, firmware ESP32, database Room, timer, jadwal, relay, atau widget.

## Pengujian
Perubahan source sudah diperiksa secara statis. Build Gradle belum dijalankan di lingkungan penyusunan ini. Jalankan `gradle assembleDebug` pada workflow Android sebelum memasang APK.
