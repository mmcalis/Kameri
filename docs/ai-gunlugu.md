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

## 10 Aralık 2026 – Ö6: AI Galeri Temizleme Modülü
- **Kullanılan Araç:** Gemini
- **Kapsam:** Mevcut Room veritabanı şemasına (`com.kameri.app.data`) dokunmadan cihaz içi (offline) galeri tarama, analiz ve temizleme ekranının uçtan uca geliştirilmesi.
- **Yapılan Çalışmalar:**
    - `AndroidManifest.xml` dosyasına Android sürümlerine uygun galeri okuma izinleri eklendi.
    - `GaleriTemizlikAnalizoru.java` güncellendi: ekran görüntüsü tespiti, indirilen görsel tespiti (`Download`, sosyal medya klasörleri, `.webp`/MIME), `inSampleSize` ile RAM/OOM koruması, 3×3 Crete algısal netlik metriği (`BULANIKLIK_ESIGI = 42.0`) ve 64-bit `dHash` benzer kare tespiti (`BENZERLIK_ESIGI = 8`) eklendi.
    - `GaleriTarayici.java` oluşturuldu: `MediaStore` üzerinden arka planda galeri taraması, `ekran_goruntusu → bulanik → indirilen → benzer` öncelik sırasıyla Room (`temizlik_onerileri`) kaydı ve eski/bozuk kayıtların doğrulanması sağlandı.
    - `TemizlikActivity.java`, `TemizlikOneriAdapter.java`, `activity_temizlik.xml` ve `item_temizlik_oneri.xml` tamamlandı: kategori filtreleri, kart üzerinde **Görseli Göster** (büyük önizleme), **Tut**, **Sil**, çoklu seçim ve Android 11+ için `MediaStore.createDeleteRequest` ile sistem onaylı gerçek silme akışı eklendi.
- **Test & Düzeltmeler:** Emülatör testlerinde gece/bokeh fotoğrafı netlik ayrımı ve `RGB_565` basamaklanma kaynaklı yanlış skorlar 3×3 algısal netlik filtresi ve `ARGB_8888` okuma ile giderildi; tüm filtre ve silme akışları doğrulandı.
