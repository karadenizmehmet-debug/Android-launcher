/*
 * Karadeniz Launcher — TV'nin HDMI girişleri
 * Mehmet Karadeniz, 2026-2027
 */
package com.karadeniz.sadeev;

import android.content.Context;
import android.content.Intent;
import android.media.tv.TvContract;
import android.media.tv.TvInputInfo;
import android.media.tv.TvInputManager;
import android.os.Build;
import android.text.TextUtils;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

final class HdmiGirisleri {

    static final class Giris {
        final String id;
        final String sira;
        String ad;
        boolean bagli;

        Giris(String id, String ad, boolean bagli) {
            this.id = id;
            this.sira = ad;
            this.ad = ad;
            this.bagli = bagli;
        }
    }

    private HdmiGirisleri() {
    }

    static List<Giris> listele(Context c) {
        List<Giris> sonuc = new ArrayList<>();
        TvInputManager m = (TvInputManager) c.getSystemService(Context.TV_INPUT_SERVICE);
        if (m == null) return sonuc;
        List<TvInputInfo> hepsi;
        try {
            hepsi = m.getTvInputList();
        } catch (RuntimeException e) {
            return sonuc;
        }
        Map<String, Giris> kapilar = new HashMap<>();
        for (TvInputInfo i : hepsi) {
            if (i.getType() != TvInputInfo.TYPE_HDMI || i.getParentId() != null) continue;
            if (Build.VERSION.SDK_INT >= 24 && i.isHidden(c)) continue;
            Giris g = new Giris(i.getId(), ad(c, i, "HDMI"), bagliMi(m, i.getId()));
            kapilar.put(i.getId(), g);
            sonuc.add(g);
        }
        // HDMI-CEC kendini tanıtan cihazı ayrı giriş olarak ekler: bağlı olduğu kapıya adını ver
        for (TvInputInfo i : hepsi) {
            Giris kapi = i.getParentId() == null ? null : kapilar.get(i.getParentId());
            if (kapi == null) continue;
            String cihaz = ad(c, i, "");
            if (!cihaz.isEmpty()) kapi.ad = cihaz;
            kapi.bagli = true;
        }
        Collections.sort(sonuc, new Comparator<Giris>() {
            @Override
            public int compare(Giris a, Giris b) {
                return a.sira.compareToIgnoreCase(b.sira);
            }
        });
        return sonuc;
    }

    /** Girişi TV'nin kendi canlı yayın uygulamasında açar. */
    static Intent ac(String id) {
        return new Intent(Intent.ACTION_VIEW, TvContract.buildChannelUriForPassthroughInput(id))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
    }

    private static String ad(Context c, TvInputInfo i, String yoksa) {
        CharSequence s = Build.VERSION.SDK_INT >= 24 ? i.loadCustomLabel(c) : null;
        if (TextUtils.isEmpty(s)) s = i.loadLabel(c);
        return TextUtils.isEmpty(s) ? yoksa : s.toString();
    }

    private static boolean bagliMi(TvInputManager m, String id) {
        try {
            return m.getInputState(id) != TvInputManager.INPUT_STATE_DISCONNECTED;
        } catch (RuntimeException e) {
            return true;
        }
    }
}
