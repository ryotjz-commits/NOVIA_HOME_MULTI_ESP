# Koreksi Build APK — 30 Desember 2026

## Dasar koreksi
Mengacu pada log `7_Build debug APK.txt`, build gagal pada task `:app:compileDebugKotlin`.

## Akar masalah yang terkonfirmasi
Di package `com.noviahome.multiesp.ui` terdapat dua file yang sama-sama mendeklarasikan fungsi top-level Compose dengan signature identik:

- `N2App.kt`: `fun N2App(vm: AppViewModel)`
- `N2App-v2.kt`: `fun N2App(vm: AppViewModel)`

Kotlin mengompilasi kedua file dalam package yang sama. Karena kedua deklarasi memiliki nama dan parameter identik, pemanggilan `N2App(vm)` dari `MainActivity.kt` menjadi ambigu dan compiler melaporkan `Conflicting overloads`.

## Koreksi yang diterapkan
- Mempertahankan implementasi `N2App-v2.kt` yang lebih baru (termasuk animasi dan perbaikan visual).
- Menghapus implementasi lama `N2App.kt` yang menduplikasi deklarasi fungsi.
- Menamai ulang file implementasi yang dipertahankan menjadi `N2App.kt` agar struktur source tetap bersih.
- Tidak mengubah import `MainActivity.kt`; `import com.noviahome.multiesp.ui.N2App` tetap valid.

## Catatan log
Peringatan `Unable to strip ... .so` bukan penyebab kegagalan. Task yang gagal adalah `:app:compileDebugKotlin` karena deklarasi fungsi duplikat.

## Validasi
- Source diperiksa: hanya ada satu deklarasi `fun N2App(vm: AppViewModel)`.
- ZIP hasil koreksi diuji integritasnya.
- Build Gradle penuh perlu dijalankan kembali di GitHub Actions untuk mengonfirmasi kompilasi APK. Koreksi source ini belum boleh disebut build sukses sebelum CI selesai.
