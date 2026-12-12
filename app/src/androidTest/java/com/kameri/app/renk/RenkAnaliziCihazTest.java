package com.kameri.app.renk;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.net.Uri;

import androidx.test.platform.app.InstrumentationRegistry;

import org.junit.Test;

import java.io.File;
import java.io.FileOutputStream;

import static org.junit.Assert.*;

public class RenkAnaliziCihazTest {
    private final Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();

    @Test public void besDuzRengiDosyadanOkur() throws Exception {
        String[] renkler = {"#E64020", "#0068C0", "#28A040", "#F0C8D8", "#808080"};
        String[] beklenen = {"Sıcak", "Soğuk", "Doğa", "Pastel", "Monokrom"};
        for (int i = 0; i < renkler.length; i++) {
            File f = File.createTempFile("renk", ".png", context.getCacheDir());
            Bitmap b = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888);
            try {
                b.eraseColor(Color.parseColor(renkler[i]));
                try (FileOutputStream out = new FileOutputStream(f)) {
                    assertTrue(b.compress(Bitmap.CompressFormat.PNG, 100, out));
                }
                RenkAnalizi sonuc = RenkAnalizi.oku(context, Uri.fromFile(f));
                assertNotNull(sonuc);
                assertEquals(beklenen[i], sonuc.kategori);
                assertTrue(sonuc.hex.matches("#[0-9A-F]{6}"));
            } finally {
                b.recycle();
                f.delete();
            }
        }
    }

    @Test public void okunamayanDosyaRenkUretmez() {
        File yok = new File(context.getCacheDir(), "olmayan-" + System.nanoTime());
        assertNull(RenkAnalizi.oku(context, Uri.fromFile(yok)));
    }
}
