package com.sewabayi.app;

import android.app.DatePickerDialog;
import android.content.Context;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.Calendar;

/** Dialog admin untuk mencatat tanggal pengembalian, kondisi barang, dan denda. */
public class PengembalianDialog {

    public static void tampil(Context ctx, Models.Penyewaan p, Runnable setelahSimpan) {
        View v = LayoutInflater.from(ctx).inflate(R.layout.dialog_pengembalian, null);
        DbHelper db = DbHelper.get(ctx);

        TextView info = v.findViewById(R.id.tvInfo);
        info.setText(Util.kode(p.id) + " · " + p.namaPelanggan + "\n"
                + p.barangRingkas + "\nJatuh tempo: " + Util.tgl(p.tglKembali));

        TextView tvDenda = v.findViewById(R.id.tvDenda);
        EditText etRusak = v.findViewById(R.id.etRusak);
        RadioGroup rg = v.findViewById(R.id.rgKondisi);
        final String[] tanggal = {Util.hariIni()};

        Runnable hitung = () -> {
            int telat = db.hitungDendaTelat(p.id, tanggal[0]);
            int rusak = angka(etRusak);
            int hariTelat = Math.max(0, Util.selisihHari(p.tglKembali, tanggal[0]));
            StringBuilder sb = new StringBuilder();
            sb.append("Denda keterlambatan: ").append(Util.rupiah(telat));
            if (hariTelat > 0) {
                sb.append(" (").append(hariTelat).append(" hari × ")
                        .append(Aturan.DENDA_TELAT_PERSEN).append("% tarif harian)");
            }
            sb.append("\nBiaya kerusakan: ").append(Util.rupiah(rusak));
            sb.append("\nTotal tagihan denda: ").append(Util.rupiah(telat + rusak));
            if (telat + rusak > 0) {
                sb.append("\nPelanggan membayarnya lewat transfer (kotak Tagihan denda di Riwayat).");
            }
            tvDenda.setText(sb.toString());
        };

        Button btnTanggal = v.findViewById(R.id.btnTanggal);
        btnTanggal.setText(Util.tgl(tanggal[0]));
        btnTanggal.setOnClickListener(x -> {
            Calendar c = Util.parse(tanggal[0]);
            new DatePickerDialog(ctx, (picker, y, m, d) -> {
                tanggal[0] = Util.iso(y, m, d);
                btnTanggal.setText(Util.tgl(tanggal[0]));
                hitung.run();
            }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH)).show();
        });

        rg.setOnCheckedChangeListener((group, id) ->
                v.findViewById(R.id.tilRusak).setVisibility(id == R.id.rbBaik ? View.GONE : View.VISIBLE));
        etRusak.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                hitung.run();
            }
        });
        hitung.run();

        new MaterialAlertDialogBuilder(ctx)
                .setTitle("Catat pengembalian")
                .setView(v)
                .setNegativeButton("Batal", null)
                .setPositiveButton("Simpan", (dialog, which) -> {
                    int pilih = rg.getCheckedRadioButtonId();
                    String kondisi = "Baik";
                    if (pilih == R.id.rbRingan) kondisi = "Rusak ringan";
                    if (pilih == R.id.rbBerat) kondisi = "Rusak berat";
                    int rusak = pilih == R.id.rbBaik ? 0 : angka(etRusak);

                    int denda = db.catatPengembalian(p.id, tanggal[0], kondisi, rusak);
                    if (denda < 0) {
                        Toast.makeText(ctx, "Pesanan ini sudah tidak berstatus Sedang disewa.",
                                Toast.LENGTH_LONG).show();
                    } else if (denda > 0) {
                        Toast.makeText(ctx, "Pengembalian dicatat. Tagihan denda " + Util.rupiah(denda) + " dikirim ke pelanggan.",
                                Toast.LENGTH_LONG).show();
                    } else {
                        Toast.makeText(ctx, "Pengembalian dicatat. Status: Selesai.", Toast.LENGTH_SHORT).show();
                    }
                    if (setelahSimpan != null) setelahSimpan.run();
                })
                .show();
    }

    private static int angka(EditText et) {
        try {
            return Math.max(0, Integer.parseInt(et.getText().toString().trim()));
        } catch (NumberFormatException e) {
            return 0;
        }
    }
}
