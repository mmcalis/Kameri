package com.kameri.app.util;

import android.graphics.Bitmap;
import android.graphics.Color;

import org.junit.Test;

import static org.junit.Assert.*;

public class YerelEfektCihazTest {
    @Test
    public void dortOrnekFotografaDokunmadanAyniBoyuttaOnizlemeOlusturur() {
        Bitmap kaynak = Bitmap.createBitmap(240, 180, Bitmap.Config.ARGB_8888);
        kaynak.eraseColor(Color.rgb(98, 166, 215));
        Bitmap once = kaynak.copy(Bitmap.Config.ARGB_8888, false);
        assertEquals(4, BugunkuHalMotoru.Ornek.values().length);
        for (BugunkuHalMotoru.Ornek tur : BugunkuHalMotoru.Ornek.values()) {
            Bitmap sonuc = BugunkuHalMotoru.ornekUygula(kaynak, tur);
            assertNotNull(sonuc);
            assertEquals(240, sonuc.getWidth());
            assertEquals(180, sonuc.getHeight());
            assertFalse(tur.name(), sonuc.sameAs(once));
            assertTrue(once.sameAs(kaynak));
        }
    }
}
