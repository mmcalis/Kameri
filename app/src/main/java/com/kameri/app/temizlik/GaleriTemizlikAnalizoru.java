package com.kameri.app.temizlik;

import android.content.ContentResolver;
import android.content.res.AssetFileDescriptor;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.net.Uri;

import com.google.android.gms.tasks.Tasks;
import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.face.Face;
import com.google.mlkit.vision.face.FaceDetection;
import com.google.mlkit.vision.face.FaceDetector;
import com.google.mlkit.vision.face.FaceDetectorOptions;

import java.io.InputStream;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/**
 * Kameri - O6: Cihaz uzerinde (offline) ekran goruntusu, indirilen gorsel,
 * 3x3 Crete algisal bulaniklik, benzer kare ve ML Kit yuz tespit sinifi.
 */
public class GaleriTemizlikAnalizoru {

    // 0-100 algisal netlik olceginde esik deger: 42.0 alti "bulanik" kabul edilir.
    public static final double BULANIKLIK_ESIGI = 42.0;

    // 64-bit dHash Hamming mesafesi: 8 ve alti fark "benzer" kare sayilir.
    public static final int BENZERLIK_ESIGI = 8;

    // Ince detaylari korumak icin analiz boyutu.
    public static final int ANALIZ_BOYUTU = 512;

    public static class AnalizSonucu {
        public final String tur;     // "ekran_goruntusu", "indirilen", "bulanik", "benzer" veya "temiz"
        public final double skor;
        public final boolean silmeOnerisi;

        public AnalizSonucu(String tur, double skor, boolean silmeOnerisi) {
            this.tur = tur;
            this.skor = skor;
            this.silmeOnerisi = silmeOnerisi;
        }
    }

