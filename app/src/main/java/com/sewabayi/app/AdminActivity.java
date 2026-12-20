package com.sewabayi.app;

import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

/** Cangkang aplikasi untuk admin: navigasi bawah + fragment. */
public class AdminActivity extends AppCompatActivity {

    /** Status yang dipilih dari Dashboard; dibaca (lalu dikosongkan) oleh AdminPenyewaanFragment. */
    public String statusAwal = null;

    private BottomNavigationView nav;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        nav = findViewById(R.id.bottomNav);
        nav.inflateMenu(R.menu.menu_admin);
        nav.setOnItemSelectedListener(item -> {
            tampil(item.getItemId());
            return true;
        });
        if (savedInstanceState == null) {
            nav.setSelectedItemId(R.id.nav_dashboard);
            // Sandi bawaan (admin123) diketahui siapa pun yang membaca README: minta diganti.
            if (DbHelper.get(this).masihSandiBawaan(Session.userId(this))) {
                new MaterialAlertDialogBuilder(this)
                        .setTitle("Ganti kata sandi bawaan")
                        .setMessage("Akun admin masih memakai kata sandi bawaan. Ganti sekarang agar data toko aman.")
                        .setNegativeButton("Nanti", null)
                        .setPositiveButton("Ganti sekarang", (d, w) -> SandiDialog.gantiSendiri(this, null))
                        .show();
            }
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        periksaBadge();
    }

    /** Lencana angka: pesanan menunggu + bukti denda yang perlu dicek di menu Sewa, penyewaan jatuh tempo di menu Kembali. */
    public void periksaBadge() {
        DbHelper db = DbHelper.get(this);
        pasangBadge(R.id.nav_sewa, db.hitungStatus(Util.MENUNGGU) + db.hitungDendaVerif());
        pasangBadge(R.id.nav_kembali, db.hitungJatuhTempo(Util.hariIni()));
    }

    private void pasangBadge(int id, int jumlah) {
        if (jumlah > 0) {
            nav.getOrCreateBadge(id).setNumber(jumlah);
        } else {
            nav.removeBadge(id);
        }
    }

    private void tampil(int id) {
        Fragment f;
        if (id == R.id.nav_barang) {
            f = new AdminBarangFragment();
        } else if (id == R.id.nav_sewa) {
            f = new AdminPenyewaanFragment();
        } else if (id == R.id.nav_kembali) {
            f = new AdminPengembalianFragment();
        } else if (id == R.id.nav_laporan) {
            f = new AdminLaporanFragment();
        } else {
            f = new AdminDashboardFragment();
        }
        getSupportFragmentManager().beginTransaction().replace(R.id.container, f).commit();
        periksaBadge();
    }

    public void pilih(int menuId) {
        nav.setSelectedItemId(menuId);
    }
}
