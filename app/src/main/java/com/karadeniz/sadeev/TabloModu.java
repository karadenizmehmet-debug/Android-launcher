package com.karadeniz.sadeev;

import android.graphics.Bitmap;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;

import java.util.ArrayList;
import java.util.List;

/** Uzun süre dokunulmayınca TV'yi çerçeveli bir tabloya çevirir; ayarları da burada. */
final class TabloModu extends Bolum {

    TabloModu(MainActivity ev) {
        super(ev);
    }

    private static final String KEY_MIN = "tablo_dakika";
    private static final String KEY_FRAME = "tablo_cercevesi";
    static final String KEY_PICKS = "tablo_secilen";
    private static final String KEY_NOW = "tablo_gorseli";
    private static final String KEY_STEP = "tablo_degisim";
    private static final String KEY_FILL = "tablo_sigdir";
    private static final int[] MIN = {0, 3, 5, 10, 15, 30, 60};
    private static final int[] STEP = {0, 1, 5, 10, 30, 60, 180, 1440};

    /** Ekrandaki tablo; kapalıyken null */
    private Tablo tablo;
    /** Son istenen boyama; hızlı tuş basışlarında eskiler atlanır */
    private volatile int paintNo;
    private final Runnable start = this::show;
    private final Runnable next = () -> stepArt(1);

    void restart() {
        cancel();
        if (tablo == null && minutesSet() > 0) ev.handler.postDelayed(start, minutesSet() * 60000L);
        scheduleNext();
    }

    void cancel() {
        ev.handler.removeCallbacks(start);
        ev.handler.removeCallbacks(next);
    }

    private void scheduleNext() {
        ev.handler.removeCallbacks(next);
        if (tablo != null && stepSet() > 0 && arts().size() > 1) ev.handler.postDelayed(next, stepSet() * 60000L);
    }

    int minutesSet() {
        return ev.prefs.getInt(KEY_MIN, 10);
    }

    private int stepSet() {
        return ev.prefs.getInt(KEY_STEP, 30);
    }

    private int frame() {
        return Math.max(0, Math.min(Tablo.CERCEVE.length - 1, ev.prefs.getInt(KEY_FRAME, 2)));
    }

    private boolean fill() {
        return ev.prefs.getBoolean(KEY_FILL, false);
    }

    /** "Tablo modu" satırının yanında duran özet */
    String state() {
        return minutesSet() == 0 ? "Kapalı" : Tablo.CERCEVE[frame()].ad + ", " + minutes(minutesSet());
    }

    /** Çerçeve için ayrıca seçilen görseller. Boşsa tabloda arka plan durur. */
    private List<String> arts() {
        return ev.duvarKagidi.existing(ev.duvarKagidi.picks(KEY_PICKS));
    }

    private String art() {
        List<String> l = arts();
        if (l.isEmpty()) return ev.prefs.getString(DuvarKagidi.KEY_WALL, "");
        String now = ev.prefs.getString(KEY_NOW, null);
        return l.contains(now) ? now : l.get(0);
    }

