package com.karadeniz.sadeev;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.PorterDuff;
import android.graphics.drawable.GradientDrawable;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Ana ekrandaki radyo düğmesi ve radyo listesi. */
final class RadyoBolumu extends Bolum {

    RadyoBolumu(MainActivity ev) {
        super(ev);
    }

    LinearLayout radioPill;
    private ImageView radioLogo;
    private TextView radioName;
    private TextView radioState;
    private ImageView radioPlay;
    private String radioShown = "";

    /** 3.9'da uygulamaların arasına eklenen radyolar satırlardan kalkar, ilki sabit radyo olur. */
    void moveOldRadios() {
        String first = null;
        for (int i = 0; i < Kutucuklar.MAX_ROWS; i++) {
            List<String> keep = new ArrayList<>();
            List<String> all = ev.uygulamalar.getFavorites(i);
            for (String id : all) {
                if (!id.startsWith(Radyolar.EK)) keep.add(id);
                else if (first == null) first = id;
            }
            if (keep.size() != all.size()) ev.uygulamalar.saveFavorites(i, keep);
        }
        if (first != null) Radyolar.eskidenAl(ev, ev.prefs, first);
    }

    /** Saatin sağında duran küçük radyo. Çalmaya başlayınca yerini büyük karta bırakır. */
    View radioPill() {
        radioPill = new LinearLayout(ev);
        radioPill.setId(View.generateViewId());
        radioPill.setGravity(Gravity.CENTER_VERTICAL);
        radioPill.setPadding(dp(9), dp(9), dp(14), dp(9));
        radioPill.setFocusable(true);
        radioPill.setClickable(true);
        radioPill.setNextFocusRightId(radioPill.getId());
        radioPill.setNextFocusLeftId(radioPill.getId());
        radioLogo = new ImageView(ev);
        radioLogo.setOutlineProvider(rounded(dp(9)));
        radioLogo.setClipToOutline(true);
        radioPill.addView(radioLogo, new LinearLayout.LayoutParams(dp(38), dp(38)));
        LinearLayout words = new LinearLayout(ev);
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
        radioPlay = new ImageView(ev);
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
        GradientDrawable back = roundRect(on ? Color.WHITE : (ev.duvarKagidi.panelColor & 0xFFFFFF) | 0xB3000000, 0, dp(18));
        if (!on) back.setStroke(dp(1), Color.argb(46, 255, 255, 255));
        radioPill.setBackground(back);
        radioName.setTextColor(ink);
        radioState.setTextColor(ink);
        radioPlay.setColorFilter(ink, PorterDuff.Mode.SRC_IN);
        // Logo yoksa simge yazının renginde olur
        if (radioLogo.getTag() != null) radioLogo.setColorFilter(ink, PorterDuff.Mode.SRC_IN);
        else radioLogo.clearColorFilter();
    }

    void refreshRadioPill() {
        Radyolar.Istasyon r = Radyolar.secili(ev.prefs);
        boolean waiting = RadyoCalar.durum == RadyoCalar.Durum.BAGLANIYOR;
        Bitmap logo = r == null ? null : Radyolar.logo(ev, r.id);
        String key = (r == null ? "" : r.id) + waiting + (logo != null) + ev.duvarKagidi.panelColor;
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

    void showRadioPill(boolean show) {
        refreshRadioPill();
        radioPill.setVisibility(show ? View.VISIBLE : View.GONE);
    }

    private void playRadio() {
        Radyolar.Istasyon r = Radyolar.secili(ev.prefs);
        if (r == null) {
            showRadioPicker("");
            return;
        }
        startRadio(r);
        refreshRadioPill();
    }

    private void startRadio(Radyolar.Istasyon r) {
        // Home'a basılınca önceki müzik uygulaması sürdürülmeye çalışılmasın
        Uygulamalar.lastLaunched = null;
        RadyoCalar.cal(ev, r);
        ev.media.yenile();
    }

    void stopRadio() {
        RadyoCalar.kapat(ev);
        ev.media.yenile();
    }

    /** Radyo rehberi: en çok dinlenenler üstte. OK dinletir; çalan radyo ana ekrandaki radyo olur. */
    void showRadioPicker(final String query) {
        final LinearLayout list = ev.yanPanel.openPanel(query.isEmpty() ? "Radyo seç" : "Radyo: " + query,
                "OK ile dinle. Çalan radyo ana ekranda kalır, bitince Geri'ye bas.");
        final View mine = ev.yanPanel.panel;
        if (!query.isEmpty()) ev.yanPanel.panelBack = () -> showRadioPicker("");
        list.addView(panelRow(ev.getDrawable(R.drawable.ios_ara), true, "Radyo ara", this::askRadioName));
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
            ev.handler.post(() -> {
                if (ev.yanPanel.panel != mine) return;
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
        LinearLayout v = panelRow(ev.getDrawable(R.drawable.ios_radyo), true, r.ad, () -> startRadio(r));
        TextView state = panelText("", 12, true);
        state.setTag("where");
        v.addView(state);
        states.put(r.id, state);
        return v;
    }

    /** Liste açıkken denenen radyonun durumu satırında yazar; çalmayanlar işaretli kalır. */
    private void watchRadio(final View mine, final Map<String, TextView> states) {
        if (ev.yanPanel.panel != mine) return;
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
        ev.handler.postDelayed(() -> watchRadio(mine, states), 400);
    }

    private void askRadioName() {
        LinearLayout list = ev.yanPanel.openPanel("Radyo ara", "Adını yaz, klavyede Ara'ya bas.");
        ev.yanPanel.panelBack = () -> showRadioPicker("");
        final EditText input = new EditText(ev);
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
            ((InputMethodManager) ev.getSystemService(Context.INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(input.getWindowToken(), 0);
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
        list.addView(panelRow(ev.getDrawable(R.drawable.ios_ara), true, "Ara", search));
        input.requestFocus();
        input.postDelayed(() -> ((InputMethodManager) ev.getSystemService(Context.INPUT_METHOD_SERVICE))
                .showSoftInput(input, InputMethodManager.SHOW_IMPLICIT), 200);
    }
}
