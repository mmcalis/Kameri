package com.kameri.app.renk;

import org.junit.Test;

import static com.kameri.app.renk.RenkKurali.kategori;
import static org.junit.Assert.assertEquals;

public class RenkKuraliTest {
    @Test public void kasimOrnekleri() {
        assertEquals("Sıcak", kategori(15, .800f, .157f));
        assertEquals("Soğuk", kategori(207.5f, 1, .753f));
        assertEquals("Doğa", kategori(110, .462f, .408f));
        assertEquals("Monokrom", kategori(210, .065f, .973f));
        assertEquals("Monokrom", kategori(0, 0, 0));
        assertEquals("Monokrom", kategori(240, .04f, .784f));
    }
    @Test public void onceDoygunluk() {
        assertEquals("Monokrom", kategori(120, .119f, 1));
        assertEquals("Pastel", kategori(120, .12f, 1));
    }
    @Test public void pastelSiniri() {
        assertEquals("Pastel", kategori(200, .35f, .78f));
        assertEquals("Soğuk", kategori(200, .351f, .78f));
        assertEquals("Soğuk", kategori(200, .35f, .779f));
    }
    @Test public void tonGecisleri() {
        assertEquals("Sıcak", kategori(64.99f, 1, 1));
        assertEquals("Doğa", kategori(65, 1, 1));
        assertEquals("Doğa", kategori(169.99f, 1, 1));
        assertEquals("Soğuk", kategori(170, 1, 1));
        assertEquals("Soğuk", kategori(329.99f, 1, 1));
        assertEquals("Sıcak", kategori(330, 1, 1));
    }
}
