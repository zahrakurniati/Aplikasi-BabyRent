package com.sewabayi.app;

import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

/** Form admin untuk menambah, mengubah, atau menghapus barang. */
public class BarangFormActivity extends AppCompatActivity {

    private long barangId = 0;
    private String fotoAsli;     // foto yang tersimpan di database
    private String fotoSaatIni;  // foto yang sedang dipilih di form
    private boolean tersimpan = false;
    private boolean aktif = true;
    private ImageView imgFoto;
    private View btnHapusFoto;

    private final ActivityResultLauncher<String> pilihFoto =
            registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
                if (uri == null) return;
                String path = Foto.simpan(this, uri);
                if (path == null) {
                    Toast.makeText(this, "Foto tidak bisa dibaca. Coba foto lain.", Toast.LENGTH_SHORT).show();
                    return;
                }
                buangFotoSementara();
                fotoSaatIni = path;
                segarkanFoto();
            });

    /** Hapus foto yang baru dipilih tapi belum disimpan ke database. */
    private void buangFotoSementara() {
        if (fotoSaatIni != null && !fotoSaatIni.equals(fotoAsli)) Foto.hapus(fotoSaatIni);
    }

    private void segarkanFoto() {
        Foto.tampil(imgFoto, fotoSaatIni, 60, 180);
        btnHapusFoto.setVisibility(fotoSaatIni != null ? View.VISIBLE : View.GONE);
    }

    @Override
    protected void onDestroy() {
        if (!tersimpan && !isChangingConfigurations()) buangFotoSementara();
        super.onDestroy();
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_barang_form);

        EditText etNama = findViewById(R.id.etNama);
        EditText etHarga = findViewById(R.id.etHarga);
        EditText etStok = findViewById(R.id.etStok);
        Spinner spKategori = findViewById(R.id.spKategori);
        TextView tvTitle = findViewById(R.id.tvTitle);
        imgFoto = findViewById(R.id.imgFoto);
        btnHapusFoto = findViewById(R.id.btnHapusFoto);
        findViewById(R.id.btnPilihFoto).setOnClickListener(v -> pilihFoto.launch("image/*"));
        btnHapusFoto.setOnClickListener(v -> {
            buangFotoSementara();
            fotoSaatIni = null;
            segarkanFoto();
        });

        spKategori.setAdapter(new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_dropdown_item, Util.KATEGORI));

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        barangId = getIntent().getLongExtra("id", 0);
        if (barangId > 0) {
            Models.Barang b = DbHelper.get(this).barangById(barangId);
            if (b == null) {
                finish();
                return;
            }
            tvTitle.setText("Ubah barang");
            aktif = b.aktif;
            fotoAsli = b.foto;
            fotoSaatIni = b.foto;
            etNama.setText(b.nama);
            etHarga.setText(String.valueOf(b.harga));
            etStok.setText(String.valueOf(b.stok));
            for (int i = 0; i < Util.KATEGORI.length; i++) {
                if (Util.KATEGORI[i].equals(b.kategori)) spKategori.setSelection(i);
            }
            findViewById(R.id.btnHapus).setVisibility(android.view.View.VISIBLE);
            if (!aktif) {
                // Barang diarsipkan: tawarkan mengaktifkan kembali.
                Button btnAktif = findViewById(R.id.btnAktifkan);
                btnAktif.setVisibility(View.VISIBLE);
                btnAktif.setOnClickListener(v -> {
                    DbHelper.get(this).setAktif(barangId, true);
                    Toast.makeText(this, "Barang diaktifkan kembali.", Toast.LENGTH_SHORT).show();
                    finish();
                });
            }
        }
        segarkanFoto();

        findViewById(R.id.btnSimpan).setOnClickListener(v -> {
            String nama = etNama.getText().toString().trim();
            String hargaStr = etHarga.getText().toString().trim();
            String stokStr = etStok.getText().toString().trim();
            if (nama.isEmpty() || hargaStr.isEmpty() || stokStr.isEmpty()) {
                Toast.makeText(this, "Lengkapi nama, harga, dan stok.", Toast.LENGTH_SHORT).show();
                return;
            }
            int harga;
            int stok;
            try {
                harga = Integer.parseInt(hargaStr);
                stok = Integer.parseInt(stokStr);
            } catch (NumberFormatException e) {
                Toast.makeText(this, "Harga dan stok harus berupa angka.", Toast.LENGTH_SHORT).show();
                return;
            }
            if (harga <= 0 || stok < 0) {
                Toast.makeText(this, "Harga harus lebih dari 0 dan stok tidak boleh negatif.", Toast.LENGTH_SHORT).show();
                return;
            }

            Models.Barang b = new Models.Barang();
            b.id = barangId;
            b.nama = nama;
            b.kategori = Util.KATEGORI[spKategori.getSelectedItemPosition()];
            b.harga = harga;
            b.stok = stok;
            b.foto = fotoSaatIni;
            DbHelper.get(this).simpanBarang(b);
            tersimpan = true;
            if (fotoAsli != null && !fotoAsli.equals(fotoSaatIni)) Foto.hapus(fotoAsli);
            Toast.makeText(this, "Barang disimpan.", Toast.LENGTH_SHORT).show();
            finish();
        });

        findViewById(R.id.btnHapus).setOnClickListener(v ->
                new MaterialAlertDialogBuilder(this)
                        .setTitle("Hapus barang?")
                        .setMessage("Barang yang belum pernah disewa dihapus permanen. Barang yang sudah punya riwayat "
                                + "penyewaan diarsipkan (tidak tampil di katalog, riwayat & laporan tetap utuh).")
                        .setNegativeButton("Batal", null)
                        .setPositiveButton("Hapus", (d, w) -> {
                            if (DbHelper.get(this).hapusBarang(barangId)) {
                                tersimpan = true;
                                Foto.hapus(fotoAsli);
                                buangFotoSementara();
                                Toast.makeText(this, "Barang dihapus.", Toast.LENGTH_SHORT).show();
                            } else {
                                Toast.makeText(this, "Barang punya riwayat sewa, jadi diarsipkan.",
                                        Toast.LENGTH_LONG).show();
                            }
                            finish();
                        })
                        .show());
    }
}
