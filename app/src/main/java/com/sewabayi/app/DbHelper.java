package com.sewabayi.app;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.DatabaseUtils;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.util.ArrayList;
import java.util.List;

/**
 * Seluruh akses database SQLite. Tabel mengikuti rancangan di proposal:
 * users, barang, pelanggan, penyewaan, detail_sewa, pengembalian, pembayaran.
 *
 * Aturan stok (sejak versi 5): kolom barang.stok = jumlah unit yang dimiliki dan TIDAK berubah
 * saat disewa. Ketersediaan dihitung per tanggal dari pesanan berstatus Disetujui / Sedang disewa.
 */
public class DbHelper extends SQLiteOpenHelper {

    private static final String DB_NAME = "sewabayi.db";
    private static final int DB_VERSION = 7;

    public static final String ADMIN_EMAIL = "admin@sewabayi.com";
    public static final String ADMIN_PASSWORD = "admin123";

    private static DbHelper instance;

    public static synchronized DbHelper get(Context c) {
        if (instance == null) instance = new DbHelper(c.getApplicationContext());
        return instance;
    }

    private DbHelper(Context c) {
        super(c, DB_NAME, null, DB_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE users (id INTEGER PRIMARY KEY AUTOINCREMENT, nama TEXT NOT NULL, "
                + "email TEXT NOT NULL UNIQUE, password TEXT NOT NULL, role TEXT NOT NULL)");
        db.execSQL("CREATE TABLE barang (id INTEGER PRIMARY KEY AUTOINCREMENT, nama TEXT NOT NULL, "
                + "kategori TEXT NOT NULL, harga INTEGER NOT NULL, stok INTEGER NOT NULL, foto TEXT, "
                + "aktif INTEGER NOT NULL DEFAULT 1)");
        db.execSQL("CREATE TABLE pelanggan (id INTEGER PRIMARY KEY AUTOINCREMENT, user_id INTEGER NOT NULL, "
                + "nama TEXT NOT NULL, alamat TEXT, no_hp TEXT)");
        db.execSQL("CREATE TABLE penyewaan (id INTEGER PRIMARY KEY AUTOINCREMENT, pelanggan_id INTEGER NOT NULL, "
                + "tgl_sewa TEXT NOT NULL, tgl_kembali TEXT NOT NULL, total INTEGER NOT NULL, status TEXT NOT NULL, "
                + "alasan TEXT, dibuat INTEGER)");
        db.execSQL("CREATE TABLE detail_sewa (id INTEGER PRIMARY KEY AUTOINCREMENT, sewa_id INTEGER NOT NULL, "
                + "barang_id INTEGER NOT NULL, jumlah INTEGER NOT NULL, hari INTEGER NOT NULL, harga INTEGER NOT NULL, "
                + "tgl_mulai TEXT, tgl_kembali TEXT)");
        db.execSQL("CREATE TABLE pengembalian (id INTEGER PRIMARY KEY AUTOINCREMENT, sewa_id INTEGER NOT NULL, "
                + "tgl_kembali TEXT NOT NULL, kondisi TEXT NOT NULL, denda_telat INTEGER DEFAULT 0, denda_rusak INTEGER DEFAULT 0, "
                + "denda_status TEXT, denda_bukti TEXT, denda_metode TEXT, denda_tgl_bayar TEXT)");
        db.execSQL("CREATE TABLE pembayaran (id INTEGER PRIMARY KEY AUTOINCREMENT, sewa_id INTEGER NOT NULL, "
                + "jumlah INTEGER NOT NULL, status TEXT NOT NULL, metode TEXT, tgl_bayar TEXT, dp INTEGER DEFAULT 0, "
                + "tgl_dp TEXT, bukti TEXT)");
        db.execSQL("CREATE TABLE chat_pesan (id INTEGER PRIMARY KEY AUTOINCREMENT, pelanggan_id INTEGER NOT NULL, "
                + "pengirim TEXT NOT NULL, pesan TEXT NOT NULL, waktu INTEGER NOT NULL)");

        // Akun admin awal
        ContentValues admin = new ContentValues();
        admin.put("nama", "Admin Sewa Bayi");
        admin.put("email", ADMIN_EMAIL);
        admin.put("password", Aturan.hashSandi(ADMIN_PASSWORD));
        admin.put("role", "admin");
        db.insert("users", null, admin);

        // Contoh barang awal (bisa diubah/dihapus dari menu admin)
        seedBarang(db, "Stroller Lipat Ringan", "Perlengkapan Bepergian", 25000, 3);
        seedBarang(db, "Box Bayi Portabel", "Perlengkapan Tidur", 30000, 2);
        seedBarang(db, "Kursi Makan Bayi", "Perlengkapan Makan", 15000, 4);
        seedBarang(db, "Playpen Lipat", "Perlengkapan Mainan", 20000, 2);
        seedBarang(db, "Baby Walker", "Perlengkapan Bepergian", 15000, 2);
    }

    private void seedBarang(SQLiteDatabase db, String nama, String kategori, int harga, int stok) {
        ContentValues v = new ContentValues();
        v.put("nama", nama);
        v.put("kategori", kategori);
        v.put("harga", harga);
        v.put("stok", stok);
        db.insert("barang", null, v);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        if (oldVersion < 2) {
            // Versi 2: pembayaran tunai dicatat saat barang diserahkan.
            db.execSQL("ALTER TABLE pembayaran ADD COLUMN metode TEXT");
            db.execSQL("ALTER TABLE pembayaran ADD COLUMN tgl_bayar TEXT");
        }
        if (oldVersion < 3) {
            // Versi 3: DP 50% lewat transfer saat pesanan disetujui, sisanya tunai saat serah terima.
            db.execSQL("ALTER TABLE pembayaran ADD COLUMN dp INTEGER DEFAULT 0");
            db.execSQL("ALTER TABLE pembayaran ADD COLUMN tgl_dp TEXT");
        }
        if (oldVersion < 4) {
            // Versi 4: foto barang.
            db.execSQL("ALTER TABLE barang ADD COLUMN foto TEXT");
        }
        if (oldVersion < 5) {
            // Versi 5: stok per tanggal, bukti transfer, denda, pembatalan, arsip barang.
            db.execSQL("ALTER TABLE barang ADD COLUMN aktif INTEGER NOT NULL DEFAULT 1");
            db.execSQL("ALTER TABLE penyewaan ADD COLUMN alasan TEXT");
            db.execSQL("ALTER TABLE penyewaan ADD COLUMN dibuat INTEGER");
            db.execSQL("ALTER TABLE detail_sewa ADD COLUMN tgl_mulai TEXT");
            db.execSQL("ALTER TABLE detail_sewa ADD COLUMN tgl_kembali TEXT");
            db.execSQL("UPDATE detail_sewa SET "
                    + "tgl_mulai=(SELECT tgl_sewa FROM penyewaan WHERE penyewaan.id=detail_sewa.sewa_id), "
                    + "tgl_kembali=(SELECT tgl_kembali FROM penyewaan WHERE penyewaan.id=detail_sewa.sewa_id)");
            db.execSQL("ALTER TABLE pengembalian ADD COLUMN denda_telat INTEGER DEFAULT 0");
            db.execSQL("ALTER TABLE pengembalian ADD COLUMN denda_rusak INTEGER DEFAULT 0");
            db.execSQL("ALTER TABLE pembayaran ADD COLUMN bukti TEXT");
            // Dulu stok dikurangi saat barang diserahkan; sekarang stok = total unit. Kembalikan unit yang sedang disewa.
            db.execSQL("UPDATE barang SET stok = stok + IFNULL((SELECT SUM(d.jumlah) FROM detail_sewa d "
                    + "JOIN penyewaan p ON p.id = d.sewa_id WHERE d.barang_id = barang.id AND p.status = 'Sedang disewa'), 0)");
        }
        if (oldVersion < 6) {
            // Versi 6: denda dibayar lewat transfer + bukti, diverifikasi admin.
            db.execSQL("ALTER TABLE pengembalian ADD COLUMN denda_status TEXT");
            db.execSQL("ALTER TABLE pengembalian ADD COLUMN denda_bukti TEXT");
            db.execSQL("ALTER TABLE pengembalian ADD COLUMN denda_metode TEXT");
            db.execSQL("ALTER TABLE pengembalian ADD COLUMN denda_tgl_bayar TEXT");
            // Denda lama ditagih tunai saat pengembalian: anggap sudah lunas.
            db.execSQL("UPDATE pengembalian SET denda_status = CASE WHEN IFNULL(denda_telat,0) + IFNULL(denda_rusak,0) > 0 "
                    + "THEN 'Lunas' ELSE '' END, denda_metode = CASE WHEN IFNULL(denda_telat,0) + IFNULL(denda_rusak,0) > 0 "
                    + "THEN 'Tunai' ELSE NULL END");
        }
        if (oldVersion < 7) {
            db.execSQL("CREATE TABLE chat_pesan (id INTEGER PRIMARY KEY AUTOINCREMENT, pelanggan_id INTEGER NOT NULL, pengirim TEXT NOT NULL, pesan TEXT NOT NULL, waktu INTEGER NOT NULL)");
        }
    }

    // =====================================================================
    // Akun
    // =====================================================================

    /** @return id user baru, atau -1 jika email sudah terdaftar. */
    public long daftar(String nama, String email, String noHp, String alamat, String password) {
        SQLiteDatabase db = getWritableDatabase();
        if (DatabaseUtils.longForQuery(db, "SELECT COUNT(*) FROM users WHERE email=?", new String[]{email}) > 0) {
            return -1;
        }
        db.beginTransaction();
        try {
            ContentValues u = new ContentValues();
            u.put("nama", nama);
            u.put("email", email);
            u.put("password", Aturan.hashSandi(password));
            u.put("role", "pelanggan");
            long uid = db.insert("users", null, u);

            ContentValues p = new ContentValues();
            p.put("user_id", uid);
            p.put("nama", nama);
            p.put("alamat", alamat);
            p.put("no_hp", noHp);
            db.insert("pelanggan", null, p);

            db.setTransactionSuccessful();
            return uid;
        } finally {
            db.endTransaction();
        }
    }

    /** @return data user bila email dan kata sandi cocok, selain itu null. */
    public Models.User masuk(String email, String password) {
        Models.User u = null;
        String tersimpan = null;
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT u.id, u.nama, u.email, u.role, IFNULL(p.id, 0), u.password "
                        + "FROM users u LEFT JOIN pelanggan p ON p.user_id = u.id WHERE u.email=?",
                new String[]{email});
        try {
            if (c.moveToFirst()) {
                tersimpan = c.getString(5);
                if (Aturan.cocokSandi(password, tersimpan)) {
                    u = new Models.User();
                    u.id = c.getLong(0);
                    u.nama = c.getString(1);
                    u.email = c.getString(2);
                    u.role = c.getString(3);
                    u.pelangganId = c.getLong(4);
                }
            }
        } finally {
            c.close();
        }
        // Hash lama (SHA-256 tanpa salt) diganti otomatis dengan PBKDF2 + salt.
        if (u != null && Aturan.perluUpgrade(tersimpan)) {
            ubahSandi(u.id, password);
        }
        return u;
    }

