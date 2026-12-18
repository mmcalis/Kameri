package com.kameri.app.util;

import android.graphics.Bitmap;
import android.util.Base64;

import com.kameri.app.BuildConfig;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Calendar;
import java.util.Locale;

public class GeminiGorselServisi {

    public static class AiSonuc {
        public final Bitmap gorsel;
        public final String mesaj;
        public final boolean uygunDegil;

        public final boolean yerelYedek;

        public AiSonuc(Bitmap gorsel, String mesaj, boolean uygunDegil) {
            this(gorsel, mesaj, uygunDegil, false);
        }

        private AiSonuc(Bitmap gorsel, String mesaj, boolean uygunDegil, boolean yerelYedek) {
            this.yerelYedek = yerelYedek;
            this.gorsel = gorsel;
            this.mesaj = mesaj;
            this.uygunDegil = uygunDegil;
        }
    }

    public static AiSonuc gorselDonustur(Bitmap orijinal, HavaDurumuServisi.HavaBilgisi hava) throws Exception {
        Calendar cal = Calendar.getInstance();
        int saat = cal.get(Calendar.HOUR_OF_DAY);
        int dakika = cal.get(Calendar.MINUTE);
        String tamSaat = String.format(Locale.US, "%02d:%02d", saat, dakika);

        BugunkuHalMotoru.SehirVakit sehirVakit = BugunkuHalMotoru.sehirVaktiHesapla(hava.sehirAdi);
        boolean geceMi = sehirVakit.geceMi;
        boolean gunBatimiMi = sehirVakit.gunBatimiMi;

        String apiKey = BuildConfig.GEMINI_API_KEY;
        if (apiKey == null || apiKey.trim().isEmpty()) {
            return yerelYedekSonuc(orijinal, hava, geceMi, "API anahtarı tanımlı olmadığı için yerel efekt motoru kullanıldı.");
        }

        String vakit = geceMi
                ? "gece (saat " + tamSaat + ", yerel gün batımı " + sehirVakit.gunBatimiMetni + ")"
                : (gunBatimiMi
                ? "gün batımı / alacakaranlık (saat " + tamSaat + ", yerel gün batımı " + sehirVakit.gunBatimiMetni + ")"
                : "gündüz (saat " + tamSaat + ", yerel gün batımı " + sehirVakit.gunBatimiMetni + ")");

        Bitmap kucukBitmap = boyutlandir(orijinal, 768);
        String base64Gorsel = bitmapToBase64(kucukBitmap);

        String prompt = "Bu görseli analiz et. Kullanıcı bu fotoğrafın " + hava.sehirAdi
                + " şehrindeki şu anki (" + vakit + ", " + hava.sicaklik + "°C, " + hava.aciklama
                + ") hava durumuna göre nasıl görüneceğini görmek istiyor.\n"
                + "Kurallar:\n"
                + "1. Eğer bu görsel ünlü bir tablo, sanat eseri, çizim/illüstrasyon, ekran görüntüsü, meme veya dış hava durumunun anlamlı olmadığı kapalı mekan/stüdyo portresi ise uygun=false döndür ve aciklama alanında kibarca neden uygun olmadığını Türkçe açıkla.\n"
                + "2. Eğer gerçek bir dış mekan fotoğrafı, manzara, sokak, şehir veya gece gökyüzü fotoğrafı ise uygun=true döndür. Fotoğrafın farklı bir saatte çekilmiş olması red sebebi değildir.\n"
                + "3. aciklama alanında fotoğrafın içeriğini ve " + hava.sehirAdi + " şehrindeki saat " + tamSaat + " (" + (geceMi ? "gece" : (gunBatimiMi ? "gün batımı/alacakaranlık" : "gündüz")) + ") vakti ile hava durumuna göre sahnenin nasıl değişeceğini 2 kısa Türkçe cümleyle anlat.\n"
                + "4. efektKategorisi için sadece şu 5 değerden en uygun olanını seç: "
                + "\"Karlı / Kış\", \"Güneşli / Yaz\", \"Yağmurlu / Kapalı\", \"Gece / Loş\", \"Sonbahar / Nostaljik\".\n"
                + "Yanıtı SADECE şu JSON formatında ver: "
                + "{\"uygun\": true, \"aciklama\": \"...\", \"efektKategorisi\": \"...\"}";

        try {
            JSONObject textPart = new JSONObject();
            textPart.put("text", prompt);

            JSONObject inlineData = new JSONObject();
            inlineData.put("mime_type", "image/jpeg");
            inlineData.put("data", base64Gorsel);

            JSONObject imagePart = new JSONObject();
            imagePart.put("inline_data", inlineData);

            JSONArray parts = new JSONArray();
            parts.put(textPart);
            parts.put(imagePart);

            JSONObject content = new JSONObject();
            content.put("parts", parts);

            JSONArray contents = new JSONArray();
            contents.put(content);

            JSONObject genConfig = new JSONObject();
            genConfig.put("responseMimeType", "application/json");

            JSONObject requestBody = new JSONObject();
            requestBody.put("contents", contents);
            requestBody.put("generationConfig", genConfig);

            String endpoint = "https://generativelanguage.googleapis.com/v1beta/models/gemini-3.5-flash-lite:generateContent?key=" + apiKey;
            HttpURLConnection conn = (HttpURLConnection) new URL(endpoint).openConnection();
            conn.setRequestMethod("POST");
            conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
            conn.setConnectTimeout(12000);
            conn.setReadTimeout(25000);
            conn.setDoOutput(true);

            try (OutputStream os = conn.getOutputStream()) {
                os.write(requestBody.toString().getBytes(StandardCharsets.UTF_8));
            }

            int statusCode = conn.getResponseCode();
            InputStream stream = (statusCode >= 200 && statusCode < 300)
                    ? conn.getInputStream()
                    : conn.getErrorStream();

            StringBuilder responseSb = new StringBuilder();
            if (stream != null) {
                try (BufferedReader reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
                    String line;
                    while ((line = reader.readLine()) != null) {
                        responseSb.append(line);
                    }
                }
            }
            conn.disconnect();

            if (statusCode < 200 || statusCode >= 300) {
                return yerelYedekSonuc(orijinal, hava, geceMi,
                        "AI servisi şu an yoğun (HTTP " + statusCode + ") olduğu için canlı hava verisiyle yerel efekt motoru uygulandı.");
            }

            return yanitiCozumle(responseSb.toString(), orijinal, hava, geceMi);

        } catch (Exception e) {
            return yerelYedekSonuc(orijinal, hava, geceMi,
                    "AI servisine geçici olarak ulaşılamadığı için canlı hava verisiyle yerel efekt motoru uygulandı.");
        }
    }

