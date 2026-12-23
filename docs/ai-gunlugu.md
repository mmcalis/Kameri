# Yapay zekâ kullanım günlüğü

## 26 Kasım 2026 — Muhammet Mustafa Çalış

- Araç ve amaç — ChatGPT ile Java/XML proje iskeletini hazırlama.

## 28 Kasım 2026 — T07 Ekran Taslakları ve Prototip Geçişleri

- **Kullanılan AI / tasarım önerisi:** Dokuz ekranı ilk aşamada sade gri kutularla (kaba taslak) çizmek; `Silme Onayı` ve `Paylaşım Onayı` pencerelerini telefon ekranı dışına ayrı birer `Frame` olarak çıkarıp `Open overlay` / `Close overlay` ile bağlamak; oturumu kapalı kullanıcı için `Paylaş → Giriş / Profil → Paylaşım Onayı` yolunu çizip diğer oturum senaryolarını akış belgesinde not olarak belirtmek.
- **Kendi verdiğim yerleşim ve tasarım kararı:** Alt ekranlarda başlık kutusunu sağ üst köşeye konumlandırmak; alt menü düğmelerini ve harita konum işaretlerini pembe, onay kutusu düğmelerini mor renkle ayırarak tıklanabilir alanları belirginleştirmek; `Albümler` ekranında `Albüm sil` etiketini ve dört otomatik albüm kutusunun (`Renk`, `Duygu`, `Şehir`, `Ay`) yerleşimini çerçeveye sığacak şekilde düzenlemek.
- **Figma `Present` ile denenen geçişler:**
  - `Ana Galeri (+) → Kamera ve Anı Ekle (Kaydet) → Anı Detayı (Bugünkü hâlini gör) → AI Zaman Karşılaştırma → ←`
  - `Ana Galeri (Huzurlu)`, `Harita (Palandöken Anısı)` ve `Albümler (Örnek fotoğraf)` üzerinden `Anı Detayı`'na geçiş ve `←` (`Back`) ile geri dönüş
  - `Temizlik Önerileri → Seçilenleri sil` (`On tap` / `Open overlay`) → `Silme Onayı → İptal` (`Close overlay`)
  - `Anı Detayı → Paylaş → Giriş / Profil → Giriş Yap → Paylaşım Onayı → Akışta Paylaş → Sosyal Akış` ve 4 ana ekran arası alt menü geçişleri
- Doğrudan kullandığım çıktı — [Aynen kullandığın kod veya önerileri yaz.]
- Kendi yaptığım işlemler ve değişiklikler — [Gerçekte uyguladığın adımları yaz.]
- Doğrulama — [Kullandığın cihaz veya emülatör, derleme sonucu ve ekranda gördüğün yazı.]


## 28 Kasım 2026 - Kenan Berk Eriş

- Araç ve amaç - Gemini ile GitHub iş akışını (dal/PR) kurma ve Ö4 özelliği için 3 görsel API (Gemini, Replicate, Stability) karşılaştırma dokümanını hazırlama.
- Doğrudan kullandığım çıktı - `docs/ai-api-karsilastirma.md` dosyasındaki karşılaştırma tablosu taslağı ve GitHub Desktop adımları.
- Kendi yaptığım işlemler ve değişiklikler - Depoyu klonlayıp kendi `feature/` dalımı açtım, mevcut günlük formatına uygun kaydımı ekledim ve API kriterlerini Kameri'nin Ö4 gereksinimlerine göre kontrol ettim.
- Doğrulama - VS Code'da Markdown dosyalarının düzgün görüntülendiği ve GitHub Desktop üzerinden PR oluşturulduğu doğrulandı.

## 29 Kasım 2026 — Muhammet Mustafa Çalış — HSV renk denemesi ve K1

- Araç ve amaç — ChatGPT’den renk testini çalıştırma, Logcat çıktısını yorumlama ve ölçümleri tabloya aktarma konusunda yardım aldım.
- Doğrudan kullandığım çıktı — RenkEsigiDenemesiTest sınıfını, HSV ölçüm tablosunu ve sonuçları açıklamak için hazırlanan metin taslağını kullandım.
- Kendi yaptığım çalışma — Altı fotoğraf seçtim ve testi Android emülatöründe çalıştırdım. Her fotoğrafın dosya adını, baskın rengini, HSV değerlerini ve çıkan kategoriyi docs/hsv-denemesi.md dosyasına kaydettim.
- Doğrulama — Altı fotoğrafın her biri için bir ölçüm satırı aldım. Açık mavi dekor fotoğrafında (images (1).jpg) baskın renk #E8F0F8, doygunluk 0.065 çıktı. Bu değer 0.12 eşiğinin altında kaldığı için test fotoğrafı Monokrom olarak sınıflandırdı. Bu ilk denemede başlangıç eşiklerini korudum.
- K1 durumu — Kendi renk denememi tamamladım. Teknoloji, roller, kapsam ve veri modeli için ekip teyidi bekleniyor.

