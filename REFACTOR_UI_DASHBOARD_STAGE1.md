# Refactoring UI Dashboard — Stage 1

## Perubahan
- Memindahkan komponen dashboard dari `MainActivity.kt` ke `app/src/main/java/com/noviahome/multiesp/ui/dashboard/DashboardComponents.kt`.
- Komponen yang dipindahkan: `DashboardSummaryHeader`, `StatChipCard`, `EmptyDeviceState`, `PremiumRelayDashboard`, `DeviceCard`, `MetaTag`, dan `RelayControlRow`.
- Fungsi helper hitung waktu (`formatCountdown`, `nextScheduleCountdown`) dan `AutomationRelayStatus` diberi visibilitas `internal` agar dapat digunakan lintas file dalam package yang sama.
- `DashboardSummaryHeader`, `EmptyDeviceState`, dan `PremiumRelayDashboard` diberi visibilitas `internal` karena dipanggil dari `MainActivity.kt`.
- Tidak mengubah isi UI, callback, parameter komponen, komunikasi MQTT/AP, database, atau logika relay.

## Batasan tahap ini
- Ini adalah ekstraksi komponen dashboard tahap pertama, bukan pemecahan seluruh `MainActivity.kt`.
- Automation, monitoring, energy, dialog, navigasi, dan Local WebView masih berada di `MainActivity.kt`.
- Belum dapat menjalankan `gradle assembleDebug` pada lingkungan pembuatan ini karena Gradle/Android SDK tidak tersedia. Build wajib diverifikasi melalui GitHub Actions sebelum APK dipasang.

## Validasi yang disarankan
1. Jalankan workflow Android Build di GitHub Actions.
2. Jika build berhasil, pasang APK hasil workflow.
3. Uji dashboard, relay CH1–CH4, MQTT, AP lokal, timer, schedule, multi-device, monitoring, dan widget.
