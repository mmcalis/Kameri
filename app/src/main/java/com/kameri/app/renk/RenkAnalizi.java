package com.kameri.app.renk;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.net.Uri;

import androidx.annotation.Nullable;
import androidx.annotation.WorkerThread;
import androidx.palette.graphics.Palette;

import com.kameri.app.data.Ani;
import com.kameri.app.data.AniDao;
import com.kameri.app.data.AppDatabase;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;

public final class RenkAnalizi {
    private static final ExecutorService ESKI_KAYITLAR = Executors.newSingleThreadExecutor();
    private static final AtomicBoolean taraniyor = new AtomicBoolean();

    public final String hex;
    public final String kategori;

    private RenkAnalizi(int rgb) {
        float[] hsv = new float[3];
        Color.colorToHSV(rgb, hsv);
        hex = String.format(Locale.ROOT, "#%06X", rgb & 0xFFFFFF);
        kategori = RenkKurali.kategori(hsv[0], hsv[1], hsv[2]);
    }

    @WorkerThread
    @Nullable
    public static RenkAnalizi oku(Context context, Uri uri) {
        BitmapFactory.Options ayar = new BitmapFactory.Options();
        ayar.inJustDecodeBounds = true;
        try {
            try (InputStream kaynak = context.getContentResolver().openInputStream(uri)) {
                BitmapFactory.decodeStream(kaynak, null, ayar);
            }
            if (ayar.outWidth <= 0 || ayar.outHeight <= 0) return null;
            int uzunKenar = Math.max(ayar.outWidth, ayar.outHeight);
            ayar.inSampleSize = 1;
            while (uzunKenar / ayar.inSampleSize > 1024) ayar.inSampleSize *= 2;
            ayar.inJustDecodeBounds = false;
            try (InputStream kaynak = context.getContentResolver().openInputStream(uri)) {
                Bitmap resim = BitmapFactory.decodeStream(kaynak, null, ayar);
                if (resim == null) return null;
                try {
                    // Siyah ve beyaz da baskın renk olabilir.
                    Palette.Swatch renk = Palette.from(resim).clearFilters()
                            .generate().getDominantSwatch();
                    return renk == null ? null : new RenkAnalizi(renk.getRgb());
                } finally {
                    resim.recycle();
                }
            }
        } catch (IOException | RuntimeException okunamadi) {
            // Önizleme başarısız olsa da kullanıcı anısını kaydedebilir.
            return null;
        }
    }

    public static void eksikleriTamamla(Context context) {
        if (!taraniyor.compareAndSet(false, true)) return;
        Context uygulama = context.getApplicationContext();
        ESKI_KAYITLAR.execute(() -> {
            try {
                AniDao dao = AppDatabase.getInstance(uygulama).aniDao();
                for (Ani ani : dao.rengiEksikOlanlar()) {
                    if (ani.fotoYolu == null || ani.fotoYolu.isEmpty()) continue;
                    Uri uri = Uri.parse(ani.fotoYolu);
                    if (uri.getScheme() == null) {
                        File dosya = new File(ani.fotoYolu);
                        if (!dosya.isAbsolute()) dosya = new File(uygulama.getFilesDir(), ani.fotoYolu);
                        uri = Uri.fromFile(dosya);
                    }
                    if (!"file".equals(uri.getScheme()) && !"content".equals(uri.getScheme())) continue;
                    RenkAnalizi renk = oku(uygulama, uri);
                    if (renk != null) {
                        dao.renkYaz(ani.id, ani.fotoYolu, renk.hex, renk.kategori);
                    }
                }
            } finally {
                taraniyor.set(false);
            }
        });
    }
}
