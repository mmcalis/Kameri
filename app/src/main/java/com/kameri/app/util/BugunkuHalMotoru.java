package com.kameri.app.util;

import android.graphics.Bitmap;
import android.graphics.BlurMaskFilter;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorMatrix;
import android.graphics.ColorMatrixColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.Shader;

import java.util.Calendar;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Random;

public class BugunkuHalMotoru {

    public static class SehirVakit {
        public final boolean geceMi;
        public final boolean gunBatimiMi;
        public final String gunBatimiMetni;

        public SehirVakit(boolean geceMi, boolean gunBatimiMi, String gunBatimiMetni) {
            this.geceMi = geceMi;
            this.gunBatimiMi = gunBatimiMi;
            this.gunBatimiMetni = gunBatimiMetni;
        }
    }

    // Turkiye illerinin yaklasik dogu boylamlari (UTC+3 gunes saati farki icin)
    private static final Map<String, Double> SEHIR_BOYLAMLARI = new HashMap<>();

    static {
        SEHIR_BOYLAMLARI.put("adana", 35.3);
        SEHIR_BOYLAMLARI.put("adiyaman", 38.3);
        SEHIR_BOYLAMLARI.put("afyonkarahisar", 30.5);
        SEHIR_BOYLAMLARI.put("afyon", 30.5);
        SEHIR_BOYLAMLARI.put("agri", 43.1);
        SEHIR_BOYLAMLARI.put("aksaray", 34.0);
        SEHIR_BOYLAMLARI.put("amasya", 35.8);
        SEHIR_BOYLAMLARI.put("ankara", 32.9);
        SEHIR_BOYLAMLARI.put("antalya", 30.7);
        SEHIR_BOYLAMLARI.put("ardahan", 42.7);
        SEHIR_BOYLAMLARI.put("artvin", 41.8);
        SEHIR_BOYLAMLARI.put("aydin", 27.8);
        SEHIR_BOYLAMLARI.put("balikesir", 27.9);
        SEHIR_BOYLAMLARI.put("bartin", 32.3);
        SEHIR_BOYLAMLARI.put("batman", 41.1);
        SEHIR_BOYLAMLARI.put("bayburt", 40.2);
        SEHIR_BOYLAMLARI.put("bilecik", 30.0);
        SEHIR_BOYLAMLARI.put("bingol", 40.5);
        SEHIR_BOYLAMLARI.put("bitlis", 42.1);
        SEHIR_BOYLAMLARI.put("bolu", 31.6);
        SEHIR_BOYLAMLARI.put("burdur", 30.3);
        SEHIR_BOYLAMLARI.put("bursa", 29.1);
        SEHIR_BOYLAMLARI.put("canakkale", 26.4);
        SEHIR_BOYLAMLARI.put("cankiri", 33.6);
        SEHIR_BOYLAMLARI.put("corum", 34.9);
        SEHIR_BOYLAMLARI.put("denizli", 29.1);
        SEHIR_BOYLAMLARI.put("diyarbakir", 40.2);
        SEHIR_BOYLAMLARI.put("duzce", 31.2);
        SEHIR_BOYLAMLARI.put("edirne", 26.6);
        SEHIR_BOYLAMLARI.put("elazig", 39.2);
        SEHIR_BOYLAMLARI.put("erzincan", 39.5);
        SEHIR_BOYLAMLARI.put("erzurum", 41.3);
        SEHIR_BOYLAMLARI.put("eskisehir", 30.5);
        SEHIR_BOYLAMLARI.put("gaziantep", 37.4);
        SEHIR_BOYLAMLARI.put("giresun", 38.4);
        SEHIR_BOYLAMLARI.put("gumushane", 39.5);
        SEHIR_BOYLAMLARI.put("hakkari", 43.7);
        SEHIR_BOYLAMLARI.put("hatay", 36.2);
        SEHIR_BOYLAMLARI.put("igdir", 44.0);
        SEHIR_BOYLAMLARI.put("isparta", 30.6);
        SEHIR_BOYLAMLARI.put("istanbul", 29.0);
        SEHIR_BOYLAMLARI.put("izmir", 27.1);
        SEHIR_BOYLAMLARI.put("kahramanmaras", 36.9);
        SEHIR_BOYLAMLARI.put("karabuk", 32.6);
        SEHIR_BOYLAMLARI.put("karaman", 33.2);
        SEHIR_BOYLAMLARI.put("kars", 43.1);
        SEHIR_BOYLAMLARI.put("kastamonu", 33.8);
        SEHIR_BOYLAMLARI.put("kayseri", 35.5);
        SEHIR_BOYLAMLARI.put("kirikkale", 33.5);
        SEHIR_BOYLAMLARI.put("kirklareli", 27.2);
        SEHIR_BOYLAMLARI.put("kirsehir", 34.2);
        SEHIR_BOYLAMLARI.put("kilis", 37.1);
        SEHIR_BOYLAMLARI.put("kocaeli", 29.9);
        SEHIR_BOYLAMLARI.put("konya", 32.5);
        SEHIR_BOYLAMLARI.put("kutahya", 30.0);
        SEHIR_BOYLAMLARI.put("malatya", 38.3);
        SEHIR_BOYLAMLARI.put("manisa", 27.4);
        SEHIR_BOYLAMLARI.put("mardin", 40.7);
        SEHIR_BOYLAMLARI.put("mersin", 34.6);
        SEHIR_BOYLAMLARI.put("mugla", 28.4);
        SEHIR_BOYLAMLARI.put("mus", 41.5);
        SEHIR_BOYLAMLARI.put("nevsehir", 34.7);
        SEHIR_BOYLAMLARI.put("nigde", 34.7);
        SEHIR_BOYLAMLARI.put("ordu", 37.9);
        SEHIR_BOYLAMLARI.put("osmaniye", 36.2);
        SEHIR_BOYLAMLARI.put("rize", 40.5);
        SEHIR_BOYLAMLARI.put("sakarya", 30.4);
        SEHIR_BOYLAMLARI.put("samsun", 36.3);
        SEHIR_BOYLAMLARI.put("siirt", 41.9);
        SEHIR_BOYLAMLARI.put("sinop", 35.1);
        SEHIR_BOYLAMLARI.put("sivas", 37.0);
        SEHIR_BOYLAMLARI.put("sanliurfa", 38.8);
        SEHIR_BOYLAMLARI.put("sirnak", 42.5);
        SEHIR_BOYLAMLARI.put("tekirdag", 27.5);
        SEHIR_BOYLAMLARI.put("tokat", 36.6);
        SEHIR_BOYLAMLARI.put("trabzon", 39.7);
        SEHIR_BOYLAMLARI.put("tunceli", 39.5);
        SEHIR_BOYLAMLARI.put("usak", 29.4);
        SEHIR_BOYLAMLARI.put("van", 43.4);
        SEHIR_BOYLAMLARI.put("yalova", 29.3);
        SEHIR_BOYLAMLARI.put("yozgat", 34.8);
        SEHIR_BOYLAMLARI.put("zonguldak", 31.8);
    }

