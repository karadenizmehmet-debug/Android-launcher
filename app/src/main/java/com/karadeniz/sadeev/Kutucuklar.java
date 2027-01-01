package com.karadeniz.sadeev;

import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.PorterDuff;
import android.graphics.Rect;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Uygulama kutucukları ve satırları. */
final class Kutucuklar extends Bolum {

    Kutucuklar(MainActivity ev) {
        super(ev);
    }

    static final int MAX_ROWS = 5;
    static final String TAG_ADD = "__add__";
    static final String KEY_TILE_SIZE = "kutucuk_boyu";
    private static final int[] TILE_H = {72, 86, 99};
    static final String[] TILE_SIZE = {"Küçük", "Orta", "Büyük"};
    static final String KEY_TILE_ALPHA = "kutucuk_saydam";
    private static final float[] TILE_ALPHA = {1f, 0.86f, 0.7f};
    static final String[] TILE_CLEAR = {"Kapalı", "Az", "Çok"};
    private static final int TILE_RADIUS = 14;
    final LinearLayout[] row = new LinearLayout[MAX_ROWS];
    final HorizontalScrollView[] rowScroll = new HorizontalScrollView[MAX_ROWS];
    /** Ekrandaki satır. Satırlar üst üste durur, hep aynı yerde yalnız biri görünür. */
    int shownRow;
    LinearLayout rowDots;

    /** Kutucukları odağa dokunmadan yeniden çizer (panel açıkken). */
    void refreshTiles() {
        int count = ev.uygulamalar.rowCount();
        for (int i = 0; i < row.length; i++) {
            row[i].removeAllViews();
            if (i >= count) continue;
            for (String pkg : ev.uygulamalar.cleanFavorites(i)) row[i].addView(appTile(pkg));
            row[i].addView(addTile(i));
        }
        showRow(Math.min(shownRow, count - 1), false);
    }

    void buildRow(boolean requestFocus) {
        if (row[0] == null) return;
        if (ev.yanPanel.panel != null) {
            refreshTiles();
            return;
        }

        View cur = ev.getCurrentFocus();
        if (cur != null && cur.getTag() instanceof String) {
            wantedTag = (String) cur.getTag();
        } else if (wantedTag == null && (requestFocus || cur == null)) {
            wantedTag = "";
        }
        refreshTiles();

        // Kutucuklar yerleştikten sonra odakla. Hedef o anda aranır: art arda gelen uygulama
        // bildirimleri satırı yeniden kurduğunda eski, kaldırılmış kutucuğa odak verilmesin.
        ev.handler.removeCallbacks(focusWanted);
        if (wantedTag != null) ev.handler.post(focusWanted);
    }

    String wantedTag;
    private final Runnable focusWanted = new Runnable() {
        @Override
        public void run() {
            if (ev.yanPanel.panel != null || wantedTag == null) return;
            View t = findTile(wantedTag);
            if (t == null && row[0].getChildCount() > 0) t = ((ViewGroup) row[0].getChildAt(0)).getChildAt(0);
            if (t != null && t.getWidth() == 0) {
                ev.handler.postDelayed(this, 16);
                return;
            }
            wantedTag = null;
            if (t != null) focusTile(t);
        }
    };

    void focusFirstTile() {
        if (row[0] == null || row[0].getChildCount() == 0) return;
        showRow(0, shownRow != 0);
        rowScroll[0].smoothScrollTo(0, 0);
        row[0].getChildAt(0).requestFocus();
    }

    View findTile(Object tag) {
        for (LinearLayout l : row) {
            View v = l.findViewWithTag(tag);
            if (v != null) return v;
        }
        return null;
    }

    /** Kutucuğun satırını öne getirip odaklar. */
    boolean focusTile(View tile) {
        for (int i = 0; i < row.length; i++) if (inside(tile, row[i])) showRow(i, false);
        return tile.requestFocus();
    }

