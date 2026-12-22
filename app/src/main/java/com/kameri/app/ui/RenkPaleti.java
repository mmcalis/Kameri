package com.kameri.app.ui;

import com.kameri.app.data.Ani;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Arama ve kategoriye uyan renkleri, albümlerdeki sıralarıyla sunar. */
final class RenkPaleti {
    private RenkPaleti() { }

    static Map<RenkKutusu, Integer> secenekler(List<Ani> adaylar) {
        Map<RenkKutusu, Integer> sonuc = new LinkedHashMap<>();
        AlbumGruplari.grupla(adaylar, AlbumGruplari.TEMEL_RENK).forEach((ad, anilar) -> {
            RenkKutusu renk = RenkKutusu.bul(ad);
            if (renk != null && !anilar.isEmpty()) sonuc.put(renk, anilar.size());
        });
        return sonuc;
    }

    // Örneğin üç sütuna dört renk sığdırırken son rengi tek bırakma.
    static int[] satirlar(int adet, int kapasite) {
        if (adet == 0) return new int[0];
        int sayi = 1 + (adet - 1) / Math.max(1, kapasite);
        int[] satirlar = new int[sayi];
        for (int i = 0; i < sayi; i++) {
            satirlar[i] = adet / sayi + (i < adet % sayi ? 1 : 0);
        }
        return satirlar;
    }
}
