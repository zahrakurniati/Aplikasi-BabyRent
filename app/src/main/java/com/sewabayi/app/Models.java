package com.sewabayi.app;

/** Kumpulan kelas data sederhana (POJO) yang dipakai di seluruh aplikasi. */
public class Models {

    public static class User {
        public long id;
        public long pelangganId; // 0 untuk admin
        public String nama;
        public String email;
        public String role; // "admin" atau "pelanggan"
    }

    public static class Barang {
        public long id;
        public String nama;
        public String kategori;
        public int harga; // harga sewa per hari
        public int stok;  // jumlah unit yang dimiliki (total, tidak berubah saat disewa)
        public int tersedia; // unit yang masih bebas hari ini (stok dikurangi pesanan disetujui / sedang disewa)
        public boolean aktif = true; // false = diarsipkan (tidak tampil di katalog pelanggan)
        public String foto; // path file foto di penyimpanan aplikasi, null bila belum ada
    }

    public static class Pelanggan {
        public long id;
        public long userId;
        public String nama;
        public String email;
        public String alamat;
        public String noHp;
        public int jumlahSewa;
    }

    public static class Penyewaan {
        public long id;
        public long pelangganId;
        public String namaPelanggan;
        public String tglSewa;          // yyyy-MM-dd
        public String tglKembali;       // jatuh tempo, yyyy-MM-dd
        public String tglKembaliAktual; // diisi saat pengembalian dicatat, "" jika belum
        public String status;
        public String barangRingkas;    // contoh: "Stroller Lipat Ringan, Kursi Makan Bayi"
        public int total;
        public String alasan = "";      // alasan ditolak / dibatalkan
        public String bukti = "";       // path foto bukti transfer DP, "" bila belum ada
        public int denda;               // denda keterlambatan + kerusakan (setelah pengembalian)
        public int dendaTelat;          // bagian denda karena terlambat
        public int dendaRusak;          // bagian biaya karena kerusakan
        public String kondisi = "";     // kondisi barang saat dikembalikan
        public int totalHarian;         // tarif sewa per hari seluruh barang (dasar hitung denda)
        public String dendaStatus = ""; // "" = tanpa denda; Util.DENDA_BELUM / DENDA_VERIF / DENDA_LUNAS
        public String dendaBukti = "";  // path foto bukti transfer denda, "" bila belum ada

        /** Denda yang sudah benar-benar diterima toko (hanya bila statusnya Lunas). */
        public int dendaTerbayar() {
            return Util.DENDA_LUNAS.equals(dendaStatus) ? denda : 0;
        }

        /** True bila ada tagihan denda yang belum lunas. */
        public boolean dendaBelumLunas() {
            return denda > 0 && !Util.DENDA_LUNAS.equals(dendaStatus);
        }
    }

    /** Satu baris di keranjang (belum disimpan ke database). */
    public static class CartItem {
        public Barang barang;
        public String tglMulai; // yyyy-MM-dd
        public int hari;
        public int jumlah;

        public int subtotal() {
            return barang.harga * hari * jumlah;
        }

        public String tglKembali() {
            return Util.tambahHari(tglMulai, hari);
        }
    }
}
