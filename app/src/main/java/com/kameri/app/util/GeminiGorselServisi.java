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

public class GeminiGorselServisi {

    public static class AiSonuc {
        public final Bitmap gorsel;
        public final String mesaj;
        public final boolean uygunDegil;

        public AiSonuc(Bitmap gorsel, String mesaj, boolean uygunDegil) {
            this.gorsel = gorsel;
            this.mesaj = mesaj;
            this.uygunDegil = uygunDegil;
        }
    }

    public static AiSonuc gorselDonustur(Bitmap orijinal, HavaDurumuServisi.HavaBilgisi hava) throws Exception {
        String apiKey = BuildConfig.GEMINI_API_KEY;
        if (apiKey == null || apiKey.trim().isEmpty()) {
            throw new Exception("GEMINI_API_KEY tanımlı değil.");
        }

        int saat = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
        boolean geceMi = (saat < 6 || saat >= 19);
        String vakit = geceMi ? "gece (saat " + saat + ":00)" : "gündüz (saat " + saat + ":00)";

        Bitmap kucukBitmap = boyutlandir(orijinal, 768);
        String base64Gorsel = bitmapToBase64(kucukBitmap);

        String prompt = "Bu görseli analiz et. Kullanıcı bu fotoğrafın " + hava.sehirAdi
                + " şehrindeki şu anki (" + vakit + ", " + hava.sicaklik + "°C, " + hava.aciklama
                + ") hava durumuna göre nasıl görüneceğini görmek istiyor.\n"
                + "Kurallar:\n"
                + "1. Eğer bu görsel ünlü bir tablo, sanat eseri, çizim/illüstrasyon, ekran görüntüsü, meme veya dış hava durumunun anlamlı olmadığı kapalı mekan/stüdyo portresi ise uygun=false döndür ve aciklama alanında kibarca neden uygun olmadığını Türkçe açıkla.\n"
                + "2. Eğer gerçek bir dış mekan fotoğrafı, manzara, sokak veya hava atmosferinin anlamlı olduğu bir sahne ise uygun=true döndür.\n"
                + "3. aciklama alanında fotoğrafın içeriğini ve şu anki vakit + hava durumuna göre sahnenin nasıl değişeceğini 2 kısa Türkçe cümleyle anlat.\n"
                + "4. efektKategorisi için sadece şu 5 değerden en uygun olanını seç: "
                + "\"Karlı / Kış\", \"Güneşli / Yaz\", \"Yağmurlu / Kapalı\", \"Gece / Loş\", \"Sonbahar / Nostaljik\".\n"
                + "Yanıtı SADECE şu JSON formatında ver: "
                + "{\"uygun\": true, \"aciklama\": \"...\", \"efektKategorisi\": \"...\"}";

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
        conn.setConnectTimeout(15000);
        conn.setReadTimeout(30000);
        conn.setDoOutput(true);

        try (OutputStream os = conn.getOutputStream()) {
            os.write(requestBody.toString().getBytes(StandardCharsets.UTF_8));
        }

        int statusCode = conn.getResponseCode();
        InputStream stream = (statusCode >= 200 && statusCode < 300)
                ? conn.getInputStream()
                : conn.getErrorStream();

        StringBuilder responseSb = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                responseSb.append(line);
            }
        } finally {
            conn.disconnect();
        }

        if (statusCode < 200 || statusCode >= 300) {
            throw new Exception("Gemini API Hatası (" + statusCode + "): " + responseSb);
        }

        return yanitiCozumle(responseSb.toString(), orijinal, hava, geceMi);
    }

    private static AiSonuc yanitiCozumle(String jsonStr, Bitmap orijinal, HavaDurumuServisi.HavaBilgisi hava, boolean geceMi) throws Exception {
        JSONObject root = new JSONObject(jsonStr);
        JSONArray candidates = root.optJSONArray("candidates");
        if (candidates == null || candidates.length() == 0) {
            throw new Exception("Yapay zekadan yanıt alınamadı.");
        }

        JSONObject content = candidates.getJSONObject(0).optJSONObject("content");
        JSONArray parts = content != null ? content.optJSONArray("parts") : null;
        if (parts == null || parts.length() == 0) {
            throw new Exception("Yanıt içeriği boş.");
        }

        String rawText = parts.getJSONObject(0).optString("text", "").trim();
        if (rawText.startsWith("```")) {
            rawText = rawText.replaceAll("^```[a-zA-Z]*\\s*", "").replaceAll("\\s*```$", "").trim();
        }

        JSONObject analiz = new JSONObject(rawText);
        boolean uygun = analiz.optBoolean("uygun", true);
        String aciklama = analiz.optString("aciklama", "Analiz tamamlandı.");
        String kategori = analiz.optString("efektKategorisi", hava.efektKategorisi);

        // Canli hava verisinde kar yoksa kar yagdirma
        String havaKucuk = hava.aciklama != null ? hava.aciklama.toLowerCase() : "";
        if (kategori.contains("Kar") && !havaKucuk.contains("kar")) {
            kategori = havaKucuk.contains("açık") ? "Güneşli / Yaz" : "Sonbahar / Nostaljik";
        }

        if (!uygun) {
            return new AiSonuc(null, aciklama, true);
        }

        Bitmap donusturulmus = BugunkuHalMotoru.yerelEfektUygula(orijinal, kategori, geceMi);
        return new AiSonuc(donusturulmus, aciklama, false);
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