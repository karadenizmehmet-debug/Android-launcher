package com.karadeniz.sadeev;

import android.graphics.Bitmap;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

/** Kumandaya dokunulmayınca kalan sade ekran. */
final class BostaEkrani extends Bolum {

    BostaEkrani(MainActivity ev) {
        super(ev);
    }

    static final String KEY_IDLE_MIN = "bosta_dakika";
    static final int IDLE_DEFAULT = 3;
    private static final int[] IDLE_MIN = {0, 1, 2, 3, 5, 10, 15, 30};
    /** Boşta ekranı; kapalıyken null */
    FrameLayout idle;
    private TextView idleClock;
    private TextView idleDate;
    private TextView idleWeather;
    private LinearLayout idleSong;
    private ImageView idleArt;
    private TextView idleTitle;
    private TextView idleArtist;
    private String idleMinute = "";
    private final Runnable idleStart = this::startIdle;

    private static final String KEY_TABLO_MIN = "tablo_dakika";
    private static final String KEY_TABLO_FRAME = "tablo_cercevesi";
    private static final int TABLO_DEFAULT = 10;
    private static final int FRAME_DEFAULT = 2;
    private static final int[] TABLO_MIN = {0, 3, 5, 10, 15, 30, 60};
    /** Tablo bu süre boyunca TV'nin kendi ekran koruyucusunu bekletir, sonra TV kendi hâline kalır. */
    private static final long AWAKE_MS = 4 * 3600000L;
    /** Duvardaki resim; kapalıyken null */
    private Tablo tablo;
    private final Runnable tabloStart = this::startTablo;
    private final Runnable letSleep = () -> {
        if (idle != null) idle.setKeepScreenOn(false);
    };

    static boolean isSoundKey(int k) {
        switch (k) {
            case KeyEvent.KEYCODE_VOLUME_UP:
            case KeyEvent.KEYCODE_VOLUME_DOWN:
            case KeyEvent.KEYCODE_VOLUME_MUTE:
            case KeyEvent.KEYCODE_MUTE:
            case KeyEvent.KEYCODE_MEDIA_PLAY:
            case KeyEvent.KEYCODE_MEDIA_PAUSE:
            case KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE:
            case KeyEvent.KEYCODE_MEDIA_STOP:
            case KeyEvent.KEYCODE_MEDIA_NEXT:
            case KeyEvent.KEYCODE_MEDIA_PREVIOUS:
                return true;
            default:
                return false;
        }
    }

    void restartIdle() {
        cancelTimers();
        int min = ev.prefs.getInt(KEY_IDLE_MIN, IDLE_DEFAULT);
        if (min > 0) ev.handler.postDelayed(idleStart, min * 60000L);
        int wall = tabloMin();
        if (wall > 0) ev.handler.postDelayed(tabloStart, wall * 60000L);
    }

    void cancelTimers() {
        ev.handler.removeCallbacks(idleStart);
        ev.handler.removeCallbacks(tabloStart);
    }

    private int tabloMin() {
        return ev.prefs.getInt(KEY_TABLO_MIN, TABLO_DEFAULT);
    }

    private int frame() {
        return Math.max(0, Math.min(Tablo.CERCEVE.length - 1, ev.prefs.getInt(KEY_TABLO_FRAME, FRAME_DEFAULT)));
    }

    /** "Tablo modu" satırının yanında duran özet */
    String tabloState() {
        return tabloMin() == 0 ? "Kapalı" : Tablo.CERCEVE[frame()] + ", " + minutes(tabloMin());
    }

    boolean tabloOpen() {
        return tablo != null;
    }

