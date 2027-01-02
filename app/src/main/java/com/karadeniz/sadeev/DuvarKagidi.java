package com.karadeniz.sadeev;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.TransitionDrawable;
import android.widget.ImageView;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Duvar kâğıdını açar ve sırayla değiştirir. */
final class DuvarKagidi extends Bolum {

    DuvarKagidi(MainActivity ev) {
        super(ev);
    }

    static final String KEY_WALL = "duvar";
    /** Yüklenen fotoğraf seçiliyse KEY_WALL bu ekle başlar. */
    static final String FILE_PREFIX = "f:";
    static final String KEY_SLIDE_MIN = "sira_dakika";
    static final String KEY_SLIDE_FROM = "sira_kaynak";
    static final String KEY_SLIDE_AT = "sira_son";
    static final String KEY_SLIDE_PICKS = "sira_secilen";
    static final int FROM_PICKS = 3;

    /** Kayıtlı ad, görünen ad, 4K görsel, küçük önizleme. Kaynaklar README'de. */
    static final Object[][] WALLS = {
            {"gunduz", "Gündüz dalgaları", R.drawable.wall_day, R.drawable.kucuk_gunduz},
            {"kutup_isigi", "Kutup ışığı", R.drawable.duvar_kutup_isigi, R.drawable.kucuk_kutup_isigi},
            {"deniz_kayasi", "Deniz kayası", R.drawable.duvar_deniz_kayasi, R.drawable.kucuk_deniz_kayasi},
            {"yildizli_dag", "Yıldızlı dağ", R.drawable.duvar_yildizli_dag, R.drawable.kucuk_yildizli_dag},
            {"vadi", "Vadi", R.drawable.duvar_vadi, R.drawable.kucuk_vadi},
            {"iskele", "Gün batımında iskele", R.drawable.duvar_iskele, R.drawable.kucuk_iskele},
            {"dalga", "Dalga ve kumsal", R.drawable.duvar_dalga, R.drawable.kucuk_dalga},
            {"gol", "Göl ve dağlar", R.drawable.duvar_gol, R.drawable.kucuk_gol},
            {"karli_zirve", "Karlı zirve", R.drawable.duvar_karli_zirve, R.drawable.kucuk_karli_zirve},
            {"kumul", "Kumul", R.drawable.duvar_kumul, R.drawable.kucuk_kumul},
            {"egrelti", "Eğrelti otu", R.drawable.duvar_egrelti, R.drawable.kucuk_egrelti},
            {"yildiz_cicegi", "Yıldız çiçeği", R.drawable.duvar_yildiz_cicegi, R.drawable.kucuk_yildiz_cicegi},
    };

    /** Yalnız tablo modunda seçilen ünlü tablolar. Telif süreleri dolmuştur, kaynakları README'de. */
    static final Object[][] TABLOLAR = {
            {"t_mona", "Mona Lisa, Leonardo da Vinci", R.drawable.tablo_mona, R.drawable.tablok_mona},
            {"t_yildizli", "Yıldızlı Gece, Vincent van Gogh", R.drawable.tablo_yildizli, R.drawable.tablok_yildizli},
            {"t_inci", "İnci Küpeli Kız, Johannes Vermeer", R.drawable.tablo_inci, R.drawable.tablok_inci},
            {"t_kaplumbaga", "Kaplumbağa Terbiyecisi, Osman Hamdi Bey", R.drawable.tablo_kaplumbaga, R.drawable.tablok_kaplumbaga},
            {"t_yemek", "Son Akşam Yemeği, Leonardo da Vinci", R.drawable.tablo_yemek, R.drawable.tablok_yemek},
            {"t_dalga", "Kanagawa'nın Büyük Dalgası, Hokusai", R.drawable.tablo_dalga, R.drawable.tablok_dalga},
            {"t_ciglik", "Çığlık, Edvard Munch", R.drawable.tablo_ciglik, R.drawable.tablok_ciglik},
            {"t_opucuk", "Öpücük, Gustav Klimt", R.drawable.tablo_opucuk, R.drawable.tablok_opucuk},
            {"t_gece", "Gece Devriyesi, Rembrandt", R.drawable.tablo_gece, R.drawable.tablok_gece},
            {"t_izlenim", "İzlenim: Gün Doğumu, Claude Monet", R.drawable.tablo_izlenim, R.drawable.tablok_izlenim},
    };

