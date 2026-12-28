/*
 * Karadeniz Launcher — kullanıcının yüklediği arka plan fotoğrafları
 * Mehmet Karadeniz, 2026-2027
 */
package com.karadeniz.sadeev;

import android.Manifest;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Matrix;
import android.media.ExifInterface;
import android.os.Build;
import android.os.Environment;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

final class Fotograflar {

    static final int EN_COK = 60;
    private static final long EN_BUYUK = 40L * 1024 * 1024;
    private static final int EN_KUCUK_KENAR = 1280;
    private static final String GORULEN = "gelen_dosyalar";

    private Fotograflar() {
    }

    private static File klasor(Context c) {
        File k = new File(c.getFilesDir(), "duvar");
        k.mkdirs();
        return k;
    }

    static File dosya(Context c, String ad) {
        return new File(klasor(c), new File(ad).getName());
    }

    static File kucuk(Context c, String ad) {
        File k = new File(c.getFilesDir(), "duvar_kucuk");
        k.mkdirs();
        return new File(k, new File(ad).getName());
    }

    /** En yeni en üstte. */
    static List<String> listele(Context c) {
        String[] v = klasor(c).list((k, ad) -> ad.endsWith(".jpg"));
        List<String> l = new ArrayList<>(Arrays.asList(v == null ? new String[0] : v));
        Collections.sort(l, Collections.reverseOrder());
        return l;
    }

    static void sil(Context c, String ad) {
        dosya(c, ad).delete();
        kucuk(c, ad).delete();
    }

    /** Fotoğrafı doğrular, yönünü düzeltir, saklar. Kısa bir hata iletisiyle başarısız olur. */
    static synchronized void ekle(Context c, InputStream g) throws IOException {
        if (listele(c).size() >= EN_COK) throw new IOException("En çok " + EN_COK + " fotoğraf saklanır");
        File gecici = new File(c.getCacheDir(), "gelen.tmp");
        try {
            try (OutputStream o = new FileOutputStream(gecici)) {
                byte[] t = new byte[64 * 1024];
                long toplam = 0;
                int n;
                while ((n = g.read(t)) > 0) {
                    toplam += n;
                    if (toplam > EN_BUYUK) throw new IOException("Fotoğraf çok büyük");
                    o.write(t, 0, n);
                }
            }
            BitmapFactory.Options b = olcu(gecici);
            if (b.outWidth <= 0) throw new IOException("Fotoğraf okunamadı");

            String ad = String.format(Locale.US, "%d.jpg", System.currentTimeMillis());
            while (dosya(c, ad).exists()) ad = String.format(Locale.US, "%d.jpg", System.nanoTime() / 1000 + System.currentTimeMillis());
            File hedef = dosya(c, ad);
            int aci = aci(gecici);
            if (aci == 0 && Math.max(b.outWidth, b.outHeight) <= 4096) {
                kopyala(gecici, hedef);
            } else {
                Bitmap r = ac(gecici, 3840);
                if (r == null) throw new IOException("Fotoğraf açılamadı");
                if (aci != 0) {
                    Matrix m = new Matrix();
                    m.postRotate(aci);
                    r = Bitmap.createBitmap(r, 0, 0, r.getWidth(), r.getHeight(), m, true);
                }
                yaz(r, hedef, 90);
            }
            Bitmap k = ac(hedef, 320);
            if (k == null) {
                hedef.delete();
                throw new IOException("Fotoğraf açılamadı");
            }
            yaz(k, kucuk(c, ad), 82);
        } catch (OutOfMemoryError e) {
            throw new IOException("Fotoğraf çok büyük");
        } finally {
            gecici.delete();
        }
    }

