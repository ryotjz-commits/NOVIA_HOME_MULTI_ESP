# Koreksi build: pengaturan ukuran teks kartu

- Error CI: `N2App.kt:286:78 Unresolved reference 'copy'`.
- Penyebab: `LocalDensity.current` bertipe `Density` (interface), bukan data class yang menyediakan fungsi `copy()`.
- Perbaikan: membuat instance `Density` baru dengan nilai `density` dan `fontScale` yang disesuaikan.
- Tidak mengubah skema database.
