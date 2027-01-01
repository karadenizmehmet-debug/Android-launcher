/*
 * K Launcher — Android TV için sade ana ekran (launcher)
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
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Outline;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.Rect;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;
import android.graphics.drawable.TransitionDrawable;
import android.net.Uri;
import android.os.Build;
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

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.text.Collator;
import java.text.SimpleDateFormat;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends Activity {

    static final String PREFS = "sadeev";
    /** Satırların uygulamaları: "favs", "favs2", "favs3"... */
    private static final String KEY_FAVS = "favs";
    private static final int MAX_ROWS = 5;
    private static final String KEY_ROWS = "satir_sayisi";
    /** 4.0 öncesinde en çok iki satır vardı. */
    private static final String KEY_ROW2 = "ikinci_satir";
    private static final String KEY_INIT = "init";
    private static final String KEY_WALL = "duvar";
    /** Yüklenen fotoğraf seçiliyse KEY_WALL bu ekle başlar. */
    private static final String FILE_PREFIX = "f:";
    private static final String KEY_SLIDE_MIN = "sira_dakika";
    private static final String KEY_SLIDE_FROM = "sira_kaynak";
    private static final String KEY_SLIDE_AT = "sira_son";
    private static final String KEY_SLIDE_PICKS = "sira_secilen";
    private static final String KEY_BACKGROUND = "arkada_calsin:";
    private static final String KEY_INBOX = "gelenleri_al";
    private static final int ASK_PHOTOS = 7;
    private static final String KEY_IDLE_MIN = "bosta_dakika";
    private static final int IDLE_DEFAULT = 3;
    private static final int[] IDLE_MIN = {0, 1, 2, 3, 5, 10, 15, 30};
    private static final int[] SLIDE_MIN = {0, 1, 5, 10, 15, 30, 60, 120, 180, 360, 720, 1440};
    private static final String[] SLIDE_FROM = {"Hepsi", "Hazır olanlar", "Yüklenenler", "Seçtiklerim"};
    private static final int FROM_PICKS = 3;
    private static final String TAG_ADD = "__add__";
    private static final int FIRST_RUN_APP_COUNT = 10;

    // Kutucuk boyutu (16:9, TV banner oranı)
    private static final int PANEL_W = 300;
    private static final String KEY_TILE_SIZE = "kutucuk_boyu";
    private static final int[] TILE_H = {72, 86, 99};
    private static final String[] TILE_SIZE = {"Küçük", "Orta", "Büyük"};
    private static final String KEY_TILE_ALPHA = "kutucuk_saydam";
    private static final float[] TILE_ALPHA = {1f, 0.86f, 0.7f};
    private static final String[] TILE_CLEAR = {"Kapalı", "Az", "Çok"};
    private static final int TILE_RADIUS = 14;
    private static final int CARD_W = 300;
    private static final int CARD_H = 108;
    private static final int CARD_RADIUS = 18;

    private static final int INK = Color.parseColor("#0F1B2E");
    private static final Locale TR = new Locale("tr", "TR");

    /** Kayıtlı ad, görünen ad, 4K görsel, küçük önizleme. Kaynaklar README'de. */
    private static final Object[][] WALLS = {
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

    private SharedPreferences prefs;
    private PackageManager pm;

    private ImageView wallpaper;
    private final LinearLayout[] row = new LinearLayout[MAX_ROWS];
    private final HorizontalScrollView[] rowScroll = new HorizontalScrollView[MAX_ROWS];
    /** Ekrandaki satır. Satırlar üst üste durur, hep aynı yerde yalnız biri görünür. */
    private int shownRow;
    private LinearLayout rowDots;
    /** Üst şeritteki düğmenin altında beliren ad */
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
    private String wallShown = "";
    /** Panellerin rengi: ekrandaki fotoğrafın koyultulmuş ortalaması. */
    private int panelColor = Color.rgb(20, 27, 40);
    private LinearLayout weatherBox;
    private ImageView weatherIcon;
    private TextView weatherText;
    private HavaDurumu weather;
    private Kilit locks;
    private Calan media;
    /** Bu ekrandan en son açılan uygulama */
    private static String lastLaunched;
    private LinearLayout mediaCard;
    private FrameLayout mediaCover;
    private ImageView mediaArt;
    private TextView mediaTitle;
    private TextView mediaArtist;
    private ImageView mediaPlayIcon;
    private View mediaBar;
    private TextView mediaCoverName;
    private ImageView mediaPrevIcon;
    private ImageView mediaNextIcon;
    private TextView mediaPrevName;
    private TextView mediaNextName;
    private View mediaPlayKey;
    /** Kartta radyo varken yan tuşlar Kapat ve Değiştir olur. */
    private boolean radioOnCard;
    private LinearLayout radioPill;
    private ImageView radioLogo;
    private TextView radioName;
    private TextView radioState;
    private ImageView radioPlay;
    private String radioShown = "";
    private TextView mediaPlayName;
    private TextView mediaAt;
    private TextView mediaLength;
    private View mediaFill;
    private Calan.Parca mediaNow;
    /** Karttaki kapağın ait olduğu şarkı: kapak her saniye yeniden çizilmesin. */
    private String mediaArtKey;
    private TelefondanAl phone;
    private Action panelBack;
    private PinInput pinInput;
    private boolean uploadsOpen;
    private LinearLayout brand;
    private View footer;
    private HavaDurumu.Hava weatherNow;
    /** Boşta ekranı; kapalıyken null */
    private FrameLayout idle;
    private TextView idleClock;
    private TextView idleDate;
    private TextView idleWeather;
    private LinearLayout idleSong;
    private ImageView idleArt;
    private TextView idleTitle;
    private TextView idleArtist;
    private String idleMinute = "";
    /** Boşta ekranını kapatan tuş; bırakılana kadar başka işe yaramasın */
    private int swallowKey;
    private final Runnable idleStart = this::startIdle;
    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private final Handler handler = new Handler(Looper.getMainLooper());

    private final Runnable clockTick = new Runnable() {
        @Override
        public void run() {
            updateClock();
            weather.bak();
            slideIfDue();
            checkInbox();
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
        // 3.0 ve öncesindeki gece / gündüz seçimi: gündüz kullanan aynı arka planı görmeye devam etsin
        if (prefs.contains("night")) {
            boolean day = !prefs.getBoolean("night", true) && prefs.getString(KEY_WALL, "").isEmpty();
            prefs.edit().remove("night").putString(KEY_WALL, day ? "gunduz" : prefs.getString(KEY_WALL, "")).apply();
        }
        moveOldRadios();
        locks = new Kilit(prefs);
        weather = new HavaDurumu(this::showWeather);
        media = new Calan(this, this::showMedia);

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
        if (savedInstanceState == null) receivePhotos(getIntent());
    }

    @Override
    protected void onResume() {
        super.onResume();
        updater.bak();
        // Arka plan, müzik üstünde açılan ekrandan değiştirilmiş olabilir
        applyWallpaper();
        showRadioPill(mediaCard.getVisibility() != View.VISIBLE);
        media.basla(inBackground(this, lastLaunched) ? lastLaunched : null);
        handler.removeCallbacks(clockTick);
        handler.post(clockTick);
        buildRow(false);
        checkInbox();
        restartIdle();
    }

    @Override
    protected void onPause() {
        super.onPause();
        media.dur();
        handler.removeCallbacks(clockTick);
        handler.removeCallbacks(idleStart);
        stopIdle();
        // Ekrandan çıkınca telefona açılan kapı da kapansın
        if (phone != null) closePanel();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        updater.kapat();
        weather.kapat();
        stopPhone();
        worker.shutdown();
        try {
            unregisterReceiver(packageReceiver);
        } catch (IllegalArgumentException ignored) {
        }
    }

    @Override
    public void onBackPressed() {
        if (panel != null) {
            if (panelBack != null) panelBack.run();
            else closePanel();
            return;
        }
        // Ana ekranda geri tuşu yalnızca ilk kutucuğa döner.
        focusFirstTile();
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        stopIdle();
        receivePhotos(intent);
        if (panel != null) closePanel();
        focusFirstTile();
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent e) {
        int k = e.getKeyCode();
        restartIdle();
        // Yukarı ve aşağı tuşları satır değiştirir; ilk satırın üstünde oynatıcı durur
        if (idle == null && panel == null && (k == KeyEvent.KEYCODE_DPAD_DOWN || k == KeyEvent.KEYCODE_DPAD_UP)
                && getCurrentFocus() != null && getCurrentFocus().getTag() instanceof String
                && findTile(getCurrentFocus().getTag()) == getCurrentFocus()) {
            int to = shownRow + (k == KeyEvent.KEYCODE_DPAD_DOWN ? 1 : -1);
            if (to >= rowCount()) return true;
            if (to >= 0) {
                if (e.getAction() == KeyEvent.ACTION_DOWN) stepRow(to);
                return true;
            }
            // İlk satırdan yukarısı oynatıcı ya da radyo; üst şeride oradan geçilir
            if (e.getAction() == KeyEvent.ACTION_DOWN) {
                (mediaCard.getVisibility() == View.VISIBLE ? mediaPlayKey : radioPill).requestFocus();
            }
            return true;
        }
        boolean fresh = e.getAction() == KeyEvent.ACTION_DOWN && e.getRepeatCount() == 0;
        if (swallowKey != 0 && k == swallowKey && !fresh) {
            if (e.getAction() == KeyEvent.ACTION_UP) swallowKey = 0;
            return true;
        }
        // Ses ve müzik tuşları boşta ekranını kapatmaz; diğer ilk tuş yalnızca ana ekranı geri getirir
        if (idle != null && !isSoundKey(k)) {
            if (fresh) {
                swallowKey = k;
                stopIdle();
            }
            return true;
        }
        if (pinInput != null) {
            // PIN, kumandanın rakam tuşlarıyla da yazılır
            int d = k >= KeyEvent.KEYCODE_0 && k <= KeyEvent.KEYCODE_9 ? k - KeyEvent.KEYCODE_0
                    : k >= KeyEvent.KEYCODE_NUMPAD_0 && k <= KeyEvent.KEYCODE_NUMPAD_9 ? k - KeyEvent.KEYCODE_NUMPAD_0 : -1;
            if (d >= 0) {
                if (e.getAction() == KeyEvent.ACTION_DOWN && e.getRepeatCount() == 0) pinInput.digit(d);
                return true;
            }
        }
        return super.dispatchKeyEvent(e);
    }

    @Override
    public void onRequestPermissionsResult(int code, String[] names, int[] results) {
        super.onRequestPermissionsResult(code, names, results);
        if (code != ASK_PHOTOS) return;
        if (Fotograflar.izinVar(this)) {
            prefs.edit().putBoolean(KEY_INBOX, true).apply();
            checkInbox();
        } else {
            toast("İzin verilmedi. QR ile göndermek izinsiz de çalışır");
        }
        if (uploadsOpen) showUploads();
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

        // Yazıların altındaki yumuşak karartma: her fotoğrafta okunur kalsınlar
        root.addView(scrim(GradientDrawable.Orientation.TOP_BOTTOM, 150), new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(290), Gravity.TOP));
        root.addView(scrim(GradientDrawable.Orientation.BOTTOM_TOP, 170), new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(270), Gravity.BOTTOM));

        // Sol üst: ad + sürüm (sade, küçük)
        brand = new LinearLayout(this);
        brand.setOrientation(LinearLayout.HORIZONTAL);
        brand.setGravity(Gravity.CENTER_VERTICAL);
        TextView name = shadowText("K Launcher", 18, true);
        name.setTypeface(font("kalin"));
        // Sürüm yazısı düğmedir: OK ile güncelleme hemen denetlenir
        final TextView ver = shadowText("v" + versionName(), 13, false);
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
                nameUnder(v, on ? "Güncellemeyi denetle" : null);
            }
        });
        versionButton = ver;
        brand.addView(name);
        brand.addView(ver);
        // Aynı satırda tarih ve hava
        dateView = shadowText("", 15, true);
        dateView.setTypeface(font("orta"));
        LinearLayout.LayoutParams tlp = wrap();
        tlp.leftMargin = dp(14);
        brand.addView(dateView, tlp);
        LinearLayout.LayoutParams wlp = wrap();
        wlp.leftMargin = dp(8);
        brand.addView(weatherView(), wlp);
        FrameLayout.LayoutParams blp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.TOP | Gravity.START);
        blp.setMargins(dp(48), dp(28), 0, 0);
        root.addView(brand, blp);

        // Sağ üst: kaynak, arka plan, ayarlar
        headerPill = new LinearLayout(this);
        headerPill.setOrientation(LinearLayout.HORIZONTAL);
        headerPill.setGravity(Gravity.CENTER_VERTICAL);
                headerPill.setClipChildren(false);
        headerPill.setClipToPadding(false);
        // Büyüyen odak yuvarlağı kırpılmasın
        headerPill.setPadding(dp(4), dp(4), dp(4), dp(4));

        headerPill.addView(roundButton(new ImageView(this), R.drawable.ios_kaynak, "Kaynak", v -> showSources()));
        headerPill.addView(roundButton(new ImageView(this), R.drawable.ios_resim, "Arka plan",
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        showWallpaperPicker();
                    }
                }));
        headerPill.addView(roundButton(new ImageView(this), R.drawable.ios_ayar, "Ayarlar",
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        showSettings();
                    }
                }));

        FrameLayout.LayoutParams hlp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.TOP | Gravity.END);
        hlp.setMargins(0, dp(18), dp(34), 0);
        root.addView(headerPill, hlp);

        // Adın hemen altında büyük saat; sağda radyo ya da çalan müzik
        LinearLayout time = new LinearLayout(this);
        time.setPadding(dp(48), dp(6), dp(48), 0);
        time.setClipToPadding(false);
        time.setClipChildren(false);
        clockView = clock(88);
        time.addView(clockView, wrap());
        // Kart ya da radyo sağ kenarda dursun
        time.addView(new View(this), new LinearLayout.LayoutParams(0, 1, 1f));
        time.setClipChildren(false);
        time.setClipToPadding(false);
        time.addView(mediaView());
        time.addView(radioPill());

        // Güncelleme hazır olunca sürüm yazısının yanında çıkan düğme
        updateChip = new LinearLayout(this);
        updateChip.setGravity(Gravity.CENTER_VERTICAL);
        updateChip.setPadding(dp(12), dp(6), dp(14), dp(6));
        updateChip.setVisibility(View.GONE);
        final ImageView updateIcon = new ImageView(this);
        updateIcon.setImageResource(R.drawable.ios_indir);
        updateChip.addView(updateIcon, new LinearLayout.LayoutParams(dp(16), dp(16)));
        updateText = new TextView(this);
        updateText.setTextSize(13);
        updateText.setPadding(dp(8), 0, 0, 0);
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
                updateChip.setBackground(roundRect(f ? Color.WHITE : Color.argb(45, 255, 255, 255), 0, dp(16)));
                updateText.setTextColor(f ? INK : Color.WHITE);
                updateIcon.setColorFilter(f ? INK : Color.WHITE, PorterDuff.Mode.SRC_IN);
            }
        };
        updateChip.setOnFocusChangeListener(chipFocus);
        chipFocus.onFocusChange(updateChip, false);
        LinearLayout.LayoutParams ulp = wrap();
        ulp.leftMargin = dp(8);
        brand.addView(updateChip, ulp);

        // Üstte saat satırı, altta kutucuklar; arası duvar kâğıdına kalır. Çerçeve yok, sıra ekranın kenarına kadar akar.
        shelf = new LinearLayout(this);
        shelf.setOrientation(LinearLayout.VERTICAL);
        shelf.setClipChildren(false);
        shelf.addView(time);
        shelf.addView(new View(this), new LinearLayout.LayoutParams(1, 0, 1f));

        FrameLayout rows = new FrameLayout(this);
        rows.setClipChildren(false);
        for (int i = 0; i < row.length; i++) {
            rowScroll[i] = new HorizontalScrollView(this);
            rowScroll[i].setHorizontalScrollBarEnabled(false);
            rowScroll[i].setClipToPadding(false);
            row[i] = new LinearLayout(this);
            row[i].setClipChildren(false);
            row[i].setClipToPadding(false);
            // Büyüyen odak kutucuğu kırpılmasın diye boşluk.
            row[i].setPadding(dp(48), dp(14), dp(34), dp(4));
            rowScroll[i].addView(row[i]);
            rows.addView(rowScroll[i]);
        }
        // Kaçıncı satırda olunduğu: sol kenarda küçük noktalar
        rowDots = new LinearLayout(this);
        rowDots.setOrientation(LinearLayout.VERTICAL);
        FrameLayout.LayoutParams dlp = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.START | Gravity.CENTER_VERTICAL);
        dlp.setMargins(dp(20), 0, 0, dp(14));
        rows.addView(rowDots, dlp);
        shelf.addView(rows);

        focusedName = shadowText("", 13, true);
        focusedName.setAlpha(0f);
        root.addView(focusedName, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        FrameLayout.LayoutParams rlp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
        rlp.setMargins(0, dp(70), 0, dp(30));
        root.addView(shelf, rlp);
        focusedName.bringToFront();

        // Telif (çok küçük, sağ alt)
        footer = shadowText("Hava: Open-Meteo.com   © Mehmet Karadeniz, 2026-2027", 11, false);
        footer.setAlpha(0.7f);
        FrameLayout.LayoutParams flp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.BOTTOM | Gravity.END);
        flp.setMargins(0, 0, dp(48), dp(14));
        root.addView(footer, flp);

        setContentView(root);
        applyWallpaper();
        buildRow(true);
        updateClock();
    }

    /** Seçili arka planı ekran boyutunda, arayüzü bekletmeden açar. */
    private void applyWallpaper() {
        String chosen = prefs.getString(KEY_WALL, "");
        int res = R.drawable.wall_night;
        File photo = null;
        if (chosen.startsWith(FILE_PREFIX)) {
            File f = Fotograflar.dosya(this, chosen.substring(FILE_PREFIX.length()));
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
        final int w = getResources().getDisplayMetrics().widthPixels;
        final int h = getResources().getDisplayMetrics().heightPixels;
        worker.execute(() -> {
            Bitmap ready = null;
            try {
                ready = decodeCover(id, file, w, h);
            } catch (OutOfMemoryError ignored) {
            }
            final Bitmap b = ready;
            final int tone = b == null ? panelColor : tone(b);
            handler.post(() -> {
                // Bu arada başka arka plan seçildiyse eskisini gösterme
                if (b == null || !wallShown.equals(key)) return;
                panelColor = tone;
                fadeTo(b);
            });
        });
    }

    /** Fotoğrafın ortalama rengini, üstünde beyaz yazı okunacak koyulukta verir. */
    private static int tone(Bitmap b) {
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
                : BitmapFactory.decodeResource(getResources(), id, o);
    }

    private void fadeTo(Bitmap b) {
        Drawable old = wallpaper.getDrawable();
        if (old instanceof TransitionDrawable) old = ((TransitionDrawable) old).getDrawable(1);
        Drawable now = new BitmapDrawable(getResources(), b);
        if (old == null) {
            wallpaper.setImageDrawable(now);
            return;
        }
        final TransitionDrawable t = new TransitionDrawable(new Drawable[]{old, now});
        wallpaper.setImageDrawable(t);
        t.startTransition(700);
        // Geçiş bitince eski görseli bırak
        final Drawable last = now;
        handler.postDelayed(() -> {
            if (wallpaper.getDrawable() == t) wallpaper.setImageDrawable(last);
        }, 800);
    }

    // ------------------------------------------------------------------ sırayla değişen arka plan

    private List<String> slideList() {
        int from = prefs.getInt(KEY_SLIDE_FROM, 0);
        List<String> l = new ArrayList<>();
        if (from == FROM_PICKS) {
            // Silinmiş fotoğraflar kendiliğinden düşer
            Set<String> p = picks();
            for (String f : Fotograflar.listele(this)) if (p.contains(FILE_PREFIX + f)) l.add(FILE_PREFIX + f);
            if (p.contains("")) l.add("");
            for (Object[] w : WALLS) if (p.contains((String) w[0])) l.add((String) w[0]);
            return l;
        }
        if (from != 1) for (String f : Fotograflar.listele(this)) l.add(FILE_PREFIX + f);
        if (from != 2) for (Object[] w : WALLS) l.add((String) w[0]);
        return l;
    }

    private Set<String> picks() {
        return new HashSet<>(prefs.getStringSet(KEY_SLIDE_PICKS, Collections.<String>emptySet()));
    }

    /** Görseli sıraya ekler ya da çıkarır; eklendiyse true döner. */
    private boolean togglePick(String id) {
        Set<String> p = picks();
        boolean add = p.add(id);
        if (!add) p.remove(id);
        prefs.edit().putStringSet(KEY_SLIDE_PICKS, p).apply();
        return add;
    }

    /** Seçim bitince sıra yalnız seçilenlerle döner; süre seçilmemişse sorulur. */
    private void finishPicking() {
        boolean uploads = uploadsOpen;
        if (picks().isEmpty()) {
            if (prefs.getInt(KEY_SLIDE_FROM, 0) == FROM_PICKS) prefs.edit().putInt(KEY_SLIDE_FROM, 0).apply();
            showWallpapers(uploads, false);
            return;
        }
        prefs.edit().putInt(KEY_SLIDE_FROM, FROM_PICKS).apply();
        int min = prefs.getInt(KEY_SLIDE_MIN, 0);
        if (min == 0) {
            showSlide();
            return;
        }
        List<String> l = slideList();
        if (!l.isEmpty() && !l.contains(prefs.getString(KEY_WALL, ""))) chooseWallpaper(l.get(0));
        toast(l.size() + " görsel sırayla değişecek: " + minutes(min));
        showWallpapers(uploads, false);
    }

    private void slideIfDue() {
        int min = prefs.getInt(KEY_SLIDE_MIN, 0);
        if (min == 0) return;
        long now = System.currentTimeMillis();
        long last = prefs.getLong(KEY_SLIDE_AT, 0);
        // TV saati geri alınmışsa da takılıp kalmasın
        if (now >= last && now - last < min * 60000L) return;
        List<String> l = slideList();
        if (l.isEmpty()) return;
        chooseWallpaper(l.get((l.indexOf(prefs.getString(KEY_WALL, "")) + 1) % l.size()));
    }

    /** Seçimi kaydeder; sıralı değişimde süre yeniden başlar. */
    private void chooseWallpaper(String key) {
        prefs.edit().putString(KEY_WALL, key).putLong(KEY_SLIDE_AT, System.currentTimeMillis()).apply();
        applyWallpaper();
    }

    private static String minutes(int m) {
        return m == 0 ? "Kapalı" : m < 60 ? m + " dakika" : (m / 60) + " saat";
    }

    // ------------------------------------------------------------------ hava durumu

    private View weatherView() {
        weatherBox = new LinearLayout(this);
        weatherBox.setId(View.generateViewId());
        weatherBox.setGravity(Gravity.CENTER_VERTICAL);
        weatherBox.setPadding(dp(10), dp(4), dp(12), dp(4));
        weatherBox.setVisibility(View.GONE);
        weatherBox.setFocusable(true);
        weatherBox.setClickable(true);
        weatherIcon = new ImageView(this);
        weatherBox.addView(weatherIcon, new LinearLayout.LayoutParams(dp(20), dp(20)));
        weatherText = shadowText("", 15, true);
        weatherText.setTypeface(font("orta"));
        weatherText.setEllipsize(TextUtils.TruncateAt.END);
        weatherText.setPadding(dp(8), 0, 0, 0);
        weatherBox.addView(weatherText);
        weatherBox.setOnClickListener(v -> showForecast());
        weatherBox.setOnFocusChangeListener((v, on) -> {
            weatherBox.setBackground(on ? roundRect(Color.WHITE, 0, dp(16)) : null);
            weatherText.setTextColor(on ? INK : Color.WHITE);
            weatherText.setShadowLayer(on ? 0 : dp(4), 0, dp(1), Color.argb(140, 0, 0, 0));
            weatherIcon.setColorFilter(on ? INK : Color.WHITE, PorterDuff.Mode.SRC_IN);
        });
        return weatherBox;
    }

    private void showWeather(HavaDurumu.Hava h) {
        weatherNow = h;
        if (h == null && weatherBox.hasFocus()) focusFirstTile();
        weatherBox.setVisibility(h == null ? View.GONE : View.VISIBLE);
        if (h == null) return;
        weatherIcon.setImageResource(h.simge);
        weatherText.setText("Akşehir " + h.derece + "°, " + h.durum.toLowerCase(TR));
        weatherBox.setContentDescription("Saatlik hava, " + weatherText.getText());
    }

    /** Saatlik ve 5 günlük tahmin. Sol ve sağ tuşları saatleri kaydırır. */
    private void showForecast() {
        HavaDurumu.Hava h = weatherNow;
        if (h == null) return;
        if (panel != null) root.removeView(panel);
        else panelReturn = getCurrentFocus();
        leavePanel();
        shelf.setAlpha(0f);

        FrameLayout shade = new FrameLayout(this);
        shade.setBackgroundColor(Color.argb(120, 0, 0, 0));
        shade.setClickable(true);
        LinearLayout sheet = new LinearLayout(this);
        sheet.setOrientation(LinearLayout.VERTICAL);
        sheet.setPadding(0, dp(20), 0, dp(18));
        GradientDrawable back = roundRect((panelColor & 0xFFFFFF) | 0xF0000000, 0, dp(CARD_RADIUS));
        back.setStroke(1, Color.argb(50, 255, 255, 255));
        sheet.setBackground(back);

        LinearLayout head = new LinearLayout(this);
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.setPadding(dp(28), 0, dp(28), dp(14));
        head.addView(tinted(h.simge), new LinearLayout.LayoutParams(dp(40), dp(40)));
        TextView now = panelText(h.derece + "°", 40, false);
        now.setIncludeFontPadding(false);
        now.setPadding(dp(14), 0, dp(16), 0);
        head.addView(now);
        LinearLayout words = new LinearLayout(this);
        words.setOrientation(LinearLayout.VERTICAL);
        words.addView(panelText("Akşehir", 17, true));
        TextView state = panelText(h.durum, 14, false);
        state.setAlpha(0.8f);
        words.addView(state);
        head.addView(words);
        sheet.addView(head);

        final HorizontalScrollView hours = new HorizontalScrollView(this);
        hours.setHorizontalScrollBarEnabled(false);
        hours.setFocusable(true);
        hours.setClipToPadding(false);
        hours.setPadding(dp(16), 0, dp(16), 0);
        hours.setHorizontalFadingEdgeEnabled(true);
        hours.setFadingEdgeLength(dp(40));
        if (Build.VERSION.SDK_INT >= 26) hours.setDefaultFocusHighlightEnabled(false);
        LinearLayout line = new LinearLayout(this);
        for (HavaDurumu.Dilim d : h.saatler) {
            LinearLayout cell = new LinearLayout(this);
            cell.setOrientation(LinearLayout.VERTICAL);
            cell.setGravity(Gravity.CENTER_HORIZONTAL);
            TextView t = panelText(d.ad, 13, line.getChildCount() == 0);
            t.setAlpha(line.getChildCount() == 0 ? 1f : 0.8f);
            cell.addView(t, wrap());
            LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(dp(24), dp(24));
            ilp.setMargins(0, dp(8), 0, dp(6));
            cell.addView(tinted(d.simge), ilp);
            cell.addView(panelText(d.derece + "°", 17, true), wrap());
            cell.addView(rain(d.yagis), wrap());
            line.addView(cell, new LinearLayout.LayoutParams(dp(58), ViewGroup.LayoutParams.WRAP_CONTENT));
        }
        hours.addView(line);
        sheet.addView(hours);

        View rule = new View(this);
        rule.setBackgroundColor(Color.argb(40, 255, 255, 255));
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(1));
        rlp.setMargins(dp(28), dp(12), dp(28), dp(8));
        sheet.addView(rule, rlp);

        int low = Integer.MAX_VALUE, high = Integer.MIN_VALUE;
        for (HavaDurumu.Dilim d : h.gunler) {
            low = Math.min(low, d.enDusuk);
            high = Math.max(high, d.derece);
        }
        for (HavaDurumu.Dilim d : h.gunler) {
            LinearLayout day = new LinearLayout(this);
            day.setGravity(Gravity.CENTER_VERTICAL);
            day.setPadding(dp(28), 0, dp(28), 0);
            day.addView(panelText(d.ad, 15, true), new LinearLayout.LayoutParams(dp(120), ViewGroup.LayoutParams.WRAP_CONTENT));
            day.addView(tinted(d.simge), new LinearLayout.LayoutParams(dp(22), dp(22)));
            TextView wet = rain(d.yagis);
            wet.setPadding(dp(10), 0, 0, 0);
            day.addView(wet, new LinearLayout.LayoutParams(dp(74), ViewGroup.LayoutParams.WRAP_CONTENT));
            TextView min = panelText(d.enDusuk + "°", 15, false);
            min.setAlpha(0.8f);
            min.setGravity(Gravity.END);
            day.addView(min, new LinearLayout.LayoutParams(dp(40), ViewGroup.LayoutParams.WRAP_CONTENT));
            // Çubuk, günün sıcaklık aralığını beş günün tamamına göre gösterir
            LinearLayout track = new LinearLayout(this);
            track.setBackground(roundRect(Color.argb(45, 255, 255, 255), 0, dp(3)));
            View bar = new View(this);
            bar.setBackground(roundRect(Color.WHITE, 0, dp(3)));
            track.addView(new View(this), new LinearLayout.LayoutParams(0, 1, d.enDusuk - low));
            track.addView(bar, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, Math.max(0.5f, d.derece - d.enDusuk)));
            track.addView(new View(this), new LinearLayout.LayoutParams(0, 1, high - d.derece));
            LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(0, dp(6), 1f);
            tlp.setMargins(dp(14), 0, dp(14), 0);
            day.addView(track, tlp);
            day.addView(panelText(d.derece + "°", 15, true), new LinearLayout.LayoutParams(dp(40), ViewGroup.LayoutParams.WRAP_CONTENT));
            sheet.addView(day, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(32)));
        }
        shade.addView(sheet, new FrameLayout.LayoutParams(dp(700), ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER));
        shade.setAlpha(0f);
        shade.animate().alpha(1f).setDuration(140).start();
        mount(shade);
        hours.requestFocus();
    }

    private ImageView tinted(int res) {
        ImageView i = new ImageView(this);
        i.setImageResource(res);
        i.setColorFilter(Color.WHITE, PorterDuff.Mode.SRC_IN);
        return i;
    }

    /** Yağış ihtimali; düşükse yer kaplar ama görünmez. */
    private TextView rain(int percent) {
        TextView t = panelText("%" + percent, 12, true);
        t.setTextColor(Color.parseColor("#9CCBFF"));
        if (percent < 10) t.setVisibility(View.INVISIBLE);
        return t;
    }

    // ------------------------------------------------------------------ boşta ekranı

    private static boolean isSoundKey(int k) {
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

    private void restartIdle() {
        handler.removeCallbacks(idleStart);
        int min = prefs.getInt(KEY_IDLE_MIN, IDLE_DEFAULT);
        if (min > 0) handler.postDelayed(idleStart, min * 60000L);
    }

    /** Kutucuklar ve düğmeler gider; duvar kâğıdı, büyük saat ve çalan şarkı kalır. */
    private void startIdle() {
        if (idle != null) return;
        // Açık panel varken (QR, liste) bekle
        if (panel != null) {
            restartIdle();
            return;
        }
        nameUnder(shelf, null);
        idle = new FrameLayout(this);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        // Saatin parıltısı kutunun kenarında düz kesilmesin
        idle.setClipChildren(false);
        box.setClipChildren(false);
        idleClock = clock(136);
        box.addView(idleClock);
        idleDate = shadowText("", 26, true);
        idleDate.setTypeface(font("orta"));
        idleDate.setPadding(0, dp(12), 0, 0);
        box.addView(idleDate);
        idleWeather = shadowText("", 19, false);
        idleWeather.setTypeface(font("orta"));
        idleWeather.setPadding(0, dp(4), 0, 0);
        box.addView(idleWeather);

        idleSong = new LinearLayout(this);
        idleSong.setGravity(Gravity.CENTER_VERTICAL);
        idleSong.setPadding(0, dp(22), 0, 0);
        idleArt = new ImageView(this);
        idleArt.setScaleType(ImageView.ScaleType.CENTER_CROP);
        idleArt.setOutlineProvider(rounded(dp(10)));
        idleArt.setClipToOutline(true);
        LinearLayout.LayoutParams alp = new LinearLayout.LayoutParams(dp(60), dp(60));
        alp.rightMargin = dp(16);
        idleSong.addView(idleArt, alp);
        LinearLayout words = new LinearLayout(this);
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
        root.addView(idle, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        idleMinute = "";
        updateIdle();
        idle.animate().alpha(1f).setDuration(700).start();
        for (View v : homeParts()) v.animate().alpha(0f).setDuration(500).start();
    }

    private void stopIdle() {
        if (idle == null) return;
        final View old = idle;
        idle = null;
        old.animate().alpha(0f).setDuration(200).withEndAction(() -> root.removeView(old)).start();
        for (View v : homeParts()) v.animate().alpha(v == footer ? 0.7f : 1f).setDuration(200).start();
    }

    private View[] homeParts() {
        return new View[]{shelf, brand, headerPill, footer};
    }

    private void updateIdle() {
        if (idle == null) return;
        String minute = clockView.getText().toString();
        if (!minute.equals(idleMinute)) {
            idleMinute = minute;
            idleClock.setText(minute);
            idleDate.setText(dateView.getText());
            // Yazılar saatlerce aynı noktada durup ekranda iz bırakmasın
            View box = idle.getChildAt(0);
            box.setTranslationX((float) (Math.random() * dp(48)));
            box.setTranslationY((float) (Math.random() * dp(28)));
        }
        idleWeather.setText(weatherNow == null ? "" : "Akşehir " + weatherNow.derece + "°, " + weatherNow.durum.toLowerCase(TR));
        Calan.Parca p = mediaNow;
        boolean song = p != null && p.caliyor;
        idleSong.setVisibility(song ? View.VISIBLE : View.GONE);
        if (!song) return;
        setIfNew(idleTitle, mediaTitle.getText().toString());
        setIfNew(idleArtist, p.paket == null ? "" : mediaArtist.getText().toString());
        idleArt.setVisibility(p.kapak == null ? View.GONE : View.VISIBLE);
        if (p.kapak != null) idleArt.setImageBitmap(p.kapak);
    }

    /** Sağ üstteki ayar düğmesi: önce TV'nin ayarları, altında launcher'ınkiler */
    private void showSettings() {
        showSettings(0);
    }

    private void showSettings(int focus) {
        LinearLayout list = openPanel("Ayarlar", "K Launcher " + versionName());
        list.addView(panelRow(getDrawable(R.drawable.ios_ayar), true, "TV ayarları", () -> {
            closePanel();
            openSettings();
        }));
        list.addView(panelRow(getDrawable(R.drawable.ios_saat), true,
                "Boşta ekranı: " + minutes(prefs.getInt(KEY_IDLE_MIN, IDLE_DEFAULT)), this::showIdleSettings));
        list.addView(panelRow(getDrawable(R.drawable.ios_resim), true, "Arka plan", this::showWallpaperPicker));
        Radyolar.Istasyon radio = Radyolar.secili(prefs);
        list.addView(panelRow(getDrawable(R.drawable.ios_radyo), true,
                "Radyo: " + (radio == null ? "seçilmedi" : radio.ad), () -> showRadioPicker("")));
        final int size = prefs.getInt(KEY_TILE_SIZE, 0);
        list.addView(panelRow(getDrawable(R.drawable.ios_satir), true, "Kutucuk boyutu: " + TILE_SIZE[size],
                () -> nextTileLook(KEY_TILE_SIZE, size, 4)));
        final int clear = prefs.getInt(KEY_TILE_ALPHA, 1);
        list.addView(panelRow(getDrawable(R.drawable.ios_satir), true, "Kutucuk saydamlığı: " + TILE_CLEAR[clear],
                () -> nextTileLook(KEY_TILE_ALPHA, clear, 5)));
        list.getChildAt(focus).requestFocus();
    }

    private void nextTileLook(String key, int now, int focus) {
        prefs.edit().putInt(key, (now + 1) % 3).apply();
        refreshTiles();
        showSettings(focus);
    }

    private void showIdleSettings() {
        LinearLayout list = openPanel("Boşta ekranı", "Kumandaya dokunulmayınca yalnız saat, hava ve çalan şarkı kalır.");
        panelBack = this::showSettings;
        list.addView(panelRow(getDrawable(R.drawable.ios_cal), true, "Şimdi göster", () -> {
            closePanel();
            startIdle();
        }));
        int now = prefs.getInt(KEY_IDLE_MIN, IDLE_DEFAULT);
        final List<ImageView> marks = new ArrayList<>();
        for (final int m : IDLE_MIN) {
            final ImageView mark = mark(m == now);
            marks.add(mark);
            LinearLayout r = panelRow(getDrawable(R.drawable.ios_saat), true, minutes(m), () -> {
                prefs.edit().putInt(KEY_IDLE_MIN, m).apply();
                for (ImageView i : marks) i.setVisibility(i == mark ? View.VISIBLE : View.INVISIBLE);
                restartIdle();
            });
            r.addView(mark, new LinearLayout.LayoutParams(dp(18), dp(18)));
            list.addView(r);
        }
        list.getChildAt(0).requestFocus();
    }

    // ------------------------------------------------------------------ çalan müzik

    /** Saatin sağındaki kart: solda karta karışan kapak, sağda şarkı, ilerleme ve düğmeler. */
    private View mediaView() {
        mediaCard = new LinearLayout(this);
        mediaCard.setGravity(Gravity.CENTER_VERTICAL);
        mediaCard.setClipChildren(false);
        mediaCard.setVisibility(View.GONE);
        mediaCard.setOutlineProvider(rounded(dp(CARD_RADIUS)));
        mediaCard.setElevation(dp(10));

        // Kapak kartın zeminine çizilir; burası onun üstündeki seçilebilir alan
        mediaCover = new FrameLayout(this);
        mediaCover.setId(View.generateViewId());
        mediaCover.setFocusable(true);
        mediaCover.setClickable(true);
        mediaCover.setNextFocusLeftId(mediaCover.getId());
        mediaArt = new ImageView(this);
        mediaCover.addView(mediaArt, new FrameLayout.LayoutParams(dp(42), dp(42), Gravity.CENTER));
        mediaCoverName = panelText("", 10, true);
        mediaCoverName.setSingleLine(true);
        mediaCoverName.setEllipsize(TextUtils.TruncateAt.END);
        mediaCoverName.setPadding(dp(8), dp(3), dp(8), dp(3));
        mediaCoverName.setBackground(roundRect(Color.argb(190, 0, 0, 0), 0, dp(12)));
        mediaCoverName.setAlpha(0f);
        FrameLayout.LayoutParams nlp = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
        nlp.setMargins(dp(5), 0, dp(5), dp(7));
        mediaCover.addView(mediaCoverName, nlp);
        mediaCover.setOnClickListener(v -> openMedia());
        mediaCover.setOnFocusChangeListener((v, on) -> {
            mediaCover.setForeground(on ? focusRing(CARD_RADIUS) : null);
            mediaCoverName.animate().alpha(on ? 1f : 0f).setDuration(140).start();
        });
        mediaCard.addView(mediaCover, new LinearLayout.LayoutParams(dp(CARD_H), dp(CARD_H)));

        LinearLayout side = new LinearLayout(this);
        side.setOrientation(LinearLayout.VERTICAL);
        side.setClipChildren(false);
        side.setClipToPadding(false);
        side.setPadding(dp(8), dp(4), dp(14), 0);
        mediaTitle = panelText("", 14, true);
        mediaTitle.setSingleLine(true);
        // Uzun şarkı adı kayarak okunur
        mediaTitle.setEllipsize(TextUtils.TruncateAt.MARQUEE);
        mediaTitle.setMarqueeRepeatLimit(3);
        mediaTitle.setSelected(true);
        side.addView(mediaTitle);
        mediaArtist = panelText("", 11, false);
        mediaArtist.setSingleLine(true);
        mediaArtist.setEllipsize(TextUtils.TruncateAt.END);
        mediaArtist.setAlpha(0.8f);
        side.addView(mediaArtist);

        LinearLayout progress = new LinearLayout(this);
        progress.setGravity(Gravity.CENTER_VERTICAL);
        mediaAt = panelText("", 9, false);
        mediaLength = panelText("", 9, false);
        FrameLayout bar = new FrameLayout(this);
        bar.setBackground(roundRect(Color.argb(70, 255, 255, 255), 0, dp(2)));
        bar.setOutlineProvider(rounded(dp(2)));
        bar.setClipToOutline(true);
        mediaFill = new View(this);
        mediaFill.setBackgroundColor(Color.WHITE);
        mediaFill.setPivotX(0);
        mediaFill.setScaleX(0);
        bar.addView(mediaFill);
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(0, dp(3), 1f);
        blp.setMargins(dp(5), 0, dp(5), 0);
        mediaLength.setGravity(Gravity.END);
        progress.addView(mediaAt, new LinearLayout.LayoutParams(dp(25), ViewGroup.LayoutParams.WRAP_CONTENT));
        progress.addView(bar, blp);
        progress.addView(mediaLength, new LinearLayout.LayoutParams(dp(25), ViewGroup.LayoutParams.WRAP_CONTENT));
        mediaBar = progress;
        LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        plp.topMargin = dp(2);
        side.addView(progress, plp);

        LinearLayout keys = new LinearLayout(this);
        keys.setClipChildren(false);
        mediaPlayIcon = new ImageView(this);
        mediaPlayName = keyName("Duraklat");
        mediaPrevIcon = new ImageView(this);
        mediaPrevName = keyName("Önceki");
        mediaNextIcon = new ImageView(this);
        mediaNextName = keyName("Sonraki");
        addMediaKey(keys, mediaPrevIcon, R.drawable.ios_onceki, mediaPrevName, false, v -> {
            if (radioOnCard) stopRadio();
            else media.onceki();
        });
        mediaPlayKey = addMediaKey(keys, mediaPlayIcon, R.drawable.ios_duraklat, mediaPlayName, true, v -> media.calDuraklat());
        View next = addMediaKey(keys, mediaNextIcon, R.drawable.ios_sonraki, mediaNextName, false, v -> {
            if (radioOnCard) showRadioPicker("");
            else media.sonraki();
        });
        // Kartın ucunda sağ tuşu üst şeride atlamasın
        next.setId(View.generateViewId());
        next.setNextFocusRightId(next.getId());
        LinearLayout.LayoutParams klp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        klp.topMargin = dp(3);
        side.addView(keys, klp);
        mediaCard.addView(side, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(CARD_W), dp(CARD_H));
        lp.leftMargin = dp(20);
        // Üst şeritteki düğmenin adı araya sığsın
        lp.topMargin = dp(18);
        mediaCard.setLayoutParams(lp);
        return mediaCard;
    }

    private TextView keyName(String s) {
        TextView t = panelText(s, 9, true);
        t.setAlpha(0f);
        return t;
    }

    /** Oynatıcı düğmesi; adı seçilince hemen altında belirir. */
    private View addMediaKey(LinearLayout keys, final ImageView icon, int res, final TextView name,
                             final boolean main, View.OnClickListener click) {
        LinearLayout cell = new LinearLayout(this);
        cell.setOrientation(LinearLayout.VERTICAL);
        cell.setGravity(Gravity.CENTER_HORIZONTAL);
        cell.setClipChildren(false);
        final FrameLayout b = new FrameLayout(this);
        b.setContentDescription(name.getText());
        b.setFocusable(true);
        b.setClickable(true);
        b.setOnClickListener(click);
        icon.setImageResource(res);
        b.addView(icon, new FrameLayout.LayoutParams(dp(main ? 19 : 16), dp(main ? 19 : 16), Gravity.CENTER));
        View.OnFocusChangeListener f = (v, on) -> {
            b.setBackground(on || main ? roundRect(on ? Color.WHITE : Color.argb(50, 255, 255, 255), 0, dp(20)) : null);
            icon.setColorFilter(on ? INK : Color.WHITE, PorterDuff.Mode.SRC_IN);
            float scale = on ? 1.08f : 1f;
            b.animate().scaleX(scale).scaleY(scale).setDuration(120).start();
            name.animate().alpha(on ? 1f : 0f).setDuration(120).start();
        };
        b.setOnFocusChangeListener(f);
        f.onFocusChange(b, false);
        cell.addView(b, new LinearLayout.LayoutParams(dp(29), dp(29)));
        LinearLayout.LayoutParams nlp = wrap();
        nlp.topMargin = dp(1);
        cell.addView(name, nlp);
        keys.addView(cell, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        return b;
    }

    /**
     * Süre yazılarının genişliği sabittir: her saniye genişlik değişirse kart yeniden düzenlenir
     * ve kayan şarkı adı başa sarar.
     */
    private void timeWidth(int w) {
        if (mediaAt.getLayoutParams().width == w) return;
        mediaAt.getLayoutParams().width = w;
        mediaLength.getLayoutParams().width = w;
        mediaAt.requestLayout();
    }

    private static String time(long ms) {
        long sec = Math.max(0, ms / 1000);
        return sec >= 3600 ? String.format(TR, "%d:%02d:%02d", sec / 3600, sec / 60 % 60, sec % 60)
                : String.format(TR, "%d:%02d", sec / 60, sec % 60);
    }

    private void showMedia(Calan.Parca p) {
        mediaNow = p;
        if (p == null) {
            updateIdle();
            if (mediaCard.getVisibility() == View.GONE) {
                refreshRadioPill();
                return;
            }
            // Odak görünmez olacak düğmede kalmasın
            boolean focus = mediaCard.hasFocus();
            showRadioPill(true);
            if (focus) radioPill.requestFocus();
            mediaCard.setVisibility(View.GONE);
            mediaArtKey = null;
            return;
        }
        boolean known = p.paket != null;
        String app = known ? labelOf(p.paket) : "";
        setIfNew(mediaTitle, !known ? (p.caliyor ? "Müzik çalıyor" : "Müzik duraklatıldı") : p.ad != null ? p.ad : app);
        setIfNew(mediaArtist, !known ? (p.izinVar ? "Şarkı adı bildirilmedi" : "Şarkı adı için nota simgesinde OK'a bas") : p.sanatci != null ? p.sanatci : app);
        mediaCover.setContentDescription(getPackageName().equals(p.paket) ? "Radyoyu kapat" : known ? app + " uygulamasını aç" : p.izinVar ? "Çalan müzik" : "Şarkı adını ve kapağını göster");
        boolean radio = getPackageName().equals(p.paket);
        if (radio != radioOnCard) {
            radioOnCard = radio;
            mediaPrevIcon.setImageResource(radio ? R.drawable.ios_kapat : R.drawable.ios_onceki);
            mediaPrevName.setText(radio ? "Kapat" : "Önceki");
            mediaNextIcon.setImageResource(radio ? R.drawable.ios_radyo : R.drawable.ios_sonraki);
            mediaNextName.setText(radio ? "Değiştir" : "Sonraki");
        }
        setIfNew(mediaCoverName, radio ? "Radyoyu kapat" : known ? "Uygulamayı aç" : p.izinVar ? "Çalan müzik" : "Şarkı adını göster");
        setIfNew(mediaPlayName, p.caliyor ? "Duraklat" : "Oynat");
        mediaPlayIcon.setImageResource(p.caliyor ? R.drawable.ios_duraklat : R.drawable.ios_cal);
        mediaBar.setVisibility(p.sureMs > 0 ? View.VISIBLE : View.GONE);
        if (p.sureMs > 0) {
            long at = Math.max(0, Math.min(p.sureMs, p.konumMs));
            mediaFill.setScaleX(at / (float) p.sureMs);
            timeWidth(dp(p.sureMs >= 3600000 ? 38 : 25));
            setIfNew(mediaAt, time(at));
            setIfNew(mediaLength, time(p.sureMs));
        }

        // Kapak çoğu zaman şarkı adından biraz sonra gelir
        String key = p.paket + "|" + p.ad + "|" + p.sanatci + "|" + (p.kapak != null);
        if (!key.equals(mediaArtKey)) {
            mediaArtKey = key;
            showCover(p);
        }
        updateIdle();
        if (mediaCard.getVisibility() == View.VISIBLE) return;
        // Kart, küçük radyo düğmesinin yerinden büyüyerek açılır
        boolean focus = radioPill.hasFocus();
        mediaCard.setVisibility(View.VISIBLE);
        if (focus) mediaPlayKey.requestFocus();
        showRadioPill(false);
        mediaCard.setPivotX(dp(CARD_W));
        mediaCard.setPivotY(0);
        mediaCard.setAlpha(0f);
        mediaCard.setScaleX(0.55f);
        mediaCard.setScaleY(0.4f);
        mediaCard.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(260).start();
    }

    /** Kartın zemini kapağın bulanık hâlidir; kapak yoksa rengi arka plandan gelir. */
    private void showCover(Calan.Parca p) {
        Bitmap art = p.kapak;
        // Ekran kartı belleğindeki görselin pikselleri okunamaz, kopyası okunur
        if (art != null && Build.VERSION.SDK_INT >= 26 && art.getConfig() == Bitmap.Config.HARDWARE) {
            art = art.copy(Bitmap.Config.ARGB_8888, false);
        }
        mediaArt.setVisibility(art == null ? View.VISIBLE : View.GONE);
        if (art == null) {
            Drawable icon = null;
            try {
                if (p.paket != null && !p.paket.equals(getPackageName())) icon = pm.getApplicationIcon(p.paket);
            } catch (PackageManager.NameNotFoundException ignored) {
            }
            mediaArt.clearColorFilter();
            if (icon != null) {
                mediaArt.setImageDrawable(icon);
            } else {
                mediaArt.setImageResource(p.paket == null ? R.drawable.ios_nota : R.drawable.ios_radyo);
                mediaArt.setColorFilter(Color.WHITE, PorterDuff.Mode.SRC_IN);
            }
        }
        mediaCard.setBackground(new BitmapDrawable(getResources(), cardBack(art)));
    }

    private Bitmap cardBack(Bitmap art) {
        int w = dp(CARD_W), h = dp(CARD_H);
        Bitmap flat = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(flat);
        Paint soft = new Paint(Paint.FILTER_BITMAP_FLAG);
        Rect all = new Rect(0, 0, w, h);
        if (art == null) {
            c.drawColor((panelColor & 0xFFFFFF) | 0xE6000000);
        } else {
            // Küçültüp büyütmek bulanıklık verir, TV'yi yormaz
            Bitmap tiny = Bitmap.createScaledBitmap(art, 12, 12, true);
            Bitmap mid = Bitmap.createScaledBitmap(tiny, 96, 96, true);
            c.drawBitmap(mid, new Rect(0, 30, 96, 66), all, soft);
            c.drawColor((tone(art) & 0xFFFFFF) | 0xA6000000);
            // Kapak sağa doğru zemine karışır
            int side = Math.min(art.getWidth(), art.getHeight());
            int x = (art.getWidth() - side) / 2, y = (art.getHeight() - side) / 2;
            int layer = c.saveLayer(0, 0, h, h, null);
            c.drawBitmap(art, new Rect(x, y, x + side, y + side), new Rect(0, 0, h, h), soft);
            Paint fade = new Paint();
            fade.setShader(new LinearGradient(h * 0.6f, 0, h, 0, Color.BLACK, Color.TRANSPARENT, Shader.TileMode.CLAMP));
            fade.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.DST_IN));
            c.drawRect(0, 0, h, h, fade);
            c.restoreToCount(layer);
        }
        Bitmap out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas o = new Canvas(out);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setShader(new BitmapShader(flat, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP));
        o.drawRoundRect(0, 0, w, h, dp(CARD_RADIUS), dp(CARD_RADIUS), p);
        Paint edge = new Paint(Paint.ANTI_ALIAS_FLAG);
        edge.setStyle(Paint.Style.STROKE);
        edge.setStrokeWidth(dp(1));
        edge.setColor(Color.argb(46, 255, 255, 255));
        float half = dp(1) / 2f;
        o.drawRoundRect(half, half, w - half, h - half, dp(CARD_RADIUS), dp(CARD_RADIUS), edge);
        return out;
    }

    /** Aynı yazıyı yeniden koymak kayan yazıyı başa sarar. */
    private static void setIfNew(TextView t, String s) {
        if (!s.contentEquals(t.getText())) t.setText(s);
    }

    private void openMedia() {
        if (mediaNow == null) return;
        final String pkg = mediaNow.paket;
        if (pkg == null) {
            if (!mediaNow.izinVar) showMediaAccess();
        } else if (pkg.equals(getPackageName())) {
            stopRadio();
        }
        else if (locks.kilitli(pkg)) askPin(labelOf(pkg), () -> launch(pkg));
        else launch(pkg);
    }

    private void showMediaAccess() {
        LinearLayout list = openPanel("Şarkı adı ve kapak",
                "Android bunun için bildirim erişimi ister. Açılan listede K Launcher'ı aç. Bildirimlerin kullanılmaz.");
        list.addView(panelRow(getDrawable(R.drawable.ios_ayar), true, "İzin ekranını aç", () -> {
            try {
                startActivity(new Intent("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS")
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            } catch (ActivityNotFoundException | SecurityException e) {
                toast("Bu TV'de izin ekranı yok. Alttaki komutu kullan");
            }
        }));
        list.addView(panelRow(getDrawable(R.drawable.ios_solok), true, "Kapat", this::closePanel));
        TextView adb = panelText("Ekran açılmazsa ADB komutu:\ncmd notification allow_listener "
                + getPackageName() + "/.MedyaErisimi", 12, false);
        adb.setAlpha(0.75f);
        adb.setPadding(dp(12), dp(8), dp(12), dp(8));
        list.addView(adb);
        list.getChildAt(0).requestFocus();
    }

    /** TV'nin HDMI girişleri: ekranın ortasında yan yana kartlar. Kendini tanıtan cihaz kendi adıyla görünür. */
    private void showSources() {
        List<HdmiGirisleri.Giris> inputs = HdmiGirisleri.listele(this);
        if (inputs.isEmpty()) {
            LinearLayout list = openPanel("Kaynak",
                    "Bu TV HDMI girişlerini bildirmedi. Kumandadaki SOURCES tuşunu kullan.");
            list.addView(panelRow(getDrawable(R.drawable.ios_solok), true, "Kapat", this::closePanel));
            list.getChildAt(0).requestFocus();
            return;
        }
        if (panel != null) root.removeView(panel);
        else panelReturn = getCurrentFocus();
        leavePanel();
        shelf.setAlpha(0f);

        FrameLayout shade = new FrameLayout(this);
        shade.setBackgroundColor(Color.argb(120, 0, 0, 0));
        shade.setClickable(true);
        LinearLayout cards = new LinearLayout(this);
        cards.setGravity(Gravity.CENTER);
        cards.setClipChildren(false);
        cards.setClipToPadding(false);
        cards.setPadding(dp(24), dp(24), dp(24), dp(24));
        View first = null;
        for (final HdmiGirisleri.Giris g : inputs) {
            View card = sourceCard(g);
            cards.addView(card);
            // Bağlı bir cihaz varsa imleç onda başlasın
            if (first == null && g.bagli) first = card;
        }
        shade.addView(cards, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER));
        shade.setAlpha(0f);
        shade.animate().alpha(1f).setDuration(140).start();
        mount(shade);
        (first != null ? first : cards.getChildAt(0)).requestFocus();
    }

    private View sourceCard(final HdmiGirisleri.Giris g) {
        final LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setGravity(Gravity.CENTER);
        card.setPadding(dp(12), dp(12), dp(12), dp(12));
        card.setFocusable(true);
        card.setClickable(true);
        final ImageView icon = new ImageView(this);
        icon.setImageResource(R.drawable.ios_hdmi);
        card.addView(icon, new LinearLayout.LayoutParams(dp(44), dp(44)));
        final TextView name = panelText(g.ad, 16, true);
        name.setSingleLine(true);
        name.setEllipsize(TextUtils.TruncateAt.END);
        name.setPadding(0, dp(8), 0, 0);
        card.addView(name, wrap());
        String port = g.ad.equals(g.sira) ? "" : g.sira + ", ";
        final TextView state = panelText(port + (g.bagli ? "bağlı" : "bağlı değil"), 13, false);
        state.setAlpha(0.75f);
        card.addView(state, wrap());
        card.setOnClickListener(v -> {
            closePanel();
            openHdmi(g.id, g.ad);
        });
        View.OnFocusChangeListener f = (v, on) -> {
            GradientDrawable back = roundRect(on ? Color.WHITE : (panelColor & 0xFFFFFF) | 0xD9000000, 0, dp(18));
            if (!on) back.setStroke(1, Color.argb(50, 255, 255, 255));
            card.setBackground(back);
            int ink = on ? INK : g.bagli ? Color.WHITE : Color.argb(170, 255, 255, 255);
            icon.setColorFilter(ink, PorterDuff.Mode.SRC_IN);
            name.setTextColor(ink);
            state.setTextColor(ink);
            float scale = on ? 1.08f : 1f;
            card.animate().scaleX(scale).scaleY(scale).setDuration(140).start();
            card.setElevation(on ? dp(12) : 0);
        };
        card.setOnFocusChangeListener(f);
        f.onFocusChange(card, false);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(156), dp(136));
        lp.setMargins(dp(9), 0, dp(9), 0);
        card.setLayoutParams(lp);
        return card;
    }

    private void openHdmi(String id, String name) {
        try {
            startActivity(HdmiGirisleri.ac(id));
        } catch (ActivityNotFoundException | SecurityException e) {
            toast(name + " açılamadı");
        }
    }

    private View scrim(GradientDrawable.Orientation from, int alpha) {
        View v = new View(this);
        v.setBackground(new GradientDrawable(from,
                new int[]{Color.argb(alpha, 0, 0, 0), Color.argb(alpha / 2, 0, 0, 0), Color.TRANSPARENT}));
        return v;
    }

    private static LinearLayout.LayoutParams wrap() {
        return new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
    }

    private void showUpdate(Guncelleyici.Asama a, String text) {
        // "Güncel" yanıtı kısa bir ileti; ekranda düğme olarak kalmasın
        if (a == Guncelleyici.Asama.GUNCEL) toast(text);
        boolean show = a != Guncelleyici.Asama.YOK && a != Guncelleyici.Asama.GUNCEL;
        // Odak görünmez olacak düğmede kalmasın
        if (!show && updateChip.hasFocus()) focusFirstTile();
        updateChip.setVisibility(show ? View.VISIBLE : View.GONE);
        updateText.setText(text);
    }

    private FrameLayout roundButton(final ImageView icon, int iconRes, final String label, View.OnClickListener click) {
        final FrameLayout b = new FrameLayout(this);
        b.setContentDescription(label);
        icon.setImageResource(iconRes);
        icon.setColorFilter(Color.WHITE, PorterDuff.Mode.SRC_IN);
        FrameLayout.LayoutParams ilp = new FrameLayout.LayoutParams(dp(20), dp(20), Gravity.CENTER);
        b.addView(icon, ilp);
        b.setFocusable(true);
        b.setClickable(true);
        b.setOnClickListener(click);
        b.setBackground(null);
        b.setOnFocusChangeListener(new View.OnFocusChangeListener() {
            @Override
            public void onFocusChange(View v, boolean hasFocus) {
                b.setBackground(hasFocus ? roundRect(Color.WHITE, 0, dp(22)) : null);
                nameUnder(v, hasFocus ? label : null);
                icon.setColorFilter(hasFocus ? INK : Color.WHITE,
                        PorterDuff.Mode.SRC_IN);
                b.animate().scaleX(hasFocus ? 1.1f : 1f).scaleY(hasFocus ? 1.1f : 1f)
                        .setDuration(120).start();
            }
        });
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(40), dp(40));
        lp.rightMargin = dp(10);
        b.setLayoutParams(lp);
        return b;
    }

    /** Düğmenin adını hemen altında gösterir; ad null ise kaldırır. */
    private void nameUnder(View v, String name) {
        focusedName.animate().cancel();
        if (name == null || idle != null) {
            focusedName.setAlpha(0f);
            return;
        }
        focusedName.setText(name);
        focusedName.measure(View.MeasureSpec.UNSPECIFIED, View.MeasureSpec.UNSPECIFIED);
        int[] at = new int[2];
        int[] base = new int[2];
        v.getLocationInWindow(at);
        root.getLocationInWindow(base);
        int w = focusedName.getMeasuredWidth();
        int x = at[0] - base[0] + (v.getWidth() - w) / 2;
        focusedName.setX(Math.max(dp(48), Math.min(root.getWidth() - dp(48) - w, x)));
        focusedName.setY(at[1] - base[1] + v.getHeight() + dp(6));
        focusedName.animate().alpha(1f).setDuration(140).start();
    }

    private static final Map<String, Typeface> FONTS = new HashMap<>();

    /** Urbanist (SIL OFL): orta, kalin */
    private Typeface font(String weight) {
        Typeface t = FONTS.get(weight);
        if (t == null) {
            t = Typeface.createFromAsset(getAssets(), (weight.equals("saat") ? "nunito_rakam" : "urbanist_" + weight) + ".ttf");
            FONTS.put(weight, t);
        }
        return t;
    }

    /** Nunito (SIL OFL) rakamlar; buzlu cam gibi aşağı doğru saydamlaşır, arkadaki duvar kâğıdı görünür. */
    private TextView clock(int sizeSp) {
        final TextView t = shadowText("", sizeSp, false);
        t.setTypeface(font("saat"));
        t.setIncludeFontPadding(false);
        t.setLetterSpacing(-0.02f);
        t.setShadowLayer(dp(7), 0, dp(2), Color.argb(80, 0, 0, 0));
        // Yer baştan en geniş rakama göre ayrılır: "00:41"den "00:42"ye geçerken son rakam kesilmesin
        float widest = 0;
        for (char c = '0'; c <= '9'; c++) widest = Math.max(widest, t.getPaint().measureText(String.valueOf(c)));
        t.setMinWidth((int) Math.ceil(widest * 4 + t.getPaint().measureText(":")) + dp(20));
        t.setPadding(dp(10), 0, dp(10), 0);
        // Rakamın sol boşluğu kadar geri çek: saat, adın hizasında başlasın
        t.setTranslationX(-sizeSp * getResources().getDisplayMetrics().scaledDensity * 0.045f - dp(10));
        t.addOnLayoutChangeListener((v, l, top, right, b, ol, ot, or, ob) -> {
            if (b - top != ob - ot) paintClock(t);
        });
        return t;
    }

    private void paintClock(TextView t) {
        if (t == null || t.getHeight() == 0) return;
        float h = t.getHeight();
        t.getPaint().setShader(new LinearGradient(0, h * 0.1f, 0, h * 0.88f,
                Color.argb(247, 255, 255, 255), Color.argb(140, 255, 255, 255), Shader.TileMode.CLAMP));
        t.invalidate();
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
        int count = rowCount();
        for (int i = 0; i < row.length; i++) {
            row[i].removeAllViews();
            if (i >= count) continue;
            for (String pkg : cleanFavorites(i)) row[i].addView(appTile(pkg));
            row[i].addView(addTile(i));
        }
        showRow(Math.min(shownRow, count - 1), false);
    }

    private void buildRow(boolean requestFocus) {
        if (row[0] == null) return;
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
            View t = findTile(wantedTag);
            if (t == null && row[0].getChildCount() > 0) t = ((ViewGroup) row[0].getChildAt(0)).getChildAt(0);
            if (t != null && t.getWidth() == 0) {
                handler.postDelayed(this, 16);
                return;
            }
            wantedTag = null;
            if (t != null) focusTile(t);
        }
    };

    private void focusFirstTile() {
        if (row[0] == null || row[0].getChildCount() == 0) return;
        showRow(0, shownRow != 0);
        rowScroll[0].smoothScrollTo(0, 0);
        row[0].getChildAt(0).requestFocus();
    }

    private View findTile(Object tag) {
        for (LinearLayout l : row) {
            View v = l.findViewWithTag(tag);
            if (v != null) return v;
        }
        return null;
    }

    /** Kutucuğun satırını öne getirip odaklar. */
    private boolean focusTile(View tile) {
        for (int i = 0; i < row.length; i++) if (inside(tile, row[i])) showRow(i, false);
        return tile.requestFocus();
    }

    /** Satırı diğerlerinin yerine getirir. Gelen satır aşağıdan ya da yukarıdan kayar, giden silinir. */
    private void showRow(int to, boolean slide) {
        int from = shownRow;
        shownRow = to;
        int count = rowCount();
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
            View dot = new View(this);
            dot.setBackground(roundRect(i == to ? Color.WHITE : Color.argb(110, 255, 255, 255), 0, dp(3)));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(5), dp(i == to ? 16 : 5));
            lp.setMargins(0, dp(3), 0, dp(3));
            rowDots.addView(dot, lp);
        }
    }

    /** Kumandayla komşu satıra geçer; imleç ekranda en yakın kutucuğa gelir. */
    private void stepRow(int to) {
        View cur = getCurrentFocus();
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

    private int rowCount() {
        int n = prefs.getInt(KEY_ROWS, prefs.getBoolean(KEY_ROW2, false) ? 2 : 1);
        return Math.max(1, Math.min(MAX_ROWS, n));
    }

    /** Sona boş satır ekler. */
    private void addRow() {
        int n = rowCount();
        if (n >= MAX_ROWS) return;
        saveFavorites(n, new ArrayList<>());
        prefs.edit().putInt(KEY_ROWS, n + 1).apply();
        shownRow = n;
        refreshTiles();
    }

    /** Satırı kaldırır; uygulamaları bir üst satırın sonuna geçer. */
    private void removeRow(int which) {
        int n = rowCount();
        if (n < 2) return;
        int into = which == 0 ? 1 : which - 1;
        List<String> all = getFavorites(Math.min(which, into));
        for (String p : getFavorites(Math.max(which, into))) if (!all.contains(p)) all.add(p);
        saveFavorites(Math.min(which, into), all);
        for (int i = Math.max(which, into); i < n - 1; i++) saveFavorites(i, getFavorites(i + 1));
        saveFavorites(n - 1, new ArrayList<>());
        prefs.edit().putInt(KEY_ROWS, n - 1).apply();
        shownRow = Math.min(which, into);
        refreshTiles();
    }

    /** Uygulamanın bulunduğu satır; ana ekranda değilse -1 */
    private int rowOf(String pkg) {
        for (int i = 0; i < MAX_ROWS; i++) if (getFavorites(i).contains(pkg)) return i;
        return -1;
    }

    /** Uygulamayı satırın sonuna koyar; satır -1 ise ana ekrandan kaldırır. */
    private void putInRow(String pkg, int target) {
        for (int i = 0; i < MAX_ROWS; i++) {
            List<String> l = getFavorites(i);
            boolean changed = l.remove(pkg);
            if (i == target) changed = l.add(pkg);
            if (changed) saveFavorites(i, l);
        }
        if (target >= 0) shownRow = target;
        refreshTiles();
    }

    private View appTile(final String pkg) {
        final String label = labelOf(pkg);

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

        FrameLayout tile = baseTile(pkg, label, banner != null);
        if (banner != null) {
            // TV uygulaması: kendi banner görseli kutucuğu doldurur.
            ImageView img = new ImageView(this);
            img.setImageDrawable(banner);
            img.setScaleType(ImageView.ScaleType.CENTER_CROP);
            tile.addView(img, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        } else {
            // Telefon uygulaması: simgesinin renginde kutu, ortada simge ve ad.
            int c = iconColor(pkg, icon);
            tile.setBackground(new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{lighter(c), c}));
            LinearLayout box = new LinearLayout(this);
            box.setOrientation(LinearLayout.VERTICAL);
            box.setGravity(Gravity.CENTER);
            ImageView img = new ImageView(this);
            img.setImageDrawable(icon);
            box.addView(img, new LinearLayout.LayoutParams(tileHeight() * 44 / 100, tileHeight() * 44 / 100));
            TextView t = new TextView(this);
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

        if (locks.kilitli(pkg)) {
            ImageView lock = new ImageView(this);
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
                if (locks.kilitli(pkg)) askPin(label, () -> launch(pkg));
                else launch(pkg);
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

    // ------------------------------------------------------------------ radyo

    /** 3.9'da uygulamaların arasına eklenen radyolar satırlardan kalkar, ilki sabit radyo olur. */
    private void moveOldRadios() {
        String first = null;
        for (int i = 0; i < MAX_ROWS; i++) {
            List<String> keep = new ArrayList<>();
            List<String> all = getFavorites(i);
            for (String id : all) {
                if (!id.startsWith(Radyolar.EK)) keep.add(id);
                else if (first == null) first = id;
            }
            if (keep.size() != all.size()) saveFavorites(i, keep);
        }
        if (first != null) Radyolar.eskidenAl(this, prefs, first);
    }

    /** Saatin sağında duran küçük radyo. Çalmaya başlayınca yerini büyük karta bırakır. */
    private View radioPill() {
        radioPill = new LinearLayout(this);
        radioPill.setId(View.generateViewId());
        radioPill.setGravity(Gravity.CENTER_VERTICAL);
        radioPill.setPadding(dp(9), dp(9), dp(14), dp(9));
        radioPill.setFocusable(true);
        radioPill.setClickable(true);
        radioPill.setNextFocusRightId(radioPill.getId());
        radioPill.setNextFocusLeftId(radioPill.getId());
        radioLogo = new ImageView(this);
        radioLogo.setOutlineProvider(rounded(dp(9)));
        radioLogo.setClipToOutline(true);
        radioPill.addView(radioLogo, new LinearLayout.LayoutParams(dp(38), dp(38)));
        LinearLayout words = new LinearLayout(this);
        words.setOrientation(LinearLayout.VERTICAL);
        words.setPadding(dp(11), 0, dp(14), 0);
        radioName = panelText("", 15, true);
        radioName.setSingleLine(true);
        radioName.setEllipsize(TextUtils.TruncateAt.END);
        radioName.setMaxWidth(dp(150));
        radioState = panelText("", 12, false);
        radioState.setSingleLine(true);
        radioState.setAlpha(0.8f);
        words.addView(radioName, wrap());
        words.addView(radioState, wrap());
        radioPill.addView(words);
        radioPlay = new ImageView(this);
        radioPill.addView(radioPlay, new LinearLayout.LayoutParams(dp(20), dp(20)));
        radioPill.setOnClickListener(v -> playRadio());
        radioPill.setOnLongClickListener(v -> {
            showRadioPicker("");
            return true;
        });
        radioPill.setOnFocusChangeListener((v, on) -> paintRadioPill());
        LinearLayout.LayoutParams lp = wrap();
        lp.leftMargin = dp(20);
        lp.topMargin = dp(18);
        radioPill.setLayoutParams(lp);
        refreshRadioPill();
        return radioPill;
    }

    private void paintRadioPill() {
        boolean on = radioPill.hasFocus();
        int ink = on ? INK : Color.WHITE;
        GradientDrawable back = roundRect(on ? Color.WHITE : (panelColor & 0xFFFFFF) | 0xB3000000, 0, dp(18));
        if (!on) back.setStroke(dp(1), Color.argb(46, 255, 255, 255));
        radioPill.setBackground(back);
        radioName.setTextColor(ink);
        radioState.setTextColor(ink);
        radioPlay.setColorFilter(ink, PorterDuff.Mode.SRC_IN);
        // Logo yoksa simge yazının renginde olur
        if (radioLogo.getTag() != null) radioLogo.setColorFilter(ink, PorterDuff.Mode.SRC_IN);
        else radioLogo.clearColorFilter();
    }

    private void refreshRadioPill() {
        Radyolar.Istasyon r = Radyolar.secili(prefs);
        boolean waiting = RadyoCalar.durum == RadyoCalar.Durum.BAGLANIYOR;
        Bitmap logo = r == null ? null : Radyolar.logo(this, r.id);
        String key = (r == null ? "" : r.id) + waiting + (logo != null) + panelColor;
        if (key.equals(radioShown)) return;
        radioShown = key;
        radioName.setText(r == null ? "Radyo" : r.ad);
        radioState.setText(r == null ? "Seçmek için OK" : waiting ? "Bağlanıyor" : "Radyo");
        radioPlay.setImageResource(r == null ? R.drawable.ios_arti : R.drawable.ios_cal);
        int pad = logo == null ? dp(7) : 0;
        radioLogo.setPadding(pad, pad, pad, pad);
        radioLogo.setTag(logo == null ? "simge" : null);
        if (logo == null) radioLogo.setImageResource(R.drawable.ios_radyo);
        else radioLogo.setImageBitmap(logo);
        radioPill.setContentDescription(r == null ? "Radyo seç" : r.ad + " radyosunu çal");
        paintRadioPill();
    }

    private void showRadioPill(boolean show) {
        refreshRadioPill();
        radioPill.setVisibility(show ? View.VISIBLE : View.GONE);
    }

    private void playRadio() {
        Radyolar.Istasyon r = Radyolar.secili(prefs);
        if (r == null) {
            showRadioPicker("");
            return;
        }
        startRadio(r);
        refreshRadioPill();
    }

    private void startRadio(Radyolar.Istasyon r) {
        // Home'a basılınca önceki müzik uygulaması sürdürülmeye çalışılmasın
        lastLaunched = null;
        RadyoCalar.cal(this, r);
        media.yenile();
    }

    private void stopRadio() {
        RadyoCalar.kapat(this);
        media.yenile();
    }

    /** Radyo rehberi: en çok dinlenenler üstte. OK dinletir; çalan radyo ana ekrandaki radyo olur. */
    private void showRadioPicker(final String query) {
        final LinearLayout list = openPanel(query.isEmpty() ? "Radyo seç" : "Radyo: " + query,
                "OK ile dinle. Çalan radyo ana ekranda kalır, bitince Geri'ye bas.");
        final View mine = panel;
        if (!query.isEmpty()) panelBack = () -> showRadioPicker("");
        list.addView(panelRow(getDrawable(R.drawable.ios_ara), true, "Radyo ara", this::askRadioName));
        final TextView state = panelText("Liste alınıyor", 14, false);
        state.setPadding(dp(12), dp(8), dp(12), dp(8));
        list.addView(state);
        list.getChildAt(0).requestFocus();
        new Thread(() -> {
            List<Radyolar.Istasyon> found = null;
            try {
                found = Radyolar.getir(query);
            } catch (IOException ignored) {
            }
            final List<Radyolar.Istasyon> result = found;
            handler.post(() -> {
                if (panel != mine) return;
                if (result == null || result.isEmpty()) {
                    state.setText(result == null ? "Radyo listesi alınamadı. İnternet bağlantısını denetle, sonra yeniden aç."
                            : "Bu adla radyo bulunamadı.");
                    return;
                }
                list.removeView(state);
                Map<String, TextView> states = new HashMap<>();
                for (Radyolar.Istasyon r : result) list.addView(radioRow(r, states));
                if (list.getChildAt(0).hasFocus()) list.getChildAt(1).requestFocus();
                watchRadio(mine, states);
            });
        }, "radyo-listesi").start();
    }

    private View radioRow(final Radyolar.Istasyon r, Map<String, TextView> states) {
        LinearLayout v = panelRow(getDrawable(R.drawable.ios_radyo), true, r.ad, () -> startRadio(r));
        TextView state = panelText("", 12, true);
        state.setTag("where");
        v.addView(state);
        states.put(r.id, state);
        return v;
    }

    /** Liste açıkken denenen radyonun durumu satırında yazar; çalmayanlar işaretli kalır. */
    private void watchRadio(final View mine, final Map<String, TextView> states) {
        if (panel != mine) return;
        RadyoCalar.Durum now = RadyoCalar.durum;
        for (Map.Entry<String, TextView> e : states.entrySet()) {
            TextView t = e.getValue();
            if (!e.getKey().equals(RadyoCalar.sonId)) {
                if (!"Çalmıyor".contentEquals(t.getText())) setIfNew(t, "");
                continue;
            }
            setIfNew(t, now == RadyoCalar.Durum.BAGLANIYOR ? "Bağlanıyor" : now == RadyoCalar.Durum.CALIYOR ? "Çalıyor"
                    : now == RadyoCalar.Durum.CALMADI ? "Çalmıyor" : "");
        }
        handler.postDelayed(() -> watchRadio(mine, states), 400);
    }

    private void askRadioName() {
        LinearLayout list = openPanel("Radyo ara", "Adını yaz, klavyede Ara'ya bas.");
        panelBack = () -> showRadioPicker("");
        final EditText input = new EditText(this);
        input.setSingleLine(true);
        input.setTextSize(16);
        input.setTextColor(Color.WHITE);
        input.setHintTextColor(Color.argb(150, 255, 255, 255));
        input.setHint("Radyo adı");
        input.setImeOptions(EditorInfo.IME_ACTION_SEARCH | EditorInfo.IME_FLAG_NO_FULLSCREEN);
        input.setBackground(roundRect(Color.argb(45, 255, 255, 255), 0, dp(12)));
        input.setPadding(dp(14), dp(10), dp(14), dp(10));
        final Action search = () -> {
            String q = input.getText().toString().trim();
            ((InputMethodManager) getSystemService(INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(input.getWindowToken(), 0);
            if (!q.isEmpty()) showRadioPicker(q);
        };
        input.setOnEditorActionListener((v, id, e) -> {
            if (e != null && e.getAction() != KeyEvent.ACTION_DOWN) return true;
            search.run();
            return true;
        });
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMargins(dp(8), 0, dp(8), dp(8));
        list.addView(input, lp);
        list.addView(panelRow(getDrawable(R.drawable.ios_ara), true, "Ara", search));
        input.requestFocus();
        input.postDelayed(() -> ((InputMethodManager) getSystemService(INPUT_METHOD_SERVICE))
                .showSoftInput(input, InputMethodManager.SHOW_IMPLICIT), 200);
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
        LinearLayout cell = new LinearLayout(this);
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
        ImageView plus = new ImageView(this);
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
        return dp(TILE_H[prefs.getInt(KEY_TILE_SIZE, 0)]);
    }

    private FrameLayout baseTile(String tag, final String label, boolean nameBelow) {
        final FrameLayout tile = new FrameLayout(this);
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
        final float clear = TILE_ALPHA[prefs.getInt(KEY_TILE_ALPHA, 1)];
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
                revealWhole(v);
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
        leavePanel();
        shelf.setAlpha(1f);
        FrameLayout shade = new FrameLayout(this);
        shade.setBackgroundColor(Color.argb(70, 0, 0, 0));
        shade.setClickable(true);

        LinearLayout sheet = new LinearLayout(this);
        sheet.setOrientation(LinearLayout.VERTICAL);
        sheet.setPadding(dp(8), dp(14), dp(8), dp(8));
        GradientDrawable back = roundRect((panelColor & 0xFFFFFF) | 0xF2000000, 0, dp(18));
        back.setStroke(1, Color.argb(50, 255, 255, 255));
        sheet.setBackground(back);
        sheet.setElevation(dp(16));
        TextView t = panelText(title, 16, true);
        t.setPadding(dp(12), 0, dp(12), 0);
        sheet.addView(t);
        TextView h = panelText(hint, 13, false);
        h.setAlpha(0.75f);
        h.setPadding(dp(12), dp(2), dp(12), dp(10));
        sheet.addView(h);

        ScrollView scroll = new ScrollView(this);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.setFocusable(false);
        LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(list);
        sheet.addView(scroll);

        // Düğmelerin altında açılır, yalnızca içeriği kadar yer kaplar
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(dp(PANEL_W),
                ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.TOP | Gravity.END);
        lp.setMargins(0, dp(70), dp(48), dp(28));
        shade.addView(sheet, lp);
        sheet.setPivotX(dp(PANEL_W));
        sheet.setPivotY(0);
        sheet.setAlpha(0f);
        sheet.setScaleX(0.96f);
        sheet.setScaleY(0.96f);
        sheet.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(140).start();
        mount(shade);
        return list;
    }

    /** Paneli ekrana koyar; odak dışarı kaçmasın diye arkadaki düğmeleri kapatır. */
    private void mount(View v) {
        root.addView(v, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        headerPill.setDescendantFocusability(ViewGroup.FOCUS_BLOCK_DESCENDANTS);
        shelf.setDescendantFocusability(ViewGroup.FOCUS_BLOCK_DESCENDANTS);
        updateChip.setFocusable(false);
        versionButton.setFocusable(false);
        weatherBox.setFocusable(false);
        panel = v;
    }

    /** Panel kapanırken ya da yerine başkası açılırken geride açık iş bırakmaz. */
    private void leavePanel() {
        panelBack = null;
        pinInput = null;
        uploadsOpen = false;
        stopPhone();
    }

    private void closePanel() {
        leavePanel();
        // Önce odağı taşı, sonra paneli kaldır: yoksa sistem odağı rastgele bir yere verir
        shelf.setAlpha(1f);
        shelf.setDescendantFocusability(ViewGroup.FOCUS_AFTER_DESCENDANTS);
        headerPill.setDescendantFocusability(ViewGroup.FOCUS_AFTER_DESCENDANTS);
        weatherBox.setFocusable(true);
        View back = panelReturn == null ? null
                // Listeden satır eklenmiş ya da kaldırılmış olabilir: ekrandaki satırda kalınır
                : String.valueOf(panelReturn.getTag()).startsWith(TAG_ADD) ? findTile(TAG_ADD + shownRow)
                : panelReturn.getTag() != null ? findTile(panelReturn.getTag())
                : panelReturn == radioPill || inside(panelReturn, mediaCard)
                ? (mediaCard.getVisibility() != View.VISIBLE ? radioPill : inside(panelReturn, mediaCard) ? panelReturn : mediaPlayKey)
                : panelReturn == weatherBox && weatherNow != null ? panelReturn
                : panelReturn.getParent() == headerPill ? panelReturn : null;
        if (back == null || !focusTile(back)) focusFirstTile();
        root.removeView(panel);
        panel = null;
        panelReturn = null;
        versionButton.setFocusable(true);
        updateChip.setFocusable(true);
    }

    private static boolean inside(View v, View parent) {
        for (Object p = v; p instanceof View; p = ((View) p).getParent()) if (p == parent) return true;
        return false;
    }

    private TextView panelText(String s, int sp, boolean bold) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(sp);
        t.setTextColor(Color.WHITE);
        t.setTypeface(Typeface.create(bold ? "sans-serif-medium" : "sans-serif", Typeface.NORMAL));
        return t;
    }

    private LinearLayout panelRow(Drawable icon, boolean tint, String label, final Action action) {
        final LinearLayout r = new LinearLayout(this);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setMinimumHeight(dp(42));
        r.setPadding(dp(12), dp(4), dp(12), dp(4));
        r.setFocusable(true);
        r.setClickable(true);
        final ImageView i = new ImageView(this);
        i.setImageDrawable(icon);
        LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(dp(tint ? 20 : 26), dp(tint ? 20 : 26));
        ilp.rightMargin = dp(12);
        r.addView(i, ilp);
        final TextView t = panelText(label, 15, false);
        t.setSingleLine(true);
        t.setEllipsize(TextUtils.TruncateAt.END);
        r.addView(t, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        final boolean tinted = tint;
        View.OnFocusChangeListener f = new View.OnFocusChangeListener() {
            @Override
            public void onFocusChange(View v, boolean on) {
                int back = Color.WHITE;
                int text = on ? INK : Color.WHITE;
                r.setBackground(on ? roundRect(back, 0, dp(12)) : null);
                t.setTextColor(text);
                if (tinted) i.setColorFilter(text, PorterDuff.Mode.SRC_IN);
                View mark = r.findViewWithTag("mark");
                if (mark != null) ((ImageView) mark).setColorFilter(text, PorterDuff.Mode.SRC_IN);
                TextView where = r.findViewWithTag("where");
                if (where != null) where.setTextColor(text);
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
    private void showAppPicker(final int target) {
        showRow(target, false);
        final int count = rowCount();
        LinearLayout list = openPanel(count > 1 ? (target + 1) + ". satırın uygulamaları" : "Ana ekrandaki uygulamalar",
                "OK ile ekle veya çıkar. Bitince Geri'ye bas.");
        if (count < MAX_ROWS) {
            list.addView(panelRow(getDrawable(R.drawable.ios_arti), true, "Yeni satır ekle", () -> {
                addRow();
                showAppPicker(rowCount() - 1);
            }));
        }
        if (count > 1) {
            list.addView(panelRow(getDrawable(R.drawable.ios_cop), true, "Bu satırı kaldır", () -> {
                removeRow(target);
                showAppPicker(shownRow);
            }));
        }
        final int first = list.getChildCount();
        List<String> favs = getFavorites(target);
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
            final TextView where = panelText(rowOf(pkg) >= 0 && rowOf(pkg) != target ? (rowOf(pkg) + 1) + ". satırda" : "", 12, false);
            where.setAlpha(0.75f);
            LinearLayout r = panelRow(icon, false, e.getValue(), () -> {
                boolean add = rowOf(pkg) != target;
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

    /** Seçili arka planın bulunduğu listeyle açılır. */
    private void showWallpaperPicker() {
        showWallpapers(prefs.getString(KEY_WALL, "").startsWith(FILE_PREFIX), false);
    }

    private void showUploads() {
        showWallpapers(true, false);
    }

    /** Arka plan şeridi: ekranın altında durur, fotoğrafın kendisi görünür kalır. */
    private void showWallpapers(boolean uploads, boolean focusTab) {
        showWallpapers(uploads, focusTab, false, null);
    }

    /** picking açıkken OK, arka planı değiştirmez; görseli sıraya ekler ya da çıkarır. */
    private void showWallpapers(final boolean uploads, boolean focusTab, final boolean picking, String focusId) {
        if (panel != null) root.removeView(panel);
        else panelReturn = getCurrentFocus();
        leavePanel();
        uploadsOpen = uploads;
        if (picking) panelBack = this::finishPicking;
        shelf.setAlpha(0f);

        FrameLayout shade = new FrameLayout(this);
        shade.setClickable(true);
        LinearLayout strip = new LinearLayout(this);
        strip.setOrientation(LinearLayout.VERTICAL);
        strip.setClipChildren(false);

        final List<String> files = Fotograflar.listele(this);
        final TextView name = shadowText("", 15, true);
        LinearLayout tabs = new LinearLayout(this);
        tabs.setGravity(Gravity.CENTER_VERTICAL);
        tabs.setPadding(dp(48), 0, dp(48), 0);
        View presetTab = chip("Hazır olanlar", !uploads, () -> showWallpapers(false, true, picking, null));
        View uploadTab = chip("Yüklenenler (" + files.size() + ")", uploads, () -> showWallpapers(true, true, picking, null));
        tabs.addView(presetTab);
        tabs.addView(uploadTab);
        tabs.addView(new View(this), new LinearLayout.LayoutParams(0, 1, 1f));
        final TextView done = (TextView) chip("", true, this::finishPicking);
        View send = chip("Telefondan gönder", false, () -> showPhone(this::showUploads));
        if (picking) {
            done.setText("Bitti, " + picks().size() + " görsel seçili");
            tabs.addView(done);
        } else {
            if (uploads) tabs.addView(chip("Gelen dosyaları al: " + (inboxOn() ? "Açık" : "Kapalı"), false, this::toggleInbox));
            tabs.addView(send);
            tabs.addView(chip("Sırayla değiştir: " + minutes(prefs.getInt(KEY_SLIDE_MIN, 0)), false, this::showSlide));
        }
        strip.addView(tabs);

        name.setPadding(dp(48), dp(14), dp(48), 0);
        strip.addView(name);
        LinearLayout thumbs = new LinearLayout(this);
        thumbs.setClipChildren(false);
        thumbs.setClipToPadding(false);
        thumbs.setPadding(dp(48), dp(12), dp(36), dp(14));
        String chosen = prefs.getString(KEY_WALL, "");
        String start = focusId != null ? focusId : chosen;
        final TextView counter = picking ? done : null;
        String hint = picking ? "" : uploads ? ", seçenekler için OK'a uzun bas" : ", sıraya eklemek için OK'a uzun bas";
        List<ImageView> marks = new ArrayList<>();
        View first = null;
        if (uploads) {
            name.setText(files.isEmpty() ? "Henüz fotoğraf yok. Telefondan gönder ile ekleyebilirsin." : "");
            SimpleDateFormat day = new SimpleDateFormat("d MMMM HH:mm", TR);
            for (final String f : files) {
                final String label = day.format(new Date(Fotograflar.dosya(this, f).lastModified()));
                View v = thumb(marks, name, FILE_PREFIX + f, label + hint,
                        BitmapFactory.decodeFile(Fotograflar.kucuk(this, f).getPath()), chosen, counter);
                if (!picking) v.setOnLongClickListener(x -> {
                    showPhotoMenu(f, label);
                    return true;
                });
                thumbs.addView(v);
                if (start.equals(FILE_PREFIX + f)) first = v;
            }
        } else {
            thumbs.addView(pickable(picking, "", thumb(marks, name, "", "Gece dalgaları" + hint,
                    resThumb(R.drawable.wall_night, 4), chosen, counter)));
            for (Object[] w : WALLS) {
                View v = pickable(picking, (String) w[0], thumb(marks, name, (String) w[0], w[1] + hint,
                        resThumb((Integer) w[3], 1), chosen, counter));
                thumbs.addView(v);
                if (w[0].equals(start)) first = v;
            }
        }
        if (first == null) first = thumbs.getChildCount() > 0 ? thumbs.getChildAt(0) : picking ? done : send;
        HorizontalScrollView scroll = new HorizontalScrollView(this);
        scroll.setHorizontalScrollBarEnabled(false);
        scroll.setFocusable(false);
        scroll.addView(thumbs);
        strip.addView(scroll);

        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM);
        lp.bottomMargin = dp(30);
        shade.addView(strip, lp);
        mount(shade);
        (focusTab ? (uploads ? uploadTab : presetTab) : first).requestFocus();
    }

    /** Beyaz çerçeve, içinde ince koyu çizgi: beyaz görsellerde de seçili olan belli olur. */
    private Drawable focusRing(int radius) {
        GradientDrawable dark = roundRect(Color.TRANSPARENT, 0, dp(radius));
        dark.setStroke(dp(4), Color.argb(150, 15, 27, 46));
        return new LayerDrawable(new Drawable[]{dark, roundRect(Color.TRANSPARENT, Color.WHITE, dp(radius))});
    }

    /** Büyüyen seçili kutucuk ekran kenarında kesilmesin; komşusu da biraz görünsün. */
    private void revealWhole(final View v) {
        v.post(() -> {
            if (v.isAttachedToWindow() && v.hasFocus()) {
                v.requestRectangleOnScreen(new Rect(-dp(60), 0, v.getWidth() + dp(60), v.getHeight()));
            }
        });
    }

    private void toggleInbox() {
        if (inboxOn()) {
            prefs.edit().putBoolean(KEY_INBOX, false).apply();
        } else if (Fotograflar.izinVar(this)) {
            prefs.edit().putBoolean(KEY_INBOX, true).apply();
            checkInbox();
        } else {
            requestPermissions(new String[]{Fotograflar.izin()}, ASK_PHOTOS);
            return;
        }
        showUploads();
    }

    private View chip(String label, final boolean selected, final Action action) {
        final TextView t = panelText(label, 14, true);
        t.setPadding(dp(14), dp(7), dp(14), dp(7));
        t.setSingleLine(true);
        t.setFocusable(true);
        t.setClickable(true);
        t.setOnClickListener(v -> action.run());
        View.OnFocusChangeListener f = (v, on) -> {
            t.setBackground(roundRect(on ? Color.WHITE : Color.argb(selected ? 70 : 0, 255, 255, 255), 0, dp(16)));
            t.setTextColor(on ? INK : Color.WHITE);
        };
        t.setOnFocusChangeListener(f);
        f.onFocusChange(t, false);
        LinearLayout.LayoutParams lp = wrap();
        lp.rightMargin = dp(6);
        t.setLayoutParams(lp);
        return t;
    }

    /** Hazır görselde uzun basış, o görseli seçerek seçim kipini açar. */
    private View pickable(boolean picking, final String id, View v) {
        if (!picking) v.setOnLongClickListener(x -> {
            startPicking(false, id);
            return true;
        });
        return v;
    }

    private void startPicking(boolean uploads, String id) {
        if (id != null && !picks().contains(id)) togglePick(id);
        showWallpapers(uploads, false, true, id);
    }

    private void showPhotoMenu(String file, String label) {
        LinearLayout list = openPanel("Fotoğraf", label);
        panelBack = this::showUploads;
        list.addView(panelRow(getDrawable(R.drawable.ios_onay), true, "Sıra için seç",
                () -> startPicking(true, FILE_PREFIX + file)));
        list.addView(panelRow(getDrawable(R.drawable.ios_cop), true, "Sil", () -> confirmDelete(file, label)));
        list.getChildAt(0).requestFocus();
    }

    private View thumb(final List<ImageView> marks, final TextView name, final String id, final String label,
                       Bitmap image, String chosen, final TextView counter) {
        final FrameLayout v = new FrameLayout(this);
        v.setContentDescription(label);
        v.setFocusable(true);
        v.setClickable(true);
        v.setOutlineProvider(rounded(dp(10)));
        v.setClipToOutline(true);
        ImageView img = new ImageView(this);
        img.setImageBitmap(image);
        img.setScaleType(ImageView.ScaleType.CENTER_CROP);
        v.addView(img);
        final ImageView mark = mark(counter != null ? picks().contains(id) : id.equals(chosen));
        mark.setBackground(roundRect(Color.argb(190, 15, 27, 46), 0, dp(11)));
        mark.setPadding(dp(4), dp(4), dp(4), dp(4));
        FrameLayout.LayoutParams mlp = new FrameLayout.LayoutParams(dp(22), dp(22), Gravity.TOP | Gravity.END);
        mlp.setMargins(0, dp(6), dp(6), 0);
        v.addView(mark, mlp);
        marks.add(mark);
        v.setOnClickListener(x -> {
            if (counter != null) {
                mark.setVisibility(togglePick(id) ? View.VISIBLE : View.INVISIBLE);
                counter.setText("Bitti, " + picks().size() + " görsel seçili");
                return;
            }
            for (ImageView m : marks) m.setVisibility(m == mark ? View.VISIBLE : View.INVISIBLE);
            chooseWallpaper(id);
        });
        v.setOnFocusChangeListener((x, on) -> {
            float scale = on ? 1.1f : 1f;
            v.animate().scaleX(scale).scaleY(scale).setDuration(140).start();
            v.setElevation(on ? dp(10) : 0);
            v.setForeground(on ? focusRing(10) : null);
            if (!on) return;
            name.setText(label);
            revealWhole(v);
        });
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(128), dp(72));
        lp.rightMargin = dp(12);
        v.setLayoutParams(lp);
        return v;
    }

    private static ViewOutlineProvider rounded(final int radius) {
        return new ViewOutlineProvider() {
            @Override
            public void getOutline(View view, Outline outline) {
                outline.setRoundRect(0, 0, view.getWidth(), view.getHeight(), radius);
            }
        };
    }

    private Bitmap resThumb(int res, int sample) {
        BitmapFactory.Options o = new BitmapFactory.Options();
        o.inScaled = false;
        o.inSampleSize = sample;
        return BitmapFactory.decodeResource(getResources(), res, o);
    }

    private void confirmDelete(String file, String label) {
        LinearLayout list = openPanel("Fotoğraf silinsin mi?", label);
        panelBack = this::showUploads;
        list.addView(panelRow(getDrawable(R.drawable.ios_solok), true, "Vazgeç", this::showUploads));
        list.addView(panelRow(getDrawable(R.drawable.ios_cop), true, "Sil", () -> {
            Fotograflar.sil(this, file);
            if (picks().contains(FILE_PREFIX + file)) togglePick(FILE_PREFIX + file);
            if (prefs.getString(KEY_WALL, "").equals(FILE_PREFIX + file)) chooseWallpaper("");
            showUploads();
        }));
        list.getChildAt(0).requestFocus();
    }

    /** Telefonun okutacağı QR. Panel açık kaldıkça fotoğraf kabul eder. */
    private void showPhone(final Action back) {
        LinearLayout list = openPanel("Telefondan gönder", "Telefon ve TV aynı Wi-Fi ağında olsun. Kamerayla QR'ı okut, fotoğrafı seç.");
        panelBack = back;
        final int[] count = {0};
        final TextView status = panelText("Fotoğraf bekleniyor", 15, true);
        try {
            final boolean[] reached = {false};
            phone = new TelefondanAl(this, new TelefondanAl.Dinleyici() {
                @Override
                public void geldi() {
                    reached[0] = true;
                    count[0]++;
                    status.setText(count[0] + " fotoğraf geldi");
                }

                @Override
                public void baglandi() {
                    reached[0] = true;
                    if (count[0] == 0) status.setText("Telefon bağlandı, fotoğrafı seç");
                }
            });
            final TelefondanAl mine = phone;
            handler.postDelayed(() -> {
                if (phone != mine || reached[0]) return;
                status.setText("Telefonda açılmıyor mu? İkisi de aynı Wi-Fi'da olsun, misafir ağı olmasın. "
                        + "Telefonda VPN'i kapat, Chrome'a Yakındaki cihazlar iznini ver.");
            }, 20000);
            ImageView qr = new ImageView(this);
            qr.setImageBitmap(phone.qr(dp(180)));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(180), dp(180));
            lp.gravity = Gravity.CENTER_HORIZONTAL;
            list.addView(qr, lp);
            TextView url = panelText(phone.adres(), 12, false);
            url.setGravity(Gravity.CENTER);
            url.setPadding(0, dp(8), 0, 0);
            list.addView(url);
        } catch (Exception e) {
            stopPhone();
            status.setText("TV ağa bağlı değil. Wi-Fi bağlantısını denetle");
        }
        status.setGravity(Gravity.CENTER);
        status.setPadding(0, dp(8), 0, dp(6));
        list.addView(status);
        View done = panelRow(getDrawable(R.drawable.ios_onay), true, "Bitti", this::showUploads);
        list.addView(done);
        done.requestFocus();
    }

    private void stopPhone() {
        if (phone != null) phone.kapat();
        phone = null;
    }

    private void showSlide() {
        LinearLayout list = openPanel("Sırayla değiştir", "Ne kadar sürede bir değişsin?");
        panelBack = this::showWallpaperPicker;
        final int from = prefs.getInt(KEY_SLIDE_FROM, 0);
        list.addView(panelRow(getDrawable(R.drawable.ios_resim), true, "Kaynak: " + SLIDE_FROM[from], () -> {
            prefs.edit().putInt(KEY_SLIDE_FROM, (from + 1) % SLIDE_FROM.length).apply();
            showSlide();
        }));
        list.addView(panelRow(getDrawable(R.drawable.ios_onay), true, "Görselleri seç (" + picks().size() + ")",
                () -> startPicking(false, null)));
        int now = prefs.getInt(KEY_SLIDE_MIN, 0);
        final List<ImageView> marks = new ArrayList<>();
        for (final int m : SLIDE_MIN) {
            final ImageView mark = mark(m == now);
            marks.add(mark);
            LinearLayout r = panelRow(getDrawable(R.drawable.ios_saat), true, minutes(m), () -> {
                prefs.edit().putInt(KEY_SLIDE_MIN, m).putLong(KEY_SLIDE_AT, System.currentTimeMillis()).apply();
                for (ImageView i : marks) i.setVisibility(i == mark ? View.VISIBLE : View.INVISIBLE);
                if (m > 0 && slideList().isEmpty()) toast(prefs.getInt(KEY_SLIDE_FROM, 0) == FROM_PICKS
                        ? "Önce Görselleri seç'ten seçim yap" : "Yüklenen fotoğraf yok, önce telefondan gönder");
            });
            r.addView(mark, new LinearLayout.LayoutParams(dp(18), dp(18)));
            list.addView(r);
        }
        list.getChildAt(0).requestFocus();
    }

    private ImageView mark(boolean on) {
        ImageView m = new ImageView(this);
        m.setTag("mark");
        m.setImageResource(R.drawable.ios_onay);
        m.setVisibility(on ? View.VISIBLE : View.INVISIBLE);
        m.setColorFilter(Color.WHITE, PorterDuff.Mode.SRC_IN);
        return m;
    }

    // ------------------------------------------------------------------ TV'ye gelen fotoğraflar

    private boolean inboxOn() {
        return prefs.getBoolean(KEY_INBOX, false) && Fotograflar.izinVar(this);
    }

    /** Dosya gönderme uygulamalarının Download klasörüne bıraktığı fotoğrafları alır. */
    private void checkInbox() {
        if (!inboxOn()) return;
        worker.execute(() -> {
            final int n = Fotograflar.gelenleriAl(getApplicationContext(), prefs);
            if (n > 0) handler.post(() -> photosAdded(n));
        });
    }

    /** Başka uygulamadan "Paylaş" ile gelen fotoğraflar. */
    private void receivePhotos(Intent i) {
        if (i == null) return;
        final List<Uri> uris = new ArrayList<>();
        if (Intent.ACTION_SEND.equals(i.getAction())) {
            Uri u = i.getParcelableExtra(Intent.EXTRA_STREAM);
            if (u != null) uris.add(u);
        } else if (Intent.ACTION_SEND_MULTIPLE.equals(i.getAction())) {
            List<Uri> l = i.getParcelableArrayListExtra(Intent.EXTRA_STREAM);
            if (l != null) uris.addAll(l);
        }
        if (uris.isEmpty()) return;
        worker.execute(() -> {
            int n = 0;
            for (Uri u : uris) {
                // Yalnız başka uygulamanın sunduğu içerik; dosya yolu kabul edilmez
                if (u == null || !"content".equals(u.getScheme())) continue;
                try (InputStream g = getContentResolver().openInputStream(u)) {
                    if (g == null) continue;
                    Fotograflar.ekle(getApplicationContext(), g);
                    n++;
                } catch (IOException | RuntimeException ignored) {
                }
            }
            final int added = n;
            handler.post(() -> {
                if (added > 0) photosAdded(added);
                else toast("Fotoğraf alınamadı");
            });
        });
    }

    private void photosAdded(int n) {
        toast(n + " fotoğraf Yüklenenler'e eklendi");
        if (uploadsOpen) showUploads();
    }

    // ------------------------------------------------------------------ uygulama kilidi

    private void askPin(String title, final Action action) {
        final PinInput p = openPin(title, "PIN'i gir.");
        p.done = pin -> {
            if (locks.dogru(pin)) {
                closePanel();
                action.run();
            } else {
                int w = locks.beklemeSn();
                p.reset(w > 0 ? "Çok fazla yanlış deneme. " + w + " saniye bekle" : "PIN yanlış, yeniden dene");
            }
        };
    }

    private void newPin(final Action after) {
        final PinInput p = openPin("Yeni PIN", "Unutmayacağın 4 rakam gir.");
        p.done = first -> {
            final PinInput again = openPin("Yeni PIN", "Aynı PIN'i bir kez daha gir.");
            again.done = second -> {
                if (first.equals(second)) {
                    locks.pinKoy(first);
                    after.run();
                } else {
                    newPin(after);
                    pinInput.reset("İki PIN aynı değildi, baştan gir");
                }
            };
        };
    }

    /** Kilitli uygulamanın kilidini açmak ve PIN'i değiştirmek önce eski PIN'i ister. */
    private void addLockRows(LinearLayout list, final String pkg) {
        if (!locks.kilitli(pkg)) {
            list.addView(panelRow(getDrawable(R.drawable.ios_kilit), true, "PIN ile kilitle", () -> {
                Action lock = () -> setLock(pkg, true);
                if (locks.pinVar()) lock.run();
                else newPin(lock);
            }));
            return;
        }
        list.addView(panelRow(getDrawable(R.drawable.ios_kilit), true, "Kilidi kaldır",
                () -> askPin("Kilidi kaldır", () -> setLock(pkg, false))));
        list.addView(panelRow(getDrawable(R.drawable.ios_kilit), true, "PIN değiştir",
                () -> askPin("Eski PIN", () -> newPin(() -> {
                    closePanel();
                    toast("PIN değişti");
                }))));
    }

    private void setLock(String pkg, boolean lock) {
        locks.kilitle(pkg, lock);
        if (panel != null) closePanel();
        wantedTag = pkg;
        buildRow(false);
        toast(labelOf(pkg) + (lock ? " kilitlendi" : " artık PIN istemiyor"));
    }

    private interface PinDone {
        void run(String pin);
    }

    /** Dört noktalı PIN alanı ve kumandayla gezilen rakamlar. */
    private final class PinInput {
        private final StringBuilder typed = new StringBuilder();
        private TextView dots;
        private TextView message;
        PinDone done;

        void digit(int d) {
            if (typed.length() >= 4) return;
            typed.append(d);
            show();
            if (typed.length() == 4) {
                // Son nokta görünsün, sonra denetle
                handler.postDelayed(() -> {
                    if (pinInput == this && typed.length() == 4) done.run(typed.toString());
                }, 150);
            }
        }

        void erase() {
            if (typed.length() > 0) typed.setLength(typed.length() - 1);
            show();
        }

        void reset(String msg) {
            typed.setLength(0);
            message.setText(msg);
            show();
        }

        private void show() {
            StringBuilder s = new StringBuilder();
            for (int i = 0; i < 4; i++) s.append(i < typed.length() ? "●" : "○").append(i < 3 ? "  " : "");
            dots.setText(s);
        }
    }

    private PinInput openPin(String title, String hint) {
        LinearLayout list = openPanel(title, hint);
        final PinInput p = new PinInput();
        p.dots = panelText("", 22, true);
        p.dots.setGravity(Gravity.CENTER);
        list.addView(p.dots);
        p.message = panelText("", 13, false);
        p.message.setGravity(Gravity.CENTER);
        p.message.setPadding(0, dp(4), 0, dp(10));
        list.addView(p.message);
        View five = null;
        String[] keys = {"1", "2", "3", "4", "5", "6", "7", "8", "9", "Sil", "0"};
        LinearLayout line = null;
        for (int i = 0; i < keys.length; i++) {
            if (i % 3 == 0) {
                line = new LinearLayout(this);
                line.setGravity(Gravity.CENTER_HORIZONTAL);
                list.addView(line);
            }
            final String k = keys[i];
            final TextView b = panelText(k, k.length() > 1 ? 15 : 19, true);
            b.setGravity(Gravity.CENTER);
            b.setFocusable(true);
            b.setClickable(true);
            b.setOnClickListener(v -> {
                if (k.length() > 1) p.erase();
                else p.digit(k.charAt(0) - '0');
            });
            View.OnFocusChangeListener f = (v, on) -> {
                int base = Color.WHITE;
                b.setBackground(roundRect(on ? base : (base & 0xFFFFFF) | 0x1E000000, 0, dp(12)));
                b.setTextColor(on ? INK : base);
            };
            b.setOnFocusChangeListener(f);
            f.onFocusChange(b, false);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(82), dp(42));
            lp.setMargins(dp(4), dp(4), dp(4), dp(4));
            line.addView(b, lp);
            if (k.equals("5")) five = b;
        }
        // Son satır üç sütunluk kalsın, 0 tam 8'in altına gelsin
        View gap = new View(this);
        line.addView(gap, new LinearLayout.LayoutParams(dp(90), dp(42)));
        p.show();
        pinInput = p;
        five.requestFocus();
        return p;
    }

    private void showTileMenu(final String pkg) {
        LinearLayout list = openPanel(labelOf(pkg), "Kutucuğun yerini değiştir, kilitle veya kaldır.");
        list.addView(panelRow(getDrawable(R.drawable.ios_solok), true, "Sola taşı", new Action() {
            @Override
            public void run() { moveTile(pkg, -1); }
        }));
        list.addView(panelRow(getDrawable(R.drawable.ios_sag), true, "Sağa taşı", new Action() {
            @Override
            public void run() { moveTile(pkg, 1); }
        }));
        final int at = rowOf(pkg);
        if (at > 0) list.addView(panelRow(getDrawable(R.drawable.ios_satir), true, "Üst satıra taşı", () -> {
            putInRow(pkg, at - 1);
            closePanel();
        }));
        if (at < rowCount() - 1) list.addView(panelRow(getDrawable(R.drawable.ios_satir), true, "Alt satıra taşı", () -> {
            putInRow(pkg, at + 1);
            closePanel();
        }));
        addAppRows(list, pkg);
        list.addView(panelRow(getDrawable(R.drawable.ios_cop), true, "Ana ekrandan kaldır", new Action() {
            @Override
            public void run() {
                putInRow(pkg, -1);
                closePanel();
            }
        }));
        list.getChildAt(0).requestFocus();
    }

    private void addAppRows(LinearLayout list, final String pkg) {
        final boolean background = inBackground(this, pkg);
        list.addView(panelRow(getDrawable(R.drawable.ios_nota), true,
                "Home'da susarsa sürdür: " + (background ? "Açık" : "Kapalı"), () -> {
            prefs.edit().putBoolean(KEY_BACKGROUND + pkg, !background).apply();
            closePanel();
            toast(labelOf(pkg) + (background ? " kendi hâline bırakıldı" : " ana ekranda çalmaya devam edecek"));
        }));
        addLockRows(list, pkg);
        list.addView(panelRow(getDrawable(R.drawable.ios_bilgi), true, "Uygulama bilgisi", new Action() {
            @Override
            public void run() {
                closePanel();
                openAppInfo(pkg);
            }
        }));
    }

    /** Panel açık kalır: birkaç adım taşımak için menüyü yeniden açmak gerekmez. */
    private void moveTile(String pkg, int step) {
        final int r = Math.max(0, rowOf(pkg));
        List<String> favs = getFavorites(r);
        int i = favs.indexOf(pkg);
        int j = i + step;
        if (i < 0 || j < 0 || j >= favs.size()) return;
        Collections.swap(favs, i, j);
        saveFavorites(r, favs);
        refreshTiles();
        final View t = findTile(pkg);
        if (t != null) t.post(new Runnable() {
            @Override
            public void run() {
                rowScroll[r].smoothScrollTo(Math.max(0, ((View) t.getParent()).getLeft() - dp(120)), 0);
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
            lastLaunched = pkg;
        } catch (ActivityNotFoundException | SecurityException e) {
            toast("Uygulama açılamadı");
        }
    }

    /** Uygulama ana ekranda da çalsın mı? YouTube Music ve YMusic için baştan açıktır. */
    private static boolean inBackground(Context c, String pkg) {
        return pkg != null && c.getSharedPreferences(PREFS, MODE_PRIVATE).getBoolean(KEY_BACKGROUND + pkg,
                pkg.contains("ymusic") || pkg.contains("youtube.tvmusic") || pkg.contains("youtube.music"));
    }

    /** Öndeki uygulama, ana ekranda da çalması istenen bir müzik uygulaması mı? */
    static boolean muzikAcik(Context c) {
        for (String p : Calan.calanlar(c)) if (inBackground(c, p)) return true;
        return inBackground(c, lastLaunched);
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
        saveFavorites(0, seed);
        prefs.edit().putBoolean(KEY_INIT, true).apply();
    }

    private static String favsKey(int r) {
        return r == 0 ? KEY_FAVS : KEY_FAVS + (r + 1);
    }

    private List<String> getFavorites(int r) {
        List<String> out = new ArrayList<>();
        String raw = prefs.getString(favsKey(r), "");
        if (raw.isEmpty()) return out;
        for (String s : raw.split(",")) if (!s.isEmpty()) out.add(s);
        return out;
    }

    /** Kaldırılmış uygulamaları listeden düşürür. */
    private List<String> cleanFavorites(int r) {
        List<String> favs = getFavorites(r);
        List<String> ok = new ArrayList<>();
        for (String p : favs) {
            if (launchIntent(p) != null) ok.add(p);
        }
        if (ok.size() != favs.size()) saveFavorites(r, ok);
        return ok;
    }

    private void saveFavorites(int r, List<String> favs) {
        prefs.edit().putString(favsKey(r), TextUtils.join(",", favs)).apply();
    }

    // ------------------------------------------------------------------ yardımcılar

    private void updateClock() {
        if (clockView == null) return;
        String now = new SimpleDateFormat("HH:mm", TR).format(new Date());
        if (!now.contentEquals(clockView.getText())) clockView.setText(now);
        dateView.setText(new SimpleDateFormat("d MMMM EEEE", TR).format(new Date()));
        updateIdle();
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
        if (stroke != 0) g.setStroke(dp(2), stroke);
        return g;
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }

    private void toast(String msg) {
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
    }
}
