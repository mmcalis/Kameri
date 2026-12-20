package com.kameri.app.util;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;

public class HavaDurumuServisi {

    public static class HavaBilgisi {
        public final String sehirAdi;
        public final double sicaklik;
        public final String aciklama;
        public final String efektKategorisi;

        public HavaBilgisi(String sehirAdi, double sicaklik, String aciklama, String efektKategorisi) {
            this.sehirAdi = sehirAdi;
            this.sicaklik = sicaklik;
            this.aciklama = aciklama;
            this.efektKategorisi = efektKategorisi;
        }
    }

    public static HavaBilgisi guncelHavaGetir(String sehir) throws Exception {
        // 1. Sehir adindan enlem/boylam bul (Open-Meteo Geocoding)
        String encodedSehir = URLEncoder.encode(sehir.trim(), "UTF-8");
        String geoUrl = "https://geocoding-api.open-meteo.com/v1/search?name="
                + encodedSehir + "&count=1&language=tr&format=json";

        JSONObject geoJson = new JSONObject(httpGet(geoUrl));
        JSONArray results = geoJson.optJSONArray("results");
        if (results == null || results.length() == 0) {
            throw new Exception("Şehir bulunamadı: " + sehir);
        }

        JSONObject ilkSonuc = results.getJSONObject(0);
        String bulunanAd = ilkSonuc.getString("name");
        double lat = ilkSonuc.getDouble("latitude");
        double lon = ilkSonuc.getDouble("longitude");

        // 2. Koordinattan anlik hava durumunu cek
        String weatherUrl = "https://api.open-meteo.com/v1/forecast?latitude="
                + lat + "&longitude=" + lon + "&current=temperature_2m,weather_code";

        JSONObject weatherJson = new JSONObject(httpGet(weatherUrl));
        JSONObject current = weatherJson.getJSONObject("current");
        double sicaklik = current.getDouble("temperature_2m");
        int kod = current.getInt("weather_code");

        String aciklama = kodAciklamasi(kod);
        String kategori = kodKategorisi(kod, sicaklik);

        return new HavaBilgisi(bulunanAd, sicaklik, aciklama, kategori);
    }

    private static String httpGet(String urlStr) throws Exception {
        HttpURLConnection conn = (HttpURLConnection) new URL(urlStr).openConnection();
        conn.setRequestMethod("GET");
        conn.setConnectTimeout(8000);
        conn.setReadTimeout(8000);

        try (BufferedReader reader = new BufferedReader(new InputStreamReader(conn.getInputStream()))) {
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line);
            }
            return sb.toString();
        } finally {
            conn.disconnect();
        }
    }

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

    private static String kodKategorisi(int kod, double sicaklik) {
        if ((kod >= 71 && kod <= 77) || kod == 85 || kod == 86 || sicaklik <= 2.0) {
            return "Karlı / Kış";
        }
        if ((kod >= 51 && kod <= 67) || (kod >= 80 && kod <= 82) || kod >= 95 || kod == 45 || kod == 48) {
            return "Yağmurlu / Kapalı";
        }
        if (kod == 0 && sicaklik >= 18.0) {
            return "Güneşli / Yaz";
        }
        return "Sonbahar / Nostaljik";
    }
}