    /** Satırı diğerlerinin yerine getirir. Gelen satır aşağıdan ya da yukarıdan kayar, giden silinir. */
    private void showRow(int to, boolean slide) {
        int from = shownRow;
        shownRow = to;
        int count = ev.uygulamalar.rowCount();
        for (int i = 0; i < row.length; i++) {
            final View v = rowScroll[i];
            v.animate().cancel();
            if (i == to) {
                v.setVisibility(View.VISIBLE);
                if (slide && from != to) {
                    v.setAlpha(0f);
                    v.setTranslationY((to > from ? 1 : -1) * dp(70));
                    v.animate().alpha(1f).translationY(0).setDuration(200).start();
                } else {
                    v.setAlpha(1f);
                    v.setTranslationY(0);
                }
            } else {
                // Yer kaplamaya devam eder: satır boyu hep aynı kalsın
                v.setVisibility(i < count ? View.INVISIBLE : View.GONE);
            }
        }
        rowDots.removeAllViews();
        for (int i = 0; count > 1 && i < count; i++) {
            View dot = new View(ev);
            dot.setBackground(roundRect(i == to ? Color.WHITE : Color.argb(110, 255, 255, 255), 0, dp(3)));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(5), dp(i == to ? 16 : 5));
            lp.setMargins(0, dp(3), 0, dp(3));
            rowDots.addView(dot, lp);
        }
    }

    /** Kumandayla komşu satıra geçer; imleç ekranda en yakın kutucuğa gelir. */
    void stepRow(int to) {
        View cur = ev.getCurrentFocus();
        int x = ((View) cur.getParent()).getLeft() + cur.getWidth() / 2 - rowScroll[shownRow].getScrollX();
        View best = null;
        int far = Integer.MAX_VALUE;
        for (int i = 0; i < row[to].getChildCount(); i++) {
            View cell = row[to].getChildAt(i);
            int d = Math.abs(cell.getLeft() + cell.getWidth() / 2 - rowScroll[to].getScrollX() - x);
            if (d >= far) continue;
            far = d;
            best = cell;
        }
        showRow(to, true);
        if (best != null) best.requestFocus();
    }

    /** Sona boş satır ekler. */
    private void addRow() {
        int n = ev.uygulamalar.rowCount();
        if (n >= MAX_ROWS) return;
        ev.uygulamalar.saveFavorites(n, new ArrayList<>());
        ev.prefs.edit().putInt(Uygulamalar.KEY_ROWS, n + 1).apply();
        shownRow = n;
        refreshTiles();
    }

    /** Satırı kaldırır; uygulamaları bir üst satırın sonuna geçer. */
    private void removeRow(int which) {
        int n = ev.uygulamalar.rowCount();
        if (n < 2) return;
        int into = which == 0 ? 1 : which - 1;
        List<String> all = ev.uygulamalar.getFavorites(Math.min(which, into));
        for (String p : ev.uygulamalar.getFavorites(Math.max(which, into))) if (!all.contains(p)) all.add(p);
        ev.uygulamalar.saveFavorites(Math.min(which, into), all);
        for (int i = Math.max(which, into); i < n - 1; i++) ev.uygulamalar.saveFavorites(i, ev.uygulamalar.getFavorites(i + 1));
        ev.uygulamalar.saveFavorites(n - 1, new ArrayList<>());
        ev.prefs.edit().putInt(Uygulamalar.KEY_ROWS, n - 1).apply();
        shownRow = Math.min(which, into);
        refreshTiles();
    }

    /** Uygulamayı satırın sonuna koyar; satır -1 ise ana ekrandan kaldırır. */
    private void putInRow(String pkg, int target) {
        for (int i = 0; i < MAX_ROWS; i++) {
            List<String> l = ev.uygulamalar.getFavorites(i);
            boolean changed = l.remove(pkg);
            if (i == target) changed = l.add(pkg);
            if (changed) ev.uygulamalar.saveFavorites(i, l);
        }
        if (target >= 0) shownRow = target;
        refreshTiles();
    }

    private View appTile(final String pkg) {
        final String label = labelOf(pkg);

        Drawable banner = null;
        Drawable icon = null;
        try {
            ApplicationInfo ai = ev.pm.getApplicationInfo(pkg, 0);
            Intent li = ev.uygulamalar.launchIntent(pkg);
            if (li != null && li.getComponent() != null) {
                try {
                    banner = ev.pm.getActivityBanner(li.getComponent());
                } catch (PackageManager.NameNotFoundException ignored) {
                }
            }
            if (banner == null) banner = ev.pm.getApplicationBanner(ai);
            if (banner == null) icon = ev.pm.getApplicationIcon(ai);
        } catch (PackageManager.NameNotFoundException ignored) {
        }

        FrameLayout tile = baseTile(pkg, label, banner != null);
        if (banner != null) {
            // TV uygulaması: kendi banner görseli kutucuğu doldurur.
            ImageView img = new ImageView(ev);
            img.setImageDrawable(banner);
            img.setScaleType(ImageView.ScaleType.CENTER_CROP);
            tile.addView(img, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        } else {
            // Telefon uygulaması: simgesinin renginde kutu, ortada simge ve ad.
            int c = iconColor(pkg, icon);
            tile.setBackground(new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{lighter(c), c}));
            LinearLayout box = new LinearLayout(ev);
            box.setOrientation(LinearLayout.VERTICAL);
            box.setGravity(Gravity.CENTER);
            ImageView img = new ImageView(ev);
            img.setImageDrawable(icon);
            box.addView(img, new LinearLayout.LayoutParams(tileHeight() * 44 / 100, tileHeight() * 44 / 100));
            TextView t = new TextView(ev);
            t.setText(label);
            t.setTextColor(Color.WHITE);
            t.setTextSize(tileHeight() < dp(80) ? 11 : 13);
            t.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
            t.setSingleLine(true);
            t.setEllipsize(TextUtils.TruncateAt.END);
            t.setGravity(Gravity.CENTER);
            t.setPadding(dp(8), dp(4), dp(8), 0);
            box.addView(t);
            tile.addView(box, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        }

        if (ev.locks.kilitli(pkg)) {
            ImageView lock = new ImageView(ev);
            lock.setImageResource(R.drawable.ios_kilit);
            lock.setColorFilter(Color.WHITE, PorterDuff.Mode.SRC_IN);
            lock.setBackground(roundRect(Color.argb(190, 15, 27, 46), 0, dp(14)));
            lock.setPadding(dp(5), dp(5), dp(5), dp(5));
            FrameLayout.LayoutParams klp = new FrameLayout.LayoutParams(dp(24), dp(24), Gravity.TOP | Gravity.END);
            klp.setMargins(0, dp(6), dp(6), 0);
            tile.addView(lock, klp);
        }

        tile.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (ev.locks.kilitli(pkg)) ev.pinEkrani.askPin(label, () -> ev.uygulamalar.launch(pkg));
                else ev.uygulamalar.launch(pkg);
            }
        });
        tile.setOnLongClickListener(new View.OnLongClickListener() {
            @Override
            public boolean onLongClick(View v) {
                showTileMenu(pkg);
                return true;
            }
        });
        tile.setOnKeyListener(new View.OnKeyListener() {
            @Override
            public boolean onKey(View v, int keyCode, KeyEvent event) {
                if (keyCode == KeyEvent.KEYCODE_MENU && event.getAction() == KeyEvent.ACTION_UP) {
                    showTileMenu(pkg);
                    return true;
                }
                return false;
            }
        });
        return cell(tile);
    }

    private final Map<String, Integer> iconColors = new HashMap<>();

    /** Simgenin baskın rengi, üstünde beyaz yazı okunacak koyulukta. */
    private int iconColor(String pkg, Drawable icon) {
        Integer known = iconColors.get(pkg);
        if (known != null) return known;
        float red = 0, green = 0, blue = 0, sum = 0;
        if (icon != null) {
            Bitmap b = Bitmap.createBitmap(24, 24, Bitmap.Config.ARGB_8888);
            Rect old = icon.copyBounds();
            icon.setBounds(0, 0, 24, 24);
            icon.draw(new Canvas(b));
            icon.setBounds(old);
            float[] hsv = new float[3];
            for (int i = 0; i < 576; i++) {
                int c = b.getPixel(i % 24, i / 24);
                Color.colorToHSV(c, hsv);
                // Beyaz ve siyah alanlar rengi bozmasın
                float weight = Color.alpha(c) / 255f * (0.02f + hsv[1] * hsv[2]);
                red += Color.red(c) * weight;
                green += Color.green(c) * weight;
                blue += Color.blue(c) * weight;
                sum += weight;
            }
        }
        float[] hsv = {215f, 0.25f, 0.34f};
        if (sum > 0) {
            Color.RGBToHSV((int) (red / sum), (int) (green / sum), (int) (blue / sum), hsv);
            hsv[1] = Math.min(hsv[1], 0.72f);
            hsv[2] = 0.36f;
        }
        int color = Color.HSVToColor(hsv);
        iconColors.put(pkg, color);
        return color;
    }

    private static int lighter(int c) {
        float[] hsv = new float[3];
        Color.colorToHSV(c, hsv);
        hsv[2] = Math.min(1f, hsv[2] * 1.65f);
        return Color.HSVToColor(hsv);
    }

    /** Kutucuk ve seçilince altında beliren adı */
    private View cell(FrameLayout tile) {
        LinearLayout cell = new LinearLayout(ev);
        cell.setOrientation(LinearLayout.VERTICAL);
        cell.setClipChildren(false);
        cell.addView(tile);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                tile.getLayoutParams().width, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(8);
        cell.addView((View) tile.getTag(R.id.kutucuk_adi), lp);
        LinearLayout.LayoutParams clp = wrap();
        clp.rightMargin = dp(16);
        cell.setLayoutParams(clp);
        return cell;
    }

    private View addTile(final int rowIndex) {
        FrameLayout tile = baseTile(TAG_ADD + rowIndex, "Ekle", true);
        // Sıranın sonunda sağ tuşu üst şeride atlamasın
        tile.setNextFocusRightId(tile.getId());
        tile.setBackgroundColor(Color.argb(40, 255, 255, 255));
        ImageView plus = new ImageView(ev);
        plus.setImageResource(R.drawable.ios_arti);
        plus.setColorFilter(Color.WHITE, PorterDuff.Mode.SRC_IN);
        tile.addView(plus, new FrameLayout.LayoutParams(dp(28), dp(28), Gravity.CENTER));
        // + kutucuğu diğerlerinden dar olsun.
        tile.getLayoutParams().width = tile.getLayoutParams().height;
        tile.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showAppPicker(rowIndex);
            }
        });
        return cell(tile);
    }

    private int tileHeight() {
        return dp(TILE_H[ev.prefs.getInt(KEY_TILE_SIZE, 0)]);
    }

    private FrameLayout baseTile(String tag, final String label, boolean nameBelow) {
        final FrameLayout tile = new FrameLayout(ev);
        tile.setTag(tag);
        tile.setContentDescription(label);
        tile.setId(View.generateViewId());
        tile.setFocusable(true);
        tile.setClickable(true);
        tile.setBackgroundColor(Color.parseColor("#2A2F36"));

        // Yuvarlak köşe kırpma
        tile.setOutlineProvider(rounded(dp(TILE_RADIUS)));
        tile.setClipToOutline(true);

        int h = tileHeight();
        tile.setLayoutParams(new LinearLayout.LayoutParams(h * 16 / 9, h));

        final TextView name = shadowText(nameBelow ? label : "", 13, true);
        name.setGravity(Gravity.CENTER);
        name.setEllipsize(TextUtils.TruncateAt.END);
        name.setAlpha(0f);
        tile.setTag(R.id.kutucuk_adi, name);
        // İnce açık kenar: koyu kutucuk koyu arka planda kaybolmasın
        final GradientDrawable edge = roundRect(Color.TRANSPARENT, 0, dp(TILE_RADIUS));
        edge.setStroke(dp(1), Color.argb(56, 255, 255, 255));
        tile.setForeground(edge);
        // Hafif saydamlık duvar kâğıdını gösterir; seçili kutucuk tam görünür
        final float clear = TILE_ALPHA[ev.prefs.getInt(KEY_TILE_ALPHA, 1)];
        tile.setAlpha(clear);

        tile.setOnFocusChangeListener(new View.OnFocusChangeListener() {
            @Override
            public void onFocusChange(View v, boolean hasFocus) {
                float s = hasFocus ? 1.1f : 1f;
                v.animate().scaleX(s).scaleY(s).alpha(hasFocus ? 1f : clear).setDuration(140).start();
                v.setElevation(hasFocus ? dp(10) : 0);
                tile.setForeground(hasFocus ? focusRing(TILE_RADIUS) : edge);
                name.animate().alpha(hasFocus ? 1f : 0f).setDuration(140).start();
                if (!hasFocus) return;
                ev.duvarSecici.revealWhole(v);
            }
        });
        return tile;
    }

    /** Uygulama listesi: OK ile eklenir veya çıkarılır, seçim anında kaydedilir. */
    private void showAppPicker(final int target) {
        showRow(target, false);
        final int count = ev.uygulamalar.rowCount();
        LinearLayout list = ev.yanPanel.openPanel(count > 1 ? (target + 1) + ". satırın uygulamaları" : "Ana ekrandaki uygulamalar",
                "OK ile ekle veya çıkar. Bitince Geri'ye bas.");
        if (count < MAX_ROWS) {
            list.addView(panelRow(ev.getDrawable(R.drawable.ios_arti), true, "Yeni satır ekle", () -> {
                addRow();
                showAppPicker(ev.uygulamalar.rowCount() - 1);
            }));
        }
        if (count > 1) {
            list.addView(panelRow(ev.getDrawable(R.drawable.ios_cop), true, "Bu satırı kaldır", () -> {
                removeRow(target);
                showAppPicker(shownRow);
            }));
        }
        final int first = list.getChildCount();
        List<String> favs = ev.uygulamalar.getFavorites(target);
        for (Map.Entry<String, String> e : ev.uygulamalar.allApps().entrySet()) {
            final String pkg = e.getKey();
            Drawable icon = null;
            try {
                icon = ev.pm.getApplicationIcon(pkg);
            } catch (PackageManager.NameNotFoundException ignored) {
            }
            final ImageView mark = new ImageView(ev);
            mark.setTag("mark");
            mark.setImageResource(R.drawable.ios_onay);
            mark.setVisibility(favs.contains(pkg) ? View.VISIBLE : View.INVISIBLE);
            final TextView where = panelText(ev.uygulamalar.rowOf(pkg) >= 0 && ev.uygulamalar.rowOf(pkg) != target ? (ev.uygulamalar.rowOf(pkg) + 1) + ". satırda" : "", 12, false);
            where.setAlpha(0.75f);
            LinearLayout r = panelRow(icon, false, e.getValue(), () -> {
                boolean add = ev.uygulamalar.rowOf(pkg) != target;
                putInRow(pkg, add ? target : -1);
                mark.setVisibility(add ? View.VISIBLE : View.INVISIBLE);
                where.setText("");
            });
            where.setTag("where");
            r.addView(where);
            r.addView(mark, new LinearLayout.LayoutParams(dp(18), dp(18)));
            mark.setColorFilter(Color.WHITE, PorterDuff.Mode.SRC_IN);
            list.addView(r);
        }
        list.getChildAt(Math.min(first, list.getChildCount() - 1)).requestFocus();
    }

    private void showTileMenu(final String pkg) {
        LinearLayout list = ev.yanPanel.openPanel(labelOf(pkg), "Kutucuğun yerini değiştir, kilitle veya kaldır.");
        list.addView(panelRow(ev.getDrawable(R.drawable.ios_solok), true, "Sola taşı", new Action() {
            @Override
            public void run() { moveTile(pkg, -1); }
        }));
        list.addView(panelRow(ev.getDrawable(R.drawable.ios_sag), true, "Sağa taşı", new Action() {
            @Override
            public void run() { moveTile(pkg, 1); }
        }));
        final int at = ev.uygulamalar.rowOf(pkg);
        if (at > 0) list.addView(panelRow(ev.getDrawable(R.drawable.ios_satir), true, "Üst satıra taşı", () -> {
            putInRow(pkg, at - 1);
            ev.yanPanel.closePanel();
        }));
        if (at < ev.uygulamalar.rowCount() - 1) list.addView(panelRow(ev.getDrawable(R.drawable.ios_satir), true, "Alt satıra taşı", () -> {
            putInRow(pkg, at + 1);
            ev.yanPanel.closePanel();
        }));
        addAppRows(list, pkg);
        list.addView(panelRow(ev.getDrawable(R.drawable.ios_cop), true, "Ana ekrandan kaldır", new Action() {
            @Override
            public void run() {
                putInRow(pkg, -1);
                ev.yanPanel.closePanel();
            }
        }));
        list.getChildAt(0).requestFocus();
    }

    private void addAppRows(LinearLayout list, final String pkg) {
        final boolean background = Uygulamalar.inBackground(ev, pkg);
        list.addView(panelRow(ev.getDrawable(R.drawable.ios_nota), true,
                "Home'da susarsa sürdür: " + (background ? "Açık" : "Kapalı"), () -> {
            ev.prefs.edit().putBoolean(Uygulamalar.KEY_BACKGROUND + pkg, !background).apply();
            ev.yanPanel.closePanel();
            toast(labelOf(pkg) + (background ? " kendi hâline bırakıldı" : " ana ekranda çalmaya devam edecek"));
        }));
        ev.pinEkrani.addLockRows(list, pkg);
        list.addView(panelRow(ev.getDrawable(R.drawable.ios_bilgi), true, "Uygulama bilgisi", new Action() {
            @Override
            public void run() {
                ev.yanPanel.closePanel();
                ev.uygulamalar.openAppInfo(pkg);
            }
        }));
    }

    /** Panel açık kalır: birkaç adım taşımak için menüyü yeniden açmak gerekmez. */
    private void moveTile(String pkg, int step) {
        final int r = Math.max(0, ev.uygulamalar.rowOf(pkg));
        List<String> favs = ev.uygulamalar.getFavorites(r);
        int i = favs.indexOf(pkg);
        int j = i + step;
        if (i < 0 || j < 0 || j >= favs.size()) return;
        Collections.swap(favs, i, j);
        ev.uygulamalar.saveFavorites(r, favs);
        refreshTiles();
        final View t = findTile(pkg);
        if (t != null) t.post(new Runnable() {
            @Override
            public void run() {
                rowScroll[r].smoothScrollTo(Math.max(0, ((View) t.getParent()).getLeft() - dp(120)), 0);
            }
        });
    }
}
