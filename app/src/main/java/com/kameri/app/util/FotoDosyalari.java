package com.kameri.app.util;

import android.content.Context;
import android.net.Uri;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.WorkerThread;
import androidx.core.content.FileProvider;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;

/**
 * T15 - Fotoğraf dosyası işlemleri (Baran Alihan Değer).
 *
 * Galeriden seçilen ya da kameradan çekilen fotoğraf, uygulamanın kendi klasörüne
 * (files/anilar) kopyalanır. Böylece kullanıcı orijinal fotoğrafı galeriden silse bile
 * anı bozulmaz ve uygulama silindiğinde fotoğraflar da temizlenir.
 */
public final class FotoDosyalari {

    private static final String ANI_KLASORU = "anilar";
    private static final String KAMERA_KLASORU = "kamera"; // res/xml/dosya_yollari.xml ile aynı

    private FotoDosyalari() {
    }

    /**
     * Kameranın fotoğrafı yazacağı geçici dosya için FileProvider adresi üretir.
     * Kamera uygulaması başka bir uygulama olduğu için ona doğrudan dosya yolu değil,
     * izinli bir content:// adresi veriyoruz.
     */
    @NonNull
    public static Uri kameraIcinGeciciUri(@NonNull Context context) {
        File klasor = new File(context.getCacheDir(), KAMERA_KLASORU);
        //noinspection ResultOfMethodCallIgnored
        klasor.mkdirs();
        File dosya = new File(klasor, "cekim_" + System.currentTimeMillis() + ".jpg");
        String yetki = context.getPackageName() + ".fileprovider";
        return FileProvider.getUriForFile(context, yetki, dosya);
    }

    /**
     * Verilen fotoğrafı uygulama klasörüne kopyalar ve yeni dosyanın tam yolunu döndürür.
     * Dosya kopyalama yavaş olabileceği için ana thread'de çağrılmamalı.
     */
    @WorkerThread
    @NonNull
    public static String uygulamayaKopyala(@NonNull Context context, @NonNull Uri kaynak)
            throws IOException {
        File klasor = new File(context.getFilesDir(), ANI_KLASORU);
        if (!klasor.exists() && !klasor.mkdirs()) {
            throw new IOException("Anı klasörü oluşturulamadı");
        }
        File hedef = new File(klasor, "ani_" + System.currentTimeMillis() + ".jpg");

        try (InputStream giris = context.getContentResolver().openInputStream(kaynak);
             OutputStream cikis = new FileOutputStream(hedef)) {
            if (giris == null) {
                throw new IOException("Fotoğraf okunamadı: " + kaynak);
            }
            byte[] tampon = new byte[8 * 1024];
            int okunan;
            while ((okunan = giris.read(tampon)) != -1) {
                cikis.write(tampon, 0, okunan);
            }
        } catch (IOException e) {
            //noinspection ResultOfMethodCallIgnored
            hedef.delete(); // yarım kalan dosyayı bırakma
            throw e;
        }
        return hedef.getAbsolutePath();
    }

    /**
     * T16 - Anı silinince fotoğrafını da siler. Güvenlik için sadece uygulamanın kendi
     * "anilar" klasöründeki dosyalara dokunur; başka bir yol gelirse hiçbir şey yapmaz.
     */
    public static void aniFotografiniSil(@NonNull Context context, @Nullable String yol) {
        if (yol == null) {
            return;
        }
        File dosya = new File(yol);
        File klasor = new File(context.getFilesDir(), ANI_KLASORU);
        if (klasor.equals(dosya.getParentFile())) {
            //noinspection ResultOfMethodCallIgnored
            dosya.delete();
        }
    }

    /** Kamera için açılan geçici dosyaları temizler (kopyalandıktan sonra gerek kalmaz). */
    public static void kameraGecicileriniSil(@NonNull Context context) {
        File[] dosyalar = new File(context.getCacheDir(), KAMERA_KLASORU).listFiles();
        if (dosyalar == null) {
            return;
        }
        for (File dosya : dosyalar) {
            //noinspection ResultOfMethodCallIgnored
            dosya.delete();
        }
    }
}
