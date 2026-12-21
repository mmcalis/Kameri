package com.kameri.app.ui;

/** Aynı renk adı, fotoğrafın tonundan bağımsız olarak her ekranda aynı zemini kullanır. */
enum RenkKutusu {
    KIRMIZI("Kırmızı",        0xFFC62828, 0xFFFFFFFF),
    TURUNCU("Turuncu",        0xFFFF9128, 0xFF141414),
    SARI("Sarı",              0xFFFFDA32, 0xFF141414),
    YESIL("Yeşil",            0xFF147345, 0xFFFFFFFF),
    TURKUAZ("Turkuaz",        0xFF38D8C5, 0xFF141414),
    MAVI("Mavi",              0xFF195FC2, 0xFFFFFFFF),
    MOR("Mor",                0xFF773DB0, 0xFFFFFFFF),
    PEMBE("Pembe",            0xFFFF92C6, 0xFF141414),
    KAHVERENGI("Kahverengi",  0xFF78492F, 0xFFFFFFFF),
    GRI("Gri",                0xFF646971, 0xFFFFFFFF),
    BEYAZ("Beyaz",            0xFFFFFFFF, 0xFF141414),
    SIYAH("Siyah",            0xFF141414, 0xFFFFFFFF);

    final String ad;
    final int zemin;
    final int yazi;

    private static final RenkKutusu[] TUMU = values();

    RenkKutusu(String ad, int zemin, int yazi) {
        this.ad = ad;
        this.zemin = zemin;
        this.yazi = yazi;
    }

    static RenkKutusu bul(String ad) {
        for (RenkKutusu kutu : TUMU) {
            if (kutu.ad.equals(ad)) return kutu;
        }
        return null;
    }
}
