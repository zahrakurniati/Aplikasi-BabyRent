package com.sewabayi.app;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Matrix;
import android.media.ExifInterface;
import android.net.Uri;
import android.util.LruCache;
import android.widget.ImageView;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;

/** Penyimpanan & penampilan foto barang (disimpan di folder internal aplikasi). */
public class Foto {

    private static final int SISI_MAKS = 900; // px, foto diperkecil saat disimpan

    private static final LruCache<String, Bitmap> CACHE = new LruCache<String, Bitmap>(12 * 1024 * 1024) {
        @Override
        protected int sizeOf(String key, Bitmap b) {
            return b.getByteCount();
        }
    };

    /** Menyalin foto pilihan pengguna ke penyimpanan aplikasi (diperkecil, JPEG). @return path atau null. */
    public static String simpan(Context c, Uri uri) {
        return simpan(c, uri, "barang");
    }

    /** Sama seperti simpan(c, uri), dengan awalan nama berkas (mis. "bukti" untuk bukti transfer). */
    public static String simpan(Context c, Uri uri, String awalan) {
        try {
            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inJustDecodeBounds = true;
            try (InputStream in = c.getContentResolver().openInputStream(uri)) {
                BitmapFactory.decodeStream(in, null, o);
            }
            int sample = 1;
            while (Math.max(o.outWidth, o.outHeight) / sample > SISI_MAKS * 2) sample *= 2;
            o.inJustDecodeBounds = false;
            o.inSampleSize = sample;
            Bitmap bmp;
            try (InputStream in = c.getContentResolver().openInputStream(uri)) {
                bmp = BitmapFactory.decodeStream(in, null, o);
            }
            if (bmp == null) return null;

            int derajat = 0;
            try (InputStream in = c.getContentResolver().openInputStream(uri)) {
                int ori = new ExifInterface(in).getAttributeInt(
                        ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL);
                if (ori == ExifInterface.ORIENTATION_ROTATE_90) derajat = 90;
                else if (ori == ExifInterface.ORIENTATION_ROTATE_180) derajat = 180;
                else if (ori == ExifInterface.ORIENTATION_ROTATE_270) derajat = 270;
            } catch (Exception ignored) {
                // tanpa info rotasi: pakai apa adanya
            }

            float skala = Math.min(1f, SISI_MAKS / (float) Math.max(bmp.getWidth(), bmp.getHeight()));
            Matrix m = new Matrix();
            m.postScale(skala, skala);
            m.postRotate(derajat);
            Bitmap hasil = Bitmap.createBitmap(bmp, 0, 0, bmp.getWidth(), bmp.getHeight(), m, true);

            File dir = new File(c.getFilesDir(), "foto");
            if (!dir.exists() && !dir.mkdirs()) return null;
            File f = new File(dir, awalan + "_" + System.currentTimeMillis() + ".jpg");
            try (FileOutputStream out = new FileOutputStream(f)) {
                hasil.compress(Bitmap.CompressFormat.JPEG, 85, out);
            }
            return f.getAbsolutePath();
        } catch (Exception e) {
            return null;
        }
    }

    public static void hapus(String path) {
        if (path == null || path.isEmpty()) return;
        //noinspection ResultOfMethodCallIgnored
        new File(path).delete();
        CACHE.evictAll();
    }

    /**
     * Menampilkan foto di ImageView; bila tidak ada foto, tampil ikon placeholder.
     * @param padDp   padding ikon placeholder
     * @param targetDp sisi terpanjang tampilan (untuk mengecilkan bitmap)
     */
    public static void tampil(ImageView iv, String path, int padDp, int targetDp) {
        Context c = iv.getContext();
        if (path != null && !path.isEmpty() && new File(path).exists()) {
            int target = Util.dp(c, targetDp) * 2;
            String kunci = path + "@" + target;
            Bitmap b = CACHE.get(kunci);
            if (b == null) {
                BitmapFactory.Options o = new BitmapFactory.Options();
                o.inJustDecodeBounds = true;
                BitmapFactory.decodeFile(path, o);
                int sample = 1;
                while (Math.max(o.outWidth, o.outHeight) / (sample * 2) >= target) sample *= 2;
                o.inJustDecodeBounds = false;
                o.inSampleSize = sample;
                b = BitmapFactory.decodeFile(path, o);
                if (b != null) CACHE.put(kunci, b);
            }
            if (b != null) {
                iv.setPadding(0, 0, 0, 0);
                iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
                iv.setImageBitmap(b);
                return;
            }
        }
        int p = Util.dp(c, padDp);
        iv.setPadding(p, p, p, p);
        iv.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        iv.setImageResource(R.drawable.ic_image);
    }
}
