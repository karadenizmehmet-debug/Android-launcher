package com.karadeniz.sadeev;

import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.PorterDuff;
import android.graphics.Shader;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.text.SimpleDateFormat;
import java.util.Date;

/** Ana ekranın iskeleti: üst satır, saat, sağ üstteki düğmeler ve kutucukların yeri. */
final class AnaEkran extends Bolum {

    AnaEkran(MainActivity ev) {
        super(ev);
    }

    /** Üst şeritteki düğmenin altında beliren ad */
    private TextView focusedName;
    TextView clockView;
    TextView dateView;
    LinearLayout shelf;
    FrameLayout root;
    TextView versionButton;
    LinearLayout updateChip;
    private TextView updateText;
    LinearLayout headerPill;
    LinearLayout brand;
    View footer;

    void buildUi() {
        root = new FrameLayout(ev);
        root.setBackgroundColor(Color.BLACK);

        // Tam ekran duvar kâğıdı
        ev.duvarKagidi.wallpaper = new ImageView(ev);
        ev.duvarKagidi.wallpaper.setScaleType(ImageView.ScaleType.CENTER_CROP);
        root.addView(ev.duvarKagidi.wallpaper, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        // Yazıların altındaki yumuşak karartma: her fotoğrafta okunur kalsınlar
        root.addView(scrim(GradientDrawable.Orientation.TOP_BOTTOM, 150), new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(290), Gravity.TOP));
        root.addView(scrim(GradientDrawable.Orientation.BOTTOM_TOP, 170), new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(270), Gravity.BOTTOM));