## 29 Kasım 2026 — Baran Alihan Değer

- Araç ve amaç — Claude ile T08 Room veritabanı şemasını öğrenme ve hata ayıklama.
- Doğrudan kullandığım çıktı — `AlbumAni` içindeki ForeignKey/Index bloğu.
- Kendi yaptığım işlemler ve değişiklikler — 4 tablonun alanlarını ve tiplerini belirledim; entity sınıflarını, `AniDao` ve `AppDatabase` (Singleton) sınıflarını yazdım.
- Doğrulama — Ctrl+F9 ile hatasız derlendi, uygulama emülatörde açıldı.

## 1 Aralık 2026 — Baran Alihan Değer

- Araç ve amaç — Claude ile T09 Firebase kurulumu ve Gradle ayarları.
- Doğrudan kullandığım çıktı — Gradle'daki Firebase satırları ve `docs/firebase-yapisi.md` notu.
- Kendi yaptığım işlemler ve değişiklikler — Firebase projesini açtım, Android uygulamasını kaydettim, Authentication ve Firestore'u etkinleştirdim; Storage ücretli olduğu için fotoğrafları Firestore'da Base64 saklama kararını verdim.
- Doğrulama — Gradle sync ve derleme hatasız tamamlandı.

## 28 Kasım 2026 - Kenan Berk Eriş (Ö6 Prototip)

- Araç ve amaç - Gemini ile Ö6 galeri temizleme modülü için cihaz üzerinde (offline) çalışan ekran görüntüsü ve Laplacian varyansı bulanıklık tespit sınıfının (`GaleriTemizlikAnalizoru.java`) taslağını oluşturma.
- Doğrudan kullandığım çıktı - Gri tonlama, 3x3 Laplacian çekirdeği ve varyans hesabı içeren Java sınıf taslağı.
- Kendi yaptığım işlemler ve değişiklikler - Sınıfı projenin `com.kameri.app.temizlik` paket yapısına yerleştirdim, algoritma mantığını ve eşik değerini inceledim.
- Doğrulama - Dosyanın paket yapısıyla uyumlu şekilde eklendiği ve yeni `feature/` dalında commit edildiği doğrulandı.


## 2 Aralık 2026 — Muhammet Mustafa Çalış — T12 tema ve gezinme

- Araç ve amaç — Kameri’nin Figma taslaklarındaki dört ana sekmeyi Java/XML uygulamasına taşımak için ChatGPT’den yardım aldım.
- Doğrudan kullandığım çıktı — Açık ve koyu tema kaynaklarını, alt menüyü, gezinme grafiğini ve ekranları bağlayan Java kodunu kullandım.
- Kendi yaptığım çalışma — T12 değişikliklerini çalışma dalıma uyguladım. Uygulamayı Android Studio’da derleyip sekmeleri ve Anı ekle geçişini emülatörde denedim.
- Doğrulama — Medium Phone API 37.0 üzerinde dört sekme açıldı. Anı ekle ekranından hem üstteki okla hem Android’in geri hareketiyle Galeri’ye döndüm. Ekranı döndürünce Harita seçili kaldı. Açık ve koyu temada yazıları ve seçili sekmeyi kontrol ettim.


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

## 4 Aralık 2026 — Muhammet Mustafa Çalış — T13 ana galeri

- Araç ve amaç — ChatGPT ile ana galeri arayüzünün hazırlanması, Room veritabanındaki anıların listelenmesi ve duygu rozetlerinin oluşturulması.
- Doğrudan kullandığım çıktı — Java/XML galeri kodu, RecyclerView adaptörü, Room sorgusu, renkli duygu rozetleri ve yerel önizleme kodu.
- Kendi yaptığım çalışma — T12 dalını güncelledim. T13 çalışma dalını oluşturdum, galeri kodlarını projeye uyguladım ve emülatörde denedim. Geçici önizleme değişikliklerini geri aldım.
- Doğrulama — Medium Phone API 37.0 üzerinde altı fotoğrafın iki sütunda gösterildiğini, beş farklı duygu rozetini ve etiketsiz kartı kontrol ettim. Açık ve koyu temayı, ekran döndürmeyi, Anı Ekle ve Temizlik ekranlarına geçişleri denedim.
- Bekleyen çalışma — Kamera, anı kaydetme ve anı detay ekranlarının ekip çalışmalarına bağlanması.


## 5 Aralık 2026 — Muhammet Mustafa Çalış — T14 galeri araması

