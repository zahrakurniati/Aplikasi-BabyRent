# SewaBayi – Aplikasi Manajemen Penyewaan Perlengkapan Bayi (Android)

Proyek Android Studio (Java + XML + SQLite + Material Design 3) untuk
"Perancangan Aplikasi Manajemen Penyewaan Perlengkapan Bayi Berbasis Android".

## Cara membuka
1. Buka **Android Studio** (Koala / versi terbaru) → **File ▸ Open** → pilih folder `SewaBayi`.
2. Tunggu *Gradle sync* selesai (butuh internet; Android Studio akan mengunduh Gradle 8.7 dan dependensi otomatis).
   Jika diminta, pasang Android SDK 34 dan gunakan JDK 17 (bawaan Android Studio).
3. Jalankan (`Run ▸ app`) di emulator atau HP Android (minSdk 24 / Android 7.0).

> Gradle wrapper (`gradlew`, `gradlew.bat`, `gradle-wrapper.jar`) sudah disertakan. Dari terminal:
> `./gradlew assembleDebug` (Windows: `gradlew.bat assembleDebug`) → APK di `app/build/outputs/apk/debug/`.
>
> Jika Android Studio menawarkan **Upgrade Android Gradle Plugin**, boleh disetujui.

## Akun uji
| Peran | Email | Password |
|---|---|---|
| Admin | admin@sewabayi.com | admin123 |
| Pelanggan | daftar sendiri lewat tombol **Daftar** | – |

Database SQLite dibuat otomatis saat pertama dijalankan, berisi contoh barang (stroller, box bayi,
kursi makan bayi, playpen, dst.).

## Fitur
**Pelanggan** – Beranda, Katalog (cari + filter kategori), Detail barang (pilih tanggal, lama sewa, jumlah,
**ketersediaan dicek per tanggal**, biaya otomatis), Pesanan/keranjang (**tersimpan walau aplikasi ditutup**),
Riwayat (status, **unggah bukti transfer DP**, **batalkan pesanan**, alasan ditolak/dibatalkan, **lencana notifikasi**
saat status berubah), Profil (ubah data, **ganti kata sandi**, keluar).

**Admin** – Dashboard (kartu ringkasan + daftar **Perlu tindakan**), Data barang (tambah/ubah, foto, **arsipkan** barang
yang punya riwayat), Data pelanggan (+ **reset kata sandi** pelanggan yang lupa), Data penyewaan (lihat **bukti transfer**
saat menyetujui, tolak/batalkan dengan **alasan wajib**, serahkan), Pengembalian (tanggal, kondisi, **denda keterlambatan
otomatis + biaya kerusakan**), Laporan (hari/minggu/bulan/semua, pendapatan sewa + denda, **ekspor CSV**).
Lencana angka di menu Sewa (pesanan menunggu) dan Kembali (jatuh tempo).

**Aturan baru**
- Stok per tanggal: kolom `stok` = jumlah unit yang dimiliki. Unit dianggap terpakai pada rentang tanggal pesanan berstatus
  *Disetujui* / *Sedang disewa* (yang terlambat dikembalikan tetap terpakai sampai hari ini). Dicek saat memilih tanggal,
  saat mengajukan pesanan, dan sekali lagi saat admin menyetujui.
- Denda keterlambatan: 20% tarif harian × hari terlambat (`Aturan.DENDA_TELAT_PERSEN`) + biaya kerusakan, dicatat sebagai
  **tagihan denda** saat pengembalian (lihat *Bayar denda* di bawah).
- Pesanan tanpa bukti transfer DP dibatalkan otomatis setelah 24 jam (`Aturan.BATAS_BAYAR_MS`).
- Kata sandi: PBKDF2 + salt. Hash lama (SHA-256) diganti otomatis saat login. Admin diminta mengganti sandi bawaan.

**Alur status**: Menunggu konfirmasi → Disetujui (DP 50% transfer terverifikasi) → Sedang disewa (sisa 50% tunai saat serah
terima → Lunas) → Selesai. Cabang: Ditolak (admin), Dibatalkan (pelanggan saat menunggu / admin sebelum serah terima / otomatis).