    // Aylara gore (~39°K enlemi) yari gun uzunlugu (dakika)
    private static final int[] AYLIK_YARI_GUN_DK = {
            290, 322, 360, 400, 432, 450, 440, 410, 372, 332, 298, 282
    };

    public static SehirVakit sehirVaktiHesapla(String sehirAdi) {
        Calendar cal = Calendar.getInstance();
        int ayIndeks = Math.max(0, Math.min(11, cal.get(Calendar.MONTH)));
        int suAnDakika = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE);

        double boylam = sehirBoylamiBul(sehirAdi);
        // UTC+3 (45°D) meridyeni baz alinarak sehrin yerel ogle ve gun batimi dakikasi
        int gunOrtasiDk = (int) Math.round(720.0 + (45.0 - boylam) * 4.0);
        int yariGunDk = AYLIK_YARI_GUN_DK[ayIndeks];

        int gunDogumuDk = gunOrtasiDk - yariGunDk;
        int gunBatimiDk = gunOrtasiDk + yariGunDk;

        boolean geceMi = (suAnDakika < gunDogumuDk - 20) || (suAnDakika >= gunBatimiDk + 25);
        boolean gunBatimiMi = !geceMi && (
                (suAnDakika >= gunBatimiDk - 45 && suAnDakika < gunBatimiDk + 25)
                        || (suAnDakika >= gunDogumuDk - 20 && suAnDakika < gunDogumuDk + 30)
        );

