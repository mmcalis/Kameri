package com.kameri.app.renk;

/** 29 Kasım denemesindeki eşikler. H derece, S ve V 0 ile 1 arasındadır. */
public final class RenkKurali {
    public static final String SICAK = "Sıcak";
    public static final String SOGUK = "Soğuk";
    public static final String DOGA = "Doğa";
    public static final String PASTEL = "Pastel";
    public static final String MONOKROM = "Monokrom";

    private RenkKurali() { }

    public static String kategori(float h, float s, float v) {
        if (s < 0.12f) return MONOKROM;
        if (s <= 0.35f && v >= 0.78f) return PASTEL;
        if (h < 65f || h >= 330f) return SICAK;
        if (h < 170f) return DOGA;
        return SOGUK;
    }
}
