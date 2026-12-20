package com.sewabayi.app;

import android.content.Intent;
import android.os.Bundle;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

public class LoginActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Pastikan database (dan akun admin awal) sudah dibuat.
        DbHelper.get(this).getReadableDatabase();

        if (Session.sudahLogin(this)) {
            bukaBeranda();
            return;
        }

        setContentView(R.layout.activity_login);
        EditText etEmail = findViewById(R.id.etEmail);
        EditText etPassword = findViewById(R.id.etPassword);

        findViewById(R.id.btnMasuk).setOnClickListener(v -> {
            String email = etEmail.getText().toString().trim().toLowerCase();
            String password = etPassword.getText().toString();
            if (email.isEmpty() || password.isEmpty()) {
                Toast.makeText(this, "Isi email dan kata sandi.", Toast.LENGTH_SHORT).show();
                return;
            }
            Models.User user = DbHelper.get(this).masuk(email, password);
            if (user == null) {
                Toast.makeText(this, "Email atau kata sandi salah.", Toast.LENGTH_SHORT).show();
                return;
            }
            Session.simpan(this, user);
            bukaBeranda();
        });

        findViewById(R.id.tvDaftar).setOnClickListener(v ->
                startActivity(new Intent(this, RegisterActivity.class)));
    }

    private void bukaBeranda() {
        Class<?> tujuan = Session.isAdmin(this) ? AdminActivity.class : MainActivity.class;
        startActivity(new Intent(this, tujuan));
        finish();
    }
}
