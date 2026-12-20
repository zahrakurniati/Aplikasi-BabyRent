package com.sewabayi.app;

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

import com.google.android.material.chip.ChipGroup;

import java.util.List;

public class AdminPenyewaanFragment extends Fragment {

    private PenyewaanAdapter adapter;
    private RecyclerView rv;
    private TextView tvKosong;
    private int statusIdx = 0;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_list, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        AdminActivity act = (AdminActivity) requireActivity();

        view.findViewById(R.id.tvSubtitle).setVisibility(View.VISIBLE);
        ((TextView) view.findViewById(R.id.tvTitle)).setText("Data penyewaan");
        rv = view.findViewById(R.id.rvList);
        tvKosong = view.findViewById(R.id.tvKosong);
        tvKosong.setText("Belum ada penyewaan.");

        // Filter awal dari Dashboard (mis. "Menunggu konfirmasi")
        int awal = 0;
        if (act.statusAwal != null) {
            for (int i = 0; i < Util.STATUS_FILTER.length; i++) {
                if (act.statusAwal.equals(Util.STATUS_FILTER[i])) awal = i;
            }
            act.statusAwal = null;
        }
        statusIdx = awal;

        view.findViewById(R.id.scrollChip).setVisibility(View.VISIBLE);
        ChipGroup chipGroup = view.findViewById(R.id.chipGroup);
        FilterChips.pasang(chipGroup, Util.STATUS_LABEL, awal, idx -> {
            statusIdx = idx;
            muat();
        });

        rv.setLayoutManager(new LinearLayoutManager(act));
        adapter = new PenyewaanAdapter(PenyewaanAdapter.MODE_ADMIN_SEWA, this::aksi);
        rv.setAdapter(adapter);
    }

    @Override
    public void onResume() {
        super.onResume();
        muat();
    }

    private void aksi(Models.Penyewaan p, String aksi) {
        AksiPenyewaan.jalankan(requireContext(), p, aksi, this::muat);
    }

    private void muat() {
        if (!isAdded()) return;
        List<Models.Penyewaan> data = DbHelper.get(requireContext())
                .daftarPenyewaan(null, Util.STATUS_FILTER[statusIdx]);
        adapter.ganti(data);
        if (getActivity() instanceof AdminActivity) ((AdminActivity) getActivity()).periksaBadge();
        tvKosong.setVisibility(data.isEmpty() ? View.VISIBLE : View.GONE);
        rv.setVisibility(data.isEmpty() ? View.GONE : View.VISIBLE);
    }
}
