# Yapay zekâ kullanım günlüğü

## 26 Kasım 2026 — Muhammet Mustafa Çalış

- Araç ve amaç — ChatGPT ile Java/XML proje iskeletini hazırlama.
- Doğrudan kullandığım çıktı — [Aynen kullandığın kod veya önerileri yaz.]
- Kendi yaptığım işlemler ve değişiklikler — [Gerçekte uyguladığın adımları yaz.]
- Doğrulama — [Kullandığın cihaz veya emülatör, derleme sonucu ve ekranda gördüğün yazı.]


## 28 Kasım 2026 - Kenan Berk Eriş

- Araç ve amaç - Gemini ile GitHub iş akışını (dal/PR) kurma ve Ö4 özelliği için 3 görsel API (Gemini, Replicate, Stability) karşılaştırma dokümanını hazırlama.
- Doğrudan kullandığım çıktı - `docs/ai-api-karsilastirma.md` dosyasındaki karşılaştırma tablosu taslağı ve GitHub Desktop adımları.
- Kendi yaptığım işlemler ve değişiklikler - Depoyu klonlayıp kendi `feature/` dalımı açtım, mevcut günlük formatına uygun kaydımı ekledim ve API kriterlerini Kameri'nin Ö4 gereksinimlerine göre kontrol ettim.
- Doğrulama - VS Code'da Markdown dosyalarının düzgün görüntülendiği ve GitHub Desktop üzerinden PR oluşturulduğu doğrulandı.

## 29 Kasım 2026 — Baran Alihan Değer

- Araç ve amaç — Claude ile T08 Room veritabanı şemasını öğrenme ve hata ayıklama.
- Doğrudan kullandığım çıktı — `AlbumAni` içindeki ForeignKey/Index bloğu.
- Kendi yaptığım işlemler ve değişiklikler — 4 tablonun alanlarını ve tiplerini belirledim; entity sınıflarını, `AniDao` ve `AppDatabase` (Singleton) sınıflarını yazdım.
- Doğrulama — Ctrl+F9 ile hatasız derlendi, uygulama emülatörde açıldı.


## 28 Kasım 2026 - Kenan Berk Eriş (Ö6 Prototip)

- Araç ve amaç - Gemini ile Ö6 galeri temizleme modülü için cihaz üzerinde (offline) çalışan ekran görüntüsü ve Laplacian varyansı bulanıklık tespit sınıfının (`GaleriTemizlikAnalizoru.java`) taslağını oluşturma.
- Doğrudan kullandığım çıktı - Gri tonlama, 3x3 Laplacian çekirdeği ve varyans hesabı içeren Java sınıf taslağı.
- Kendi yaptığım işlemler ve değişiklikler - Sınıfı projenin `com.kameri.app.temizlik` paket yapısına yerleştirdim, algoritma mantığını ve eşik değerini inceledim.
- Doğrulama - Dosyanın paket yapısıyla uyumlu şekilde eklendiği ve yeni `feature/` dalında commit edildiği doğrulandı.

## 3 Aralık 2026 - Kenan Berk Eriş (Ö6 Temizlik Ekranı ve Room Entegrasyonu)

- Araç ve amaç - Gemini ile `TemizlikOnerisiDao` arayüzü, `activity_temizlik.xml` ekran tasarımı ve `TemizlikActivity.java` kodunun oluşturulması.
- Doğrudan kullandığı çıktı - Room DAO sorgu şablonu (`ekle`, `bekleyenOnerileriGetir`, `durumGuncelle`, `uriVarMi`) ve `AlertDialog` onaylı karar mekanizması.
- Kendi yaptığı işlemler ve değişiklikler - `AppDatabase` bağlantısını yaptım, emülatörde gerçek fotoğraflarla test ettim; yüksek kontrastlı bulanık fotoğraflar için `BULANIKLIK_ESIGI` değerini `350.0` olarak kalibre ettim ve ham skoru kullanıcı için `%0–100` netlik yüzdesine çevirdim.
- Doğrulama - Emülatörde fotoğraf seçimi, bulanıklık tespiti, onaylı silme ve Room veritabanı sayaç güncellemesi canlı olarak test edilip doğrulandı.

### 3. Hafta — Ö4: Fotoğrafın Bugünkü Hâli & Before/After Altyapısı (Üye 3)
- **Arayüz ve Before/After Karşılaştırma:** `activity_ai_bugunku_hal.xml` ve `AiBugunkuHalActivity.java` oluşturuldu. `SeekBar` ve `setClipBounds` kullanılarak orijinal ve dönüştürülmüş görseller arasında canlı kaydırmalı karşılaştırma eklendi.
- **Şehir Seçici İyileştirmesi:** Yazım hatalarından kaynaklanan yanlış konum eşleşmelerini önlemek için serbest metin kutusu yerine 81 il ve büyük dünya şehirlerini içeren `AutoCompleteTextView` yapısına geçildi.
- **Canlı Hava Durumu Entegrasyonu:** `HavaDurumuServisi.java` ile Open-Meteo Geocoding ve Forecast API üzerinden ücretsiz, anahtarsız anlık sıcaklık ve hava durumu verisi çekildi.
- **Güvenli API Anahtarı Yönetimi:** `local.properties` ve `build.gradle.kts` (`BuildConfig.GEMINI_API_KEY`) üzerinden API anahtarı GitHub'a sızdırılmadan projeye bağlandı.
- **Bellek ve Hata Yönetimi:** Yüksek çözünürlüklü fotoğraflarda bellek taşmasını (OOM) önlemek için `inSampleSize` ile ölçekli yükleme ve ağ kesintileri için kullanıcı dostu Türkçe hata mesajları eklendi.
- **Not (AI Modeli):** Gemini ücretsiz katmanda doğrudan görsel üretim modelinin (`gemini-2.5-flash-preview-image`) `limit: 0` kota sınırına takıldığı tespit edildi; ekip kararıyla ücretsiz Vision analizi + hibrit dönüşüm veya alternatif görsel API entegrasyonu değerlendirilecek.

### 15 Aralık 2026 — Muhammet Mustafa Çalış — T24 Yerel Efekt Yedeği
- Araç ve amaç — ChatGPT ile internet bağlantısı olmadığında çalışabilecek yerel efekt mekanizmasının geliştirilmesi.
- Doğrudan yararlandığım çıktı — Yerel efekt seçimi, bağlantı hatasında örnek bulut önizlemesi, efekt kaynağının gösterilmesi ve otomatik cihaz testi.
- İncelediğim ve uyguladığım bölüm — Mevcut efekt motorunun çevrimdışı çalışması, karşılaştırma çubuğu ve orijinal fotoğrafın korunması.
- Kontrol — Medium Phone API 37.0 emülatöründe yağmur, kar, bulut ve gece efektleri denendi. İnternet kesintisinde örnek bulut efekti gösterildi. Karşılaştırma çubuğu ve orijinal fotoğraf kontrol edildi. Otomatik cihaz testi başarılı oldu.
- Sonuç ve kalan iş — API anahtarı tanımlı olmadığında yerel efekt motorunun devreye girdiği doğrulandı. Gemini ile gerçek görsel analizi ortak entegrasyon aşamasında kontrol edilecek.
