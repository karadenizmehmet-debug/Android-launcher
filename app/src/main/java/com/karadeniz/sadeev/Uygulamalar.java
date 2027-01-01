package com.karadeniz.sadeev;

import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ResolveInfo;
import android.net.Uri;
import android.provider.Settings;
import android.text.TextUtils;

import java.text.Collator;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Yüklü uygulamalar, hangi satırda durdukları ve açılmaları. */
final class Uygulamalar extends Bolum {

    Uygulamalar(MainActivity ev) {
        super(ev);
    }

    /** Satırların uygulamaları: "favs", "favs2", "favs3"... */
    private static final String KEY_FAVS = "favs";
    static final String KEY_ROWS = "satir_sayisi";
    /** 4.0 öncesinde en çok iki satır vardı. */
    private static final String KEY_ROW2 = "ikinci_satir";
    static final String KEY_BACKGROUND = "arkada_calsin:";
    private static final int FIRST_RUN_APP_COUNT = 10;
    /** Bu ekrandan en son açılan uygulama */
    static String lastLaunched;

    int rowCount() {
        int n = ev.prefs.getInt(KEY_ROWS, ev.prefs.getBoolean(KEY_ROW2, false) ? 2 : 1);
        return Math.max(1, Math.min(Kutucuklar.MAX_ROWS, n));
    }

    /** Uygulamanın bulunduğu satır; ana ekranda değilse -1 */
    int rowOf(String pkg) {
        for (int i = 0; i < Kutucuklar.MAX_ROWS; i++) if (getFavorites(i).contains(pkg)) return i;
        return -1;
    }

    void launch(String pkg) {
        Intent i = launchIntent(pkg);
        if (i == null) {
            toast("Uygulama açılamadı");
            return;
        }
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        try {
            ev.startActivity(i);
            lastLaunched = pkg;
        } catch (ActivityNotFoundException | SecurityException e) {
            toast("Uygulama açılamadı");
        }
    }

    /** Uygulama ana ekranda da çalsın mı? YouTube Music ve YMusic için baştan açıktır. */
    static boolean inBackground(Context c, String pkg) {
        return pkg != null && c.getSharedPreferences(MainActivity.PREFS, Context.MODE_PRIVATE).getBoolean(KEY_BACKGROUND + pkg,
                pkg.contains("ymusic") || pkg.contains("youtube.tvmusic") || pkg.contains("youtube.music"));
    }

    Intent launchIntent(String pkg) {
        Intent i = null;
        try {
            i = ev.pm.getLeanbackLaunchIntentForPackage(pkg);
        } catch (Exception ignored) {
        }
        if (i == null) i = ev.pm.getLaunchIntentForPackage(pkg);
        return i;
    }

    void openAppInfo(String pkg) {
        try {
            ev.startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.parse("package:" + pkg)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        } catch (ActivityNotFoundException e) {
            toast("Uygulama bilgisi açılamadı");
        }
    }

    Map<String, String> allApps() {
        Map<String, String> map = new LinkedHashMap<>();
        List<ResolveInfo> list = new ArrayList<>();
        list.addAll(ev.pm.queryIntentActivities(
                new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER), 0));
        list.addAll(ev.pm.queryIntentActivities(
                new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0));

        List<String[]> pairs = new ArrayList<>();
        for (ResolveInfo ri : list) {
            String pkg = ri.activityInfo.packageName;
            if (pkg.equals(ev.getPackageName())) continue;
            boolean dup = false;
            for (String[] p : pairs) if (p[0].equals(pkg)) { dup = true; break; }
            if (dup) continue;
            pairs.add(new String[]{pkg, ri.loadLabel(ev.pm).toString()});
        }
        final Collator col = Collator.getInstance(TR);
        Collections.sort(pairs, new Comparator<String[]>() {
            @Override
            public int compare(String[] a, String[] b) {
                return col.compare(a[1], b[1]);
            }
        });
        for (String[] p : pairs) map.put(p[0], p[1]);
        return map;
    }

    void seedFavorites() {
        List<String> seed = new ArrayList<>();
        List<ResolveInfo> tv = ev.pm.queryIntentActivities(
                new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER), 0);
        for (ResolveInfo ri : tv) {
            String pkg = ri.activityInfo.packageName;
            if (pkg.equals(ev.getPackageName()) || seed.contains(pkg)) continue;
            seed.add(pkg);
            if (seed.size() >= FIRST_RUN_APP_COUNT) break;
        }
        saveFavorites(0, seed);
        ev.prefs.edit().putBoolean(MainActivity.KEY_INIT, true).apply();
    }

    private static String favsKey(int r) {
        return r == 0 ? KEY_FAVS : KEY_FAVS + (r + 1);
    }

    List<String> getFavorites(int r) {
        List<String> out = new ArrayList<>();
        String raw = ev.prefs.getString(favsKey(r), "");
        if (raw.isEmpty()) return out;
        for (String s : raw.split(",")) if (!s.isEmpty()) out.add(s);
        return out;
    }

    /** Kaldırılmış uygulamaları listeden düşürür. */
    List<String> cleanFavorites(int r) {
        List<String> favs = getFavorites(r);
        List<String> ok = new ArrayList<>();
        for (String p : favs) {
            if (launchIntent(p) != null) ok.add(p);
        }
        if (ok.size() != favs.size()) saveFavorites(r, ok);
        return ok;
    }

    void saveFavorites(int r, List<String> favs) {
        ev.prefs.edit().putString(favsKey(r), TextUtils.join(",", favs)).apply();
    }
}
