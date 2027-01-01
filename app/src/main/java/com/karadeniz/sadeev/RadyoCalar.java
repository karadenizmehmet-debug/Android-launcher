/*
 * Karadeniz Launcher — ana ekrandaki radyoyu çalar
 * Mehmet Karadeniz, 2026-2027
 */
package com.karadeniz.sadeev;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.media.AudioManager;
import android.media.MediaMetadata;
import android.media.session.MediaController;
import android.media.session.MediaSession;
import android.media.session.PlaybackState;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.SystemClock;
import android.util.Log;
import android.widget.Toast;

import androidx.media3.common.C;
import androidx.media3.common.MediaItem;
import androidx.media3.common.Metadata;
import androidx.media3.common.MimeTypes;
import androidx.media3.common.PlaybackException;
import androidx.media3.common.Player;
import androidx.media3.datasource.DefaultHttpDataSource;
import androidx.media3.exoplayer.ExoPlayer;
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory;
import androidx.media3.extractor.metadata.icy.IcyInfo;

import java.util.Locale;


/** Medya oturumu açtığı için çalan radyo, diğer müzikler gibi ana ekrandaki kartta görünür. */
public class RadyoCalar extends Service implements AudioManager.OnAudioFocusChangeListener {

    private static final String KANAL = "radyo";
    private static final String RADYO = "radyo";
    private static final int BAGLANMA_MS = 12000;
    /** Çalarken kopan yayına kaç kez yeniden bağlanılır */
    private static final int EN_COK_DENEME = 4;
    /** Duraklatılıp unutulan radyo bellekte kalmasın */
    private static final int BOSTA_MS = 10 * 60000;

    enum Durum { KAPALI, BAGLANIYOR, CALIYOR, DURAKLADI, CALMADI }

    /** Son açılan radyonun kimliği ve durumu */
    static volatile String sonId;
    static volatile Durum durum = Durum.KAPALI;
    private static volatile MediaSession.Token jeton;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private SharedPreferences prefs;
    private AudioManager ses;
    private MediaSession oturum;
    private ExoPlayer calar;
    private Radyolar.Istasyon radyo;
    private int adres;
    private int deneme;
    /** Bu radyo en az bir kez çaldı mı? Çaldıysa kopunca baştan denenir. */
    private boolean caldi;
    private String sarki;
    private boolean odakIcinDurdu;

    private final Runnable baglanamadi = () -> koptu();
    private final Runnable kapan = () -> stopSelf();
    private final Runnable yenidenBaglan = () -> baglan();

    /** TV kapatılınca radyo arkada çalmaya devam etmesin. */
    private final BroadcastReceiver ekran = new BroadcastReceiver() {
        @Override
        public void onReceive(Context c, Intent i) {
            stopSelf();
        }
    };

    static void cal(Context c, Radyolar.Istasyon r) {
        sonId = r.id;
        durum = Durum.BAGLANIYOR;
        Intent i = new Intent(c, RadyoCalar.class).putExtra(RADYO, r.yaz());
        if (Build.VERSION.SDK_INT >= 26) c.startForegroundService(i);
        else c.startService(i);
    }

    /** Açık radyonun denetimi; radyo kapalıysa null. Kendi oturumumuz olduğu için izin gerekmez. */
    static MediaController denetim(Context c) {
        MediaSession.Token t = jeton;
        return t == null ? null : new MediaController(c, t);
    }

    static void kapat(Context c) {
        c.stopService(new Intent(c, RadyoCalar.class));
    }

    @Override
    public IBinder onBind(Intent i) {
        return null;
    }

    @Override
    public void onCreate() {
        super.onCreate();
        prefs = getSharedPreferences(MainActivity.PREFS, MODE_PRIVATE);
        ses = (AudioManager) getSystemService(AUDIO_SERVICE);
        oturum = new MediaSession(this, KANAL);
        jeton = oturum.getSessionToken();
        oturum.setFlags(MediaSession.FLAG_HANDLES_MEDIA_BUTTONS | MediaSession.FLAG_HANDLES_TRANSPORT_CONTROLS);
        oturum.setCallback(new MediaSession.Callback() {
            @Override
            public void onPlay() {
                adres = 0;
                deneme = 0;
                baglan();
            }

            @Override
            public void onPause() {
                duraklat();
            }

            @Override
            public void onStop() {
                stopSelf();
            }
        });
        registerReceiver(ekran, new IntentFilter(Intent.ACTION_SCREEN_OFF));
    }

