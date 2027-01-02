package com.karadeniz.sadeev;

import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.Rect;
import android.net.Uri;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.io.IOException;
import java.io.InputStream;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/** Arka plan seçme ekranı, telefondan fotoğraf alma ve sıra ayarları. */
final class DuvarSecici extends Bolum {

    DuvarSecici(MainActivity ev) {
        super(ev);
    }

    static final String KEY_INBOX = "gelenleri_al";
    static final int ASK_PHOTOS = 7;
    private static final int[] SLIDE_MIN = {0, 1, 5, 10, 15, 30, 60, 120, 180, 360, 720, 1440};
    private static final String[] SLIDE_FROM = {"Hepsi", "Hazır olanlar", "Yüklenenler", "Seçtiklerim"};
    TelefondanAl phone;
    boolean uploadsOpen;
    /** Seçim kipinin doldurduğu liste: arka plan sırası ya da tablo */
    private String pickKey = DuvarKagidi.KEY_SLIDE_PICKS;
    /** Tablo için seçerken açık sekme "Ünlü tablolar" mı? */
    private boolean famous;

    /** Seçim bitince sıra yalnız seçilenlerle döner; süre seçilmemişse sorulur. */
    private void finishPicking() {
        if (pickKey.equals(TabloModu.KEY_PICKS)) {
            pickKey = DuvarKagidi.KEY_SLIDE_PICKS;
            ev.tabloModu.showSettings();
            return;
        }
        boolean uploads = uploadsOpen;
        if (ev.duvarKagidi.picks(pickKey).isEmpty()) {
            if (ev.prefs.getInt(DuvarKagidi.KEY_SLIDE_FROM, 0) == DuvarKagidi.FROM_PICKS) ev.prefs.edit().putInt(DuvarKagidi.KEY_SLIDE_FROM, 0).apply();
            showWallpapers(uploads, false);
            return;
        }
        ev.prefs.edit().putInt(DuvarKagidi.KEY_SLIDE_FROM, DuvarKagidi.FROM_PICKS).apply();
        int min = ev.prefs.getInt(DuvarKagidi.KEY_SLIDE_MIN, 0);
        if (min == 0) {
            showSlide();
            return;
        }
        List<String> l = ev.duvarKagidi.slideList();
        if (!l.isEmpty() && !l.contains(ev.prefs.getString(DuvarKagidi.KEY_WALL, ""))) ev.duvarKagidi.chooseWallpaper(l.get(0));
        toast(l.size() + " görsel sırayla değişecek: " + minutes(min));
        showWallpapers(uploads, false);
    }

    /** Seçili arka planın bulunduğu listeyle açılır. */
    void showWallpaperPicker() {
        showWallpapers(ev.prefs.getString(DuvarKagidi.KEY_WALL, "").startsWith(DuvarKagidi.FILE_PREFIX), false);
    }

    void showUploads() {
        showWallpapers(true, false);
    }

    /** Arka plan şeridi: ekranın altında durur, fotoğrafın kendisi görünür kalır. */
    private void showWallpapers(boolean uploads, boolean focusTab) {
        showWallpapers(uploads, focusTab, false, null);
    }

