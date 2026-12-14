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


## 7 Aralık 2026 — Baran Alihan Değer (T15 Kamera + Ö2 Duygu/Not + Anı kaydetme)

- Araç ve amaç — Claude ile anı ekleme ekranının (fotoğraf çek / galeriden seç, duygu ve not formu, Room'a kaydetme) yazılması.
- Doğrudan kullandığım çıktı — `AniEkleActivity`, `FotoDosyalari` yardımcı sınıfı, `activity_ani_ekle.xml` tasarımı, FileProvider ayarı (`dosya_yollari.xml`, manifest) ve ana ekrandaki geçici giriş butonu.
- Kendi yaptığım işlemler ve değişiklikler — Ekranı Android Studio sihirbazıyla oluşturdum, ViewBinding ve buton yapısını inceledim; duygu etiketlerini Mustafa'nın galeri rozet renkleriyle (Mutlu, Huzurlu, Heyecanlı, Nostaljik, Melankolik) aynı tuttum; metin adlarını T12 ile çakışmayacak şekilde `ani_formu_` önekiyle ayırdım.
- Doğrulama — `assembleDebug` hatasız derlendi; emülatörde fotoğraf çekme → önizleme → duygu + not → Kaydet akışı denendi; fotoğrafın `files/anilar` klasörüne kopyalandığı ve Room `anilar` tablosuna kaydın yazıldığı kontrol edildi.

## 8 Aralık 2026 — Baran Alihan Değer (T16 Anı CRUD: detay, güncelle, sil)

- Araç ve amaç — Claude ile anı detay ekranının (tek anıyı görüntüleme, duygu/not güncelleme, onaylı silme) yazılması.
- Doğrudan kullandığım çıktı — `AniDetayActivity`, `activity_ani_detay.xml`, `FotoDosyalari.aniFotografiniSil` ve ana ekrandaki geçici "Son anıyı aç" butonu.
- Kendi yaptığım işlemler ve değişiklikler — CRUD'un hangi parçasının bende, hangisinin Mustafa'nın galerisinde (listeleme) olduğunu belirledim; galeriden açılış için `AniDetayActivity.ac(context, id)` kısayolunu istedim; T08'de yazdığım `AniDao.guncelle/sil` metotlarının kullanıldığını kontrol ettim.
- Doğrulama — `assembleDebug` hatasız derlendi; emülatörde kayıtlı anı açıldı, duygu Mutlu→Nostaljik ve not değiştirilip Room'da güncellendiği, silme sonrası satırın ve fotoğraf dosyasının kaldırıldığı kontrol edildi.


## 14 Aralık 2026 — Baran Alihan Değer (T20 GPS konum ve şehir adı)

- Araç ve amaç — Claude ile anı ekleme ekranına konum izni, güncel konum alma ve şehir adını bulma özelliğinin eklenmesi.
- Doğrudan kullandığım çıktı — `AniEkleActivity` içindeki konum izni (`RequestMultiplePermissions`), `LocationManagerCompat.getCurrentLocation` ile konum alma, `SehirBulucu` yardımcı sınıfı (Geocoder ile "İlçe, İl"), manifest izinleri, `ic_konum` simgesi ve konum metinleri.
- Kendi yaptığım işlemler ve değişiklikler — Konumun kayıt sırasında `Ani` tablosundaki hazır `enlem`, `boylam`, `konumAdi` alanlarına yazılmasına karar verdim; izin verilmezse anının yine konumsuz kaydedilebilmesini istedim; ekran döndürülünce konumun tekrar sorulmamasını kontrol ettim.
- Doğrulama — `assembleDebug` hatasız derlendi; emülatörde konum Kadıköy'e ayarlandı (`adb emu geo fix`), izin penceresi onaylandı, ekranda "Kadıköy, İstanbul" göründü; kaydedilen anının Room `anilar` tablosunda enlem 40.99, boylam 29.03 ve "Kadıköy, İstanbul" ile yazıldığı kontrol edildi.


## 14 Aralık 2026 — Baran Alihan Değer (Ö3 "O gün vs. bugün" hava kartı)

- Araç ve amaç — Claude ile Open-Meteo üzerinden anının çekildiği yerdeki havayı kaydetme ve detay ekranında bugünkü havayla karşılaştırma.
- Doğrudan kullandığım çıktı — `HavaServisi` yardımcı sınıfı (koordinattan anlık sıcaklık ve hava kodu, Türkçe açıklama), anı ekleme ekranındaki hava satırı, detay ekranındaki "O gün vs. bugün" kartı, `ic_hava` simgesi ve `hava_metinleri.xml`.
- Kendi yaptığım işlemler ve değişiklikler — Kenan'ın `HavaDurumuServisi` sınıfını inceledim; o şehir adıyla çalıştığı için T20'de kaydettiğimiz enlem/boylamı kullanan ayrı bir servis tercih ettim ve hava açıklamalarını onunkiyle aynı tuttum. API anahtarı gerektirmediği için repoya gizli bilgi girmedi.
- Doğrulama — `assembleDebug` hatasız derlendi; emülatörde konum Kadıköy'e ayarlandı, formda "7°C · Parçalı Bulutlu" göründü, anı kaydedildi ve detay ekranındaki kartta "O gün" ve "Bugün" değerleri doğru geldi.
