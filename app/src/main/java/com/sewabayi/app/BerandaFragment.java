package com.sewabayi.app;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;

import java.util.ArrayList;
import java.util.List;

public class BerandaFragment extends Fragment {

    private BarangAdapter adapter;
    private View cardAktif;
    private TextView tvAktifLabel, tvAktifNama, tvAktifTanggal, tvAktifSisa;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_beranda, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        MainActivity act = (MainActivity) requireActivity();

        String nama = Session.nama(act);
        String depan = nama.contains(" ") ? nama.substring(0, nama.indexOf(' ')) : nama;
        ((TextView) view.findViewById(R.id.tvSapaan)).setText("Halo, " + depan);
        ((TextView) view.findViewById(R.id.tvInisial)).setText(Util.inisial(nama));

        View.OnClickListener keKatalog = v -> {
            act.kategoriAwal = null;
            act.pilih(R.id.nav_katalog);
        };
        view.findViewById(R.id.tvCariPintas).setOnClickListener(keKatalog);
        view.findViewById(R.id.tvLihatSemua).setOnClickListener(keKatalog);

        ChipGroup chips = view.findViewById(R.id.chipKategori);
        for (String kategori : Util.KATEGORI) {
            Chip chip = new Chip(act);
            chip.setText(kategori);
            chip.setOnClickListener(v -> {
                act.kategoriAwal = kategori;
                act.pilih(R.id.nav_katalog);
            });
            chips.addView(chip);
        }

        cardAktif = view.findViewById(R.id.cardAktif);
        tvAktifLabel = view.findViewById(R.id.tvAktifLabel);
        tvAktifNama = view.findViewById(R.id.tvAktifNama);
        tvAktifTanggal = view.findViewById(R.id.tvAktifTanggal);
        tvAktifSisa = view.findViewById(R.id.tvAktifSisa);
        cardAktif.setOnClickListener(v -> act.pilih(R.id.nav_riwayat));

        RecyclerView rv = view.findViewById(R.id.rvBarang);
        rv.setLayoutManager(new LinearLayoutManager(act));
        adapter = new BarangAdapter(b -> {
            Intent i = new Intent(act, DetailBarangActivity.class);
            i.putExtra("id", b.id);
            startActivity(i);
        });
        rv.setAdapter(adapter);
    }

    @Override
    public void onResume() {
        super.onResume();
        DbHelper db = DbHelper.get(requireContext());

        // Penyewaan aktif milik pelanggan
        List<Models.Penyewaan> aktif = db.daftarPenyewaan(Session.pelangganId(requireContext()), Util.DISEWA);
        if (aktif.isEmpty()) {
            cardAktif.setVisibility(View.GONE);
        } else {
            Models.Penyewaan p = aktif.get(0);
            cardAktif.setVisibility(View.VISIBLE);
            tvAktifLabel.setText("Penyewaan aktif · " + Util.kode(p.id));
            tvAktifNama.setText(p.barangRingkas);
            tvAktifTanggal.setText("Kembali " + Util.tgl(p.tglKembali));
            int sisa = Util.selisihHari(Util.hariIni(), p.tglKembali);
            if (sisa > 0) {
                tvAktifSisa.setText(sisa + " hari lagi");
            } else if (sisa == 0) {
                tvAktifSisa.setText("Jatuh tempo hari ini");
            } else {
                tvAktifSisa.setText("Terlambat " + (-sisa) + " hari");
            }
        }

        // Barang yang masih tersedia (maksimal 4)
        List<Models.Barang> tersedia = new ArrayList<>();
        for (Models.Barang b : db.daftarBarang(null, null)) {
            if (b.tersedia > 0 && tersedia.size() < 4) tersedia.add(b);
        }
        adapter.ganti(tersedia);
    }
}