    /** picking açıkken OK, arka planı değiştirmez; görseli sıraya ekler ya da çıkarır. */
    private void showWallpapers(final boolean uploads, boolean focusTab, final boolean picking, String focusId) {
        if (ev.yanPanel.panel != null) ev.anaEkran.root.removeView(ev.yanPanel.panel);
        else ev.yanPanel.panelReturn = ev.getCurrentFocus();
        ev.yanPanel.leavePanel();
        uploadsOpen = uploads;
        if (picking) ev.yanPanel.panelBack = this::finishPicking;
        ev.anaEkran.shelf.setAlpha(0f);

        FrameLayout shade = new FrameLayout(ev);
        shade.setClickable(true);
        LinearLayout strip = new LinearLayout(ev);
        strip.setOrientation(LinearLayout.VERTICAL);
        strip.setClipChildren(false);

        final List<String> files = Fotograflar.listele(ev);
        final boolean art = picking && !uploads && famous && pickKey.equals(TabloModu.KEY_PICKS);
        final TextView name = shadowText("", 15, true);
        LinearLayout tabs = new LinearLayout(ev);
        tabs.setGravity(Gravity.CENTER_VERTICAL);
        tabs.setPadding(dp(48), 0, dp(48), 0);
        View presetTab = chip("Hazır olanlar", !uploads && !art, () -> {
            famous = false;
            showWallpapers(false, true, picking, null);
        });
        View artTab = chip("Ünlü tablolar", art, () -> {
            famous = true;
            showWallpapers(false, true, picking, null);
        });
        if (picking && pickKey.equals(TabloModu.KEY_PICKS)) tabs.addView(artTab);
        View uploadTab = chip("Yüklenenler (" + files.size() + ")", uploads, () -> showWallpapers(true, true, picking, null));
        tabs.addView(presetTab);
        tabs.addView(uploadTab);
        tabs.addView(new View(ev), new LinearLayout.LayoutParams(0, 1, 1f));
        final TextView done = (TextView) chip("", true, this::finishPicking);
        View send = chip("Telefondan gönder", false, () -> showPhone(this::showUploads));
        if (picking) {
            done.setText("Bitti, " + ev.duvarKagidi.picks(pickKey).size() + " görsel seçili");
            if (pickKey.equals(TabloModu.KEY_PICKS)) {
                tabs.addView(chip("Telefondan gönder", false, () -> showPhone(() -> showWallpapers(true, false, true, null))));
            }
            tabs.addView(done);
        } else {
            if (uploads) tabs.addView(chip("Gelen dosyaları al: " + (inboxOn() ? "Açık" : "Kapalı"), false, this::toggleInbox));
            tabs.addView(send);
            tabs.addView(chip("Sırayla değiştir: " + minutes(ev.prefs.getInt(DuvarKagidi.KEY_SLIDE_MIN, 0)), false, this::showSlide));
        }
        strip.addView(tabs);

        name.setPadding(dp(48), dp(14), dp(48), 0);
        strip.addView(name);
        LinearLayout thumbs = new LinearLayout(ev);
        thumbs.setClipChildren(false);
        thumbs.setClipToPadding(false);
        thumbs.setPadding(dp(48), dp(12), dp(36), dp(14));
        String chosen = ev.prefs.getString(DuvarKagidi.KEY_WALL, "");
        String start = focusId != null ? focusId : chosen;
        final TextView counter = picking ? done : null;
        String hint = picking ? "" : uploads ? ", seçenekler için OK'a uzun bas" : ", sıraya eklemek için OK'a uzun bas";
        List<ImageView> marks = new ArrayList<>();
        View first = null;
        if (uploads) {
            name.setText(files.isEmpty() ? "Henüz fotoğraf yok. Telefondan gönder ile ekleyebilirsin." : "");
            SimpleDateFormat day = new SimpleDateFormat("d MMMM HH:mm", TR);
            for (final String f : files) {
                final String label = day.format(new Date(Fotograflar.dosya(ev, f).lastModified()));
                View v = thumb(marks, name, DuvarKagidi.FILE_PREFIX + f, label + hint,
                        BitmapFactory.decodeFile(Fotograflar.kucuk(ev, f).getPath()), chosen, counter);
                if (!picking) v.setOnLongClickListener(x -> {
                    showPhotoMenu(f, label);
                    return true;
                });
                thumbs.addView(v);
                if (start.equals(DuvarKagidi.FILE_PREFIX + f)) first = v;
            }
        } else if (art) {
            for (Object[] w : DuvarKagidi.TABLOLAR) {
                thumbs.addView(thumb(marks, name, (String) w[0], (String) w[1], resThumb((Integer) w[3], 1), chosen, counter));
            }
        } else {
            thumbs.addView(pickable(picking, "", thumb(marks, name, "", "Gece dalgaları" + hint,
                    resThumb(R.drawable.wall_night, 4), chosen, counter)));
            for (Object[] w : DuvarKagidi.WALLS) {
                View v = pickable(picking, (String) w[0], thumb(marks, name, (String) w[0], w[1] + hint,
                        resThumb((Integer) w[3], 1), chosen, counter));
                thumbs.addView(v);
                if (w[0].equals(start)) first = v;
            }
        }
        if (first == null) first = thumbs.getChildCount() > 0 ? thumbs.getChildAt(0) : picking ? done : send;
        HorizontalScrollView scroll = new HorizontalScrollView(ev);
        scroll.setHorizontalScrollBarEnabled(false);
        scroll.setFocusable(false);
        scroll.addView(thumbs);
        strip.addView(scroll);

        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM);
        lp.bottomMargin = dp(30);
        shade.addView(strip, lp);
        ev.yanPanel.mount(shade);
        (focusTab ? (uploads ? uploadTab : art ? artTab : presetTab) : first).requestFocus();
    }

    /** Büyüyen seçili kutucuk ekran kenarında kesilmesin; komşusu da biraz görünsün. */
    void revealWhole(final View v) {
        v.post(() -> {
            if (v.isAttachedToWindow() && v.hasFocus()) {
                v.requestRectangleOnScreen(new Rect(-dp(60), 0, v.getWidth() + dp(60), v.getHeight()));
            }
        });
    }

    private void toggleInbox() {
        if (inboxOn()) {
            ev.prefs.edit().putBoolean(KEY_INBOX, false).apply();
        } else if (Fotograflar.izinVar(ev)) {
            ev.prefs.edit().putBoolean(KEY_INBOX, true).apply();
            checkInbox();
        } else {
            ev.requestPermissions(new String[]{Fotograflar.izin()}, ASK_PHOTOS);
            return;
        }
        showUploads();
    }

    /** Hazır görselde uzun basış, o görseli seçerek seçim kipini açar. */
    private View pickable(boolean picking, final String id, View v) {
        if (!picking) v.setOnLongClickListener(x -> {
            startPicking(false, id);
            return true;
        });
        return v;
    }

    /** Çerçevede duracak görseller arka plandan ayrı seçilir. */
    void pickForTablo() {
        pickKey = TabloModu.KEY_PICKS;
        famous = true;
        showWallpapers(false, false, true, null);
    }

    private void startPicking(boolean uploads, String id) {
        pickKey = DuvarKagidi.KEY_SLIDE_PICKS;
        if (id != null && !ev.duvarKagidi.picks(pickKey).contains(id)) ev.duvarKagidi.togglePick(pickKey, id);
        showWallpapers(uploads, false, true, id);
    }

    private void showPhotoMenu(String file, String label) {
        LinearLayout list = ev.yanPanel.openPanel("Fotoğraf", label);
        ev.yanPanel.panelBack = this::showUploads;
        list.addView(panelRow(ev.getDrawable(R.drawable.ios_onay), true, "Sıra için seç",
                () -> startPicking(true, DuvarKagidi.FILE_PREFIX + file)));
        list.addView(panelRow(ev.getDrawable(R.drawable.ios_cop), true, "Sil", () -> confirmDelete(file, label)));
        list.getChildAt(0).requestFocus();
    }

    private View thumb(final List<ImageView> marks, final TextView name, final String id, final String label,
                       Bitmap image, String chosen, final TextView counter) {
        final FrameLayout v = new FrameLayout(ev);
        v.setContentDescription(label);
        v.setFocusable(true);
        v.setClickable(true);
        v.setOutlineProvider(rounded(dp(10)));
        v.setClipToOutline(true);
        ImageView img = new ImageView(ev);
        img.setImageBitmap(image);
        img.setScaleType(ImageView.ScaleType.CENTER_CROP);
        v.addView(img);
        final ImageView mark = mark(counter != null ? ev.duvarKagidi.picks(pickKey).contains(id) : id.equals(chosen));
        mark.setBackground(roundRect(Color.argb(190, 15, 27, 46), 0, dp(11)));
        mark.setPadding(dp(4), dp(4), dp(4), dp(4));
        FrameLayout.LayoutParams mlp = new FrameLayout.LayoutParams(dp(22), dp(22), Gravity.TOP | Gravity.END);
        mlp.setMargins(0, dp(6), dp(6), 0);
        v.addView(mark, mlp);
        marks.add(mark);
        v.setOnClickListener(x -> {
            if (counter != null) {
                mark.setVisibility(ev.duvarKagidi.togglePick(pickKey, id) ? View.VISIBLE : View.INVISIBLE);
                counter.setText("Bitti, " + ev.duvarKagidi.picks(pickKey).size() + " görsel seçili");
                return;
            }
            for (ImageView m : marks) m.setVisibility(m == mark ? View.VISIBLE : View.INVISIBLE);
            ev.duvarKagidi.chooseWallpaper(id);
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

    private Bitmap resThumb(int res, int sample) {
        BitmapFactory.Options o = new BitmapFactory.Options();
        o.inScaled = false;
        o.inSampleSize = sample;
        return BitmapFactory.decodeResource(ev.getResources(), res, o);
    }

    private void confirmDelete(String file, String label) {
        LinearLayout list = ev.yanPanel.openPanel("Fotoğraf silinsin mi?", label);
        ev.yanPanel.panelBack = this::showUploads;
        list.addView(panelRow(ev.getDrawable(R.drawable.ios_solok), true, "Vazgeç", this::showUploads));
        list.addView(panelRow(ev.getDrawable(R.drawable.ios_cop), true, "Sil", () -> {
            Fotograflar.sil(ev, file);
            for (String k : new String[]{DuvarKagidi.KEY_SLIDE_PICKS, TabloModu.KEY_PICKS}) {
                if (ev.duvarKagidi.picks(k).contains(DuvarKagidi.FILE_PREFIX + file)) ev.duvarKagidi.togglePick(k, DuvarKagidi.FILE_PREFIX + file);
            }
            if (ev.prefs.getString(DuvarKagidi.KEY_WALL, "").equals(DuvarKagidi.FILE_PREFIX + file)) ev.duvarKagidi.chooseWallpaper("");
            showUploads();
        }));
        list.getChildAt(0).requestFocus();
    }

    /** Telefonun okutacağı QR. Panel açık kaldıkça fotoğraf kabul eder. */
    private void showPhone(final Action back) {
        LinearLayout list = ev.yanPanel.openPanel("Telefondan gönder", "Telefon ve TV aynı Wi-Fi ağında olsun. Kamerayla QR'ı okut, fotoğrafı seç.");
        ev.yanPanel.panelBack = back;
        final int[] count = {0};
        final TextView status = panelText("Fotoğraf bekleniyor", 15, true);
        try {
            final boolean[] reached = {false};
            phone = new TelefondanAl(ev, new TelefondanAl.Dinleyici() {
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
            ev.handler.postDelayed(() -> {
                if (phone != mine || reached[0]) return;
                status.setText("Telefonda açılmıyor mu? İkisi de aynı Wi-Fi'da olsun, misafir ağı olmasın. "
                        + "Telefonda VPN'i kapat, Chrome'a Yakındaki cihazlar iznini ver.");
            }, 20000);
            ImageView qr = new ImageView(ev);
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
        View done = panelRow(ev.getDrawable(R.drawable.ios_onay), true, "Bitti", this::showUploads);
        list.addView(done);
        done.requestFocus();
    }

    void stopPhone() {
        if (phone != null) phone.kapat();
        phone = null;
    }

    private void showSlide() {
        LinearLayout list = ev.yanPanel.openPanel("Sırayla değiştir", "Ne kadar sürede bir değişsin?");
        ev.yanPanel.panelBack = this::showWallpaperPicker;
        final int from = ev.prefs.getInt(DuvarKagidi.KEY_SLIDE_FROM, 0);
        list.addView(panelRow(ev.getDrawable(R.drawable.ios_resim), true, "Kaynak: " + SLIDE_FROM[from], () -> {
            ev.prefs.edit().putInt(DuvarKagidi.KEY_SLIDE_FROM, (from + 1) % SLIDE_FROM.length).apply();
            showSlide();
        }));
        list.addView(panelRow(ev.getDrawable(R.drawable.ios_onay), true, "Görselleri seç (" + ev.duvarKagidi.picks(DuvarKagidi.KEY_SLIDE_PICKS).size() + ")",
                () -> startPicking(false, null)));
        int now = ev.prefs.getInt(DuvarKagidi.KEY_SLIDE_MIN, 0);
        final List<ImageView> marks = new ArrayList<>();
        for (final int m : SLIDE_MIN) {
            final ImageView mark = mark(m == now);
            marks.add(mark);
            LinearLayout r = panelRow(ev.getDrawable(R.drawable.ios_saat), true, minutes(m), () -> {
                ev.prefs.edit().putInt(DuvarKagidi.KEY_SLIDE_MIN, m).putLong(DuvarKagidi.KEY_SLIDE_AT, System.currentTimeMillis()).apply();
                for (ImageView i : marks) i.setVisibility(i == mark ? View.VISIBLE : View.INVISIBLE);
                if (m > 0 && ev.duvarKagidi.slideList().isEmpty()) toast(ev.prefs.getInt(DuvarKagidi.KEY_SLIDE_FROM, 0) == DuvarKagidi.FROM_PICKS
                        ? "Önce Görselleri seç'ten seçim yap" : "Yüklenen fotoğraf yok, önce telefondan gönder");
            });
            r.addView(mark, new LinearLayout.LayoutParams(dp(18), dp(18)));
            list.addView(r);
        }
        list.getChildAt(0).requestFocus();
    }

    private boolean inboxOn() {
        return ev.prefs.getBoolean(KEY_INBOX, false) && Fotograflar.izinVar(ev);
    }

    /** Dosya gönderme uygulamalarının Download klasörüne bıraktığı fotoğrafları alır. */
    void checkInbox() {
        if (!inboxOn()) return;
        ev.worker.execute(() -> {
            final int n = Fotograflar.gelenleriAl(ev.getApplicationContext(), ev.prefs);
            if (n > 0) ev.handler.post(() -> photosAdded(n));
        });
    }

    /** Başka uygulamadan "Paylaş" ile gelen fotoğraflar. */
    void receivePhotos(Intent i) {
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
        ev.worker.execute(() -> {
            int n = 0;
            for (Uri u : uris) {
                // Yalnız başka uygulamanın sunduğu içerik; dosya yolu kabul edilmez
                if (u == null || !"content".equals(u.getScheme())) continue;
                try (InputStream g = ev.getContentResolver().openInputStream(u)) {
                    if (g == null) continue;
                    Fotograflar.ekle(ev.getApplicationContext(), g);
                    n++;
                } catch (IOException | RuntimeException ignored) {
                }
            }
            final int added = n;
            ev.handler.post(() -> {
                if (added > 0) photosAdded(added);
                else toast("Fotoğraf alınamadı");
            });
        });
    }

    private void photosAdded(int n) {
        toast(n + " fotoğraf Yüklenenler'e eklendi");
        if (uploadsOpen) showUploads();
    }
}
