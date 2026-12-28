/*
 * Karadeniz Launcher — PIN ile kilitlenen uygulamalar
 * Mehmet Karadeniz, 2026-2027
 */
package com.karadeniz.sadeev;

import android.content.SharedPreferences;
import android.os.SystemClock;

import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

final class Kilit {

    private static final String LISTE = "kilitli";
    private static final String PIN = "kilit_pin";

    private final SharedPreferences ayar;
    private int yanlis;
    private long bekle;

    Kilit(SharedPreferences ayar) {
        this.ayar = ayar;
    }

    boolean pinVar() {
        return ayar.contains(PIN);
    }

    boolean kilitli(String paket) {
        return pinVar() && ayar.getStringSet(LISTE, new HashSet<>()).contains(paket);
    }

    void kilitle(String paket, boolean kilitle) {
        Set<String> s = new HashSet<>(ayar.getStringSet(LISTE, new HashSet<>()));
        if (kilitle) s.add(paket);
        else s.remove(paket);
        ayar.edit().putStringSet(LISTE, s).apply();
    }

    void pinKoy(String pin) {
        String tuz = Long.toHexString(new SecureRandom().nextLong());
        ayar.edit().putString(PIN, tuz + ":" + ozet(tuz, pin)).apply();
        yanlis = 0;
    }

    /** Beş yanlıştan sonra 30 saniye bekletir. */
    boolean dogru(String pin) {
        String[] k = ayar.getString(PIN, ":").split(":");
        if (beklemeSn() == 0 && k.length == 2 && k[1].equals(ozet(k[0], pin))) {
            yanlis = 0;
            return true;
        }
        if (++yanlis % 5 == 0) bekle = SystemClock.elapsedRealtime() + 30000;
        return false;
    }

    int beklemeSn() {
        return (int) Math.max(0, (bekle - SystemClock.elapsedRealtime() + 999) / 1000);
    }

    private static String ozet(String tuz, String pin) {
        try {
            StringBuilder s = new StringBuilder();
            for (byte b : MessageDigest.getInstance("SHA-256").digest((tuz + pin).getBytes("UTF-8"))) {
                s.append(String.format(Locale.US, "%02x", b & 0xff));
            }
            return s.toString();
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }
}
