/*
 * Karadeniz Launcher — Android TV için sade ana ekran (launcher)
 * Mehmet Karadeniz, 2026-2027
 */
package com.karadeniz.sadeev;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.Outline;
import android.graphics.PorterDuff;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewOutlineProvider;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.text.Collator;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class MainActivity extends Activity {

    private static final String PREFS = "sadeev";
    private static final String KEY_FAVS = "favs";
    private static final String KEY_NIGHT = "night";
    private static final String KEY_INIT = "init";
    private static final String KEY_WALL = "duvar";
    private static final String TAG_ADD = "__add__";
    private static final int FIRST_RUN_APP_COUNT = 10;

    // Kutucuk boyutu (16:9, TV banner oranı)
    private static final int TILE_W = 176;
    private static final int TILE_H = 99;
    private static final int TILE_RADIUS = 18;

    private static final int INK = Color.parseColor("#0F1B2E");
    private static final Locale TR = new Locale("tr", "TR");

    /** Kayıtlı ad, görünen ad, 4K görsel, küçük önizleme. Kaynaklar README'de. */
    private static final Object[][] WALLS = {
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

    private SharedPreferences prefs;
    private PackageManager pm;
    private boolean night;

    private ImageView wallpaper;
    private LinearLayout row;
    private HorizontalScrollView rowScroll;
    private TextView focusedName;
    private TextView clockView;
    private TextView dateView;
    private LinearLayout shelf;
    private FrameLayout root;
    private View panel;
    private View panelReturn;
    private TextView versionButton;
    private LinearLayout updateChip;
    private TextView updateText;
    private Guncelleyici updater;
    private LinearLayout headerPill;
    private ImageView themeIcon;
    private LinearLayout hdmiBox;
    private String hdmiShown = "";
    private int wallShown;
    private final Handler handler = new Handler(Looper.getMainLooper());

    private final Runnable clockTick = new Runnable() {
        @Override
        public void run() {
            updateClock();
            handler.postDelayed(this, 15000);
        }
    };

    private final BroadcastReceiver packageReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            buildRow(false);
        }
    };

    // ------------------------------------------------------------------ yaşam döngüsü

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        prefs = getSharedPreferences(PREFS, MODE_PRIVATE);
        pm = getPackageManager();
        night = prefs.getBoolean(KEY_NIGHT, true);

        if (!prefs.getBoolean(KEY_INIT, false)) {
            seedFavorites();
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
                showUpdate(asama, mesaj);
            }
        });
        buildUi();
    }

    @Override
    protected void onResume() {
        super.onResume();
        updater.bak();
        handler.removeCallbacks(clockTick);
        handler.post(clockTick);
        buildHdmi();
        buildRow(false);
    }

    @Override
    protected void onPause() {
        super.onPause();
        handler.removeCallbacks(clockTick);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        updater.kapat();
        try {
            unregisterReceiver(packageReceiver);
        } catch (IllegalArgumentException ignored) {
        }
    }

    @Override
    public void onBackPressed() {
        if (panel != null) {
            closePanel();
            return;
        }
        // Ana ekranda geri tuşu yalnızca ilk kutucuğa döner.
        focusFirstTile();
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        if (panel != null) closePanel();
        focusFirstTile();
    }

    // ------------------------------------------------------------------ arayüz

    private void buildUi() {
        root = new FrameLayout(this);
        root.setBackgroundColor(Color.BLACK);

        // Tam ekran duvar kâğıdı
        wallpaper = new ImageView(this);
        wallpaper.setScaleType(ImageView.ScaleType.CENTER_CROP);
        root.addView(wallpaper, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        // Sol üst: ad + sürüm (sade, küçük)
        LinearLayout brand = new LinearLayout(this);
        brand.setOrientation(LinearLayout.HORIZONTAL);
        brand.setGravity(Gravity.CENTER_VERTICAL);
        TextView name = shadowText("Karadeniz Launcher", 20, true);
        // Sürüm yazısı düğmedir: OK ile güncelleme hemen denetlenir
        final TextView ver = shadowText("v" + versionName(), 14, false);
        ver.setPadding(dp(9), dp(4), dp(9), dp(4));
        ver.setContentDescription("Güncellemeyi denetle");
        ver.setFocusable(true);
        ver.setClickable(true);
        ver.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Guncelleyici.Asama a = updater.asama();
                if (a == Guncelleyici.Asama.YOK || a == Guncelleyici.Asama.GUNCEL
                        || a == Guncelleyici.Asama.HATA) toast("Güncelleme denetleniyor");
                updater.dokun();
            }
        });
        ver.setOnFocusChangeListener(new View.OnFocusChangeListener() {
            @Override
            public void onFocusChange(View v, boolean on) {
                ver.setBackground(on ? roundRect(Color.WHITE, 0, dp(16)) : null);
                ver.setTextColor(on ? INK : Color.WHITE);
                ver.setShadowLayer(on ? 0 : dp(4), 0, dp(1), Color.argb(140, 0, 0, 0));
                if (on) focusedName.setText("Güncellemeyi denetle");
            }
        });
        versionButton = ver;
        brand.addView(name);
        brand.addView(ver);
        FrameLayout.LayoutParams blp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.TOP | Gravity.START);
        blp.setMargins(dp(48), dp(34), 0, 0);
        root.addView(brand, blp);

        // Sağ üst: yarı saydam hap — gece/gündüz, paylaş, ayarlar, saat
        headerPill = new LinearLayout(this);
        headerPill.setOrientation(LinearLayout.HORIZONTAL);
        headerPill.setGravity(Gravity.CENTER_VERTICAL);
        headerPill.setPadding(dp(6), dp(6), dp(2), dp(6));
        headerPill.setClipChildren(false);
        headerPill.setClipToPadding(false);

        hdmiBox = new LinearLayout(this);
        hdmiBox.setGravity(Gravity.CENTER_VERTICAL);
        hdmiBox.setClipChildren(false);
        headerPill.addView(hdmiBox);

        headerPill.addView(roundButton(new ImageView(this), R.drawable.ios_resim, "Arka plan",
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        showWallpaperPicker();
                    }
                }));
        themeIcon = new ImageView(this);
        headerPill.addView(roundButton(themeIcon, night ? R.drawable.ios_gunes : R.drawable.ios_ay,
                "Gece / gündüz", new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        night = !night;
                        prefs.edit().putBoolean(KEY_NIGHT, night).apply();
                        applyTheme();
                    }
                }));
        headerPill.addView(roundButton(new ImageView(this), R.drawable.ios_paylas, "Paylaş",
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        shareApp();
                    }
                }));
        headerPill.addView(roundButton(new ImageView(this), R.drawable.ios_ayar, "TV ayarları",
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        openSettings();
                    }
                }));

        FrameLayout.LayoutParams hlp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.TOP | Gravity.END);
        hlp.setMargins(0, dp(24), dp(48), 0);
        root.addView(headerPill, hlp);

        // Orta sol: kilit ekranı gibi büyük saat ve tarih
        LinearLayout time = new LinearLayout(this);
        time.setOrientation(LinearLayout.VERTICAL);
        dateView = shadowText("", 22, true);
        clockView = shadowText("", 92, true);
        clockView.setIncludeFontPadding(false);
        time.addView(dateView);
        time.addView(clockView);

        // Güncelleme hazır olunca saatin altında çıkan düğme
        updateChip = new LinearLayout(this);
        updateChip.setGravity(Gravity.CENTER_VERTICAL);
        updateChip.setPadding(dp(18), dp(10), dp(20), dp(10));
        updateChip.setVisibility(View.GONE);
        final ImageView updateIcon = new ImageView(this);
        updateIcon.setImageResource(R.drawable.ios_indir);
        updateChip.addView(updateIcon, new LinearLayout.LayoutParams(dp(20), dp(20)));
        updateText = new TextView(this);
        updateText.setTextSize(16);
        updateText.setPadding(dp(10), 0, 0, 0);
        updateChip.addView(updateText);
        updateChip.setFocusable(true);
        updateChip.setClickable(true);
        updateChip.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                updater.dokun();
            }
        });
        View.OnFocusChangeListener chipFocus = new View.OnFocusChangeListener() {
            @Override
            public void onFocusChange(View v, boolean f) {
                updateChip.setBackground(roundRect(f ? Color.WHITE : Color.argb(90, 0, 0, 0), 0, dp(22)));
                updateText.setTextColor(f ? INK : Color.WHITE);
                updateIcon.setColorFilter(f ? INK : Color.WHITE, PorterDuff.Mode.SRC_IN);
            }
        };
        updateChip.setOnFocusChangeListener(chipFocus);
        chipFocus.onFocusChange(updateChip, false);
        LinearLayout.LayoutParams ulp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        ulp.topMargin = dp(12);
        time.addView(updateChip, ulp);

        FrameLayout.LayoutParams tlp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.TOP | Gravity.START);
        tlp.setMargins(dp(48), dp(96), 0, 0);
        root.addView(time, tlp);

        // Alt: buzlu cam raf. Üstünde odaklı uygulamanın adı, içinde tek sıra kutucuk.
        shelf = new LinearLayout(this);
        shelf.setOrientation(LinearLayout.VERTICAL);
        shelf.setPadding(0, dp(14), 0, dp(6));
        // Kayan kutucuklar rafın yuvarlak köşesinden taşmasın
        shelf.setClipToOutline(true);

        focusedName = shadowText("", 18, true);
        focusedName.setPadding(dp(28), 0, 0, 0);
        shelf.addView(focusedName);

        rowScroll = new HorizontalScrollView(this);
        rowScroll.setHorizontalScrollBarEnabled(false);
        rowScroll.setFillViewport(false);
        row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setClipChildren(false);
        row.setClipToPadding(false);
        // Büyüyen odak kutucuğu kırpılmasın diye boşluk.
        row.setPadding(dp(24), dp(16), dp(12), dp(18));
        rowScroll.addView(row);
        shelf.addView(rowScroll);

        FrameLayout.LayoutParams rlp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.BOTTOM);
        rlp.setMargins(dp(40), 0, dp(40), dp(40));
        root.addView(shelf, rlp);

        // Telif (çok küçük, sağ alt)
        TextView footer = shadowText("© Mehmet Karadeniz, 2026-2027", 12, false);
        FrameLayout.LayoutParams flp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.BOTTOM | Gravity.END);
        flp.setMargins(0, 0, dp(52), dp(14));
        root.addView(footer, flp);

        setContentView(root);
        applyTheme();
        buildRow(true);
        updateClock();
    }

    private void applyTheme() {
        applyWallpaper();
        themeIcon.setImageResource(night ? R.drawable.ios_gunes : R.drawable.ios_ay);
        headerPill.setBackground(glass(dp(30)));
        shelf.setBackground(glass(dp(34)));
    }

    /** Seçili arka planı ekran çözünürlüğünde, arayüzü bekletmeden açar. */
    private void applyWallpaper() {
        int res = night ? R.drawable.wall_night : R.drawable.wall_day;
        String chosen = prefs.getString(KEY_WALL, "");
        for (Object[] w : WALLS) if (w[0].equals(chosen)) res = (Integer) w[2];
        if (res == wallShown) return;
        wallShown = res;
        final int id = res;
        final int width = getResources().getDisplayMetrics().widthPixels;
        new Thread(new Runnable() {
            @Override
            public void run() {
                BitmapFactory.Options o = new BitmapFactory.Options();
                o.inScaled = false;
                o.inJustDecodeBounds = true;
                BitmapFactory.decodeResource(getResources(), id, o);
                o.inJustDecodeBounds = false;
                o.inSampleSize = 1;
                while (o.outWidth / (o.inSampleSize * 2) >= width) o.inSampleSize *= 2;
                Bitmap b = null;
                try {
                    b = BitmapFactory.decodeResource(getResources(), id, o);
                } catch (OutOfMemoryError ignored) {
                }
                final Bitmap ready = b;
                handler.post(new Runnable() {
                    @Override
                    public void run() {
                        // Bu arada başka arka plan seçildiyse eskisini gösterme
                        if (ready != null && wallShown == id) wallpaper.setImageBitmap(ready);
                    }
                });
            }
        }).start();
    }

    /** HDMI düğmeleri: bağlı olmayan giriş soluk görünür. */
    private void buildHdmi() {
        List<HdmiGirisleri.Giris> list = HdmiGirisleri.listele(this);
        StringBuilder key = new StringBuilder();
        for (HdmiGirisleri.Giris g : list) key.append(g.id).append(g.ad).append(g.bagli).append('|');
        if (key.toString().equals(hdmiShown)) return;
        hdmiShown = key.toString();
        // Odak silinecek düğmede kalmasın
        if (hdmiBox.hasFocus()) focusFirstTile();
        hdmiBox.removeAllViews();
        for (HdmiGirisleri.Giris g : list) hdmiBox.addView(hdmiButton(g));
        if (list.isEmpty()) return;
        View line = new View(this);
        line.setBackgroundColor(Color.argb(80, 255, 255, 255));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(Math.max(1, dp(1)), dp(22));
        lp.setMargins(dp(4), 0, dp(8), 0);
        hdmiBox.addView(line, lp);
    }

    private View hdmiButton(final HdmiGirisleri.Giris g) {
        final TextView t = new TextView(this);
        t.setText(g.ad);
        t.setTextSize(15);
        t.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        t.setSingleLine(true);
        t.setEllipsize(TextUtils.TruncateAt.END);
        t.setMaxWidth(dp(130));
        t.setGravity(Gravity.CENTER);
        t.setPadding(dp(14), 0, dp(14), 0);
        t.setFocusable(true);
        t.setClickable(true);
        t.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                try {
                    startActivity(HdmiGirisleri.ac(g.id));
                } catch (ActivityNotFoundException | SecurityException e) {
                    toast(g.ad + " açılamadı");
                }
            }
        });
        View.OnFocusChangeListener f = new View.OnFocusChangeListener() {
            @Override
            public void onFocusChange(View v, boolean on) {
                t.setBackground(on ? roundRect(Color.WHITE, 0, dp(22)) : null);
                t.setTextColor(on ? INK : g.bagli ? Color.WHITE : Color.argb(140, 255, 255, 255));
                if (on) focusedName.setText(g.bagli ? g.ad : g.ad + " (bağlı cihaz yok)");
            }
        };
        t.setOnFocusChangeListener(f);
        f.onFocusChange(t, false);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(44));
        lp.rightMargin = dp(4);
        t.setLayoutParams(lp);
        return t;
    }

    /** Buzlu cam yüzey: gece koyu, gündüz açık ton; ince parlak kenar. */
    private GradientDrawable glass(int radius) {
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, night
                ? new int[]{Color.argb(70, 255, 255, 255), Color.argb(34, 255, 255, 255)}
                : new int[]{Color.argb(90, 8, 34, 66), Color.argb(120, 8, 34, 66)});
        g.setCornerRadius(radius);
        g.setStroke(Math.max(1, dp(1)), Color.argb(70, 255, 255, 255));
        return g;
    }

    private void showUpdate(Guncelleyici.Asama a, String text) {
        // "Güncel" yanıtı kısa bir ileti; ekranda düğme olarak kalmasın
        if (a == Guncelleyici.Asama.GUNCEL) toast(text);
        boolean show = a != Guncelleyici.Asama.YOK && a != Guncelleyici.Asama.GUNCEL;
        // Odak görünmez olacak düğmede kalmasın
        if (!show && updateChip.hasFocus()) focusFirstTile();
        updateChip.setVisibility(show ? View.VISIBLE : View.GONE);
        updateText.setText(a == Guncelleyici.Asama.HAZIR ? (text.endsWith("hazır") ? text + ", kurmak için OK" : text) : text);
    }

    private FrameLayout roundButton(final ImageView icon, int iconRes, final String label, View.OnClickListener click) {
        final FrameLayout b = new FrameLayout(this);
        b.setContentDescription(label);
        icon.setImageResource(iconRes);
        icon.setColorFilter(Color.WHITE, PorterDuff.Mode.SRC_IN);
        FrameLayout.LayoutParams ilp = new FrameLayout.LayoutParams(dp(22), dp(22), Gravity.CENTER);
        b.addView(icon, ilp);
        b.setFocusable(true);
        b.setClickable(true);
        b.setOnClickListener(click);
        b.setBackground(null);
        b.setOnFocusChangeListener(new View.OnFocusChangeListener() {
            @Override
            public void onFocusChange(View v, boolean hasFocus) {
                b.setBackground(hasFocus ? roundRect(Color.WHITE, 0, dp(22)) : null);
                if (hasFocus) focusedName.setText(label);
                icon.setColorFilter(hasFocus ? INK : Color.WHITE,
                        PorterDuff.Mode.SRC_IN);
                b.animate().scaleX(hasFocus ? 1.1f : 1f).scaleY(hasFocus ? 1.1f : 1f)
                        .setDuration(120).start();
            }
        });
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(44), dp(44));
        lp.rightMargin = dp(4);
        b.setLayoutParams(lp);
        return b;
    }

    private TextView shadowText(String s, int sizeSp, boolean bold) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextColor(Color.WHITE);
        t.setTextSize(sizeSp);
        if (bold) t.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        else t.setTypeface(Typeface.create("sans-serif-light", Typeface.NORMAL));
        t.setShadowLayer(dp(4), 0, dp(1), Color.argb(140, 0, 0, 0));
        t.setSingleLine(true);
        return t;
    }

    /** Kutucukları odağa dokunmadan yeniden çizer (panel açıkken). */
    private void refreshTiles() {
        row.removeAllViews();
        for (String pkg : cleanFavorites()) row.addView(appTile(pkg));
        row.addView(addTile());
    }

    private void buildRow(boolean requestFocus) {
        if (row == null) return;
        if (panel != null) {
            refreshTiles();
            return;
        }

        View cur = getCurrentFocus();
        if (cur != null && cur.getTag() instanceof String) {
            wantedTag = (String) cur.getTag();
        } else if (wantedTag == null && (requestFocus || cur == null)) {
            wantedTag = "";
        }
        refreshTiles();

        // Kutucuklar yerleştikten sonra odakla. Hedef o anda aranır: art arda gelen uygulama
        // bildirimleri satırı yeniden kurduğunda eski, kaldırılmış kutucuğa odak verilmesin.
        handler.removeCallbacks(focusWanted);
        if (wantedTag != null) handler.post(focusWanted);
    }

    private String wantedTag;
    private final Runnable focusWanted = new Runnable() {
        @Override
        public void run() {
            if (panel != null || wantedTag == null) return;
            View t = row.findViewWithTag(wantedTag);
            if (t == null) t = row.getChildAt(0);
            if (t != null && t.getWidth() == 0) {
                handler.postDelayed(this, 16);
                return;
            }
            wantedTag = null;
            if (t != null) t.requestFocus();
        }
    };

    private void focusFirstTile() {
        if (row != null && row.getChildCount() > 0) {
            rowScroll.smoothScrollTo(0, 0);
            row.getChildAt(0).requestFocus();
        }
    }

    private View appTile(final String pkg) {
        final String label = labelOf(pkg);
        FrameLayout tile = baseTile(pkg, label);

        Drawable banner = null;
        Drawable icon = null;
        try {
            ApplicationInfo ai = pm.getApplicationInfo(pkg, 0);
            Intent li = launchIntent(pkg);
            if (li != null && li.getComponent() != null) {
                try {
                    banner = pm.getActivityBanner(li.getComponent());
                } catch (PackageManager.NameNotFoundException ignored) {
                }
            }
            if (banner == null) banner = pm.getApplicationBanner(ai);
            if (banner == null) icon = pm.getApplicationIcon(ai);
        } catch (PackageManager.NameNotFoundException ignored) {
        }

        if (banner != null) {
            // TV uygulaması: kendi banner görseli kutucuğu doldurur.
            ImageView img = new ImageView(this);
            img.setImageDrawable(banner);
            img.setScaleType(ImageView.ScaleType.CENTER_CROP);
            tile.addView(img, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        } else {
            // Telefon uygulaması: beyaz kutu, ortada simge + ad.
            tile.setBackgroundColor(Color.parseColor("#F4F5F7"));
            LinearLayout box = new LinearLayout(this);
            box.setOrientation(LinearLayout.VERTICAL);
            box.setGravity(Gravity.CENTER);
            ImageView img = new ImageView(this);
            img.setImageDrawable(icon);
            box.addView(img, new LinearLayout.LayoutParams(dp(44), dp(44)));
            TextView t = new TextView(this);
            t.setText(label);
            t.setTextColor(Color.parseColor("#1A1F24"));
            t.setTextSize(12);
            t.setSingleLine(true);
            t.setEllipsize(TextUtils.TruncateAt.END);
            t.setGravity(Gravity.CENTER);
            t.setPadding(dp(8), dp(4), dp(8), 0);
            box.addView(t);
            tile.addView(box, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        }

        tile.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                launch(pkg);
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
        return tile;
    }

    private View addTile() {
        FrameLayout tile = baseTile(TAG_ADD, "Uygulama ekle");
        // Sıranın sonunda sağ tuşu üst şeride atlamasın
        tile.setNextFocusRightId(tile.getId());
        tile.setBackgroundColor(Color.argb(70, 255, 255, 255));
        ImageView plus = new ImageView(this);
        plus.setImageResource(R.drawable.ios_arti);
        plus.setColorFilter(Color.WHITE, PorterDuff.Mode.SRC_IN);
        tile.addView(plus, new FrameLayout.LayoutParams(dp(40), dp(40), Gravity.CENTER));
        // + kutucuğu diğerlerinden dar olsun.
        tile.getLayoutParams().width = dp(TILE_H);
        tile.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showAppPicker();
            }
        });
        return tile;
    }

    private FrameLayout baseTile(String tag, final String label) {
        final FrameLayout tile = new FrameLayout(this);
        tile.setTag(tag);
        tile.setContentDescription(label);
        tile.setId(View.generateViewId());
        tile.setFocusable(true);
        tile.setClickable(true);
        tile.setBackgroundColor(Color.parseColor("#2A2F36"));

        // Yuvarlak köşe kırpma
        tile.setOutlineProvider(new ViewOutlineProvider() {
            @Override
            public void getOutline(View view, Outline outline) {
                outline.setRoundRect(0, 0, view.getWidth(), view.getHeight(), dp(TILE_RADIUS));
            }
        });
        tile.setClipToOutline(true);

        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(TILE_W), dp(TILE_H));
        lp.rightMargin = dp(16);
        tile.setLayoutParams(lp);

        tile.setOnFocusChangeListener(new View.OnFocusChangeListener() {
            @Override
            public void onFocusChange(View v, boolean hasFocus) {
                float s = hasFocus ? 1.1f : 1f;
                v.animate().scaleX(s).scaleY(s).setDuration(140).start();
                v.setElevation(hasFocus ? dp(10) : 0);
                tile.setForeground(hasFocus ? roundRect(Color.TRANSPARENT, Color.WHITE, dp(TILE_RADIUS)) : null);
                if (hasFocus) focusedName.setText(label);
            }
        });
        return tile;
    }

    // ------------------------------------------------------------------ yan panel

    private interface Action {
        void run();
    }

    /** Sağdan açılan panel. Geri tuşu kapatır ve odağı açıldığı yere döndürür. */
    private LinearLayout openPanel(String title, String hint) {
        if (panel != null) root.removeView(panel);
        else panelReturn = getCurrentFocus();
        FrameLayout shade = new FrameLayout(this);
        shade.setBackgroundColor(Color.argb(120, 0, 0, 0));
        shade.setClickable(true);

        LinearLayout sheet = new LinearLayout(this);
        sheet.setOrientation(LinearLayout.VERTICAL);
        sheet.setPadding(dp(22), dp(24), dp(22), dp(14));
        sheet.setBackground(roundRect(night ? Color.parseColor("#F21B2740") : Color.parseColor("#F7F3F6FA"), 0, dp(32)));
        TextView t = panelText(title, 24, true);
        t.setPadding(dp(10), 0, dp(10), 0);
        sheet.addView(t);
        TextView h = panelText(hint, 15, false);
        h.setPadding(dp(10), dp(4), dp(10), dp(14));
        sheet.addView(h);

        ScrollView scroll = new ScrollView(this);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.setFocusable(false);
        LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(list);
        sheet.addView(scroll);

        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(dp(400),
                ViewGroup.LayoutParams.MATCH_PARENT, Gravity.END);
        lp.setMargins(0, dp(24), dp(24), dp(24));
        shade.addView(sheet, lp);
        root.addView(shade, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        // Odak panelin dışına kaçmasın
        headerPill.setDescendantFocusability(ViewGroup.FOCUS_BLOCK_DESCENDANTS);
        shelf.setDescendantFocusability(ViewGroup.FOCUS_BLOCK_DESCENDANTS);
        updateChip.setFocusable(false);
        versionButton.setFocusable(false);
        sheet.setTranslationX(dp(430));
        sheet.animate().translationX(0).setDuration(200).start();
        panel = shade;
        return list;
    }

    private void closePanel() {
        // Önce odağı rafa taşı, sonra paneli kaldır: yoksa sistem odağı üst şeride verir
        shelf.setDescendantFocusability(ViewGroup.FOCUS_AFTER_DESCENDANTS);
        View back = panelReturn != null && panelReturn.getTag() != null
                ? row.findViewWithTag(panelReturn.getTag()) : null;
        if (back != null) back.requestFocus();
        else focusFirstTile();
        root.removeView(panel);
        panel = null;
        panelReturn = null;
        versionButton.setFocusable(true);
        headerPill.setDescendantFocusability(ViewGroup.FOCUS_AFTER_DESCENDANTS);
        updateChip.setFocusable(true);
    }

    private TextView panelText(String s, int sp, boolean bold) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(sp);
        t.setTextColor(night ? Color.WHITE : INK);
        t.setTypeface(Typeface.create(bold ? "sans-serif-medium" : "sans-serif", Typeface.NORMAL));
        return t;
    }

    private LinearLayout panelRow(Drawable icon, boolean tint, String label, final Action action) {
        final LinearLayout r = new LinearLayout(this);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setMinimumHeight(dp(56));
        r.setPadding(dp(14), dp(6), dp(14), dp(6));
        r.setFocusable(true);
        r.setClickable(true);
        final ImageView i = new ImageView(this);
        i.setImageDrawable(icon);
        LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(dp(tint ? 24 : 34), dp(tint ? 24 : 34));
        ilp.rightMargin = dp(16);
        r.addView(i, ilp);
        final TextView t = panelText(label, 18, false);
        t.setSingleLine(true);
        t.setEllipsize(TextUtils.TruncateAt.END);
        r.addView(t, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        final boolean tinted = tint;
        View.OnFocusChangeListener f = new View.OnFocusChangeListener() {
            @Override
            public void onFocusChange(View v, boolean on) {
                // Gece beyaz, gündüz koyu odak: iki temada da seçili satır açıkça görünür
                int back = night ? Color.WHITE : INK;
                int text = on ? (night ? INK : Color.WHITE) : (night ? Color.WHITE : INK);
                r.setBackground(on ? roundRect(back, 0, dp(18)) : null);
                t.setTextColor(text);
                if (tinted) i.setColorFilter(text, PorterDuff.Mode.SRC_IN);
                View mark = r.findViewWithTag("mark");
                if (mark != null) ((ImageView) mark).setColorFilter(text, PorterDuff.Mode.SRC_IN);
            }
        };
        r.setOnFocusChangeListener(f);
        f.onFocusChange(r, false);
        r.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                action.run();
            }
        });
        return r;
    }

    /** Uygulama listesi: OK ile eklenir veya çıkarılır, seçim anında kaydedilir. */
    private void showAppPicker() {
        LinearLayout list = openPanel("Ana ekrandaki uygulamalar", "OK ile ekle veya çıkar. Bitince Geri'ye bas.");
        List<String> favs = getFavorites();
        for (Map.Entry<String, String> e : allApps().entrySet()) {
            final String pkg = e.getKey();
            Drawable icon = null;
            try {
                icon = pm.getApplicationIcon(pkg);
            } catch (PackageManager.NameNotFoundException ignored) {
            }
            final ImageView mark = new ImageView(this);
            mark.setTag("mark");
            mark.setImageResource(R.drawable.ios_onay);
            mark.setVisibility(favs.contains(pkg) ? View.VISIBLE : View.INVISIBLE);
            LinearLayout r = panelRow(icon, false, e.getValue(), new Action() {
                @Override
                public void run() {
                    List<String> now = getFavorites();
                    boolean add = !now.contains(pkg);
                    if (add) now.add(pkg);
                    else now.remove(pkg);
                    saveFavorites(now);
                    mark.setVisibility(add ? View.VISIBLE : View.INVISIBLE);
                    refreshTiles();
                }
            });
            r.addView(mark, new LinearLayout.LayoutParams(dp(24), dp(24)));
            mark.setColorFilter(night ? Color.WHITE : INK, PorterDuff.Mode.SRC_IN);
            list.addView(r);
        }
        if (list.getChildCount() > 0) list.getChildAt(0).requestFocus();
    }

    /** Arka plan listesi: OK ile seçilir, hemen arkada görünür. */
    private void showWallpaperPicker() {
        LinearLayout list = openPanel("Arka plan", "OK ile seç. Bitince Geri'ye bas.");
        String chosen = prefs.getString(KEY_WALL, "");
        final List<ImageView> marks = new ArrayList<>();
        View first = wallRow(list, marks, "", "Gece / gündüz",
                night ? R.drawable.wall_night : R.drawable.wall_day, chosen);
        for (Object[] w : WALLS) {
            View r = wallRow(list, marks, (String) w[0], (String) w[1], (Integer) w[3], chosen);
            if (w[0].equals(chosen)) first = r;
        }
        first.requestFocus();
    }

    private View wallRow(LinearLayout list, final List<ImageView> marks, final String id, String label,
                         int thumb, String chosen) {
        final ImageView mark = new ImageView(this);
        mark.setTag("mark");
        mark.setImageResource(R.drawable.ios_onay);
        mark.setVisibility(id.equals(chosen) ? View.VISIBLE : View.INVISIBLE);
        mark.setColorFilter(night ? Color.WHITE : INK, PorterDuff.Mode.SRC_IN);
        marks.add(mark);
        BitmapFactory.Options o = new BitmapFactory.Options();
        o.inScaled = false;
        o.inSampleSize = id.isEmpty() ? 4 : 1;
        LinearLayout r = panelRow(null, false, label, new Action() {
            @Override
            public void run() {
                prefs.edit().putString(KEY_WALL, id).apply();
                for (ImageView m : marks) m.setVisibility(m == mark ? View.VISIBLE : View.INVISIBLE);
                applyWallpaper();
            }
        });
        ImageView img = (ImageView) r.getChildAt(0);
        img.setImageBitmap(BitmapFactory.decodeResource(getResources(), thumb, o));
        img.setScaleType(ImageView.ScaleType.CENTER_CROP);
        img.getLayoutParams().width = dp(96);
        img.getLayoutParams().height = dp(54);
        img.setOutlineProvider(new ViewOutlineProvider() {
            @Override
            public void getOutline(View view, Outline outline) {
                outline.setRoundRect(0, 0, view.getWidth(), view.getHeight(), dp(8));
            }
        });
        img.setClipToOutline(true);
        r.addView(mark, new LinearLayout.LayoutParams(dp(24), dp(24)));
        list.addView(r);
        return r;
    }

    private void showTileMenu(final String pkg) {
        LinearLayout list = openPanel(labelOf(pkg), "Kutucuğun yerini değiştir veya kaldır.");
        list.addView(panelRow(getDrawable(R.drawable.ios_solok), true, "Sola taşı", new Action() {
            @Override
            public void run() { moveTile(pkg, -1); }
        }));
        list.addView(panelRow(getDrawable(R.drawable.ios_sag), true, "Sağa taşı", new Action() {
            @Override
            public void run() { moveTile(pkg, 1); }
        }));
        list.addView(panelRow(getDrawable(R.drawable.ios_bilgi), true, "Uygulama bilgisi", new Action() {
            @Override
            public void run() {
                closePanel();
                openAppInfo(pkg);
            }
        }));
        list.addView(panelRow(getDrawable(R.drawable.ios_cop), true, "Ana ekrandan kaldır", new Action() {
            @Override
            public void run() {
                List<String> favs = getFavorites();
                favs.remove(pkg);
                saveFavorites(favs);
                refreshTiles();
                closePanel();
            }
        }));
        list.getChildAt(0).requestFocus();
    }

    /** Panel açık kalır: birkaç adım taşımak için menüyü yeniden açmak gerekmez. */
    private void moveTile(String pkg, int step) {
        List<String> favs = getFavorites();
        int i = favs.indexOf(pkg);
        int j = i + step;
        if (i < 0 || j < 0 || j >= favs.size()) return;
        Collections.swap(favs, i, j);
        saveFavorites(favs);
        refreshTiles();
        final View t = row.findViewWithTag(pkg);
        if (t != null) t.post(new Runnable() {
            @Override
            public void run() {
                rowScroll.smoothScrollTo(Math.max(0, t.getLeft() - dp(120)), 0);
            }
        });
    }

    // ------------------------------------------------------------------ eylemler

    private void launch(String pkg) {
        Intent i = launchIntent(pkg);
        if (i == null) {
            toast("Uygulama açılamadı");
            return;
        }
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        try {
            startActivity(i);
        } catch (ActivityNotFoundException | SecurityException e) {
            toast("Uygulama açılamadı");
        }
    }

    private Intent launchIntent(String pkg) {
        Intent i = null;
        try {
            i = pm.getLeanbackLaunchIntentForPackage(pkg);
        } catch (Exception ignored) {
        }
        if (i == null) i = pm.getLaunchIntentForPackage(pkg);
        return i;
    }

    private void openSettings() {
        try {
            startActivity(new Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        } catch (ActivityNotFoundException e) {
            toast("Ayarlar açılamadı");
        }
    }

    private void openAppInfo(String pkg) {
        try {
            startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.parse("package:" + pkg)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        } catch (ActivityNotFoundException e) {
            toast("Uygulama bilgisi açılamadı");
        }
    }

    private void shareApp() {
        Intent send = new Intent(Intent.ACTION_SEND);
        send.setType("text/plain");
        send.putExtra(Intent.EXTRA_SUBJECT, "Karadeniz Launcher");
        send.putExtra(Intent.EXTRA_TEXT, "Karadeniz Launcher v" + versionName()
                + " — Android TV için sade ana ekran.\n"
                + "https://github.com/karadenizmehmet-debug/Android-launcher\n"
                + "Mehmet Karadeniz, 2026-2027");
        try {
            startActivity(Intent.createChooser(send, "Paylaş"));
        } catch (ActivityNotFoundException e) {
            toast("Bu TV'de paylaşım uygulaması yok");
        }
    }

    // ------------------------------------------------------------------ veri

    private Map<String, String> allApps() {
        Map<String, String> map = new LinkedHashMap<>();
        List<ResolveInfo> list = new ArrayList<>();
        list.addAll(pm.queryIntentActivities(
                new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER), 0));
        list.addAll(pm.queryIntentActivities(
                new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0));

        List<String[]> pairs = new ArrayList<>();
        for (ResolveInfo ri : list) {
            String pkg = ri.activityInfo.packageName;
            if (pkg.equals(getPackageName())) continue;
            boolean dup = false;
            for (String[] p : pairs) if (p[0].equals(pkg)) { dup = true; break; }
            if (dup) continue;
            pairs.add(new String[]{pkg, ri.loadLabel(pm).toString()});
        }
        final Collator col = Collator.getInstance(TR);
        Collections.sort(pairs, new Comparator<String[]>() {
            @Override
            public int compare(String[] a, String[] b) {
                return col.compare(a[1], b[1]);
            }
        });
        for (String[] p : pairs) map.put(p[0], p[1]);
        return map;
    }

    private void seedFavorites() {
        List<String> seed = new ArrayList<>();
        List<ResolveInfo> tv = pm.queryIntentActivities(
                new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER), 0);
        for (ResolveInfo ri : tv) {
            String pkg = ri.activityInfo.packageName;
            if (pkg.equals(getPackageName()) || seed.contains(pkg)) continue;
            seed.add(pkg);
            if (seed.size() >= FIRST_RUN_APP_COUNT) break;
        }
        saveFavorites(seed);
        prefs.edit().putBoolean(KEY_INIT, true).apply();
    }

    private List<String> getFavorites() {
        List<String> out = new ArrayList<>();
        String raw = prefs.getString(KEY_FAVS, "");
        if (raw.isEmpty()) return out;
        for (String s : raw.split(",")) if (!s.isEmpty()) out.add(s);
        return out;
    }

    /** Kaldırılmış uygulamaları listeden düşürür. */
    private List<String> cleanFavorites() {
        List<String> favs = getFavorites();
        List<String> ok = new ArrayList<>();
        for (String p : favs) if (launchIntent(p) != null) ok.add(p);
        if (ok.size() != favs.size()) saveFavorites(ok);
        return ok;
    }

    private void saveFavorites(List<String> favs) {
        prefs.edit().putString(KEY_FAVS, TextUtils.join(",", favs)).apply();
    }

    // ------------------------------------------------------------------ yardımcılar

    private void updateClock() {
        if (clockView == null) return;
        clockView.setText(new SimpleDateFormat("HH:mm", TR).format(new Date()));
        dateView.setText(new SimpleDateFormat("d MMMM EEEE", TR).format(new Date()));
    }

    private String labelOf(String pkg) {
        try {
            return pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString();
        } catch (PackageManager.NameNotFoundException e) {
            return pkg;
        }
    }

    private String versionName() {
        try {
            return pm.getPackageInfo(getPackageName(), 0).versionName;
        } catch (PackageManager.NameNotFoundException e) {
            return "";
        }
    }

    private GradientDrawable roundRect(int fill, int stroke, int radius) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(fill);
        g.setCornerRadius(radius);
        if (stroke != 0) g.setStroke(dp(3), stroke);
        return g;
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }

    private void toast(String msg) {
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
    }
}
