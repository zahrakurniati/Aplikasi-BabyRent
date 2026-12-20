package com.sewabayi.app;

import java.security.SecureRandom;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/**
 * Aturan bisnis murni (tanpa dependensi Android) supaya mudah diuji:
 * ketersediaan stok per tanggal, denda keterlambatan, validasi, dan hash kata sandi.
 */
public class Aturan {

    /** Denda keterlambatan: persen dari tarif sewa harian, per hari terlambat. */
    public static final int DENDA_TELAT_PERSEN = 20;

    /** Pesanan tanpa bukti transfer DP dibatalkan otomatis setelah waktu ini. */
    public static final long BATAS_BAYAR_MS = 24L * 60 * 60 * 1000;

    // ------------------------------------------------------------------
    // Tanggal (format yyyy-MM-dd, zona UTC agar selisih hari tidak terpengaruh DST)
    // ------------------------------------------------------------------

    private static SimpleDateFormat format() {
        SimpleDateFormat f = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
        f.setTimeZone(TimeZone.getTimeZone("UTC"));
        return f;
    }

    public static String tambahHari(String iso, int n) {
        try {
            SimpleDateFormat f = format();
            Date d = f.parse(iso);
            Calendar c = Calendar.getInstance(TimeZone.getTimeZone("UTC"));
            c.setTime(d);
            c.add(Calendar.DAY_OF_MONTH, n);
            return f.format(c.getTime());
        } catch (ParseException e) {
            throw new IllegalArgumentException("Tanggal tidak valid: " + iso);
        }
    }

    /** Selisih hari (ke - dari); negatif bila ke lebih awal. */
    public static int selisihHari(String dari, String ke) {
        try {
            SimpleDateFormat f = format();
            long ms = f.parse(ke).getTime() - f.parse(dari).getTime();
            return (int) Math.round(ms / 86400000.0);
        } catch (ParseException e) {
            throw new IllegalArgumentException("Tanggal tidak valid");
        }
    }

    // ------------------------------------------------------------------
    // Ketersediaan stok per tanggal
    // ------------------------------------------------------------------

    /** Dua rentang [m1,k1) dan [m2,k2) bertabrakan? (tanggal kembali tidak ikut dihitung) */
    public static boolean bertabrakan(String m1, String k1, String m2, String k2) {
        return m1.compareTo(k2) < 0 && m2.compareTo(k1) < 0;
    }

    /**
     * Pemakaian unit tertinggi pada satu hari mana pun dalam rentang [mulai, kembali).
     *
     * @param bMulai   tanggal mulai tiap pemesanan lain
     * @param bKembali tanggal kembali tiap pemesanan lain
     * @param bJumlah  jumlah unit tiap pemesanan lain
     */
    public static int puncakPemakaian(String mulai, String kembali,
                                      String[] bMulai, String[] bKembali, int[] bJumlah) {
        int puncak = 0;
        String hari = mulai;
        int batas = 0;
        while (hari.compareTo(kembali) < 0 && batas++ < 400) {
            int jumlah = 0;
            for (int i = 0; i < bMulai.length; i++) {
                if (bMulai[i] != null && bKembali[i] != null
                        && bMulai[i].compareTo(hari) <= 0 && hari.compareTo(bKembali[i]) < 0) {
                    jumlah += bJumlah[i];
                }
            }
            if (jumlah > puncak) puncak = jumlah;
            hari = tambahHari(hari, 1);
        }
        return puncak;
    }

    /** Unit yang masih bebas selama seluruh rentang. */
    public static int tersedia(int totalUnit, String mulai, String kembali,
                               String[] bMulai, String[] bKembali, int[] bJumlah) {
        return Math.max(0, totalUnit - puncakPemakaian(mulai, kembali, bMulai, bKembali, bJumlah));
    }

    // ------------------------------------------------------------------
    // Denda
    // ------------------------------------------------------------------

    public static int hariTelat(String jatuhTempo, String aktual) {
        return Math.max(0, selisihHari(jatuhTempo, aktual));
    }

    public static int dendaTelat(int tarifHarian, int hariTelat) {
        if (hariTelat <= 0) return 0;
        return (int) ((long) tarifHarian * hariTelat * DENDA_TELAT_PERSEN / 100);
    }

    // ------------------------------------------------------------------
    // Validasi
    // ------------------------------------------------------------------

    /** Nomor HP: 9–15 digit, boleh diawali "+" dan boleh memakai spasi/strip. */
    public static boolean nomorHpValid(String hp) {
        if (hp == null) return false;
        String bersih = hp.replaceAll("[\\s-]", "");
        return bersih.matches("^\\+?[0-9]{9,15}$");
    }

    // ------------------------------------------------------------------
    // Kata sandi: PBKDF2 + salt. Format tersimpan: pbkdf2$iterasi$salt$hash
    // Hash lama (SHA-256 tanpa salt, 64 heks) tetap bisa dicocokkan lalu di-upgrade saat login.
    // ------------------------------------------------------------------

    private static final int ITERASI = 10000;
    private static final String PREFIX = "pbkdf2$";

    public static String hashSandi(String sandi) {
        byte[] salt = new byte[16];
        new SecureRandom().nextBytes(salt);
        return PREFIX + ITERASI + "$" + heks(salt) + "$" + heks(pbkdf2(sandi, salt, ITERASI));
    }

    public static boolean cocokSandi(String sandi, String tersimpan) {
        if (tersimpan == null) return false;
        if (tersimpan.startsWith(PREFIX)) {
            String[] b = tersimpan.split("\\$");
            if (b.length != 4) return false;
            int iter;
            try {
                iter = Integer.parseInt(b[1]);
            } catch (NumberFormatException e) {
                return false;
            }
            return samaWaktuTetap(heks(pbkdf2(sandi, dariHeks(b[2]), iter)), b[3]);
        }
        return samaWaktuTetap(sha256Lama(sandi), tersimpan);
    }

    public static boolean perluUpgrade(String tersimpan) {
        return tersimpan == null || !tersimpan.startsWith(PREFIX);
    }

    private static String sha256Lama(String teks) {
        try {
            java.security.MessageDigest md = java.security.MessageDigest.getInstance("SHA-256");
            return heks(md.digest(teks.getBytes("UTF-8")));
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    private static byte[] pbkdf2(String sandi, byte[] salt, int iterasi) {
        try {
            PBEKeySpec spec = new PBEKeySpec(sandi.toCharArray(), salt, iterasi, 256);
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA1").generateSecret(spec).getEncoded();
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    private static boolean samaWaktuTetap(String a, String b) {
        if (a.length() != b.length()) return false;
        int hasil = 0;
        for (int i = 0; i < a.length(); i++) hasil |= a.charAt(i) ^ b.charAt(i);
        return hasil == 0;
    }

    private static String heks(byte[] b) {
        StringBuilder sb = new StringBuilder();
        for (byte x : b) sb.append(String.format(Locale.US, "%02x", x));
        return sb.toString();
    }

    private static byte[] dariHeks(String s) {
        byte[] out = new byte[s.length() / 2];
        for (int i = 0; i < out.length; i++) {
            out[i] = (byte) Integer.parseInt(s.substring(i * 2, i * 2 + 2), 16);
        }
        return out;
    }
}
