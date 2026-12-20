package com.sewabayi.app;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.text.InputType;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

public class ProfilFragment extends Fragment {

    private TextView tvInisial, tvNama, tvEmail, tvHp, tvAlamat;
    private Models.Pelanggan pelanggan;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_profil, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        tvInisial = view.findViewById(R.id.tvInisial);
        tvNama = view.findViewById(R.id.tvNama);
        tvEmail = view.findViewById(R.id.tvEmail);
        tvHp = view.findViewById(R.id.tvHp);
        tvAlamat = view.findViewById(R.id.tvAlamat);

        view.findViewById(R.id.btnChatAdmin).setOnClickListener(v -> startActivity(new Intent(requireContext(), ChatActivity.class)));
        view.findViewById(R.id.btnUbah).setOnClickListener(v -> dialogUbah());
        view.findViewById(R.id.btnSandi).setOnClickListener(v -> SandiDialog.gantiSendiri(requireContext(), null));
        view.findViewById(R.id.btnKeluar).setOnClickListener(v -> {
            Session.keluar(requireContext());
            Intent i = new Intent(requireContext(), LoginActivity.class);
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
        pelanggan = DbHelper.get(requireContext()).pelangganByUser(Session.userId(requireContext()));
        if (pelanggan == null) return;
        tvInisial.setText(Util.inisial(pelanggan.nama));
        tvNama.setText(pelanggan.nama);
        tvEmail.setText(pelanggan.email);
        tvHp.setText(pelanggan.noHp.isEmpty() ? "-" : pelanggan.noHp);
        tvAlamat.setText(pelanggan.alamat.isEmpty() ? "-" : pelanggan.alamat);
    }

    private EditText isian(Context c, String hint, String nilai, int tipe) {
        EditText e = new EditText(c);
        e.setHint(hint);
        e.setText(nilai);
        e.setInputType(tipe);
        return e;
    }

    private void dialogUbah() {
        if (pelanggan == null) return;
        Context c = requireContext();

        LinearLayout kotak = new LinearLayout(c);
        kotak.setOrientation(LinearLayout.VERTICAL);
        int pad = Util.dp(c, 24);
        kotak.setPadding(pad, Util.dp(c, 8), pad, 0);

        EditText etNama = isian(c, "Nama lengkap", pelanggan.nama,
                InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        EditText etHp = isian(c, "Nomor HP", pelanggan.noHp, InputType.TYPE_CLASS_PHONE);
        EditText etAlamat = isian(c, "Alamat", pelanggan.alamat,
                InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        kotak.addView(etNama);
        kotak.addView(etHp);
        kotak.addView(etAlamat);

        new MaterialAlertDialogBuilder(c)
                .setTitle("Ubah data diri")
                .setView(kotak)
                .setNegativeButton("Batal", null)
                .setPositiveButton("Simpan", (d, w) -> {
                    String nama = etNama.getText().toString().trim();
                    if (nama.isEmpty()) {
                        Toast.makeText(c, "Nama tidak boleh kosong.", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    String hp = etHp.getText().toString().trim();
                    if (!hp.isEmpty() && !Aturan.nomorHpValid(hp)) {
                        Toast.makeText(c, "Nomor HP tidak valid (9–15 digit).", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    DbHelper.get(c).ubahPelanggan(pelanggan.id, nama,
                            hp, etAlamat.getText().toString().trim());
                    Session.ubahNama(c, nama);
                    muat();
                })
                .show();
    }
}
