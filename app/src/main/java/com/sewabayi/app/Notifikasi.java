package com.sewabayi.app;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.ArrayList;
import java.util.List;

/**
 * Pemberitahuan perubahan status pesanan untuk pelanggan.
 * Aplikasi ini bekerja offline (tanpa server), sehingga pemberitahuan muncul saat aplikasi dibuka:
 * lencana angka di menu Riwayat + pesan singkat. Notifikasi push sungguhan membutuhkan backend.
 */
public class Notifikasi {

    private static SharedPreferences sp(Context c) {
        return c.getSharedPreferences("notif", Context.MODE_PRIVATE);
    }

    /** Kunci perubahan: status pesanan + status denda (denda lunas / ditolak juga dianggap perubahan). */
    private static String kunci(Models.Penyewaan p) {
        return p.status + "|" + (p.dendaStatus == null ? "" : p.dendaStatus);
    }

    /** Mencatat status terakhir yang sudah dilihat pelanggan untuk sebuah pesanan (tanpa denda). */
    public static void catat(Context c, long sewaId, String status) {
        sp(c).edit().putString("lihat_" + sewaId, status + "|").apply();
    }

    /** Pesanan yang statusnya berubah sejak terakhir dilihat. */
    public static List<Models.Penyewaan> belumDilihat(Context c) {
        List<Models.Penyewaan> hasil = new ArrayList<>();
        SharedPreferences sp = sp(c);
        SharedPreferences.Editor ed = sp.edit();
        for (Models.Penyewaan p : DbHelper.get(c).daftarPenyewaan(Session.pelangganId(c), null)) {
            String lihat = sp.getString("lihat_" + p.id, null);
            if (lihat == null) {
                ed.putString("lihat_" + p.id, kunci(p)); // pesanan lama sebelum fitur ini: anggap sudah dilihat
            } else if (!lihat.equals(kunci(p)) && !lihat.equals(p.status)) {
                // (lihat == p.status: catatan versi lama tanpa status denda, dianggap sudah dilihat)
                hasil.add(p);
            }
        }
        ed.apply();
        return hasil;
    }

    /** Menandai semua perubahan status sudah dilihat (dipanggil saat membuka Riwayat). */
    public static void tandaiDilihat(Context c) {
        SharedPreferences.Editor ed = sp(c).edit();
        for (Models.Penyewaan p : DbHelper.get(c).daftarPenyewaan(Session.pelangganId(c), null)) {
            ed.putString("lihat_" + p.id, kunci(p));
        }
        ed.apply();
    }
}
