# Ö4 — Görsel Dönüşüm (Image-to-Image) API Karşılaştırması

Bu doküman, Kameri uygulamasındaki **"Fotoğrafın Bugünkü Hâli" (Ö4)** özelliği için değerlendirilen 3 görsel üretim API'sinin kota, maliyet, hız ve Android (Java) entegrasyon uygunluğunu karşılaştırır.

## Karşılaştırma Tablosu

| Kriter | Gemini API (Imagen / Gemini Image) | Replicate API (SDXL / Flux Img2Img) | Stability AI API (SD3 / Ultra) |
| :--- | :--- | :--- | :--- |
| **Ücretsiz Kota / Başlangıç** | Google AI Studio üzerinden ücretsiz geliştirici katmanı (dakika/gün limitli) | Sınırlı ücretsiz deneme kredisi; sonrası kullanım başına ödeme | Kayıt sonrası sınırlı başlangıç kredisi (yaklaşık 25 kredi) |
| **Ortalama Yanıt Süresi** | ~4 – 8 saniye | ~6 – 15 saniye (cold start varsa daha uzun) | ~4 – 10 saniye |
| **Image-to-Image Desteği** | Görsel + metin prompt ile düzenleme destekli | Çok sayıda açık kaynaklı Img2Img modeli mevcut | Doğrudan `image-to-image` REST endpoint'i mevcut |
| **Android (Java) Entegrasyonu** | Standart HTTPS/REST (OkHttp / Retrofit) ile JSON + Base64 | İki aşamalı REST (istek oluştur + sonucu polling ile çek) | Tek aşamalı `multipart/form-data` REST isteği |
| **Artıları** | Ücretsiz geliştirici kotası öğrenci projesi için erişilebilir | Model çeşitliliği yüksek | Görsel kalitesi ve prompt uyumu yüksek |
| **Eksileri** | Bölgesel/model bazlı kota değişimleri yaşanabilir | Asenkron polling yapısı ekstra kod gerektirir | Ücretsiz kredi çabuk tükenir |

## Ön Karar ve B Planı (Fallback)
- **Birincil Aday:** Ücretsiz geliştirici kotası ve standart REST entegrasyonu nedeniyle **Gemini API** (alternatif olarak Stability AI başlangıç kredisi).
- **Çevrimdışı / Kota Aşımı Yedeği:** İnternet bağlantısı yoksa veya API kotası dolarsa, uygulama hata verip çökmeden Üye 1'in hazırladığı **yerel renk/mevsim filtresi yedeğine** (fallback) düşecektir.
- **Önbellekleme:** Üretilen görsel cihaz depolamasına kaydedilecek ve `anilar.ai_foto_yolu` sütununa yazılarak aynı fotoğraf için tekrar API çağrısı yapılmayacaktır.