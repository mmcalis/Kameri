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
import java.util.Calendar;
import java.util.Locale;

public class GeminiGorselServisi {

    private static final String[] GORSEL_MODEL_ENDPOINTS = {
            "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash-image:generateContent?key=",
            "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.0-flash-exp-image-generation:generateContent?key="
    };

    private static final String[] ANALIZ_MODEL_ENDPOINTS = {
            "https://generativelanguage.googleapis.com/v1beta/models/gemini-3.5-flash-lite:generateContent?key=",
            "https://generativelanguage.googleapis.com/v1beta/models/gemini-3.5-flash:generateContent?key="
    };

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

        Locale tr = Locale.forLanguageTag("tr");
        String havaKucuk = hava.aciklama != null ? hava.aciklama.toLowerCase(tr) : "";
        boolean karBekleniyor = havaKucuk.contains("kar") || hava.sicaklik <= 0.0;

        Bitmap kucukBitmap = boyutlandir(orijinal, 768);
        String base64Gorsel = bitmapToBase64(kucukBitmap);

        // 1. Oncelik: Gorsel duzenleme modelleri (gercek kar silme ve hava donusumu)
        AiSonuc gorselSonuc = gorselModelIleDene(orijinal, base64Gorsel, hava, vakit, karBekleniyor, apiKey);
        if (gorselSonuc != null) {
            return gorselSonuc;
        }

