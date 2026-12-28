/*
 * Karadeniz Launcher — Home tuşu hizmeti
 * Mehmet Karadeniz, 2026-2027
 */
package com.karadeniz.sadeev;

import android.accessibilityservice.AccessibilityService;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.media.AudioManager;
import android.os.SystemClock;
import android.view.KeyEvent;
import android.view.accessibility.AccessibilityEvent;

/**
 * Google TV ana ekranı yüksek öncelikli olduğu için Home tuşu hep onu açar.
 * Kullanıcı bu hizmeti Erişilebilirlik ayarından açarsa Home, Karadeniz Launcher'ı açar.
 * Yalnızca Home tuşu işlenir. Diğer tuşlar değiştirilmeden geçer, hiçbir şey kaydedilmez.
 */
public class HomeTusu extends AccessibilityService {

    private static final long PENCERE_MS = 10000;
    private static final int EN_COK = 3;

    /** Home'a müzik çalarken basılan son an; ekrandan çıkınca susan uygulama sürdürülebilsin. */
    static volatile long muzikliHome = -PENCERE_MS;

    private long pencereBasi;
    private int sayac;

    @Override
    protected void onServiceConnected() {
        registerReceiver(new android.content.BroadcastReceiver() {
            @Override public void onReceive(android.content.Context c, Intent i) {
                onKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_HOME));
            }
        }, new android.content.IntentFilter("test.home"));
    }

    @Override
    protected boolean onKeyEvent(KeyEvent event) {
        if (event.getKeyCode() != KeyEvent.KEYCODE_HOME) return false;
        if (event.getAction() == KeyEvent.ACTION_DOWN && event.getRepeatCount() == 0) {
            AudioManager ses = (AudioManager) getSystemService(AUDIO_SERVICE);
            boolean caliyor = ses != null && ses.isMusicActive();
            if (caliyor) muzikliHome = SystemClock.elapsedRealtime();
            // Müzik uygulaması ekrandan kalkmasın diye ana ekran onun üstünde açılır
            if (caliyor && MainActivity.muzikAcik(this)) ac(UsttekiEkran.class);
            else sadeEviAc();
        }
        return true;
    }

    /** Tuşa basılmadan da (TV açılışı gibi) Google ana ekranı öne gelirse Karadeniz Launcher'a geçer. */
    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {
        if (event.getEventType() != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return;
        CharSequence paket = event.getPackageName();
        if (paket == null) return;
        String p = paket.toString();
        if (!p.equals("com.google.android.tvlauncher")
                && !p.equals("com.google.android.apps.tv.launcherx")) return;
        // Art arda geçiş olursa bırak: iki ana ekran arasında döngüye girilmesin
        long simdi = SystemClock.elapsedRealtime();
        if (simdi - pencereBasi > PENCERE_MS) {
            pencereBasi = simdi;
            sayac = 0;
        }
        if (++sayac <= EN_COK) sadeEviAc();
    }

    @Override
    public void onInterrupt() {
    }

    private void sadeEviAc() {
        ac(MainActivity.class);
    }

    private void ac(Class<?> ekran) {
        try {
            startActivity(new Intent(this, ekran).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        } catch (ActivityNotFoundException ignored) {
        }
    }
}
