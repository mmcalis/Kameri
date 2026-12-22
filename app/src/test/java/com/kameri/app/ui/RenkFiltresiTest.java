package com.kameri.app.ui;

import com.kameri.app.data.Ani;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;

import static org.junit.Assert.*;

public class RenkFiltresiTest {
    private final GaleriArama arama = new GaleriArama();
    private final Ani a = ani("Kış güneşi", "Huzurlu", "Sıcak");
    private final Ani b = ani("Kış gölü", "Mutlu", "Soğuk");
    private final Ani c = ani(null, null, null);

    private static Ani ani(String not, String duygu, String renk) {
        Ani ani = new Ani();
        ani.notMetni = not;
        ani.duyguEtiketi = duygu;
        ani.renkKategorisi = renk;
        return ani;
    }

    @Test public void tumuRengiOlmayaniVeSirayiKorur() {
        arama.guncelle(Arrays.asList(c, a, b));
        assertEquals(Arrays.asList(c, a, b), arama.ara("", null));
        assertEquals(Collections.singletonList(b), arama.ara("", "Soğuk"));
    }

    @Test public void metinVeRenkBirlikteUymali() {
        arama.guncelle(Arrays.asList(a, b));
        assertEquals(Collections.singletonList(a), arama.ara("kis", "Sıcak"));
        assertEquals(Arrays.asList(a, b), arama.ara("Kış", null));
        assertTrue(arama.ara("göl", "Sıcak").isEmpty());
    }

    @Test public void duyguVeRenkBirlikteUymali() {
        arama.guncelle(Arrays.asList(a, b));
        assertEquals(Collections.singletonList(b), arama.ara(" MUTLU ", "Soğuk"));
        assertTrue(arama.ara("Huzurlu", "Soğuk").isEmpty());
    }

    @Test public void roomGuncellemesiAktifFiltreyeYansir() {
        arama.guncelle(Collections.singletonList(c));
        assertTrue(arama.ara("", "Pastel").isEmpty());
        c.renkKategorisi = "Pastel";
        arama.guncelle(Collections.singletonList(c));
        assertEquals(Collections.singletonList(c), arama.ara("", "Pastel"));
        arama.guncelle(null);
        assertTrue(arama.ara("", "Pastel").isEmpty());
    }

    @Test public void temelRenkKategoriVeAramaBirlikteCalisir() {
        a.baskinRenkHex = "#E64020";
        b.baskinRenkHex = "#0068C0";
        arama.guncelle(Arrays.asList(b, a, c));
        assertEquals(Collections.singletonList(b), arama.ara("kis", "Soğuk", "Mavi"));
        assertEquals(Collections.singletonList(a), arama.ara("huzur", null, "Kırmızı"));
        assertTrue(arama.ara("kis", "Sıcak", "Mavi").isEmpty());
        assertTrue(arama.ara("güneş", null, "Mavi").isEmpty());
        assertEquals(Arrays.asList(b, a, c), arama.ara("", null, null));
    }

    @Test public void renkEksikseYanlisGrubaGirmezVeYenileninceBulunur() {
        c.baskinRenkHex = "geçersiz";
        arama.guncelle(Collections.singletonList(c));
        assertTrue(arama.ara("", null, "Siyah").isEmpty());
        c.baskinRenkHex = "#000000";
        arama.guncelle(Collections.singletonList(c));
        assertEquals(Collections.singletonList(c), arama.ara("", null, "Siyah"));
    }

    @Test public void maviDairesiFarkliMaviTonlariniBirlikteBulur() {
        a.baskinRenkHex = "#87CEEB";
        b.baskinRenkHex = "#000080";
        c.baskinRenkHex = "#FFDA32";
        a.renkKategorisi = b.renkKategorisi = "Soğuk";
        arama.guncelle(Arrays.asList(a, c, b));
        assertEquals(Arrays.asList(a, b), arama.ara("", null, "Mavi"));
        assertEquals(Collections.singletonList(c), arama.ara("", null, "Sarı"));
        assertEquals(Arrays.asList(a, c, b), arama.ara("", null, null));
    }

    @Test public void paletAramaVeKategoriyeUyanSecenekleriKullanir() {
        a.baskinRenkHex = "#C62828";
        b.baskinRenkHex = "#195FC2";
        arama.guncelle(Arrays.asList(a, b, c));
        assertEquals(2, AlbumGruplari.grupla(arama.ara("kis", null),
                AlbumGruplari.TEMEL_RENK).size());
        assertEquals(Collections.singleton("Mavi"), AlbumGruplari.grupla(
                arama.ara("kis", "Soğuk"), AlbumGruplari.TEMEL_RENK).keySet());
        assertEquals(Collections.singletonList(b), arama.ara("göl", null, null));
    }
}
