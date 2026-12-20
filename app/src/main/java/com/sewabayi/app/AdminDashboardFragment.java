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

import java.util.List;

public class AdminDashboardFragment extends Fragment {

    /** Jumlah maksimal kartu di daftar "Perlu tindakan". */
    private static final int BATAS_TINDAKAN = 5;

    private TextView tvMenunggu, tvDisewa, tvJatuhTempo, tvStokHabis, tvTindakanKosong;
    private RecyclerView rvTindakan;
    private PenyewaanAdapter adapterTindakan;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_dashboard, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        AdminActivity act = (AdminActivity) requireActivity();

        ((TextView) view.findViewById(R.id.tvSapaanAdmin)).setText("Panel admin · " + Session.nama(act));
        tvMenunggu = view.findViewById(R.id.tvMenunggu);
        tvDisewa = view.findViewById(R.id.tvDisewa);
        tvJatuhTempo = view.findViewById(R.id.tvJatuhTempo);
        tvStokHabis = view.findViewById(R.id.tvStokHabis);
        tvTindakanKosong = view.findViewById(R.id.tvTindakanKosong);

        view.findViewById(R.id.cardMenunggu).setOnClickListener(v -> {
            act.statusAwal = Util.MENUNGGU;
            act.pilih(R.id.nav_sewa);
        });
        view.findViewById(R.id.cardDisewa).setOnClickListener(v -> {
            act.statusAwal = Util.DISEWA;
            act.pilih(R.id.nav_sewa);
        });
        view.findViewById(R.id.cardJatuhTempo).setOnClickListener(v -> act.pilih(R.id.nav_kembali));
        view.findViewById(R.id.cardStokHabis).setOnClickListener(v -> act.pilih(R.id.nav_barang));
        view.findViewById(R.id.tvLihatSewa).setOnClickListener(v -> {
            act.statusAwal = null;
            act.pilih(R.id.nav_sewa);
        });
        view.findViewById(R.id.cardPelanggan).setOnClickListener(v ->
                startActivity(new Intent(act, PelangganListActivity.class)));

        // Daftar "Perlu tindakan": kartu penyewaan dengan tombol Setujui/Tolak/Serahkan/Catat pengembalian
        rvTindakan = view.findViewById(R.id.rvTindakan);
        rvTindakan.setLayoutManager(new LinearLayoutManager(act));
        adapterTindakan = new PenyewaanAdapter(PenyewaanAdapter.MODE_ADMIN_SEWA,
                (p, aksi) -> AksiPenyewaan.jalankan(requireContext(), p, aksi, this::muat));
        rvTindakan.setAdapter(adapterTindakan);

        view.findViewById(R.id.btnChatPelanggan).setOnClickListener(v -> startActivity(new Intent(act, AdminChatListActivity.class)));
        view.findViewById(R.id.btnSandiAdmin).setOnClickListener(v -> SandiDialog.gantiSendiri(act, null));
        view.findViewById(R.id.btnKeluarAdmin).setOnClickListener(v -> {
            Session.keluar(act);
            Intent i = new Intent(act, LoginActivity.class);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(i);
        });
    }

    @Override
    public void onResume() {
        super.onResume();
        muat();
    }

    private void muat() {
        if (!isAdded()) return;
        DbHelper db = DbHelper.get(requireContext());
        String hariIni = Util.hariIni();
        tvMenunggu.setText(String.valueOf(db.hitungStatus(Util.MENUNGGU)));
        tvDisewa.setText(String.valueOf(db.hitungStatus(Util.DISEWA)));
        tvJatuhTempo.setText(String.valueOf(db.hitungJatuhTempo(hariIni)));
        tvStokHabis.setText(String.valueOf(db.hitungStokHabis()));
        if (getActivity() instanceof AdminActivity) ((AdminActivity) getActivity()).periksaBadge();

        List<Models.Penyewaan> tindakan = db.perluTindakan(hariIni, BATAS_TINDAKAN);
        adapterTindakan.ganti(tindakan);
        rvTindakan.setVisibility(tindakan.isEmpty() ? View.GONE : View.VISIBLE);
        tvTindakanKosong.setVisibility(tindakan.isEmpty() ? View.VISIBLE : View.GONE);
    }
}
