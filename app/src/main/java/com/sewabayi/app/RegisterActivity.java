package com.sewabayi.app;

import android.content.Intent;
import android.os.Bundle;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

public class RegisterActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);

        EditText etNama = findViewById(R.id.etNama);
        EditText etEmail = findViewById(R.id.etEmail);
        EditText etHp = findViewById(R.id.etHp);
        EditText etAlamat = findViewById(R.id.etAlamat);
        EditText etPassword = findViewById(R.id.etPassword);

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        findViewById(R.id.tvMasuk).setOnClickListener(v -> finish());

        findViewById(R.id.btnDaftar).setOnClickListener(v -> {
            String nama = etNama.getText().toString().trim();
            String email = etEmail.getText().toString().trim().toLowerCase();
            String hp = etHp.getText().toString().trim();
            String alamat = etAlamat.getText().toString().trim();
            String password = etPassword.getText().toString();

            if (nama.isEmpty() || email.isEmpty() || hp.isEmpty() || alamat.isEmpty() || password.isEmpty()) {
                Toast.makeText(this, "Lengkapi semua data.", Toast.LENGTH_SHORT).show();
                return;
            }
            if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                Toast.makeText(this, "Format email tidak valid.", Toast.LENGTH_SHORT).show();
                return;
            }
            if (!Aturan.nomorHpValid(hp)) {
                Toast.makeText(this, "Nomor HP tidak valid (9–15 digit).", Toast.LENGTH_SHORT).show();
                return;
            }
            if (password.length() < 6) {
                Toast.makeText(this, "Kata sandi minimal 6 karakter.", Toast.LENGTH_SHORT).show();
                return;
            }

            DbHelper db = DbHelper.get(this);
            long hasil = db.daftar(nama, email, hp, alamat, password);
            if (hasil < 0) {
                Toast.makeText(this, "Email sudah terdaftar.", Toast.LENGTH_SHORT).show();
                return;
            }

            Models.User user = db.masuk(email, password);
            if (user != null) {
                Session.simpan(this, user);
                Intent i = new Intent(this, MainActivity.class);
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                startActivity(i);
            }
        });
    }
}
