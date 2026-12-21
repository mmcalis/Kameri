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

    private static final String GORSEL_MODEL_ENDPOINT =
            "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash-image:generateContent?key=";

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

        String karKurali = karBekleniyor
                ? "Hedef şehirde kar/soğuk koşulu var; mevcut arazi ve mimari yapıyı koruyarak doğal kar örtüsü ve atmosfer ekle."
                : "Hedef şehirde kar yağışı yok ve sıcaklık " + hava.sicaklik + "°C; fotoğraftaki tüm karı, buzu, kırağıyı ve kar izlerini tamamen temizle, yerleri ve yamaçları doğal toprak, kuru/yeşil çim veya kuru/ıslak asfalt dokusuyla yeniden oluştur ve sahneyi " + hava.aciklama + " havasına uyarla.";

        Bitmap kucukBitmap = boyutlandir(orijinal, 768);
        String base64Gorsel = bitmapToBase64(kucukBitmap);

        String prompt = "Bu görseli analiz et ve " + hava.sehirAdi + " şehrindeki şu anki ("
                + vakit + ", " + hava.sicaklik + "°C, " + hava.aciklama + ") koşullarına göre düzenle.\n"
                + "Uygunluk kuralları:\n"
                + "- SADECE yağlı boya/suluboya tablo, çizgi film/anime/karikatür, ekran görüntüsü, yazılı meme veya dış hava ile ilgisiz kapalı oda/stüdyo portresi ise görsel üretme ve metinde UYGUN_DEGIL: <kısa Türkçe sebep> yaz.\n"
                + "- Doğa, dağ, karlı manzara, yıldızlı gece, samanyolu, sokak veya şehir içeren gerçekçi/HDR dış mekan görsellerini kabul et.\n"
                + "Düzenleme kuralı:\n"
                + "- " + karKurali + "\n"
                + "- Kadrajı, ana yapıların konumunu ve yapay/parlak filtre hissini bozmadan doğal fotoğraf gerçekçiliğinde düzenle.\n"
                + "- Yanıtın sonunda 2 kısa Türkçe cümleden oluşan sahne açıklaması ver.";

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

            JSONArray modalities = new JSONArray();
            modalities.put("IMAGE");
            modalities.put("TEXT");

            JSONObject genConfig = new JSONObject();
            genConfig.put("responseModalities", modalities);

            JSONObject requestBody = new JSONObject();
            requestBody.put("contents", contents);
            requestBody.put("generationConfig", genConfig);

            HttpURLConnection conn = (HttpURLConnection) new URL(GORSEL_MODEL_ENDPOINT + apiKey).openConnection();
            conn.setRequestMethod("POST");
            conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
            conn.setConnectTimeout(15000);
            conn.setReadTimeout(45000);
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
                        "AI görsel servisi şu an yoğun (HTTP " + statusCode + ") olduğu için yerel efekt motoru uygulandı.");
            }

            return yanitiCozumle(responseSb.toString(), orijinal, hava, geceMi, karBekleniyor);

        } catch (Exception e) {
            return yerelYedekSonuc(orijinal, hava, geceMi,
                    "AI görsel servisine ulaşılamadığı için yerel efekt motoru uygulandı.");
        }
    }

    private static AiSonuc yanitiCozumle(String jsonStr, Bitmap orijinal, HavaDurumuServisi.HavaBilgisi hava,
                                         boolean geceMi, boolean karBekleniyor) throws Exception {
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
            if (inlineData == null) {
                inlineData = part.optJSONObject("inline_data");
            }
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

        String kategori = karBekleniyor ? "Karlı / Kış" : hava.efektKategorisi;
        String sonMesaj = aciklama.isEmpty()
                ? "Görsel çıktısı alınamadığı için yerel efekt motoru uygulandı."
                : aciklama;
        return efektUygulaVeDondur(orijinal, hava, kategori, geceMi, sonMesaj, true);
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