package com.kameri.app.util;

import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.WorkerThread;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

/**
 * Ö3 - Open-Meteo ile koordinattaki anlık havayı getirir (Baran Alihan Değer).
 * Ücretsizdir, API anahtarı gerekmez. Örnek sonuç: "12°C · Parçalı Bulutlu".
 * Hava açıklamaları Kenan'ın HavaDurumuServisi ile aynı tutuldu.
 */
public final class HavaServisi {

    private static final String TAG = "HavaServisi";
    private static final int ZAMAN_ASIMI_MS = 8000;

    private HavaServisi() {
    }

    /** Ağ isteği yaptığı için arka plan thread'inde çağrılmalı. İnternet yoksa null döner. */
    @WorkerThread
    @Nullable
    public static String anlikHava(double enlem, double boylam) {
        String adres = String.format(Locale.US,
                "https://api.open-meteo.com/v1/forecast?latitude=%.4f&longitude=%.4f"
                        + "&current=temperature_2m,weather_code&timezone=auto",
                enlem, boylam);
        try {
            JSONObject anlik = new JSONObject(getIstegi(adres)).getJSONObject("current");
            double sicaklik = anlik.getDouble("temperature_2m");
            int kod = anlik.getInt("weather_code");
            return String.format(Locale.forLanguageTag("tr-TR"), "%.0f°C · %s",
                    sicaklik, kodAciklamasi(kod));
        } catch (Exception e) {
            Log.w(TAG, "Hava durumu alınamadı", e);
            return null;
        }
    }

    @NonNull
    private static String getIstegi(String adres) throws Exception {
        HttpURLConnection baglanti = (HttpURLConnection) new URL(adres).openConnection();
        baglanti.setConnectTimeout(ZAMAN_ASIMI_MS);
        baglanti.setReadTimeout(ZAMAN_ASIMI_MS);
        try (BufferedReader okuyucu = new BufferedReader(
                new InputStreamReader(baglanti.getInputStream(), StandardCharsets.UTF_8))) {
            StringBuilder sb = new StringBuilder();
            String satir;
            while ((satir = okuyucu.readLine()) != null) {
                sb.append(satir);
            }
            return sb.toString();
        } finally {
            baglanti.disconnect();
        }
    }

    /** WMO hava kodunu Türkçe açıklamaya çevirir. */
    @NonNull
    private static String kodAciklamasi(int kod) {
        if (kod == 0) return "Açık";
        if (kod <= 3) return "Parçalı Bulutlu";
        if (kod == 45 || kod == 48) return "Sisli";
        if (kod >= 51 && kod <= 67) return "Yağmurlu";
        if (kod >= 71 && kod <= 77) return "Karlı";
        if (kod >= 80 && kod <= 82) return "Sağanak Yağışlı";
        if (kod == 85 || kod == 86) return "Kar Sağanağı";
        if (kod >= 95) return "Fırtınalı";
        return "Bulutlu";
    }
}
