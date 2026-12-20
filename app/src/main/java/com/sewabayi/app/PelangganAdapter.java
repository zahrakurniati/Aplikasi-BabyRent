package com.sewabayi.app;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

public class PelangganAdapter extends RecyclerView.Adapter<PelangganAdapter.VH> {

    public interface Listener {
        void onKlik(Models.Pelanggan pelanggan);
    }

    private final List<Models.Pelanggan> data;
    private final Listener listener;

    public PelangganAdapter(List<Models.Pelanggan> data, Listener listener) {
        this.data = data;
        this.listener = listener;
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_pelanggan, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        Models.Pelanggan p = data.get(position);
        h.tvInisial.setText(Util.inisial(p.nama));
        h.tvNama.setText(p.nama);
        h.tvHp.setText(p.noHp.isEmpty() ? p.email : p.noHp);
        h.tvAlamat.setText(p.alamat);
        h.tvJumlah.setText(p.jumlahSewa + " sewa");
        Util.pil(h.tvJumlah, R.color.st_selesai_bg, R.color.st_selesai_fg);
        h.itemView.setOnClickListener(v -> {
            if (listener != null) listener.onKlik(p);
        });
    }

    @Override
    public int getItemCount() {
        return data.size();
    }

    static class VH extends RecyclerView.ViewHolder {
        final TextView tvInisial, tvNama, tvHp, tvAlamat, tvJumlah;

        VH(@NonNull View v) {
            super(v);
            tvInisial = v.findViewById(R.id.tvInisial);
            tvNama = v.findViewById(R.id.tvNama);
            tvHp = v.findViewById(R.id.tvHp);
            tvAlamat = v.findViewById(R.id.tvAlamat);
            tvJumlah = v.findViewById(R.id.tvJumlah);
        }
    }
}
