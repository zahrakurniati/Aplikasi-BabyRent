package com.sewabayi.app;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;

import com.google.android.material.bottomnavigation.BottomNavigationView;

import java.util.List;

/** Cangkang aplikasi untuk pelanggan: navigasi bawah + fragment. */
public class MainActivity extends AppCompatActivity {

    /** Kategori yang dipilih dari Beranda; dibaca (lalu dikosongkan) oleh KatalogFragment. */
    public String kategoriAwal = null;

    private BottomNavigationView nav;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        Keranjang.muat(this, Session.userId(this));
        nav = findViewById(R.id.bottomNav);
        nav.inflateMenu(R.menu.menu_customer);
        nav.setOnItemSelectedListener(item -> {
            tampil(item.getItemId());
            return true;
        });
        if (savedInstanceState == null) {
            nav.setSelectedItemId(R.id.nav_beranda);
        }
        bukaDariIntent(getIntent());
    }

    @Override
    protected void onResume() {
        super.onResume();
        periksaNotifikasi(true);
    }

    /**
     * Memperbarui lencana di menu Riwayat bila ada status pesanan yang berubah.
     *
     * @param tampilPesan tampilkan pesan singkat (tidak dilakukan bila sedang membuka Riwayat)
     */
    public void periksaNotifikasi(boolean tampilPesan) {
        List<Models.Penyewaan> berubah = Notifikasi.belumDilihat(this);
        if (berubah.isEmpty()) {
            nav.removeBadge(R.id.nav_riwayat);
            return;
        }
        nav.getOrCreateBadge(R.id.nav_riwayat).setNumber(berubah.size());
        if (tampilPesan && nav.getSelectedItemId() != R.id.nav_riwayat) {
            Models.Penyewaan p = berubah.get(0);
            String keterangan = p.status;
            if (Util.SELESAI.equals(p.status) && p.denda > 0 && p.dendaStatus != null && !p.dendaStatus.isEmpty()) {
                keterangan = "Denda " + p.dendaStatus.toLowerCase();
            }
            String pesan = Util.kode(p.id) + ": " + keterangan;
            if (berubah.size() > 1) pesan += " (+" + (berubah.size() - 1) + " pesanan lain)";
            Toast.makeText(this, pesan, Toast.LENGTH_LONG).show();
        }
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        bukaDariIntent(intent);
    }

    private void bukaDariIntent(Intent intent) {
        if (intent != null && intent.getBooleanExtra("buka_pesanan", false)) {
            intent.removeExtra("buka_pesanan");
            pilih(R.id.nav_pesanan);
        }
    }

    private void tampil(int id) {
        Fragment f;
        if (id == R.id.nav_katalog) {
            f = new KatalogFragment();
        } else if (id == R.id.nav_pesanan) {
            f = new PesananFragment();
        } else if (id == R.id.nav_riwayat) {
            f = new RiwayatFragment();
        } else if (id == R.id.nav_profil) {
            f = new ProfilFragment();
        } else {
            f = new BerandaFragment();
        }
        getSupportFragmentManager().beginTransaction().replace(R.id.container, f).commit();
    }

    /** Dipanggil fragment untuk pindah tab. */
    public void pilih(int menuId) {
        nav.setSelectedItemId(menuId);
    }
}