    /** Uzun kenarı en az istenen kadar kalacak biçimde küçülterek açar; bellek yetmezse yarıya iner. */
    private static Bitmap ac(File f, int kenar) {
        BitmapFactory.Options o = olcu(f);
        int uzun = Math.max(o.outWidth, o.outHeight);
        o.inJustDecodeBounds = false;
        o.inSampleSize = 1;
        while (uzun / (o.inSampleSize * 2) >= kenar) o.inSampleSize *= 2;
        for (int i = 0; i < 3; i++) {
            try {
                return BitmapFactory.decodeFile(f.getPath(), o);
            } catch (OutOfMemoryError e) {
                o.inSampleSize *= 2;
            }
        }
        return null;
    }

    private static BitmapFactory.Options olcu(File f) {
        BitmapFactory.Options o = new BitmapFactory.Options();
        o.inJustDecodeBounds = true;
        BitmapFactory.decodeFile(f.getPath(), o);
        return o;
    }

    private static int aci(File f) {
        try {
            switch (new ExifInterface(f.getPath()).getAttributeInt(ExifInterface.TAG_ORIENTATION, 1)) {
                case ExifInterface.ORIENTATION_ROTATE_90: return 90;
                case ExifInterface.ORIENTATION_ROTATE_180: return 180;
                case ExifInterface.ORIENTATION_ROTATE_270: return 270;
                default: return 0;
            }
        } catch (IOException e) {
            return 0;
        }
    }

    private static void yaz(Bitmap b, File f, int kalite) throws IOException {
        try (OutputStream o = new FileOutputStream(f)) {
            b.compress(Bitmap.CompressFormat.JPEG, kalite, o);
        }
    }

    private static void kopyala(File a, File b) throws IOException {
        try (InputStream g = new FileInputStream(a); OutputStream o = new FileOutputStream(b)) {
            byte[] t = new byte[64 * 1024];
            int n;
            while ((n = g.read(t)) > 0) o.write(t, 0, n);
        }
    }

    // ---------- TV'ye gönderilen dosyalar ----------

    static String izin() {
        return Build.VERSION.SDK_INT >= 33 ? "android.permission.READ_MEDIA_IMAGES"
                : Manifest.permission.READ_EXTERNAL_STORAGE;
    }

    static boolean izinVar(Context c) {
        return Build.VERSION.SDK_INT < 23
                || c.checkSelfPermission(izin()) == PackageManager.PERMISSION_GRANTED;
    }

    /** Download klasörüne gelen yeni fotoğrafları içeri alır, eklenen sayısını döndürür. Asıl dosyaya dokunmaz. */
    static int gelenleriAl(Context c, SharedPreferences ayar) {
        if (!izinVar(c)) return 0;
        List<File> bulunan = new ArrayList<>();
        ara(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), 2, bulunan);
        Set<String> gorulen = new HashSet<>(ayar.getStringSet(GORULEN, new HashSet<>()));
        int eklenen = 0;
        boolean degisti = false;
        for (File f : bulunan) {
            String iz = f.getPath() + "|" + f.length() + "|" + f.lastModified();
            // Yazılması sürüyor olabilir: bir sonraki bakışta alınır
            if (gorulen.contains(iz) || System.currentTimeMillis() - f.lastModified() < 3000) continue;
            BitmapFactory.Options b = olcu(f);
            if (Math.max(b.outWidth, b.outHeight) >= EN_KUCUK_KENAR) {
                if (listele(c).size() >= EN_COK) break;
                try (InputStream g = new FileInputStream(f)) {
                    ekle(c, g);
                    eklenen++;
                } catch (IOException ignored) {
                }
            }
            gorulen.add(iz);
            degisti = true;
        }
        if (degisti) ayar.edit().putStringSet(GORULEN, gorulen).apply();
        return eklenen;
    }

    private static void ara(File k, int derinlik, List<File> sonuc) {
        File[] v = k.listFiles();
        if (v == null) return;
        for (File f : v) {
            if (f.isDirectory()) {
                if (derinlik > 0) ara(f, derinlik - 1, sonuc);
            } else if (f.getName().toLowerCase(Locale.US).matches(".*\\.(jpe?g|png|webp|heic)")) {
                sonuc.add(f);
            }
        }
    }
}
