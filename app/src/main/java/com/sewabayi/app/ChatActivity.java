package com.sewabayi.app;

import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/** Ruang percakapan lokal pelanggan-admin; pesan disimpan dalam SQLite perangkat ini. */
public class ChatActivity extends AppCompatActivity {
    public static final String EXTRA_PELANGGAN_ID = "pelanggan_id";
    private static final String NOMOR_ADMIN = "6297875946667";
    private long pelangganId;
    private LinearLayout daftar;
    private ScrollView scroll;
    private EditText input;
    private String role;
    private int jumlahTerakhir = -1;
    private final android.os.Handler handler = new android.os.Handler();
    private final Runnable refresh = new Runnable() { @Override public void run() { muatPesan(); handler.postDelayed(this, 2000); } };

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        pelangganId = getIntent().getLongExtra(EXTRA_PELANGGAN_ID, Session.pelangganId(this));
        role = Session.isAdmin(this) ? "admin" : "pelanggan";
        LinearLayout root = new LinearLayout(this); root.setOrientation(LinearLayout.VERTICAL); root.setBackgroundColor(0xFFF5F7F2);
        TextView title = new TextView(this); title.setText("Chat " + (role.equals("admin") ? "Pelanggan" : "Admin BabyRent")); title.setTextSize(21); title.setTextColor(0xFF344C3D); title.setTypeface(null, 1); title.setPadding(20,20,20,16); root.addView(title);
        TextView info = new TextView(this); info.setText("Nomor admin: 097875946667 · Ketuk untuk WhatsApp"); info.setTextColor(0xFF58765E); info.setPadding(20,0,20,12); info.setOnClickListener(v -> { try { startActivity(new android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse("https://wa.me/6297875946667"))); } catch (Exception e) { Toast.makeText(this, "WhatsApp tidak tersedia.", Toast.LENGTH_SHORT).show(); } }); root.addView(info);
        scroll = new ScrollView(this); daftar = new LinearLayout(this); daftar.setOrientation(LinearLayout.VERTICAL); daftar.setPadding(14,8,14,8); scroll.addView(daftar); root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        LinearLayout bar = new LinearLayout(this); bar.setPadding(10,10,10,10); bar.setGravity(Gravity.CENTER_VERTICAL); bar.setBackgroundColor(0xFFFFFFFF);
        input = new EditText(this); input.setSingleLine(true); input.setHint("Tulis pesan..."); bar.addView(input,new LinearLayout.LayoutParams(0,56,1));
        Button send = new Button(this); send.setText("Kirim"); bar.addView(send); root.addView(bar);
        setContentView(root);
        send.setOnClickListener(v -> kirim());
        if (pelangganId <= 0) { Toast.makeText(this,"Akun pelanggan tidak ditemukan.",Toast.LENGTH_LONG).show(); finish(); return; }
        muatPesan();
    }
    @Override protected void onResume(){super.onResume();handler.post(refresh);}
    @Override protected void onPause(){super.onPause();handler.removeCallbacks(refresh);}
    private void kirim(){String pesan=input.getText().toString().trim();if(pesan.isEmpty())return;DbHelper.get(this).simpanPesanChat(pelangganId,role,pesan);input.setText("");muatPesan();}
    private void muatPesan(){if(isFinishing())return;java.util.List<String[]> rows=DbHelper.get(this).daftarPesanChat(pelangganId);if(rows.size()==jumlahTerakhir)return;jumlahTerakhir=rows.size();daftar.removeAllViews();SimpleDateFormat fmt=new SimpleDateFormat("dd MMM, HH:mm",new Locale("id","ID"));for(String[] row:rows){boolean mine=role.equals(row[0]);TextView bubble=new TextView(this);bubble.setText(row[1]+"\n"+fmt.format(new Date(Long.parseLong(row[2]))));bubble.setTextColor(mine?0xFFFFFFFF:0xFF344C3D);bubble.setTextSize(14);bubble.setPadding(14,10,14,10);bubble.setBackgroundColor(mine?0xFF54745D:0xFFFFFFFF);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams((int)(getResources().getDisplayMetrics().widthPixels*.78),-2);lp.gravity=mine?Gravity.RIGHT:Gravity.LEFT;lp.setMargins(4,5,4,5);daftar.addView(bubble,lp);}scroll.post(()->scroll.fullScroll(View.FOCUS_DOWN));}
}
