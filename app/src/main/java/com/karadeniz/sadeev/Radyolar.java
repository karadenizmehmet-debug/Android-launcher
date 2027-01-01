/*
 * Karadeniz Launcher — radyo listesi (radio-browser.info) ve seçili radyo
 * Mehmet Karadeniz, 2026-2027
 */
package com.karadeniz.sadeev;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;

import android.util.Log;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

final class Radyolar {

    static final class Istasyon {
        String id, ad, logo;
        /** Aynı radyonun bilinen yayın adresleri; biri açılmazsa sıradaki denenir. */
        final List<String> adresler = new ArrayList<>();

        private void adresEkle(String a) {
            if (a.startsWith("http") && !adresler.contains(a) && adresler.size() < EN_COK_ADRES) adresler.add(a);
        }

        String yaz() {
            try {
                return new JSONObject().put("id", id).put("ad", ad).put("logo", logo)
                        .put("adresler", new JSONArray(adresler)).toString();
            } catch (JSONException e) {
                return "";
            }
        }

        static Istasyon oku(String json) {
            try {
                JSONObject o = new JSONObject(json);
                Istasyon r = new Istasyon();
                r.id = o.getString("id");
                r.ad = o.getString("ad");
                r.logo = o.optString("logo");
                JSONArray a = o.getJSONArray("adresler");
                for (int i = 0; i < a.length(); i++) r.adresler.add(a.getString(i));
                return r;
            } catch (JSONException e) {
                return null;
            }
        }
    }

    /** 3.9'da radyolar uygulamaların arasındaydı ve bu ekle başlıyordu. */
    static final String EK = "radyo:";

    private static final String KAYIT = "radyo";
    private static final String ESKI_KAYIT = "radyolar";
    private static final int EN_COK_ADRES = 6;
    /** Gönüllülerin sunucuları: biri yanıt vermezse sıradaki denenir. */
    private static final String[] SUNUCULAR = {"de1", "de2", "fi1", "all"};
    private static final int EN_COK = 200;
    private static final int EN_BUYUK_LOGO = 2 * 1024 * 1024;

    private Radyolar() {
    }

    // ------------------------------------------------------------------ rehber

    /** Türkiye'deki radyolar, en çok dinlenen üstte. ara boşsa hepsi gelir. Arka planda çağrılır. */
    static List<Istasyon> getir(String ara) throws IOException {
        String yol = "/json/stations/search?countrycode=TR&hidebroken=true&order=clickcount&reverse=true&limit=" + EN_COK
                + (ara.isEmpty() ? "" : "&name=" + URLEncoder.encode(ara, "UTF-8"));
        IOException son = null;
        for (String s : SUNUCULAR) {
            try {
                return coz(new String(indir("https://" + s + ".api.radio-browser.info" + yol, 8 * 1024 * 1024), "UTF-8"));
            } catch (JSONException e) {
                son = new IOException(e);
            } catch (IOException e) {
                son = e;
            }
        }
        throw son;
    }

    private static List<Istasyon> coz(String json) throws JSONException {
        List<Istasyon> l = new ArrayList<>();
        Map<String, Istasyon> adlar = new HashMap<>();
        JSONArray a = new JSONArray(json);
        for (int i = 0; i < a.length(); i++) {
            JSONObject o = a.getJSONObject(i);
            String ad = o.optString("name").trim().replaceAll("\\s+", " ");
            if (ad.isEmpty()) continue;
            String cozulmus = o.optString("url_resolved"), ham = o.optString("url");
            // Aynı radyo birkaç kez kayıtlı olabiliyor: tek satırda toplanır, adresleri yedek olur
            String anahtar = ad.toLowerCase(new Locale("tr", "TR")).replaceAll("[^\\p{L}\\p{N}]", "");
            Istasyon r = adlar.get(anahtar);
            if (r == null) {
                r = new Istasyon();
                r.id = o.optString("stationuuid");
                r.ad = ad;
                r.logo = o.optString("favicon");
            }
            r.adresEkle(cozulmus);
            // Çalma listesi dosyaları oynatılamaz; çözülmüş adresi zaten alındı
            if (!ham.matches("(?i).*\\.(pls|m3u|asx)(\\?.*)?")) r.adresEkle(ham);
            if (r.logo.isEmpty()) r.logo = o.optString("favicon");
            if (!r.adresler.isEmpty() && adlar.put(anahtar, r) == null) l.add(r);
        }
        return l;
    }

    /** Rehber, dinlenmeleri sayarak sıralıyor; çalınınca haber verilir. */
    static void dinlendi(String id) {
        try {
            indir("https://" + SUNUCULAR[0] + ".api.radio-browser.info/json/url/" + id, 65536);
        } catch (IOException ignored) {
        }
    }

