/*
 * Karadeniz Launcher — telefondan fotoğraf alma
 * QR paneli açıkken ev ağında küçük bir sayfa sunar; panel kapanınca durur.
 * Adresteki rastgele anahtarı bilmeyen istekler geri çevrilir.
 * Mehmet Karadeniz, 2026-2027
 */
package com.karadeniz.sadeev;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.net.ConnectivityManager;
import android.net.LinkAddress;
import android.net.LinkProperties;
import android.net.wifi.WifiManager;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.WriterException;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;

import java.io.BufferedInputStream;
import java.io.ByteArrayOutputStream;
import java.io.FilterInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.net.ServerSocket;
import java.net.Socket;
import java.security.SecureRandom;
import java.util.Collections;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;

final class TelefondanAl {

    interface Dinleyici {
        /** Ana iş parçacığında çağrılır. */
        void geldi();

        /** Telefon sayfayı açtı. */
        void baglandi();
    }

    private final Context c;
    private final Dinleyici dinleyici;
    private final Handler ana = new Handler(Looper.getMainLooper());
    private final ExecutorService isci = Executors.newFixedThreadPool(4);
    private final String anahtar = String.format(Locale.US, "%08x", new SecureRandom().nextInt());
    private final ServerSocket kapi;
    private final String adres;
    private final WifiManager.WifiLock uyanik;
    private final WifiManager.MulticastLock yayin;
    private volatile boolean kapali;

    TelefondanAl(Context c, Dinleyici d) throws IOException {
        this.c = c.getApplicationContext();
        this.dinleyici = d;
        InetAddress ip = evAgi(this.c);
        if (ip == null) throw new IOException("ağ yok");
        kapi = new ServerSocket(0, 8, ip);
        adres = "http://" + ip.getHostAddress() + ":" + kapi.getLocalPort() + "/" + anahtar;
        // Wi-Fi güç tasarrufundayken TV, telefonun adres sorgularını kaçırıp ulaşılamaz görünebilir
        WifiManager w = (WifiManager) this.c.getSystemService(Context.WIFI_SERVICE);
        uyanik = w == null ? null : w.createWifiLock(WifiManager.WIFI_MODE_FULL_HIGH_PERF, "telefondan-al");
        yayin = w == null ? null : w.createMulticastLock("telefondan-al");
        if (uyanik != null) uyanik.acquire();
        if (yayin != null) yayin.acquire();
        new Thread(this::dinle, "telefondan-al").start();
        new Thread(() -> tanit(ip), "telefondan-tanit").start();
    }

    String adres() {
        return adres;
    }

    void kapat() {
        kapali = true;
        if (uyanik != null && uyanik.isHeld()) uyanik.release();
        if (yayin != null && yayin.isHeld()) yayin.release();
        try {
            kapi.close();
        } catch (IOException ignored) {
        }
        isci.shutdown();
    }

    Bitmap qr(int boy) throws WriterException {
        BitMatrix m = new QRCodeWriter().encode(adres, BarcodeFormat.QR_CODE, boy, boy,
                Collections.singletonMap(EncodeHintType.MARGIN, 2));
        int[] p = new int[boy * boy];
        for (int y = 0; y < boy; y++)
            for (int x = 0; x < boy; x++) p[y * boy + x] = m.get(x, y) ? Color.BLACK : Color.WHITE;
        return Bitmap.createBitmap(p, boy, boy, Bitmap.Config.RGB_565);
    }

    private void dinle() {
        while (!kapali) {
            try {
                Socket s = kapi.accept();
                isci.execute(() -> yanitla(s));
            } catch (IOException | RejectedExecutionException e) {
                return;
            }
        }
    }

    private void yanitla(Socket s) {
        try (Socket soket = s) {
            soket.setSoTimeout(20000);
            InputStream g = new BufferedInputStream(soket.getInputStream());
            OutputStream o = soket.getOutputStream();
            String[] satirlar = baslik(g).split("\r\n");
            String[] istek = satirlar[0].split(" ");
            if (istek.length < 2) return;
            long boy = -1;
            for (String h : satirlar) {
                if (h.toLowerCase(Locale.US).startsWith("content-length:")) {
                    boy = Long.parseLong(h.substring(15).trim());
                }
            }
            if (istek[0].equals("GET") && istek[1].equals("/" + anahtar)) {
                ana.post(() -> {
                    if (!kapali) dinleyici.baglandi();
                });
                gonder(o, "200 OK", "text/html; charset=utf-8", sayfa());
            } else if (istek[0].equals("POST") && istek[1].equals("/" + anahtar + "/yukle") && boy > 0) {
                try {
                    Fotograflar.ekle(c, new Sinirli(g, boy));
                    ana.post(() -> {
                        if (!kapali) dinleyici.geldi();
                    });
                    gonder(o, "200 OK", "text/plain; charset=utf-8", "tamam".getBytes("UTF-8"));
                } catch (IOException e) {
                    String m = e.getMessage() == null ? "Alınamadı" : e.getMessage();
                    gonder(o, "400 Bad Request", "text/plain; charset=utf-8", m.getBytes("UTF-8"));
                }
            } else {
                gonder(o, "404 Not Found", "text/plain; charset=utf-8", "Bulunamadı".getBytes("UTF-8"));
            }
        } catch (IOException | RuntimeException ignored) {
            // Bağlantı koptu ya da istek bozuk: telefon yeniden dener
        }
    }

