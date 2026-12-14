# Yapay zekâ kullanım günlüğü

## 2 Aralık 2026 — Muhammet Mustafa Çalış — T12 tema ve gezinme

- Araç ve amaç — Kameri’nin Figma taslaklarındaki dört ana sekmeyi Java/XML uygulamasına taşımak için ChatGPT’den yardım aldım.
- Doğrudan kullandığım çıktı — Açık ve koyu tema kaynaklarını, alt menüyü, gezinme grafiğini ve ekranları bağlayan Java kodunu kullandım.
- Kendi yaptığım çalışma — T12 değişikliklerini çalışma dalıma uyguladım. Uygulamayı Android Studio’da derleyip sekmeleri ve Anı ekle geçişini emülatörde denedim.
- Doğrulama — Medium Phone API 37.0 üzerinde dört sekme açıldı. Anı ekle ekranından hem üstteki okla hem Android’in geri hareketiyle Galeri’ye döndüm. Ekranı döndürünce Harita seçili kaldı. Açık ve koyu temada yazıları ve seçili sekmeyi kontrol ettim.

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

## 3 Aralık 2026 - Kenan Berk Eriş (Ö6 Temizlik Ekranı ve Room Entegrasyonu)

- Araç ve amaç - Gemini ile `TemizlikOnerisiDao` arayüzü, `activity_temizlik.xml` ekran tasarımı ve `TemizlikActivity.java` kodunun oluşturulması.
- Doğrudan kullandığı çıktı - Room DAO sorgu şablonu (`ekle`, `bekleyenOnerileriGetir`, `durumGuncelle`, `uriVarMi`) ve `AlertDialog` onaylı karar mekanizması.
- Kendi yaptığı işlemler ve değişiklikler - `AppDatabase` bağlantısını yaptım, emülatörde gerçek fotoğraflarla test ettim; yüksek kontrastlı bulanık fotoğraflar için `BULANIKLIK_ESIGI` değerini `350.0` olarak kalibre ettim ve ham skoru kullanıcı için `%0–100` netlik yüzdesine çevirdim.
- Doğrulama - Emülatörde fotoğraf seçimi, bulanıklık tespiti, onaylı silme ve Room veritabanı sayaç güncellemesi canlı olarak test edilip doğrulandı.

## 15 Aralık 2026 - Kenan Berk Eriş (Giriş/Profil ve Sosyal Akış Modülü)

- Araç ve amaç - Gemini ile Firebase Auth ve Firestore üzerine Giriş/Kayıt/Profil (`GirisProfilFragment`) ve Sosyal Akış (`AkisFragment`, `AkisAdapter`) ekranlarının geliştirilmesi.
- Doğrudan kullandığım çıktı - Material 3 arayüz XML'leri (`fragment_giris_profil.xml`, `fragment_akis.xml`, `item_akis_paylasim.xml`, `bottom_sheet_yorumlar.xml`, `item_yorum.xml`), vektör ikonlar, Firestore Transaction beğeni mantığı ve `Palette` baskın renk çerçeveleme taslağı.
- Kendi yaptığım işlemler ve değişiklikler - Mevcut `MainActivity` ve `BolumFragment` yapısına dokunmadan `kameri_gezinme.xml` üzerinden akış ve profil ekranlarını bağladım; profil fotoğrafı (Base64), biyografi, şifre sıfırlama, profil fotolu/yanıtlı/toplu silmeli modern yorum paneli, Tümü/Favorilerim filtresi, arka plan iş parçacığında (`Thread`) görsel sıkıştırma ve `MediaStore` ile galeriye indirme akışlarını ekleyip test ettim.
- Doğrulama - Medium Phone API 37.0 emülatöründe hesap oluşturma, profil fotoğrafı/biyografi güncelleme, Base64 fotoğraf paylaşımı, baskın renk pastel çerçevesi, Transaction korumalı beğeni, yorum yanıtla/sil, favori filtresi ve galeriye indirme akışları 0 derleme hatasıyla doğrulandı.