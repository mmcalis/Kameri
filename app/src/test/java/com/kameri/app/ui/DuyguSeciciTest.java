package com.kameri.app.ui;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;

public class DuyguSeciciTest {

    @Test
    public void secimYoksaNullYazar() {
        assertNull(DuyguSecici.birlestir(Collections.emptyList()));
        assertTrue(DuyguSecici.ayir(null).isEmpty());
        assertTrue(DuyguSecici.ayir(" , ").isEmpty());
    }

    @Test
    public void birdenFazlaDuyguKaydedilipGeriOkunur() {
        String kayit = DuyguSecici.birlestir(Arrays.asList("Mutlu", "Huzurlu", "Şaşkın"));
        assertEquals("Mutlu, Huzurlu, Şaşkın", kayit);
        assertEquals(Arrays.asList("Mutlu", "Huzurlu", "Şaşkın"), new ArrayList<>(DuyguSecici.ayir(kayit)));
    }

    @Test
    public void eskiTekDuyguluKayitlarCalisir() {
        assertEquals("Mutlu", DuyguSecici.birlestir(Collections.singletonList("Mutlu")));
        assertEquals(Collections.singleton("Mutlu"), DuyguSecici.ayir("Mutlu"));
    }
}
