/*
 * Karadeniz Launcher — arka planda çalan müzik
 * Mehmet Karadeniz, 2026-2027
 */
package com.karadeniz.sadeev;

import android.content.ComponentName;
import android.content.Context;
import android.graphics.Bitmap;
import android.media.AudioManager;
import android.media.MediaMetadata;
import android.media.session.MediaController;
import android.media.session.MediaSessionManager;
import android.media.session.PlaybackState;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.text.TextUtils;
import android.view.KeyEvent;

import java.util.ArrayList;
import java.util.List;

/**
 * Çalan uygulamayı izler ve ona komut gönderir. Sesi kendisi çalmaz, uygulamaya karışmaz.
 * İzin yoksa şarkı adı bilinmez; yine de müzik çaldığı anlaşılır ve düğmeler çalışır.
 */
final class Calan {

    static final class Parca {
        /** İzin yoksa null */
        String paket;
        String ad;
        String sanatci;
        Bitmap kapak;
        boolean caliyor;
        boolean izinVar;
        /** Bilinmiyorsa 0 */
        long sureMs;
        long konumMs;
    }

    interface Dinleyici {
        /** Gösterilecek müzik yoksa null gelir. */
        void degisti(Parca p);
    }

    private static final long ARALIK_MS = 1000;
    /** Videolar ana ekrana dönünce hemen durur; o kısa anda kart belirip kaybolmasın. */
    private static final long ILK_BEKLEME_MS = 1500;

    private static final long SON_HOME_MS = 4000;
    private static final int EN_COK_DENEME = 2;
    private static final long SURDURME_MS = 6000;
    private static final long ARA_MS = 3000;
    private static final long SARKI_GECIS_MS = 10000;

    private final Context c;
    private final Dinleyici dinleyici;
    private final AudioManager ses;
    private final MediaSessionManager oturumlar;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private MediaController secili;
    /** Kartta en son çalarken görülen uygulama: duraklatılınca kart kalsın, devam ettirilebilsin. */
    private String sonPaket;
    /** Kullanıcı karttan duraklattıysa kart kalır; uygulama kendi sustuysa kalkar. */
    private boolean karttanDurdu;
    private boolean izinVar;
    /** Ana ekrana dönülünce susarsa sürdürülecek uygulama; yoksa null */
    private String surdur;
    private int deneme;
    private long baslangic;
    /** Bu ana kadar kart kalkmaz: şarkı değişirken uygulama kısa süre "çalmıyor" görünebilir. */
    private long koruma;

    private final Runnable tik = new Runnable() {
        @Override
        public void run() {
            bak();
            handler.postDelayed(this, ARALIK_MS);
        }
    };

    Calan(Context c, Dinleyici d) {
        this.c = c;
        dinleyici = d;
        ses = (AudioManager) c.getSystemService(Context.AUDIO_SERVICE);
        oturumlar = (MediaSessionManager) c.getSystemService(Context.MEDIA_SESSION_SERVICE);
    }

    /** arkada: az önce açılan ve arka planda çalması istenen uygulama, yoksa null. */
    void basla(String arkada) {
        dur();
        baslangic = SystemClock.elapsedRealtime();
        koruma = 0;
        boolean caliyordu = ses.isMusicActive()
                || SystemClock.elapsedRealtime() - HomeTusu.muzikliHome < SON_HOME_MS;
        surdur = caliyordu ? arkada : null;
        deneme = 0;
        karttanDurdu = false;
        if (arkada != null) sonPaket = arkada;
        handler.postDelayed(tik, ILK_BEKLEME_MS);
    }

    void dur() {
        handler.removeCallbacks(tik);
    }

    /** Şu an çalan uygulamaların paketleri; izin yoksa boş liste. */
    static List<String> calanlar(Context c) {
        List<String> l = new ArrayList<>();
        MediaSessionManager o = (MediaSessionManager) c.getSystemService(Context.MEDIA_SESSION_SERVICE);
        try {
            for (MediaController m : o.getActiveSessions(new ComponentName(c, MedyaErisimi.class))) {
                if (caliyor(m)) l.add(m.getPackageName());
            }
        } catch (SecurityException ignored) {
        }
        return l;
    }

    /** Kart hemen güncellensin; radyo açılıp kapanınca çağrılır. */
    void yenile() {
        koruma = 0;
        sonPaket = null;
        surdur = null;
        secili = null;
        hemenBak();
    }

    private void bak() {
        MediaController radyo = RadyoCalar.denetim(c);
        if (radyo != null && (caliyor(radyo) || duraklatilmis(radyo))) {
            secili = radyo;
            koruma = 0;
            dinleyici.degisti(oku(radyo));
            return;
        }
        if (secili != null && secili.getPackageName().equals(c.getPackageName())) secili = null;
        List<MediaController> acik;
        try {
            acik = oturumlar.getActiveSessions(new ComponentName(c, MedyaErisimi.class));
            izinVar = true;
        } catch (SecurityException e) {
            izinVar = false;
            sustuysaSurdur(null);
            oturumsuzBak();
            return;
        }
        sustuysaSurdur(acik);
        MediaController bulunan = null;
        for (MediaController m : acik) {
            if (caliyor(m)) {
                bulunan = m;
                break;
            }
            if (bulunan == null && m.getPackageName().equals(sonPaket) && duraklatilmis(m)) bulunan = m;
        }
        if (bulunan == null && SystemClock.elapsedRealtime() < koruma) return;
        if (bulunan == null) {
            // Bazı uygulamalar çaldığını sisteme bildirmez ama sesi duyulur
            sonPaket = null;
            oturumsuzBak();
            return;
        }
        secili = bulunan;
        if (caliyor(bulunan)) koru(ARA_MS);
        sonPaket = bulunan.getPackageName();
        dinleyici.degisti(oku(bulunan));
    }

