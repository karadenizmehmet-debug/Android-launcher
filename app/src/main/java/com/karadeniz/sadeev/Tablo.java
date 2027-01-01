package com.karadeniz.sadeev;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapShader;
import android.graphics.BlurMaskFilter;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.view.View;

import java.util.Random;

/** Duvar kâğıdını duvara asılmış çerçeveli bir resim gibi çizer. Duvar, çerçeve ve gölge görsel dosyası olmadan boyanır. */
final class Tablo extends View {

    static final String[] CERCEVE = {"Çerçevesiz", "İnce siyah", "Ceviz", "Altın", "Beyaz"};

    /** Duvar, çerçeve ve içindeki resim. Çerçevesizde zemin yoktur, resim ekranı doldurur. */
    static final class Sahne {
        final Bitmap zemin;
        final Bitmap resim;
        final RectF yer;

        Sahne(Bitmap zemin, Bitmap resim, RectF yer) {
            this.zemin = zemin;
            this.resim = resim;
            this.yer = yer;
        }
    }

    private final Paint paint = new Paint(Paint.FILTER_BITMAP_FLAG | Paint.ANTI_ALIAS_FLAG);
    private final Paint shade = new Paint();
    private Sahne sahne;
    private Sahne eski;
    private float gecis = 1f;
    private ValueAnimator anim;

    Tablo(Context c) {
        super(c);
    }

    /** Yeni sahne eskisinin üstünde yavaşça belirir. */
    void koy(Sahne s) {
        if (anim != null) anim.cancel();
        eski = sahne;
        sahne = s;
        gecis = 1f;
        invalidate();
        if (eski == null) return;
        gecis = 0f;
        anim = ValueAnimator.ofFloat(0f, 1f);
        anim.setDuration(1200);
        anim.addUpdateListener(v -> {
            gecis = (float) v.getAnimatedValue();
            if (gecis == 1f) eski = null;
            invalidate();
        });
        anim.start();
    }

    @Override
    protected void onDraw(Canvas c) {
        if (sahne == null) return;
        if (eski == null) {
            ciz(c, sahne);
            return;
        }
        ciz(c, eski);
        int kat = c.saveLayerAlpha(0, 0, getWidth(), getHeight(), Math.round(gecis * 255));
        ciz(c, sahne);
        c.restoreToCount(kat);
    }

    private void ciz(Canvas c, Sahne s) {
        if (s.zemin != null) c.drawBitmap(s.zemin, 0, 0, null);
        RectF r = s.yer;
        c.drawBitmap(s.resim, null, r, paint);
        if (s.zemin == null) return;
        // Resim çerçevenin biraz içinde durur: üst ve sol kenarına gölge düşer
        float d = getHeight() * 0.014f;
        shade.setShader(new LinearGradient(0, r.top, 0, r.top + d, 0x78000000, 0, Shader.TileMode.CLAMP));
        c.drawRect(r.left, r.top, r.right, r.top + d, shade);
        shade.setShader(new LinearGradient(r.left, 0, r.left + d * 0.7f, 0, 0x50000000, 0, Shader.TileMode.CLAMP));
        c.drawRect(r.left, r.top, r.left + d * 0.7f, r.bottom, shade);
    }

