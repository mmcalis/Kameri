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

## 11 Aralık 2026 — K2 galeri ve anı bağlantısı — Muhammet Mustafa Çalış

- Araç ve amaç — T14 galerisi ile Alihan’ın anı ekleme ve detay çalışmalarını bağlamak için ChatGPT kullandım.
- Doğrudan kullandığım çıktı — Sürüm kontrollü birleştirme betiği, ekran bağlantıları, geri düğmeleri ve deneme adımları.
- Kendi çalışmam — Ayrı dalda birleşimi uyguladım, dosyaları inceledim ve emülatörde gerçek kayıtlarla denedim. Kamera, kayıt ve detay işlemlerinin temel kodu Baran Alihan Değer’e ait.
- Doğrulama — Galeriden kayıt, not ve duygu araması, detay, güncelleme, silmeden vazgeçme, onaylı silme, yeniden açılış, Room tablosu ve dosya temizliği geçti. Kamera sonucunu #19’da belirttim.
- Takip — Birleşik sürümün ekip incelemesi ve ana dala alınması.

## 15 Aralık 2026 - Kenan Berk Eriş (Giriş/Profil ve Sosyal Akış Modülü)

- Araç ve amaç - Gemini ile Firebase Auth ve Firestore üzerine Giriş/Kayıt/Profil (`GirisProfilFragment`) ve Sosyal Akış (`AkisFragment`, `AkisAdapter`) ekranlarının geliştirilmesi.
- Doğrudan kullandığım çıktı - Material 3 arayüz XML'leri (`fragment_giris_profil.xml`, `fragment_akis.xml`, `item_akis_paylasim.xml`, `bottom_sheet_yorumlar.xml`, `item_yorum.xml`), vektör ikonlar, Firestore Transaction beğeni mantığı ve `Palette` baskın renk çerçeveleme taslağı.
- Kendi yaptığım işlemler ve değişiklikler - Mevcut `MainActivity` ve `BolumFragment` yapısına dokunmadan `kameri_gezinme.xml` üzerinden akış ve profil ekranlarını bağladım; profil fotoğrafı (Base64), biyografi, şifre sıfırlama, profil fotolu/yanıtlı/toplu silmeli modern yorum paneli, Tümü/Favorilerim filtresi, arka plan iş parçacığında (`Thread`) görsel sıkıştırma ve `MediaStore` ile galeriye indirme akışlarını ekleyip test ettim.
- Doğrulama - Medium Phone API 37.0 emülatöründe hesap oluşturma, profil fotoğrafı/biyografi güncelleme, Base64 fotoğraf paylaşımı, baskın renk pastel çerçevesi, Transaction korumalı beğeni, yorum yanıtla/sil, favori filtresi ve galeriye indirme akışları 0 derleme hatasıyla doğrulandı.