    private void ubahSandi(long userId, String sandiBaru) {
        ContentValues v = new ContentValues();
        v.put("password", Aturan.hashSandi(sandiBaru));
        getWritableDatabase().update("users", v, "id=?", new String[]{String.valueOf(userId)});
    }

    /** Pengguna mengganti sandinya sendiri. @return false bila sandi lama salah. */
    public boolean gantiSandi(long userId, String sandiLama, String sandiBaru) {
        Cursor c = getReadableDatabase().rawQuery("SELECT password FROM users WHERE id=?",
                new String[]{String.valueOf(userId)});
        String tersimpan = null;
        try {
            if (c.moveToFirst()) tersimpan = c.getString(0);
        } finally {
            c.close();
        }
        if (tersimpan == null || !Aturan.cocokSandi(sandiLama, tersimpan)) return false;
        ubahSandi(userId, sandiBaru);
        return true;
    }

    /** Admin mengatur ulang sandi pelanggan yang lupa (mis. menjadi sandi sementara). */
    public void resetSandi(long userId, String sandiBaru) {
        ubahSandi(userId, sandiBaru);
    }

    /** True bila akun ini masih memakai sandi bawaan (admin123). */
    public boolean masihSandiBawaan(long userId) {
        Cursor c = getReadableDatabase().rawQuery("SELECT password FROM users WHERE id=? AND role='admin'",
                new String[]{String.valueOf(userId)});
        try {
            return c.moveToFirst() && Aturan.cocokSandi(ADMIN_PASSWORD, c.getString(0));
        } finally {
            c.close();
        }
    }