- Araç ve amaç — Galeride not ve duyguya göre arama eklemek için ChatGPT’den destek aldım.
- Doğrudan kullandığım çıktı — Java arama sınıfını, galeri ekranı değişikliklerini, XML kaynaklarını, birim testlerini ve geçici önizleme kodunu kullandım.
- Kendi yaptığım çalışma — T14 dalını açtım, değişiklikleri uyguladım, örnek kayıtlarla sonuçları karşılaştırdım ve geçici önizlemeyi geri aldım.
- Doğrulama — 10 birim testi geçti. Medium Phone API 37.0 üzerinde “Palandöken” ve “palandoken” aynı etiketsiz anıyı, “Huzurlu” ilk anıyı, “gunes” iki anıyı gösterdi. Eşleşmeyen aramayı temizlediğimde altı kart geri geldi. Ekran döndürmeyi, iki temayı ve normal uygulamaya dönüşü kontrol ettim.
- Bekleyen çalışma — Ekip ekranları birleştiğinde gerçek bir anı ekleyip not ve duygu değişikliklerinin arama sonuçlarına yansımasını birlikte deneyeceğiz.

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

## 10 Aralık 2026 – Ö6: AI Galeri Temizleme Modülü
- **Kullanılan Araç:** Gemini
- **Kapsam:** Mevcut Room veritabanı şemasına (`com.kameri.app.data`) dokunmadan cihaz içi (offline) galeri tarama, analiz ve temizleme ekranının uçtan uca geliştirilmesi.
- **Yapılan Çalışmalar:**
  - `AndroidManifest.xml` dosyasına Android sürümlerine uygun galeri okuma izinleri eklendi.
  - `GaleriTemizlikAnalizoru.java` güncellendi: ekran görüntüsü tespiti, indirilen görsel tespiti (`Download`, sosyal medya klasörleri, `.webp`/MIME), `inSampleSize` ile RAM/OOM koruması, 3×3 Crete algısal netlik metriği (`BULANIKLIK_ESIGI = 42.0`) ve 64-bit `dHash` benzer kare tespiti (`BENZERLIK_ESIGI = 8`) eklendi.
  - `GaleriTarayici.java` oluşturuldu: `MediaStore` üzerinden arka planda galeri taraması, `ekran_goruntusu → bulanik → indirilen → benzer` öncelik sırasıyla Room (`temizlik_onerileri`) kaydı ve eski/bozuk kayıtların doğrulanması sağlandı.
  - `TemizlikActivity.java`, `TemizlikOneriAdapter.java`, `activity_temizlik.xml` ve `item_temizlik_oneri.xml` tamamlandı: kategori filtreleri, kart üzerinde **Görseli Göster** (büyük önizleme), **Tut**, **Sil**, çoklu seçim ve Android 11+ için `MediaStore.createDeleteRequest` ile sistem onaylı gerçek silme akışı eklendi.
- **Test & Düzeltmeler:** Emülatör testlerinde gece/bokeh fotoğrafı netlik ayrımı ve `RGB_565` basamaklanma kaynaklı yanlış skorlar 3×3 algısal netlik filtresi ve `ARGB_8888` okuma ile giderildi; tüm filtre ve silme akışları doğrulandı.

## 11 Aralık 2026 — K2 galeri ve anı bağlantısı — Muhammet Mustafa Çalış

- Araç ve amaç — T14 galerisi ile Alihan’ın anı ekleme ve detay çalışmalarını bağlamak için ChatGPT kullandım.
- Doğrudan kullandığım çıktı — Sürüm kontrollü birleştirme betiği, ekran bağlantıları, geri düğmeleri ve deneme adımları.
- Kendi çalışmam — Ayrı dalda birleşimi uyguladım, dosyaları inceledim ve emülatörde gerçek kayıtlarla denedim. Kamera, kayıt ve detay işlemlerinin temel kodu Baran Alihan Değer’e ait.
- Doğrulama — Galeriden kayıt, not ve duygu araması, detay, güncelleme, silmeden vazgeçme, onaylı silme, yeniden açılış, Room tablosu ve dosya temizliği geçti. Kamera sonucunu #19’da belirttim.
- Takip — Birleşik sürümün ekip incelemesi ve ana dala alınması.

## 11 Aralık 2026 — Ö1 renk analizi — Muhammet Mustafa Çalış