    private static AiSonuc yanitiCozumle(String jsonStr, Bitmap orijinal, HavaDurumuServisi.HavaBilgisi hava, boolean geceMi) throws Exception {
        JSONObject root = new JSONObject(jsonStr);
        JSONArray candidates = root.optJSONArray("candidates");
        if (candidates == null || candidates.length() == 0) {
            return yerelYedekSonuc(orijinal, hava, geceMi, "AI yanıtı boş döndüğü için yerel efekt motoru uygulandı.");
        }

        JSONObject content = candidates.getJSONObject(0).optJSONObject("content");
        JSONArray parts = content != null ? content.optJSONArray("parts") : null;
        if (parts == null || parts.length() == 0) {
            return yerelYedekSonuc(orijinal, hava, geceMi, "AI yanıtı çözümlenemediği için yerel efekt motoru uygulandı.");
        }

        String rawText = parts.getJSONObject(0).optString("text", "").trim();
        if (rawText.startsWith("```")) {
            rawText = rawText.replaceAll("^```[a-zA-Z]*\\s*", "").replaceAll("\\s*```$", "").trim();
        }

        JSONObject analiz = new JSONObject(rawText);
        boolean uygun = analiz.optBoolean("uygun", true);
        String aciklama = analiz.optString("aciklama", "Analiz tamamlandı.");
        String kategori = analiz.optString("efektKategorisi", hava.efektKategorisi);

        if (!uygun) {
            return new AiSonuc(null, aciklama, true);
        }

        return efektUygulaVeDondur(orijinal, hava, kategori, geceMi, aciklama, false);
    }

    private static AiSonuc yerelYedekSonuc(Bitmap orijinal, HavaDurumuServisi.HavaBilgisi hava, boolean geceMi, String bilgi) {
        String aciklama = bilgi + " (" + hava.sehirAdi + ": " + hava.sicaklik + "°C, " + hava.aciklama + ")";
        return efektUygulaVeDondur(orijinal, hava, hava.efektKategorisi, geceMi, aciklama, true);
    }

    private static AiSonuc efektUygulaVeDondur(Bitmap orijinal, HavaDurumuServisi.HavaBilgisi hava, String kategori, boolean geceMi, String aciklama, boolean yerelYedek) {
        Locale tr = Locale.forLanguageTag("tr");
        String havaKucuk = hava.aciklama != null ? hava.aciklama.toLowerCase(tr) : "";
        boolean karYagiyor = havaKucuk.contains("kar");
        boolean donmaNoktasi = hava.sicaklik <= 0.0;

        String sonKategori = kategori != null ? kategori : "";
        if (donmaNoktasi) {
            sonKategori = "Karlı / Kış";
        } else if (sonKategori.contains("Kar") && !karYagiyor) {
            sonKategori = havaKucuk.contains("açık") ? "Güneşli / Yaz" : "Sonbahar / Nostaljik";
        }

        if (sonKategori.contains("Yağmur") && !havaKucuk.contains("yağmur") && !havaKucuk.contains("sağanak")) {
            sonKategori = havaKucuk.contains("açık") ? "Güneşli / Yaz" : "Sonbahar / Nostaljik";
        }

        if (!geceMi && sonKategori.contains("Gece")) {
            sonKategori = havaKucuk.contains("açık") ? "Güneşli / Yaz" : "Sonbahar / Nostaljik";
        }

        Bitmap donusturulmus = BugunkuHalMotoru.yerelEfektUygula(
                orijinal, sonKategori, geceMi, karYagiyor, hava.aciklama, hava.sehirAdi
        );
        return new AiSonuc(donusturulmus, aciklama, false, yerelYedek);
    }

    private static Bitmap boyutlandir(Bitmap kaynak, int maxKenar) {
        int genislik = kaynak.getWidth();
        int yukseklik = kaynak.getHeight();
        if (genislik <= maxKenar && yukseklik <= maxKenar) {
            return kaynak;
        }
        float oran = Math.min((float) maxKenar / genislik, (float) maxKenar / yukseklik);
        return Bitmap.createScaledBitmap(kaynak, Math.round(genislik * oran), Math.round(yukseklik * oran), true);
    }

    private static String bitmapToBase64(Bitmap bitmap) {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        bitmap.compress(Bitmap.CompressFormat.JPEG, 85, baos);
        return Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP);
    }
}