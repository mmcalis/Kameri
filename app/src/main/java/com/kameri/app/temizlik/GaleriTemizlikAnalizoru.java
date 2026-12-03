package com.kameri.app.temizlik; // <-- Kendi paket adina gore guncelle!

import android.graphics.Bitmap;
import android.graphics.Color;

import java.util.Locale;

/**
 * Kameri - O6: Cihaz uzerinde (offline) ekran goruntusu ve bulaniklik tespit sinifi.
 * Veritabanindaki 'temizlik_onerileri' tablosuna (tur, skor) veri uretir.
 */
public class GaleriTemizlikAnalizoru {

    // Bulaniklik esik degeri: Bu degerin altindaki varyanslar "bulanik" kabul edilir.
    // Gercek cihaz testlerinde fotograflara gore (orn. 80.0 - 150.0 arasi) ince ayar yapilabilir.
    public static final double BULANIKLIK_ESIGI = 100.0;

    // Hiz ve bellek (RAM) tasarrufu icin analiz oncesi goruntu bu boyuta kucultulur.
    private static final int ANALIZ_BOYUTU = 256;

    /**
     * Analiz sonucunu tasiyan basit veri modeli.
     * SQLite 'temizlik_onerileri' tablosundaki (tur, skor) alanlarina karsilik gelir.
     */
    public static class AnalizSonucu {
        public final String tur;     // "ekran_goruntusu", "bulanik" veya "temiz"
        public final double skor;    // Bulaniklik varyans skoru (veya ekran goruntusu icin 1.0)
        public final boolean silmeOnerisi;

        public AnalizSonucu(String tur, double skor, boolean silmeOnerisi) {
            this.tur = tur;
            this.skor = skor;
            this.silmeOnerisi = silmeOnerisi;
        }
    }

    /**
     * 1. ADIM: Dosya yolu/adina ve istege bagli ekran cozunurlugune bakarak
     * gorselin ekran goruntusu (screenshot) olup olmadigini tespit eder.
     */
    public static boolean ekranGoruntusuMu(String dosyaYoluVeyaAdi) {
        if (dosyaYoluVeyaAdi == null) {
            return false;
        }
        String kucuk = dosyaYoluVeyaAdi.toLowerCase(Locale.ROOT);
        return kucuk.contains("screenshot")
                || kucuk.contains("screenshots")
                || kucuk.contains("ekran_goruntusu")
                || kucuk.contains("screen_");
    }

    /**
     * 2. ADIM: Laplacian Varyansi yontemiyle goruntunun netlik/bulaniklik skorunu hesaplar.
     * Skor ne kadar DUSUKSE goruntu o kadar BULANIKTIR.
     */
    public static double bulaniklikSkoruHesapla(Bitmap orijinalBitmap) {
        if (orijinalBitmap == null) {
            return 0.0;
        }

        // 1) Goruntuyu hizli islemek icin kucult
        Bitmap kucukBitmap = bitmapKucult(orijinalBitmap, ANALIZ_BOYUTU);
        int genislik = kucukBitmap.getWidth();
        int yukseklik = kucukBitmap.getHeight();

        // 2) Piksel renklerini gri tona (0-255 parlaklik) cevir
        int[][] griMatris = new int[yukseklik][genislik];
        for (int y = 0; y < yukseklik; y++) {
            for (int x = 0; x < genislik; x++) {
                int piksel = kucukBitmap.getPixel(x, y);
                int r = Color.red(piksel);
                int g = Color.green(piksel);
                int b = Color.blue(piksel);
                // Insan gozunun parlaklik algisina uygun standart gri donusum formulu
                griMatris[y][x] = (int) (0.299 * r + 0.587 * g + 0.114 * b);
            }
        }

        // 3) 3x3 Laplacian filtresi uygula (Kenar keskinligini olcer)
        // Cekirdek: [ 0,  1,  0 ]
        //           [ 1, -4,  1 ]
        //           [ 0,  1,  0 ]
        int pikselSayisi = (genislik - 2) * (yukseklik - 2);
        if (pikselSayisi <= 0) {
            return 0.0;
        }

        double toplam = 0.0;
        double kareToplam = 0.0;

        for (int y = 1; y < yukseklik - 1; y++) {
            for (int x = 1; x < genislik - 1; x++) {
                int laplacian = griMatris[y - 1][x]
                        + griMatris[y + 1][x]
                        + griMatris[y][x - 1]
                        + griMatris[y][x + 1]
                        - (4 * griMatris[y][x]);

                toplam += laplacian;
                kareToplam += (double) laplacian * laplacian;
            }
        }

        // 4) Varyans hesapla: Var(X) = E[X^2] - (E[X])^2
        double ortalama = toplam / pikselSayisi;
        double varyans = (kareToplam / pikselSayisi) - (ortalama * ortalama);

        // Kopya bitmap olusturduysak bellekten temizle
        if (kucukBitmap != orijinalBitmap) {
            kucukBitmap.recycle();
        }

        return varyans;
    }

    /**
     * Ana giris noktasi: Bir fotografi hem ekran goruntusu hem bulaniklik acisindan degerlendirir.
     */
    public static AnalizSonucu fotografiAnalizEt(String dosyaYolu, Bitmap bitmap) {
        if (ekranGoruntusuMu(dosyaYolu)) {
            return new AnalizSonucu("ekran_goruntusu", 1.0, true);
        }

        double skor = bulaniklikSkoruHesapla(bitmap);
        if (skor < BULANIKLIK_ESIGI) {
            return new AnalizSonucu("bulanik", skor, true);
        }

        return new AnalizSonucu("temiz", skor, false);
    }

    /**
     * Orani koruyarak Bitmap'i en uzun kenari maxBoyut olacak sekilde kucultur.
     */
    private static Bitmap bitmapKucult(Bitmap kaynak, int maxBoyut) {
        int w = kaynak.getWidth();
        int h = kaynak.getHeight();
        if (w <= maxBoyut && h <= maxBoyut) {
            return kaynak;
        }
        float oran = Math.min((float) maxBoyut / w, (float) maxBoyut / h);
        int yeniW = Math.max(3, Math.round(w * oran));
        int yeniH = Math.max(3, Math.round(h * oran));
        return Bitmap.createScaledBitmap(kaynak, yeniW, yeniH, true);
    }
}