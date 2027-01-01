package com.karadeniz.sadeev;

import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Outline;
import android.graphics.PorterDuff;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewOutlineProvider;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/** Bölümlerin ortak parçaları: ölçü, yazı, renk ve panel satırları. */
abstract class Bolum {

    final MainActivity ev;

    Bolum(MainActivity ev) {
        this.ev = ev;
    }

    static final int CARD_RADIUS = 18;

    static final int INK = Color.parseColor("#0F1B2E");
    static final Locale TR = new Locale("tr", "TR");

    static String minutes(int m) {
        return m == 0 ? "Kapalı" : m < 60 ? m + " dakika" : (m / 60) + " saat";
    }

    ImageView tinted(int res) {
        ImageView i = new ImageView(ev);
        i.setImageResource(res);
        i.setColorFilter(Color.WHITE, PorterDuff.Mode.SRC_IN);
        return i;
    }

    /** Aynı yazıyı yeniden koymak kayan yazıyı başa sarar. */
    static void setIfNew(TextView t, String s) {
        if (!s.contentEquals(t.getText())) t.setText(s);
    }

    static LinearLayout.LayoutParams wrap() {
        return new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
    }

    static final Map<String, Typeface> FONTS = new HashMap<>();

    /** Urbanist (SIL OFL): orta, kalin */
    Typeface font(String weight) {
        Typeface t = FONTS.get(weight);
        if (t == null) {
            t = Typeface.createFromAsset(ev.getAssets(), (weight.equals("saat") ? "nunito_rakam" : "urbanist_" + weight) + ".ttf");
            FONTS.put(weight, t);
        }
        return t;
    }

    TextView shadowText(String s, int sizeSp, boolean bold) {
        TextView t = new TextView(ev);
        t.setText(s);
        t.setTextColor(Color.WHITE);
        t.setTextSize(sizeSp);
        if (bold) t.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        else t.setTypeface(Typeface.create("sans-serif-light", Typeface.NORMAL));
        t.setShadowLayer(dp(4), 0, dp(1), Color.argb(140, 0, 0, 0));
        t.setSingleLine(true);
        return t;
    }

    interface Action {
        void run();
    }

    static boolean inside(View v, View parent) {
        for (Object p = v; p instanceof View; p = ((View) p).getParent()) if (p == parent) return true;
        return false;
    }

    TextView panelText(String s, int sp, boolean bold) {
        TextView t = new TextView(ev);
        t.setText(s);
        t.setTextSize(sp);
        t.setTextColor(Color.WHITE);
        t.setTypeface(Typeface.create(bold ? "sans-serif-medium" : "sans-serif", Typeface.NORMAL));
        return t;
    }

    LinearLayout panelRow(Drawable icon, boolean tint, String label, final Action action) {
        final LinearLayout r = new LinearLayout(ev);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setMinimumHeight(dp(42));
        r.setPadding(dp(12), dp(4), dp(12), dp(4));
        r.setFocusable(true);
        r.setClickable(true);
        final ImageView i = new ImageView(ev);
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

    /** Beyaz çerçeve, içinde ince koyu çizgi: beyaz görsellerde de seçili olan belli olur. */
    Drawable focusRing(int radius) {
        GradientDrawable dark = roundRect(Color.TRANSPARENT, 0, dp(radius));
        dark.setStroke(dp(4), Color.argb(150, 15, 27, 46));
        return new LayerDrawable(new Drawable[]{dark, roundRect(Color.TRANSPARENT, Color.WHITE, dp(radius))});
    }

    View chip(String label, final boolean selected, final Action action) {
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

    static ViewOutlineProvider rounded(final int radius) {
        return new ViewOutlineProvider() {
            @Override
            public void getOutline(View view, Outline outline) {
                outline.setRoundRect(0, 0, view.getWidth(), view.getHeight(), radius);
            }
        };
    }

    ImageView mark(boolean on) {
        ImageView m = new ImageView(ev);
        m.setTag("mark");
        m.setImageResource(R.drawable.ios_onay);
        m.setVisibility(on ? View.VISIBLE : View.INVISIBLE);
        m.setColorFilter(Color.WHITE, PorterDuff.Mode.SRC_IN);
        return m;
    }

    String labelOf(String pkg) {
        try {
            return ev.pm.getApplicationLabel(ev.pm.getApplicationInfo(pkg, 0)).toString();
        } catch (PackageManager.NameNotFoundException e) {
            return pkg;
        }
    }

    GradientDrawable roundRect(int fill, int stroke, int radius) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(fill);
        g.setCornerRadius(radius);
        if (stroke != 0) g.setStroke(dp(2), stroke);
        return g;
    }

    int dp(int v) {
        return Math.round(v * ev.getResources().getDisplayMetrics().density);
    }

    void toast(String msg) {
        Toast.makeText(ev, msg, Toast.LENGTH_SHORT).show();
    }
}