    /**
     * Bazı modemlerde telefonun "bu adres kimde?" sorusu TV'ye ulaşmaz ve sayfa açılmaz.
     * Panel açıkken TV ev ağındaki adreslere boş birer paket yollar; telefon TV'yi böyle tanır.
     */
    private void tanit(InetAddress ip) {
        byte[] a = ip.getAddress();
        try (DatagramSocket s = new DatagramSocket(0, ip)) {
            while (!kapali) {
                for (int i = 1; i < 255 && !kapali; i++) {
                    if (i == (ip.getAddress()[3] & 0xFF)) continue;
                    a[3] = (byte) i;
                    try {
                        s.send(new DatagramPacket(new byte[0], 0, InetAddress.getByAddress(a), 9));
                    } catch (IOException ignored) {
                        // O adreste cihaz yok
                    }
                    Thread.sleep(4);
                }
                Thread.sleep(3000);
            }
        } catch (IOException | InterruptedException ignored) {
        }
    }

    private static String baslik(InputStream g) throws IOException {
        ByteArrayOutputStream o = new ByteArrayOutputStream();
        int son = 0, b;
        while ((b = g.read()) >= 0) {
            o.write(b);
            son = (son << 8) | b;
            if (son == 0x0D0A0D0A) return o.toString("UTF-8");
            if (o.size() > 16384) break;
        }
        throw new IOException("başlık eksik");
    }

    private static void gonder(OutputStream o, String durum, String tur, byte[] govde) throws IOException {
        o.write(("HTTP/1.1 " + durum + "\r\nContent-Type: " + tur + "\r\nContent-Length: " + govde.length
                + "\r\nCache-Control: no-store\r\nConnection: close\r\n\r\n").getBytes("UTF-8"));
        o.write(govde);
        o.flush();
    }

    private byte[] sayfa() throws IOException {
        try (InputStream g = c.getResources().openRawResource(R.raw.gonder)) {
            ByteArrayOutputStream o = new ByteArrayOutputStream();
            byte[] t = new byte[8192];
            int n;
            while ((n = g.read(t)) > 0) o.write(t, 0, n);
            return o.toByteArray();
        }
    }

    /** TV'nin internete çıktığı ağın adresi; Wi-Fi Direct gibi yan ağların adresi telefona verilmesin. */
    private static InetAddress evAgi(Context c) throws IOException {
        ConnectivityManager m = (ConnectivityManager) c.getSystemService(Context.CONNECTIVITY_SERVICE);
        if (m != null && Build.VERSION.SDK_INT >= 23) {
            LinkProperties p = m.getLinkProperties(m.getActiveNetwork());
            if (p != null) {
                for (LinkAddress l : p.getLinkAddresses()) {
                    InetAddress a = l.getAddress();
                    if (a instanceof Inet4Address && a.isSiteLocalAddress() && evdeMi(a)) return a;
                }
            }
        }
        for (NetworkInterface n : Collections.list(NetworkInterface.getNetworkInterfaces())) {
            if (!n.isUp() || n.isLoopback() || n.isPointToPoint()) continue;
            for (InetAddress a : Collections.list(n.getInetAddresses())) {
                if (a instanceof Inet4Address && a.isSiteLocalAddress()) return a;
            }
        }
        return null;
    }

    /** VPN açıksa etkin ağ odur; onun adresine telefon ulaşamaz. */
    private static boolean evdeMi(InetAddress a) throws IOException {
        NetworkInterface n = NetworkInterface.getByInetAddress(a);
        return n != null && !n.isPointToPoint();
    }

    /** İstek gövdesinin sonunda biter; yarım kalan gövdeyi hata sayar. */
    private static final class Sinirli extends FilterInputStream {
        private long kalan;

        Sinirli(InputStream g, long boy) {
            super(g);
            kalan = boy;
        }

        @Override
        public int read(byte[] t, int bas, int n) throws IOException {
            if (kalan <= 0) return -1;
            int okunan = in.read(t, bas, (int) Math.min(n, kalan));
            if (okunan < 0) throw new IOException("Gönderim yarım kaldı");
            kalan -= okunan;
            return okunan;
        }
    }
}
