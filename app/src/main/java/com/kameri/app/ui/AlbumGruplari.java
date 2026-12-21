package com.kameri.app.ui;

import com.kameri.app.data.Ani;
import com.kameri.app.renk.TemelRenk;

import java.text.Collator;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

/** Otomatik albümler güncel anılardan üretilir. Kopya kayıt oluşturulmaz. */
final class AlbumGruplari {
    static final int MANUEL = 0, RENK = 1, DUYGU = 2, SEHIR = 3, AY = 4, TEMEL_RENK = 5;
    private static final Locale TR = Locale.forLanguageTag("tr-TR");
    private AlbumGruplari() { }

    static Map<String, List<Ani>> grupla(List<Ani> anilar, int tur) {
        Collator sira = Collator.getInstance(TR);
        sira.setStrength(Collator.SECONDARY);
        if (tur == TEMEL_RENK) return temelRenkler(anilar, sira);
        Map<String, List<Ani>> sonuc = new TreeMap<>((a, b) ->
                tur == AY ? b.compareTo(a) : sira.compare(a, b));
        SimpleDateFormat ay = new SimpleDateFormat("yyyy-MM", TR);
        for (Ani ani : anilar) {
            String etiket;
            switch (tur) {
                case RENK: etiket = ani.renkKategorisi; break;
                case DUYGU: etiket = ani.duyguEtiketi; break;
                case SEHIR:
                    etiket = KonumEtiketi.sehir(ani.konumAdi);
                    break;
                case AY:
                    etiket = ani.olusturmaTarihi > 0
                            ? ay.format(new Date(ani.olusturmaTarihi)) : null;
                    break;
                default: throw new IllegalArgumentException("Bilinmeyen otomatik albüm türü");
            }
            if (etiket == null || etiket.trim().isEmpty()) continue;
            sonuc.computeIfAbsent(etiket.trim(), k -> new ArrayList<>()).add(ani);
        }
        return sonuc;
    }

    // Galeri ve Albümler aynı sayıları ve sıralama kuralını kullanır.
    private static Map<String, List<Ani>> temelRenkler(List<Ani> anilar, Collator sira) {
        Map<String, List<Ani>> gruplar = new HashMap<>();
        for (Ani ani : anilar) {
            String ad = TemelRenk.adi(ani.baskinRenkHex);
            if (ad != null) gruplar.computeIfAbsent(ad, k -> new ArrayList<>()).add(ani);
        }
        List<String> adlar = new ArrayList<>(gruplar.keySet());
        adlar.sort((a, b) -> {
            int fark = Integer.compare(gruplar.get(b).size(), gruplar.get(a).size());
            return fark != 0 ? fark : sira.compare(a, b);
        });
        Map<String, List<Ani>> sirali = new LinkedHashMap<>();
        for (String ad : adlar) sirali.put(ad, gruplar.get(ad));
        return sirali;
    }
}