    /** Bazı uygulamalar ekrandan çıkınca susar. Kullanıcı istediyse kaldığı yerden devam ettirilir. */
    private void sustuysaSurdur(List<MediaController> acik) {
        if (surdur == null || deneme >= EN_COK_DENEME || ses.isMusicActive()) return;
        // Kesinti yalnız ana ekrana dönerken olur; sonrasında susan müzik kullanıcının isteğiyle susmuştur
        if (SystemClock.elapsedRealtime() - baslangic > SURDURME_MS) return;
        deneme++;
        if (acik != null) {
            for (MediaController m : acik) {
                if (!m.getPackageName().equals(surdur)) continue;
                m.getTransportControls().play();
                return;
            }
        }
        tus(KeyEvent.KEYCODE_MEDIA_PLAY);
    }

    private void koru(long ms) {
        koruma = Math.max(koruma, SystemClock.elapsedRealtime() + ms);
    }

    /** Şarkı bilgisi yokken yalnızca ses çıkıp çıkmadığına bakar. */
    private void oturumsuzBak() {
        boolean caliyor = ses.isMusicActive();
        if (!caliyor && !karttanDurdu && SystemClock.elapsedRealtime() < koruma) return;
        secili = null;
        if (caliyor) {
            karttanDurdu = false;
            koru(ARA_MS);
        }
        if (!caliyor && !karttanDurdu) {
            dinleyici.degisti(null);
            return;
        }
        Parca p = new Parca();
        p.caliyor = caliyor;
        p.izinVar = izinVar;
        dinleyici.degisti(p);
    }

    private static int durum(MediaController m) {
        PlaybackState s = m.getPlaybackState();
        return s == null ? PlaybackState.STATE_NONE : s.getState();
    }

    private static boolean caliyor(MediaController m) {
        int d = durum(m);
        // Parça geçişinde de çalıyor sayılır, kart yanıp sönmesin
        return d == PlaybackState.STATE_PLAYING || d == PlaybackState.STATE_BUFFERING
                || d == PlaybackState.STATE_SKIPPING_TO_NEXT || d == PlaybackState.STATE_SKIPPING_TO_PREVIOUS;
    }

    private static boolean duraklatilmis(MediaController m) {
        int d = durum(m);
        return d == PlaybackState.STATE_PAUSED || d == PlaybackState.STATE_STOPPED;
    }

    private static Parca oku(MediaController m) {
        Parca p = new Parca();
        p.paket = m.getPackageName();
        p.caliyor = caliyor(m);
        MediaMetadata b = m.getMetadata();
        if (b != null) {
            p.ad = yazi(b, MediaMetadata.METADATA_KEY_DISPLAY_TITLE, MediaMetadata.METADATA_KEY_TITLE);
            p.sanatci = yazi(b, MediaMetadata.METADATA_KEY_ARTIST, MediaMetadata.METADATA_KEY_ALBUM_ARTIST,
                    MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE);
            for (String k : new String[]{MediaMetadata.METADATA_KEY_ALBUM_ART, MediaMetadata.METADATA_KEY_ART,
                    MediaMetadata.METADATA_KEY_DISPLAY_ICON}) {
                if (p.kapak == null) p.kapak = b.getBitmap(k);
            }
            p.sureMs = Math.max(0, b.getLong(MediaMetadata.METADATA_KEY_DURATION));
        }
        PlaybackState s = m.getPlaybackState();
        if (s != null) {
            p.konumMs = s.getPosition();
            if (s.getState() == PlaybackState.STATE_PLAYING && s.getLastPositionUpdateTime() > 0) {
                p.konumMs += (long) ((SystemClock.elapsedRealtime() - s.getLastPositionUpdateTime()) * s.getPlaybackSpeed());
            }
        }
        return p;
    }

    private static String yazi(MediaMetadata b, String... anahtarlar) {
        for (String k : anahtarlar) {
            CharSequence s = b.getText(k);
            if (!TextUtils.isEmpty(s)) return s.toString();
        }
        return null;
    }

    void calDuraklat() {
        // Kullanıcı duraklattıysa kendiliğinden yeniden başlatılmasın
        surdur = null;
        if (secili == null) {
            karttanDurdu = true;
            tus(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE);
        } else if (caliyor(secili)) secili.getTransportControls().pause();
        else secili.getTransportControls().play();
        hemenBak();
    }

    void sonraki() {
        koru(SARKI_GECIS_MS);
        if (secili == null) tus(KeyEvent.KEYCODE_MEDIA_NEXT);
        else secili.getTransportControls().skipToNext();
        hemenBak();
    }

    void onceki() {
        koru(SARKI_GECIS_MS);
        if (secili == null) tus(KeyEvent.KEYCODE_MEDIA_PREVIOUS);
        else secili.getTransportControls().skipToPrevious();
        hemenBak();
    }

    private void hemenBak() {
        handler.removeCallbacks(tik);
        handler.postDelayed(tik, 250);
    }

    private void tus(int kod) {
        ses.dispatchMediaKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, kod));
        ses.dispatchMediaKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, kod));
    }
}