    ImageView wallpaper;
    private String wallShown = "";
    /** Panellerin rengi: ekrandaki fotoğrafın koyultulmuş ortalaması. */
    int panelColor = Color.rgb(20, 27, 40);

    /** Seçili arka planı ekran boyutunda, arayüzü bekletmeden açar. */
    void applyWallpaper() {
        String chosen = ev.prefs.getString(KEY_WALL, "");
        int res = R.drawable.wall_night;
        File photo = null;
        if (chosen.startsWith(FILE_PREFIX)) {
            File f = Fotograflar.dosya(ev, chosen.substring(FILE_PREFIX.length()));
            if (f.isFile()) photo = f;
            else chosen = "";
        } else {
            for (Object[] w : WALLS) if (w[0].equals(chosen)) res = (Integer) w[2];
        }
        final String key = chosen.isEmpty() ? "gece" : chosen;
        if (key.equals(wallShown)) return;
        wallShown = key;
        final int id = res;
        final File file = photo;
        final int w = ev.getResources().getDisplayMetrics().widthPixels;
        final int h = ev.getResources().getDisplayMetrics().heightPixels;
        ev.worker.execute(() -> {
            Bitmap ready = null;
            try {
                ready = decodeCover(id, file, w, h);
            } catch (OutOfMemoryError ignored) {
            }
            final Bitmap b = ready;
            final int tone = b == null ? panelColor : tone(b);
            ev.handler.post(() -> {
                // Bu arada başka arka plan seçildiyse eskisini gösterme
                if (b == null || !wallShown.equals(key)) return;
                panelColor = tone;
                fadeTo(b);
            });
        });
    }

    /** Fotoğrafın ortalama rengini, üstünde beyaz yazı okunacak koyulukta verir. */
    static int tone(Bitmap b) {
        Bitmap s = Bitmap.createScaledBitmap(b, 32, 18, true);
        long red = 0, green = 0, blue = 0;
        for (int y = 0; y < 18; y++) {
            for (int x = 0; x < 32; x++) {
                int c = s.getPixel(x, y);
                red += Color.red(c);
                green += Color.green(c);
                blue += Color.blue(c);
            }
        }
        float[] hsv = new float[3];
        Color.RGBToHSV((int) (red / 576), (int) (green / 576), (int) (blue / 576), hsv);
        hsv[1] = Math.min(hsv[1], 0.45f);
        hsv[2] = 0.17f;
        return Color.HSVToColor(hsv);
    }

    /** Görseli ekranı dolduracak biçimde kırpar: büyük fotoğraf bellekte asıl boyutuyla kalmaz. */
    private Bitmap decodeCover(int id, File file, int w, int h) {
        BitmapFactory.Options o = new BitmapFactory.Options();
        o.inScaled = false;
        o.inJustDecodeBounds = true;
        decode(id, file, o);
        o.inJustDecodeBounds = false;
        o.inSampleSize = 1;
        while (o.outWidth / (o.inSampleSize * 2) >= w && o.outHeight / (o.inSampleSize * 2) >= h) o.inSampleSize *= 2;
        Bitmap b = decode(id, file, o);
        if (b == null || (b.getWidth() == w && b.getHeight() == h)) return b;
        float scale = Math.max(w / (float) b.getWidth(), h / (float) b.getHeight());
        int cw = Math.min(b.getWidth(), Math.round(w / scale));
        int ch = Math.min(b.getHeight(), Math.round(h / scale));
        int x = (b.getWidth() - cw) / 2;
        int y = (b.getHeight() - ch) / 2;
        Bitmap out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        new Canvas(out).drawBitmap(b, new Rect(x, y, x + cw, y + ch), new Rect(0, 0, w, h),
                new Paint(Paint.FILTER_BITMAP_FLAG));
        b.recycle();
        return out;
    }

    private Bitmap decode(int id, File file, BitmapFactory.Options o) {
        return file != null ? BitmapFactory.decodeFile(file.getPath(), o)
                : BitmapFactory.decodeResource(ev.getResources(), id, o);
    }

