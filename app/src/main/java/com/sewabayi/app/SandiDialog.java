package com.sewabayi.app;

import android.content.Context;
import android.text.InputType;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

/** Dialog ganti kata sandi (pengguna sendiri) dan reset kata sandi pelanggan (oleh admin). */
public class SandiDialog {

    private static EditText isian(Context c, String hint) {
        EditText e = new EditText(c);
        e.setHint(hint);
        e.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        return e;
    }

    private static LinearLayout kotak(Context c) {
        LinearLayout k = new LinearLayout(c);
        k.setOrientation(LinearLayout.VERTICAL);
        int pad = Util.dp(c, 24);
        k.setPadding(pad, Util.dp(c, 8), pad, 0);
        return k;
    }

    /** Pengguna mengganti kata sandinya sendiri (harus memasukkan sandi lama). */
    public static void gantiSendiri(Context ctx, Runnable setelahBerhasil) {
        LinearLayout k = kotak(ctx);
        EditText lama = isian(ctx, "Kata sandi lama");
        EditText baru = isian(ctx, "Kata sandi baru (min. 6 karakter)");
        EditText ulang = isian(ctx, "Ulangi kata sandi baru");
        k.addView(lama);
        k.addView(baru);
        k.addView(ulang);

        AlertDialog d = new MaterialAlertDialogBuilder(ctx)
                .setTitle("Ganti kata sandi")
                .setView(k)
                .setNegativeButton("Batal", null)
                .setPositiveButton("Simpan", null)
                .create();
        d.show();
        d.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener((View v) -> {
            String b = baru.getText().toString();
            if (b.length() < 6) {
                baru.setError("Minimal 6 karakter");
                return;
            }
            if (!b.equals(ulang.getText().toString())) {
                ulang.setError("Tidak sama dengan kata sandi baru");
                return;
            }
            if (!DbHelper.get(ctx).gantiSandi(Session.userId(ctx), lama.getText().toString(), b)) {
                lama.setError("Kata sandi lama salah");
                return;
            }
            d.dismiss();
            Toast.makeText(ctx, "Kata sandi diganti.", Toast.LENGTH_SHORT).show();
            if (setelahBerhasil != null) setelahBerhasil.run();
        });
    }

    /** Admin mengatur ulang kata sandi pelanggan yang lupa; sandi sementara diberikan langsung ke pelanggan. */
    public static void resetOlehAdmin(Context ctx, Models.Pelanggan p) {
        LinearLayout k = kotak(ctx);
        TextView info = new TextView(ctx);
        info.setText(p.nama + " (" + p.email + ")\n\nBuat kata sandi sementara lalu sampaikan ke pelanggan. "
                + "Pelanggan sebaiknya menggantinya lewat menu Profil.");
        info.setTextSize(14);
        k.addView(info);
        EditText baru = isian(ctx, "Kata sandi sementara (min. 6 karakter)");
        k.addView(baru);

        AlertDialog d = new MaterialAlertDialogBuilder(ctx)
                .setTitle("Atur ulang kata sandi")
                .setView(k)
                .setNegativeButton("Batal", null)
                .setPositiveButton("Atur ulang", null)
                .create();
        d.show();
        d.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener((View v) -> {
            String b = baru.getText().toString();
            if (b.length() < 6) {
                baru.setError("Minimal 6 karakter");
                return;
            }
            DbHelper.get(ctx).resetSandi(p.userId, b);
            d.dismiss();
            Toast.makeText(ctx, "Kata sandi " + p.nama + " diatur ulang.", Toast.LENGTH_LONG).show();
        });
    }
}
