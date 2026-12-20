package com.sewabayi.app;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.widget.TextView;

import androidx.core.content.ContextCompat;

import java.text.NumberFormat;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

/** Fungsi bantu: format rupiah, format tanggal, dan gaya label status. */
public class Util {

    /** Rekening tujuan DP 50% — ganti dengan rekening toko yang sebenarnya. */
    public static final String BANK = "BRI";
    public static final String NO_REK = "0342 0111 1943 507";
    public static final String ATAS_NAMA = "Zahra Kurniati";
    public static final String REKENING = BANK + " " + NO_REK + " a.n. " + ATAS_NAMA;

    public static final String MENUNGGU = "Menunggu konfirmasi";
    public static final String DISETUJUI = "Disetujui";
    public static final String DISEWA = "Sedang disewa";
    public static final String SELESAI = "Selesai";
    public static final String DITOLAK = "Ditolak";
    public static final String DIBATALKAN = "Dibatalkan";

    /** Status pembayaran tagihan denda (keterlambatan + kerusakan) setelah pengembalian. */
    public static final String DENDA_BELUM = "Belum dibayar";
    public static final String DENDA_VERIF = "Menunggu verifikasi";
    public static final String DENDA_LUNAS = "Lunas";

    public static final String[] KATEGORI = {
            "Perlengkapan Bepergian", "Perlengkapan Tidur", "Perlengkapan Makan", "Perlengkapan Mainan", "Perlengkapan Bepergian", "Perlengkapan Mandi"
    };

    /** Label chip filter status; urutannya sama dengan STATUS_FILTER (null = semua). */
    public static final String[] STATUS_LABEL = {
            "Semua", "Menunggu", "Disetujui", "Disewa", "Selesai", "Ditolak", "Dibatalkan"
    };
    public static final String[] STATUS_FILTER = {
            null, MENUNGGU, DISETUJUI, DISEWA, SELESAI, DITOLAK, DIBATALKAN
    };

    private static final Locale ID = new Locale("id", "ID");
    private static final SimpleDateFormat ISO = new SimpleDateFormat("yyyy-MM-dd", Locale.US);

    // ---------- Uang ----------
    public static String rupiah(int nilai) {
        return "Rp " + NumberFormat.getInstance(ID).format(nilai);
    }

    // ---------- Tanggal ----------
    public static String hariIni() {
        return ISO.format(new Date());
    }

    public static Calendar parse(String iso) {
        Calendar c = Calendar.getInstance();
        try {
            Date d = ISO.parse(iso);
            if (d != null) c.setTime(d);
        } catch (ParseException ignored) {
        }
        return c;
    }

    public static String iso(int tahun, int bulan0, int hari) {
        return String.format(Locale.US, "%04d-%02d-%02d", tahun, bulan0 + 1, hari);
    }

    public static String tambahHari(String iso, int n) {
        Calendar c = parse(iso);
        c.add(Calendar.DAY_OF_MONTH, n);
        return ISO.format(c.getTime());
    }

    public static int selisihHari(String dari, String ke) {
        long ms = parse(ke).getTimeInMillis() - parse(dari).getTimeInMillis();
        return (int) Math.round(ms / 86400000.0);
    }

    /** Contoh: 2026-11-17 -> "17 Nov 2026" */
    public static String tgl(String iso) {
        return new SimpleDateFormat("d MMM yyyy", ID).format(parse(iso).getTime());
    }

    /** Contoh: "17 – 20 Nov 2026" bila bulan sama, selain itu tanggal lengkap dua sisi. */
    public static String rentang(String dari, String ke) {
        Calendar a = parse(dari);
        Calendar b = parse(ke);
        boolean samaBulan = a.get(Calendar.YEAR) == b.get(Calendar.YEAR)
                && a.get(Calendar.MONTH) == b.get(Calendar.MONTH);
        if (samaBulan) {
            return a.get(Calendar.DAY_OF_MONTH) + " – " + tgl(ke);
        }
        return tgl(dari) + " – " + tgl(ke);
    }

    public static String kode(long id) {
        return String.format(Locale.US, "#S-%04d", id);
    }

    // ---------- Tampilan ----------
    public static int dp(Context c, int v) {
        return Math.round(v * c.getResources().getDisplayMetrics().density);
    }

    public static String inisial(String nama) {
        if (nama == null || nama.trim().isEmpty()) return "?";
        String[] bagian = nama.trim().split("\\s+");
        String hasil = bagian[0].substring(0, 1);
        if (bagian.length > 1) hasil += bagian[1].substring(0, 1);
        return hasil.toUpperCase(ID);
    }

    /** Memberi latar pil berwarna dan warna teks pada sebuah TextView. */
    public static void pil(TextView tv, int warnaLatarRes, int warnaTeksRes) {
        Context c = tv.getContext();
        GradientDrawable g = new GradientDrawable();
        g.setCornerRadius(dp(c, 16));
        g.setColor(ContextCompat.getColor(c, warnaLatarRes));
        tv.setBackground(g);
        tv.setTextColor(ContextCompat.getColor(c, warnaTeksRes));
    }

    public static void gayaStatus(TextView tv, String status) {
        tv.setText(status);
        switch (status) {
            case MENUNGGU:
                pil(tv, R.color.st_menunggu_bg, R.color.st_menunggu_fg);
                break;
            case DISETUJUI:
                pil(tv, R.color.st_disetujui_bg, R.color.st_disetujui_fg);
                break;
            case DISEWA:
                pil(tv, R.color.st_disewa_bg, R.color.st_disewa_fg);
                break;
            case DITOLAK:
            case DIBATALKAN:
                pil(tv, R.color.st_ditolak_bg, R.color.st_ditolak_fg);
                break;
            default:
                pil(tv, R.color.st_selesai_bg, R.color.st_selesai_fg);
        }
    }

    /** Label ketersediaan untuk daftar barang (unit bebas hari ini). */
    public static void gayaStok(TextView tv, int tersedia) {
        if (tersedia > 0) {
            tv.setText("Tersedia " + tersedia + " unit");
            pil(tv, R.color.st_disewa_bg, R.color.st_disewa_fg);
        } else {
            tv.setText("Stok habis");
            pil(tv, R.color.st_ditolak_bg, R.color.st_ditolak_fg);
        }
    }

    /** Label ketersediaan untuk tanggal yang dipilih di halaman detail. */
    public static void gayaTersedia(TextView tv, int tersedia) {
        if (tersedia > 0) {
            tv.setText("Tersedia " + tersedia + " unit pada tanggal ini");
            pil(tv, R.color.st_disewa_bg, R.color.st_disewa_fg);
        } else {
            tv.setText("Tidak tersedia pada tanggal ini");
            pil(tv, R.color.st_ditolak_bg, R.color.st_ditolak_fg);
        }
    }
}
