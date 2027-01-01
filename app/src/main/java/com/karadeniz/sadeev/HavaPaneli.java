package com.karadeniz.sadeev;

import android.graphics.Color;
import android.graphics.PorterDuff;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Üst satırdaki hava yazısı ve saatlik tahmin. */
final class HavaPaneli extends Bolum {

    HavaPaneli(MainActivity ev) {
        super(ev);
    }

    LinearLayout weatherBox;
    private ImageView weatherIcon;
    private TextView weatherText;
    HavaDurumu.Hava weatherNow;

    View weatherView() {
        weatherBox = new LinearLayout(ev);
        weatherBox.setId(View.generateViewId());
        weatherBox.setGravity(Gravity.CENTER_VERTICAL);
        weatherBox.setPadding(dp(10), dp(4), dp(12), dp(4));
        weatherBox.setVisibility(View.GONE);
        weatherBox.setFocusable(true);
        weatherBox.setClickable(true);
        weatherIcon = new ImageView(ev);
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

    void showWeather(HavaDurumu.Hava h) {
        weatherNow = h;
        if (h == null && weatherBox.hasFocus()) ev.kutucuklar.focusFirstTile();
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
        if (ev.yanPanel.panel != null) ev.anaEkran.root.removeView(ev.yanPanel.panel);
        else ev.yanPanel.panelReturn = ev.getCurrentFocus();
        ev.yanPanel.leavePanel();
        ev.anaEkran.shelf.setAlpha(0f);

        FrameLayout shade = new FrameLayout(ev);
        shade.setBackgroundColor(Color.argb(120, 0, 0, 0));
        shade.setClickable(true);
        LinearLayout sheet = new LinearLayout(ev);
        sheet.setOrientation(LinearLayout.VERTICAL);
        sheet.setPadding(0, dp(20), 0, dp(18));
        GradientDrawable back = roundRect((ev.duvarKagidi.panelColor & 0xFFFFFF) | 0xF0000000, 0, dp(CARD_RADIUS));
        back.setStroke(1, Color.argb(50, 255, 255, 255));
        sheet.setBackground(back);

        LinearLayout head = new LinearLayout(ev);
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.setPadding(dp(28), 0, dp(28), dp(14));
        head.addView(tinted(h.simge), new LinearLayout.LayoutParams(dp(40), dp(40)));
        TextView now = panelText(h.derece + "°", 40, false);
        now.setIncludeFontPadding(false);
        now.setPadding(dp(14), 0, dp(16), 0);
        head.addView(now);
        LinearLayout words = new LinearLayout(ev);
        words.setOrientation(LinearLayout.VERTICAL);
        words.addView(panelText("Akşehir", 17, true));
        TextView state = panelText(h.durum, 14, false);
        state.setAlpha(0.8f);
        words.addView(state);
        head.addView(words);
        sheet.addView(head);

        final HorizontalScrollView hours = new HorizontalScrollView(ev);
        hours.setHorizontalScrollBarEnabled(false);
        hours.setFocusable(true);
        hours.setClipToPadding(false);
        hours.setPadding(dp(16), 0, dp(16), 0);
        hours.setHorizontalFadingEdgeEnabled(true);
        hours.setFadingEdgeLength(dp(40));
        if (Build.VERSION.SDK_INT >= 26) hours.setDefaultFocusHighlightEnabled(false);
        LinearLayout line = new LinearLayout(ev);
        for (HavaDurumu.Dilim d : h.saatler) {
            LinearLayout cell = new LinearLayout(ev);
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

        View rule = new View(ev);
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
            LinearLayout day = new LinearLayout(ev);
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
            LinearLayout track = new LinearLayout(ev);
            track.setBackground(roundRect(Color.argb(45, 255, 255, 255), 0, dp(3)));
            View bar = new View(ev);
            bar.setBackground(roundRect(Color.WHITE, 0, dp(3)));
            track.addView(new View(ev), new LinearLayout.LayoutParams(0, 1, d.enDusuk - low));
            track.addView(bar, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, Math.max(0.5f, d.derece - d.enDusuk)));
            track.addView(new View(ev), new LinearLayout.LayoutParams(0, 1, high - d.derece));
            LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(0, dp(6), 1f);
            tlp.setMargins(dp(14), 0, dp(14), 0);
            day.addView(track, tlp);
            day.addView(panelText(d.derece + "°", 15, true), new LinearLayout.LayoutParams(dp(40), ViewGroup.LayoutParams.WRAP_CONTENT));
            sheet.addView(day, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(32)));
        }
        shade.addView(sheet, new FrameLayout.LayoutParams(dp(700), ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER));
        shade.setAlpha(0f);
        shade.animate().alpha(1f).setDuration(140).start();
        ev.yanPanel.mount(shade);
        hours.requestFocus();
    }

    /** Yağış ihtimali; düşükse yer kaplar ama görünmez. */
    private TextView rain(int percent) {
        TextView t = panelText("%" + percent, 12, true);
        t.setTextColor(Color.parseColor("#9CCBFF"));
        if (percent < 10) t.setVisibility(View.INVISIBLE);
        return t;
    }
}
