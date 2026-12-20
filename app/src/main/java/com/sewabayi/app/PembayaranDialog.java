package com.sewabayi.app;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

/** Dialog petunjuk transfer DP 50% (rekening tujuan, nominal, tombol salin). */
public class PembayaranDialog {

    public static void tampil(Context ctx, int total, Runnable setelahTutup) {
        tampil(ctx, total, setelahTutup, null);
    }

    /** Dialog petunjuk transfer denda (keterlambatan + kerusakan) sebesar p.denda. */
    public static void tampilDenda(Context ctx, Models.Penyewaan p, Runnable unggahBukti) {
        View v = LayoutInflater.from(ctx).inflate(R.layout.dialog_pembayaran, null);
        ((TextView) v.findViewById(R.id.tvJudulNominal)).setText("Transfer denda sebesar");
        ((TextView) v.findViewById(R.id.tvDpBesar)).setText(Util.rupiah(p.denda));
        isiRekening(ctx, v);

        StringBuilder rincian = new StringBuilder();
        if (p.dendaTelat > 0) rincian.append("• Denda keterlambatan ").append(Util.rupiah(p.dendaTelat)).append("\n");
        if (p.dendaRusak > 0) rincian.append("• Biaya kerusakan ").append(Util.rupiah(p.dendaRusak)).append("\n");
        ((TextView) v.findViewById(R.id.tvLangkah)).setText(
                "Rincian tagihan " + Util.kode(p.id) + ":\n" + rincian
                        + "\n1. Transfer " + Util.rupiah(p.denda) + " ke rekening di atas.\n"
                        + "2. Tekan \"Unggah bukti transfer\" dan pilih foto bukti transfernya.\n"
                        + "3. Admin mengecek pembayaran; statusnya berubah menjadi Lunas setelah dikonfirmasi.\n\n"
                        + "Bila bukti ditolak (mis. nominal tidak sesuai), tagihan kembali ke Belum dibayar "
                        + "dan Anda bisa mengunggah bukti yang benar.");

        MaterialAlertDialogBuilder b = new MaterialAlertDialogBuilder(ctx)
                .setTitle("Bayar denda")
                .setView(v)
                .setPositiveButton("Tutup", null);
        if (unggahBukti != null) {
            b.setNeutralButton("Unggah bukti transfer", (d, w) -> unggahBukti.run());
        }
        b.show();
    }

    private static void isiRekening(Context ctx, View v) {
        ((TextView) v.findViewById(R.id.tvBank)).setText("Bank " + Util.BANK);
        ((TextView) v.findViewById(R.id.tvNoRek)).setText(Util.NO_REK);
        ((TextView) v.findViewById(R.id.tvAtasNama)).setText("a.n. " + Util.ATAS_NAMA);
        v.findViewById(R.id.btnSalin).setOnClickListener(x -> {
            ClipboardManager cm = (ClipboardManager) ctx.getSystemService(Context.CLIPBOARD_SERVICE);
            if (cm != null) {
                cm.setPrimaryClip(ClipData.newPlainText("Nomor rekening", Util.NO_REK));
                Toast.makeText(ctx, "Nomor rekening disalin.", Toast.LENGTH_SHORT).show();
            }
        });
    }

    /** @param unggahBukti bila tidak null, dialog menampilkan tombol "Unggah bukti transfer". */
    public static void tampil(Context ctx, int total, Runnable setelahTutup, Runnable unggahBukti) {
        View v = LayoutInflater.from(ctx).inflate(R.layout.dialog_pembayaran, null);

        int dp = total / 2;
        int sisa = total - dp;
        ((TextView) v.findViewById(R.id.tvDpBesar)).setText(Util.rupiah(dp));
        isiRekening(ctx, v);
        ((TextView) v.findViewById(R.id.tvLangkah)).setText(
                "1. Transfer DP " + Util.rupiah(dp) + " ke rekening di atas.\n"
                        + "2. Unggah foto bukti transfer lewat menu Riwayat (tombol Bayar DP).\n"
                        + "3. Admin mengecek DP, lalu menyetujui pesanan Anda.\n"
                        + "4. Sisa " + Util.rupiah(sisa) + " dibayar tunai saat barang diserahkan.\n\n"
                        + "Pesanan dibatalkan otomatis bila bukti transfer tidak dikirim dalam 24 jam. "
                        + "Status pesanan bisa dipantau di menu Riwayat.");

        MaterialAlertDialogBuilder b = new MaterialAlertDialogBuilder(ctx)
                .setTitle("Pembayaran DP")
                .setView(v)
                .setPositiveButton("Mengerti", null)
                .setOnDismissListener(d -> {
                    if (setelahTutup != null) setelahTutup.run();
                });
        if (unggahBukti != null) {
            b.setNeutralButton("Unggah bukti transfer", (d, w) -> unggahBukti.run());
        }
        b.show();
    }
}
