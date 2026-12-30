# Koreksi Build APK — 30 Desember 2026

## Dasar koreksi
Mengacu pada log `7_Build debug APK.txt`, build gagal pada task `:app:compileDebugKotlin`.

## Akar masalah
Terdapat dua deklarasi fungsi Compose dengan signature identik:
- `ui/theme/N2Theme.kt`
- `ui/theme/Theme.kt`

Keduanya mendeklarasikan `N2Theme(dark: Boolean, accent: String = "Cyan", content: @Composable () -> Unit)`.
Akibatnya Kotlin melaporkan `Conflicting overloads` dan pemanggilan `N2Theme(...)` di `MainActivity.kt` menjadi ambigu. Error `@Composable invocations can only happen...` pada baris 59 dan 61 merupakan error lanjutan dari resolusi fungsi yang gagal.

## Koreksi
- Mempertahankan `N2Theme.kt` sebagai implementasi tema utama. File ini memiliki color scheme dark/light dan typography yang lebih lengkap.
- Menghapus `ui/theme/Theme.kt` yang menduplikasi deklarasi `N2Theme`.
- `MainActivity.kt` tetap mengimpor `com.noviahome.multiesp.ui.theme.N2Theme`; tidak perlu mengubah pemanggilan tema.

## Validasi
- Memastikan hanya ada satu deklarasi `fun N2Theme(...)` di source Kotlin.
- Memastikan import `MainActivity.kt` mengarah ke implementasi yang dipertahankan.
- Build APK belum dapat dinyatakan lulus hanya dari koreksi statis ini. Jalankan kembali `gradle --no-daemon --stacktrace assembleDebug` di GitHub Actions. Peringatan `Unable to strip...` pada log sebelumnya bukan penyebab kegagalan build.
