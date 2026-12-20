package com.sewabayi.app;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/**
 * Keranjang pesanan. Disimpan di SharedPreferences per pengguna, jadi tidak hilang walau aplikasi
 * ditutup; baru dikosongkan setelah pesanan diajukan.
 */
public class Keranjang {

    private static final List<Models.CartItem> ITEMS = new ArrayList<>();
    private static Context app;
    private static long userId;

    private static SharedPreferences sp() {
        return app.getSharedPreferences("keranjang", Context.MODE_PRIVATE);
    }

    /** Memuat keranjang tersimpan milik pengguna yang sedang login. */
    public static void muat(Context c, long uid) {
        app = c.getApplicationContext();
        userId = uid;
        ITEMS.clear();
        String json = sp().getString("u" + uid, null);
        if (json == null) return;
        try {
            JSONArray arr = new JSONArray(json);
            DbHelper db = DbHelper.get(app);
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.getJSONObject(i);
                Models.Barang b = db.barangById(o.getLong("barang"));
                if (b == null || !b.aktif) continue;
                Models.CartItem item = new Models.CartItem();
                item.barang = b;
                item.tglMulai = o.getString("mulai");
                item.hari = o.getInt("hari");
                item.jumlah = o.getInt("jumlah");
                // Tanggal yang sudah lewat tidak dipakai lagi.
                if (item.tglMulai.compareTo(Util.hariIni()) < 0) continue;
                ITEMS.add(item);
            }
        } catch (Exception ignored) {
            ITEMS.clear();
        }
    }

    private static void simpan() {
        if (app == null) return;
        try {
            JSONArray arr = new JSONArray();
            for (Models.CartItem i : ITEMS) {
                JSONObject o = new JSONObject();
                o.put("barang", i.barang.id);
                o.put("mulai", i.tglMulai);
                o.put("hari", i.hari);
                o.put("jumlah", i.jumlah);
                arr.put(o);
            }
            sp().edit().putString("u" + userId, arr.toString()).apply();
        } catch (Exception ignored) {
            // gagal menyimpan: keranjang tetap ada di memori
        }
    }

    public static List<Models.CartItem> items() {
        return ITEMS;
    }

    public static void tambah(Models.CartItem baru) {
        for (Models.CartItem ada : ITEMS) {
            if (ada.barang.id == baru.barang.id
                    && ada.tglMulai.equals(baru.tglMulai)
                    && ada.hari == baru.hari) {
                ada.jumlah += baru.jumlah;
                simpan();
                return;
            }
        }
        ITEMS.add(baru);
        simpan();
    }

    /** Jumlah unit suatu barang di keranjang yang rentang tanggalnya bertabrakan dengan [mulai, kembali). */
    public static int jumlahBarang(long barangId, String mulai, String kembali) {
        int n = 0;
        for (Models.CartItem i : ITEMS) {
            if (i.barang.id == barangId && Aturan.bertabrakan(mulai, kembali, i.tglMulai, i.tglKembali())) {
                n += i.jumlah;
            }
        }
        return n;
    }

    public static void hapus(Models.CartItem item) {
        ITEMS.remove(item);
        simpan();
    }

    /** Mengosongkan keranjang (setelah pesanan diajukan). */
    public static void kosongkan() {
        ITEMS.clear();
        simpan();
    }

    /** Dipakai saat keluar akun: hapus dari memori saja, isi tersimpan tetap ada untuk login berikutnya. */
    public static void lepas() {
        ITEMS.clear();
        app = null;
    }

    public static int total() {
        int t = 0;
        for (Models.CartItem i : ITEMS) t += i.subtotal();
        return t;
    }
}