    /** Saat ve yazılar da gider, yalnız çerçeveli resim kalır. */
    private void show() {
        if (tablo != null) return;
        // Açık panel varken (QR, liste) bekle
        if (ev.yanPanel.panel != null) {
            ev.bostaEkrani.restartIdle();
            return;
        }
        boolean direct = ev.bostaEkrani.idle == null;
        if (direct) ev.bostaEkrani.startIdle();
        FrameLayout idle = ev.bostaEkrani.idle;
        idle.setKeepScreenOn(true);
        final View words = idle.getChildAt(0);
        if (direct) words.setAlpha(0f);
        tablo = new Tablo(ev);
        tablo.setAlpha(0f);
        idle.addView(tablo, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        paint(() -> {
            words.animate().alpha(0f).setDuration(800).start();
            tablo.animate().alpha(1f).setDuration(1200).start();
        });
        scheduleNext();
    }

    /** Boşta ekranı kapanınca çağrılır. */
    void closed() {
        tablo = null;
        ev.handler.removeCallbacks(next);
    }

    /** Resmi ve çerçeveyi arka planda birleştirir, hazır olunca ekrana koyar. */
    private void paint(final Runnable then) {
        final Tablo mine = tablo;
        final int no = ++paintNo;
        final int type = frame();
        final boolean fill = fill();
        final String id = art();
        final int w = ev.getResources().getDisplayMetrics().widthPixels;
        final int h = ev.getResources().getDisplayMetrics().heightPixels;
        ev.worker.execute(() -> {
            if (no != paintNo) return;
            Bitmap made = null;
            try {
                Bitmap art = ev.duvarKagidi.whole(id, w, h, fill);
                if (art != null) made = Tablo.boya(ev.getResources(), type, art, fill, w, h);
            } catch (OutOfMemoryError ignored) {
            }
            final Bitmap ready = made;
            ev.handler.post(() -> {
                if (ready == null || mine == null || tablo != mine || no != paintNo) return;
                mine.koy(ready);
                if (then != null) then.run();
            });
        });
    }

    private void repaint() {
        paint(() -> tablo.setAlpha(1f));
    }

    /** Sol ve sağ çerçeveyi, yukarı ve aşağı seçilen görseller arasında resmi değiştirir. */
    boolean key(int k, boolean fresh) {
        if (tablo == null) return false;
        if (k == KeyEvent.KEYCODE_DPAD_LEFT || k == KeyEvent.KEYCODE_DPAD_RIGHT) {
            if (!fresh) return true;
            int n = Tablo.CERCEVE.length;
            int to = (frame() + (k == KeyEvent.KEYCODE_DPAD_LEFT ? -1 : 1) + n) % n;
            ev.prefs.edit().putInt(KEY_FRAME, to).apply();
            repaint();
            toast(Tablo.CERCEVE[to].ad);
            return true;
        }
        if ((k == KeyEvent.KEYCODE_DPAD_UP || k == KeyEvent.KEYCODE_DPAD_DOWN) && arts().size() > 1) {
            if (fresh) stepArt(k == KeyEvent.KEYCODE_DPAD_UP ? -1 : 1);
            return true;
        }
        return false;
    }

    private void stepArt(int step) {
        List<String> l = arts();
        if (tablo == null || l.size() < 2) return;
        ev.prefs.edit().putString(KEY_NOW, l.get((l.indexOf(art()) + step + l.size()) % l.size())).apply();
        repaint();
        scheduleNext();
    }

    /** Arka plan değişti; tablo arka planı gösteriyorsa o da değişir. */
    void wallpaperChanged() {
        if (tablo != null && arts().isEmpty()) repaint();
    }

    private static int after(int[] all, int now) {
        for (int i = 0; i < all.length; i++) if (all[i] == now) return all[(i + 1) % all.length];
        return all[0];
    }

    void showSettings() {
        showSettings(0);
    }

    private void showSettings(int focus) {
        LinearLayout list = ev.yanPanel.openPanel("Tablo modu",
                "Tablo açıkken sol ve sağ tuşları çerçeveyi, yukarı ve aşağı tuşları resmi değiştirir.");
        ev.yanPanel.panelBack = ev.ayarlar::showSettings;
        list.addView(panelRow(ev.getDrawable(R.drawable.ios_cal), true, "Şimdi göster", () -> {
            ev.yanPanel.closePanel();
            show();
        }));
        list.addView(panelRow(ev.getDrawable(R.drawable.ios_saat), true, "Başlama süresi: " + minutes(minutesSet()), () -> {
            ev.prefs.edit().putInt(KEY_MIN, after(MIN, minutesSet())).apply();
            ev.bostaEkrani.restartIdle();
            showSettings(1);
        }));
        final int n = arts().size();
        list.addView(panelRow(ev.getDrawable(R.drawable.ios_resim), true,
                "Görseller: " + (n == 0 ? "arka planla aynı" : n + " seçili"), ev.duvarSecici::pickForTablo));
        list.addView(panelRow(ev.getDrawable(R.drawable.ios_satir), true, "Çerçeve: " + Tablo.CERCEVE[frame()].ad, this::showFrames));
        list.addView(panelRow(ev.getDrawable(R.drawable.ios_resim), true, "Resim: " + (fill() ? "ekrana sığdır" : "gerçek boyut"), () -> {
            ev.prefs.edit().putBoolean(KEY_FILL, !fill()).apply();
            showSettings(4);
        }));
        if (n > 1) list.addView(panelRow(ev.getDrawable(R.drawable.ios_saat), true,
                "Resim değişsin: " + (stepSet() == 0 ? "Kapalı" : minutes(stepSet())), () -> {
            ev.prefs.edit().putInt(KEY_STEP, after(STEP, stepSet())).apply();
            showSettings(5);
        }));
        list.getChildAt(focus).requestFocus();
    }

    private void showFrames() {
        LinearLayout list = ev.yanPanel.openPanel("Çerçeve", "OK ile seç, bitince Geri'ye bas.");
        ev.yanPanel.panelBack = () -> showSettings(3);
        final List<ImageView> marks = new ArrayList<>();
        for (int i = 0; i < Tablo.CERCEVE.length; i++) {
            final int type = i;
            final ImageView mark = mark(type == frame());
            marks.add(mark);
            int small = Tablo.CERCEVE[i].kucuk;
            LinearLayout r = panelRow(ev.getDrawable(small == 0 ? R.drawable.ios_resim : small), small == 0, Tablo.CERCEVE[i].ad, () -> {
                ev.prefs.edit().putInt(KEY_FRAME, type).apply();
                for (ImageView m : marks) m.setVisibility(m == mark ? View.VISIBLE : View.INVISIBLE);
            });
            LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) r.getChildAt(0).getLayoutParams();
            lp.width = dp(64);
            lp.height = dp(small == 0 ? 20 : 36);
            r.addView(mark, new LinearLayout.LayoutParams(dp(18), dp(18)));
            list.addView(r);
        }
        list.getChildAt(frame()).requestFocus();
    }
}
