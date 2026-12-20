package com.sewabayi.app;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

public class PesananFragment extends Fragment {

    private RecyclerView rvKeranjang;
    private TextView tvRentang, tvKosong, tvTotal;
    private LinearLayout llRincian;
    private TextView tvDp, tvSisa;
    private View cardRincian, cardBayar, btnAjukan;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_pesanan, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        MainActivity act = (MainActivity) requireActivity();

        rvKeranjang = view.findViewById(R.id.rvKeranjang);
        tvRentang = view.findViewById(R.id.tvRentang);
        tvKosong = view.findViewById(R.id.tvKosong);
        tvTotal = view.findViewById(R.id.tvTotal);
        llRincian = view.findViewById(R.id.llRincian);
        cardRincian = view.findViewById(R.id.cardRincian);
        cardBayar = view.findViewById(R.id.cardBayar);
        tvDp = view.findViewById(R.id.tvDp);
        tvSisa = view.findViewById(R.id.tvSisa);
        ((TextView) view.findViewById(R.id.tvBank)).setText("Bank " + Util.BANK);
        ((TextView) view.findViewById(R.id.tvNoRek)).setText(Util.NO_REK);
        ((TextView) view.findViewById(R.id.tvAtasNama)).setText("a.n. " + Util.ATAS_NAMA);
        view.findViewById(R.id.btnSalin).setOnClickListener(v -> {
            android.content.ClipboardManager cm = (android.content.ClipboardManager)
                    act.getSystemService(android.content.Context.CLIPBOARD_SERVICE);
            if (cm != null) {
                cm.setPrimaryClip(android.content.ClipData.newPlainText("Nomor rekening", Util.NO_REK));
                Toast.makeText(act, "Nomor rekening disalin.", Toast.LENGTH_SHORT).show();
            }
        });
        btnAjukan = view.findViewById(R.id.btnAjukan);

        rvKeranjang.setLayoutManager(new LinearLayoutManager(act));
        rvKeranjang.setAdapter(new KeranjangAdapter(Keranjang.items(), item -> {
            Keranjang.hapus(item);
            segarkan();
        }));

        view.findViewById(R.id.btnTambahLain).setOnClickListener(v -> {
            act.kategoriAwal = null;
            act.pilih(R.id.nav_katalog);
        });

        btnAjukan.setOnClickListener(v -> {
            if (Keranjang.items().isEmpty()) return;
            long pelangganId = Session.pelangganId(act);
            int total = Keranjang.total();
            DbHelper db = DbHelper.get(act);
            String error = db.cekKetersediaan(Keranjang.items(), 0);
            if (error != null) {
                new com.google.android.material.dialog.MaterialAlertDialogBuilder(act)
                        .setTitle("Pesanan belum bisa diajukan")
                        .setMessage(error + "\n\nUbah tanggal/jumlah atau hapus item tersebut dari pesanan.")
                        .setPositiveButton("Mengerti", null)
                        .show();
                return;
            }
            long sewaId = db.buatPesanan(pelangganId, Keranjang.items());
            Notifikasi.catat(act, sewaId, Util.MENUNGGU);
            Keranjang.kosongkan();
            segarkan();
            PembayaranDialog.tampil(act, total, () -> act.pilih(R.id.nav_riwayat));
        });
    }

    @Override
    public void onResume() {
        super.onResume();
        segarkan();
    }

    private void segarkan() {
        List<Models.CartItem> items = Keranjang.items();
        boolean kosong = items.isEmpty();

        rvKeranjang.getAdapter().notifyDataSetChanged();
        tvKosong.setVisibility(kosong ? View.VISIBLE : View.GONE);
        cardRincian.setVisibility(kosong ? View.GONE : View.VISIBLE);
        cardBayar.setVisibility(kosong ? View.GONE : View.VISIBLE);
        btnAjukan.setVisibility(kosong ? View.GONE : View.VISIBLE);

        if (kosong) {
            tvRentang.setText("");
            llRincian.removeAllViews();
            return;
        }

        String awal = null;
        String akhir = null;
        for (Models.CartItem i : items) {
            if (awal == null || i.tglMulai.compareTo(awal) < 0) awal = i.tglMulai;
            if (akhir == null || i.tglKembali().compareTo(akhir) > 0) akhir = i.tglKembali();
        }
        tvRentang.setText(Util.rentang(awal, akhir) + " · " + Util.selisihHari(awal, akhir) + " hari");

        llRincian.removeAllViews();
        for (Models.CartItem i : items) {
            llRincian.addView(barisRincian(i.barang.nama, Util.rupiah(i.subtotal())));
        }
        int total = Keranjang.total();
        tvTotal.setText(Util.rupiah(total));
        tvDp.setText(Util.rupiah(total / 2));
        tvSisa.setText(Util.rupiah(total - total / 2));
    }

    private View barisRincian(String kiri, String kanan) {
        LinearLayout baris = new LinearLayout(requireContext());
        baris.setOrientation(LinearLayout.HORIZONTAL);
        baris.setPadding(0, Util.dp(requireContext(), 4), 0, Util.dp(requireContext(), 4));

        TextView a = new TextView(requireContext());
        a.setText(kiri);
        a.setTextSize(15);
        a.setTextColor(ContextCompat.getColor(requireContext(), R.color.muted));
        a.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView b = new TextView(requireContext());
        b.setText(kanan);
        b.setTextSize(15);
        b.setTextColor(ContextCompat.getColor(requireContext(), R.color.ink));

        baris.addView(a);
        baris.addView(b);
        return baris;
    }
}
