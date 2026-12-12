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
}
