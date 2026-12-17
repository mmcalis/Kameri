package com.kameri.app;

import android.content.res.AssetManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.util.Log;

import androidx.palette.graphics.Palette;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import org.junit.Assume;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.io.IOException;
import java.io.InputStream;
import java.util.Arrays;
import java.util.Locale;

@RunWith(AndroidJUnit4.class)
public class RenkEsigiDenemesiTest {
    private static final String TAG = "KameriHSV";
    private static final String SAMPLE_DIR = "renk_ornekleri";

    // 27 Kasım denemesi için başlangıç değerleri.
    private static final float MONO_S_LIMIT = 0.12f;
    private static final float PASTEL_S_MAX = 0.35f;
    private static final float PASTEL_V_MIN = 0.78f;
    private static final float GREEN_START = 65f;
    private static final float COOL_START = 170f;
    private static final float RED_RETURN = 330f;

    @Test
    public void fotograflarinBaskinRenginiOlc() throws IOException {
        // Örnekler test APK'sına eklenir.
        AssetManager assets = InstrumentationRegistry.getInstrumentation().getContext().getAssets();
        String[] files = assets.list(SAMPLE_DIR);
        if (files == null) {
            files = new String[0];
        }
        Arrays.sort(files);

        int measured = 0;
        for (String file : files) {
            String name = file.toLowerCase(Locale.ROOT);
            if (!(name.endsWith(".jpg") || name.endsWith(".jpeg") || name.endsWith(".png"))) {
                continue;
            }
            int rgb = dominantColor(assets, SAMPLE_DIR + "/" + file);
            float[] hsv = new float[3];
            Color.colorToHSV(rgb, hsv);
            String category = classify(hsv[0], hsv[1], hsv[2]);
            Log.i(TAG, String.format(Locale.ROOT,
                    "%s | #%06X | H=%.2f S=%.3f V=%.3f | %s",
                    file, rgb & 0xFFFFFF, hsv[0], hsv[1], hsv[2], category));
            measured++;
        }

        if (measured == 0) {
            String message = "app/src/androidTest/assets/renk_ornekleri klasörüne JPG veya PNG ekleyin.";
            Log.w(TAG, message);
            Assume.assumeTrue(message, false);
        }
    }

    private static int dominantColor(AssetManager assets, String path) throws IOException {
        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inJustDecodeBounds = true;
        try (InputStream input = assets.open(path)) {
            BitmapFactory.decodeStream(input, null, options);
        }
        if (options.outWidth <= 0 || options.outHeight <= 0) {
            throw new IOException("Görsel okunamadı: " + path);
        }
        int longestSide = Math.max(options.outWidth, options.outHeight);
        options.inSampleSize = 1;
        while (longestSide / options.inSampleSize > 1024) {
            options.inSampleSize *= 2;
        }
        options.inJustDecodeBounds = false;
        Bitmap bitmap;
        try (InputStream input = assets.open(path)) {
            bitmap = BitmapFactory.decodeStream(input, null, options);
        }
        if (bitmap == null) {
            throw new IOException("Fotoğraf çözülemedi: " + path);
        }
        try {
            // Siyah ve beyaz bölgeler de baskın renk hesabına katılsın.
            Palette palette = Palette.from(bitmap).clearFilters().generate();
            Palette.Swatch dominant = palette.getDominantSwatch();
            if (dominant == null) {
                throw new IOException("Baskın renk bulunamadı: " + path);
            }
            return dominant.getRgb();
        } finally {
            bitmap.recycle();
        }
    }

    static String classify(float hue, float saturation, float value) {
        if (saturation < MONO_S_LIMIT) {
            return "Monokrom";
        }
        if (saturation <= PASTEL_S_MAX && value >= PASTEL_V_MIN) {
            return "Pastel";
        }
        if (hue < GREEN_START || hue >= RED_RETURN) {
            return "Sıcak";
        }
        if (hue < COOL_START) {
            return "Doğa";
        }
        return "Soğuk";
    }
}
