package com.sewabayi.app;

import android.content.Context;
import android.text.InputType;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.function.Consumer;

/**
 * Aksi terhadap sebuah penyewaan (setujui, tolak, batalkan, serahkan, catat pengembalian).
 * Dipakai bersama oleh Dashboard, layar Data penyewaan, dan Riwayat pelanggan (batalkan).
 */
public class AksiPenyewaan {

    public static void jalankan(Context ctx, Models.Penyewaan p, String aksi, Runnable segarkan) {
        DbHelper db = DbHelper.get(ctx);
        switch (aksi) {
            case PenyewaanAdapter.AKSI_SETUJUI:
                dialogSetujui(ctx, p, db, segarkan);
                break;

            case PenyewaanAdapter.AKSI_TOLAK:
                dialogAlasan(ctx, "Tolak pesanan " + Util.kode(p.id) + "?",
                        p.namaPelanggan + " · " + p.barangRingkas
                                + "\n\nPesanan yang ditolak tidak bisa diproses lagi.",
                        "Alasan penolakan (wajib)", "Tolak", alasan -> {
                            db.tolak(p.id, alasan);
                            Toast.makeText(ctx, Util.kode(p.id) + " ditolak.", Toast.LENGTH_SHORT).show();
                            segarkan.run();
                        });
                break;

            case PenyewaanAdapter.AKSI_BATAL:
                if (Session.isAdmin(ctx)) {
                    boolean adaDp = Util.DISETUJUI.equals(p.status);
                    dialogAlasan(ctx, "Batalkan pesanan " + Util.kode(p.id) + "?",
                            p.namaPelanggan + " · " + p.barangRingkas
                                    + (adaDp ? "\n\nDP " + Util.rupiah(p.total / 2)
                                    + " sudah diterima; kembalikan ke pelanggan sesuai kebijakan toko." : ""),
                            "Alasan pembatalan (wajib)", "Batalkan pesanan", alasan -> {
                                if (db.batalkan(p.id, alasan, true)) {
                                    Toast.makeText(ctx, Util.kode(p.id) + " dibatalkan.", Toast.LENGTH_SHORT).show();
                                } else {
                                    Toast.makeText(ctx, "Status pesanan sudah berubah.", Toast.LENGTH_SHORT).show();
                                }
                                segarkan.run();
                            });
                } else {
                    new MaterialAlertDialogBuilder(ctx)
                            .setTitle("Batalkan pesanan " + Util.kode(p.id) + "?")
                            .setMessage(p.barangRingkas + "\n\nPesanan yang dibatalkan tidak bisa dipulihkan.")
                            .setNegativeButton("Tidak", null)
                            .setPositiveButton("Ya, batalkan", (d, w) -> {
                                if (db.batalkan(p.id, "Dibatalkan oleh pelanggan.", false)) {
                                    Notifikasi.catat(ctx, p.id, Util.DIBATALKAN);
                                    Toast.makeText(ctx, "Pesanan dibatalkan.", Toast.LENGTH_SHORT).show();
                                } else {
                                    Toast.makeText(ctx, "Pesanan sudah diproses admin dan tidak bisa dibatalkan.",
                                            Toast.LENGTH_LONG).show();
                                }
                                segarkan.run();
                            })
                            .show();
                }
                break;

            case PenyewaanAdapter.AKSI_SERAHKAN:
                new MaterialAlertDialogBuilder(ctx)
                        .setTitle("Serahkan barang " + Util.kode(p.id) + "?")
                        .setMessage(p.namaPelanggan + " · " + p.barangRingkas
                                + "\n\nTotal: " + Util.rupiah(p.total)
                                + "\nDP sudah ditransfer: " + Util.rupiah(p.total / 2)
                                + "\nSisa dibayar tunai: " + Util.rupiah(p.total - p.total / 2)
                                + "\n\nPastikan uang tunai sudah diterima sebelum barang diserahkan.")
                        .setNegativeButton("Batal", null)
                        .setPositiveButton("Terima sisa tunai & serahkan", (d, w) -> {
                            String error = db.mulaiSewa(p.id);
                            if (error != null) {
                                Toast.makeText(ctx, error, Toast.LENGTH_LONG).show();
                            } else {
                                Toast.makeText(ctx, "Pelunasan tunai dicatat (Lunas). Barang diserahkan.",
                                        Toast.LENGTH_LONG).show();
                            }
                            segarkan.run();
                        })
                        .show();
                break;

            case PenyewaanAdapter.AKSI_KEMBALI:
                PengembalianDialog.tampil(ctx, p, segarkan);
                break;

            case PenyewaanAdapter.AKSI_VERIF_DENDA:
                dialogDenda(ctx, p, db, segarkan);
                break;

            default:
                break;
        }
    }

    /** Dialog persetujuan: menampilkan foto bukti transfer DP bila pelanggan sudah mengunggahnya. */
    private static void dialogSetujui(Context ctx, Models.Penyewaan p, DbHelper db, Runnable segarkan) {
        boolean adaBukti = p.bukti != null && !p.bukti.isEmpty();

        LinearLayout kotak = new LinearLayout(ctx);
        kotak.setOrientation(LinearLayout.VERTICAL);
        int pad = Util.dp(ctx, 24);
        kotak.setPadding(pad, Util.dp(ctx, 8), pad, 0);

        TextView info = new TextView(ctx);
        info.setText(p.namaPelanggan + " · " + p.barangRingkas
                + "\n\nTotal: " + Util.rupiah(p.total)
                + "\nDP 50% (transfer): " + Util.rupiah(p.total / 2)
                + "\n\nPastikan DP sudah masuk ke rekening " + Util.REKENING + "."
                + (adaBukti ? "\n\nBukti transfer dari pelanggan:"
                : "\n\nPelanggan belum mengunggah bukti transfer."));
        info.setTextSize(15);
        kotak.addView(info);

        if (adaBukti) {
            ImageView img = new ImageView(ctx);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, Util.dp(ctx, 260));
            lp.topMargin = Util.dp(ctx, 8);
            img.setLayoutParams(lp);
            img.setContentDescription("Bukti transfer DP");
            Foto.tampil(img, p.bukti, 40, 260);
            kotak.addView(img);
        }