    /** Ağır iş burada; arka planda çağrılır. Çerçeve resmin kendi oranına göre kurulur. */
    static Sahne boya(int tur, Bitmap resim, int w, int h) {
        if (tur <= 0 || tur >= CERCEVE.length) return new Sahne(null, resim, new RectF(0, 0, w, h));
        int[] duvar = {0, 0xFFB9B6B0, 0xFF8E9A8C, 0xFF2F4A45, 0xFF7F93A3};
        float[] kalin = {0, 0.022f, 0.05f, 0.075f, 0.04f};
        float[] paspartu = {0, 0.085f, 0.065f, 0.012f, 0.07f};
        int[] kagit = {0, 0xFFF4F2ED, 0xFFEFE8D8, 0xFF5E4517, 0xFFF7F6F3};
        // Köşe boyunca dıştan içe renkler: pervazın kabartması
        int[][] profil = {null,
                {0xFF2C2C2E, 0xFF161617, 0xFF0D0D0E, 0xFF232325},
                {0xFF6E4A30, 0xFF7C5436, 0xFF5B3A24, 0xFF432917, 0xFF6A462D},
                {0xFF8A6423, 0xFFE9C873, 0xFFB98A35, 0xFF74521A, 0xFFC89A45, 0xFFF3DB94, 0xFF8F6926},
                {0xFFFFFFFF, 0xFFF1F0EC, 0xFFE2E0DA, 0xFFF6F5F1}};

        float f = kalin[tur] * h, m = paspartu[tur] * h;
        float oran = resim.getWidth() / (float) resim.getHeight();
        // Dikey resim biraz daha uzun durur; çok yatık olan ekranın dışına taşmaz
        float ih = h * (tur == 3 ? 0.62f : 0.6f) * (oran < 1.1f ? 1.06f : 1f), iw = ih * oran;
        if (iw > w * 0.68f) {
            iw = w * 0.68f;
            ih = iw / oran;
        }
        float cx = w / 2f, cy = h * 0.485f;
        RectF ic = new RectF(cx - iw / 2, cy - ih / 2, cx + iw / 2, cy + ih / 2);
        RectF pas = new RectF(ic.left - m, ic.top - m, ic.right + m, ic.bottom + m);
        RectF dis = new RectF(pas.left - f, pas.top - f, pas.right + f, pas.bottom + f);

        Bitmap out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(out);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.DITHER_FLAG);
        c.drawColor(duvar[tur]);
        siva(c, p, w, h);
        // Yukarıdan vuran ışık
        p.setShader(new RadialGradient(cx, h * 0.12f, w * 0.62f, new int[]{0x38FFFFFF, 0x00FFFFFF, 0x66000000},
                new float[]{0f, 0.45f, 1f}, Shader.TileMode.CLAMP));
        c.drawRect(0, 0, w, h, p);
        p.setShader(null);

        // Duvara düşen gölge: biri geniş ve yumuşak, biri çerçevenin dibinde
        p.setColor(0x78000000);
        p.setMaskFilter(new BlurMaskFilter(h * 0.035f, BlurMaskFilter.Blur.NORMAL));
        c.drawRect(dis.left + h * 0.008f, dis.top + h * 0.035f, dis.right + h * 0.012f, dis.bottom + h * 0.04f, p);
        p.setColor(0x8C000000);
        p.setMaskFilter(new BlurMaskFilter(h * 0.008f, BlurMaskFilter.Blur.NORMAL));
        c.drawRect(dis.left + 1, dis.top + h * 0.008f, dis.right + h * 0.003f, dis.bottom + h * 0.009f, p);
        p.setMaskFilter(null);

        p.setColor(kagit[tur]);
        c.drawRect(pas, p);
        pervaz(c, p, dis, f, profil[tur], tur == 2);

        // Pervazın paspartuya düşen gölgesi
        float g = Math.min(m, h * 0.018f);
        p.setColor(Color.BLACK);
        p.setShader(new LinearGradient(0, pas.top, 0, pas.top + g, 0x55000000, 0, Shader.TileMode.CLAMP));
        c.drawRect(pas.left, pas.top, pas.right, pas.top + g, p);
        p.setShader(new LinearGradient(pas.left, 0, pas.left + g * 0.7f, 0, 0x38000000, 0, Shader.TileMode.CLAMP));
        c.drawRect(pas.left, pas.top, pas.left + g * 0.7f, pas.bottom, p);
        p.setShader(null);

