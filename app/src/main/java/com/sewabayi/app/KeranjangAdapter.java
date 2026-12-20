package com.sewabayi.app;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

public class KeranjangAdapter extends RecyclerView.Adapter<KeranjangAdapter.VH> {

    public interface Listener {
        void onHapus(Models.CartItem item);
    }

    private final List<Models.CartItem> data;
    private final Listener listener;

    public KeranjangAdapter(List<Models.CartItem> data, Listener listener) {
        this.data = data;
        this.listener = listener;
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_keranjang, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        Models.CartItem i = data.get(position);
        h.tvNama.setText(i.barang.nama);
        h.tvTanggal.setText(Util.rentang(i.tglMulai, i.tglKembali()));
        h.tvDetail.setText(Util.rupiah(i.barang.harga) + " × " + i.hari + " hari × " + i.jumlah + " unit");
        h.tvSubtotal.setText(Util.rupiah(i.subtotal()));
        h.btnHapus.setOnClickListener(v -> listener.onHapus(i));
    }

    @Override
    public int getItemCount() {
        return data.size();
    }

    static class VH extends RecyclerView.ViewHolder {
        final TextView tvNama, tvTanggal, tvDetail, tvSubtotal;
        final View btnHapus;

        VH(@NonNull View v) {
            super(v);
            tvNama = v.findViewById(R.id.tvNama);
            tvTanggal = v.findViewById(R.id.tvTanggal);
            tvDetail = v.findViewById(R.id.tvDetail);
            tvSubtotal = v.findViewById(R.id.tvSubtotal);
            btnHapus = v.findViewById(R.id.btnHapus);
        }
    }
}