        // 2. Oncelik: Analiz modelleri (3.5-flash-lite -> 503/429 verirse 2.5-flash yedegi)
        return analizModelIleDene(orijinal, base64Gorsel, hava, vakit, tamSaat, geceMi, gunBatimiMi, karBekleniyor, apiKey);
    }

    private static AiSonuc gorselModelIleDene(Bitmap orijinal, String base64Gorsel,
                                              HavaDurumuServisi.HavaBilgisi hava, String vakit,
                                              boolean karBekleniyor, String apiKey) {
        String karKurali = karBekleniyor
                ? "Hedef şehirde kar/soğuk koşulu var; mevcut arazi ve yapıları koruyarak doğal kar örtüsü ekle."
                : "Hedef şehirde kar yok ve sıcaklık " + hava.sicaklik + "°C; fotoğraftaki tüm karı, buzu ve kar izlerini tamamen kaldırıp yerleri doğal çim, toprak veya asfalt dokusuyla yeniden oluştur ve " + hava.aciklama + " havasına uyarla.";

        String prompt = "Bu görseli " + hava.sehirAdi + " şehrindeki şu anki ("
                + vakit + ", " + hava.sicaklik + "°C, " + hava.aciklama + ") koşullarına göre düzenle.\n"
                + "Kurallar:\n"
                + "- SADECE tablo, çizgi film/anime, ekran görüntüsü, yazılı meme veya kapalı oda/stüdyo portresi ise görsel üretme ve metinde UYGUN_DEGIL: <kısa Türkçe sebep> yaz.\n"
                + "- Fotoğrafta insan varsa yüz hatlarını, gözlerini, ifadesini ve ten rengini KESİNLİKLE değiştirme ve bozma.\n"
                + "- " + karKurali + "\n"
                + "- Kadrajı bozmadan doğal fotoğraf gerçekçiliğinde düzenle ve sonunda 2 kısa Türkçe cümleyle açıkla.";

        for (String endpoint : GORSEL_MODEL_ENDPOINTS) {
            try {
                JSONArray modalities = new JSONArray();
                modalities.put("IMAGE");
                modalities.put("TEXT");

                JSONObject genConfig = new JSONObject();
                genConfig.put("responseModalities", modalities);

                JSONObject requestBody = istekGovdesiOlustur(prompt, base64Gorsel, genConfig);
                HttpSonuc http = postJson(endpoint + apiKey, requestBody, 12000, 35000);
                if (http.kod < 200 || http.kod >= 300) {
                    continue;
                }

                JSONObject root = new JSONObject(http.govde);
                JSONArray candidates = root.optJSONArray("candidates");
                if (candidates == null || candidates.length() == 0) continue;

                JSONObject content = candidates.getJSONObject(0).optJSONObject("content");
                JSONArray parts = content != null ? content.optJSONArray("parts") : null;
                if (parts == null || parts.length() == 0) continue;

                StringBuilder metinSb = new StringBuilder();
                Bitmap uretilenBitmap = null;

                for (int i = 0; i < parts.length(); i++) {
                    JSONObject part = parts.getJSONObject(i);
                    if (part.has("text")) {
                        String t = part.optString("text", "").trim();
                        if (!t.isEmpty()) {
                            if (metinSb.length() > 0) metinSb.append(' ');
                            metinSb.append(t);
                        }
                    }
                    JSONObject inlineData = part.optJSONObject("inlineData");
                    if (inlineData == null) inlineData = part.optJSONObject("inline_data");
                    if (inlineData != null && uretilenBitmap == null) {
                        String data = inlineData.optString("data", "");
                        if (!data.isEmpty()) {
                            byte[] bytes = Base64.decode(data, Base64.DEFAULT);
                            Bitmap decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.length);
                            if (decoded != null) {
                                uretilenBitmap = boyutlandir(decoded, Math.max(orijinal.getWidth(), orijinal.getHeight()));
                            }
                        }
                    }
                }

                String aciklama = metinSb.toString().trim();
                if (aciklama.contains("UYGUN_DEGIL:")) {
                    int idx = aciklama.indexOf("UYGUN_DEGIL:") + "UYGUN_DEGIL:".length();
                    String sebep = aciklama.substring(idx).trim();
                    return new AiSonuc(null, sebep.isEmpty() ? "Bu görsel hava durumu simülasyonuna uygun değil." : sebep, true);
                }

                if (uretilenBitmap != null) {
                    String sonMesaj = aciklama.isEmpty()
                            ? (hava.sehirAdi + " için güncel hava durumuna göre düzenlendi.")
                            : aciklama;
                    return new AiSonuc(uretilenBitmap, sonMesaj, false, false);
                }
            } catch (Exception ignored) {
            }
        }
        return null;
    }

    private static AiSonuc analizModelIleDene(Bitmap orijinal, String base64Gorsel,
                                              HavaDurumuServisi.HavaBilgisi hava, String vakit,
                                              String tamSaat, boolean geceMi, boolean gunBatimiMi,
                                              boolean karBekleniyor, String apiKey) {
        int sonHataKodu = 0;
        try {
            String karNotu = karBekleniyor
                    ? "Hedef şehirde soğuk/karlı hava hakim."
                    : "Hedef şehirde kar yok (" + hava.sicaklik + "°C, " + hava.aciklama + "); sahneyi bu sıcaklık ve vakit atmosferine göre yorumla.";

            String prompt = "Bu görseli analiz et. Kullanıcı bu fotoğrafın " + hava.sehirAdi
                    + " şehrindeki şu anki (" + vakit + ", " + hava.sicaklik + "°C, " + hava.aciklama
                    + ") hava durumuna göre nasıl görüneceğini görmek istiyor.\n"
                    + "Kurallar:\n"
                    + "1. SADECE bariz yağlı boya/suluboya sanat eseri, çizgi film/anime/karikatür, telefon ekran görüntüsü, yazılı meme veya dış mekanla ilgisiz kapalı oda/stüdyo portresi ise uygun=false döndür ve aciklama alanında kibarca Türkçe açıkla.\n"
                    + "2. Doğa, dağ, karlı manzara, yıldızlı gece gökyüzü, sokak, deniz veya şehir içeren tüm dış mekan fotoğraflarını uygun=true olarak kabul et.\n"
                    + "3. " + karNotu + "\n"
                    + "4. aciklama alanında fotoğrafın içeriğini ve " + hava.sehirAdi + " şehrindeki saat " + tamSaat + " (" + (geceMi ? "gece" : (gunBatimiMi ? "gün batımı" : "gündüz")) + ") koşullarına göre ışık/atmosfer görünümünü 2 kısa Türkçe cümleyle anlat.\n"
                    + "5. efektKategorisi için sadece şu 5 değerden en uygun olanını seç: "
                    + "\"Karlı / Kış\", \"Güneşli / Yaz\", \"Yağmurlu / Kapalı\", \"Gece / Loş\", \"Sonbahar / Nostaljik\".\n"
                    + "Yanıtı SADECE şu JSON formatında ver: "
                    + "{\"uygun\": true, \"aciklama\": \"...\", \"efektKategorisi\": \"...\"}";

            JSONObject genConfig = new JSONObject();
            genConfig.put("responseMimeType", "application/json");
            JSONObject requestBody = istekGovdesiOlustur(prompt, base64Gorsel, genConfig);

            for (String endpoint : ANALIZ_MODEL_ENDPOINTS) {
                HttpSonuc http = postJson(endpoint + apiKey, requestBody, 12000, 25000);
                sonHataKodu = http.kod;
                if (http.kod < 200 || http.kod >= 300) {
                    continue;
                }

                JSONObject root = new JSONObject(http.govde);
                JSONArray candidates = root.optJSONArray("candidates");
                if (candidates == null || candidates.length() == 0) continue;

                JSONObject content = candidates.getJSONObject(0).optJSONObject("content");
                JSONArray parts = content != null ? content.optJSONArray("parts") : null;
                if (parts == null || parts.length() == 0) continue;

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

            return yerelYedekSonuc(orijinal, hava, geceMi,
                    "AI servisi şu an yoğun (HTTP " + sonHataKodu + ") olduğu için canlı hava verisiyle yerel efekt motoru uygulandı.");
        } catch (Exception e) {
            return yerelYedekSonuc(orijinal, hava, geceMi,
                    "AI servisine geçici olarak ulaşılamadığı için canlı hava verisiyle yerel efekt motoru uygulandı.");
        }
    }

    private static JSONObject istekGovdesiOlustur(String prompt, String base64Gorsel, JSONObject genConfig) throws Exception {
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

        JSONObject requestBody = new JSONObject();
        requestBody.put("contents", contents);
        requestBody.put("generationConfig", genConfig);
        return requestBody;
    }

    private static class HttpSonuc {
        final int kod;
        final String govde;

        HttpSonuc(int kod, String govde) {
            this.kod = kod;
            this.govde = govde;
        }
    }

    private static HttpSonuc postJson(String endpoint, JSONObject body, int connectTimeout, int readTimeout) throws Exception {
        HttpURLConnection conn = (HttpURLConnection) new URL(endpoint).openConnection();
        conn.setRequestMethod("POST");
        conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
        conn.setConnectTimeout(connectTimeout);
        conn.setReadTimeout(readTimeout);
        conn.setDoOutput(true);

        try (OutputStream os = conn.getOutputStream()) {
            os.write(body.toString().getBytes(StandardCharsets.UTF_8));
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
        return new HttpSonuc(statusCode, responseSb.toString());
    }

    private static AiSonuc yerelYedekSonuc(Bitmap orijinal, HavaDurumuServisi.HavaBilgisi hava, boolean geceMi, String bilgi) {
        String aciklama = bilgi + " (" + hava.sehirAdi + ": " + hava.sicaklik + "°C, " + hava.aciklama + ")";
        return efektUygulaVeDondur(orijinal, hava, hava.efektKategorisi, geceMi, aciklama, true);
    }

    private static AiSonuc efektUygulaVeDondur(Bitmap orijinal, HavaDurumuServisi.HavaBilgisi hava, String kategori,
                                               boolean geceMi, String aciklama, boolean yerelYedek) {
        Locale tr = Locale.forLanguageTag("tr");
        String havaKucuk = hava.aciklama != null ? hava.aciklama.toLowerCase(tr) : "";
        boolean karYagiyor = havaKucuk.contains("kar");
        boolean donmaNoktasi = hava.sicaklik <= 0.0;

        String sonKategori = kategori != null ? kategori : "";
        if (donmaNoktasi || karYagiyor) {
            sonKategori = "Karlı / Kış";
        } else if (sonKategori.contains("Kar")) {
            sonKategori = havaKucuk.contains("açık") ? "Güneşli / Yaz" : "Sonbahar / Nostaljik";
        }

        if (sonKategori.contains("Yağmur") && !havaKucuk.contains("yağmur") && !havaKucuk.contains("sağanak")) {
            sonKategori = havaKucuk.contains("açık") ? "Güneşli / Yaz" : "Sonbahar / Nostaljik";
        }

        if (!geceMi && sonKategori.contains("Gece")) {
            sonKategori = havaKucuk.contains("açık") ? "Güneşli / Yaz" : "Sonbahar / Nostaljik";
        }

        Bitmap donusturulmus = BugunkuHalMotoru.yerelEfektUygula(
                orijinal, sonKategori, geceMi, karYagiyor || donmaNoktasi, hava.aciklama, hava.sehirAdi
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