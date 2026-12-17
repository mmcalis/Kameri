package com.kameri.app.ui;

import com.kameri.app.data.Ani;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class GaleriAramaTest {
    private final GaleriArama arama = new GaleriArama();

    private static Ani ani(String not, String duygu) {
        Ani ani = new Ani();
        ani.notMetni = not;
        ani.duyguEtiketi = duygu;
        return ani;
    }

    @Test
    public void notunBirParcasiylaEtiketsizAniyiBulur() {
        Ani kar = ani("Palandöken’de ilk kar", null);
        arama.guncelle(Arrays.asList(ani("Deniz", "Mutlu"), kar));
        assertEquals(Collections.singletonList(kar), arama.ara("landök"));
    }

    @Test
    public void notOlmadanDuygudanBulur() {
        Ani gun = ani(null, "Huzurlu");
        arama.guncelle(Collections.singletonList(gun));
        assertEquals(Collections.singletonList(gun), arama.ara("HUZUR"));
    }

    @Test
    public void turkceVeIngilizceKlavyelerdeEslesir() {
        Ani kar = ani("Iğdır Çığ ŞÜPHE Özel İZ", "Heyecanlı");
        arama.guncelle(Collections.singletonList(kar));
        assertEquals(1, arama.ara("igdir cig suphe ozel iz").size());
        assertEquals(1, arama.ara("HEYECANLI").size());
        assertEquals("Iğdır Çığ ŞÜPHE Özel İZ", kar.notMetni);
        assertEquals("Heyecanlı", kar.duyguEtiketi);
    }

    @Test
    public void fazlaBosluklariYokSayar() {
        Ani kar = ani("Palandöken   gezisi", null);
        arama.guncelle(Collections.singletonList(kar));
        assertEquals(1, arama.ara("  PALANDOKEN  gezisi  ").size());
    }

    @Test
    public void ikiAlandaEslesenAniyiTekKezGosterirVeSirayiKorur() {
        Ani bir = ani("Mutlu gün", "Mutlu");
        Ani iki = ani("Mutluyum", "Huzurlu");
        arama.guncelle(Arrays.asList(bir, ani("Sahil", null), iki));
        assertEquals(Arrays.asList(bir, iki), arama.ara("mutlu"));
    }

    @Test
    public void aramaTemizleninceTumuGeriGelir() {
        Ani bir = ani(null, null);
        Ani iki = ani("Deniz", "Mutlu");
        arama.guncelle(Arrays.asList(bir, iki));
        assertEquals(1, arama.ara("Deniz").size());
        assertEquals(Arrays.asList(bir, iki), arama.ara(""));
        assertEquals(2, arama.ara("   ").size());
        assertEquals(2, arama.ara(null).size());
    }

    @Test
    public void eslesmeOlmamasiIleBosGaleriyiAyirir() {
        arama.guncelle(Collections.singletonList(ani("Kar", null)));
        assertTrue(arama.ara("zzzyok").isEmpty());
        assertFalse(arama.galeriBos());
        arama.guncelle(Collections.emptyList());
        assertTrue(arama.galeriBos());
        assertTrue(arama.ara("Kar").isEmpty());
    }

    @Test
    public void yeniListeGelinceEskiSonuclarKalmaz() {
        Ani gun = ani("Akşam", "Mutlu");
        arama.guncelle(Collections.singletonList(gun));
        assertEquals(1, arama.ara("mutlu").size());
        gun.duyguEtiketi = "Huzurlu";
        arama.guncelle(Collections.singletonList(gun));
        assertTrue(arama.ara("mutlu").isEmpty());
        assertEquals(1, arama.ara("huzurlu").size());
        arama.guncelle(null);
        assertTrue(arama.ara("huzurlu").isEmpty());
    }

    @Test
    public void yuzdeVeAltCizgiyiNormalKarakterOlarakArar() {
        Ani bir = ani("%50", null);
        Ani iki = ani("kar_ani", null);
        arama.guncelle(Arrays.asList(bir, iki));
        assertEquals(Collections.singletonList(bir), arama.ara("%"));
        assertEquals(Collections.singletonList(iki), arama.ara("_"));
    }

    @Test
    public void notVeDuyguArasindaYapayBirIfadeOlusturmaz() {
        arama.guncelle(Collections.singletonList(ani("İlk kar", "Huzurlu")));
        assertTrue(arama.ara("kar huzurlu").isEmpty());
    }
}
