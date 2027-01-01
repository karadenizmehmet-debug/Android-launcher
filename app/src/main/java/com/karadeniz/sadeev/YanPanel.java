package com.karadeniz.sadeev;

import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** Sağdan açılan panel. */
final class YanPanel extends Bolum {

    YanPanel(MainActivity ev) {
        super(ev);
    }

    // Kutucuk boyutu (16:9, TV banner oranı)
    private static final int PANEL_W = 300;
    View panel;
    View panelReturn;
    Action panelBack;

    /** Sağdan açılan panel. Geri tuşu kapatır ve odağı açıldığı yere döndürür. */
    LinearLayout openPanel(String title, String hint) {
        if (panel != null) ev.anaEkran.root.removeView(panel);
        else panelReturn = ev.getCurrentFocus();
        leavePanel();
        ev.anaEkran.shelf.setAlpha(1f);
        FrameLayout shade = new FrameLayout(ev);
        shade.setBackgroundColor(Color.argb(70, 0, 0, 0));
        shade.setClickable(true);

        LinearLayout sheet = new LinearLayout(ev);
        sheet.setOrientation(LinearLayout.VERTICAL);
        sheet.setPadding(dp(8), dp(14), dp(8), dp(8));
        GradientDrawable back = roundRect((ev.duvarKagidi.panelColor & 0xFFFFFF) | 0xF2000000, 0, dp(18));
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

        ScrollView scroll = new ScrollView(ev);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.setFocusable(false);
        LinearLayout list = new LinearLayout(ev);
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
    void mount(View v) {
        ev.anaEkran.root.addView(v, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        ev.anaEkran.headerPill.setDescendantFocusability(ViewGroup.FOCUS_BLOCK_DESCENDANTS);
        ev.anaEkran.shelf.setDescendantFocusability(ViewGroup.FOCUS_BLOCK_DESCENDANTS);
        ev.anaEkran.updateChip.setFocusable(false);
        ev.anaEkran.versionButton.setFocusable(false);
        ev.havaPaneli.weatherBox.setFocusable(false);
        panel = v;
    }

    /** Panel kapanırken ya da yerine başkası açılırken geride açık iş bırakmaz. */
    void leavePanel() {
        panelBack = null;
        ev.pinEkrani.pinInput = null;
        ev.duvarSecici.uploadsOpen = false;
        ev.duvarSecici.stopPhone();
    }

    void closePanel() {
        leavePanel();
        // Önce odağı taşı, sonra paneli kaldır: yoksa sistem odağı rastgele bir yere verir
        ev.anaEkran.shelf.setAlpha(1f);
        ev.anaEkran.shelf.setDescendantFocusability(ViewGroup.FOCUS_AFTER_DESCENDANTS);
        ev.anaEkran.headerPill.setDescendantFocusability(ViewGroup.FOCUS_AFTER_DESCENDANTS);
        ev.havaPaneli.weatherBox.setFocusable(true);
        View back = panelReturn == null ? null
                // Listeden satır eklenmiş ya da kaldırılmış olabilir: ekrandaki satırda kalınır
                : String.valueOf(panelReturn.getTag()).startsWith(Kutucuklar.TAG_ADD) ? ev.kutucuklar.findTile(Kutucuklar.TAG_ADD + ev.kutucuklar.shownRow)
                : panelReturn.getTag() != null ? ev.kutucuklar.findTile(panelReturn.getTag())
                : panelReturn == ev.radyoBolumu.radioPill || inside(panelReturn, ev.oynatici.mediaCard)
                ? (ev.oynatici.mediaCard.getVisibility() != View.VISIBLE ? ev.radyoBolumu.radioPill : inside(panelReturn, ev.oynatici.mediaCard) ? panelReturn : ev.oynatici.mediaPlayKey)
                : panelReturn == ev.havaPaneli.weatherBox && ev.havaPaneli.weatherNow != null ? panelReturn
                : panelReturn.getParent() == ev.anaEkran.headerPill ? panelReturn : null;
        if (back == null || !ev.kutucuklar.focusTile(back)) ev.kutucuklar.focusFirstTile();
        ev.anaEkran.root.removeView(panel);
        panel = null;
        panelReturn = null;
        ev.anaEkran.versionButton.setFocusable(true);
        ev.anaEkran.updateChip.setFocusable(true);
    }
}
