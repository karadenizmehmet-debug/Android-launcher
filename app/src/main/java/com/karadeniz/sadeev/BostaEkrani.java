package com.karadeniz.sadeev;

import android.text.TextUtils;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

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

    /** Tablo bu süre boyunca TV'nin kendi ekran koruyucusunu bekletir, sonra TV kendi hâline kalır. */
    private static final long AWAKE_MS = 4 * 3600000L;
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
        ev.tabloModu.restart();
    }

    void cancelTimers() {
        ev.handler.removeCallbacks(idleStart);
        ev.tabloModu.cancel();
    }

    /** Kutucuklar ve düğmeler gider; duvar kâğıdı, büyük saat ve çalan şarkı kalır. */
    void startIdle() {
        if (idle != null) return;
        // Açık panel varken (QR, liste) bekle
        if (ev.yanPanel.panel != null) {
            restartIdle();
            return;
        }
        ev.anaEkran.nameUnder(ev.anaEkran.shelf, null);
        idle = new FrameLayout(ev);
        // Tablo gelmeden TV'nin ekran koruyucusu araya girmesin
        idle.setKeepScreenOn(ev.tabloModu.minutesSet() > 0);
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
        ev.tabloModu.closed();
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
