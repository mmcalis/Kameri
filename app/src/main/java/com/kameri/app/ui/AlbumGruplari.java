package com.kameri.app.ui;

import com.kameri.app.data.Ani;

import java.text.Collator;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

/** Otomatik albümler güncel anılardan üretilir. Kopya kayıt oluşturulmaz. */
final class AlbumGruplari {
    static final int MANUEL = 0, RENK = 1, DUYGU = 2, SEHIR = 3, AY = 4;
    private static final Locale TR = Locale.forLanguageTag("tr-TR");
    private AlbumGruplari() { }

    static Map<String, List<Ani>> grupla(List<Ani> anilar, int tur) {
        Collator sira = Collator.getInstance(TR);
        sira.setStrength(Collator.SECONDARY);
        Map<String, List<Ani>> sonuc = new TreeMap<>((a, b) ->
                tur == AY ? b.compareTo(a) : sira.compare(a, b));
        SimpleDateFormat ay = new SimpleDateFormat("yyyy-MM", TR);
        for (Ani ani : anilar) {
            String etiket;
            switch (tur) {
                case RENK: etiket = ani.renkKategorisi; break;
                case DUYGU: etiket = ani.duyguEtiketi; break;
                case SEHIR:
                    // T20 ile paylaşılan biçim önerisi: il veya il / semt.
                    etiket = ani.konumAdi == null ? null : ani.konumAdi.split("/", -1)[0];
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
}