        String gunBatimiMetni = String.format(Locale.US, "%02d:%02d", (gunBatimiDk / 60) % 24, gunBatimiDk % 60);
        return new SehirVakit(geceMi, gunBatimiMi, gunBatimiMetni);
    }

    private static double sehirBoylamiBul(String sehirAdi) {
        if (sehirAdi == null || sehirAdi.trim().isEmpty()) {
            return 35.0;
        }
        String anahtar = sehirAnahtari(sehirAdi);
        Double dogrudan = SEHIR_BOYLAMLARI.get(anahtar);
        if (dogrudan != null) {
            return dogrudan;
        }
        for (Map.Entry<String, Double> entry : SEHIR_BOYLAMLARI.entrySet()) {
            if (anahtar.contains(entry.getKey())) {
                return entry.getValue();
            }
        }
        return 35.0;
    }

    private static String sehirAnahtari(String metin) {
        String s = metin.toLowerCase(Locale.forLanguageTag("tr")).trim();
        return s.replace('ı', 'i')
                .replace('ğ', 'g')
                .replace('ü', 'u')
                .replace('ş', 's')
                .replace('ö', 'o')
                .replace('ç', 'c');
    }

    public static Bitmap yerelEfektUygula(Bitmap orijinal, String kategori, boolean geceMi) {
        return yerelEfektUygula(orijinal, kategori, geceMi, true, "", "");
    }

    public static Bitmap yerelEfektUygula(Bitmap orijinal, String kategori, boolean geceMi, boolean karYagiyor) {
        return yerelEfektUygula(orijinal, kategori, geceMi, karYagiyor, "", "");
    }

    public static Bitmap yerelEfektUygula(Bitmap orijinal, String kategori, boolean geceMi, boolean karYagiyor, String havaAciklama) {
        return yerelEfektUygula(orijinal, kategori, geceMi, karYagiyor, havaAciklama, "");
    }

    public static Bitmap yerelEfektUygula(Bitmap orijinal, String kategori, boolean geceMi, boolean karYagiyor, String havaAciklama, String sehirAdi) {
        return isle(orijinal, kategori, geceMi, karYagiyor, havaAciklama, sehirAdi, true);
    }

    public enum Ornek { YAGMUR, KAR, BULUT, GECE }

    // Elle seçilen önizleme, cihazın saatinden ve hava servisinden bağımsızdır.
    public static Bitmap ornekUygula(Bitmap fotograf, Ornek secim) {
        switch (secim) {
            case YAGMUR: return isle(fotograf, "Yağmurlu", false, false, "Yağmurlu", "", false);
            case KAR: return isle(fotograf, "Karlı", false, true, "Karlı", "", false);
            case BULUT: return isle(fotograf, "Bulutlu", false, false, "Çok bulutlu", "", false);
            case GECE: return isle(fotograf, "Gece", true, false, "", "", false);
            default: throw new IllegalArgumentException();
        }
    }

    private static Bitmap isle(Bitmap orijinal, String kategori, boolean geceMi,
                               boolean karYagiyor, String havaAciklama, String sehirAdi,
                               boolean sehirSaatiniKullan) {
        if (orijinal == null) return null;

        int genislik = orijinal.getWidth();
        int yukseklik = orijinal.getHeight();
        String kat = kategori != null ? kategori : "";

        Calendar cal = Calendar.getInstance();
        int saat = cal.get(Calendar.HOUR_OF_DAY);

        SehirVakit vakit = sehirSaatiniKullan ? sehirVaktiHesapla(sehirAdi)
                : new SehirVakit(false, false, "");
        boolean gercekGece = geceMi || kat.contains("Gece") || vakit.geceMi;
        boolean gunBatimiMi = !gercekGece && vakit.gunBatimiMi;

        Locale tr = Locale.forLanguageTag("tr");
        String havaKucuk = havaAciklama != null ? havaAciklama.toLowerCase(tr) : "";

        boolean kapaliHava = kat.contains("Yağmur")
                || karYagiyor
                || havaKucuk.contains("kapalı")
                || havaKucuk.contains("çok bulutlu")
                || havaKucuk.contains("sis")
                || havaKucuk.contains("yağmur")
                || havaKucuk.contains("sağanak")
                || havaKucuk.contains("fırtına");

        boolean parcaliBulutlu = !kapaliHava && (havaKucuk.contains("parçalı") || havaKucuk.contains("az bulutlu") || havaKucuk.contains("bulut"));
        boolean fotografKaranlik = karanlikFotoMu(orijinal);

        Bitmap islenecek;
        if (!gercekGece && !gunBatimiMi && fotografKaranlik) {
            islenecek = geceyiGunduzeCevir(orijinal, kapaliHava);
        } else if (gunBatimiMi && fotografKaranlik) {
            islenecek = geceyiGunBatiminaCevir(orijinal, kapaliHava);
        } else {
            islenecek = orijinal;
        }

        Bitmap sonuc = Bitmap.createBitmap(genislik, yukseklik, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(sonuc);

        // 1. Hava ve vakte uygun renk matrisini uygula
        Paint renkPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        renkPaint.setColorFilter(new ColorMatrixColorFilter(
                renkMatrisiGetir(kat, gercekGece, gunBatimiMi, kapaliHava, fotografKaranlik)
        ));
        canvas.drawBitmap(islenecek, 0, 0, renkPaint);

        // 2. Karli veya 0°C alti havada tam cozunurluklu, piksel bozulmasiz kar ortusu uygula
        if (kat.contains("Kar")) {
            tamCozunurlukKarUygula(sonuc, islenecek, gercekGece || (fotografKaranlik && !gunBatimiMi));
        }

        // 3. Vakte ve havaya gore dogal gokyuzu ve isik atmosferi
        if (gercekGece) {
            if (!fotografKaranlik) {
                geceAtmosferiCiz(canvas, genislik, yukseklik);
            }
        } else if (gunBatimiMi) {
            gunBatimiAtmosferiCiz(canvas, genislik, yukseklik, kapaliHava, fotografKaranlik);
        } else if (kapaliHava) {
            kapaliHavaAtmosferiCiz(canvas, genislik, yukseklik);
        } else {
            float isikYogunlugu = parcaliBulutlu ? 0.55f : 0.85f;
            gunIsigiCiz(canvas, genislik, yukseklik, saat, isikYogunlugu);
        }

        // 4. Yagis katmanlari
        if (kat.contains("Kar")) {
            karEfektiCiz(canvas, genislik, yukseklik, gercekGece, karYagiyor);
        } else if (kat.contains("Yağmur")) {
            yagmurEfektiCiz(canvas, genislik, yukseklik);
        }

        return sonuc;
    }

    private static boolean karanlikFotoMu(Bitmap bmp) {
        int w = bmp.getWidth();
        int h = bmp.getHeight();
        int adimX = Math.max(1, w / 24);
        int adimY = Math.max(1, h / 24);
        long toplam = 0;
        int sayac = 0;
        for (int y = 0; y < h; y += adimY) {
            for (int x = 0; x < w; x += adimX) {
                int p = bmp.getPixel(x, y);
                toplam += (Color.red(p) + Color.green(p) + Color.blue(p)) / 3;
                sayac++;
            }
        }
        return sayac > 0 && (toplam / sayac) < 92;
    }

    private static Bitmap geceyiGunduzeCevir(Bitmap kaynak, boolean kapaliHava) {
        int w = kaynak.getWidth();
        int h = kaynak.getHeight();
        int[] pikseller = new int[w * h];
        kaynak.getPixels(pikseller, 0, w, 0, 0, w, h);

        int[] gammaTablo = new int[256];
        for (int i = 0; i < 256; i++) {
            double norm = i / 255.0;
            double gamma = Math.pow(norm, 0.62);
            double golgeKoruma = Math.min(1.0, norm / 0.14);
            double karisim = golgeKoruma * 0.78;
            double sonucDeger = norm * (1.0 - karisim) + gamma * karisim;
            gammaTablo[i] = Math.min(255, Math.max(0, (int) Math.round(sonucDeger * 255.0)));
        }

        for (int y = 0; y < h; y++) {
            float yOran = (float) y / h;
            int gokR = kapaliHava ? (int) (152 + yOran * 38) : (int) (115 + yOran * 72);
            int gokG = kapaliHava ? (int) (162 + yOran * 34) : (int) (170 + yOran * 50);
            int gokB = kapaliHava ? (int) (176 + yOran * 28) : (int) (232 + yOran * 18);

            for (int x = 0; x < w; x++) {
                int idx = y * w + x;
                int c = pikseller[idx];
                int a = (c >> 24) & 0xFF;
                int origR = (c >> 16) & 0xFF;
                int origG = (c >> 8) & 0xFF;
                int origB = c & 0xFF;

                int origParlaklik = (origR + origG + origB) / 3;
                int r = gammaTablo[origR];
                int g = gammaTablo[origG];
                int b = gammaTablo[origB];

                if (yOran < 0.48f && origParlaklik < 78) {
                    float dikeyGecis = smoothstep(0.48f, 0.0f, yOran);
                    float karanlikGecis = smoothstep(78f, 15f, origParlaklik);
                    float gokKarisim = Math.min(0.75f, dikeyGecis * karanlikGecis * 0.88f);

                    r = (int) (r + (gokR - r) * gokKarisim);
                    g = (int) (g + (gokG - g) * gokKarisim);
                    b = (int) (b + (gokB - b) * gokKarisim);
                }

                pikseller[idx] = (a << 24) | (r << 16) | (g << 8) | b;
            }
        }

        Bitmap aydinlik = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        aydinlik.setPixels(pikseller, 0, w, 0, 0, w, h);
        return aydinlik;
    }

    private static Bitmap geceyiGunBatiminaCevir(Bitmap kaynak, boolean kapaliHava) {
        int w = kaynak.getWidth();
        int h = kaynak.getHeight();
        int[] pikseller = new int[w * h];
        kaynak.getPixels(pikseller, 0, w, 0, 0, w, h);

        int[] gammaTablo = new int[256];
        for (int i = 0; i < 256; i++) {
            double norm = i / 255.0;
            double gamma = Math.pow(norm, 0.78);
            double golgeKoruma = Math.min(1.0, norm / 0.12);
            double karisim = golgeKoruma * 0.65;
            double sonucDeger = norm * (1.0 - karisim) + gamma * karisim;
            gammaTablo[i] = Math.min(255, Math.max(0, (int) Math.round(sonucDeger * 255.0)));
        }

        for (int y = 0; y < h; y++) {
            float yOran = (float) y / h;
            float ufukOran = Math.min(1f, yOran / 0.54f);

            int gokR = kapaliHava
                    ? (int) (72 + ufukOran * 78)
                    : (int) (46 + ufukOran * 172);
            int gokG = kapaliHava
                    ? (int) (80 + ufukOran * 54)
                    : (int) (62 + ufukOran * 72);
            int gokB = kapaliHava
                    ? (int) (102 + ufukOran * 28)
                    : (int) (112 - ufukOran * 22);

            for (int x = 0; x < w; x++) {
                int idx = y * w + x;
                int c = pikseller[idx];
                int a = (c >> 24) & 0xFF;
                int origR = (c >> 16) & 0xFF;
                int origG = (c >> 8) & 0xFF;
                int origB = c & 0xFF;

                int origParlaklik = (origR + origG + origB) / 3;
                int r = gammaTablo[origR];
                int g = gammaTablo[origG];
                int b = gammaTablo[origB];

                if (yOran < 0.54f && origParlaklik < 76) {
                    float dikeyGecis = smoothstep(0.54f, 0.02f, yOran);
                    float karanlikGecis = smoothstep(76f, 12f, origParlaklik);
                    float gokKarisim = Math.min(0.80f, dikeyGecis * karanlikGecis * 0.90f);

                    r = (int) (r + (gokR - r) * gokKarisim);
                    g = (int) (g + (gokG - g) * gokKarisim);
                    b = (int) (b + (gokB - b) * gokKarisim);
                }

                pikseller[idx] = (a << 24) | (r << 16) | (g << 8) | b;
            }
        }

        Bitmap alacakaranlik = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        alacakaranlik.setPixels(pikseller, 0, w, 0, 0, w, h);
        return alacakaranlik;
    }

    private static void tamCozunurlukKarUygula(Bitmap hedef, Bitmap kaynak, boolean karanlikSahne) {
        int w = hedef.getWidth();
        int h = hedef.getHeight();
        int[] kaynakPiksel = new int[w * h];
        int[] hedefPiksel = new int[w * h];
        kaynak.getPixels(kaynakPiksel, 0, w, 0, 0, w, h);
        hedef.getPixels(hedefPiksel, 0, w, 0, 0, w, h);

        int[] karAlpha = new int[w * h];

        for (int y = 0; y < h; y++) {
            float yOran = (float) y / h;
            float altBolge = smoothstep(0.32f, 0.82f, yOran);

            for (int x = 0; x < w; x++) {
                int idx = y * w + x;
                int c = kaynakPiksel[idx];
                int r = (c >> 16) & 0xFF;
                int g = (c >> 8) & 0xFF;
                int b = c & 0xFF;

                int parlaklik = (r + g + b) / 3;

                // 1. Yesillikler (agac, cim, park) uzerinde kar birikimi
                float yesilFark = Math.max(0f, g - Math.max(r, b));
                float yesilKar = smoothstep(5f, 28f, yesilFark) * 0.85f;

                // 2. Zemin, catilar ve yamaclarda kar ortusu
                float golgeFiltresi = smoothstep(32f, 88f, parlaklik);
                float parlakFiltresi = 1f - smoothstep(212f, 248f, parlaklik);
                float zeminKar = altBolge * golgeFiltresi * parlakFiltresi * 0.64f;

                // 3. Karanlik dag/tepe siluetlerinin ust sirt cizgisi ve alt etekleri
                float siluetKar = 0f;
                if (yOran > 0.35f && y >= 4) {
                    int ustC = kaynakPiksel[(y - 4) * w + x];
                    int ustParlaklik = (((ustC >> 16) & 0xFF) + ((ustC >> 8) & 0xFF) + (ustC & 0xFF)) / 3;
                    if (ustParlaklik - parlaklik > 18) {
                        siluetKar = smoothstep(18f, 58f, ustParlaklik - parlaklik) * 0.78f;
                    }
                    if (yOran > 0.64f && parlaklik < 45) {
                        siluetKar = Math.max(siluetKar, smoothstep(0.64f, 0.95f, yOran) * 0.42f);
                    }
                }

                float karOrani = Math.max(yesilKar, Math.max(zeminKar, siluetKar));

                if (r > 180 && (r - b) > 45) {
                    karOrani *= 0.22f;
                }

                karAlpha[idx] = Math.min(220, Math.max(0, Math.round(karOrani * (karanlikSahne ? 175f : 228f))));
            }
        }

        int[] gecici = new int[w * h];
        for (int y = 0; y < h; y++) {
            int satirBas = y * w;
            for (int x = 0; x < w; x++) {
                int x0 = Math.max(0, x - 2);
                int x1 = Math.max(0, x - 1);
                int x3 = Math.min(w - 1, x + 1);
                int x4 = Math.min(w - 1, x + 2);
                gecici[satirBas + x] = (karAlpha[satirBas + x0]
                        + karAlpha[satirBas + x1]
                        + karAlpha[satirBas + x]
                        + karAlpha[satirBas + x3]
                        + karAlpha[satirBas + x4]) / 5;
            }
        }

        int karR = karanlikSahne ? 210 : 244;
        int karG = karanlikSahne ? 224 : 249;
        int karB = karanlikSahne ? 245 : 255;

        for (int y = 0; y < h; y++) {
            int y0 = Math.max(0, y - 2) * w;
            int y1 = Math.max(0, y - 1) * w;
            int y2 = y * w;
            int y3 = Math.min(h - 1, y + 1) * w;
            int y4 = Math.min(h - 1, y + 2) * w;

            for (int x = 0; x < w; x++) {
                int yumusakAlpha = (gecici[y0 + x] + gecici[y1 + x] + gecici[y2 + x] + gecici[y3 + x] + gecici[y4 + x]) / 5;
                if (yumusakAlpha > 3) {
                    float oran = yumusakAlpha / 255f;
                    int idx = y2 + x;
                    int hc = hedefPiksel[idx];
                    int a = (hc >> 24) & 0xFF;
                    int r = (hc >> 16) & 0xFF;
                    int g = (hc >> 8) & 0xFF;
                    int b = hc & 0xFF;

                    int yeniR = (int) (r + (karR - r) * oran);
                    int yeniG = (int) (g + (karG - g) * oran);
                    int yeniB = (int) (b + (karB - b) * oran);
                    hedefPiksel[idx] = (a << 24) | (yeniR << 16) | (yeniG << 8) | yeniB;
                }
            }
        }

        hedef.setPixels(hedefPiksel, 0, w, 0, 0, w, h);
    }

    private static void gunBatimiAtmosferiCiz(Canvas canvas, int w, int h, boolean kapaliHava, boolean fotografKaranlik) {
        int ustAlpha = fotografKaranlik ? (kapaliHava ? 70 : 55) : (kapaliHava ? 125 : 110);
        int ufukAlpha = fotografKaranlik ? (kapaliHava ? 30 : 48) : (kapaliHava ? 35 : 62);

        Paint gokyuzu = new Paint();
        gokyuzu.setShader(new LinearGradient(
                0, 0, 0, h * 0.65f,
                new int[]{
                        Color.argb(ustAlpha, 24, 38, 74),
                        Color.argb(ufukAlpha, 220, 122, 72),
                        Color.argb(0, 220, 122, 72)
                },
                new float[]{0f, 0.55f, 1f},
                Shader.TileMode.CLAMP
        ));
        canvas.drawRect(0, 0, w, h * 0.65f, gokyuzu);
    }

    private static void gunIsigiCiz(Canvas canvas, int w, int h, int saat, float yogunluk) {
        float merkezX = (saat < 11) ? (w * 0.18f) : (w * 0.55f);
        float merkezY = (saat < 11) ? (h * 0.10f) : (h * 0.02f);

        int icRenk = (saat < 11)
                ? Color.argb(Math.round(95 * yogunluk), 255, 248, 215)
                : Color.argb(Math.round(105 * yogunluk), 255, 253, 235);
        int ortaRenk = Color.argb(Math.round(35 * yogunluk), 255, 242, 195);
        int disRenk = Color.argb(0, 255, 238, 180);

        Paint gunesPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        float yaricap = Math.max(w, h) * 0.75f;
        gunesPaint.setShader(new RadialGradient(
                merkezX, merkezY, yaricap,
                new int[]{icRenk, ortaRenk, disRenk},
                new float[]{0f, 0.42f, 1f},
                Shader.TileMode.CLAMP
        ));
        canvas.drawRect(0, 0, w, h, gunesPaint);
    }

    private static void kapaliHavaAtmosferiCiz(Canvas canvas, int w, int h) {
        Paint bulutPaint = new Paint();
        bulutPaint.setShader(new LinearGradient(
                0, 0, 0, h * 0.45f,
                Color.argb(85, 78, 90, 104),
                Color.argb(0, 78, 90, 104),
                Shader.TileMode.CLAMP
        ));
        canvas.drawRect(0, 0, w, h * 0.45f, bulutPaint);
    }

    private static ColorMatrix renkMatrisiGetir(String kat, boolean geceMi, boolean gunBatimiMi, boolean kapaliHava, boolean fotografKaranlik) {
        ColorMatrix cm = new ColorMatrix();

        if (kat.contains("Kar")) {
            cm.setSaturation(0.88f);
            cm.postConcat(new ColorMatrix(new float[]{
                    0.96f, 0, 0, 0, -2,
                    0, 1.00f, 0, 0, 0,
                    0, 0, 1.10f, 0, 5,
                    0, 0, 0, 1, 0
            }));
        } else if (kapaliHava) {
            cm.setSaturation(0.76f);
            cm.postConcat(new ColorMatrix(new float[]{
                    0.91f, 0, 0, 0, -5,
                    0, 0.94f, 0, 0, -3,
                    0, 0, 1.02f, 0, 2,
                    0, 0, 0, 1, 0
            }));
        } else if (kat.contains("Güneş") && !geceMi) {
            cm.setSaturation(1.18f);
            cm.postConcat(new ColorMatrix(new float[]{
                    1.07f, 0, 0, 0, 2,
                    0, 1.04f, 0, 0, 1,
                    0, 0, 0.95f, 0, -3,
                    0, 0, 0, 1, 0
            }));
        } else {
            cm.setSaturation(1.06f);
        }

        if (gunBatimiMi && !fotografKaranlik) {
            cm.postConcat(new ColorMatrix(new float[]{
                    0.86f, 0, 0, 0, 2,
                    0, 0.78f, 0, 0, -3,
                    0, 0, 0.82f, 0, -2,
                    0, 0, 0, 1, 0
            }));
        }

        if (geceMi && !fotografKaranlik) {
            cm.postConcat(new ColorMatrix(new float[]{
                    0.28f, 0, 0, 0, -12,
                    0, 0.31f, 0, 0, -8,
                    0, 0, 0.44f, 0, -2,
                    0, 0, 0, 1, 0
            }));
        }

        return cm;
    }

    private static void geceAtmosferiCiz(Canvas canvas, int w, int h) {
        Paint gokyuzu = new Paint();
        gokyuzu.setShader(new LinearGradient(
                0, 0, 0, h * 0.50f,
                Color.argb(205, 4, 8, 18),
                Color.argb(0, 4, 8, 18),
                Shader.TileMode.CLAMP
        ));
        canvas.drawRect(0, 0, w, h * 0.50f, gokyuzu);

        Paint vignette = new Paint();
        float yaricap = Math.max(w, h) * 0.82f;
        vignette.setShader(new RadialGradient(
                w / 2f, h / 2f, yaricap,
                new int[]{
                        Color.argb(0, 0, 4, 12),
                        Color.argb(140, 2, 5, 14)
                },
                new float[]{0.38f, 1f},
                Shader.TileMode.CLAMP
        ));
        canvas.drawRect(0, 0, w, h, vignette);
    }

    private static void karEfektiCiz(Canvas canvas, int w, int h, boolean geceMi, boolean yogunYagis) {
        Random rnd = new Random(w * 31L + h);
        float olcek = Math.min(w, h) / 600f;

        int inceAdet = yogunYagis ? 220 : 65;
        int buyukAdet = yogunYagis ? 35 : 12;

        Paint inceKar = new Paint(Paint.ANTI_ALIAS_FLAG);
        inceKar.setColor(Color.WHITE);
        for (int i = 0; i < inceAdet; i++) {
            float x = rnd.nextFloat() * w;
            float y = rnd.nextFloat() * h;
            float r = (0.7f + rnd.nextFloat() * 1.2f) * olcek;
            inceKar.setAlpha(geceMi ? (55 + rnd.nextInt(75)) : (90 + rnd.nextInt(95)));
            canvas.drawCircle(x, y, r, inceKar);
        }

        Paint yumusakKar = new Paint(Paint.ANTI_ALIAS_FLAG);
        yumusakKar.setColor(Color.WHITE);
        yumusakKar.setMaskFilter(new BlurMaskFilter(Math.max(1.5f, 2.0f * olcek), BlurMaskFilter.Blur.NORMAL));
        for (int i = 0; i < buyukAdet; i++) {
            float x = rnd.nextFloat() * w;
            float y = rnd.nextFloat() * h;
            float r = (1.5f + rnd.nextFloat() * 1.8f) * olcek;
            yumusakKar.setAlpha(geceMi ? (45 + rnd.nextInt(55)) : (65 + rnd.nextInt(70)));
            canvas.drawCircle(x, y, r, yumusakKar);
        }
    }

    private static void yagmurEfektiCiz(Canvas canvas, int w, int h) {
        Random rnd = new Random(w * 17L + h);
        float olcek = Math.min(w, h) / 600f;
        Paint damlaPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        damlaPaint.setColor(Color.rgb(215, 230, 245));
        damlaPaint.setStrokeCap(Paint.Cap.ROUND);

        for (int i = 0; i < 260; i++) {
            float x = rnd.nextFloat() * w;
            float y = rnd.nextFloat() * h;
            float uzunluk = (16f + rnd.nextFloat() * 26f) * olcek;
            float egimX = -uzunluk * 0.22f;
            damlaPaint.setStrokeWidth((0.9f + rnd.nextFloat() * 1.1f) * olcek);
            damlaPaint.setAlpha(60 + rnd.nextInt(95));
            canvas.drawLine(x, y, x + egimX, y + uzunluk, damlaPaint);
        }
    }

    private static float smoothstep(float kenar0, float kenar1, float x) {
        if (kenar0 == kenar1) return x < kenar0 ? 0f : 1f;
        float t = (x - kenar0) / (kenar1 - kenar0);
        t = Math.max(0f, Math.min(1f, t));
        return t * t * (3f - 2f * t);
    }
}