        // Paspartunun eğik kesilmiş kenarı
        if (tur != 3) {
            float k = h * 0.0035f;
            p.setColor(0xFFC9C4B8);
            c.drawRect(ic.left - k, ic.top - k, ic.right + k, ic.bottom + k, p);
            p.setColor(Color.WHITE);
            c.drawRect(ic.left, ic.top, ic.right + k, ic.bottom + k, p);
        }
        return new Sahne(out, resim, ic);
    }

    /** Dört kenar köşede 45 derece birleşir; ışık üstten geldiği için her kenarın tonu ayrıdır. */
    private static void pervaz(Canvas c, Paint p, RectF d, float f, int[] renk, boolean damar) {
        float[][] kose = {{d.left, d.top}, {d.right, d.top}, {d.right, d.bottom}, {d.left, d.bottom}};
        float[][] icKose = {{d.left + f, d.top + f}, {d.right - f, d.top + f}, {d.right - f, d.bottom - f}, {d.left + f, d.bottom - f}};
        float[][] yon = {{d.left, d.top, d.left, d.top + f}, {d.right, d.top, d.right - f, d.top},
                {d.left, d.bottom, d.left, d.bottom - f}, {d.left, d.top, d.left + f, d.top}};
        int[] ton = {0x1CFFFFFF, 0x22000000, 0x3C000000, 0x08FFFFFF};
        Random rnd = new Random(7);
        for (int i = 0; i < 4; i++) {
            int j = (i + 1) % 4;
            Path yol = new Path();
            yol.moveTo(kose[i][0], kose[i][1]);
            yol.lineTo(kose[j][0], kose[j][1]);
            yol.lineTo(icKose[j][0], icKose[j][1]);
            yol.lineTo(icKose[i][0], icKose[i][1]);
            yol.close();
            c.save();
            c.clipPath(yol);
            p.setColor(Color.BLACK);
            p.setShader(new LinearGradient(yon[i][0], yon[i][1], yon[i][2], yon[i][3], renk, null, Shader.TileMode.CLAMP));
            c.drawRect(d, p);
            p.setShader(null);
            if (damar) damarlar(c, p, d, f, i, rnd);
            p.setColor(ton[i]);
            c.drawRect(d, p);
            c.restore();
            // Birleşim çizgisi
            p.setColor(0x46000000);
            p.setStrokeWidth(Math.max(1f, f * 0.03f));
            c.drawLine(kose[i][0], kose[i][1], icKose[i][0], icKose[i][1], p);
        }
    }

    private static void damarlar(Canvas c, Paint p, RectF d, float f, int kenar, Random rnd) {
        p.setStyle(Paint.Style.STROKE);
        boolean yatay = kenar % 2 == 0;
        float bas = yatay ? d.left : d.top, son = yatay ? d.right : d.bottom;
        float en = kenar == 0 ? d.top : kenar == 1 ? d.right - f : kenar == 2 ? d.bottom - f : d.left;
        for (int n = 0; n < 90; n++) {
            float x = bas + rnd.nextFloat() * (son - bas) - f, boy = f * (3 + rnd.nextFloat() * 12);
            float y = en + rnd.nextFloat() * f, oynama = f * 0.12f * (rnd.nextFloat() - 0.5f);
            p.setStrokeWidth(0.6f + rnd.nextFloat() * f * 0.035f);
            p.setColor(rnd.nextInt(4) == 0 ? 0x1EFFD9AE : Color.argb(18 + rnd.nextInt(40), 30, 14, 4));
            Path yol = new Path();
            if (yatay) {
                yol.moveTo(x, y);
                yol.quadTo(x + boy / 2, y + oynama, x + boy, y);
            } else {
                yol.moveTo(y, x);
                yol.quadTo(y + oynama, x + boy / 2, y, x + boy);
            }
            c.drawPath(yol, p);
        }
        p.setStyle(Paint.Style.FILL);
    }

    /** Boyalı duvarın ince pütürü. */
    private static void siva(Canvas c, Paint p, int w, int h) {
        int n = 256;
        int[] px = new int[n * n];
        Random rnd = new Random(3);
        for (int i = 0; i < px.length; i++) {
            int v = rnd.nextInt(15) - 7;
            px[i] = v < 0 ? Color.argb(-v, 0, 0, 0) : Color.argb(v, 255, 255, 255);
        }
        Bitmap b = Bitmap.createBitmap(px, n, n, Bitmap.Config.ARGB_8888);
        p.setShader(new BitmapShader(b, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT));
        c.drawRect(new Rect(0, 0, w, h), p);
        p.setShader(null);
    }
}
