package com.karadeniz.sadeev;

import android.content.ActivityNotFoundException;
import android.graphics.Color;
import android.graphics.PorterDuff;
import android.graphics.drawable.GradientDrawable;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.List;

/** HDMI girişleri. */
final class Kaynaklar extends Bolum {

    Kaynaklar(MainActivity ev) {
        super(ev);
    }

    /** TV'nin HDMI girişleri: ekranın ortasında yan yana kartlar. Kendini tanıtan cihaz kendi adıyla görünür. */
    void showSources() {
        List<HdmiGirisleri.Giris> inputs = HdmiGirisleri.listele(ev);
        if (inputs.isEmpty()) {
            LinearLayout list = ev.yanPanel.openPanel("Kaynak",
                    "Bu TV HDMI girişlerini bildirmedi. Kumandadaki SOURCES tuşunu kullan.");
            list.addView(panelRow(ev.getDrawable(R.drawable.ios_solok), true, "Kapat", ev.yanPanel::closePanel));
            list.getChildAt(0).requestFocus();
            return;
        }
        if (ev.yanPanel.panel != null) ev.anaEkran.root.removeView(ev.yanPanel.panel);
        else ev.yanPanel.panelReturn = ev.getCurrentFocus();
        ev.yanPanel.leavePanel();
        ev.anaEkran.shelf.setAlpha(0f);

        FrameLayout shade = new FrameLayout(ev);
        shade.setBackgroundColor(Color.argb(120, 0, 0, 0));
        shade.setClickable(true);
        LinearLayout cards = new LinearLayout(ev);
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
        ev.yanPanel.mount(shade);
        (first != null ? first : cards.getChildAt(0)).requestFocus();
    }

    private View sourceCard(final HdmiGirisleri.Giris g) {
        final LinearLayout card = new LinearLayout(ev);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setGravity(Gravity.CENTER);
        card.setPadding(dp(12), dp(12), dp(12), dp(12));
        card.setFocusable(true);
        card.setClickable(true);
        final ImageView icon = new ImageView(ev);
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
            ev.yanPanel.closePanel();
            openHdmi(g.id, g.ad);
        });
        View.OnFocusChangeListener f = (v, on) -> {
            GradientDrawable back = roundRect(on ? Color.WHITE : (ev.duvarKagidi.panelColor & 0xFFFFFF) | 0xD9000000, 0, dp(18));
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
            ev.startActivity(HdmiGirisleri.ac(id));
        } catch (ActivityNotFoundException | SecurityException e) {
            toast(name + " açılamadı");
        }
    }
}