        // Sol üst: ad + sürüm (sade, küçük)
        brand = new LinearLayout(ev);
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
                Guncelleyici.Asama a = ev.updater.asama();
                if (a == Guncelleyici.Asama.YOK || a == Guncelleyici.Asama.GUNCEL
                        || a == Guncelleyici.Asama.HATA) toast("Güncelleme denetleniyor");
                ev.updater.dokun();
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
        brand.addView(ev.havaPaneli.weatherView(), wlp);
        FrameLayout.LayoutParams blp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.TOP | Gravity.START);
        blp.setMargins(dp(48), dp(28), 0, 0);
        root.addView(brand, blp);

        // Sağ üst: kaynak, arka plan, ayarlar
        headerPill = new LinearLayout(ev);
        headerPill.setOrientation(LinearLayout.HORIZONTAL);
        headerPill.setGravity(Gravity.CENTER_VERTICAL);
        headerPill.setClipChildren(false);
        headerPill.setClipToPadding(false);
        // Büyüyen odak yuvarlağı kırpılmasın
        headerPill.setPadding(dp(4), dp(4), dp(4), dp(4));

        headerPill.addView(roundButton(new ImageView(ev), R.drawable.ios_kaynak, "Kaynak", v -> ev.kaynaklar.showSources()));
        headerPill.addView(roundButton(new ImageView(ev), R.drawable.ios_resim, "Arka plan",
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        ev.duvarSecici.showWallpaperPicker();
                    }
                }));
        headerPill.addView(roundButton(new ImageView(ev), R.drawable.ios_ayar, "Ayarlar",
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        ev.ayarlar.showSettings();
                    }
                }));

        FrameLayout.LayoutParams hlp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.TOP | Gravity.END);
        hlp.setMargins(0, dp(18), dp(34), 0);
        root.addView(headerPill, hlp);

        // Adın hemen altında büyük saat; sağda radyo ya da çalan müzik
        LinearLayout time = new LinearLayout(ev);
        time.setPadding(dp(48), dp(6), dp(48), 0);
        time.setClipToPadding(false);
        time.setClipChildren(false);
        clockView = clock(88);
        time.addView(clockView, wrap());
        // Kart ya da radyo sağ kenarda dursun
        time.addView(new View(ev), new LinearLayout.LayoutParams(0, 1, 1f));
        time.setClipChildren(false);
        time.setClipToPadding(false);
        time.addView(ev.oynatici.mediaView());
        time.addView(ev.radyoBolumu.radioPill());

        // Güncelleme hazır olunca sürüm yazısının yanında çıkan düğme
        updateChip = new LinearLayout(ev);
        updateChip.setGravity(Gravity.CENTER_VERTICAL);
        updateChip.setPadding(dp(12), dp(6), dp(14), dp(6));
        updateChip.setVisibility(View.GONE);
        final ImageView updateIcon = new ImageView(ev);
        updateIcon.setImageResource(R.drawable.ios_indir);
        updateChip.addView(updateIcon, new LinearLayout.LayoutParams(dp(16), dp(16)));
        updateText = new TextView(ev);
        updateText.setTextSize(13);
        updateText.setPadding(dp(8), 0, 0, 0);
        updateChip.addView(updateText);
        updateChip.setFocusable(true);
        updateChip.setClickable(true);
        updateChip.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                ev.updater.dokun();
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
        shelf = new LinearLayout(ev);
        shelf.setOrientation(LinearLayout.VERTICAL);
        shelf.setClipChildren(false);
        shelf.addView(time);
        shelf.addView(new View(ev), new LinearLayout.LayoutParams(1, 0, 1f));

        FrameLayout rows = new FrameLayout(ev);
        rows.setClipChildren(false);
        for (int i = 0; i < ev.kutucuklar.row.length; i++) {
            ev.kutucuklar.rowScroll[i] = new HorizontalScrollView(ev);
            ev.kutucuklar.rowScroll[i].setHorizontalScrollBarEnabled(false);
            ev.kutucuklar.rowScroll[i].setClipToPadding(false);
            ev.kutucuklar.row[i] = new LinearLayout(ev);
            ev.kutucuklar.row[i].setClipChildren(false);
            ev.kutucuklar.row[i].setClipToPadding(false);
            // Büyüyen odak kutucuğu kırpılmasın diye boşluk.
            ev.kutucuklar.row[i].setPadding(dp(48), dp(14), dp(34), dp(4));
            ev.kutucuklar.rowScroll[i].addView(ev.kutucuklar.row[i]);
            rows.addView(ev.kutucuklar.rowScroll[i]);
        }
        // Kaçıncı satırda olunduğu: sol kenarda küçük noktalar
        ev.kutucuklar.rowDots = new LinearLayout(ev);
        ev.kutucuklar.rowDots.setOrientation(LinearLayout.VERTICAL);
        FrameLayout.LayoutParams dlp = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.START | Gravity.CENTER_VERTICAL);
        dlp.setMargins(dp(20), 0, 0, dp(14));
        rows.addView(ev.kutucuklar.rowDots, dlp);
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

        ev.setContentView(root);
        ev.duvarKagidi.applyWallpaper();
        ev.kutucuklar.buildRow(true);
        updateClock();
    }

    private View scrim(GradientDrawable.Orientation from, int alpha) {
        View v = new View(ev);
        v.setBackground(new GradientDrawable(from,
                new int[]{Color.argb(alpha, 0, 0, 0), Color.argb(alpha / 2, 0, 0, 0), Color.TRANSPARENT}));
        return v;
    }

    void showUpdate(Guncelleyici.Asama a, String text) {
        // "Güncel" yanıtı kısa bir ileti; ekranda düğme olarak kalmasın
        if (a == Guncelleyici.Asama.GUNCEL) toast(text);
        boolean show = a != Guncelleyici.Asama.YOK && a != Guncelleyici.Asama.GUNCEL;
        // Odak görünmez olacak düğmede kalmasın
        if (!show && updateChip.hasFocus()) ev.kutucuklar.focusFirstTile();
        updateChip.setVisibility(show ? View.VISIBLE : View.GONE);
        updateText.setText(text);
    }

    private FrameLayout roundButton(final ImageView icon, int iconRes, final String label, View.OnClickListener click) {
        final FrameLayout b = new FrameLayout(ev);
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
    void nameUnder(View v, String name) {
        focusedName.animate().cancel();
        if (name == null || ev.bostaEkrani.idle != null) {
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

    /** Nunito (SIL OFL) rakamlar; buzlu cam gibi aşağı doğru saydamlaşır, arkadaki duvar kâğıdı görünür. */
    TextView clock(int sizeSp) {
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
        t.setTranslationX(-sizeSp * ev.getResources().getDisplayMetrics().scaledDensity * 0.045f - dp(10));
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

    void updateClock() {
        if (clockView == null) return;
        String now = new SimpleDateFormat("HH:mm", TR).format(new Date());
        if (!now.contentEquals(clockView.getText())) clockView.setText(now);
        dateView.setText(new SimpleDateFormat("d MMMM EEEE", TR).format(new Date()));
        ev.bostaEkrani.updateIdle();
    }

    String versionName() {
        try {
            return ev.pm.getPackageInfo(ev.getPackageName(), 0).versionName;
        } catch (PackageManager.NameNotFoundException e) {
            return "";
        }
    }
}