    /** Görselin kırpılmamış hâli, ekranda duracağı boya göre küçültülmüş. Arka planda çağrılır. */
    Bitmap whole(String id, int w, int h, boolean fill) {
        File file = id.startsWith(FILE_PREFIX) ? Fotograflar.dosya(ev, id.substring(FILE_PREFIX.length())) : null;
        int res = R.drawable.wall_night;
        for (Object[] x : WALLS) if (x[0].equals(id)) res = (Integer) x[2];
        for (Object[] x : TABLOLAR) if (x[0].equals(id)) res = (Integer) x[2];
        BitmapFactory.Options o = new BitmapFactory.Options();
        o.inScaled = false;
        o.inJustDecodeBounds = true;
        decode(res, file, o);
        if (o.outWidth <= 0) return null;
        float sw = w / (float) o.outWidth, sh = h / (float) o.outHeight;
        float scale = fill ? Math.max(sw, sh) : Math.min(sw, sh);
        o.inJustDecodeBounds = false;
        o.inSampleSize = 1;
        while (o.inSampleSize * 2 * scale <= 1f) o.inSampleSize *= 2;
        try {
            return decode(res, file, o);
        } catch (OutOfMemoryError e) {
            o.inSampleSize *= 2;
            return decode(res, file, o);
        }
    }

    private void fadeTo(Bitmap b) {
        ev.tabloModu.wallpaperChanged();
        Drawable old = wallpaper.getDrawable();
        if (old instanceof TransitionDrawable) old = ((TransitionDrawable) old).getDrawable(1);
        Drawable now = new BitmapDrawable(ev.getResources(), b);
        if (old == null) {
            wallpaper.setImageDrawable(now);
            return;
        }
        final TransitionDrawable t = new TransitionDrawable(new Drawable[]{old, now});
        wallpaper.setImageDrawable(t);
        t.startTransition(700);
        // Geçiş bitince eski görseli bırak
        final Drawable last = now;
        ev.handler.postDelayed(() -> {
            if (wallpaper.getDrawable() == t) wallpaper.setImageDrawable(last);
        }, 800);
    }

    List<String> slideList() {
        int from = ev.prefs.getInt(KEY_SLIDE_FROM, 0);
        List<String> l = new ArrayList<>();
        if (from == FROM_PICKS) {
            return existing(picks(KEY_SLIDE_PICKS));
        }
        if (from != 1) for (String f : Fotograflar.listele(ev)) l.add(FILE_PREFIX + f);
        if (from != 2) for (Object[] w : WALLS) l.add((String) w[0]);
        return l;
    }

    /** Seçilenlerden duranlar; silinmiş fotoğraflar kendiliğinden düşer. */
    List<String> existing(Set<String> p) {
        List<String> l = new ArrayList<>();
        for (Object[] w : TABLOLAR) if (p.contains((String) w[0])) l.add((String) w[0]);
        for (String f : Fotograflar.listele(ev)) if (p.contains(FILE_PREFIX + f)) l.add(FILE_PREFIX + f);
        if (p.contains("")) l.add("");
        for (Object[] w : WALLS) if (p.contains((String) w[0])) l.add((String) w[0]);
        return l;
    }

    Set<String> picks(String key) {
        return new HashSet<>(ev.prefs.getStringSet(key, Collections.<String>emptySet()));
    }

    /** Görseli seçime ekler ya da çıkarır; eklendiyse true döner. */
    boolean togglePick(String key, String id) {
        Set<String> p = picks(key);
        boolean add = p.add(id);
        if (!add) p.remove(id);
        ev.prefs.edit().putStringSet(key, p).apply();
        return add;
    }

    void slideIfDue() {
        int min = ev.prefs.getInt(KEY_SLIDE_MIN, 0);
        if (min == 0) return;
        long now = System.currentTimeMillis();
        long last = ev.prefs.getLong(KEY_SLIDE_AT, 0);
        // TV saati geri alınmışsa da takılıp kalmasın
        if (now >= last && now - last < min * 60000L) return;
        List<String> l = slideList();
        if (l.isEmpty()) return;
        chooseWallpaper(l.get((l.indexOf(ev.prefs.getString(KEY_WALL, "")) + 1) % l.size()));
    }

    /** Seçimi kaydeder; sıralı değişimde süre yeniden başlar. */
    void chooseWallpaper(String key) {
        ev.prefs.edit().putString(KEY_WALL, key).putLong(KEY_SLIDE_AT, System.currentTimeMillis()).apply();
        applyWallpaper();
    }
}
