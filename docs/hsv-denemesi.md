# Kameri · 29 Kasım 2026 renk denemesi

**Sorumlu** — Muhammet Mustafa Çalış  
**Yöntem** — AndroidX Palette ile baskın rengi bul, HSV değerlerine dönüştür ve ilk uyan kuralla kategoriyi seç.

## Fotoğraflar ve ölçümler

İlk iki sütunu emülatörü çalıştırmadan önce doldur. Dosya adları örnektir. Kendi dosya adlarını uzantılarıyla yaz. Beş örnek kullandıysan altıncı satırı kaldır. Diğer sütunlara Logcat'te gördüğün değerleri ve kendi gözlemini gir.

| Dosya | Gözle beklediğim kategori | Baskın HEX | H (derece) | S (0–1) | V (0–1) | Testin verdiği kategori | Eşleşme ve gözlem |
|---|---|---|---:|---:|---:|---|---|
| Sunset_2007-1.jpg | Sıcak | #281008 | 15.00 | 0.800 | 0.157 | Sıcak | Eşleşti. Gün batımında koyu, sıcak bir ton seçildi. |
| images.jpg | Soğuk | #0068C0 | 207.50 | 1.000 | 0.753 | Soğuk | Eşleşti. Gökyüzünün doygun mavi tonu baskın çıktı. |
| simages.jpg | Doğa | #406838 | 110.00 | 0.462 | 0.408 | Doğa | Eşleşti. Orman manzarasında yeşil ton seçildi. |
| images (1).jpg | Pastel | #E8F0F8 | 210.00 | 0.065 | 0.973 | Monokrom | Eşleşmedi. Dekor pastel mavi görünüyor ama seçilen baskın renk beyaza çok yakın. |
| images (2).jpg | Monokrom | #000000 | 0.00 | 0.000 | 0.000 | Monokrom | Eşleşti. Siyah-beyaz sokak fotoğrafında siyah seçildi. |
| snow-7646952_640.jpg | Monokrom | #C0C0C8 | 240.00 | 0.040 | 0.784 | Monokrom | Eşleşti. Karlı manzarada griye yakın bir ton seçildi. |

## Denenen başlangıç eşikleri

Sıra önemlidir. H renk tonunu, S doygunluğu, V parlaklığı gösterir.

| Sıra | Koşul | Kategori |
|---|---|---|
| 1 | S < 0,12 | Monokrom |
| 2 | Geriye kalanlarda S ≤ 0,35 ve V ≥ 0,78 | Pastel |
| 3 | Geriye kalanlarda H < 65° veya H ≥ 330° | Sıcak |
| 4 | Geriye kalanlarda H < 170° | Doğa |
| 5 | Geriye kalan tonlar | Soğuk |

## Ölçümden sonra doldur

- Kullanılan cihaz veya emülatör — Medium Phone API 37.0
- İlk turda eşleşen fotoğraf / toplam fotoğraf — 5/6
- En açıklayıcı örnek ve nedeni — images (1).jpg için Pastel bekledim. AndroidX Palette, baskın renk olarak beyaza yakın #E8F0F8 tonunu seçti. Bu rengin doygunluğu 0.065 olduğu için ilk sıradaki S < 0.12 kuralı uygulandı ve sonuç Monokrom çıktı.
- Korunan veya değiştirilen eşik ve gerekçesi — Başlangıç eşiklerini korudum. Tek pastel örnekte görülen fark, monokrom eşiğini değiştirmek için yeterli değildi.
- Eşik değiştiyse aynı örneklerle ikinci tur sonucu — Eşikleri değiştirmediğim için ikinci tur yapmadım.

## Testi yeniden çalıştırma

1. JPG, JPEG veya PNG dosyalarını `app/src/androidTest/assets/renk_ornekleri/` klasörüne koy.
2. Android Studio'da bir emülatör seç. `app/src/androidTest/java/com/kameri/app/RenkEsigiDenemesiTest.java` dosyasında sınıf adının yanındaki yeşil üçgenden testi çalıştır.
3. Logcat'te aynı cihazı seçip `tag:KameriHSV` filtresini kullan. Her dosyanın adını, HEX rengini, H/S/V değerlerini ve çıkan kategoriyi tablosuna aktar. Klasörde uygun fotoğraf yoksa test atlanır.
