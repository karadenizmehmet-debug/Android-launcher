package com.karadeniz.sadeev;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.Rect;
import android.graphics.Shader;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.os.Build;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Çalan müziğin kartı. */
final class Oynatici extends Bolum {

    Oynatici(MainActivity ev) {
        super(ev);
    }

    private static final int CARD_W = 300;
    private static final int CARD_H = 108;
    LinearLayout mediaCard;
    private FrameLayout mediaCover;
    private ImageView mediaArt;
    TextView mediaTitle;
    TextView mediaArtist;
    private ImageView mediaPlayIcon;
    private View mediaBar;
    private TextView mediaCoverName;
    private ImageView mediaPrevIcon;
    private ImageView mediaNextIcon;
    private TextView mediaPrevName;
    private TextView mediaNextName;
    View mediaPlayKey;
    /** Kartta radyo varken yan tuşlar Kapat ve Değiştir olur. */
    private boolean radioOnCard;
    private TextView mediaPlayName;
    private TextView mediaAt;
    private TextView mediaLength;
    private View mediaFill;
    Calan.Parca mediaNow;
    /** Karttaki kapağın ait olduğu şarkı: kapak her saniye yeniden çizilmesin. */
    private String mediaArtKey;

    /** Saatin sağındaki kart: solda karta karışan kapak, sağda şarkı, ilerleme ve düğmeler. */
    View mediaView() {
        mediaCard = new LinearLayout(ev);
        mediaCard.setGravity(Gravity.CENTER_VERTICAL);
        mediaCard.setClipChildren(false);
        mediaCard.setVisibility(View.GONE);
        mediaCard.setOutlineProvider(rounded(dp(CARD_RADIUS)));
        mediaCard.setElevation(dp(10));

        // Kapak kartın zeminine çizilir; burası onun üstündeki seçilebilir alan
        mediaCover = new FrameLayout(ev);
        mediaCover.setId(View.generateViewId());
        mediaCover.setFocusable(true);
        mediaCover.setClickable(true);
        mediaCover.setNextFocusLeftId(mediaCover.getId());
        mediaArt = new ImageView(ev);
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

        LinearLayout side = new LinearLayout(ev);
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

        LinearLayout progress = new LinearLayout(ev);
        progress.setGravity(Gravity.CENTER_VERTICAL);
        mediaAt = panelText("", 9, false);
        mediaLength = panelText("", 9, false);
        FrameLayout bar = new FrameLayout(ev);
        bar.setBackground(roundRect(Color.argb(70, 255, 255, 255), 0, dp(2)));
        bar.setOutlineProvider(rounded(dp(2)));
        bar.setClipToOutline(true);
        mediaFill = new View(ev);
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

        LinearLayout keys = new LinearLayout(ev);
        keys.setClipChildren(false);
        mediaPlayIcon = new ImageView(ev);
        mediaPlayName = keyName("Duraklat");
        mediaPrevIcon = new ImageView(ev);
        mediaPrevName = keyName("Önceki");
        mediaNextIcon = new ImageView(ev);
        mediaNextName = keyName("Sonraki");
        addMediaKey(keys, mediaPrevIcon, R.drawable.ios_onceki, mediaPrevName, false, v -> {
            if (radioOnCard) ev.radyoBolumu.stopRadio();
            else ev.media.onceki();
        });
        mediaPlayKey = addMediaKey(keys, mediaPlayIcon, R.drawable.ios_duraklat, mediaPlayName, true, v -> ev.media.calDuraklat());
        View next = addMediaKey(keys, mediaNextIcon, R.drawable.ios_sonraki, mediaNextName, false, v -> {
            if (radioOnCard) ev.radyoBolumu.showRadioPicker("");
            else ev.media.sonraki();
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
        LinearLayout cell = new LinearLayout(ev);
        cell.setOrientation(LinearLayout.VERTICAL);
        cell.setGravity(Gravity.CENTER_HORIZONTAL);
        cell.setClipChildren(false);
        final FrameLayout b = new FrameLayout(ev);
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

    void showMedia(Calan.Parca p) {
        mediaNow = p;
        if (p == null) {
            ev.bostaEkrani.updateIdle();
            if (mediaCard.getVisibility() == View.GONE) {
                ev.radyoBolumu.refreshRadioPill();
                return;
            }
            // Odak görünmez olacak düğmede kalmasın
            boolean focus = mediaCard.hasFocus();
            ev.radyoBolumu.showRadioPill(true);
            if (focus) ev.radyoBolumu.radioPill.requestFocus();
            mediaCard.setVisibility(View.GONE);
            mediaArtKey = null;
            return;
        }
        boolean known = p.paket != null;
        String app = known ? labelOf(p.paket) : "";
        setIfNew(mediaTitle, !known ? (p.caliyor ? "Müzik çalıyor" : "Müzik duraklatıldı") : p.ad != null ? p.ad : app);
        setIfNew(mediaArtist, !known ? (p.izinVar ? "Şarkı adı bildirilmedi" : "Şarkı adı için nota simgesinde OK'a bas") : p.sanatci != null ? p.sanatci : app);
        mediaCover.setContentDescription(ev.getPackageName().equals(p.paket) ? "Radyoyu kapat" : known ? app + " uygulamasını aç" : p.izinVar ? "Çalan müzik" : "Şarkı adını ve kapağını göster");
        boolean radio = ev.getPackageName().equals(p.paket);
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
        ev.bostaEkrani.updateIdle();
        if (mediaCard.getVisibility() == View.VISIBLE) return;
        // Kart, küçük radyo düğmesinin yerinden büyüyerek açılır
        boolean focus = ev.radyoBolumu.radioPill.hasFocus();
        mediaCard.setVisibility(View.VISIBLE);
        if (focus) mediaPlayKey.requestFocus();
        ev.radyoBolumu.showRadioPill(false);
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
                if (p.paket != null && !p.paket.equals(ev.getPackageName())) icon = ev.pm.getApplicationIcon(p.paket);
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
        mediaCard.setBackground(new BitmapDrawable(ev.getResources(), cardBack(art)));
    }

    private Bitmap cardBack(Bitmap art) {
        int w = dp(CARD_W), h = dp(CARD_H);
        Bitmap flat = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(flat);
        Paint soft = new Paint(Paint.FILTER_BITMAP_FLAG);
        Rect all = new Rect(0, 0, w, h);
        if (art == null) {
            c.drawColor((ev.duvarKagidi.panelColor & 0xFFFFFF) | 0xE6000000);
        } else {
            // Küçültüp büyütmek bulanıklık verir, TV'yi yormaz
            Bitmap tiny = Bitmap.createScaledBitmap(art, 12, 12, true);
            Bitmap mid = Bitmap.createScaledBitmap(tiny, 96, 96, true);
            c.drawBitmap(mid, new Rect(0, 30, 96, 66), all, soft);
            c.drawColor((DuvarKagidi.tone(art) & 0xFFFFFF) | 0xA6000000);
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

    private void openMedia() {
        if (mediaNow == null) return;
        final String pkg = mediaNow.paket;
        if (pkg == null) {
            if (!mediaNow.izinVar) showMediaAccess();
        } else if (pkg.equals(ev.getPackageName())) {
            ev.radyoBolumu.stopRadio();
        }
        else if (ev.locks.kilitli(pkg)) ev.pinEkrani.askPin(labelOf(pkg), () -> ev.uygulamalar.launch(pkg));
        else ev.uygulamalar.launch(pkg);
    }

    private void showMediaAccess() {
        LinearLayout list = ev.yanPanel.openPanel("Şarkı adı ve kapak",
                "Android bunun için bildirim erişimi ister. Açılan listede K Launcher'ı aç. Bildirimlerin kullanılmaz.");
        list.addView(panelRow(ev.getDrawable(R.drawable.ios_ayar), true, "İzin ekranını aç", () -> {
            try {
                ev.startActivity(new Intent("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS")
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            } catch (ActivityNotFoundException | SecurityException e) {
                toast("Bu TV'de izin ekranı yok. Alttaki komutu kullan");
            }
        }));
        list.addView(panelRow(ev.getDrawable(R.drawable.ios_solok), true, "Kapat", ev.yanPanel::closePanel));
        TextView adb = panelText("Ekran açılmazsa ADB komutu:\ncmd notification allow_listener "
                + ev.getPackageName() + "/.MedyaErisimi", 12, false);
        adb.setAlpha(0.75f);
        adb.setPadding(dp(12), dp(8), dp(12), dp(8));
        list.addView(adb);
        list.getChildAt(0).requestFocus();
    }
}
