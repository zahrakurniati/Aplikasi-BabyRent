package com.sewabayi.app;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

public class BarangAdapter extends RecyclerView.Adapter<BarangAdapter.VH> {

    public interface Listener {
        void onKlik(Models.Barang barang);
    }

    private final List<Models.Barang> data = new ArrayList<>();
    private final Listener listener;

    public BarangAdapter(Listener listener) {
        this.listener = listener;
    }

    public void ganti(List<Models.Barang> baru) {
        data.clear();
        data.addAll(baru);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_barang, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        Models.Barang b = data.get(position);
        h.tvKategori.setText(b.kategori);
        h.tvNama.setText(b.nama);
        h.tvHarga.setText(Util.rupiah(b.harga) + " / hari");
        if (!b.aktif) {
            h.tvStok.setText("Diarsipkan");
            Util.pil(h.tvStok, R.color.st_selesai_bg, R.color.st_selesai_fg);
        } else {
            Util.gayaStok(h.tvStok, b.tersedia);
        }
        Foto.tampil(h.imgThumb, b.foto, 32, 96);
        h.itemView.setOnClickListener(v -> listener.onKlik(b));
    }

    @Override
    public int getItemCount() {
        return data.size();
    }

    static class VH extends RecyclerView.ViewHolder {
        final TextView tvKategori, tvNama, tvHarga, tvStok;
        final ImageView imgThumb;

        VH(@NonNull View v) {
            super(v);
            tvKategori = v.findViewById(R.id.tvKategori);
            tvNama = v.findViewById(R.id.tvNama);
            tvHarga = v.findViewById(R.id.tvHarga);
            tvStok = v.findViewById(R.id.tvStok);
            imgThumb = v.findViewById(R.id.imgThumb);
        }
    }
}
