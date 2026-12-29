# NOVIA HOME — Implementation Progress P10

## Fokus
P10 memindahkan pengelolaan Component Registry ke halaman detail perangkat di dalam Broker Workspace, sehingga registry menjadi pusat pengelolaan komponen per perangkat.

## Implementasi
- `BrokerWorkspaceScreen` kini menerima callback simpan/hapus komponen dan status busy.
- Detail perangkat menampilkan `ComponentRegistryPanel` secara langsung.
- Tambah, edit, dan hapus komponen dari Broker Workspace memakai `ComponentRepository.saveManual` dan `deleteManual`.
- Form komponen kini mengelola status aktif/nonaktif.
- Form komponen kini menyimpan metadata `configJson` sebagai JSON object dan menolak JSON yang tidak valid.
- Capability tetap disimpan pada `configJson`; resolver mendapat `configuredFor()` agar capability komponen nonaktif tidak hilang ketika diedit.
- Tidak ada perubahan skema Room dan tidak diperlukan migrasi database.
- Pengelolaan registry lama pada tab MONITOR tetap dipertahankan sebagai jalur kompatibilitas.

## Batasan yang disengaja
- Editor JSON menyimpan metadata komponen. Ini **belum** berarti setiap properti binding MQTT yang dimasukkan ke sana otomatis menjadi subscription atau command aktif.
- Runtime penerimaan dan pengiriman MQTT saat ini masih memakai konfigurasi panel/dashboard serta kontrak binding yang ada. Integrasi binding langsung per komponen membutuhkan tahap tersendiri agar broker ownership, subscription lifecycle, dan command routing tetap konsisten.
- P10 belum menambahkan scheduler/timer execution engine.

## Verifikasi
- Source diff diperiksa untuk jalur UI → callback → repository.
- Arsip ZIP diperiksa dengan `unzip -t`.
- Build Android belum dapat diverifikasi di lingkungan ini karena Gradle/Android SDK tidak tersedia.
