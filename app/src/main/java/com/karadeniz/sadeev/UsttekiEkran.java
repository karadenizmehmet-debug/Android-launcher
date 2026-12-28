/*
 * Karadeniz Launcher — müzik uygulamasının üstünde açılan ana ekran
 * Mehmet Karadeniz, 2026-2027
 */
package com.karadeniz.sadeev;

/**
 * YouTube Music gibi uygulamalar ekrandan kalkınca susar. Bu ekran saydam pencere sayıldığı için
 * Android alttaki uygulamayı durdurmaz, müzik sürer. Görünüşü ana ekranla aynıdır.
 */
public class UsttekiEkran extends MainActivity {

    @Override
    protected void onStop() {
        super.onStop();
        // Başka uygulamaya geçildi; asıl ana ekranın ikinci bir kopyası bellekte kalmasın
        finish();
    }
}
