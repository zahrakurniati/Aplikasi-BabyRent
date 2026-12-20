package com.sewabayi.app;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.FileProvider;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.chip.ChipGroup;

import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.util.List;

public class AdminLaporanFragment extends Fragment {

    private static final String[] PERIODE = {"Hari ini", "Minggu ini", "Bulan ini", "Semua"};

    private PenyewaanAdapter adapter;
    private RecyclerView rv;
    private TextView tvKosong, tvLabel, tvNilai, tvSub;
    private int periodeIdx = 2; // default: bulan ini
    private List<Models.Penyewaan> dataSaatIni;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_list, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        view.findViewById(R.id.tvSubtitle).setVisibility(View.VISIBLE);
        ((TextView) view.findViewById(R.id.tvTitle)).setText("Laporan transaksi");
        rv = view.findViewById(R.id.rvList);
        tvKosong = view.findViewById(R.id.tvKosong);
        tvKosong.setText("Belum ada transaksi selesai pada periode ini.");

        view.findViewById(R.id.cardRingkasan).setVisibility(View.VISIBLE);
        tvLabel = view.findViewById(R.id.tvRingkasanLabel);
        tvNilai = view.findViewById(R.id.tvRingkasanNilai);
        tvSub = view.findViewById(R.id.tvRingkasanSub);

        view.findViewById(R.id.btnEkspor).setOnClickListener(v -> ekspor());

        view.findViewById(R.id.scrollChip).setVisibility(View.VISIBLE);
        ChipGroup chipGroup = view.findViewById(R.id.chipGroup);
        FilterChips.pasang(chipGroup, PERIODE, periodeIdx, idx -> {
            periodeIdx = idx;
            muat();
        });

        rv.setLayoutManager(new LinearLayoutManager(requireContext()));
        adapter = new PenyewaanAdapter(PenyewaanAdapter.MODE_LAPORAN, (p, aksi) -> {
        });
        rv.setAdapter(adapter);
    }

    @Override
    public void onResume() {
        super.onResume();
        muat();
    }

    /** Tanggal awal periode (yyyy-MM-dd), atau null untuk semua. */
    private String tanggalAwal() {
        String hariIni = Util.hariIni();
        if (periodeIdx == 0) return hariIni;
        if (periodeIdx == 1) return Util.tambahHari(hariIni, -6);
        if (periodeIdx == 2) return hariIni.substring(0, 8) + "01";
        return null;
    }

    private void muat() {
        List<Models.Penyewaan> data = DbHelper.get(requireContext()).laporanSelesai(tanggalAwal());
        dataSaatIni = data;
        int sewa = 0;
        int denda = 0;
        int dendaTertunggak = 0;
        for (Models.Penyewaan p : data) {
            sewa += p.total;
            denda += p.dendaTerbayar();
            if (p.dendaBelumLunas()) dendaTertunggak += p.denda;
        }

        tvLabel.setText("Total pendapatan · " + PERIODE[periodeIdx]);
        tvNilai.setText(Util.rupiah(sewa + denda));
        String sub = data.size() + " transaksi selesai · sewa " + Util.rupiah(sewa)
                + " · denda " + Util.rupiah(denda);
        if (dendaTertunggak > 0) sub += "\nDenda belum lunas: " + Util.rupiah(dendaTertunggak);
        tvSub.setText(sub);

        adapter.ganti(data);
        tvKosong.setVisibility(data.isEmpty() ? View.VISIBLE : View.GONE);
        rv.setVisibility(data.isEmpty() ? View.GONE : View.VISIBLE);
    }

    private static String csv(String teks) {
        if (teks == null) return "";
        return "\"" + teks.replace("\"", "\"\"") + "\"";
    }

    /** Menyimpan laporan periode terpilih sebagai CSV lalu membuka menu bagikan (email, WhatsApp, Drive, dll). */
    private void ekspor() {
        if (dataSaatIni == null || dataSaatIni.isEmpty()) {
            Toast.makeText(requireContext(), "Tidak ada transaksi untuk diekspor.", Toast.LENGTH_SHORT).show();
            return;
        }
        try {
            File dir = new File(requireContext().getCacheDir(), "laporan");
            if (!dir.exists() && !dir.mkdirs()) throw new java.io.IOException("Folder tidak bisa dibuat");
            File f = new File(dir, "laporan_BabyRent_" + Util.hariIni() + ".csv");
            try (Writer w = new OutputStreamWriter(new FileOutputStream(f), "UTF-8")) {
                w.write("\uFEFF"); // BOM agar Excel membaca UTF-8
                w.write("Kode,Pelanggan,Barang,Tanggal sewa,Jatuh tempo,Tanggal kembali,Total sewa,Denda,Status denda,Total dibayar\n");
                for (Models.Penyewaan p : dataSaatIni) {
                    w.write(csv(Util.kode(p.id)) + "," + csv(p.namaPelanggan) + "," + csv(p.barangRingkas) + ","
                            + p.tglSewa + "," + p.tglKembali + "," + p.tglKembaliAktual + ","
                            + p.total + "," + p.denda + "," + csv(p.denda > 0 ? p.dendaStatus : "") + ","
                            + (p.total + p.dendaTerbayar()) + "\n");
                }
            }
            Uri uri = FileProvider.getUriForFile(requireContext(),
                    requireContext().getPackageName() + ".fileprovider", f);
            Intent kirim = new Intent(Intent.ACTION_SEND);
            kirim.setType("text/csv");
            kirim.putExtra(Intent.EXTRA_STREAM, uri);
            kirim.putExtra(Intent.EXTRA_SUBJECT, "Laporan BabyRent · " + PERIODE[periodeIdx]);
            kirim.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(Intent.createChooser(kirim, "Bagikan laporan"));
        } catch (Exception e) {
            Toast.makeText(requireContext(), "Gagal membuat berkas laporan.", Toast.LENGTH_SHORT).show();
        }
    }
}
