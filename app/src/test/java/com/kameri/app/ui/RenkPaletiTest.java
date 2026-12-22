package com.kameri.app.ui;

import com.kameri.app.data.Ani;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import static org.junit.Assert.*;

public class RenkPaletiTest {
    private static Ani ani(String hex) {
        Ani ani = new Ani();
        ani.baskinRenkHex = hex;
        return ani;
    }

    @Test public void yalnizMevcutRenklerSikligaGoreBirerKezGorunur() {
        Map<RenkKutusu, Integer> palet = RenkPaleti.secenekler(Arrays.asList(
                ani("#FF92C6"), ani("#195FC2"), ani("#87CEEB"), ani(null), ani("eksik")));
        assertArrayEquals(new RenkKutusu[]{RenkKutusu.MAVI, RenkKutusu.PEMBE},
                palet.keySet().toArray());
        assertEquals(Integer.valueOf(2), palet.get(RenkKutusu.MAVI));
        assertEquals(Integer.valueOf(1), palet.get(RenkKutusu.PEMBE));
    }

    @Test public void bosSonucVeGecersizHexRenkUretmez() {
        assertTrue(RenkPaleti.secenekler(Collections.emptyList()).isEmpty());
        assertTrue(RenkPaleti.secenekler(Arrays.asList(ani(null), ani(""), ani("xyz"))).isEmpty());
        assertArrayEquals(new int[0], RenkPaleti.satirlar(0, 3));
    }

    @Test public void aramaVeKategoriDigerSecilebilirRenkleriKorur() {
        Ani mavi = ani("#195FC2"), mor = ani("#773DB0"), sari = ani("#FFDA32");
        mavi.notMetni = mor.notMetni = sari.notMetni = "Kış";
        mavi.renkKategorisi = mor.renkKategorisi = "Soğuk";
        sari.renkKategorisi = "Sıcak";
        GaleriArama arama = new GaleriArama();
        arama.guncelle(Arrays.asList(mavi, mor, sari));
        assertEquals(Collections.singletonList(mavi), arama.ara("kis", "Soğuk", "Mavi"));
        List<Ani> adaylar = arama.ara("kis", "Soğuk");
        assertArrayEquals(new RenkKutusu[]{RenkKutusu.MAVI, RenkKutusu.MOR},
                RenkPaleti.secenekler(adaylar).keySet().toArray());
        assertEquals(adaylar, arama.ara("kis", "Soğuk", null));
        assertTrue(RenkPaleti.secenekler(arama.ara("yaz", null)).isEmpty());
    }

    @Test public void onIkiRenkVeSonKaydiSilinenRenk() {
        List<Ani> anilar = new ArrayList<>();
        for (RenkKutusu renk : RenkKutusu.values()) {
            anilar.add(ani(String.format(Locale.ROOT, "#%06X", renk.zemin & 0xFFFFFF)));
        }
        assertEquals(12, RenkPaleti.secenekler(anilar).size());
        anilar.removeIf(a -> a.baskinRenkHex.equals("#FFFFFF"));
        Map<RenkKutusu, Integer> palet = RenkPaleti.secenekler(anilar);
        assertEquals(11, palet.size());
        assertFalse(palet.containsKey(RenkKutusu.BEYAZ));
        assertTrue(palet.containsKey(RenkKutusu.GRI));
    }

    @Test public void kisaSatirlarDengeliDagilir() {
        assertArrayEquals(new int[]{1}, RenkPaleti.satirlar(1, 3));
        assertArrayEquals(new int[]{2}, RenkPaleti.satirlar(2, 3));
        assertArrayEquals(new int[]{3}, RenkPaleti.satirlar(3, 3));
        assertArrayEquals(new int[]{2, 2}, RenkPaleti.satirlar(4, 3));
        assertArrayEquals(new int[]{3, 2}, RenkPaleti.satirlar(5, 3));
        assertArrayEquals(new int[]{3, 2, 2}, RenkPaleti.satirlar(7, 3));
        assertArrayEquals(new int[]{3, 3, 3, 3}, RenkPaleti.satirlar(12, 3));
    }

    @Test public void herGenislikteTumRenklerBosHucreOlmadanYerlesir() {
        for (int kapasite = 1; kapasite <= 3; kapasite++) {
            for (int adet = 1; adet <= 12; adet++) {
                int[] satirlar = RenkPaleti.satirlar(adet, kapasite);
                int toplam = 0;
                for (int n : satirlar) {
                    assertTrue(n >= 1 && n <= kapasite);
                    assertTrue(n == satirlar[0] || n == satirlar[0] - 1);
                    toplam += n;
                }
                assertEquals(adet, toplam);
            }
        }
    }
}
