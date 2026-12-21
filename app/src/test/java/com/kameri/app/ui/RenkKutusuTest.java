package com.kameri.app.ui;

import com.kameri.app.renk.TemelRenk;

import org.junit.Test;

import java.util.Locale;

import static org.junit.Assert.*;

public class RenkKutusuTest {
    @Test public void onIkiZeminKendiRenkGrubunaAit() {
        assertEquals(12, RenkKutusu.values().length);
        for (RenkKutusu renk : RenkKutusu.values()) {
            String hex = String.format(Locale.ROOT, "#%06X", renk.zemin & 0xFFFFFF);
            assertEquals(hex, renk.ad, TemelRenk.adi(hex));
            assertSame(renk, RenkKutusu.bul(renk.ad));
        }
    }

    @Test public void secimYoksaVeyaKategoriIseTemaKullanilir() {
        for (String ad : new String[]{null, "", "Tüm renkler", "Sıcak", "Soğuk", "Doğa",
                "Pastel", "Monokrom", "Tanımsız"}) {
            assertNull(RenkKutusu.bul(ad));
        }
    }

    @Test public void sariVeKirmiziAyriZeminVeYaziKullanir() {
        assertEquals(0xFFFFDA32, RenkKutusu.bul("Sarı").zemin);
        assertEquals(0xFF141414, RenkKutusu.bul("Sarı").yazi);
        assertEquals(0xFFC62828, RenkKutusu.bul("Kırmızı").zemin);
        assertEquals(0xFFFFFFFF, RenkKutusu.bul("Kırmızı").yazi);
    }

    @Test public void tumYaziVeZeminCiftleriIkiTemadaDaOkunur() {
        for (RenkKutusu renk : RenkKutusu.values()) {
            assertEquals(255, renk.zemin >>> 24);
            assertEquals(255, renk.yazi >>> 24);
            double a = parlaklik(renk.zemin);
            double b = parlaklik(renk.yazi);
            double kontrast = (Math.max(a, b) + 0.05) / (Math.min(a, b) + 0.05);
            assertTrue(renk.ad + " " + kontrast, kontrast >= 4.5);
        }
    }

    private double parlaklik(int rgb) {
        return 0.2126 * kanal(rgb >> 16) + 0.7152 * kanal(rgb >> 8) + 0.0722 * kanal(rgb);
    }

    private double kanal(int deger) {
        double c = (deger & 255) / 255.0;
        return c <= 0.04045 ? c / 12.92 : Math.pow((c + 0.055) / 1.055, 2.4);
    }
}
