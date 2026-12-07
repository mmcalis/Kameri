package com.kameri.app.util;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.ColorMatrix;
import android.graphics.ColorMatrixColorFilter;
import android.graphics.Paint;

public class BugunkuHalMotoru {

    public static final String[] HAVA_SECENEKLERI = {
            "Karlı / Kış",
            "Güneşli / Yaz",
            "Yağmurlu / Kapalı",
            "Gece / Loş",
            "Sonbahar / Nostaljik"
    };

    /**
     * AI API (Gemini / Stability / Replicate) entegrasyonu icin hazir prompt uretir.
     */
    public static String promptOlustur(String konum, String havaDurumu) {
        String atmosfer;
        switch (havaDurumu) {
            case "Karlı / Kış":
                atmosfer = "cold winter day, soft snow atmosphere, crisp cool blue lighting";
                break;
            case "Güneşli / Yaz":
                atmosfer = "bright sunny afternoon, warm golden sunlight, vibrant natural colors";
                break;
            case "Yağmurlu / Kapalı":
                atmosfer = "overcast rainy day, moody cool grey tones, wet reflective surfaces";
                break;
            case "Gece / Loş":
                atmosfer = "nighttime scene, dim ambient street lights, deep shadows and high contrast";
                break;
            default:
                atmosfer = "autumn golden hour, warm amber and sepia nostalgic tones";
                break;
        }

        return "Transform this photo taken in " + konum + " to reflect today's weather: "
                + atmosfer + ". Keep the exact composition, buildings, and people unchanged.";
    }

    /**
     * API anahtari yokken veya cevrimdisi durumda calisan yerel atmosfer efekti yedegi.
     */
    public static Bitmap yerelEfektUygula(Bitmap orijinal, String havaDurumu) {
        Bitmap sonuc = Bitmap.createBitmap(
                orijinal.getWidth(),
                orijinal.getHeight(),
                Bitmap.Config.ARGB_8888
        );

        Canvas canvas = new Canvas(sonuc);
        Paint paint = new Paint();
        ColorMatrix matrix = new ColorMatrix();

        switch (havaDurumu) {
            case "Karlı / Kış":
                // Soguk mavi ton, hafif parlaklik ve dusuk doygunluk
                matrix.set(new float[]{
                        0.85f, 0, 0, 0, 15,
                        0, 0.95f, 0, 0, 20,
                        0, 0, 1.25f, 0, 35,
                        0, 0, 0, 1, 0
                });
                break;

            case "Güneşli / Yaz":
                // Sicak altin tonlari ve canli parlaklik
                matrix.set(new float[]{
                        1.18f, 0, 0, 0, 15,
                        0, 1.08f, 0, 0, 10,
                        0, 0, 0.85f, 0, 0,
                        0, 0, 0, 1, 0
                });
                break;

            case "Yağmurlu / Kapalı":
                // Dusuk doygunluk, serin ve hafif karanlik atmosfer
                ColorMatrix gri = new ColorMatrix();
                gri.setSaturation(0.45f);
                ColorMatrix serin = new ColorMatrix(new float[]{
                        0.85f, 0, 0, 0, -10,
                        0, 0.90f, 0, 0, -5,
                        0, 0, 1.05f, 0, 10,
                        0, 0, 0, 1, 0
                });
                matrix.postConcat(gri);
                matrix.postConcat(serin);
                break;

            case "Gece / Loş":
                // Karanlik, derin golgeler ve hafif lacivert gece tonu
                matrix.set(new float[]{
                        0.45f, 0, 0, 0, -25,
                        0, 0.50f, 0, 0, -20,
                        0, 0, 0.78f, 0, 5,
                        0, 0, 0, 1, 0
                });
                break;

            default: // Sonbahar / Nostaljik
                // Sicak kehribar / sepya tonlari
                matrix.set(new float[]{
                        1.20f, 0.15f, 0, 0, 5,
                        0.05f, 1.00f, 0, 0, 0,
                        0, 0, 0.70f, 0, -10,
                        0, 0, 0, 1, 0
                });
                break;
        }

        paint.setColorFilter(new ColorMatrixColorFilter(matrix));
        canvas.drawBitmap(orijinal, 0, 0, paint);
        return sonuc;
    }
}