    public Models.Pelanggan pelangganByUser(long userId) {
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT p.id, p.user_id, p.nama, IFNULL(p.alamat,''), IFNULL(p.no_hp,''), u.email "
                        + "FROM pelanggan p JOIN users u ON u.id = p.user_id WHERE p.user_id=?",
                new String[]{String.valueOf(userId)});
        try {
            if (!c.moveToFirst()) return null;
            Models.Pelanggan p = new Models.Pelanggan();
            p.id = c.getLong(0);
            p.userId = c.getLong(1);
            p.nama = c.getString(2);
            p.alamat = c.getString(3);
            p.noHp = c.getString(4);
            p.email = c.getString(5);
            return p;
        } finally {
            c.close();
        }
    }

    public void ubahPelanggan(long pelangganId, String nama, String noHp, String alamat) {
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            ContentValues v = new ContentValues();
            v.put("nama", nama);
            v.put("no_hp", noHp);
            v.put("alamat", alamat);
            db.update("pelanggan", v, "id=?", new String[]{String.valueOf(pelangganId)});
            db.execSQL("UPDATE users SET nama=? WHERE id=(SELECT user_id FROM pelanggan WHERE id=?)",
                    new Object[]{nama, pelangganId});
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    public List<Models.Pelanggan> daftarPelanggan() {
        List<Models.Pelanggan> hasil = new ArrayList<>();
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT p.id, p.user_id, p.nama, u.email, IFNULL(p.alamat,''), IFNULL(p.no_hp,''), "
                        + "(SELECT COUNT(*) FROM penyewaan s WHERE s.pelanggan_id = p.id) "
                        + "FROM pelanggan p JOIN users u ON u.id = p.user_id ORDER BY p.nama", null);
        try {
            while (c.moveToNext()) {
                Models.Pelanggan p = new Models.Pelanggan();
                p.id = c.getLong(0);
                p.userId = c.getLong(1);
                p.nama = c.getString(2);
                p.email = c.getString(3);
                p.alamat = c.getString(4);
                p.noHp = c.getString(5);
                p.jumlahSewa = c.getInt(6);
                hasil.add(p);
            }
        } finally {
            c.close();
        }
        return hasil;
    }

    // =====================================================================
    // Barang
    // =====================================================================

    private static final String KOLOM_BARANG = "id, nama, kategori, harga, stok, foto, aktif";

    /** Barang aktif saja (untuk pelanggan). */
    public List<Models.Barang> daftarBarang(String kataKunci, String kategori) {
        return daftarBarang(kataKunci, kategori, false);
    }

    public List<Models.Barang> daftarBarang(String kataKunci, String kategori, boolean termasukArsip) {
        List<Models.Barang> hasil = new ArrayList<>();
        StringBuilder sql = new StringBuilder("SELECT " + KOLOM_BARANG + " FROM barang WHERE 1=1");
        List<String> args = new ArrayList<>();
        if (!termasukArsip) sql.append(" AND aktif=1");
        if (kataKunci != null && !kataKunci.trim().isEmpty()) {
            sql.append(" AND nama LIKE ?");
            args.add("%" + kataKunci.trim() + "%");
        }
        if (kategori != null) {
            sql.append(" AND kategori=?");
            args.add(kategori);
        }
        sql.append(" ORDER BY aktif DESC, nama");
        Cursor c = getReadableDatabase().rawQuery(sql.toString(), args.toArray(new String[0]));
        try {
            while (c.moveToNext()) hasil.add(bacaBarang(c));
        } finally {
            c.close();
        }
        String hariIni = Util.hariIni();
        String besok = Aturan.tambahHari(hariIni, 1);
        for (Models.Barang b : hasil) b.tersedia = tersedia(b.id, b.stok, hariIni, besok, 0);
        return hasil;
    }

    public Models.Barang barangById(long id) {
        Models.Barang b;
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT " + KOLOM_BARANG + " FROM barang WHERE id=?", new String[]{String.valueOf(id)});
        try {
            b = c.moveToFirst() ? bacaBarang(c) : null;
        } finally {
            c.close();
        }
        if (b != null) {
            String hariIni = Util.hariIni();
            b.tersedia = tersedia(b.id, b.stok, hariIni, Aturan.tambahHari(hariIni, 1), 0);
        }
        return b;
    }

    private Models.Barang bacaBarang(Cursor c) {
        Models.Barang b = new Models.Barang();
        b.id = c.getLong(0);
        b.nama = c.getString(1);
        b.kategori = c.getString(2);
        b.harga = c.getInt(3);
        b.stok = c.getInt(4);
        b.foto = c.isNull(5) ? null : c.getString(5);
        b.aktif = c.getInt(6) != 0;
        return b;
    }

    /** Menyimpan barang baru (id = 0) atau memperbarui barang yang sudah ada. */
    public void simpanBarang(Models.Barang b) {
        ContentValues v = new ContentValues();
        v.put("nama", b.nama);
        v.put("kategori", b.kategori);
        v.put("harga", b.harga);
        v.put("stok", b.stok);
        v.put("foto", b.foto);
        SQLiteDatabase db = getWritableDatabase();
        if (b.id == 0) {
            db.insert("barang", null, v);
        } else {
            db.update("barang", v, "id=?", new String[]{String.valueOf(b.id)});
        }
    }

    public void setAktif(long id, boolean aktif) {
        ContentValues v = new ContentValues();
        v.put("aktif", aktif ? 1 : 0);
        getWritableDatabase().update("barang", v, "id=?", new String[]{String.valueOf(id)});
    }

    /**
     * Menghapus barang yang belum pernah disewa. Barang yang sudah punya riwayat tidak dihapus
     * (supaya laporan tetap utuh) melainkan diarsipkan.
     *
     * @return true bila dihapus permanen, false bila hanya diarsipkan.
     */
    public boolean hapusBarang(long id) {
        SQLiteDatabase db = getWritableDatabase();
        long dipakai = DatabaseUtils.longForQuery(db,
                "SELECT COUNT(*) FROM detail_sewa WHERE barang_id=?", new String[]{String.valueOf(id)});
        if (dipakai > 0) {
            setAktif(id, false);
            return false;
        }
        db.delete("barang", "id=?", new String[]{String.valueOf(id)});
        return true;
    }

    // =====================================================================
    // Ketersediaan stok per tanggal
    // =====================================================================

    /** Unit barang yang bebas selama seluruh rentang [mulai, kembali). */
    public int tersedia(long barangId, String mulai, String kembali) {
        int stok = (int) DatabaseUtils.longForQuery(getReadableDatabase(),
                "SELECT stok FROM barang WHERE id=?", new String[]{String.valueOf(barangId)});
        return tersedia(barangId, stok, mulai, kembali, 0);
    }

    /** @param kecualiSewaId pesanan yang diabaikan (dipakai saat memeriksa pesanan itu sendiri), 0 = tidak ada. */
    private int tersedia(long barangId, int stok, String mulai, String kembali, long kecualiSewaId) {
        // Penyewaan yang terlambat dikembalikan tetap memakai unit sampai hari ini.
        String besok = Aturan.tambahHari(Util.hariIni(), 1);
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT d.tgl_mulai, "
                        + "CASE WHEN p.status=? AND d.tgl_kembali < ? THEN ? ELSE d.tgl_kembali END, d.jumlah "
                        + "FROM detail_sewa d JOIN penyewaan p ON p.id = d.sewa_id "
                        + "WHERE d.barang_id=? AND p.id<>? AND p.status IN (?, ?)",
                new String[]{Util.DISEWA, besok, besok, String.valueOf(barangId), String.valueOf(kecualiSewaId),
                        Util.DISETUJUI, Util.DISEWA});
        List<String> bm = new ArrayList<>();
        List<String> bk = new ArrayList<>();
        List<Integer> bj = new ArrayList<>();
        try {
            while (c.moveToNext()) {
                bm.add(c.getString(0));
                bk.add(c.getString(1));
                bj.add(c.getInt(2));
            }
        } finally {
            c.close();
        }
        int[] jumlah = new int[bj.size()];
        for (int i = 0; i < jumlah.length; i++) jumlah[i] = bj.get(i);
        return Aturan.tersedia(stok, mulai, kembali, bm.toArray(new String[0]), bk.toArray(new String[0]), jumlah);
    }

    /**
     * Memeriksa apakah semua baris pesanan masih tersedia pada tanggalnya.
     * Baris barang yang sama dengan tanggal bertumpuk dijumlahkan.
     *
     * @return pesan kesalahan, atau null bila semua tersedia.
     */
    public String cekKetersediaan(List<Models.CartItem> items, long kecualiSewaId) {
        for (Models.CartItem i : items) {
            Models.Barang b = barangById(i.barang.id);
            if (b == null || !b.aktif) {
                return i.barang.nama + " sudah tidak tersedia di katalog.";
            }
            int diminta = 0;
            for (Models.CartItem j : items) {
                if (j.barang.id == i.barang.id
                        && Aturan.bertabrakan(i.tglMulai, i.tglKembali(), j.tglMulai, j.tglKembali())) {
                    diminta += j.jumlah;
                }
            }
            int bebas = tersedia(b.id, b.stok, i.tglMulai, i.tglKembali(), kecualiSewaId);
            if (diminta > bebas) {
                return b.nama + " untuk " + Util.rentang(i.tglMulai, i.tglKembali())
                        + " hanya tersedia " + bebas + " unit (diminta " + diminta + ").";
            }
        }
        return null;
    }

    private List<Models.CartItem> barisPesanan(long sewaId) {
        List<Models.CartItem> hasil = new ArrayList<>();
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT d.barang_id, d.jumlah, d.hari, IFNULL(d.tgl_mulai, p.tgl_sewa) "
                        + "FROM detail_sewa d JOIN penyewaan p ON p.id = d.sewa_id WHERE d.sewa_id=?",
                new String[]{String.valueOf(sewaId)});
        List<long[]> mentah = new ArrayList<>();
        List<String> tgl = new ArrayList<>();
        try {
            while (c.moveToNext()) {
                mentah.add(new long[]{c.getLong(0), c.getLong(1), c.getLong(2)});
                tgl.add(c.getString(3));
            }
        } finally {
            c.close();
        }
        for (int k = 0; k < mentah.size(); k++) {
            Models.Barang b = barangById(mentah.get(k)[0]);
            if (b == null) continue;
            Models.CartItem item = new Models.CartItem();
            item.barang = b;
            item.jumlah = (int) mentah.get(k)[1];
            item.hari = (int) mentah.get(k)[2];
            item.tglMulai = tgl.get(k);
            hasil.add(item);
        }
        return hasil;
    }

    // =====================================================================
    // Penyewaan
    // =====================================================================

    /** Menyimpan pesanan dari keranjang dengan status "Menunggu konfirmasi". @return id pesanan. */
    public long buatPesanan(long pelangganId, List<Models.CartItem> items) {
        int total = 0;
        String awal = null;
        String akhir = null;
        for (Models.CartItem i : items) {
            total += i.subtotal();
            String kembali = i.tglKembali();
            if (awal == null || i.tglMulai.compareTo(awal) < 0) awal = i.tglMulai;
            if (akhir == null || kembali.compareTo(akhir) > 0) akhir = kembali;
        }
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            ContentValues s = new ContentValues();
            s.put("pelanggan_id", pelangganId);
            s.put("tgl_sewa", awal);
            s.put("tgl_kembali", akhir);
            s.put("total", total);
            s.put("status", Util.MENUNGGU);
            s.put("dibuat", System.currentTimeMillis());
            long sewaId = db.insert("penyewaan", null, s);

            for (Models.CartItem i : items) {
                ContentValues d = new ContentValues();
                d.put("sewa_id", sewaId);
                d.put("barang_id", i.barang.id);
                d.put("jumlah", i.jumlah);
                d.put("hari", i.hari);
                d.put("harga", i.barang.harga);
                d.put("tgl_mulai", i.tglMulai);
                d.put("tgl_kembali", i.tglKembali());
                db.insert("detail_sewa", null, d);
            }

            ContentValues p = new ContentValues();
            p.put("sewa_id", sewaId);
            p.put("jumlah", total);
            p.put("status", "Belum dibayar");
            db.insert("pembayaran", null, p);

            db.setTransactionSuccessful();
            return sewaId;
        } finally {
            db.endTransaction();
        }
    }

    /** Pesanan yang belum punya bukti transfer DP lebih dari 24 jam dibatalkan otomatis. */
    private void batalkanYangKadaluarsa() {
        long batas = System.currentTimeMillis() - Aturan.BATAS_BAYAR_MS;
        getWritableDatabase().execSQL(
                "UPDATE penyewaan SET status=?, alasan=? WHERE status=? AND dibuat IS NOT NULL AND dibuat < ? "
                        + "AND NOT EXISTS (SELECT 1 FROM pembayaran y WHERE y.sewa_id = penyewaan.id "
                        + "AND y.bukti IS NOT NULL AND y.bukti <> '')",
                new Object[]{Util.DIBATALKAN, "Dibatalkan otomatis: bukti transfer DP tidak dikirim dalam 24 jam.",
                        Util.MENUNGGU, batas});
    }

    /** Status pembayaran denda pada pengembalian terakhir (alias tabel penyewaan harus "p"). */
    private static final String SUB_DENDA_STATUS =
            "IFNULL((SELECT g.denda_status FROM pengembalian g WHERE g.sewa_id = p.id ORDER BY g.id DESC LIMIT 1), '')";

    private static final String SUB_AKTUAL =
            "IFNULL((SELECT g.tgl_kembali FROM pengembalian g WHERE g.sewa_id = p.id ORDER BY g.id DESC LIMIT 1), '')";

    private List<Models.Penyewaan> queryPenyewaan(String where, List<String> args, String order) {
        batalkanYangKadaluarsa();
        List<Models.Penyewaan> hasil = new ArrayList<>();
        String sql = "SELECT p.id, p.pelanggan_id, pl.nama, p.tgl_sewa, p.tgl_kembali, p.total, p.status, "
                + "IFNULL((SELECT group_concat(b.nama, ', ') FROM detail_sewa d JOIN barang b ON b.id = d.barang_id "
                + "WHERE d.sewa_id = p.id), ''), " + SUB_AKTUAL + ", "
                + "IFNULL(p.alasan, ''), "
                + "IFNULL((SELECT y.bukti FROM pembayaran y WHERE y.sewa_id = p.id ORDER BY y.id DESC LIMIT 1), ''), "
                + "IFNULL((SELECT SUM(g.denda_telat + g.denda_rusak) FROM pengembalian g WHERE g.sewa_id = p.id), 0), "
                + "IFNULL((SELECT SUM(d.harga * d.jumlah) FROM detail_sewa d WHERE d.sewa_id = p.id), 0), "
                + "IFNULL((SELECT SUM(g.denda_telat) FROM pengembalian g WHERE g.sewa_id = p.id), 0), "
                + "IFNULL((SELECT SUM(g.denda_rusak) FROM pengembalian g WHERE g.sewa_id = p.id), 0), "
                + "IFNULL((SELECT g.kondisi FROM pengembalian g WHERE g.sewa_id = p.id ORDER BY g.id DESC LIMIT 1), ''), "
                + SUB_DENDA_STATUS + ", "
                + "IFNULL((SELECT g.denda_bukti FROM pengembalian g WHERE g.sewa_id = p.id ORDER BY g.id DESC LIMIT 1), '') "
                + "FROM penyewaan p JOIN pelanggan pl ON pl.id = p.pelanggan_id "
                + "WHERE " + where + " ORDER BY " + order;
        Cursor c = getReadableDatabase().rawQuery(sql, args.toArray(new String[0]));
        try {
            while (c.moveToNext()) {
                Models.Penyewaan s = new Models.Penyewaan();
                s.id = c.getLong(0);
                s.pelangganId = c.getLong(1);
                s.namaPelanggan = c.getString(2);
                s.tglSewa = c.getString(3);
                s.tglKembali = c.getString(4);
                s.total = c.getInt(5);
                s.status = c.getString(6);
                s.barangRingkas = c.getString(7);
                s.tglKembaliAktual = c.getString(8);
                s.alasan = c.getString(9);
                s.bukti = c.getString(10);
                s.denda = c.getInt(11);
                s.totalHarian = c.getInt(12);
                s.dendaTelat = c.getInt(13);
                s.dendaRusak = c.getInt(14);
                s.kondisi = c.getString(15);
                s.dendaStatus = c.getString(16);
                s.dendaBukti = c.getString(17);
                hasil.add(s);
            }
        } finally {
            c.close();
        }
        return hasil;
    }

    /** @param pelangganId null = semua pelanggan; @param status null = semua status */
    public List<Models.Penyewaan> daftarPenyewaan(Long pelangganId, String status) {
        StringBuilder where = new StringBuilder("1=1");
        List<String> args = new ArrayList<>();
        if (pelangganId != null) {
            where.append(" AND p.pelanggan_id=?");
            args.add(String.valueOf(pelangganId));
        }
        if (status != null) {
            where.append(" AND p.status=?");
            args.add(status);
        }
        return queryPenyewaan(where.toString(), args, "p.id DESC");
    }

    /**
     * Daftar "Perlu tindakan" untuk Dashboard admin: pesanan menunggu konfirmasi, pesanan disetujui
     * yang belum diserahkan, dan penyewaan yang jatuh tempo hari ini atau sudah lewat.
     */
    public List<Models.Penyewaan> perluTindakan(String hariIni, int batas) {
        List<String> args = new ArrayList<>();
        args.add(Util.MENUNGGU);
        args.add(Util.DISETUJUI);
        args.add(Util.DISEWA);
        args.add(hariIni);
        args.add(Util.SELESAI);
        args.add(Util.DENDA_VERIF);
        String where = "(p.status IN (?, ?) OR (p.status=? AND p.tgl_kembali <= ?) "
                + "OR (p.status=? AND " + SUB_DENDA_STATUS + "=?))";
        String order = "CASE p.status WHEN '" + Util.DISEWA + "' THEN 0 WHEN '" + Util.MENUNGGU
                + "' THEN 1 WHEN '" + Util.SELESAI + "' THEN 3 ELSE 2 END, p.tgl_sewa, p.id LIMIT " + batas;
        return queryPenyewaan(where, args, order);
    }

    /** Transaksi selesai untuk laporan; dariTanggal (yyyy-MM-dd) null = semua. */
    public List<Models.Penyewaan> laporanSelesai(String dariTanggal) {
        StringBuilder where = new StringBuilder("p.status='" + Util.SELESAI + "'");
        List<String> args = new ArrayList<>();
        if (dariTanggal != null) {
            where.append(" AND ").append(SUB_AKTUAL).append(" >= ?");
            args.add(dariTanggal);
        }
        return queryPenyewaan(where.toString(), args, SUB_AKTUAL + " DESC, p.id DESC");
    }

    /**
     * Admin memastikan DP 50% (transfer) sudah masuk: pembayaran "DP dibayar", pesanan "Disetujui".
     * Ketersediaan stok pada tanggal pesanan diperiksa ulang.
     *
     * @return pesan kesalahan, atau null bila berhasil.
     */
    public String setujuiDenganDp(long sewaId) {
        batalkanYangKadaluarsa();
        String status = statusPesanan(sewaId);
        if (!Util.MENUNGGU.equals(status)) {
            return "Status pesanan sudah berubah menjadi \"" + status + "\".";
        }
        String error = cekKetersediaan(barisPesanan(sewaId), sewaId);
        if (error != null) return error;

        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            db.execSQL("UPDATE penyewaan SET status=? WHERE id=?", new Object[]{Util.DISETUJUI, sewaId});
            db.execSQL("UPDATE pembayaran SET status='DP dibayar', dp=jumlah/2, tgl_dp=? WHERE sewa_id=?",
                    new Object[]{Util.hariIni(), sewaId});
            db.setTransactionSuccessful();
            return null;
        } finally {
            db.endTransaction();
        }
    }

    private String statusPesanan(long sewaId) {
        Cursor c = getReadableDatabase().rawQuery("SELECT status FROM penyewaan WHERE id=?",
                new String[]{String.valueOf(sewaId)});
        try {
            return c.moveToFirst() ? c.getString(0) : "";
        } finally {
            c.close();
        }
    }

    public void tolak(long sewaId, String alasan) {
        SQLiteDatabase db = getWritableDatabase();
        db.execSQL("UPDATE penyewaan SET status=?, alasan=? WHERE id=? AND status=?",
                new Object[]{Util.DITOLAK, alasan, sewaId, Util.MENUNGGU});
    }

    /**
     * Pembatalan pesanan: pelanggan hanya boleh membatalkan saat "Menunggu konfirmasi";
     * admin juga boleh membatalkan pesanan "Disetujui" (mis. pelanggan tidak datang).
     *
     * @return true bila status berubah.
     */
    public boolean batalkan(long sewaId, String alasan, boolean olehAdmin) {
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            if (olehAdmin) {
                db.execSQL("UPDATE penyewaan SET status=?, alasan=? WHERE id=? AND status IN (?, ?)",
                        new Object[]{Util.DIBATALKAN, alasan, sewaId, Util.MENUNGGU, Util.DISETUJUI});
            } else {
                db.execSQL("UPDATE penyewaan SET status=?, alasan=? WHERE id=? AND status=?",
                        new Object[]{Util.DIBATALKAN, alasan, sewaId, Util.MENUNGGU});
            }
            boolean berubah = Util.DIBATALKAN.equals(statusPesanan(sewaId));
            if (berubah) {
                db.execSQL("UPDATE pembayaran SET status='Batal' WHERE sewa_id=?", new Object[]{sewaId});
            }
            db.setTransactionSuccessful();
            return berubah;
        } finally {
            db.endTransaction();
        }
    }

    public void ubahStatus(long sewaId, String status) {
        ContentValues v = new ContentValues();
        v.put("status", status);
        getWritableDatabase().update("penyewaan", v, "id=?", new String[]{String.valueOf(sewaId)});
    }

    /** Menyimpan foto bukti transfer DP (foto lama dihapus). Hanya untuk pesanan yang masih menunggu. */
    public boolean simpanBukti(long sewaId, String path) {
        if (!Util.MENUNGGU.equals(statusPesanan(sewaId))) return false;
        String lama = null;
        Cursor c = getReadableDatabase().rawQuery("SELECT bukti FROM pembayaran WHERE sewa_id=?",
                new String[]{String.valueOf(sewaId)});
        try {
            if (c.moveToFirst() && !c.isNull(0)) lama = c.getString(0);
        } finally {
            c.close();
        }
        ContentValues v = new ContentValues();
        v.put("bukti", path);
        getWritableDatabase().update("pembayaran", v, "sewa_id=?", new String[]{String.valueOf(sewaId)});
        if (lama != null && !lama.equals(path)) Foto.hapus(lama);
        return true;
    }

    /**
     * Admin menyerahkan barang: sisa pembayaran (50%) diterima tunai (status "Lunas") dan status
     * menjadi "Sedang disewa". Stok tidak diubah (ketersediaan dihitung per tanggal).
     *
     * @return pesan kesalahan, atau null bila berhasil.
     */
    public String mulaiSewa(long sewaId) {
        String status = statusPesanan(sewaId);
        if (!Util.DISETUJUI.equals(status)) {
            return "Status pesanan sudah berubah menjadi \"" + status + "\".";
        }
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            db.execSQL("UPDATE penyewaan SET status=? WHERE id=?", new Object[]{Util.DISEWA, sewaId});
            db.execSQL("UPDATE pembayaran SET status='Lunas', metode='DP transfer + sisa tunai', tgl_bayar=? WHERE sewa_id=?",
                    new Object[]{Util.hariIni(), sewaId});
            db.setTransactionSuccessful();
            return null;
        } finally {
            db.endTransaction();
        }
    }

    /** Denda keterlambatan bila barang dikembalikan pada tanggal tertentu. */
    public int hitungDendaTelat(long sewaId, String tanggalAktual) {
        int total = 0;
        for (Models.CartItem i : barisPesananDenganHarga(sewaId)) {
            int telat = Aturan.hariTelat(i.tglKembali(), tanggalAktual);
            total += Aturan.dendaTelat(i.barang.harga * i.jumlah, telat);
        }
        return total;
    }

    /** Seperti barisPesanan, tetapi harga memakai harga saat pesanan dibuat (bukan harga katalog sekarang). */
    private List<Models.CartItem> barisPesananDenganHarga(long sewaId) {
        List<Models.CartItem> hasil = new ArrayList<>();
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT d.harga, d.jumlah, d.hari, IFNULL(d.tgl_mulai, p.tgl_sewa) "
                        + "FROM detail_sewa d JOIN penyewaan p ON p.id = d.sewa_id WHERE d.sewa_id=?",
                new String[]{String.valueOf(sewaId)});
        try {
            while (c.moveToNext()) {
                Models.CartItem item = new Models.CartItem();
                item.barang = new Models.Barang();
                item.barang.harga = c.getInt(0);
                item.jumlah = c.getInt(1);
                item.hari = c.getInt(2);
                item.tglMulai = c.getString(3);
                hasil.add(item);
            }
        } finally {
            c.close();
        }
        return hasil;
    }

    /**
     * Mencatat pengembalian: status menjadi "Selesai" dan denda (telat + kerusakan) disimpan sebagai
     * tagihan "Belum dibayar"; pelanggan membayarnya lewat transfer (lihat simpanBuktiDenda).
     *
     * @return total denda yang ditagih, atau -1 bila pesanan bukan berstatus "Sedang disewa".
     */
    public int catatPengembalian(long sewaId, String tanggal, String kondisi, int dendaRusak) {
        if (!Util.DISEWA.equals(statusPesanan(sewaId))) return -1;
        int dendaTelat = hitungDendaTelat(sewaId, tanggal);
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            ContentValues g = new ContentValues();
            g.put("sewa_id", sewaId);
            g.put("tgl_kembali", tanggal);
            g.put("kondisi", kondisi);
            g.put("denda_telat", dendaTelat);
            g.put("denda_rusak", Math.max(0, dendaRusak));
            g.put("denda_status", dendaTelat + Math.max(0, dendaRusak) > 0 ? Util.DENDA_BELUM : "");
            db.insert("pengembalian", null, g);
            db.execSQL("UPDATE penyewaan SET status=? WHERE id=?", new Object[]{Util.SELESAI, sewaId});
            db.setTransactionSuccessful();
            return dendaTelat + Math.max(0, dendaRusak);
        } finally {
            db.endTransaction();
        }
    }

    // =====================================================================
    // Pembayaran denda (keterlambatan + kerusakan)
    // =====================================================================

    /** Baris pengembalian terakhir milik pesanan: {id, status, bukti, total denda}; null bila tidak ada. */
    private String[] dendaTerakhir(long sewaId) {
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT id, IFNULL(denda_status,''), IFNULL(denda_bukti,''), "
                        + "IFNULL(denda_telat,0) + IFNULL(denda_rusak,0) FROM pengembalian "
                        + "WHERE sewa_id=? ORDER BY id DESC LIMIT 1", new String[]{String.valueOf(sewaId)});
        try {
            if (!c.moveToFirst()) return null;
            return new String[]{String.valueOf(c.getLong(0)), c.getString(1), c.getString(2),
                    String.valueOf(c.getInt(3))};
        } finally {
            c.close();
        }
    }

    /**
     * Pelanggan mengunggah bukti transfer denda: status menjadi "Menunggu verifikasi".
     * Foto lama (bila ada) dihapus. Hanya untuk pesanan Selesai dengan denda yang belum lunas.
     */
    public boolean simpanBuktiDenda(long sewaId, String path) {
        String[] d = dendaTerakhir(sewaId);
        if (d == null || !Util.SELESAI.equals(statusPesanan(sewaId))) return false;
        if (Integer.parseInt(d[3]) <= 0 || Util.DENDA_LUNAS.equals(d[1])) return false;
        ContentValues v = new ContentValues();
        v.put("denda_bukti", path);
        v.put("denda_status", Util.DENDA_VERIF);
        getWritableDatabase().update("pengembalian", v, "id=?", new String[]{d[0]});
        if (!d[2].isEmpty() && !d[2].equals(path)) Foto.hapus(d[2]);
        return true;
    }

    /**
     * Admin memastikan denda sudah diterima (transfer yang terverifikasi atau tunai di toko).
     *
     * @return true bila status berubah menjadi Lunas.
     */
    public boolean lunaskanDenda(long sewaId, String metode) {
        String[] d = dendaTerakhir(sewaId);
        if (d == null || Integer.parseInt(d[3]) <= 0 || Util.DENDA_LUNAS.equals(d[1])) return false;
        ContentValues v = new ContentValues();
        v.put("denda_status", Util.DENDA_LUNAS);
        v.put("denda_metode", metode);
        v.put("denda_tgl_bayar", Util.hariIni());
        getWritableDatabase().update("pengembalian", v, "id=?", new String[]{d[0]});
        return true;
    }

    /** Admin menolak bukti transfer denda (mis. nominal tidak sesuai): tagihan kembali "Belum dibayar". */
    public boolean tolakBuktiDenda(long sewaId) {
        String[] d = dendaTerakhir(sewaId);
        if (d == null || !Util.DENDA_VERIF.equals(d[1])) return false;
        ContentValues v = new ContentValues();
        v.putNull("denda_bukti");
        v.put("denda_status", Util.DENDA_BELUM);
        getWritableDatabase().update("pengembalian", v, "id=?", new String[]{d[0]});
        Foto.hapus(d[2]);
        return true;
    }

    /** Pesanan selesai yang bukti transfer dendanya menunggu diperiksa admin. */
    public int hitungDendaVerif() {
        return (int) DatabaseUtils.longForQuery(getReadableDatabase(),
                "SELECT COUNT(*) FROM penyewaan p WHERE p.status=? AND " + SUB_DENDA_STATUS + "=?",
                new String[]{Util.SELESAI, Util.DENDA_VERIF});
    }

    // =====================================================================
    // Hitungan untuk dashboard
    // =====================================================================

    public int hitungStatus(String status) {
        batalkanYangKadaluarsa();
        return (int) DatabaseUtils.longForQuery(getReadableDatabase(),
                "SELECT COUNT(*) FROM penyewaan WHERE status=?", new String[]{status});
    }

    /** Penyewaan "Sedang disewa" yang jatuh tempo hari ini atau sudah lewat. */
    public int hitungJatuhTempo(String hariIni) {
        return (int) DatabaseUtils.longForQuery(getReadableDatabase(),
                "SELECT COUNT(*) FROM penyewaan WHERE status=? AND tgl_kembali <= ?",
                new String[]{Util.DISEWA, hariIni});
    }

    /** Barang aktif yang tidak punya unit bebas hari ini. */
    public int hitungStokHabis() {
        int n = 0;
        for (Models.Barang b : daftarBarang(null, null, false)) {
            if (b.tersedia <= 0) n++;
        }
        return n;
    }

    /** Menyimpan pesan chat secara lokal agar riwayat tidak hilang saat aplikasi ditutup. */
    public void simpanPesanChat(long pelangganId, String pengirim, String pesan) {
        ContentValues v = new ContentValues();
        v.put("pelanggan_id", pelangganId);
        v.put("pengirim", pengirim);
        v.put("pesan", pesan);
        v.put("waktu", System.currentTimeMillis());
        getWritableDatabase().insert("chat_pesan", null, v);
    }

    public List<String[]> daftarPesanChat(long pelangganId) {
        List<String[]> hasil = new ArrayList<>();
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT pengirim,pesan,waktu FROM chat_pesan WHERE pelanggan_id=? ORDER BY waktu ASC",
                new String[]{String.valueOf(pelangganId)});
        try {
            while (c.moveToNext()) hasil.add(new String[]{c.getString(0), c.getString(1), String.valueOf(c.getLong(2))});
        } finally { c.close(); }
        return hasil;
    }

    public List<Models.Pelanggan> daftarPelangganChat() {
        List<Models.Pelanggan> hasil = new ArrayList<>();
        Cursor c = getReadableDatabase().rawQuery("SELECT p.id,p.user_id,p.nama,IFNULL(p.alamat,''),IFNULL(p.no_hp,''),u.email FROM pelanggan p JOIN users u ON u.id=p.user_id ORDER BY p.nama", null);
        try {
            while (c.moveToNext()) {
                Models.Pelanggan p = new Models.Pelanggan(); p.id=c.getLong(0); p.userId=c.getLong(1);
                p.nama=c.getString(2); p.alamat=c.getString(3); p.noHp=c.getString(4); p.email=c.getString(5); hasil.add(p);
            }
        } finally { c.close(); }
        return hasil;
    }

}
