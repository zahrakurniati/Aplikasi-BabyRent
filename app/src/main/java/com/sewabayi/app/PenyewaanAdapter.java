package com.sewabayi.app;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;

import java.util.ArrayList;
import java.util.List;

public class PenyewaanAdapter extends RecyclerView.Adapter<PenyewaanAdapter.VH> {

    public static final int MODE_PELANGGAN = 0;
    public static final int MODE_ADMIN_SEWA = 1;
    public static final int MODE_ADMIN_KEMBALI = 2;
    public static final int MODE_LAPORAN = 3;

    public static final String AKSI_TOLAK = "tolak";
    public static final String AKSI_SETUJUI = "setujui";
    public static final String AKSI_SERAHKAN = "serahkan";
    public static final String AKSI_KEMBALI = "kembali";
    public static final String AKSI_BAYAR = "bayar";
    public static final String AKSI_BATAL = "batal";
    public static final String AKSI_BAYAR_DENDA = "bayar_denda";   // pelanggan: transfer denda + unggah bukti
    public static final String AKSI_VERIF_DENDA = "verif_denda";   // admin: periksa / terima pembayaran denda

    public interface Listener {
        void onAksi(Models.Penyewaan p, String aksi);
    }

    private final List<Models.Penyewaan> data = new ArrayList<>();
    private final int mode;
    private final Listener listener;

    public PenyewaanAdapter(int mode, Listener listener) {
        this.mode = mode;
        this.listener = listener;
    }

    public void ganti(List<Models.Penyewaan> baru) {
        data.clear();
        data.addAll(baru);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_penyewaan, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        Models.Penyewaan p = data.get(position);

        String kode = Util.kode(p.id);
        h.tvKode.setText(mode == MODE_PELANGGAN ? kode : kode + " · " + p.namaPelanggan);
        Util.gayaStatus(h.tvStatus, p.status);
        h.tvBarang.setText(p.barangRingkas);
        boolean selesai = Util.SELESAI.equals(p.status);
        h.tvTotal.setText(Util.rupiah(selesai ? p.total + p.denda : p.total));

        String tanggal = Util.rentang(p.tglSewa, p.tglKembali);
        if (Util.DISEWA.equals(p.status)) {
            int sisa = Util.selisihHari(Util.hariIni(), p.tglKembali);
            if (sisa < 0) {
                int denda = Aturan.dendaTelat(p.totalHarian, -sisa);
                tanggal += " · terlambat " + (-sisa) + " hari · estimasi denda " + Util.rupiah(denda);
            } else if (sisa == 0) {
                tanggal += " · jatuh tempo hari ini";
            }
        }
        boolean adaBukti = p.bukti != null && !p.bukti.isEmpty();
        if (Util.MENUNGGU.equals(p.status)) {
            if (mode == MODE_PELANGGAN) {
                tanggal += adaBukti ? "\nBukti DP terkirim, menunggu konfirmasi admin."
                        : "\nBelum ada bukti DP (batal otomatis dalam 24 jam).";
            } else if (mode == MODE_ADMIN_SEWA) {
                tanggal += adaBukti ? "\nBukti transfer DP: ada" : "\nBukti transfer DP: belum ada";
            }
        }
        if (mode == MODE_PELANGGAN && Util.DISETUJUI.equals(p.status)) {
            tanggal += " · DP terbayar, sisa tunai " + Util.rupiah(p.total - p.total / 2);
        }
        if (selesai && !p.kondisi.isEmpty()) tanggal += "\nKondisi barang saat kembali: " + p.kondisi;
        if ((Util.DITOLAK.equals(p.status) || Util.DIBATALKAN.equals(p.status))
                && p.alasan != null && !p.alasan.isEmpty()) {
            tanggal += "\nAlasan: " + p.alasan;
        }
        h.tvTanggal.setText(tanggal);

        isiKotakDenda(h, p, selesai);

        // Tombol aksi
        h.llAksi.setVisibility(View.GONE);
        h.btnAksi1.setVisibility(View.GONE);
        if (mode == MODE_PELANGGAN && Util.MENUNGGU.equals(p.status)) {
            h.llAksi.setVisibility(View.VISIBLE);
            h.btnAksi1.setVisibility(View.VISIBLE);
            h.btnAksi1.setText("Batalkan");
            h.btnAksi1.setOnClickListener(v -> listener.onAksi(p, AKSI_BATAL));
            h.btnAksi2.setText(adaBukti ? "Ganti bukti DP" : "Bayar DP");
            h.btnAksi2.setOnClickListener(v -> listener.onAksi(p, AKSI_BAYAR));
        } else if (mode == MODE_ADMIN_SEWA) {
            if (Util.MENUNGGU.equals(p.status)) {
                h.llAksi.setVisibility(View.VISIBLE);
                h.btnAksi1.setVisibility(View.VISIBLE);
                h.btnAksi1.setText("Tolak");
                h.btnAksi1.setOnClickListener(v -> listener.onAksi(p, AKSI_TOLAK));
                h.btnAksi2.setText("Setujui");
                h.btnAksi2.setOnClickListener(v -> listener.onAksi(p, AKSI_SETUJUI));
            } else if (Util.DISETUJUI.equals(p.status)) {
                h.llAksi.setVisibility(View.VISIBLE);
                h.btnAksi1.setVisibility(View.VISIBLE);
                h.btnAksi1.setText("Batalkan");
                h.btnAksi1.setOnClickListener(v -> listener.onAksi(p, AKSI_BATAL));
                h.btnAksi2.setText("Serahkan barang");
                h.btnAksi2.setOnClickListener(v -> listener.onAksi(p, AKSI_SERAHKAN));
            } else if (Util.DISEWA.equals(p.status)) {
                h.llAksi.setVisibility(View.VISIBLE);
                h.btnAksi2.setText("Catat pengembalian");
                h.btnAksi2.setOnClickListener(v -> listener.onAksi(p, AKSI_KEMBALI));
            }
        } else if (mode == MODE_ADMIN_KEMBALI && Util.DISEWA.equals(p.status)) {
            h.llAksi.setVisibility(View.VISIBLE);
            h.btnAksi2.setText("Catat pengembalian");
            h.btnAksi2.setOnClickListener(v -> listener.onAksi(p, AKSI_KEMBALI));
        }
    }

