package com.kameri.app.renk;

import org.junit.Test;

import static com.kameri.app.renk.TemelRenk.adi;
import static org.junit.Assert.*;

public class TemelRenkTest {
    @Test public void mevcutBesOrnekIcinAdUretir() {
        assertEquals("Kırmızı", adi("#E64020"));
        assertEquals("Mavi", adi("#0068C0"));
        assertEquals("Yeşil", adi("#28A040"));
        assertEquals("Pembe", adi("#F0C8D8"));
        assertEquals("Gri", adi("#808080"));
    }

    @Test public void temelRenkleriVeFarkliTonlariAyirir() {
        assertEquals("Turuncu", adi("#FFA500"));
        assertEquals("Sarı", adi("#FFFF00"));
        assertEquals("Turkuaz", adi("#40e0d0"));
        assertEquals("Mor", adi("#800080"));
        assertEquals("Kahverengi", adi("#8B4513"));
        assertEquals("Kahverengi", adi("#A52A2A"));
        assertEquals("Mavi", adi("#87CEEB"));
        assertEquals("Mavi", adi("#000080"));
        assertEquals("Yeşil", adi("#00FF00"));
        assertEquals("Pembe", adi("#FFC0CB"));
        assertEquals("Kırmızı", adi("#FF0010"));
    }

    @Test public void notrRenklerdeSifiraBolmez() {
        assertEquals("Siyah", adi("#000000"));
        assertEquals("Siyah", adi("#101112"));
        assertEquals("Beyaz", adi("#ffffff"));
        assertEquals("Beyaz", adi("#F8F8F8"));
        assertEquals("Gri", adi("#808488"));
    }

    @Test public void bozukDegerleriSiyahSaymaz() {
        for (String hex : new String[]{null, "", "123456", "#ABC", "#-10000",
                "#0011GG", "#FF000000", "#000000 "}) {
            assertNull(adi(hex));
        }
    }
}