- Araç ve amaç — İlk haftanın HSV denemesini gerçek anı ekleme ve detay ekranlarına taşımak için ChatGPT kullandım.
- Doğrudan kullandığım çıktı — Palette analizi, eşik sınıfı, renk önizlemesi, Room güncellemesi ve testler.
- Kendi çalışmam — Değişiklikleri uyguladım. Örnekleri emülatöre aktardım, renkleri karşılaştırdım ve kaydedilen veriyi inceledim.
- Doğrulama — 5/5 örnek geçti (Doğa #28A040, Sıcak #E04020, Soğuk #0068C0, Pastel #F0C8D8, Monokrom #808080). Yeniden açılışta renk bilgisi korundu; eski kayıt tamamlaması (cihaz testi verileri sıfırladığı için) ve not değişikliği sonrası renk koruması bu turda ayrıca denenmedi. Cihaz testleri (RenkAnaliziCihazTest) geçti. Gerçek fotoğraf gözlemi bu turda yapılmadı, yalnızca 5 tek renk örneği doğrulandı.
- Takip — T19’da renk ve metin filtresini birlikte deneyeceğim.

## 12 Aralık 2026 — T19 galeri renk filtresi — Muhammet Mustafa Çalış

- Araç ve amaç — Renk filtresini not ve duygu aramasıyla birleştirmek için ChatGPT kullandım.
- Doğrudan kullandığım çıktı — XML renk seçenekleri, galeri bağlantısı, birlikte filtreleme ve dört yeni birim testi.
- Kendi çalışmam — Yamayı uyguladım, beş örnekle beklenen ve gerçek sonuçları karşılaştırdım.
- Doğrulama — kis aramasıyla iki kış örneğini gördüm. Soğuk seçilince Kış gölü kaldı. Huzurlu ve Doğa ile yeşil kayıt geldi. Boş sonuç, döndürme ve iki tema sonucu geçti.
- Takip — Ö5 albümleri ve ortak sürüm denemesi.

## 12 Aralık 2026 — Ö5 albüm başlangıcı — Muhammet Mustafa Çalış

- Araç ve amaç — Manuel ve otomatik albümler için ChatGPT kullandım.
- Doğrudan kullandığım çıktı — Room albüm işlemleri, albüm ekranı, gruplama kuralları ve test sınıfları.
- Kendi çalışmam — Ayrı dalda kodu uyguladım ve manuel albüm akışını örnek anılarla denedim.
- Doğrulama — Oluşturma, ad değiştirme, üye ekleme ve çıkarma, yeniden açılış ve albüm silme sonucu geçti. Cihaz testleri (AlbumDaoCihazTest 2/2) ve 23 yerel test geçti.
- Bekleyen — Otomatik grupları ve T20 ile gelen gerçek şehir bilgisini doğrulayacağım.

## 13 Aralık 2026 — Muhammet Mustafa Çalış — Ö5 doğrulaması

- Araç ve amaç — ChatGPT ile hazırlanan albüm deneme planını kullandım.
- Kendi çalışmam — Renk, duygu, şehir ve ay gruplarını inceledim. Üyelik değişikliğini ve silme davranışını karşılaştırdım.
- Sonuç — Renk geçti (5/5), duygu geçti (Yayla Huzurlu -> Mutlu -> Huzurlu), şehir T20 henüz bu dalda olmadığı için boş durumda çökmeden açıldı, ay geçti (2026-12), silme geçti (iki albüme bağlı geçici anı silinince iki üyelik de kalktı; döndürme ve açık/koyu tema geçti).
- Bekleyen veya yaptığım düzeltme — Alihan’ın T20 konumAdi biçimiyle gerçek şehir grubu doğrulaması ve ekip dallarıyla K3 ortak sürüm kontrolü bekleniyor.

## 16 Aralık 2026 — Muhammet Mustafa Çalış — SCRUM-34 ve Ö1 doğrulaması

- Araç ve amaç — ChatGPT ile şehir gruplamasını T20 konum biçimiyle uyumlu hâle getirmek ve renk analizinin kalan kontrollerini tamamlamak.
- Doğrudan kullandığım çıktı — KonumEtiketi sınıfı, albüm gruplaması değişikliği ve üç yeni birim testi.
- Kendi çalışmam — Yamayı albüm dalına uyguladım. Eski ve yeni konum biçimlerini, aynı ilin farklı ilçelerini ve boş konum davranışını kontrol ettim.
- Doğrulama — AlbumGruplariTest 7/7 başarılı. Gradle derlemesi ve birim testleri geçti.
- Ö1 kontrolü — Gerçek fotoğrafta not ve duygu güncellendiğinde renk kategorisi ve HEX değeri korundu. Eski K2 kaydının renk bilgisi yeni sürümde tamamlandı. Okunamayan görsel kontrolü geçti.
- Bekleyen — T20 ile gerçek konum kaydı ve ortak sürümde şehir gruplaması doğrulaması.

## 17 Aralık 2026 — Muhammet Mustafa Çalış — T25 arayüz durumları

- Araç ve amaç — Galeride yükleme, boş sonuç, görsel hatası ve çevrimdışı durumlarını ayırmak için ChatGPT kullandım.
- Yararlanılan çıktı — İlk Room sonucunu bekleme, filtre temizleme, Glide ile görseli tekrar yükleme ve ağ uyarısı.
- Uygulama ve gözlem — Ek gözlem kaydedilmedi.
- Cihaz — pixel 5
- Kontroller — Boş galeri — geçti • Arama ve filtre — geçti • Yükleme — geçti • Görseli yeniden deneme — geçti • Ağ kesintisi ve geri dönüş — geçti • Açık ve koyu tema — geçti.
- Sonraki adım — Ekip incelemesi ve ortak sürüm kontrolü bekleniyor.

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


## 15 Aralık 2026 — Baran Alihan Değer (T21 Anıyı akışa paylaşma)

- Araç ve amaç — Claude ile anı detay ekranından anıyı Firestore'daki akışa (`posts`) paylaşma özelliğinin yazılması.
- Doğrudan kullandığım çıktı — `AniPaylasici` yardımcı sınıfı (fotoğrafı 720 px'e küçültüp Base64'e çevirme, baskın renk, akış belgesi), detay ekranındaki "Akışa paylaş" butonu, onay penceresi, `ic_paylas` simgesi ve `paylasim_metinleri.xml`.
- Kendi yaptığım işlemler ve değişiklikler — Alan adları Kenan'ın akış ekranının okuduğu alanlarla (`yazarUid`, `yazarAd`, `fotoBase64`, `baskinRenkHex`, `notMetni`, `konumAdi`, `begeniSayisi`, `tarih`) aynı tutuldu; Storage ücretli olduğu için fotoğraf Firestore'a Base64 olarak yazılıyor; giriş yapılmadan paylaşım engellendi.
- Doğrulama — `assembleDebug` hatasız derlendi; emülatörde detay ekranında buton göründü ve giriş yapılmadan basınca uyarı verdiği kontrol edildi. Gerçek Firestore gönderimi, giriş ekranı (Kenan) birleşince giriş yapılmış hesapla denenecek.

## 15 Aralık 2026 - Kenan Berk Eriş (Giriş/Profil ve Sosyal Akış Modülü)

- Araç ve amaç - Gemini ile Firebase Auth ve Firestore üzerine Giriş/Kayıt/Profil (`GirisProfilFragment`) ve Sosyal Akış (`AkisFragment`, `AkisAdapter`) ekranlarının geliştirilmesi.
- Doğrudan kullandığım çıktı - Material 3 arayüz XML'leri (`fragment_giris_profil.xml`, `fragment_akis.xml`, `item_akis_paylasim.xml`, `bottom_sheet_yorumlar.xml`, `item_yorum.xml`), vektör ikonlar, Firestore Transaction beğeni mantığı ve `Palette` baskın renk çerçeveleme taslağı.
- Kendi yaptığım işlemler ve değişiklikler - Mevcut `MainActivity` ve `BolumFragment` yapısına dokunmadan `kameri_gezinme.xml` üzerinden akış ve profil ekranlarını bağladım; profil fotoğrafı (Base64), biyografi, şifre sıfırlama, profil fotolu/yanıtlı/toplu silmeli modern yorum paneli, Tümü/Favorilerim filtresi, arka plan iş parçacığında (`Thread`) görsel sıkıştırma ve `MediaStore` ile galeriye indirme akışlarını ekleyip test ettim.
- Doğrulama - Medium Phone API 37.0 emülatöründe hesap oluşturma, profil fotoğrafı/biyografi güncelleme, Base64 fotoğraf paylaşımı, baskın renk pastel çerçevesi, Transaction korumalı beğeni, yorum yanıtla/sil, favori filtresi ve galeriye indirme akışları 0 derleme hatasıyla doğrulandı.

## 16 Aralık 2026 — Baran Alihan Değer (T26 Haftalık temizlik bildirimi)

- Araç ve amaç — Claude ile galeri temizliği için haftalık hatırlatma bildiriminin yazılması.
- Doğrudan kullandığım çıktı — `HaftalikTemizlikBildirimi` (WorkManager ile 7 günde bir iş, bildirim kanalı, temizlik ekranını açan bildirim), `TemizlikHatirlaticiWorker` (bekleyen öneri sayısını Room'dan okur), Android 13+ bildirim izni isteği, `ic_bildirim_temizlik` simgesi ve `bildirim_metinleri.xml`.
- Kendi yaptığım işlemler ve değişiklikler — Toplu silme Kenan'ın temizlik ekranında ("Tümünü Seç" / "Seçilenleri Sil") yapıldığı için tekrar yazılmadı; bildirim yalnızca `main`'deki `TemizlikOnerisiDao` ile çalışıyor. Bildirim izni reddedilirse uygulama normal çalışmaya devam ediyor.
- Doğrulama — `assembleDebug` hatasız derlendi. Emülatör açılmadığı için cihazda henüz test edilmedi; izin penceresi ve bildirim emülatörde denenecek.

## 17 Aralık 2026 — Baran Alihan Değer (T27 Harita görünümü)

- Araç ve amaç — Claude ile harita sekmesinde konumlu anıların pin olarak gösterilmesi.
- Doğrudan kullandığım çıktı — `fragment_harita.xml` (tam ekran harita ve "Konumlu anı yok" kartı), gezinme dosyasında Harita sekmesinin `HaritaFragment`'a bağlanması, internet izni, osmdroid bağımlılığı.
- Kendi yaptığım işlemler ve değişiklikler — `HaritaFragment` sınıfını adım adım yazdım: OpenStreetMap ayarları, Türkiye merkezli başlangıç, `AniDao.konumlulariIzle()` sorgusu, LiveData ile pinlerin güncellenmesi ve pine dokununca `AniDetayActivity`'nin açılması. Google Maps yerine anahtar istemeyen OpenStreetMap seçildi; repo herkese açık olduğu için anahtar sızma riski yok.
- Doğrulama — Emülatörde Harita sekmesinde Kadıköy anısının pini göründü, pine dokununca doğru anının detayı açıldı. Konumsuz anılar sorguya girmediği için pin oluşmuyor; harita konum izni istemediği için izin reddi uygulamayı etkilemiyor.

## 17 Aralık 2026 — Kenan Berk Eriş (PR #37, #24 ve #23 Düzeltmeleri ve `main` Birleştirmeleri)

- Araç ve amaç — Gemini ile PR inceleme geri bildirimlerinin uygulanması ve `main` dalı birleştirme çakışmalarının çözülmesi.
- Doğrudan kullandığım çıktı — `GirisProfilFragment.java` içindeki `t.isSuccessful()` hata kontrolü, `TemizlikActivity.java` içindeki `delete()` sonuç doğrulaması ve `AndroidManifest.xml` / `docs/ai-gunlugu.md` birleştirme düzenlemeleri.
- Kendi yaptığım işlemler ve değişiklikler — PR #37'de profil kaydı başarısız olursa açık hata mesajı gösterecek kontrolü ekledim; PR #24'te yalnızca gerçekten silinen dosyaların (`silinenSatir > 0`) veritabanında işaretlenmesini sağladım ve `main` çakışmalarını çözdüm; PR #23'te galeri ve dört ana sekmeyi koruyarak `main` birleştirmesini tamamladım.
- Doğrulama — Medium Phone API 37.0 emülatöründe kayıt/giriş/profil düzenleme ve galeri temizliği (Tut, çoklu seçim, iptal, onaylı silme) akışları test edilip doğrulandı.
- Doğrulama — Medium Phone API 37.0 emülatöründe kayıt/giriş/profil düzenleme ve galeri temizliği (Tut, çoklu seçim, iptal, onaylı silme) akışları test edilip doğrulandı.

## 17 Aralık 2026 — Muhammet Mustafa Çalış — T28
- Amaç — Anı detayından Ö4 ekranına aynı fotoğraf ve varsa şehirle geçiş.
- Araç — ChatGPT ile bağlantı yaması ve test planı hazırladım.
- Kendi kontrolüm — Medium Phone API 37.0 emülatöründe anı detayından Bugünkü hâlini gör düğmesiyle aynı fotoğrafın ve şehir bilgisinin aktarıldığını, konumsuz anıda önceki şehrin taşınmadığını, internet kapalıyken yerel Kar efekti ile önce/sonra çubuğunun çalıştığını ve geri dönünce orijinal anının korunduğunu doğruladım.
- Kalan — Ortak sürümde inceleme ve onay sonrası son doğrulama.

## 20 Aralık 2026 — Kenan Berk Eriş (Hesap Sistemi, Kullanıcı Adı ve Akış Güncellemesi)

- Araç ve amaç — Gemini ile giriş ve kayıt ekranlarının ayrılması, benzersiz `@kullaniciAdi` (nickname) zorunluluğu, güçlü şifre önerici, cihazda kayıtlı hesaplar arası geçiş ve YouTube tarzı sağ üst profil menüsünün geliştirilmesi.
- Doğrudan kullandığım çıktı — `KayitliHesapYoneticisi.java`, `KayitFragment.java`, `fragment_kayit.xml` taslakları ile `GirisProfilFragment`, `AkisFragment` ve `AkisAdapter` güncellemeleri.
- Kendi yaptığım işlemler ve değişiklikler — `kameri_gezinme.xml` üzerinden ayrı kayıt ekranını bağladım; paylaşım için kullanıcı adı zorunluluğu, eski paylaşım ve yorumlarda güncel kullanıcı adının gösterimi, kartlarda toplam yorum sayısı, güçlü şifre üretici/sayacı ve sağ üst profil görselinden hızlı hesap geçişi akışlarını entegre ettim.
- Doğrulama — Medium Phone API 37.0 emülatöründe yeni kayıt, kullanıcı adı benzersizlik kontrolü, güçlü şifre önerici, profil ayarları, hesaplar arası geçiş, yorum sayısı ve güncel `@kullaniciAdi` görünümü 0 derleme hatasıyla test edilip doğrulandı.

## 21 Aralık 2026 — Muhammet Mustafa Çalış — Temel renkler ve renkli etiketler

- Araç ve amaç — ChatGPT desteğiyle mevcut baskın renk analizinin kullanıcı açısından daha anlaşılır hâle getirilmesi.
- Yararlanılan çıktı — HEX değerlerinden 12 temel renk belirleme, renk adına göre filtreleme, otomatik albüm gruplaması ve renkli etiket tasarımı.
- Kendi çalışmam — Değişiklikleri ayrı geliştirme dalında uyguladım. APK oluşturarak cihaz üzerinde denedim.
- Teknik yaklaşım — Mevcut HSV kategorileri ve Room veritabanı korundu. Renk isimleri kayıtlı HEX değerlerinden hesaplandı.
- Sonuç — Renk isimleri, renk seçim düğmesi, anı sayısına göre sıralanan renk albümleri ve renkli etiketler uygulamaya eklendi.
- Doğrulama — Cihaz üzerinde yeni özellikleri test ettim.

### 22 Aralık 2026 — Kenan Berk Eriş (Üye 3)
- Galeri (`fragment_galeri.xml`, `GaleriFragment.java`):** Renk filtre çiplerini (`Tümü`, `Sıcak`, `Soğuk`, `Doğa`, `Pastel`, `Monokrom`) bozmadan çip satırının altına `Bugünkü Hâli (Ö4) ile Dene` kısayolu eklendi; `ViewBinding` ile `AiBugunkuHalActivity` açılışı bağlandı.
- Akış Gizliliği (`AkisFragment.java`):** `users` sorgusu, önbellek ve yorum/paylaşım etiketlerinde `kullaniciAdi` yoksa gerçek `ad` alanına düşme kaldırıldı; akışta `@kullaniciAdi` (veya `@kullanici`) zorunlu kılındı.
- Bugünkü Hâli & İndirme (`AiBugunkuHalActivity.java`, `activity_ai_bugunku_hal.xml`):** Karşılaştırma ekranına `Pictures/Kameri` hedefine kayıt yapan `Görseli Galeriye İndir` butonu eklendi; yerel yedek sonuçların aynı gün önbellekte kalması engellendi.
- Temizlik (`TemizlikActivity.java`):** Android 14+ kısıtlı fotoğraf erişiminde yeniden seçim ve uygulama izin ayarlarına yönlendirme akışı korundu.
- Gemini Servisi (`GeminiGorselServisi.java`):** Görsel düzenleme denemeleri çoklu modele (`gemini-2.5-flash-image`, `gemini-2.0-flash-exp-image-generation`) genişletildi; 404 üreten `gemini-2.5-flash` analiz yedeğinden çıkarıldı.
- Bilinen Sınır: Ücretsiz API anahtarında görsel üretim kotası (429) kapalıysa karlı fotoğraftan kar silme işlemi analiz + yerel atmosfer filtresi yedeğine düşer.

## 22 Aralık 2026 — Muhammet Mustafa Çalış — Galeride dinamik renk paleti

- Ekip geri bildirimi — Soluk renklerin seçilebilir olup olmadığı anlaşılmadığı için yalnızca eşleşen anıların renkleri gösteriliyor.
- ChatGPT desteği — Renkler anı sayısına göre sıralandı. İsimleri renk dairelerinin altına eklendi. Satırlar pencere genişliğine ve yazı boyutuna göre ortalanıyor.
- Kapsam — Arama ve kategori, paletteki seçenekleri belirliyor. Tüm renkler düğmesi yalnızca temel renk seçimini kaldırıyor.
- Doğrulama — Ayrı test ortamında altı yeni palet testiyle birlikte 45 birim testi geçti. Mustafa paletin görünümünü onayladı.

## 21 Aralık 2026 — Muhammet Mustafa Çalış — Galeri renk seçicisi
- Ekip geri bildirimi — Galerideki renk filtresinin daha az yer kaplaması ve seçeneklerin yuvarlak renk örnekleriyle gösterilmesi istendi.
- Yapay zekâ desteği — ChatGPT ile kare seçim düğmesi, 12 renk dairesi ve filtre testleri hazırlandı.
- Kapsam — Tümü seçildiğinde renk filtresi kaldırılır. Renk adları ekran okuyucuya iletilir. Anı detayındaki HEX değeri ve albüm grupları korunur.

## 21 Aralık 2026 — Baran Alihan Değer (Takip Sistemi)

- Araç ve amaç — Claude ile Kenan'ın önerdiği takip sisteminin (takip et / bırak, "Takip Ettiklerim" filtresi, takipçi sayıları) mevcut Firestore yapısına eklenmesi.
- Doğrudan kullandığım çıktı — `TakipServisi.java`, `AkisTakipYoneticisi.java`, paylaşım detayındaki takip butonu, akıştaki "Takip Ettiklerim" filtresi, profildeki takipçi/takip sayısı, `docs/firestore.rules` güvenlik kuralları.
- Kendi yaptığım işlemler ve değişiklikler — Kenan'ın planından iki noktada ayrıldık: sayaçları `users` belgesinde tutmak yerine `followers` / `following` alt koleksiyonlarından `count()` ile hesapladık (başkasının belgesine yazma izni gerekmesin, sayı kaymasın diye); "Takip Ettiklerim" filtresini "Favorilerim" gibi yüklenen gönderiler üzerinde yaptık (`whereIn` + sıralama ek index istediği için). Kenan'ın incelemesi üzerine güvenlik kurallarını sıkılaştırdık: profilleri yalnızca giriş yapanlar okur (kayıt ekranının tek sonuçlu kullanıcı adı sorgusu hariç), herkes yalnızca kendi gönderisini ve yorumunu düzenleyip silebilir, beğeni sayacı yalnızca kendi beğeni kaydıyla birlikte değişir.
- Doğrulama — Derleme ve birim testleri geçti. Güvenlik kuralları yerel Firestore emülatöründe 27 senaryoyla denendi. İki hesapla cihaz testi ve kuralların Firebase Console'da yayınlanması bekliyor.

### 22 Aralık 2026 — Kenan Berk Eriş (Akış, Profil, Takip ve Galeri Arayüz İyileştirmeleri) (Üye 3)
- **Kullanılan Araç:** Gemini
- **Amaç:** Akış, profil, takip ve galeri renk filtresi arayüzlerinin modernleştirilmesi ve kullanıcı deneyimi hatalarının giderilmesi.
- **Yapılanlar:**
  - `AkisFragment`: Satır içi açılır renk filtresi çubuğu, cihaz-içi görsel etiket araması, kullanıcı arama şeridi, kaydırmada gizlenen filtre satırı, yükseklik animasyonlu satır içi yorumlar, klavye (IME) uyumu ve tam ekran görsel görüntüleme eklendi.
  - `GirisProfilFragment` & `fragment_giris_profil.xml`: Kompakt profil kartı, köşe ayarlar menüsü (`ic_ayarlar.xml`), paylaşım paletine göre degrade tema animasyonu ve tıklanabilir renk filtresi eklendi.
  - `AkisTakipYoneticisi` & `AkisAdapter`: Takip durumu senkronizasyonu düzeltildi, kart çerçeveleri ve açıklama görünümü iyileştirildi.
  - `GaleriFragment`: Renk filtresi, Akış ekranıyla uyumlu satır içi kaydırılabilir çubuk yapısına geçirildi.
- **Doğrulama:** Emülatör üzerinde giriş, profil geçişi, takip, yorum yanıtla/beğen/sil, renk filtresi ve görsel indirme akışları test edildi.

### 23 Aralık 2026 — Profilden Paylaşım Ekleme ve Kalıcı Silme - Kenan Berk Eriş (Üye 3)
- **Kullanılan Araç:** Gemini
- **Amaç:** Kullanıcıların kendi profil ekranlarından doğrudan akışa yeni paylaşım ekleyebilmesi ve mevcut paylaşımlarını hem profilden hem herkesin akışından kalıcı olarak silebilmesi.
- **Yapılanlar:**
  - `GirisProfilFragment`: Kendi profilinde "Paylaşımlar" başlığı yanına `+` paylaşım ekleme butonu, fotoğraf sıkıştırma, baskın renk / `aiEtiketler` üretimi ve Firestore'a yazma akışı eklendi.
  - `GirisProfilFragment`: Kart uzun basma ve önizleme ekranına silme ikonu (`ic_sil`) eklenerek paylaşımın `comments`, `likes` ve `favorites` kayıtlarıyla birlikte kalıcı silinmesi sağlandı.
- **Doğrulama:** Emülatör üzerinde profilden yeni görsel paylaşımı ve silme işleminin Akış ekranına anlık yansıdığı test edildi.