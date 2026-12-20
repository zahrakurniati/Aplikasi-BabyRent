package com.sewabayi.app;

import android.content.Context;
import android.content.SharedPreferences;

/** Menyimpan siapa yang sedang login (SharedPreferences). */
public class Session {

    private static SharedPreferences sp(Context c) {
        return c.getSharedPreferences("sesi", Context.MODE_PRIVATE);
    }

    public static void simpan(Context c, Models.User u) {
        sp(c).edit()
                .putLong("userId", u.id)
                .putLong("pelangganId", u.pelangganId)
                .putString("nama", u.nama)
                .putString("email", u.email)
                .putString("role", u.role)
                .apply();
    }

    public static boolean sudahLogin(Context c) {
        return sp(c).getLong("userId", 0) > 0;
    }

    public static boolean isAdmin(Context c) {
        return "admin".equals(sp(c).getString("role", ""));
    }

    public static long userId(Context c) {
        return sp(c).getLong("userId", 0);
    }

    public static long pelangganId(Context c) {
        return sp(c).getLong("pelangganId", 0);
    }

    public static String nama(Context c) {
        return sp(c).getString("nama", "");
    }

    public static String email(Context c) {
        return sp(c).getString("email", "");
    }

    public static void ubahNama(Context c, String nama) {
        sp(c).edit().putString("nama", nama).apply();
    }

    public static void keluar(Context c) {
        sp(c).edit().clear().apply();
        Keranjang.lepas();
    }
}
