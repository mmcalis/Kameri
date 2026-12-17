# Kameri · K1 karar notu

**Hedef tarih** — 29 Kasım 2026  
**Karar durumu** — Ekip yanıtı bekleniyor.

## Ekibin teyit edeceği kapsam

- **Teknoloji** — Android uygulaması, Java ve XML. Yerel veriler Room/SQLite ile tutulacak. Paylaşım için Firebase düzeni Alihan'ın denemesiyle teyit edilecek.
- **Roller** — Mustafa arayüz, renk ve albümleri yürütür. Alihan yerel veri, cihaz, hava ve paylaşımı üstlenir. Kenan AI, sosyal akış ve teslimi koordine eder.
- **Ekranlar** — Ana galeri, anı ekleme, anı detayı, AI karşılaştırma, harita, albümler, temizlik önerileri, sosyal akış ve giriş/profil.
- **Altı özgün özellik** — Renk sınıflandırma, duygu ve anı günlüğü, o gün ve bugün hava kıyası, fotoğrafın bugünkü hâli, akıllı albümler ve galeri temizliği.
- **Esnek işler** — Benzer/kopya fotoğraf tespiti ile aylık duygu-renk takvimi.

## Görüşmede veya ekip yazışmasında doldur

| Sorumlu | Gözden geçirilecek çıktı | Gerçek sonuç, karar veya bekleyen konu |
|---|---|---|
| Mustafa | Dokuz ekran ve iki onay penceresi, T07 PR #4'ün durumu, HSV örnek sayısı ve eşik kararı | Dokuz ekran ve iki onay penceresi hazır. PR #4 açık. Kenan onayladı, Alihan’ın incelemesi bekleniyor. HSV denemesinde 6 fotoğrafın 5’i beklediğim kategoriyle eşleşti. Başlangıç eşiklerini korudum. |
| Alihan · T08 | Yerel veritabanındaki `anilar`, `albumler`, `album_anilari` ve `temizlik_onerileri` tabloları. Manuel albüm ile anı arasındaki ilişki | anilar, albumler, album_anilari ve temizlik_onerileri tabloları ile albüm–anı ilişkisinin uygulama durumu için Alihan’ın teyidi bekleniyor. |
| Alihan · T09 | Firebase kullanıcıları, gönderiler, yorumlar, beğeniler ve fotoğraf depolama kararı. Paylaşımda not ve konum tercihi | Firebase kullanıcı, gönderi, yorum ve beğeni yapısı ile fotoğrafların depolanacağı yer için Alihan’ın teyidi bekleniyor. |
| Kenan · T10 | Üç görsel API denemesinin süre, kota ve maliyet karşılaştırması. Seçilen sağlayıcı veya açık kalan engel | Gemini, Replicate ve Stability karşılaştırması ana dala eklendi. Gemini birincil aday, çevrimdışı veya kota dolduğunda yerel filtre yedek çözüm olarak önerildi. Gerçek örnek dönüşüm sonuçlarının teyidi bekleniyor. |
| Kenan · T11 | Ekran görüntüsü ve bulanık kare denemesinin sonucu | PR #8’de dosya adına göre ekran görüntüsü ve Laplacian varyansına göre bulanıklık tespit prototipi var. Örnek fotoğraflardaki deneme sonucu bekleniyor. |

## Son karar

- Ekibin onayladığı kararlar —
- Açık madde varsa konu, sorumlusu ve takip tarihi —
- Onay veren ekip üyeleri ve gerçek onay tarihi —

Ekip teknoloji, roller, kapsam ve veri modelini teyit ettiğinde karar durumunu ve Gantt'taki K1 satırını güncelle.
