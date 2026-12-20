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

import java.util.Collections;
import java.util.List;

public class AdminPengembalianFragment extends Fragment {

    private PenyewaanAdapter adapter;
    private RecyclerView rv;
    private TextView tvKosong;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_list, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        view.findViewById(R.id.tvSubtitle).setVisibility(View.VISIBLE);
        ((TextView) view.findViewById(R.id.tvTitle)).setText("Catat pengembalian");
        rv = view.findViewById(R.id.rvList);
        tvKosong = view.findViewById(R.id.tvKosong);
        tvKosong.setText("Tidak ada barang yang sedang disewa.");

        rv.setLayoutManager(new LinearLayoutManager(requireContext()));
        adapter = new PenyewaanAdapter(PenyewaanAdapter.MODE_ADMIN_KEMBALI, (p, aksi) ->
                PengembalianDialog.tampil(requireContext(), p, this::muat));
        rv.setAdapter(adapter);
    }

    @Override
    public void onResume() {
        super.onResume();
        muat();
    }

    private void muat() {
        if (!isAdded()) return;
        List<Models.Penyewaan> data = DbHelper.get(requireContext()).daftarPenyewaan(null, Util.DISEWA);
        // Yang paling dekat jatuh tempo ditampilkan paling atas
        Collections.sort(data, (a, b) -> a.tglKembali.compareTo(b.tglKembali));
        adapter.ganti(data);
        tvKosong.setVisibility(data.isEmpty() ? View.VISIBLE : View.GONE);
        rv.setVisibility(data.isEmpty() ? View.GONE : View.VISIBLE);
    }
}
