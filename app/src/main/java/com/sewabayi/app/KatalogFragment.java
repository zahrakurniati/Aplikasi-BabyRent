package com.sewabayi.app;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.chip.ChipGroup;

import java.util.List;

public class KatalogFragment extends Fragment {

    private BarangAdapter adapter;
    private EditText etCari;
    private RecyclerView rv;
    private TextView tvKosong;
    private int kategoriIdx = 0; // 0 = semua

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_list, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        MainActivity act = (MainActivity) requireActivity();

        ((TextView) view.findViewById(R.id.tvTitle)).setText("Katalog barang");
        etCari = view.findViewById(R.id.etCari);
        etCari.setVisibility(View.VISIBLE);
        rv = view.findViewById(R.id.rvList);
        tvKosong = view.findViewById(R.id.tvKosong);
        tvKosong.setText("Barang tidak ditemukan.");

        // Chip kategori: "Semua" + daftar kategori
        String[] label = new String[Util.KATEGORI.length + 1];
        label[0] = "Semua";
        System.arraycopy(Util.KATEGORI, 0, label, 1, Util.KATEGORI.length);
        int awal = 0;
        if (act.kategoriAwal != null) {
            for (int i = 0; i < Util.KATEGORI.length; i++) {
                if (Util.KATEGORI[i].equals(act.kategoriAwal)) awal = i + 1;
            }
            act.kategoriAwal = null;
        }
        kategoriIdx = awal;
        view.findViewById(R.id.scrollChip).setVisibility(View.VISIBLE);
        ChipGroup chipGroup = view.findViewById(R.id.chipGroup);
        FilterChips.pasang(chipGroup, label, awal, idx -> {
            kategoriIdx = idx;
            muat();
        });

        rv.setLayoutManager(new LinearLayoutManager(act));
        adapter = new BarangAdapter(b -> {
            Intent i = new Intent(act, DetailBarangActivity.class);
            i.putExtra("id", b.id);
            startActivity(i);
        });
        rv.setAdapter(adapter);

        etCari.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                muat();
            }
        });
    }

    @Override
    public void onResume() {
        super.onResume();
        muat();
    }

    private void muat() {
        String kategori = kategoriIdx == 0 ? null : Util.KATEGORI[kategoriIdx - 1];
        List<Models.Barang> data = DbHelper.get(requireContext())
                .daftarBarang(etCari.getText().toString(), kategori);
        adapter.ganti(data);
        tvKosong.setVisibility(data.isEmpty() ? View.VISIBLE : View.GONE);
        rv.setVisibility(data.isEmpty() ? View.GONE : View.VISIBLE);
    }
}
