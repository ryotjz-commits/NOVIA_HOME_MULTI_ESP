# NOVIA HOME — Implementation Progress P9

## Fokus
Mengubah workspace broker dari dialog menjadi halaman navigasi penuh, menambahkan detail perangkat berbasis Component Registry, dan membatasi capability views ke perangkat broker yang sedang dipilih.

## Perubahan

1. **Broker workspace sebagai halaman penuh**
   - `BrokerWorkspaceDialog` tidak lagi dipakai dari `MainActivity`.
   - `BrokerWorkspaceScreen` ditambahkan sebagai halaman penuh di dalam scaffold aplikasi.
   - Saat halaman workspace terbuka, top bar dan bottom navigation utama disembunyikan agar halaman memiliki ruang kerja sendiri.
   - Tombol kembali dan tombol Back Android kembali ke daftar broker/Home.

2. **Detail perangkat di dalam broker workspace**
   - Daftar perangkat menampilkan perangkat yang dimiliki broker aktif saja.
   - Memilih perangkat membuka detail identitas perangkat dan Component Registry.
   - Detail menampilkan komponen, key, tipe, status aktif/nonaktif, dan capability yang berhasil di-resolve.
   - Tombol kembali dari detail mengembalikan pengguna ke daftar perangkat broker.

3. **Broker-scoped capability navigation**
   - Ketika `selectedBrokerAccountId` tersedia, pemilih perangkat untuk MONITOR/JADWAL/TIMER/ENERGI menggunakan perangkat milik broker tersebut.
   - Pemilihan broker lain tidak mencampur daftar perangkat dari akun sebelumnya.
   - HOME tetap menjadi pusat akun broker, bukan dashboard relay/perangkat.

4. **Isolasi kepemilikan**
   - Daftar perangkat workspace menggunakan `brokerAccountId`.
   - Daftar komponen yang diberikan ke workspace tetap berasal dari query `observeForBroker(accountId)` yang ditambahkan pada P8.
   - Perangkat legacy yang belum ditetapkan tetap berada di daftar unassigned sampai pengguna menghubungkannya secara eksplisit.

## Batasan yang masih ada

- Detail Component Registry pada halaman workspace saat ini berorientasi inspeksi; pengelolaan tambah/edit/hapus masih memakai panel Registry pada tab MONITOR.
- Jadwal dan timer tetap berupa definisi/capability view. P9 belum mengklaim adanya scheduler/timer execution engine yang tahan restart.
- Pemilihan perangkat detail di workspace belum mengubah target tab utama secara otomatis; capability tabs tetap memakai perangkat terpilih dalam scope broker.
- P9 tidak mengubah schema Room.

## Validasi

- Pemeriksaan source dilakukan pada file yang diubah dan referensi pemanggilan workspace.
- ZIP diuji dengan `unzip -t`.
- Build Android/Gradle dan uji runtime perangkat belum dijalankan karena environment ini tidak menyediakan Gradle wrapper/Android SDK yang dapat dipakai untuk verifikasi build.
