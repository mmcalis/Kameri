package com.kameri.app.ui;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Rect;
import android.net.Uri;
import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.SeekBar;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.kameri.app.databinding.ActivityAiBugunkuHalBinding;
import com.kameri.app.util.GeminiGorselServisi;
import com.kameri.app.util.HavaDurumuServisi;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.SocketTimeoutException;
import java.net.UnknownHostException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class AiBugunkuHalActivity extends AppCompatActivity {

    private static final String[] SEHIRLER = {
            "Adana", "Adıyaman", "Afyonkarahisar", "Ağrı", "Aksaray", "Amasya", "Ankara", "Antalya",
            "Ardahan", "Artvin", "Aydın", "Balıkesir", "Bartın", "Batman", "Bayburt", "Bilecik",
            "Bingöl", "Bitlis", "Bolu", "Burdur", "Bursa", "Çanakkale", "Çankırı", "Çorum",
            "Denizli", "Diyarbakır", "Düzce", "Edirne", "Elazığ", "Erzincan", "Erzurum", "Eskişehir",
            "Gaziantep", "Giresun", "Gümüşhane", "Hakkari", "Hatay", "Iğdır", "Isparta", "İstanbul",
            "İzmir", "Kahramanmaraş", "Karabük", "Karaman", "Kars", "Kastamonu", "Kayseri", "Kırıkkale",
            "Kırklareli", "Kırşehir", "Kilis", "Kocaeli", "Konya", "Kütahya", "Malatya", "Manisa",
            "Mardin", "Mersin", "Muğla", "Muş", "Nevşehir", "Niğde", "Ordu", "Osmaniye",
            "Rize", "Sakarya", "Samsun", "Siirt", "Sinop", "Sivas", "Şanlıurfa", "Şırnak",
            "Tekirdağ", "Tokat", "Trabzon", "Tunceli", "Uşak", "Van", "Yalova", "Yozgat", "Zonguldak",
            "Londra", "Paris", "New York", "Tokyo", "Berlin", "Roma", "Amsterdam", "Bakü"
    };

    private static final String ONBELLEK_KLASORU = "o4_onbellek";

    private ActivityAiBugunkuHalBinding binding;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private Bitmap secilenBitmap = null;
    private Uri secilenUri = null;

    private final ActivityResultLauncher<String> fotoSecici =
            registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
                if (uri != null) {
                    fotografiYukle(uri);
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityAiBugunkuHalBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        ViewCompat.setOnApplyWindowInsetsListener(binding.main, (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        ArrayAdapter<String> sehirAdapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_dropdown_item_1line,
                SEHIRLER
        );
        binding.edtSehir.setAdapter(sehirAdapter);

        binding.btnFotoSec.setOnClickListener(v -> fotoSecici.launch("image/*"));

        binding.btnUret.setOnClickListener(v -> {
            if (secilenBitmap == null) return;
            String sehir = binding.edtSehir.getText().toString().trim();
            if (sehir.isEmpty()) {
                Toast.makeText(this, "Lütfen bir şehir seçin.", Toast.LENGTH_SHORT).show();
                return;
            }
            bugunkuHaliniUret(sehir);
        });

        binding.seekBarKarsilastir.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                karsilastirmaKirp(progress);
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {}

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {}
        });
    }

    private void fotografiYukle(Uri uri) {
        executor.execute(() -> {
            try {
                Bitmap bitmap = guvenliBitmapYukle(uri, 1280);
                if (bitmap == null) {
                    runOnUiThread(() -> Toast.makeText(this, "Fotoğraf okunamadı.", Toast.LENGTH_SHORT).show());
                    return;
                }
                secilenBitmap = bitmap;
                secilenUri = uri;
                runOnUiThread(() -> {
                    binding.imgOnce.setImageBitmap(secilenBitmap);
                    binding.imgSonra.setImageDrawable(null);
                    binding.btnUret.setEnabled(true);
                    binding.seekBarKarsilastir.setEnabled(false);
                    binding.txtHavaDurumu.setText("Şehri seçip butona basın.");
                    binding.txtPrompt.setText("AI görseli analiz edip bugünkü hava durumuna göre dönüştürecek.");
                });
            } catch (Exception e) {
                runOnUiThread(() -> Toast.makeText(this, "Fotoğraf yüklenemedi: " + e.getMessage(), Toast.LENGTH_SHORT).show());
            }
        });
    }

    private Bitmap guvenliBitmapYukle(Uri uri, int maxKenar) throws Exception {
        BitmapFactory.Options secenekler = new BitmapFactory.Options();
        secenekler.inJustDecodeBounds = true;
        try (InputStream is = getContentResolver().openInputStream(uri)) {
            BitmapFactory.decodeStream(is, null, secenekler);
        }

        int ornekOrani = 1;
        while ((secenekler.outWidth / ornekOrani) > maxKenar || (secenekler.outHeight / ornekOrani) > maxKenar) {
            ornekOrani *= 2;
        }

        BitmapFactory.Options yuklemeSecenekleri = new BitmapFactory.Options();
        yuklemeSecenekleri.inSampleSize = ornekOrani;
        try (InputStream is = getContentResolver().openInputStream(uri)) {
            return BitmapFactory.decodeStream(is, null, yuklemeSecenekleri);
        }
    }

    private void bugunkuHaliniUret(String sehir) {
        binding.btnUret.setEnabled(false);
        binding.seekBarKarsilastir.setEnabled(false);
        binding.imgSonra.setImageDrawable(null);
        binding.txtHavaDurumu.setText(sehir + " için canlı hava durumu kontrol ediliyor...");
        binding.txtPrompt.setText("Önbellek kontrol ediliyor...");

        executor.execute(() -> {
            try {
                // 1) Aynı fotoğraf + aynı şehir + aynı gün için önbellek kontrolü
                String onbellekAnahtari = onbellekAnahtariOlustur(secilenUri, sehir);
                OnbellekKaydi kayit = onbellektenOku(onbellekAnahtari);
                if (kayit != null) {
                    runOnUiThread(() -> {
                        binding.txtHavaDurumu.setText(kayit.havaOzeti);
                        binding.imgSonra.setImageBitmap(kayit.gorsel);
                        binding.seekBarKarsilastir.setEnabled(true);
                        binding.seekBarKarsilastir.setProgress(50);
                        binding.imgSonra.post(() -> karsilastirmaKirp(50));
                        binding.txtPrompt.setText("Önbellekten Yüklendi (Aynı Gün):\n" + kayit.mesaj);
                        binding.btnUret.setEnabled(true);
                    });
                    return;
                }

                runOnUiThread(() -> binding.txtPrompt.setText("1/2: Canlı hava verisi alınıyor..."));
                HavaDurumuServisi.HavaBilgisi hava = HavaDurumuServisi.guncelHavaGetir(sehir);

                String havaOzeti = String.format(
                        Locale.getDefault(),
                        "%s: %.1f°C, %s",
                        hava.sehirAdi, hava.sicaklik, hava.aciklama
                );

                runOnUiThread(() -> {
                    binding.txtHavaDurumu.setText(havaOzeti);
                    binding.txtPrompt.setText("2/2: Gemini AI fotoğrafı analiz ediyor...");
                });

                GeminiGorselServisi.AiSonuc sonuc = GeminiGorselServisi.gorselDonustur(secilenBitmap, hava);

                if (!sonuc.uygunDegil && sonuc.gorsel != null) {
                    onbellegeKaydet(onbellekAnahtari, sonuc.gorsel, havaOzeti, sonuc.mesaj);
                }

                runOnUiThread(() -> {
                    if (sonuc.uygunDegil) {
                        binding.imgSonra.setImageDrawable(null);
                        binding.seekBarKarsilastir.setEnabled(false);
                        binding.txtPrompt.setText("Dönüşüm Uygulanmadı (AI Analizi):\n" + sonuc.mesaj);
                        Toast.makeText(this, "Bu görsel hava durumu dönüşümü için uygun değil.", Toast.LENGTH_LONG).show();
                    } else {
                        binding.imgSonra.setImageBitmap(sonuc.gorsel);
                        binding.seekBarKarsilastir.setEnabled(true);
                        binding.seekBarKarsilastir.setProgress(50);
                        binding.imgSonra.post(() -> karsilastirmaKirp(50));
                        binding.txtPrompt.setText("Gemini AI Tamamlandı:\n" + sonuc.mesaj);
                    }
                    binding.btnUret.setEnabled(true);
                });
            } catch (UnknownHostException e) {
                runOnUiThread(() -> {
                    binding.txtPrompt.setText("İnternet bağlantısı bulunamadı. Lütfen bağlantınızı kontrol edip tekrar deneyin.");
                    binding.btnUret.setEnabled(true);
                });
            } catch (SocketTimeoutException e) {
                runOnUiThread(() -> {
                    binding.txtPrompt.setText("Sunucu yanıt vermedi (zaman aşımı). Lütfen tekrar deneyin.");
                    binding.btnUret.setEnabled(true);
                });
            } catch (Exception e) {
                runOnUiThread(() -> {
                    binding.txtPrompt.setText("Hata:\n" + e.getMessage());
                    binding.btnUret.setEnabled(true);
                });
            }
        });
    }

    private String onbellekAnahtariOlustur(Uri uri, String sehir) {
        String bugun = new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date());
        String ham = (uri != null ? uri.toString() : "foto") + "|"
                + sehir.trim().toLowerCase(Locale.ROOT) + "|" + bugun;
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] ozet = md.digest(ham.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : ozet) {
                sb.append(String.format(Locale.US, "%02x", b));
            }
            return sb.toString();
        } catch (Exception e) {
            return String.valueOf(ham.hashCode());
        }
    }

    private OnbellekKaydi onbellektenOku(String anahtar) {
        File klasor = new File(getCacheDir(), ONBELLEK_KLASORU);
        File gorselDosya = new File(klasor, anahtar + ".jpg");
        File metaDosya = new File(klasor, anahtar + ".txt");
        if (!gorselDosya.exists() || !metaDosya.exists()) {
            return null;
        }
        try {
            Bitmap bmp = BitmapFactory.decodeFile(gorselDosya.getAbsolutePath());
            if (bmp == null) return null;

            String havaOzeti;
            StringBuilder mesajSb = new StringBuilder();
            try (BufferedReader br = new BufferedReader(
                    new InputStreamReader(new FileInputStream(metaDosya), StandardCharsets.UTF_8))) {
                havaOzeti = br.readLine();
                String satir;
                while ((satir = br.readLine()) != null) {
                    if (mesajSb.length() > 0) mesajSb.append("\n");
                    mesajSb.append(satir);
                }
            }
            if (havaOzeti == null) return null;
            return new OnbellekKaydi(bmp, havaOzeti, mesajSb.toString());
        } catch (Exception ignored) {
            return null;
        }
    }

    private void onbellegeKaydet(String anahtar, Bitmap gorsel, String havaOzeti, String mesaj) {
        try {
            File klasor = new File(getCacheDir(), ONBELLEK_KLASORU);
            if (!klasor.exists()) {
                klasor.mkdirs();
            }
            File gorselDosya = new File(klasor, anahtar + ".jpg");
            try (FileOutputStream fos = new FileOutputStream(gorselDosya)) {
                gorsel.compress(Bitmap.CompressFormat.JPEG, 90, fos);
            }
            File metaDosya = new File(klasor, anahtar + ".txt");
            try (FileOutputStream fos = new FileOutputStream(metaDosya)) {
                String icerik = (havaOzeti != null ? havaOzeti : "") + "\n" + (mesaj != null ? mesaj : "");
                fos.write(icerik.getBytes(StandardCharsets.UTF_8));
            }
        } catch (Exception ignored) {
        }
    }

    private static class OnbellekKaydi {
        final Bitmap gorsel;
        final String havaOzeti;
        final String mesaj;

        OnbellekKaydi(Bitmap gorsel, String havaOzeti, String mesaj) {
            this.gorsel = gorsel;
            this.havaOzeti = havaOzeti;
            this.mesaj = mesaj;
        }
    }

    private void karsilastirmaKirp(int yuzde) {
        int genislik = binding.imgSonra.getWidth();
        int yukseklik = binding.imgSonra.getHeight();
        if (genislik > 0 && yukseklik > 0) {
            int kesimX = (genislik * yuzde) / 100;
            // Sol taraf Once (Orijinal), sag taraf Sonra (Bugun)
            binding.imgSonra.setClipBounds(new Rect(kesimX, 0, genislik, yukseklik));
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        executor.shutdown();
    }
}