    @Override
    public int onStartCommand(Intent i, int f, int no) {
        Radyolar.Istasyon r = i == null ? null : Radyolar.Istasyon.oku(i.getStringExtra(RADYO));
        // Sistem, hizmet her başlatıldığında bildirim ister
        startForeground(1, bildirim(r == null ? getString(R.string.app_name) : r.ad));
        if (r == null) stopSelf();
        else ac(r);
        return START_NOT_STICKY;
    }

    private void ac(Radyolar.Istasyon r) {
        radyo = r;
        sonId = r.id;
        adres = 0;
        deneme = 0;
        caldi = false;
        sarki = null;
        tanit();
        baglan();
        new Thread(() -> {
            Radyolar.dinlendi(r.id);
            if (Radyolar.logo(this, r.id) == null && Radyolar.logoIndir(this, r)) handler.post(() -> {
                if (radyo == r && oturum != null) tanit();
            });
        }, "radyo-logo").start();
    }

    private void tanit() {
        MediaMetadata.Builder b = new MediaMetadata.Builder()
                .putString(MediaMetadata.METADATA_KEY_TITLE, radyo.ad)
                .putString(MediaMetadata.METADATA_KEY_ARTIST, sarki == null ? "Canlı radyo" : sarki);
        Bitmap logo = Radyolar.logo(this, radyo.id);
        if (logo != null) b.putBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART, logo);
        oturum.setMetadata(b.build());
        ((NotificationManager) getSystemService(NOTIFICATION_SERVICE)).notify(1, bildirim(radyo.ad));
    }

    private void baglan() {
        birak();
        if (radyo == null) return;
        if (ses.requestAudioFocus(this, AudioManager.STREAM_MUSIC, AudioManager.AUDIOFOCUS_GAIN)
                != AudioManager.AUDIOFOCUS_REQUEST_GRANTED) {
            bildir(PlaybackState.STATE_PAUSED);
            return;
        }
        odakIcinDurdu = false;
        oturum.setActive(true);
        bildir(PlaybackState.STATE_BUFFERING);
        final ExoPlayer p = new ExoPlayer.Builder(this, new DefaultMediaSourceFactory(
                new DefaultHttpDataSource.Factory()
                        .setUserAgent("KaradenizLauncher/4 (Android TV)")
                        // Birçok radyo http'den https'ye ya da tersine yönlendiriyor
                        .setAllowCrossProtocolRedirects(true)
                        .setConnectTimeoutMs(8000)
                        .setReadTimeoutMs(10000))).build();
        calar = p;
        p.setWakeMode(C.WAKE_MODE_NETWORK);
        p.addListener(new Player.Listener() {
            @Override
            public void onPlaybackStateChanged(int d) {
                if (calar != p) return;
                if (d == Player.STATE_READY) {
                    handler.removeCallbacks(baglanamadi);
                    if (!caldi) Radyolar.sec(prefs, radyo);
                    caldi = true;
                    deneme = 0;
                    bildir(PlaybackState.STATE_PLAYING);
                } else if (d == Player.STATE_BUFFERING) {
                    bildir(PlaybackState.STATE_BUFFERING);
                    handler.removeCallbacks(baglanamadi);
                    handler.postDelayed(baglanamadi, BAGLANMA_MS);
                } else if (d == Player.STATE_ENDED) {
                    // Canlı yayın bitmez; "bitti" bağlantının koptuğu anlamına gelir
                    handler.post(baglanamadi);
                }
            }

            @Override
            public void onPlayerError(PlaybackException e) {
                Log.w(KANAL, radyo.ad + " " + radyo.adresler.get(adres) + ": " + e.getErrorCodeName());
                if (calar == p) handler.post(baglanamadi);
            }

            @Override
            public void onMetadata(Metadata m) {
                for (int i = 0; i < m.length(); i++) {
                    if (!(m.get(i) instanceof IcyInfo) || calar != p) continue;
                    String ad = ((IcyInfo) m.get(i)).title;
                    ad = ad == null ? "" : ad.trim();
                    sarki = ad.length() < 3 ? null : ad;
                    tanit();
                }
            }
        });
        String url = radyo.adresler.get(adres);
        MediaItem.Builder parca = new MediaItem.Builder().setUri(url);
        if (url.toLowerCase(Locale.ROOT).contains("m3u8")) parca.setMimeType(MimeTypes.APPLICATION_M3U8);
        p.setMediaItem(parca.build());
        p.setPlayWhenReady(true);
        p.prepare();
        handler.postDelayed(baglanamadi, BAGLANMA_MS);
    }

    /** Sıradaki adresi dener; hepsi denendiyse radyoyu kapatır. */
    private void koptu() {
        birak();
        boolean tekrar = caldi ? ++deneme < EN_COK_DENEME : adres + 1 < radyo.adresler.size();
        if (tekrar) {
            if (!caldi || deneme > 1) adres = (adres + 1) % radyo.adresler.size();
            bildir(PlaybackState.STATE_BUFFERING);
            handler.postDelayed(yenidenBaglan, caldi ? 1500 : 100);
            return;
        }
        Toast.makeText(this, radyo.ad + " çalmadı. Başka bir radyo seç", Toast.LENGTH_LONG).show();
        durum = Durum.CALMADI;
        stopSelf();
    }

    private void duraklat() {
        birak();
        bildir(PlaybackState.STATE_PAUSED);
        handler.postDelayed(kapan, BOSTA_MS);
    }

    /** Bağlantıyı kapatır. Canlı yayın bekletilmez, devam edince yeniden bağlanılır. */
    private void birak() {
        handler.removeCallbacks(baglanamadi);
        handler.removeCallbacks(yenidenBaglan);
        handler.removeCallbacks(kapan);
        if (calar != null) calar.release();
        calar = null;
    }

    private void bildir(int d) {
        durum = d == PlaybackState.STATE_PLAYING ? Durum.CALIYOR
                : d == PlaybackState.STATE_PAUSED ? Durum.DURAKLADI : Durum.BAGLANIYOR;
        oturum.setPlaybackState(new PlaybackState.Builder()
                .setActions(PlaybackState.ACTION_PLAY | PlaybackState.ACTION_PAUSE | PlaybackState.ACTION_PLAY_PAUSE
                        | PlaybackState.ACTION_STOP)
                .setState(d, PlaybackState.PLAYBACK_POSITION_UNKNOWN, 1f, SystemClock.elapsedRealtime()).build());
    }

    @Override
    public void onAudioFocusChange(int ne) {
        if (ne == AudioManager.AUDIOFOCUS_LOSS) {
            // Başka uygulama ses açtı
            stopSelf();
        } else if (ne == AudioManager.AUDIOFOCUS_LOSS_TRANSIENT) {
            if (calar == null) return;
            duraklat();
            odakIcinDurdu = true;
        } else if (ne == AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK) {
            if (calar != null) calar.setVolume(0.3f);
        } else if (ne == AudioManager.AUDIOFOCUS_GAIN) {
            if (calar != null) calar.setVolume(1f);
            else if (odakIcinDurdu) baglan();
        }
    }

    private Notification bildirim(String ad) {
        Notification.Builder b;
        if (Build.VERSION.SDK_INT >= 26) {
            ((NotificationManager) getSystemService(NOTIFICATION_SERVICE)).createNotificationChannel(
                    new NotificationChannel(KANAL, "Radyo", NotificationManager.IMPORTANCE_LOW));
            b = new Notification.Builder(this, KANAL);
        } else {
            b = new Notification.Builder(this);
        }
        return b.setSmallIcon(R.drawable.ios_radyo).setContentTitle(ad).setContentText("Canlı radyo").setOngoing(true)
                .setContentIntent(PendingIntent.getActivity(this, 0, new Intent(this, MainActivity.class),
                        Build.VERSION.SDK_INT >= 23 ? PendingIntent.FLAG_IMMUTABLE : 0))
                .setStyle(new Notification.MediaStyle().setMediaSession(oturum.getSessionToken())).build();
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        birak();
        jeton = null;
        if (durum != Durum.CALMADI) durum = Durum.KAPALI;
        radyo = null;
        unregisterReceiver(ekran);
        ses.abandonAudioFocus(this);
        oturum.setActive(false);
        oturum.release();
        oturum = null;
    }
}
