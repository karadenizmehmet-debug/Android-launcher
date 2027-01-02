package com.karadeniz.sadeev;

import android.animation.ValueAnimator;
import android.content.Context;
import android.content.res.Resources;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.view.View;

import java.util.Random;

/** Görseli çerçeveli bir tablo gibi gösterir. Çerçeve ekranın kenarına oturur, TV'nin kendisi tablo olur. */
final class Tablo extends View {

    /** Çerçeve görselleri araclar/cerceve altındaki betiklerle 3B modelden çizildi; içleri saydamdır, gölgeleri içindedir. */
    static final class Cerceve {
        final String ad;
        final int res;
        final int kucuk;
        /** Ekran yüksekliği 1080 iken pervazın eni */
        final int en;
        final int paspartu;

        Cerceve(String ad, int res, int kucuk, int en, int paspartu) {
            this.ad = ad;
            this.res = res;
            this.kucuk = kucuk;
            this.en = en;
            this.paspartu = paspartu;
        }
    }

    /** Sıra, kayıtlı ayarla eşleşir: yenisi sona eklenir. */
    static final Cerceve[] CERCEVE = {
            new Cerceve("Çerçevesiz", 0, 0, 0, 0xFF101010),
            new Cerceve("İnce siyah", R.drawable.cerceve_siyah, R.drawable.cercevek_siyah, 40, 0xFFF3F1EC),
            new Cerceve("Ceviz", R.drawable.cerceve_ceviz, R.drawable.cercevek_ceviz, 68, 0xFFEFE8D8),
            new Cerceve("Altın", R.drawable.cerceve_altin, R.drawable.cercevek_altin, 98, 0xFFE9DFC8),
            new Cerceve("Beyaz", R.drawable.cerceve_beyaz, R.drawable.cercevek_beyaz, 64, 0xFFF6F5F2),
            new Cerceve("Barok altın", R.drawable.cerceve_barok, R.drawable.cercevek_barok, 132, 0xFF2B433E),
            new Cerceve("Meşe", R.drawable.cerceve_mese, R.drawable.cercevek_mese, 56, 0xFFF5F2EA),
            new Cerceve("Maun", R.drawable.cerceve_maun, R.drawable.cercevek_maun, 80, 0xFFEDE4D0),
            new Cerceve("Antik gümüş", R.drawable.cerceve_gumus, R.drawable.cercevek_gumus, 92, 0xFFDAD8D2),
            new Cerceve("Eskitme beyaz", R.drawable.cerceve_eskitme, R.drawable.cercevek_eskitme, 84, 0xFFE8E4DA),
            new Cerceve("Siyah ve altın", R.drawable.cerceve_siyahaltin, R.drawable.cercevek_siyahaltin, 88, 0xFF262628),
            new Cerceve("Bronz", R.drawable.cerceve_bronz, R.drawable.cercevek_bronz, 36, 0xFFF1EDE4),
            new Cerceve("Hasır", R.drawable.cerceve_hasir, R.drawable.cercevek_hasir, 76, 0xFFF0E9DA),
    };

    private final Paint paint = new Paint();
    private Bitmap sahne;
    private Bitmap eski;
    private float gecis = 1f;
    private ValueAnimator anim;

    Tablo(Context c) {
        super(c);
    }

    /** Yeni tablo eskisinin üstünde yavaşça belirir. */
    void koy(Bitmap b, int sure) {
        if (anim != null) anim.cancel();
        eski = sahne;
        sahne = b;
        gecis = 1f;
        invalidate();
        if (eski == null) return;
        gecis = 0f;
        anim = ValueAnimator.ofFloat(0f, 1f);
        anim.setDuration(sure);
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
        if (eski != null) c.drawBitmap(eski, 0, 0, null);
        paint.setAlpha(eski == null ? 255 : Math.round(gecis * 255));
        c.drawBitmap(sahne, 0, 0, paint);
    }

