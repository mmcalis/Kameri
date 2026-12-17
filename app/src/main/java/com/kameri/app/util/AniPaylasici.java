package com.kameri.app.util;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.util.Base64;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.WorkerThread;
import androidx.palette.graphics.Palette;

import com.kameri.app.data.Ani;

import java.io.ByteArrayOutputStream;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * T21 - Anıyı akışa (Firestore "posts") gönderilecek veriye çevirir (Baran Alihan Değer).
 *
 * Firebase Storage ücretli olduğu için fotoğraf küçültülüp Base64 metin olarak saklanır.
 * Alan adları Kenan'ın akış ekranının (AkisFragment) okuduğu alanlarla aynıdır.
 */
public final class AniPaylasici {

    /** Akışta yeterli, Firestore'un 1 MB belge sınırının çok altında kalan boyut. */
    private static final int MAKS_KENAR = 720;
    private static final int JPEG_KALITESI = 70;

    public static final String KOLEKSIYON = "posts";

    private AniPaylasici() {
    }

    /**
     * Fotoğrafı okuyup küçültür ve akış belgesini hazırlar.
     * Dosya okunamazsa null döner. Dosya okuduğu için arka planda çağrılmalı.
     */
    @WorkerThread
    @Nullable
    public static Map<String, Object> paylasimHazirla(@NonNull Ani ani,
                                                      @NonNull String yazarUid,
                                                      @NonNull String yazarAd,
                                                      boolean notuEkle,
                                                      boolean konumuEkle) {
        Bitmap kucuk = kucukFotoOku(ani.fotoYolu);
        if (kucuk == null) {
            return null;
        }
        ByteArrayOutputStream cikti = new ByteArrayOutputStream();
        kucuk.compress(Bitmap.CompressFormat.JPEG, JPEG_KALITESI, cikti);
        String fotoBase64 = Base64.encodeToString(cikti.toByteArray(), Base64.NO_WRAP);

        // Mustafa'nın renk analizi kaydettiyse onu, yoksa fotoğraftan hesaplananı kullan
        String renkHex = ani.baskinRenkHex != null ? ani.baskinRenkHex : baskinRenk(kucuk);
        kucuk.recycle();

        Map<String, Object> paylasim = new HashMap<>();
        paylasim.put("yazarUid", yazarUid);
        paylasim.put("yazarAd", yazarAd);
        paylasim.put("fotoBase64", fotoBase64);
        paylasim.put("baskinRenkHex", renkHex);
        paylasim.put("begeniSayisi", 0L);
        paylasim.put("tarih", System.currentTimeMillis());
        // Akış ekranı şimdilik okumuyor ama ileride kullanılabilsin diye eklendi
        paylasim.put("duyguEtiketi", ani.duyguEtiketi);
        // Kullanıcı işaretlemediyse bu bilgiler Firestore'a hiç gitmez
        if (notuEkle) {
            paylasim.put("notMetni", ani.notMetni);
        }
        if (konumuEkle) {
            paylasim.put("konumAdi", ani.konumAdi);
            paylasim.put("cekildigiHava", ani.cekildigiHava); // hava da konumu ele verir
        }
        return paylasim;
    }

    /** Fotoğrafı bellek dostu şekilde, en uzun kenarı MAKS_KENAR olacak kadar küçük okur. */
    @Nullable
    private static Bitmap kucukFotoOku(@Nullable String yol) {
        if (yol == null) {
            return null;
        }
        // Önce sadece boyutu oku, sonra uygun oranda küçülterek aç (büyük fotoğrafta bellek taşmasın)
        BitmapFactory.Options boyut = new BitmapFactory.Options();
        boyut.inJustDecodeBounds = true;
        BitmapFactory.decodeFile(yol, boyut);
        if (boyut.outWidth <= 0 || boyut.outHeight <= 0) {
            return null;
        }
        BitmapFactory.Options secenek = new BitmapFactory.Options();
        int oran = 1;
        while (Math.max(boyut.outWidth, boyut.outHeight) / (oran * 2) >= MAKS_KENAR) {
            oran *= 2;
        }
        secenek.inSampleSize = oran;
        Bitmap bitmap = BitmapFactory.decodeFile(yol, secenek);
        if (bitmap == null) {
            return null;
        }

        int en = bitmap.getWidth();
        int boy = bitmap.getHeight();
        if (en <= MAKS_KENAR && boy <= MAKS_KENAR) {
            return bitmap;
        }
        float kat = Math.min((float) MAKS_KENAR / en, (float) MAKS_KENAR / boy);
        Bitmap kucuk = Bitmap.createScaledBitmap(bitmap, Math.round(en * kat), Math.round(boy * kat), true);
        if (kucuk != bitmap) {
            bitmap.recycle();
        }
        return kucuk;
    }

    @NonNull
    private static String baskinRenk(@NonNull Bitmap bitmap) {
        int varsayilan = Color.parseColor("#7A2840");
        Palette palet = Palette.from(bitmap).generate();
        int renk = palet.getVibrantColor(palet.getDominantColor(varsayilan));
        return String.format(Locale.US, "#%06X", 0xFFFFFF & renk);
    }
}