## Bayar denda (baru di v1.2)
Setelah pengembalian dicatat dan ada denda (telat / rusak), kartu transaksi di **Riwayat** (pelanggan) dan **Data penyewaan**
(admin) menampilkan kotak **Tagihan denda** berisi rincian, status, dan tombol aksi.
1. Status awal **Belum dibayar**. Pelanggan menekan **Bayar denda** → melihat nominal + rekening (`Util.BANK/NO_REK`) →
   **Unggah bukti transfer** → status **Menunggu verifikasi**.
2. Admin: tombol **Periksa pembayaran denda** (juga muncul di *Perlu tindakan* dan lencana menu Sewa) → melihat foto bukti →
   **Denda diterima** (status **Lunas**) atau **Bukti tidak sesuai** (kembali ke Belum dibayar, pelanggan unggah ulang).
3. Bila pelanggan membayar tunai di toko, admin memakai **Catat bayar tunai**.
4. Laporan hanya menghitung denda yang **Lunas** sebagai pendapatan; denda belum lunas ditampilkan terpisah. CSV punya kolom *Status denda*.
5. Database naik ke versi 6 otomatis; denda lama (ditagih tunai) dianggap Lunas.

## Struktur database (SQLite)
`users`, `barang`, `pelanggan`, `penyewaan`, `detail_sewa`, `pengembalian`, `pembayaran`
(lihat `DbHelper.java`).

## Struktur kode (`app/src/main/java/com/sewabayi/app`)
- `LoginActivity`, `RegisterActivity` – autentikasi (password di-hash SHA-256)
- `MainActivity` + `*Fragment` – sisi pelanggan; `AdminActivity` + `Admin*Fragment` – sisi admin
- `DbHelper` – semua query SQLite & transaksi; `Models`, `Util`, `Session`, `Keranjang` – pendukung

## Catatan pengembangan lanjutan
- Aplikasi masih **offline**: data tersimpan di HP tempat aplikasi dipasang. Agar admin dan pelanggan memakai HP berbeda
  (dan notifikasi push sungguhan), perlu backend (mis. MySQL + PHP/Node API) lalu ganti `DbHelper` dengan Retrofit;
  layar tidak perlu diubah.
- Pemberitahuan status saat ini muncul ketika aplikasi dibuka (lencana + pesan singkat), bukan push.
- Belum ada: perpanjangan sewa, deposit/jaminan, grafik laporan, dan pemrosesan database di thread terpisah.
- Database naik ke versi 6 secara otomatis dari versi lama (data lama dipertahankan).

## Tes
`./gradlew testDebugUnitTest` menjalankan `AturanTest` (stok per tanggal, denda, validasi HP, hash sandi).

## Skenario uji cepat
1. Daftar akun pelanggan → Katalog → *Stroller Lipat Ringan* → 3 hari × 2 unit → **Tambah ke pesanan** → **Ajukan pesanan**
   (total Rp 150.000, status *Menunggu konfirmasi*).
2. Riwayat → **Bayar DP** → **Unggah bukti transfer**. Profil → Keluar → login admin (ganti sandi bawaan bila diminta) →
   Dashboard → **Setujui** (bukti transfer tampil) → **DP diterima & setujui** → **Serahkan barang** → **Terima sisa tunai & serahkan**
   (pembayaran Lunas). Coba pesan stroller yang sama untuk tanggal yang sama dari akun lain: jumlah tersedia berkurang.
3. Menu Kembali → **Catat pengembalian**; pilih tanggal setelah jatuh tempo untuk melihat denda otomatis → status *Selesai*.
4. Menu Laporan → periode *Semua* → transaksi muncul (sewa + denda) → **Ekspor CSV**.


## Ganti rekening
Ubah `BANK`, `NO_REK`, `ATAS_NAMA` di `Util.java` (tampil di halaman Pesanan, dialog setelah ajukan pesanan, dan tombol Transfer DP di Riwayat).