    /** Cihaz ici (offline) hizli yuz algilayici olusturur. */
    public static FaceDetector yuzAlgilayiciOlustur() {
        FaceDetectorOptions options = new FaceDetectorOptions.Builder()
                .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_FAST)
                .setMinFaceSize(0.1f)
                .build();
        return FaceDetection.getClient(options);
    }

    /** Gorselde insan yuzu olup olmadigini cihaz icinde (internetsiz) kontrol eder. */
    public static boolean yuzVarMi(FaceDetector detector, Bitmap bitmap) {
        if (detector == null || bitmap == null) {
            return false;
        }
        try {
            InputImage image = InputImage.fromBitmap(bitmap, 0);
            List<Face> faces = Tasks.await(detector.process(image));
            return faces != null && !faces.isEmpty();
        } catch (Exception e) {
            return false;
        }
    }

    public static boolean ekranGoruntusuMu(String dosyaYoluVeyaAdi) {
        return ekranGoruntusuMu(dosyaYoluVeyaAdi, null);
    }

    public static boolean ekranGoruntusuMu(String dosyaAdi, String klasorYolu) {
        String birlesik = ((dosyaAdi != null ? dosyaAdi : "") + " " + (klasorYolu != null ? klasorYolu : ""))
                .toLowerCase(Locale.ROOT);
        if (birlesik.trim().isEmpty()) {
            return false;
        }
        return birlesik.contains("screenshot")
                || birlesik.contains("screenshots")
                || birlesik.contains("ekran_goruntusu")
                || birlesik.contains("ekran görüntüsü")
                || birlesik.contains("ekran goruntusu")
                || birlesik.contains("screencap")
                || birlesik.contains("screen_");
    }

    public static boolean indirilenGorselMi(String dosyaAdi, String klasorYolu) {
        return indirilenGorselMi(dosyaAdi, klasorYolu, null, null);
    }

    public static boolean indirilenGorselMi(String dosyaAdi, String klasorYolu, String bucketAdi) {
        return indirilenGorselMi(dosyaAdi, klasorYolu, bucketAdi, null);
    }

    public static boolean indirilenGorselMi(String dosyaAdi, String klasorYolu, String bucketAdi, String mimeType) {
        String yol = klasorYolu != null ? ("/" + klasorYolu.toLowerCase(Locale.ROOT).replace('\\', '/') + "/") : "";
        String bucket = bucketAdi != null ? bucketAdi.toLowerCase(Locale.ROOT).trim() : "";
        String ad = dosyaAdi != null ? dosyaAdi.toLowerCase(Locale.ROOT).trim() : "";
        String mime = mimeType != null ? mimeType.toLowerCase(Locale.ROOT).trim() : "";

        if (ad.endsWith(".webp") || mime.contains("webp")) {
            return true;
        }

        if (yol.contains("/download/")
                || yol.contains("/downloads/")
                || yol.contains("/indirilen")
                || yol.contains("/chrome/")
                || yol.contains("/whatsapp/")
                || yol.contains("/telegram/")
                || yol.contains("/instagram/")
                || yol.contains("/twitter/")
                || yol.contains("/pinterest/")
                || yol.contains("/reddit/")
                || yol.contains("/facebook/")) {
            return true;
        }

        if (bucket.contains("download")
                || bucket.contains("indirilen")
                || bucket.contains("whatsapp")
                || bucket.contains("telegram")
                || bucket.contains("instagram")
                || bucket.contains("twitter")
                || bucket.contains("pinterest")
                || bucket.contains("reddit")
                || bucket.contains("chrome")) {
            return true;
        }

        return ad.startsWith("download")
                || ad.startsWith("indir")
                || ad.startsWith("images.")
                || ad.startsWith("images (")
                || ad.startsWith("images_")
                || ad.startsWith("fb_img_")
                || ad.startsWith("received_")
                || ad.contains("-wa0");
    }

    public static boolean uriOkunabilirMi(ContentResolver resolver, Uri uri) {
        if (resolver == null || uri == null) {
            return false;
        }
        try (AssetFileDescriptor afd = resolver.openAssetFileDescriptor(uri, "r")) {
            return afd != null;
        } catch (Exception e) {
            return false;
        }
    }

    public static Bitmap kucukBitmapOku(ContentResolver resolver, Uri uri, int maxKenar) {
        if (resolver == null || uri == null) {
            return null;
        }
        try {
            BitmapFactory.Options boyutSecenek = new BitmapFactory.Options();
            boyutSecenek.inJustDecodeBounds = true;
            try (InputStream is = resolver.openInputStream(uri)) {
                if (is == null) return null;
                BitmapFactory.decodeStream(is, null, boyutSecenek);
            }

            if (boyutSecenek.outWidth <= 0 || boyutSecenek.outHeight <= 0) {
                return null;
            }

            int inSampleSize = 1;
            int enUzun = Math.max(boyutSecenek.outWidth, boyutSecenek.outHeight);
            while ((enUzun / inSampleSize) > maxKenar * 2) {
                inSampleSize *= 2;
            }

            BitmapFactory.Options okumaSecenek = new BitmapFactory.Options();
            okumaSecenek.inSampleSize = inSampleSize;
            okumaSecenek.inPreferredConfig = Bitmap.Config.ARGB_8888;

            try (InputStream is = resolver.openInputStream(uri)) {
                if (is == null) return null;
                return BitmapFactory.decodeStream(is, null, okumaSecenek);
            }
        } catch (Exception e) {
            return null;
        }
    }

    public static double bulaniklikSkoruHesapla(Bitmap orijinalBitmap) {
        if (orijinalBitmap == null) {
            return 0.0;
        }

        Bitmap kucukBitmap = bitmapKucult(orijinalBitmap, ANALIZ_BOYUTU);
        int w = kucukBitmap.getWidth();
        int h = kucukBitmap.getHeight();

        if (w < 16 || h < 16) {
            if (kucukBitmap != orijinalBitmap) kucukBitmap.recycle();
            return 0.0;
        }

        int[] pikseller = new int[w * h];
        kucukBitmap.getPixels(pikseller, 0, w, 0, 0, w, h);

        if (kucukBitmap != orijinalBitmap) {
            kucukBitmap.recycle();
        }

        float[] gri = new float[w * h];
        for (int i = 0; i < pikseller.length; i++) {
            int p = pikseller[i];
            int r = (p >> 16) & 0xFF;
            int g = (p >> 8) & 0xFF;
            int b = p & 0xFF;
            gri[i] = 0.299f * r + 0.587f * g + 0.114f * b;
        }

        float[] bulanik = boxBlur(gri, w, h, 1);

        int satirSayisi = Math.max(1, Math.min(4, h / 32));
        int sutunSayisi = Math.max(1, Math.min(4, w / 32));
        double[] blokPuanlari = new double[satirSayisi * sutunSayisi];
        int gecerliBlokSayisi = 0;

        for (int br = 0; br < satirSayisi; br++) {
            int yBas = Math.max(2, (br * h) / satirSayisi);
            int yBit = Math.min(h - 2, ((br + 1) * h) / satirSayisi);

            for (int bc = 0; bc < sutunSayisi; bc++) {
                int xBas = Math.max(2, (bc * w) / sutunSayisi);
                int xBit = Math.min(w - 2, ((bc + 1) * w) / sutunSayisi);

                double sFv = 0.0, sVv = 0.0;
                double sFh = 0.0, sVh = 0.0;

                for (int y = yBas; y < yBit; y++) {
                    int ofset = y * w;
                    int ustOfset = (y - 1) * w;
                    for (int x = xBas; x < xBit; x++) {
                        int idx = ofset + x;

                        double dFv = Math.abs(gri[idx] - gri[ustOfset + x]);
                        double dBv = Math.abs(bulanik[idx] - bulanik[ustOfset + x]);
                        double dFh = Math.abs(gri[idx] - gri[idx - 1]);
                        double dBh = Math.abs(bulanik[idx] - bulanik[idx - 1]);

                        if (dFv >= 2.5) {
                            sFv += dFv;
                            sVv += Math.max(0.0, dFv - dBv);
                        }
                        if (dFh >= 2.5) {
                            sFh += dFh;
                            sVh += Math.max(0.0, dFh - dBh);
                        }
                    }
                }

                if (sFv + sFh > 250.0) {
                    double netlikV = sFv > 0 ? (sVv / sFv) : 0.0;
                    double netlikH = sFh > 0 ? (sVh / sFh) : 0.0;
                    double blokNetlik = ((netlikV + netlikH) * 0.5) * 100.0;
                    blokPuanlari[gecerliBlokSayisi++] = Math.max(1.0, Math.min(99.0, blokNetlik));
                }
            }
        }

        if (gecerliBlokSayisi == 0) {
            return 1.0;
        }

        Arrays.sort(blokPuanlari, 0, gecerliBlokSayisi);
        int enIyiAdet = Math.max(1, (int) Math.ceil(gecerliBlokSayisi * 0.35));
        double toplamEnIyi = 0.0;
        for (int i = gecerliBlokSayisi - enIyiAdet; i < gecerliBlokSayisi; i++) {
            toplamEnIyi += blokPuanlari[i];
        }

        return Math.max(1.0, Math.min(99.0, toplamEnIyi / enIyiAdet));
    }

    private static float[] boxBlur(float[] kaynak, int w, int h, int yaricap) {
        float[] yatay = new float[w * h];
        float[] sonuc = new float[w * h];

        for (int y = 0; y < h; y++) {
            int ofset = y * w;
            for (int x = 0; x < w; x++) {
                int xBas = Math.max(0, x - yaricap);
                int xBit = Math.min(w - 1, x + yaricap);
                float toplam = 0f;
                for (int k = xBas; k <= xBit; k++) {
                    toplam += kaynak[ofset + k];
                }
                yatay[ofset + x] = toplam / (xBit - xBas + 1);
            }
        }

        for (int y = 0; y < h; y++) {
            int yBas = Math.max(0, y - yaricap);
            int yBit = Math.min(h - 1, y + yaricap);
            int adet = yBit - yBas + 1;
            int ofset = y * w;
            for (int x = 0; x < w; x++) {
                float toplam = 0f;
                for (int k = yBas; k <= yBit; k++) {
                    toplam += yatay[k * w + x];
                }
                sonuc[ofset + x] = toplam / adet;
            }
        }

        return sonuc;
    }

    public static int netlikYuzdesiHesapla(double skor) {
        if (skor <= 0.0) {
            return 1;
        }
        if (skor <= 100.0) {
            return Math.max(1, Math.min(99, (int) Math.round(skor)));
        }
        return Math.max(1, Math.min(41, (int) Math.round((Math.min(skor, 350.0) / 350.0) * 41.0)));
    }

    public static long dHashHesapla(Bitmap bitmap) {
        if (bitmap == null) {
            return 0L;
        }
        Bitmap kucuk = Bitmap.createScaledBitmap(bitmap, 9, 8, true);
        long hash = 0L;

        for (int y = 0; y < 8; y++) {
            for (int x = 0; x < 8; x++) {
                int sol = griParlaklik(kucuk.getPixel(x, y));
                int sag = griParlaklik(kucuk.getPixel(x + 1, y));
                hash <<= 1;
                if (sol > sag) {
                    hash |= 1L;
                }
            }
        }

        if (kucuk != bitmap) {
            kucuk.recycle();
        }
        return hash;
    }

    public static int hammingMesafesi(long hash1, long hash2) {
        return Long.bitCount(hash1 ^ hash2);
    }

    public static double benzerlikYuzdesi(int hammingMesafesi) {
        return Math.max(0.0, Math.min(100.0, ((64.0 - hammingMesafesi) / 64.0) * 100.0));
    }

    private static int griParlaklik(int piksel) {
        int r = Color.red(piksel);
        int g = Color.green(piksel);
        int b = Color.blue(piksel);
        return (int) (0.299 * r + 0.587 * g + 0.114 * b);
    }

    public static AnalizSonucu fotografiAnalizEt(String dosyaYolu, Bitmap bitmap) {
        if (ekranGoruntusuMu(dosyaYolu)) {
            return new AnalizSonucu("ekran_goruntusu", 1.0, true);
        }
        if (indirilenGorselMi(dosyaYolu, dosyaYolu, null, null)) {
            return new AnalizSonucu("indirilen", 1.0, true);
        }

        double skor = bulaniklikSkoruHesapla(bitmap);
        if (skor < BULANIKLIK_ESIGI) {
            return new AnalizSonucu("bulanik", skor, true);
        }

        return new AnalizSonucu("temiz", skor, false);
    }

    private static Bitmap bitmapKucult(Bitmap kaynak, int maxBoyut) {
        int w = kaynak.getWidth();
        int h = kaynak.getHeight();
        if (w <= maxBoyut && h <= maxBoyut) {
            return kaynak;
        }
        float oran = Math.min((float) maxBoyut / w, (float) maxBoyut / h);
        int yeniW = Math.max(16, Math.round(w * oran));
        int yeniH = Math.max(16, Math.round(h * oran));
        return Bitmap.createScaledBitmap(kaynak, yeniW, yeniH, true);
    }
}