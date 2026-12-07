package com.kameri.app.util;

import android.graphics.Bitmap;
import android.graphics.BlurMaskFilter;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorMatrix;
import android.graphics.ColorMatrixColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.Shader;

import java.util.Random;

public class BugunkuHalMotoru {

    public static Bitmap yerelEfektUygula(Bitmap orijinal, String kategori, boolean geceMi) {
        if (orijinal == null) return null;

        int genislik = orijinal.getWidth();
        int yukseklik = orijinal.getHeight();
        String kat = kategori != null ? kategori : "";

        // 1. Karli havada yumusak gecisli kar ortusu uygula
        Bitmap islenecek = kat.contains("Kar")
                ? yumusakKarKapla(orijinal)
                : orijinal;

        Bitmap sonuc = Bitmap.createBitmap(genislik, yukseklik, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(sonuc);

        // 2. Hava ve gece/gunduz pozlamasini uygula
        Paint renkPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        renkPaint.setColorFilter(new ColorMatrixColorFilter(renkMatrisiGetir(kat, geceMi)));
        canvas.drawBitmap(islenecek, 0, 0, renkPaint);

        // 3. Eger geceyse temiz gece gokyuzu ve vignette ekle (rastgele nokta yok)
        if (geceMi || kat.contains("Gece")) {
            geceAtmosferiCiz(canvas, genislik, yukseklik);
        }

        // 4. Kategoriye gore dogal hava katmani ciz
        if (kat.contains("Kar")) {
            karEfektiCiz(canvas, genislik, yukseklik, geceMi);
        } else if (kat.contains("Yağmur")) {
            yagmurEfektiCiz(canvas, genislik, yukseklik);
        } else if (kat.contains("Güneş") && !geceMi) {
            gunesEfektiCiz(canvas, genislik, yukseklik);
        } else if (!geceMi) {
            sonbaharEfektiCiz(canvas, genislik, yukseklik);
        }

        return sonuc;
    }

    private static Bitmap yumusakKarKapla(Bitmap kaynak) {
        int w = kaynak.getWidth();
        int h = kaynak.getHeight();
        int[] pikseller = new int[w * h];
        kaynak.getPixels(pikseller, 0, w, 0, 0, w, h);

        for (int y = 0; y < h; y++) {
            float yukseklikOrani = (float) y / h;

            for (int x = 0; x < w; x++) {
                int idx = y * w + x;
                int c = pikseller[idx];
                int a = (c >> 24) & 0xFF;
                int r = (c >> 16) & 0xFF;
                int g = (c >> 8) & 0xFF;
                int b = c & 0xFF;

                // Sert kesim yerine yesillik derecesine gore yumusak kar orani hesapla
                float yesilFarki = Math.max(0f, g - Math.max(r, b));
                float karOrani = Math.min(0.68f, (yesilFarki / 45f) * 0.65f);

                // Alt bolgelerde (zemin/dag) hafif genel kiragi/kar tonu ekle
                if (yukseklikOrani > 0.35f) {
                    int parlaklik = (r + g + b) / 3;
                    if (parlaklik > 45 && parlaklik < 210) {
                        float zeminKatki = (yukseklikOrani - 0.35f) * 0.40f;
                        karOrani = Math.min(0.72f, Math.max(karOrani, zeminKatki));
                    }
                }

                if (karOrani > 0.02f) {
                    int yeniR = (int) (r + (235 - r) * karOrani);
                    int yeniG = (int) (g + (241 - g) * karOrani);
                    int yeniB = (int) (b + (248 - b) * karOrani);
                    pikseller[idx] = (a << 24) | (yeniR << 16) | (yeniG << 8) | yeniB;
                }
            }
        }

        Bitmap karli = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        karli.setPixels(pikseller, 0, w, 0, 0, w, h);
        return karli;
    }

    private static ColorMatrix renkMatrisiGetir(String kat, boolean geceMi) {
        ColorMatrix cm = new ColorMatrix();

        if (kat.contains("Kar")) {
            cm.setSaturation(0.40f);
            cm.postConcat(new ColorMatrix(new float[]{
                    0.94f, 0, 0, 0, 8,
                    0, 0.98f, 0, 0, 12,
                    0, 0, 1.08f, 0, 18,
                    0, 0, 0, 1, 0
            }));
        } else if (kat.contains("Yağmur")) {
            cm.setSaturation(0.55f);
            cm.postConcat(new ColorMatrix(new float[]{
                    0.82f, 0, 0, 0, -5,
                    0, 0.86f, 0, 0, -2,
                    0, 0, 0.96f, 0, 8,
                    0, 0, 0, 1, 0
            }));
        } else if (kat.contains("Güneş") && !geceMi) {
            cm.setSaturation(1.20f);
            cm.postConcat(new ColorMatrix(new float[]{
                    1.08f, 0, 0, 0, 10,
                    0, 1.03f, 0, 0, 5,
                    0, 0, 0.92f, 0, -5,
                    0, 0, 0, 1, 0
            }));
        } else {
            cm.setSaturation(0.85f);
        }

        // Temiz gece pozlamasi
        if (geceMi || kat.contains("Gece")) {
            cm.postConcat(new ColorMatrix(new float[]{
                    0.26f, 0, 0, 0, -14,
                    0, 0.29f, 0, 0, -10,
                    0, 0, 0.42f, 0, -2,
                    0, 0, 0, 1, 0
            }));
        }

        return cm;
    }

    private static void geceAtmosferiCiz(Canvas canvas, int w, int h) {
        // Ust kisimda (gokyuzu) derin gece karartmasi
        Paint gokyuzu = new Paint();
        gokyuzu.setShader(new LinearGradient(
                0, 0, 0, h * 0.50f,
                Color.argb(210, 4, 8, 18),
                Color.argb(0, 4, 8, 18),
                Shader.TileMode.CLAMP
        ));
        canvas.drawRect(0, 0, w, h * 0.50f, gokyuzu);

        // Yumusak kenar karartmasi (vignette)
        Paint vignette = new Paint();
        float yaricap = Math.max(w, h) * 0.82f;
        vignette.setShader(new RadialGradient(
                w / 2f, h / 2f, yaricap,
                new int[]{
                        Color.argb(0, 0, 4, 12),
                        Color.argb(145, 2, 5, 14)
                },
                new float[]{0.38f, 1f},
                Shader.TileMode.CLAMP
        ));
        canvas.drawRect(0, 0, w, h, vignette);
    }

    private static void karEfektiCiz(Canvas canvas, int w, int h, boolean geceMi) {
        if (!geceMi) {
            Paint sisPaint = new Paint();
            sisPaint.setShader(new LinearGradient(
                    0, 0, 0, h * 0.45f,
                    Color.argb(85, 225, 238, 250),
                    Color.argb(0, 225, 238, 250),
                    Shader.TileMode.CLAMP
            ));
            canvas.drawRect(0, 0, w, h * 0.45f, sisPaint);
        }

        Random rnd = new Random(w * 31L + h);
        float olcek = Math.min(w, h) / 600f;

        Paint inceKar = new Paint(Paint.ANTI_ALIAS_FLAG);
        inceKar.setColor(Color.WHITE);
        for (int i = 0; i < 220; i++) {
            float x = rnd.nextFloat() * w;
            float y = rnd.nextFloat() * h;
            float r = (0.7f + rnd.nextFloat() * 1.2f) * olcek;
            inceKar.setAlpha(geceMi ? (65 + rnd.nextInt(85)) : (95 + rnd.nextInt(105)));
            canvas.drawCircle(x, y, r, inceKar);
        }

        Paint yumusakKar = new Paint(Paint.ANTI_ALIAS_FLAG);
        yumusakKar.setColor(Color.WHITE);
        yumusakKar.setMaskFilter(new BlurMaskFilter(Math.max(1.5f, 2.0f * olcek), BlurMaskFilter.Blur.NORMAL));
        for (int i = 0; i < 35; i++) {
            float x = rnd.nextFloat() * w;
            float y = rnd.nextFloat() * h;
            float r = (1.6f + rnd.nextFloat() * 2.0f) * olcek;
            yumusakKar.setAlpha(geceMi ? (50 + rnd.nextInt(65)) : (75 + rnd.nextInt(75)));
            canvas.drawCircle(x, y, r, yumusakKar);
        }
    }

    private static void yagmurEfektiCiz(Canvas canvas, int w, int h) {
        Paint bulutPaint = new Paint();
        bulutPaint.setShader(new LinearGradient(
                0, 0, 0, h * 0.45f,
                Color.argb(110, 45, 58, 72),
                Color.argb(0, 45, 58, 72),
                Shader.TileMode.CLAMP
        ));
        canvas.drawRect(0, 0, w, h * 0.45f, bulutPaint);

        Random rnd = new Random(w * 17L + h);
        float olcek = Math.min(w, h) / 600f;
        Paint damlaPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        damlaPaint.setColor(Color.rgb(215, 230, 245));
        damlaPaint.setStrokeCap(Paint.Cap.ROUND);

        for (int i = 0; i < 260; i++) {
            float x = rnd.nextFloat() * w;
            float y = rnd.nextFloat() * h;
            float uzunluk = (16f + rnd.nextFloat() * 26f) * olcek;
            float egimX = -uzunluk * 0.22f;
            damlaPaint.setStrokeWidth((0.9f + rnd.nextFloat() * 1.1f) * olcek);
            damlaPaint.setAlpha(60 + rnd.nextInt(95));
            canvas.drawLine(x, y, x + egimX, y + uzunluk, damlaPaint);
        }
    }

    private static void gunesEfektiCiz(Canvas canvas, int w, int h) {
        Paint gunesPaint = new Paint();
        float yaricap = Math.max(w, h) * 0.75f;
        gunesPaint.setShader(new RadialGradient(
                w * 0.85f, h * 0.1f, yaricap,
                new int[]{
                        Color.argb(135, 255, 242, 185),
                        Color.argb(55, 255, 215, 130),
                        Color.argb(0, 255, 200, 100)
                },
                new float[]{0f, 0.4f, 1f},
                Shader.TileMode.CLAMP
        ));
        canvas.drawRect(0, 0, w, h, gunesPaint);
    }

    private static void sonbaharEfektiCiz(Canvas canvas, int w, int h) {
        Paint altinPaint = new Paint();
        altinPaint.setShader(new LinearGradient(
                0, 0, w, h,
                Color.argb(65, 255, 180, 90),
                Color.argb(0, 255, 150, 70),
                Shader.TileMode.CLAMP
        ));
        canvas.drawRect(0, 0, w, h, altinPaint);
    }
}