package com.sewabayi.app;

import android.app.DatePickerDialog;
import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import java.util.Calendar;

/** Detail barang + pengaturan tanggal, lama sewa, dan jumlah unit. */
public class DetailBarangActivity extends AppCompatActivity {

    private Models.Barang barang;
    private String tglMulai = Util.hariIni();
    private int hari = 1;
    private int jumlah = 1;
    private int maksJumlah; // unit bebas pada tanggal terpilih dikurangi yang sudah ada di keranjang
    private String teksTambah = "Tambah ke pesanan";

    private TextView tvHari, tvJumlah, tvKembali, tvRumus, tvTotal, tvStok;
    private Button btnTanggal, btnTambah;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_detail);

        barang = DbHelper.get(this).barangById(getIntent().getLongExtra("id", 0));
        if (barang == null || !barang.aktif) {
            Toast.makeText(this, "Barang tidak ditemukan.", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        Foto.tampil((ImageView) findViewById(R.id.imgFoto), barang.foto, 74, 196);
        ((TextView) findViewById(R.id.tvKategori)).setText(barang.kategori);
        ((TextView) findViewById(R.id.tvNama)).setText(barang.nama);
        ((TextView) findViewById(R.id.tvHarga)).setText(Util.rupiah(barang.harga) + " / hari");
        tvStok = findViewById(R.id.tvStok);

        tvHari = findViewById(R.id.tvHari);
        tvJumlah = findViewById(R.id.tvJumlah);
        tvKembali = findViewById(R.id.tvKembali);
        tvRumus = findViewById(R.id.tvRumus);
        tvTotal = findViewById(R.id.tvTotal);
        btnTanggal = findViewById(R.id.btnTanggal);
        btnTambah = findViewById(R.id.btnTambah);
        teksTambah = btnTambah.getText().toString();

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        btnTanggal.setOnClickListener(v -> {
            Calendar c = Util.parse(tglMulai);
            DatePickerDialog dialog = new DatePickerDialog(this, (picker, y, m, d) -> {
                tglMulai = Util.iso(y, m, d);
                perbarui();
            }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH));
            dialog.getDatePicker().setMinDate(System.currentTimeMillis() - 1000);
            dialog.show();
        });

        findViewById(R.id.btnHariMin).setOnClickListener(v -> {
            if (hari > 1) {
                hari--;
                perbarui();
            }
        });
        findViewById(R.id.btnHariPlus).setOnClickListener(v -> {
            if (hari < 60) {
                hari++;
                perbarui();
            }
        });
        findViewById(R.id.btnJmlMin).setOnClickListener(v -> {
            if (jumlah > 1) {
                jumlah--;
                perbarui();
            }
        });
        findViewById(R.id.btnJmlPlus).setOnClickListener(v -> {
            if (jumlah < maksJumlah) {
                jumlah++;
                perbarui();
            } else {
                Toast.makeText(this, "Unit yang tersedia pada tanggal ini hanya " + maksJumlah
                        + " (termasuk yang sudah ada di pesanan Anda).", Toast.LENGTH_SHORT).show();
            }
        });

        btnTambah.setOnClickListener(v -> {
            Models.CartItem item = new Models.CartItem();
            item.barang = barang;
            item.tglMulai = tglMulai;
            item.hari = hari;
            item.jumlah = jumlah;
            Keranjang.tambah(item);

            Toast.makeText(this, "Ditambahkan ke pesanan.", Toast.LENGTH_SHORT).show();
            Intent i = new Intent(this, MainActivity.class);
            i.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            i.putExtra("buka_pesanan", true);
            startActivity(i);
            finish();
        });

        perbarui();
    }

    private void perbarui() {
        String kembali = Util.tambahHari(tglMulai, hari);
        int bebas = DbHelper.get(this).tersedia(barang.id, tglMulai, kembali);
        int sudahDiKeranjang = Keranjang.jumlahBarang(barang.id, tglMulai, kembali);
        maksJumlah = Math.max(0, bebas - sudahDiKeranjang);
        if (jumlah > maksJumlah) jumlah = Math.max(1, maksJumlah);
        Util.gayaTersedia(tvStok, bebas);
        if (bebas <= 0) {
            btnTambah.setEnabled(false);
            btnTambah.setText("Tidak tersedia pada tanggal ini");
        } else if (maksJumlah <= 0) {
            btnTambah.setEnabled(false);
            btnTambah.setText("Semua unit sudah di pesanan");
        } else {
            btnTambah.setEnabled(true);
            btnTambah.setText(teksTambah);
        }

        btnTanggal.setText(Util.tgl(tglMulai));
        tvHari.setText(hari + " hari");
        tvJumlah.setText(String.valueOf(jumlah));
        tvKembali.setText(Util.tgl(kembali));
        tvRumus.setText(Util.rupiah(barang.harga) + " × " + hari + " hari × " + jumlah + " unit");
        tvTotal.setText(Util.rupiah(barang.harga * hari * jumlah));
    }
}