    /** Saat ve yazılar da gider; görsel duvarda asılı bir resim gibi kalır. */
    private void startTablo() {
        if (tablo != null || ev.duvarKagidi.shown == null) return;
        // Açık panel varken (QR, liste) bekle
        if (ev.yanPanel.panel != null) {
            restartIdle();
            return;
        }
        boolean direct = idle == null;
        if (direct) startIdle();
        idle.setKeepScreenOn(true);
        final View words = idle.getChildAt(0);
        if (direct) words.setAlpha(0f);
        tablo = new Tablo(ev);
        tablo.setAlpha(0f);
        idle.addView(tablo, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        paintFrame(() -> {
            words.animate().alpha(0f).setDuration(800).start();
            tablo.animate().alpha(1f).setDuration(1200).start();
        });
    }

    /** Duvarı ve çerçeveyi arka planda boyar, hazır olunca asar. */
    private void paintFrame(final Runnable then) {
        final Tablo mine = tablo;
        final int type = frame();
        final Bitmap art = ev.duvarKagidi.shown;
        final File file = ev.duvarKagidi.shownFile();
        final int w = ev.getResources().getDisplayMetrics().widthPixels;
        final int h = ev.getResources().getDisplayMetrics().heightPixels;
        ev.worker.execute(() -> {
            Tablo.Sahne s;
            try {
                s = Tablo.boya(type, type == 0 ? art : ev.duvarKagidi.whole(art, file, h), w, h);
            } catch (OutOfMemoryError e) {
                s = Tablo.boya(0, art, w, h);
            }
            final Tablo.Sahne ready = s;
            ev.handler.post(() -> {
                if (tablo != mine || mine == null || type != frame() || art != ev.duvarKagidi.shown) return;
                mine.koy(ready);
                if (then != null) then.run();
            });
        });
    }

    void stepFrame(int step) {
        int n = Tablo.CERCEVE.length;
        int to = (frame() + step + n) % n;
        ev.prefs.edit().putInt(KEY_TABLO_FRAME, to).apply();
        paintFrame(() -> tablo.setAlpha(1f));
        toast(Tablo.CERCEVE[to]);
    }

    /** Sırayla değişen arka plan tablodaki resmi de değiştirir. */
    void refreshTablo() {
        if (tablo != null) paintFrame(() -> tablo.setAlpha(1f));
    }

    void showTabloSettings() {
        LinearLayout list = ev.yanPanel.openPanel("Tablo modu",
                "Kumandaya dokunulmayınca TV çerçeveli bir tablo gibi durur. Tablo açıkken sol ve sağ tuşları çerçeveyi değiştirir.");
        ev.yanPanel.panelBack = ev.ayarlar::showSettings;
        list.addView(panelRow(ev.getDrawable(R.drawable.ios_cal), true, "Şimdi göster", () -> {
            ev.yanPanel.closePanel();
            startTablo();
        }));
        list.addView(panelRow(ev.getDrawable(R.drawable.ios_saat), true, "Süre: " + minutes(tabloMin()), () -> {
            int next = 0;
            for (int i = 0; i < TABLO_MIN.length; i++) if (TABLO_MIN[i] == tabloMin()) next = (i + 1) % TABLO_MIN.length;
            ev.prefs.edit().putInt(KEY_TABLO_MIN, TABLO_MIN[next]).apply();
            restartIdle();
            showTabloSettings();
            ((LinearLayout) ev.yanPanel.panel.findViewWithTag("tablo")).getChildAt(1).requestFocus();
        }));
        list.setTag("tablo");
        final List<ImageView> marks = new ArrayList<>();
        for (int i = 0; i < Tablo.CERCEVE.length; i++) {
            final int type = i;
            final ImageView mark = mark(type == frame());
            marks.add(mark);
            LinearLayout r = panelRow(ev.getDrawable(R.drawable.ios_resim), true, Tablo.CERCEVE[i], () -> {
                ev.prefs.edit().putInt(KEY_TABLO_FRAME, type).apply();
                for (ImageView m : marks) m.setVisibility(m == mark ? View.VISIBLE : View.INVISIBLE);
            });
            r.addView(mark, new LinearLayout.LayoutParams(dp(18), dp(18)));
            list.addView(r);
        }
        list.getChildAt(0).requestFocus();
    }

    /** Kutucuklar ve düğmeler gider; duvar kâğıdı, büyük saat ve çalan şarkı kalır. */
    private void startIdle() {
        if (idle != null) return;
        // Açık panel varken (QR, liste) bekle
        if (ev.yanPanel.panel != null) {
            restartIdle();
            return;
        }
        ev.anaEkran.nameUnder(ev.anaEkran.shelf, null);
        idle = new FrameLayout(ev);
        // Tablo gelmeden TV'nin ekran koruyucusu araya girmesin
        idle.setKeepScreenOn(tabloMin() > 0);
        ev.handler.removeCallbacks(letSleep);
        ev.handler.postDelayed(letSleep, AWAKE_MS);
        LinearLayout box = new LinearLayout(ev);
        box.setOrientation(LinearLayout.VERTICAL);
        // Saatin parıltısı kutunun kenarında düz kesilmesin
        idle.setClipChildren(false);
        box.setClipChildren(false);
        idleClock = ev.anaEkran.clock(136);
        box.addView(idleClock);
        idleDate = shadowText("", 26, true);
        idleDate.setTypeface(font("orta"));
        idleDate.setPadding(0, dp(12), 0, 0);
        box.addView(idleDate);
        idleWeather = shadowText("", 19, false);
        idleWeather.setTypeface(font("orta"));
        idleWeather.setPadding(0, dp(4), 0, 0);
        box.addView(idleWeather);

        idleSong = new LinearLayout(ev);
        idleSong.setGravity(Gravity.CENTER_VERTICAL);
        idleSong.setPadding(0, dp(22), 0, 0);
        idleArt = new ImageView(ev);
        idleArt.setScaleType(ImageView.ScaleType.CENTER_CROP);
        idleArt.setOutlineProvider(rounded(dp(10)));
        idleArt.setClipToOutline(true);
        LinearLayout.LayoutParams alp = new LinearLayout.LayoutParams(dp(60), dp(60));
        alp.rightMargin = dp(16);
        idleSong.addView(idleArt, alp);
        LinearLayout words = new LinearLayout(ev);
        words.setOrientation(LinearLayout.VERTICAL);
        idleTitle = shadowText("", 20, true);
        idleTitle.setEllipsize(TextUtils.TruncateAt.END);
        idleArtist = shadowText("", 15, false);
        idleArtist.setEllipsize(TextUtils.TruncateAt.END);
        words.addView(idleTitle);
        words.addView(idleArtist);
        idleSong.addView(words, new LinearLayout.LayoutParams(dp(560), ViewGroup.LayoutParams.WRAP_CONTENT));
        box.addView(idleSong);
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.TOP | Gravity.START);
        lp.setMargins(dp(48), dp(36), 0, 0);
        idle.addView(box, lp);
        idle.setAlpha(0f);
        ev.anaEkran.root.addView(idle, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        idleMinute = "";
        updateIdle();
        idle.animate().alpha(1f).setDuration(700).start();
        for (View v : homeParts()) v.animate().alpha(0f).setDuration(500).start();
    }

    void stopIdle() {
        if (idle == null) return;
        final View old = idle;
        idle = null;
        tablo = null;
        old.animate().alpha(0f).setDuration(200).withEndAction(() -> ev.anaEkran.root.removeView(old)).start();
        for (View v : homeParts()) v.animate().alpha(v == ev.anaEkran.footer ? 0.7f : 1f).setDuration(200).start();
    }

    private View[] homeParts() {
        return new View[]{ev.anaEkran.shelf, ev.anaEkran.brand, ev.anaEkran.headerPill, ev.anaEkran.footer};
    }

    void updateIdle() {
        if (idle == null) return;
        String minute = ev.anaEkran.clockView.getText().toString();
        if (!minute.equals(idleMinute)) {
            idleMinute = minute;
            idleClock.setText(minute);
            idleDate.setText(ev.anaEkran.dateView.getText());
            // Yazılar saatlerce aynı noktada durup ekranda iz bırakmasın
            View box = idle.getChildAt(0);
            box.setTranslationX((float) (Math.random() * dp(48)));
            box.setTranslationY((float) (Math.random() * dp(28)));
        }
        idleWeather.setText(ev.havaPaneli.weatherNow == null ? "" : "Akşehir " + ev.havaPaneli.weatherNow.derece + "°, " + ev.havaPaneli.weatherNow.durum.toLowerCase(TR));
        Calan.Parca p = ev.oynatici.mediaNow;
        boolean song = p != null && p.caliyor;
        idleSong.setVisibility(song ? View.VISIBLE : View.GONE);
        if (!song) return;
        setIfNew(idleTitle, ev.oynatici.mediaTitle.getText().toString());
        setIfNew(idleArtist, p.paket == null ? "" : ev.oynatici.mediaArtist.getText().toString());
        idleArt.setVisibility(p.kapak == null ? View.GONE : View.VISIBLE);
        if (p.kapak != null) idleArt.setImageBitmap(p.kapak);
    }

    void showIdleSettings() {
        LinearLayout list = ev.yanPanel.openPanel("Boşta ekranı", "Kumandaya dokunulmayınca yalnız saat, hava ve çalan şarkı kalır.");
        ev.yanPanel.panelBack = ev.ayarlar::showSettings;
        list.addView(panelRow(ev.getDrawable(R.drawable.ios_cal), true, "Şimdi göster", () -> {
            ev.yanPanel.closePanel();
            startIdle();
        }));
        int now = ev.prefs.getInt(KEY_IDLE_MIN, IDLE_DEFAULT);
        final List<ImageView> marks = new ArrayList<>();
        for (final int m : IDLE_MIN) {
            final ImageView mark = mark(m == now);
            marks.add(mark);
            LinearLayout r = panelRow(ev.getDrawable(R.drawable.ios_saat), true, minutes(m), () -> {
                ev.prefs.edit().putInt(KEY_IDLE_MIN, m).apply();
                for (ImageView i : marks) i.setVisibility(i == mark ? View.VISIBLE : View.INVISIBLE);
                restartIdle();
            });
            r.addView(mark, new LinearLayout.LayoutParams(dp(18), dp(18)));
            list.addView(r);
        }
        list.getChildAt(0).requestFocus();
    }
}