    private static byte[] indir(String adres, int enCok) throws IOException {
        HttpURLConnection b = (HttpURLConnection) new URL(adres).openConnection();
        b.setConnectTimeout(8000);
        b.setReadTimeout(12000);
        b.setRequestProperty("User-Agent", "KaradenizLauncher/3");
        try (InputStream g = b.getInputStream()) {
            ByteArrayOutputStream o = new ByteArrayOutputStream();
            byte[] t = new byte[8192];
            int n;
            while ((n = g.read(t)) > 0) {
                o.write(t, 0, n);
                if (o.size() > enCok) throw new IOException("çok büyük");
            }
            return o.toByteArray();
        } finally {
            b.disconnect();
        }
    }

    // ------------------------------------------------------------------ seçili radyo

    /** Ana ekrandaki radyo; seçilmediyse null */
    static Istasyon secili(SharedPreferences p) {
        String s = p.getString(KAYIT, "");
        return s.isEmpty() ? null : Istasyon.oku(s);
    }

    static void sec(SharedPreferences p, Istasyon r) {
        p.edit().putString(KAYIT, r.yaz()).apply();
    }

    /** 3.9'da satırlara eklenen radyolardan ilki, ana ekranın tek radyosu olur. */
    static void eskidenAl(Context c, SharedPreferences p, String id) {
        JSONObject o = null;
        try {
            o = new JSONObject(p.getString(ESKI_KAYIT, "{}")).optJSONObject(id);
        } catch (JSONException ignored) {
        }
        p.edit().remove(ESKI_KAYIT).apply();
        File[] logolar = c.getFilesDir().listFiles((d, ad) -> ad.startsWith("logo_"));
        if (logolar != null) for (File f : logolar) f.delete();
        if (o == null || secili(p) != null) return;
        Istasyon r = new Istasyon();
        r.id = id.substring(EK.length());
        r.ad = o.optString("ad");
        r.logo = o.optString("logo");
        r.adresEkle(o.optString("url"));
        sec(p, r);
    }

    private static File logoDosyasi(Context c, String id) {
        return new File(c.getFilesDir(), "logo_" + id.replaceAll("[^A-Za-z0-9-]", ""));
    }

    /** İndirilmiş logo; yoksa null. */
    static Bitmap logo(Context c, String id) {
        File f = logoDosyasi(c, id);
        return f.isFile() ? BitmapFactory.decodeFile(f.getPath()) : null;
    }

    /** Geniş logolar kartta kırpılmasın diye kendi zemin renginde bir kareye sığdırılır. */
    private static Bitmap kare(Bitmap b) {
        int kenar = 360;
        int kose = b.getPixel(0, 0);
        boolean saydam = Color.alpha(kose) < 250;
        Bitmap k = Bitmap.createBitmap(kenar, kenar, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(k);
        c.drawColor(saydam ? Color.parseColor("#F4F5F7") : kose);
        boolean zatenKare = Math.abs(b.getWidth() - b.getHeight()) * 10 < b.getWidth();
        float yer = kenar * (zatenKare && !saydam ? 1f : 0.8f);
        float oran = yer / Math.max(b.getWidth(), b.getHeight());
        float w = b.getWidth() * oran, h = b.getHeight() * oran;
        c.drawBitmap(b, null, new RectF((kenar - w) / 2, (kenar - h) / 2, (kenar + w) / 2, (kenar + h) / 2),
                new Paint(Paint.FILTER_BITMAP_FLAG | Paint.ANTI_ALIAS_FLAG));
        return k;
    }

    /** Arka planda çağrılır; logo alınıp küçültüldüyse true. */
    static boolean logoIndir(Context c, Istasyon r) {
        if (r.logo == null || !r.logo.startsWith("http")) return false;
        try {
            byte[] v = indir(r.logo, EN_BUYUK_LOGO);
            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inJustDecodeBounds = true;
            BitmapFactory.decodeByteArray(v, 0, v.length, o);
            o.inSampleSize = 1;
            while (Math.max(o.outWidth, o.outHeight) / o.inSampleSize > 800) o.inSampleSize *= 2;
            o.inJustDecodeBounds = false;
            Bitmap b = BitmapFactory.decodeByteArray(v, 0, v.length, o);
            if (b == null) {
                Log.w("Radyolar", "Logo çözülemedi: " + r.logo);
                return false;
            }
            try (FileOutputStream f = new FileOutputStream(logoDosyasi(c, r.id))) {
                return kare(b).compress(Bitmap.CompressFormat.PNG, 100, f);
            }
        } catch (IOException e) {
            Log.w("Radyolar", "Logo alınamadı: " + r.logo, e);
            return false;
        }
    }
}
