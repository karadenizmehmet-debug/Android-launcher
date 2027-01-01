/*
 * K Launcher — Android TV için sade ana ekran (launcher)
 * Mehmet Karadeniz, 2026-2027
 */
package com.karadeniz.sadeev;

import android.app.Activity;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.KeyEvent;
import android.view.View;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Yaşam döngüsü ve kumanda tuşları. Ekrandaki her iş kendi bölümünde durur. */
public class MainActivity extends Activity {

    final AnaEkran anaEkran = new AnaEkran(this);
    final DuvarKagidi duvarKagidi = new DuvarKagidi(this);
    final DuvarSecici duvarSecici = new DuvarSecici(this);
    final HavaPaneli havaPaneli = new HavaPaneli(this);
    final BostaEkrani bostaEkrani = new BostaEkrani(this);
    final Ayarlar ayarlar = new Ayarlar(this);
    final Oynatici oynatici = new Oynatici(this);
    final Kaynaklar kaynaklar = new Kaynaklar(this);
    final RadyoBolumu radyoBolumu = new RadyoBolumu(this);
    final Kutucuklar kutucuklar = new Kutucuklar(this);
    final Uygulamalar uygulamalar = new Uygulamalar(this);
    final YanPanel yanPanel = new YanPanel(this);
    final PinEkrani pinEkrani = new PinEkrani(this);

    static final String PREFS = "sadeev";
    static final String KEY_INIT = "init";

    SharedPreferences prefs;
    PackageManager pm;
    Guncelleyici updater;
    private HavaDurumu weather;
    Kilit locks;
    Calan media;
    /** Boşta ekranını kapatan tuş; bırakılana kadar başka işe yaramasın */
    private int swallowKey;
    final ExecutorService worker = Executors.newSingleThreadExecutor();
    final Handler handler = new Handler(Looper.getMainLooper());

    private final Runnable clockTick = new Runnable() {
        @Override
        public void run() {
            anaEkran.updateClock();
            weather.bak();
            duvarKagidi.slideIfDue();
            duvarSecici.checkInbox();
            handler.postDelayed(this, 15000);
        }
    };

    private final BroadcastReceiver packageReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            kutucuklar.buildRow(false);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        prefs = getSharedPreferences(PREFS, MODE_PRIVATE);
        pm = getPackageManager();
        // 3.0 ve öncesindeki gece / gündüz seçimi: gündüz kullanan aynı arka planı görmeye devam etsin
        if (prefs.contains("night")) {
            boolean day = !prefs.getBoolean("night", true) && prefs.getString(DuvarKagidi.KEY_WALL, "").isEmpty();
            prefs.edit().remove("night").putString(DuvarKagidi.KEY_WALL, day ? "gunduz" : prefs.getString(DuvarKagidi.KEY_WALL, "")).apply();
        }
        radyoBolumu.moveOldRadios();
        locks = new Kilit(prefs);
        weather = new HavaDurumu(havaPaneli::showWeather);
        media = new Calan(this, oynatici::showMedia);

        if (!prefs.getBoolean(KEY_INIT, false)) {
            uygulamalar.seedFavorites();
        }

        IntentFilter filter = new IntentFilter();
        filter.addAction(Intent.ACTION_PACKAGE_ADDED);
        filter.addAction(Intent.ACTION_PACKAGE_REMOVED);
        filter.addAction(Intent.ACTION_PACKAGE_CHANGED);
        filter.addDataScheme("package");
        registerReceiver(packageReceiver, filter);

