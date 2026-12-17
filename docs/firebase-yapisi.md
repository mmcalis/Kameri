# Firebase yapısı (T09)

- **Proje:** `kameri-71751` (Spark / ücretsiz plan)
- **Android uygulaması:** `com.kameri.app`, yapılandırma `app/google-services.json`
- **Açık servisler:** Authentication (E-posta/Şifre), Cloud Firestore (test modu)

## Karar: Storage yerine Firestore'da Base64

Firebase Storage yeni projelerde Blaze (kredi kartlı) plan istiyor. Kredi kartı gerektirmemek için Storage kullanılmıyor. Paylaşılan fotoğraf en uzun kenarı ~800 px'e küçültülüp JPEG olarak sıkıştırılıyor ve Base64 metni olarak gönderi belgesine yazılıyor. Firestore'da belge sınırı 1 MB olduğu için hedef boyut ~200 KB'ın altında.

## Koleksiyonlar

| Koleksiyon | Alanlar |
|---|---|
| `users/{uid}` | ad, foto_base64 (isteğe bağlı), olusturma_tarihi |
| `posts/{postId}` | yazar_id, foto_base64, renk_kategorisi, hava, not (isteğe bağlı), konum_adi (isteğe bağlı), begeni_sayisi, tarih |
| `posts/{postId}/comments/{id}` | yazar_id, metin, tarih |
| `posts/{postId}/likes/{uid}` | tarih (belgenin varlığı = beğeni) |

## Yapılacaklar

- Firestore test modu 30 gün sonra kapanır; teslimden önce güvenlik kuralları yazılacak (yalnızca giriş yapmış kullanıcı okur/yazar, herkes yalnızca kendi gönderisini siler).
- Ekip üyeleri Firebase Console'da projeye eklenecek (Project settings → Users and permissions).
