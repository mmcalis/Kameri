package com.kameri.app.temizlik;

import android.content.ContentResolver;
import android.content.ContentUris;
import android.content.Context;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Build;
import android.provider.MediaStore;

import com.kameri.app.data.TemizlikOnerisi;
import com.kameri.app.data.TemizlikOnerisiDao;

import java.util.ArrayList;
import java.util.List;

/**
 * Cihaz galerisini (MediaStore) arka planda tarayip temizlik onerilerini Room veritabanina kaydeder.
 * Oncelik sirasi: ekran_goruntusu -> bulanik -> indirilen -> benzer
 */
public class GaleriTarayici {

    private static final int MAKS_TARAMA_ADEDI = 200;

    public interface TaramaDinleyici {
        void onIlerleme(int taranan, int toplam, int yeniOneri);
        void onTamamlandi(int taranan, int yeniOneri);
        void onHata(String hataMesaji);
    }

    public static void galeriyiTara(Context context, TemizlikOnerisiDao dao, TaramaDinleyici dinleyici) {
        ContentResolver resolver = context.getContentResolver();

        String yolSutunu = (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q)
                ? MediaStore.Images.Media.RELATIVE_PATH
                : MediaStore.Images.Media.DATA;

        // 1) Mevcut bekleyen kayitlari yeni oncelik sirasina (bulanik -> indirilen) gore dogrula
        mevcutOnerileriDogrula(resolver, dao, yolSutunu);

        String[] projection = new String[]{
                MediaStore.Images.Media._ID,
                MediaStore.Images.Media.DISPLAY_NAME,
                MediaStore.Images.Media.BUCKET_DISPLAY_NAME,
                MediaStore.Images.Media.MIME_TYPE,
                yolSutunu
        };

        String selection = MediaStore.Images.Media.SIZE + " > 0";
        String sortOrder = MediaStore.Images.Media.DATE_ADDED + " DESC";

        int taranan = 0;
        int yeniOneri = 0;
        List<Long> gorulenTemizHashler = new ArrayList<>();

        try (Cursor cursor = resolver.query(
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                projection,
                selection,
                null,
                sortOrder
        )) {
            if (cursor == null || cursor.getCount() == 0) {
                if (dinleyici != null) dinleyici.onTamamlandi(0, 0);
                return;
            }

            int toplam = Math.min(cursor.getCount(), MAKS_TARAMA_ADEDI);
            int idIdx = cursor.getColumnIndexOrThrow(MediaStore.Images.Media._ID);
            int adIdx = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DISPLAY_NAME);
            int bucketIdx = cursor.getColumnIndex(MediaStore.Images.Media.BUCKET_DISPLAY_NAME);
            int mimeIdx = cursor.getColumnIndex(MediaStore.Images.Media.MIME_TYPE);
            int yolIdx = cursor.getColumnIndex(yolSutunu);

            while (cursor.moveToNext() && taranan < toplam) {
                long id = cursor.getLong(idIdx);
                String dosyaAdi = cursor.getString(adIdx);
                String bucketAdi = bucketIdx >= 0 ? cursor.getString(bucketIdx) : "";
                String mimeType = mimeIdx >= 0 ? cursor.getString(mimeIdx) : "";
                String klasorYolu = yolIdx >= 0 ? cursor.getString(yolIdx) : "";

                Uri medyaUri = ContentUris.withAppendedId(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, id);
                String uriStr = medyaUri.toString();

                taranan++;

                if (dao.uriVarMi(uriStr) > 0) {
                    if (dinleyici != null) dinleyici.onIlerleme(taranan, toplam, yeniOneri);
                    continue;
                }

                // 1) Ekran goruntusu kontrolu
                if (GaleriTemizlikAnalizoru.ekranGoruntusuMu(dosyaAdi, klasorYolu)) {
                    oneriKaydet(dao, uriStr, "ekran_goruntusu", 1.0);
                    yeniOneri++;
                    if (dinleyici != null) dinleyici.onIlerleme(taranan, toplam, yeniOneri);
                    continue;
                }

                boolean indirilenMi = GaleriTemizlikAnalizoru.indirilenGorselMi(dosyaAdi, klasorYolu, bucketAdi, mimeType);

                // 2) Once bulaniklik analizi (indirilen gorsel bile olsa bulaniksa "bulanik" sinifina duser)
                Bitmap bitmap = GaleriTemizlikAnalizoru.kucukBitmapOku(
                        resolver, medyaUri, GaleriTemizlikAnalizoru.ANALIZ_BOYUTU
                );
                if (bitmap != null) {
                    try {
                        double bulaniklikSkoru = GaleriTemizlikAnalizoru.bulaniklikSkoruHesapla(bitmap);
                        if (bulaniklikSkoru < GaleriTemizlikAnalizoru.BULANIKLIK_ESIGI) {
                            oneriKaydet(dao, uriStr, "bulanik", bulaniklikSkoru);
                            yeniOneri++;
                        } else if (indirilenMi) {
                            // 3) Net ama indirilenler klasorundeyse "indirilen" olarak ekle
                            oneriKaydet(dao, uriStr, "indirilen", 1.0);
                            yeniOneri++;
                        } else {
                            // 4) Net ve kamera/galeri fotografiysa dHash benzerlik kontrolu yap
                            long guncelHash = GaleriTemizlikAnalizoru.dHashHesapla(bitmap);
                            int enKucukMesafe = enYakinHashMesafesi(gorulenTemizHashler, guncelHash);
                            if (enKucukMesafe <= GaleriTemizlikAnalizoru.BENZERLIK_ESIGI) {
                                double benzerlikYuzdesi = GaleriTemizlikAnalizoru.benzerlikYuzdesi(enKucukMesafe);
                                oneriKaydet(dao, uriStr, "benzer", benzerlikYuzdesi);
                                yeniOneri++;
                            } else {
                                gorulenTemizHashler.add(guncelHash);
                            }
                        }
                    } finally {
                        bitmap.recycle();
                    }
                } else if (indirilenMi) {
                    oneriKaydet(dao, uriStr, "indirilen", 1.0);
                    yeniOneri++;
                }

                if (dinleyici != null) {
                    dinleyici.onIlerleme(taranan, toplam, yeniOneri);
                }
            }

            if (dinleyici != null) {
                dinleyici.onTamamlandi(taranan, yeniOneri);
            }
        } catch (Exception e) {
            if (dinleyici != null) {
                dinleyici.onHata("Galeri tarama hatası: " + e.getMessage());
            }
        }
    }

    private static void mevcutOnerileriDogrula(ContentResolver resolver, TemizlikOnerisiDao dao, String yolSutunu) {
        List<TemizlikOnerisi> bekleyenler = dao.bekleyenOnerileriGetir();
        if (bekleyenler == null) {
            return;
        }
        for (TemizlikOnerisi oneri : bekleyenler) {
            if (oneri.medyaUri == null || oneri.medyaUri.trim().isEmpty()) {
                dao.durumGuncelle(oneri.id, "silindi");
                continue;
            }
            Uri uri = Uri.parse(oneri.medyaUri);
            if (!GaleriTemizlikAnalizoru.uriOkunabilirMi(resolver, uri)) {
                dao.durumGuncelle(oneri.id, "silindi");
                continue;
            }

            // Onceden "indirilen" isaretlenmis ama aslinda bulanik olan gorselleri "bulanik" kategorisine tasi
            if ("indirilen".equals(oneri.tur)) {
                Bitmap bmp = GaleriTemizlikAnalizoru.kucukBitmapOku(
                        resolver, uri, GaleriTemizlikAnalizoru.ANALIZ_BOYUTU
                );
                if (bmp != null) {
                    try {
                        double yeniSkor = GaleriTemizlikAnalizoru.bulaniklikSkoruHesapla(bmp);
                        if (yeniSkor < GaleriTemizlikAnalizoru.BULANIKLIK_ESIGI) {
                            dao.durumGuncelle(oneri.id, "guncellendi");
                            oneriKaydet(dao, oneri.medyaUri, "bulanik", yeniSkor);
                        }
                    } finally {
                        bmp.recycle();
                    }
                }
            } else if ("bulanik".equals(oneri.tur)) {
                Bitmap bmp = GaleriTemizlikAnalizoru.kucukBitmapOku(
                        resolver, uri, GaleriTemizlikAnalizoru.ANALIZ_BOYUTU
                );
                if (bmp != null) {
                    try {
                        double yeniSkor = GaleriTemizlikAnalizoru.bulaniklikSkoruHesapla(bmp);
                        if (yeniSkor >= GaleriTemizlikAnalizoru.BULANIKLIK_ESIGI) {
                            // Net cikan fotograf indirilenler klasorundeyse "indirilen" yap, degilse temizle
                            if (uriIndirilenMi(resolver, uri, yolSutunu)) {
                                dao.durumGuncelle(oneri.id, "guncellendi");
                                oneriKaydet(dao, oneri.medyaUri, "indirilen", 1.0);
                            } else {
                                dao.durumGuncelle(oneri.id, "temiz");
                            }
                        } else if (oneri.skor >= GaleriTemizlikAnalizoru.BULANIKLIK_ESIGI
                                || Math.abs(oneri.skor - yeniSkor) > 1.0) {
                            dao.durumGuncelle(oneri.id, "guncellendi");
                            oneriKaydet(dao, oneri.medyaUri, "bulanik", yeniSkor);
                        }
                    } finally {
                        bmp.recycle();
                    }
                }
            }
        }
    }

    private static boolean uriIndirilenMi(ContentResolver resolver, Uri uri, String yolSutunu) {
        String[] proj = new String[]{
                MediaStore.Images.Media.DISPLAY_NAME,
                MediaStore.Images.Media.BUCKET_DISPLAY_NAME,
                MediaStore.Images.Media.MIME_TYPE,
                yolSutunu
        };
        try (Cursor c = resolver.query(uri, proj, null, null, null)) {
            if (c != null && c.moveToFirst()) {
                String ad = c.getString(0);
                String bucket = c.getString(1);
                String mime = c.getString(2);
                String yol = c.getString(3);
                return !GaleriTemizlikAnalizoru.ekranGoruntusuMu(ad, yol)
                        && GaleriTemizlikAnalizoru.indirilenGorselMi(ad, yol, bucket, mime);
            }
        } catch (Exception ignored) {
        }
        return false;
    }

    private static int enYakinHashMesafesi(List<Long> hashListesi, long hedefHash) {
        int enKucuk = Integer.MAX_VALUE;
        for (long hash : hashListesi) {
            int mesafe = GaleriTemizlikAnalizoru.hammingMesafesi(hash, hedefHash);
            if (mesafe < enKucuk) {
                enKucuk = mesafe;
            }
        }
        return enKucuk;
    }

    private static void oneriKaydet(TemizlikOnerisiDao dao, String uriStr, String tur, double skor) {
        TemizlikOnerisi oneri = new TemizlikOnerisi();
        oneri.medyaUri = uriStr;
        oneri.tur = tur;
        oneri.skor = skor;
        oneri.durum = "oneri";
        oneri.taramaTarihi = System.currentTimeMillis();
        dao.ekle(oneri);
    }
}