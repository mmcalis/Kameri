package com.kameri.app.ui;

import com.kameri.app.data.Ani;

import org.junit.Test;

import java.util.Arrays;
import java.util.Calendar;
import java.util.Collections;
import java.util.GregorianCalendar;
import java.util.List;
import java.util.Map;

import static com.kameri.app.ui.AlbumGruplari.*;
import static org.junit.Assert.*;

public class AlbumGruplariTest {
    private final Ani a = new Ani();
    private final Ani b = new Ani();
    private final List<Ani> liste = Arrays.asList(a, b);

    @Test public void alanYoksaSahteGrupYok() {
        b.konumAdi = "   ";
        for (int tur : new int[]{RENK, DUYGU, SEHIR, AY}) assertTrue(grupla(liste, tur).isEmpty());
    }

    @Test public void sehirSemtiVeHarfFarkiniBirlestirir() {
        a.konumAdi = " Erzurum / Palandöken";
        b.konumAdi = "ERZURUM";
        Map<String, List<Ani>> sonuc = grupla(liste, SEHIR);
        assertEquals(1, sonuc.size());
        assertEquals(liste, sonuc.get("Erzurum"));
    }

    @Test public void ayniIlinIkiIlcesiTekAlbumOlur() {
        a.konumAdi = "Kadıköy, İstanbul";
        b.konumAdi = " Üsküdar,  İstanbul ";
        Map<String, List<Ani>> sonuc = grupla(liste, SEHIR);
        assertEquals(1, sonuc.size());
        assertEquals(liste, sonuc.get("İstanbul"));
        assertEquals("Kadıköy, İstanbul", a.konumAdi);
    }

    @Test public void yeniVeEskiBicimAyniIldeBirlesir() {
        a.konumAdi = "Erzurum / Palandöken";
        b.konumAdi = "Yakutiye, Erzurum";
        assertEquals(liste, grupla(liste, SEHIR).get("Erzurum"));
    }

    @Test public void sehirBoskenEtiketUydurmaz() {
        assertNull(KonumEtiketi.sehir(null));
        assertNull(KonumEtiketi.sehir("  "));
        assertNull(KonumEtiketi.sehir("Kadıköy,  "));
        assertNull(KonumEtiketi.sehir("/ İlçe"));
        assertEquals("İzmir", KonumEtiketi.sehir(" İzmir "));
    }

    @Test public void ayYillariAyirirVeYeniyiOneAlir() {
        a.olusturmaTarihi = new GregorianCalendar(2025, Calendar.DECEMBER, 15).getTimeInMillis();
        b.olusturmaTarihi = new GregorianCalendar(2026, Calendar.DECEMBER, 15).getTimeInMillis();
        Map<String, List<Ani>> sonuc = grupla(liste, AY);
        assertEquals(2, sonuc.size());
        assertEquals("2026-12", sonuc.keySet().iterator().next());
    }

    @Test public void renkVeDuyguBagimsizGuncellenir() {
        a.renkKategorisi = "Doğa";
        b.renkKategorisi = "Doğa";
        a.duyguEtiketi = "Mutlu";
        assertEquals(liste, grupla(liste, RENK).get("Doğa"));
        assertEquals(Collections.singletonList(a), grupla(liste, DUYGU).get("Mutlu"));
        a.duyguEtiketi = "Huzurlu";
        assertFalse(grupla(liste, DUYGU).containsKey("Mutlu"));
        assertEquals(Collections.singletonList(a), grupla(liste, DUYGU).get("Huzurlu"));
    }
}
