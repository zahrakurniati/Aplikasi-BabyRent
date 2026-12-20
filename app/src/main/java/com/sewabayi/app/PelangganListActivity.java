package com.sewabayi.app;

import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

/** Daftar pelanggan (khusus admin). */
public class PelangganListActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_simple_list);

        ((TextView) findViewById(R.id.tvTitle)).setText("Data pelanggan");
        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        List<Models.Pelanggan> data = DbHelper.get(this).daftarPelanggan();
        RecyclerView rv = findViewById(R.id.rvList);
        rv.setLayoutManager(new LinearLayoutManager(this));
        rv.setAdapter(new PelangganAdapter(data, p -> SandiDialog.resetOlehAdmin(this, p)));

        TextView kosong = findViewById(R.id.tvKosong);
        kosong.setText("Belum ada pelanggan terdaftar.");
        kosong.setVisibility(data.isEmpty() ? View.VISIBLE : View.GONE);
    }
}
