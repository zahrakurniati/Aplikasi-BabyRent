package com.sewabayi.app;

import android.os.Bundle;
import android.widget.Toast;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.chip.ChipGroup;

import java.util.List;

public class RiwayatFragment extends Fragment {

    private PenyewaanAdapter adapter;
    private RecyclerView rv;
    private TextView tvKosong;
    private int statusIdx = 0;
    private long sewaUntukBukti = 0;
    private boolean buktiUntukDenda = false;

    private final ActivityResultLauncher<String> pilihBukti =
            registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
                if (uri == null || sewaUntukBukti == 0 || !isAdded()) return;
                String path = Foto.simpan(requireContext(), uri, "bukti");
                if (path == null) {
                    Toast.makeText(requireContext(), "Foto tidak bisa dibaca. Coba foto lain.",
                            Toast.LENGTH_SHORT).show();
                    return;
                }
                DbHelper db = DbHelper.get(requireContext());
                if (buktiUntukDenda) {
                    if (db.simpanBuktiDenda(sewaUntukBukti, path)) {
                        Toast.makeText(requireContext(), "Bukti transfer denda terkirim. Menunggu dicek admin.",
                                Toast.LENGTH_LONG).show();
                    } else {
                        Foto.hapus(path);
                        Toast.makeText(requireContext(), "Denda ini sudah tidak bisa dibayar (mungkin sudah lunas).",
                                Toast.LENGTH_LONG).show();
                    }
                } else if (db.simpanBukti(sewaUntukBukti, path)) {
                    Toast.makeText(requireContext(), "Bukti transfer terkirim. Menunggu konfirmasi admin.",
                            Toast.LENGTH_LONG).show();
                } else {
                    Foto.hapus(path);
                    Toast.makeText(requireContext(), "Pesanan ini sudah tidak menunggu pembayaran.",
                            Toast.LENGTH_SHORT).show();
                }
                muat();
            });

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_list, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        ((TextView) view.findViewById(R.id.tvTitle)).setText("Riwayat penyewaan");
        rv = view.findViewById(R.id.rvList);
        tvKosong = view.findViewById(R.id.tvKosong);
        tvKosong.setText("Belum ada penyewaan.");

        view.findViewById(R.id.scrollChip).setVisibility(View.VISIBLE);
        ChipGroup chipGroup = view.findViewById(R.id.chipGroup);
        FilterChips.pasang(chipGroup, Util.STATUS_LABEL, 0, idx -> {
            statusIdx = idx;
            muat();
        });

        rv.setLayoutManager(new LinearLayoutManager(requireContext()));
        adapter = new PenyewaanAdapter(PenyewaanAdapter.MODE_PELANGGAN, (p, aksi) -> {
            if (PenyewaanAdapter.AKSI_BAYAR.equals(aksi)) {
                PembayaranDialog.tampil(requireContext(), p.total, null, () -> {
                    sewaUntukBukti = p.id;
                    buktiUntukDenda = false;
                    pilihBukti.launch("image/*");
                });
            } else if (PenyewaanAdapter.AKSI_BAYAR_DENDA.equals(aksi)) {
                PembayaranDialog.tampilDenda(requireContext(), p, () -> {
                    sewaUntukBukti = p.id;
                    buktiUntukDenda = true;
                    pilihBukti.launch("image/*");
                });
            } else if (PenyewaanAdapter.AKSI_BATAL.equals(aksi)) {
                AksiPenyewaan.jalankan(requireContext(), p, aksi, this::muat);
            }
        });
        rv.setAdapter(adapter);
    }

    @Override
    public void onResume() {
        super.onResume();
        muat();
        Notifikasi.tandaiDilihat(requireContext());
        if (getActivity() instanceof MainActivity) {
            ((MainActivity) getActivity()).periksaNotifikasi(false);
        }
    }

    private void muat() {
        if (!isAdded()) return;
        List<Models.Penyewaan> data = DbHelper.get(requireContext()).daftarPenyewaan(
                Session.pelangganId(requireContext()), Util.STATUS_FILTER[statusIdx]);
        adapter.ganti(data);
        tvKosong.setVisibility(data.isEmpty() ? View.VISIBLE : View.GONE);
        rv.setVisibility(data.isEmpty() ? View.GONE : View.VISIBLE);
    }
}