        updater = new Guncelleyici(this, new Guncelleyici.Dinleyici() {
            @Override
            public void degisti(Guncelleyici.Asama asama, String mesaj, int yuzde) {
                anaEkran.showUpdate(asama, mesaj);
            }
        });
        anaEkran.buildUi();
        if (savedInstanceState == null) duvarSecici.receivePhotos(getIntent());
    }

    @Override
    protected void onResume() {
        super.onResume();
        updater.bak();
        // Arka plan, müzik üstünde açılan ekrandan değiştirilmiş olabilir
        duvarKagidi.applyWallpaper();
        radyoBolumu.showRadioPill(oynatici.mediaCard.getVisibility() != View.VISIBLE);
        media.basla(Uygulamalar.inBackground(this, Uygulamalar.lastLaunched) ? Uygulamalar.lastLaunched : null);
        handler.removeCallbacks(clockTick);
        handler.post(clockTick);
        kutucuklar.buildRow(false);
        duvarSecici.checkInbox();
        bostaEkrani.restartIdle();
    }

    @Override
    protected void onPause() {
        super.onPause();
        media.dur();
        handler.removeCallbacks(clockTick);
        bostaEkrani.cancelTimers();
        bostaEkrani.stopIdle();
        // Ekrandan çıkınca telefona açılan kapı da kapansın
        if (duvarSecici.phone != null) yanPanel.closePanel();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        updater.kapat();
        weather.kapat();
        duvarSecici.stopPhone();
        worker.shutdown();
        try {
            unregisterReceiver(packageReceiver);
        } catch (IllegalArgumentException ignored) {
        }
    }

    @Override
    public void onBackPressed() {
        if (yanPanel.panel != null) {
            if (yanPanel.panelBack != null) yanPanel.panelBack.run();
            else yanPanel.closePanel();
            return;
        }
        // Ana ekranda geri tuşu yalnızca ilk kutucuğa döner.
        kutucuklar.focusFirstTile();
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        bostaEkrani.stopIdle();
        duvarSecici.receivePhotos(intent);
        if (yanPanel.panel != null) yanPanel.closePanel();
        kutucuklar.focusFirstTile();
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent e) {
        int k = e.getKeyCode();
        bostaEkrani.restartIdle();
        // Yukarı ve aşağı tuşları satır değiştirir; ilk satırın üstünde oynatıcı durur
        if (bostaEkrani.idle == null && yanPanel.panel == null && (k == KeyEvent.KEYCODE_DPAD_DOWN || k == KeyEvent.KEYCODE_DPAD_UP)
                && getCurrentFocus() != null && getCurrentFocus().getTag() instanceof String
                && kutucuklar.findTile(getCurrentFocus().getTag()) == getCurrentFocus()) {
            int to = kutucuklar.shownRow + (k == KeyEvent.KEYCODE_DPAD_DOWN ? 1 : -1);
            if (to >= uygulamalar.rowCount()) return true;
            if (to >= 0) {
                if (e.getAction() == KeyEvent.ACTION_DOWN) kutucuklar.stepRow(to);
                return true;
            }
            // İlk satırdan yukarısı oynatıcı ya da radyo; üst şeride oradan geçilir
            if (e.getAction() == KeyEvent.ACTION_DOWN) {
                (oynatici.mediaCard.getVisibility() == View.VISIBLE ? oynatici.mediaPlayKey : radyoBolumu.radioPill).requestFocus();
            }
            return true;
        }
        boolean fresh = e.getAction() == KeyEvent.ACTION_DOWN && e.getRepeatCount() == 0;
        if (swallowKey != 0 && k == swallowKey && !fresh) {
            if (e.getAction() == KeyEvent.ACTION_UP) swallowKey = 0;
            return true;
        }
        // Tablo duvardayken sol ve sağ tuşları çerçeveyi değiştirir
        if (bostaEkrani.tabloOpen() && (k == KeyEvent.KEYCODE_DPAD_LEFT || k == KeyEvent.KEYCODE_DPAD_RIGHT)) {
            if (fresh) bostaEkrani.stepFrame(k == KeyEvent.KEYCODE_DPAD_LEFT ? -1 : 1);
            return true;
        }
        // Ses ve müzik tuşları boşta ekranını kapatmaz; diğer ilk tuş yalnızca ana ekranı geri getirir
        if (bostaEkrani.idle != null && !BostaEkrani.isSoundKey(k)) {
            if (fresh) {
                swallowKey = k;
                bostaEkrani.stopIdle();
            }
            return true;
        }
        if (pinEkrani.pinInput != null) {
            // PIN, kumandanın rakam tuşlarıyla da yazılır
            int d = k >= KeyEvent.KEYCODE_0 && k <= KeyEvent.KEYCODE_9 ? k - KeyEvent.KEYCODE_0
                    : k >= KeyEvent.KEYCODE_NUMPAD_0 && k <= KeyEvent.KEYCODE_NUMPAD_9 ? k - KeyEvent.KEYCODE_NUMPAD_0 : -1;
            if (d >= 0) {
                if (e.getAction() == KeyEvent.ACTION_DOWN && e.getRepeatCount() == 0) pinEkrani.pinInput.digit(d);
                return true;
            }
        }
        return super.dispatchKeyEvent(e);
    }

    @Override
    public void onRequestPermissionsResult(int code, String[] names, int[] results) {
        super.onRequestPermissionsResult(code, names, results);
        if (code != DuvarSecici.ASK_PHOTOS) return;
        if (Fotograflar.izinVar(this)) {
            prefs.edit().putBoolean(DuvarSecici.KEY_INBOX, true).apply();
            duvarSecici.checkInbox();
        } else {
            anaEkran.toast("İzin verilmedi. QR ile göndermek izinsiz de çalışır");
        }
        if (duvarSecici.uploadsOpen) duvarSecici.showUploads();
    }

    /** Öndeki uygulama, ana ekranda da çalması istenen bir müzik uygulaması mı? */
    static boolean muzikAcik(Context c) {
        for (String p : Calan.calanlar(c)) if (Uygulamalar.inBackground(c, p)) return true;
        return Uygulamalar.inBackground(c, Uygulamalar.lastLaunched);
    }
}
