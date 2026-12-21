package com.kameri.app.ui;

import com.kameri.app.data.Ani;
import com.kameri.app.renk.TemelRenk;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/** Room sırasını korur. Arama için hazırlanan metinler veritabanına yazılmaz. */
final class GaleriArama {
    private static final Locale TURKCE = Locale.forLanguageTag("tr");
    private static final Pattern ISARETLER = Pattern.compile("\\p{M}+");
    private static final Pattern BOSLUKLAR = Pattern.compile("[\\s\\p{Z}]+");

    private static final class Kayit {
        final Ani ani;
        final String not;
        final String duygu;
        final String temelRenk;

        Kayit(Ani ani) {
            this.ani = ani;
            this.not = sadelestir(ani.notMetni);
            this.duygu = sadelestir(ani.duyguEtiketi);
            this.temelRenk = TemelRenk.adi(ani.baskinRenkHex);
        }
    }

    private final List<Kayit> kayitlar = new ArrayList<>();

    // Notları ve etiketleri yalnızca Room yeni liste gönderdiğinde hazırla.
    void guncelle(List<Ani> anilar) {
        kayitlar.clear();
        if (anilar != null) {
            for (Ani ani : anilar) {
                kayitlar.add(new Kayit(ani));
            }
        }
    }

    boolean galeriBos() {
        return kayitlar.isEmpty();
    }

    List<Ani> ara(CharSequence metin) {
        return ara(metin, null);
    }

    List<Ani> ara(CharSequence metin, String kategori) {
        return ara(metin, kategori, null);
    }

    List<Ani> ara(CharSequence metin, String kategori, String temelRenk) {
        String sorgu = sadelestir(metin);
        List<Ani> sonuc = new ArrayList<>();
        for (Kayit kayit : kayitlar) {
            if (kategori != null && !kategori.equals(kayit.ani.renkKategorisi)) continue;
            if (temelRenk != null && !temelRenk.equals(kayit.temelRenk)) continue;
            if (sorgu.isEmpty() || kayit.not.contains(sorgu) || kayit.duygu.contains(sorgu)) {
                sonuc.add(kayit.ani);
            }
        }
        return sonuc;
    }

    // Örneğin “Palandöken” ile “PALANDOKEN”, “ı” ile “i” eşleşir.
    private static String sadelestir(CharSequence deger) {
        if (deger == null) {
            return "";
        }
        String kucuk = deger.toString().toLowerCase(TURKCE).replace('ı', 'i');
        String ayrik = Normalizer.normalize(kucuk, Normalizer.Form.NFD);
        String sade = ISARETLER.matcher(ayrik).replaceAll("");
        return BOSLUKLAR.matcher(sade).replaceAll(" ").trim();
    }
}
