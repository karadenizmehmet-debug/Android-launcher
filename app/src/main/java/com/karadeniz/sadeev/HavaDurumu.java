/*
 * Karadeniz Launcher — Akşehir hava durumu (Open-Meteo, CC BY 4.0)
 * Mehmet Karadeniz, 2026-2027
 */
package com.karadeniz.sadeev;

import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

final class HavaDurumu {

    static final class Hava {
        int derece, enYuksek, enDusuk, simge;
        String durum;
        /** Şimdiden başlayarak 24 saat */
        final List<Dilim> saatler = new ArrayList<>();
        /** Bugünden başlayarak 5 gün */
        final List<Dilim> gunler = new ArrayList<>();
    }

    /** Bir saat ya da bir gün. Saatte enDusuk kullanılmaz; yagis yüzde olarak ihtimaldir. */
    static final class Dilim {
        String ad;
        int derece, enDusuk, simge, yagis;
    }

    interface Dinleyici {
        /** Ana iş parçacığında çağrılır; veri eskiyince null gelir. */
        void degisti(Hava h);
    }

    private static final String ADRES = "https://api.open-meteo.com/v1/forecast?latitude=38.3575&longitude=31.4164"
            + "&current=temperature_2m,weather_code,is_day"
            + "&hourly=temperature_2m,weather_code,is_day,precipitation_probability"
            + "&daily=weather_code,temperature_2m_max,temperature_2m_min,precipitation_probability_max"
            + "&timezone=Europe%2FIstanbul&forecast_days=5";
    private static final long DK = 60000L;

    private final Dinleyici dinleyici;
    private final Handler ana = new Handler(Looper.getMainLooper());
    private final ExecutorService isci = Executors.newSingleThreadExecutor();
    private long sonraki;
    private long sonVeri;
    private boolean kapali;

    HavaDurumu(Dinleyici d) {
        dinleyici = d;
    }

    void kapat() {
        kapali = true;
        isci.shutdownNow();
    }

    /** Sık çağrılabilir: başarıda yarım saatte bir, hatada iki dakikada bir istek yapar. */
    void bak() {
        long simdi = SystemClock.elapsedRealtime();
        if (kapali || simdi < sonraki) return;
        sonraki = simdi + 2 * DK;
        isci.execute(() -> {
            Hava h = null;
            try {
                h = getir();
            } catch (Exception ignored) {
                // Bağlantı yok: eldeki veri üç saat daha gösterilir
            }
            final Hava sonuc = h;
            ana.post(() -> {
                if (kapali) return;
                long s = SystemClock.elapsedRealtime();
                if (sonuc != null) {
                    sonVeri = s;
                    sonraki = s + 30 * DK;
                    dinleyici.degisti(sonuc);
                } else if (s - sonVeri > 180 * DK) {
                    dinleyici.degisti(null);
                }
            });
        });
    }

    private static Hava getir() throws Exception {
        HttpURLConnection b = (HttpURLConnection) new URL(ADRES).openConnection();
        b.setConnectTimeout(15000);
        b.setReadTimeout(15000);
        try (InputStream g = b.getInputStream()) {
            ByteArrayOutputStream o = new ByteArrayOutputStream();
            byte[] t = new byte[4096];
            int n;
            while ((n = g.read(t)) > 0) o.write(t, 0, n);
            JSONObject j = new JSONObject(o.toString("UTF-8"));
            JSONObject s = j.getJSONObject("current"), d = j.getJSONObject("daily");
            Hava h = new Hava();
            h.derece = (int) Math.round(s.getDouble("temperature_2m"));
            h.enYuksek = (int) Math.round(d.getJSONArray("temperature_2m_max").getDouble(0));
            h.enDusuk = (int) Math.round(d.getJSONArray("temperature_2m_min").getDouble(0));
            int kod = s.getInt("weather_code");
            h.durum = durum(kod);
            h.simge = simge(kod, s.getInt("is_day") == 1);
            saatler(h, j.getJSONObject("hourly"), s.getString("time").substring(0, 13));
            gunler(h, d);
            return h;
        } finally {
            b.disconnect();
        }
    }

    private static void saatler(Hava h, JSONObject j, String simdi) throws Exception {
        JSONArray zaman = j.getJSONArray("time");
        for (int i = 0; i < zaman.length() && h.saatler.size() < 24; i++) {
            String z = zaman.getString(i);
            // Tarihler "2027-01-01T23:00" biçiminde; yazı sırası zaman sırasıyla aynı
            if (z.substring(0, 13).compareTo(simdi) < 0) continue;
            Dilim d = new Dilim();
            d.ad = h.saatler.isEmpty() ? "Şimdi" : z.substring(11, 16);
            d.derece = (int) Math.round(j.getJSONArray("temperature_2m").getDouble(i));
            d.simge = simge(j.getJSONArray("weather_code").getInt(i), j.getJSONArray("is_day").getInt(i) == 1);
            d.yagis = j.getJSONArray("precipitation_probability").optInt(i, 0);
            h.saatler.add(d);
        }
    }

    private static void gunler(Hava h, JSONObject j) throws Exception {
        Locale tr = new Locale("tr", "TR");
        JSONArray zaman = j.getJSONArray("time");
        for (int i = 0; i < zaman.length(); i++) {
            Dilim d = new Dilim();
            Date gun = new SimpleDateFormat("yyyy-MM-dd", tr).parse(zaman.getString(i));
            d.ad = i == 0 ? "Bugün" : new SimpleDateFormat("EEEE", tr).format(gun);
            d.derece = (int) Math.round(j.getJSONArray("temperature_2m_max").getDouble(i));
            d.enDusuk = (int) Math.round(j.getJSONArray("temperature_2m_min").getDouble(i));
            d.simge = simge(j.getJSONArray("weather_code").getInt(i), true);
            d.yagis = j.getJSONArray("precipitation_probability_max").optInt(i, 0);
            h.gunler.add(d);
        }
    }

    /** WMO hava kodları */
    private static String durum(int k) {
        if (k == 0) return "Açık";
        if (k == 1) return "Az bulutlu";
        if (k == 2) return "Parçalı bulutlu";
        if (k == 3) return "Kapalı";
        if (k <= 48) return "Sisli";
        if (k <= 57) return "Çiseleme";
        if (k <= 67) return "Yağmurlu";
        if (k >= 80 && k <= 82) return "Sağanak";
        return k <= 86 ? "Karlı" : "Fırtınalı";
    }

    private static int simge(int k, boolean gunduz) {
        if (k <= 1) return gunduz ? R.drawable.ios_gunes : R.drawable.ios_ay;
        if (k <= 3) return R.drawable.ios_bulut;
        if (k <= 48) return R.drawable.ios_sis;
        if (k <= 67 || (k >= 80 && k <= 82)) return R.drawable.ios_yagmur;
        return k <= 86 ? R.drawable.ios_kar : R.drawable.ios_firtina;
    }
}
