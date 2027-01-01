package com.karadeniz.sadeev;

import android.graphics.Color;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

/** PIN sorma ve uygulama kilidi. */
final class PinEkrani extends Bolum {

    PinEkrani(MainActivity ev) {
        super(ev);
    }

    PinInput pinInput;

    void askPin(String title, final Action action) {
        final PinInput p = openPin(title, "PIN'i gir.");
        p.done = pin -> {
            if (ev.locks.dogru(pin)) {
                ev.yanPanel.closePanel();
                action.run();
            } else {
                int w = ev.locks.beklemeSn();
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
                    ev.locks.pinKoy(first);
                    after.run();
                } else {
                    newPin(after);
                    pinInput.reset("İki PIN aynı değildi, baştan gir");
                }
            };
        };
    }

    /** Kilitli uygulamanın kilidini açmak ve PIN'i değiştirmek önce eski PIN'i ister. */
    void addLockRows(LinearLayout list, final String pkg) {
        if (!ev.locks.kilitli(pkg)) {
            list.addView(panelRow(ev.getDrawable(R.drawable.ios_kilit), true, "PIN ile kilitle", () -> {
                Action lock = () -> setLock(pkg, true);
                if (ev.locks.pinVar()) lock.run();
                else newPin(lock);
            }));
            return;
        }
        list.addView(panelRow(ev.getDrawable(R.drawable.ios_kilit), true, "Kilidi kaldır",
                () -> askPin("Kilidi kaldır", () -> setLock(pkg, false))));
        list.addView(panelRow(ev.getDrawable(R.drawable.ios_kilit), true, "PIN değiştir",
                () -> askPin("Eski PIN", () -> newPin(() -> {
                    ev.yanPanel.closePanel();
                    toast("PIN değişti");
                }))));
    }

    private void setLock(String pkg, boolean lock) {
        ev.locks.kilitle(pkg, lock);
        if (ev.yanPanel.panel != null) ev.yanPanel.closePanel();
        ev.kutucuklar.wantedTag = pkg;
        ev.kutucuklar.buildRow(false);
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
                ev.handler.postDelayed(() -> {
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
        LinearLayout list = ev.yanPanel.openPanel(title, hint);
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
                line = new LinearLayout(ev);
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
        View gap = new View(ev);
        line.addView(gap, new LinearLayout.LayoutParams(dp(90), dp(42)));
        p.show();
        pinInput = p;
        five.requestFocus();
        return p;
    }
}