    /** Kotak tagihan denda di dalam kartu transaksi: rincian, status, dan tombol bayar / periksa. */
    private void isiKotakDenda(VH h, Models.Penyewaan p, boolean selesai) {
        h.btnDenda.setVisibility(View.GONE);
        if (!selesai || p.denda <= 0) {
            h.boxDenda.setVisibility(View.GONE);
            return;
        }
        h.boxDenda.setVisibility(View.VISIBLE);

        StringBuilder sb = new StringBuilder();
        if (p.dendaTelat > 0) sb.append("• Denda keterlambatan ").append(Util.rupiah(p.dendaTelat)).append("\n");
        if (p.dendaRusak > 0) sb.append("• Biaya kerusakan ").append(Util.rupiah(p.dendaRusak)).append("\n");
        sb.append("Total tagihan ").append(Util.rupiah(p.denda));

        boolean lunas = Util.DENDA_LUNAS.equals(p.dendaStatus);
        boolean verif = Util.DENDA_VERIF.equals(p.dendaStatus);
        h.tvDendaStatus.setText(lunas ? "Lunas" : verif ? "Menunggu verifikasi" : "Belum dibayar");
        if (lunas) {
            Util.pil(h.tvDendaStatus, R.color.st_disewa_bg, R.color.st_disewa_fg);
        } else if (verif) {
            Util.pil(h.tvDendaStatus, R.color.st_menunggu_bg, R.color.st_menunggu_fg);
        } else {
            Util.pil(h.tvDendaStatus, R.color.st_ditolak_bg, R.color.st_ditolak_fg);
        }

        if (mode == MODE_PELANGGAN && !lunas) {
            sb.append(verif ? "\nBukti transfer terkirim, menunggu dicek admin."
                    : "\nTransfer ke " + Util.REKENING + " lalu unggah bukti transfernya.");
            h.btnDenda.setVisibility(View.VISIBLE);
            h.btnDenda.setText(verif ? "Ganti bukti transfer" : "Bayar denda");
            h.btnDenda.setOnClickListener(v -> listener.onAksi(p, AKSI_BAYAR_DENDA));
        } else if (mode == MODE_ADMIN_SEWA && !lunas) {
            sb.append(verif ? "\nPelanggan sudah mengunggah bukti transfer."
                    : "\nPelanggan belum membayar.");
            h.btnDenda.setVisibility(View.VISIBLE);
            h.btnDenda.setText(verif ? "Periksa pembayaran denda" : "Catat bayar tunai");
            h.btnDenda.setOnClickListener(v -> listener.onAksi(p, AKSI_VERIF_DENDA));
        }
        h.tvDendaRincian.setText(sb.toString());
    }

    @Override
    public int getItemCount() {
        return data.size();
    }

    static class VH extends RecyclerView.ViewHolder {
        final TextView tvKode, tvStatus, tvBarang, tvTanggal, tvTotal, tvDendaStatus, tvDendaRincian;
        final View llAksi, boxDenda;
        final MaterialButton btnAksi1, btnAksi2, btnDenda;

        VH(@NonNull View v) {
            super(v);
            tvKode = v.findViewById(R.id.tvKode);
            tvStatus = v.findViewById(R.id.tvStatus);
            tvBarang = v.findViewById(R.id.tvBarang);
            tvTanggal = v.findViewById(R.id.tvTanggal);
            tvTotal = v.findViewById(R.id.tvTotal);
            llAksi = v.findViewById(R.id.llAksi);
            btnAksi1 = v.findViewById(R.id.btnAksi1);
            btnAksi2 = v.findViewById(R.id.btnAksi2);
            boxDenda = v.findViewById(R.id.boxDenda);
            tvDendaStatus = v.findViewById(R.id.tvDendaStatus);
            tvDendaRincian = v.findViewById(R.id.tvDendaRincian);
            btnDenda = v.findViewById(R.id.btnDenda);
        }
    }
}
