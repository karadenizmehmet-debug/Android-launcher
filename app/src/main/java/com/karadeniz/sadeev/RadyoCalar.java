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
import android.media.AudioAttributes;
import android.media.AudioManager;
import android.media.MediaMetadata;
import android.media.MediaPlayer;
import android.media.session.MediaSession;
import android.media.session.PlaybackState;
import android.net.wifi.WifiManager;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.PowerManager;
import android.os.SystemClock;
import android.widget.Toast;

import java.io.IOException;
import java.util.List;

/** Medya oturumu açtığı için çalan radyo, diğer müzikler gibi ana ekrandaki kartta görünür. */
public class RadyoCalar extends Service implements AudioManager.OnAudioFocusChangeListener {

    private static final String KANAL = "radyo";
    private static final String KIMLIK = "id";
    private static final int BAGLANMA_MS = 20000;
    private static final int EN_COK_DENEME = 3;
    /** Duraklatılıp unutulan radyo bellekte kalmasın */
    private static final int BOSTA_MS = 10 * 60000;

    /** Açık radyo (duraklatılmış olabilir); yoksa null */
    static volatile String acik;
    static volatile boolean caliyor;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private SharedPreferences prefs;
    private AudioManager ses;
    private MediaSession oturum;
    private MediaPlayer calar;
    private WifiManager.WifiLock wifi;
    private Radyolar.Istasyon radyo;
    private int deneme;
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

    static void cal(Context c, String id) {
        Intent i = new Intent(c, RadyoCalar.class).putExtra(KIMLIK, id);
        if (Build.VERSION.SDK_INT >= 26) c.startForegroundService(i);
        else c.startService(i);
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
        WifiManager w = (WifiManager) getApplicationContext().getSystemService(WIFI_SERVICE);
        if (w != null) {
            wifi = w.createWifiLock(WifiManager.WIFI_MODE_FULL_HIGH_PERF, KANAL);
            wifi.setReferenceCounted(false);
        }
        oturum = new MediaSession(this, KANAL);
        oturum.setFlags(MediaSession.FLAG_HANDLES_MEDIA_BUTTONS | MediaSession.FLAG_HANDLES_TRANSPORT_CONTROLS);
        oturum.setCallback(new MediaSession.Callback() {
            @Override
            public void onPlay() {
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

            @Override
            public void onSkipToNext() {
                gec(1);
            }

            @Override
            public void onSkipToPrevious() {
                gec(-1);
            }
        });
        registerReceiver(ekran, new IntentFilter(Intent.ACTION_SCREEN_OFF));
    }

    @Override
    public int onStartCommand(Intent i, int f, int no) {
        Radyolar.Istasyon r = i == null ? null : Radyolar.bul(prefs, i.getStringExtra(KIMLIK));
        // Sistem, hizmet her başlatıldığında bildirim ister
        startForeground(1, bildirim(r == null ? getString(R.string.app_name) : r.ad));
        if (r == null) stopSelf();
        else ac(r);
        return START_NOT_STICKY;
    }

    private void ac(Radyolar.Istasyon r) {
        radyo = r;
        acik = r.id;
        deneme = 0;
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
                .putString(MediaMetadata.METADATA_KEY_ARTIST, "Canlı radyo");
        Bitmap logo = Radyolar.logo(this, radyo.id);
        if (logo != null) b.putBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART, logo);
        oturum.setMetadata(b.build());
        ((NotificationManager) getSystemService(NOTIFICATION_SERVICE)).notify(1, bildirim(radyo.ad));
    }

    /** Ana ekrandaki sıraya göre önceki ya da sonraki radyo */
    private void gec(int adim) {
        List<String> l = MainActivity.radyoSirasi(prefs);
        if (l.isEmpty() || radyo == null) return;
        int yer = l.indexOf(radyo.id);
        Radyolar.Istasyon r = Radyolar.bul(prefs, l.get(((yer < 0 ? 0 : yer + adim) + l.size()) % l.size()));
        if (r != null && l.size() > 1) ac(r);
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
        final MediaPlayer m = new MediaPlayer();
        calar = m;
        m.setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build());
        m.setWakeMode(this, PowerManager.PARTIAL_WAKE_LOCK);
        if (wifi != null) wifi.acquire();
        m.setOnPreparedListener(x -> {
            if (calar != m) return;
            handler.removeCallbacks(baglanamadi);
            deneme = 0;
            m.start();
            bildir(PlaybackState.STATE_PLAYING);
        });
        m.setOnErrorListener((x, ne, ek) -> {
            if (calar == m) koptu();
            return true;
        });
        // Canlı yayın bitmez; "bitti" bağlantının koptuğu anlamına gelir
        m.setOnCompletionListener(x -> {
            if (calar == m) koptu();
        });
        handler.postDelayed(baglanamadi, BAGLANMA_MS);
        try {
            m.setDataSource(radyo.url);
            m.prepareAsync();
        } catch (IOException | IllegalArgumentException | SecurityException | IllegalStateException e) {
            handler.post(baglanamadi);
        }
    }

    private void koptu() {
        birak();
        if (++deneme < EN_COK_DENEME) {
            bildir(PlaybackState.STATE_BUFFERING);
            handler.postDelayed(yenidenBaglan, 1500);
            return;
        }
        Toast.makeText(this, radyo.ad + " çalmadı. Yayın şu an kapalı olabilir", Toast.LENGTH_LONG).show();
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
        if (wifi != null && wifi.isHeld()) wifi.release();
        if (calar != null) calar.release();
        calar = null;
    }

    private void bildir(int durum) {
        caliyor = durum != PlaybackState.STATE_PAUSED;
        oturum.setPlaybackState(new PlaybackState.Builder()
                .setActions(PlaybackState.ACTION_PLAY | PlaybackState.ACTION_PAUSE | PlaybackState.ACTION_PLAY_PAUSE
                        | PlaybackState.ACTION_STOP | PlaybackState.ACTION_SKIP_TO_NEXT
                        | PlaybackState.ACTION_SKIP_TO_PREVIOUS)
                .setState(durum, PlaybackState.PLAYBACK_POSITION_UNKNOWN, 1f, SystemClock.elapsedRealtime()).build());
    }

    @Override
    public void onAudioFocusChange(int ne) {
        if (ne == AudioManager.AUDIOFOCUS_LOSS) {
            // Başka uygulama ses açtı
            stopSelf();
        } else if (ne == AudioManager.AUDIOFOCUS_LOSS_TRANSIENT) {
            if (!caliyor) return;
            duraklat();
            odakIcinDurdu = true;
        } else if (ne == AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK) {
            if (calar != null) calar.setVolume(0.3f, 0.3f);
        } else if (ne == AudioManager.AUDIOFOCUS_GAIN) {
            if (calar != null) calar.setVolume(1f, 1f);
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
        acik = null;
        caliyor = false;
        radyo = null;
        unregisterReceiver(ekran);
        ses.abandonAudioFocus(this);
        oturum.setActive(false);
        oturum.release();
        oturum = null;
    }
}
