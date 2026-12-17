package com.kameri.app.util;

import android.content.Context;
import android.location.Address;
import android.location.Geocoder;
import android.util.Log;

import androidx.annotation.Nullable;
import androidx.annotation.WorkerThread;

import java.util.List;
import java.util.Locale;

/**
 * T20 - Enlem/boylamdan okunabilir yer adı bulur (Baran Alihan Değer).
 * Örnek sonuç: "Kadıköy, İstanbul". İnternet yoksa veya bulunamazsa null döner.
 */
public final class SehirBulucu {

    private static final String TAG = "SehirBulucu";

    private SehirBulucu() {
    }

    /** Ağ isteği yaptığı için arka plan thread'inde çağrılmalı. */
    @WorkerThread
    @Nullable
    @SuppressWarnings("deprecation") // Yeni async sürüm API 33+; minSdk 24 olduğu için bunu kullanıyoruz
    public static String yerAdiBul(Context context, double enlem, double boylam) {
        if (!Geocoder.isPresent()) {
            return null;
        }
        try {
            Geocoder geocoder = new Geocoder(context, new Locale("tr", "TR"));
            List<Address> sonuclar = geocoder.getFromLocation(enlem, boylam, 1);
            if (sonuclar == null || sonuclar.isEmpty()) {
                return null;
            }
            return yerAdiOlustur(sonuclar.get(0));
        } catch (Exception e) {
            Log.w(TAG, "Yer adı bulunamadı", e);
            return null;
        }
    }

    /** Türkiye'de adminArea = il, subAdminArea = ilçe. İkisi varsa "İlçe, İl" yazar. */
    @Nullable
    private static String yerAdiOlustur(Address adres) {
        String il = adres.getAdminArea();
        String ilce = adres.getSubAdminArea();
        if (ilce == null) {
            ilce = adres.getLocality();
        }
        if (il != null && ilce != null && !ilce.equals(il)) {
            return ilce + ", " + il;
        }
        if (il != null) {
            return il;
        }
        return ilce != null ? ilce : adres.getCountryName();
    }
}