    /**
     * Ağır iş burada; arka planda çağrılır. doldur açıkken resim çerçevenin içini kenarlardan kırpılarak doldurur,
     * kapalıyken kendi oranında, kesilmeden paspartunun ortasında durur.
     */
    static Bitmap boya(Resources r, int tur, Bitmap resim, boolean doldur, int w, int h) {
        Cerceve k = CERCEVE[tur];
        float f = k.en * h / 1080f;
        int rw = resim.getWidth(), rh = resim.getHeight();
        Bitmap out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(out);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.DITHER_FLAG | Paint.FILTER_BITMAP_FLAG);
        // Pervazın dudağı resmin kenarını biraz örter
        float dudak = k.res == 0 ? 0 : f - h * 0.004f;
        RectF ic = new RectF(dudak, dudak, w - dudak, h - dudak);
        if (doldur) {
            float yer = ic.width() / ic.height();
            Rect kesit = new Rect(0, 0, rw, rh);
            if (rw > rh * yer) {
                int cw = Math.round(rh * yer);
                kesit.left = (rw - cw) / 2;
                kesit.right = kesit.left + cw;
            } else {
                // Dikey resimde baş çoğu zaman üsttedir: alttan daha çok kırpılır
                int ch = Math.round(rw / yer);
                kesit.top = Math.round((rh - ch) * 0.35f);
                kesit.bottom = kesit.top + ch;
            }
            c.drawBitmap(resim, kesit, ic, p);
        } else {
            c.drawColor(k.paspartu);
            float m = k.res == 0 ? 0 : h * 0.065f;
            float dw = w - 2 * (f + m), dh = h - 2 * (f + m), olcek = Math.min(dw / rw, dh / rh);
            float iw = rw * olcek, ih = rh * olcek;
            RectF yer = new RectF((w - iw) / 2, (h - ih) / 2, (w + iw) / 2, (h + ih) / 2);
            if (k.res != 0) paspartu(c, p, yer, k.paspartu, w, h);
            c.drawBitmap(resim, null, yer, p);
            if (k.res != 0) golge(c, yer, h * 0.011f);
        }
        if (k.res != 0) {
            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inScaled = false;
            Bitmap pervaz = BitmapFactory.decodeResource(r, k.res, o);
            if (pervaz != null) {
                c.drawBitmap(pervaz, null, new RectF(0, 0, w, h), p);
                pervaz.recycle();
            }
        }
        return out;
    }

    /** Karton dokusu ve resmin çevresinde 45 derece kesilmiş beyaz kenar. */
    private static void paspartu(Canvas c, Paint p, RectF y, int renk, int w, int h) {
        int n = 256;
        int[] px = new int[n * n];
        Random rnd = new Random(3);
        for (int i = 0; i < px.length; i++) {
            int v = rnd.nextInt(13) - 6;
            px[i] = v < 0 ? Color.argb(-v, 0, 0, 0) : Color.argb(v, 255, 255, 255);
        }
        Paint doku = new Paint();
        doku.setShader(new BitmapShader(Bitmap.createBitmap(px, n, n, Bitmap.Config.ARGB_8888),
                Shader.TileMode.REPEAT, Shader.TileMode.REPEAT));
        c.drawRect(0, 0, w, h, doku);
        float k = Math.max(2f, h * 0.0042f);
        p.setColor(0xFFD3CEC3);
        c.drawRect(y.left - k, y.top - k, y.right + k, y.bottom + k, p);
        p.setColor(Color.WHITE);
        c.drawRect(y.left, y.top, y.right + k, y.bottom + k, p);
        p.setColor(Color.BLACK);
    }

    /** Resim kartonun altındadır: üst ve sol kenarına gölge düşer. */
    private static void golge(Canvas c, RectF y, float d) {
        Paint p = new Paint();
        p.setShader(new LinearGradient(0, y.top, 0, y.top + d, 0x66000000, 0, Shader.TileMode.CLAMP));
        c.drawRect(y.left, y.top, y.right, y.top + d, p);
        p.setShader(new LinearGradient(y.left, 0, y.left + d * 0.7f, 0, 0x44000000, 0, Shader.TileMode.CLAMP));
        c.drawRect(y.left, y.top, y.left + d * 0.7f, y.bottom, p);
    }
}
