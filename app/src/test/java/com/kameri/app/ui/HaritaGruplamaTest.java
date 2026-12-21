package com.kameri.app.ui;

import com.kameri.app.data.Ani;

import org.junit.Test;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.*;

public class HaritaGruplamaTest {

    private static Ani ani(double enlem, double boylam) {
        Ani ani = new Ani();
        ani.enlem = enlem;
        ani.boylam = boylam;
        return ani;
    }

    @Test
    public void ayniKonumdakiAnilarTekPindeToplanir() {
        Ani a = ani(41.00821, 28.97837);
        Ani b = ani(41.00822, 28.97838);   // birkaç metre öte
        Ani c = ani(39.92077, 32.85411);   // başka şehir

        Map<String, List<Ani>> gruplar = HaritaFragment.konumaGoreGrupla(Arrays.asList(a, b, c));

        assertEquals(2, gruplar.size());
        assertTrue(gruplar.values().contains(Arrays.asList(a, b)));
    }

    @Test
    public void konumsuzAnilarAtlanir() {
        Ani konumsuz = new Ani();
        assertTrue(HaritaFragment.konumaGoreGrupla(Arrays.asList(konumsuz)).isEmpty());
    }
}
