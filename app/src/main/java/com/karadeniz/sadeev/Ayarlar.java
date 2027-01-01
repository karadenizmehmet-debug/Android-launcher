package com.karadeniz.sadeev;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.provider.Settings;
import android.widget.LinearLayout;

/** Sağ üstteki ayar listesi. */
final class Ayarlar extends Bolum {

    Ayarlar(MainActivity ev) {
        super(ev);
    }

    /** Sağ üstteki ayar düğmesi: önce TV'nin ayarları, altında launcher'ınkiler */
    void showSettings() {
        showSettings(0);
    }

    void showSettings(int focus) {
        LinearLayout list = ev.yanPanel.openPanel("Ayarlar", "K Launcher " + ev.anaEkran.versionName());
        list.addView(panelRow(ev.getDrawable(R.drawable.ios_ayar), true, "TV ayarları", () -> {
            ev.yanPanel.closePanel();
            openSettings();
        }));
        list.addView(panelRow(ev.getDrawable(R.drawable.ios_saat), true,
                "Boşta ekranı: " + minutes(ev.prefs.getInt(BostaEkrani.KEY_IDLE_MIN, BostaEkrani.IDLE_DEFAULT)), ev.bostaEkrani::showIdleSettings));
        list.addView(panelRow(ev.getDrawable(R.drawable.ios_resim), true, "Tablo modu: " + ev.bostaEkrani.tabloState(),
                ev.bostaEkrani::showTabloSettings));
        list.addView(panelRow(ev.getDrawable(R.drawable.ios_resim), true, "Arka plan", ev.duvarSecici::showWallpaperPicker));
        Radyolar.Istasyon radio = Radyolar.secili(ev.prefs);
        list.addView(panelRow(ev.getDrawable(R.drawable.ios_radyo), true,
                "Radyo: " + (radio == null ? "seçilmedi" : radio.ad), () -> ev.radyoBolumu.showRadioPicker("")));
        final int size = ev.prefs.getInt(Kutucuklar.KEY_TILE_SIZE, 0);
        list.addView(panelRow(ev.getDrawable(R.drawable.ios_satir), true, "Kutucuk boyutu: " + Kutucuklar.TILE_SIZE[size],
                () -> nextTileLook(Kutucuklar.KEY_TILE_SIZE, size, 5)));
        final int clear = ev.prefs.getInt(Kutucuklar.KEY_TILE_ALPHA, 1);
        list.addView(panelRow(ev.getDrawable(R.drawable.ios_satir), true, "Kutucuk saydamlığı: " + Kutucuklar.TILE_CLEAR[clear],
                () -> nextTileLook(Kutucuklar.KEY_TILE_ALPHA, clear, 6)));
        list.getChildAt(focus).requestFocus();
    }

    private void nextTileLook(String key, int now, int focus) {
        ev.prefs.edit().putInt(key, (now + 1) % 3).apply();
        ev.kutucuklar.refreshTiles();
        showSettings(focus);
    }

    private void openSettings() {
        try {
            ev.startActivity(new Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        } catch (ActivityNotFoundException e) {
            toast("Ayarlar açılamadı");
        }
    }
}
