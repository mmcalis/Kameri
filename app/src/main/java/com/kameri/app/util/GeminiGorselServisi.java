package com.kameri.app.util;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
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

        // Gorseli hizli gonderim icin makul boyuta kucult (max 1024px)
        Bitmap kucukBitmap = boyutlandir(orijinal, 1024);
        String base64Gorsel = bitmapToBase64(kucukBitmap);

        String prompt = "Analyze this image first. "
                + "If this image is a famous painting, artwork, illustration, screenshot, meme, or an indoor-only scene/portrait where outdoor weather transformation does not make sense, "
                + "DO NOT generate an image. Instead, reply ONLY with a short, polite Turkish explanation starting with 'UYGUN_DEGIL:' explaining why weather transformation was skipped. "
                + "Otherwise, if it is a real outdoor photo or a scene where weather/atmosphere can realistically be seen, "
                + "transform this photo to realistically reflect today's current weather in " + hava.sehirAdi
                + " (" + hava.sicaklik + "°C, " + hava.aciklama + "). "
                + "Add realistic weather elements (such as snow on surfaces/ground if snowy/freezing, rain/wet surfaces if rainy, clouds or warm sunlight if clear) "
                + "while keeping the exact buildings, landscape, people, and composition unchanged. "
                + "Also provide a 1-sentence Turkish summary of what you changed.";

        // Gemini REST API JSON govdesi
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

        JSONArray modalities = new JSONArray();
        modalities.put("TEXT");
        modalities.put("IMAGE");

        JSONObject genConfig = new JSONObject();
        genConfig.put("responseModalities", modalities);

        JSONObject requestBody = new JSONObject();
        requestBody.put("contents", contents);
        requestBody.put("generationConfig", genConfig);

        String endpoint = "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash-image:generateContent?key=" + apiKey;
        HttpURLConnection conn = (HttpURLConnection) new URL(endpoint).openConnection();
        conn.setRequestMethod("POST");
        conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
        conn.setConnectTimeout(20000);
        conn.setReadTimeout(60000);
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

        return yanitiCozumle(responseSb.toString());
    }

    private static AiSonuc yanitiCozumle(String jsonStr) throws Exception {
        JSONObject root = new JSONObject(jsonStr);
        JSONArray candidates = root.optJSONArray("candidates");
        if (candidates == null || candidates.length() == 0) {
            throw new Exception("Yapay zekadan yanıt alınamadı.");
        }

        JSONObject content = candidates.getJSONObject(0).optJSONObject("content");
        JSONArray parts = content != null ? content.optJSONArray("parts") : null;
        if (parts == null) {
            throw new Exception("Yanıt içeriği boş.");
        }

        Bitmap uretilenGorsel = null;
        StringBuilder metin = new StringBuilder();

        for (int i = 0; i < parts.length(); i++) {
            JSONObject part = parts.getJSONObject(i);
            if (part.has("text")) {
                metin.append(part.getString("text")).append("\n");
            }
            JSONObject inline = part.optJSONObject("inlineData");
            if (inline == null) {
                inline = part.optJSONObject("inline_data");
            }
            if (inline != null && inline.has("data")) {
                byte[] decoded = Base64.decode(inline.getString("data"), Base64.DEFAULT);
                uretilenGorsel = BitmapFactory.decodeByteArray(decoded, 0, decoded.length);
            }
        }

        String temizMetin = metin.toString().trim();
        if (temizMetin.startsWith("UYGUN_DEGIL:")) {
            String aciklama = temizMetin.replace("UYGUN_DEGIL:", "").trim();
            return new AiSonuc(null, aciklama, true);
        }

        if (uretilenGorsel == null) {
            throw new Exception(temizMetin.isEmpty() ? "Görsel üretilemedi." : temizMetin);
        }

        return new AiSonuc(uretilenGorsel, temizMetin.isEmpty() ? "Yapay zeka dönüşümü tamamlandı." : temizMetin, false);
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