        new MaterialAlertDialogBuilder(ctx)
                .setTitle("Setujui pesanan " + Util.kode(p.id) + "?")
                .setView(kotak)
                .setNegativeButton("Batal", null)
                .setPositiveButton("DP diterima & setujui", (d, w) -> {
                    String error = db.setujuiDenganDp(p.id);
                    if (error != null) {
                        new MaterialAlertDialogBuilder(ctx)
                                .setTitle("Belum bisa disetujui")
                                .setMessage(error)
                                .setPositiveButton("Mengerti", null)
                                .show();
                    } else {
                        Toast.makeText(ctx, Util.kode(p.id) + " disetujui, DP tercatat. Sisa dibayar tunai saat barang diserahkan.",
                                Toast.LENGTH_LONG).show();
                    }
                    segarkan.run();
                })
                .show();
    }

    /**
     * Admin memeriksa pembayaran denda: bila ada bukti transfer, fotonya ditampilkan untuk dicocokkan
     * dengan mutasi rekening; bila belum ada bukti, admin bisa mencatat pembayaran tunai di toko.
     */
    private static void dialogDenda(Context ctx, Models.Penyewaan p, DbHelper db, Runnable segarkan) {
        boolean adaBukti = p.dendaBukti != null && !p.dendaBukti.isEmpty();

        LinearLayout kotak = new LinearLayout(ctx);
        kotak.setOrientation(LinearLayout.VERTICAL);
        int pad = Util.dp(ctx, 24);
        kotak.setPadding(pad, Util.dp(ctx, 8), pad, 0);

        TextView info = new TextView(ctx);
        StringBuilder sb = new StringBuilder(p.namaPelanggan + " · " + p.barangRingkas + "\n");
        if (p.dendaTelat > 0) sb.append("\nDenda keterlambatan: ").append(Util.rupiah(p.dendaTelat));
        if (p.dendaRusak > 0) sb.append("\nBiaya kerusakan: ").append(Util.rupiah(p.dendaRusak));
        sb.append("\nTotal tagihan: ").append(Util.rupiah(p.denda));
        sb.append(adaBukti
                ? "\n\nPastikan " + Util.rupiah(p.denda) + " sudah masuk ke rekening " + Util.REKENING
                + ". Bukti transfer dari pelanggan:"
                : "\n\nPelanggan belum mengunggah bukti transfer. Pilih \"Terima tunai\" bila denda dibayar langsung di toko.");
        info.setText(sb.toString());
        info.setTextSize(15);
        kotak.addView(info);

        if (adaBukti) {
            ImageView img = new ImageView(ctx);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, Util.dp(ctx, 260));
            lp.topMargin = Util.dp(ctx, 8);
            img.setLayoutParams(lp);
            img.setContentDescription("Bukti transfer denda");
            Foto.tampil(img, p.dendaBukti, 40, 260);
            kotak.addView(img);
        }

        MaterialAlertDialogBuilder b = new MaterialAlertDialogBuilder(ctx)
                .setTitle("Denda " + Util.kode(p.id))
                .setView(kotak)
                .setNegativeButton("Tutup", null)
                .setPositiveButton(adaBukti ? "Denda diterima" : "Terima tunai", (d, w) -> {
                    if (db.lunaskanDenda(p.id, adaBukti ? "Transfer" : "Tunai")) {
                        Toast.makeText(ctx, "Denda " + Util.kode(p.id) + " lunas.", Toast.LENGTH_SHORT).show();
                    } else {
                        Toast.makeText(ctx, "Status denda sudah berubah.", Toast.LENGTH_SHORT).show();
                    }
                    segarkan.run();
                });
        if (adaBukti) {
            b.setNeutralButton("Bukti tidak sesuai", (d, w) -> {
                Toast.makeText(ctx, db.tolakBuktiDenda(p.id)
                                ? "Bukti ditolak. Pelanggan diminta mengunggah ulang."
                                : "Status denda sudah berubah.",
                        Toast.LENGTH_SHORT).show();
                segarkan.run();
            });
        }
        b.show();
    }

    /** Dialog dengan kolom alasan yang wajib diisi sebelum aksi dijalankan. */
    private static void dialogAlasan(Context ctx, String judul, String pesan, String hint,
                                     String tombol, Consumer<String> aksi) {
        LinearLayout kotak = new LinearLayout(ctx);
        kotak.setOrientation(LinearLayout.VERTICAL);
        int pad = Util.dp(ctx, 24);
        kotak.setPadding(pad, Util.dp(ctx, 8), pad, 0);

        TextView info = new TextView(ctx);
        info.setText(pesan);
        info.setTextSize(15);
        kotak.addView(info);

        EditText et = new EditText(ctx);
        et.setHint(hint);
        et.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE
                | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        kotak.addView(et);

        AlertDialog dialog = new MaterialAlertDialogBuilder(ctx)
                .setTitle(judul)
                .setView(kotak)
                .setNegativeButton("Batal", null)
                .setPositiveButton(tombol, null)
                .create();
        dialog.show();
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener((View v) -> {
            String alasan = et.getText().toString().trim();
            if (alasan.isEmpty()) {
                et.setError("Alasan wajib diisi");
                return;
            }
            dialog.dismiss();
            aksi.accept(alasan);
        });
    }
}
