/*
 * Karadeniz Launcher — Akşehir hava durumu (Open-Meteo, CC BY 4.0)
 * Mehmet Karadeniz, 2026-2027
 */
package com.karadeniz.sadeev;

import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;

import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

final class HavaDurumu {

    static final class Hava {
        int derece, enYuksek, enDusuk, simge;
        String durum;
    }

    interface Dinleyici {
        /** Ana iş parçacığında çağrılır; veri eskiyince null gelir. */
        void degisti(Hava h);
    }

    private static final String ADRES = "https://api.open-meteo.com/v1/forecast?latitude=38.3575&longitude=31.4164"
            + "&current=temperature_2m,weather_code,is_day&daily=temperature_2m_max,temperature_2m_min"
            + "&timezone=Europe%2FIstanbul&forecast_days=1";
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
            yorumla(h, s.getInt("weather_code"), s.getInt("is_day") == 1);
            return h;
        } finally {
            b.disconnect();
        }
    }

    /** WMO hava kodları. */
    private static void yorumla(Hava h, int k, boolean gunduz) {
        if (k <= 1) {
            h.durum = k == 0 ? "Açık" : "Az bulutlu";
            h.simge = gunduz ? R.drawable.ios_gunes : R.drawable.ios_ay;
        } else if (k <= 3) {
            h.durum = k == 2 ? "Parçalı bulutlu" : "Kapalı";
            h.simge = R.drawable.ios_bulut;
        } else if (k <= 48) {
            h.durum = "Sisli";
            h.simge = R.drawable.ios_sis;
        } else if (k <= 67 || (k >= 80 && k <= 82)) {
            h.durum = k <= 57 ? "Çiseleme" : k <= 67 ? "Yağmurlu" : "Sağanak";
            h.simge = R.drawable.ios_yagmur;
        } else if (k <= 86) {
            h.durum = "Karlı";
            h.simge = R.drawable.ios_kar;
        } else {
            h.durum = "Fırtınalı";
            h.simge = R.drawable.ios_firtina;
        }
    }
}
