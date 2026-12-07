package com.kameri.app.ui;

import java.net.SocketTimeoutException;
import java.net.UnknownHostException;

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

import java.io.InputStream;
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

    private ActivityAiBugunkuHalBinding binding;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private Bitmap secilenBitmap = null;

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

        // Sehir otomatik tamamlama listesini bagla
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
        binding.txtHavaDurumu.setText(sehir + " için canlı hava durumu çekiliyor...");
        binding.txtPrompt.setText("1/2: Canlı hava verisi alınıyor...");

        executor.execute(() -> {
            try {
                // 1. Open-Meteo'dan anlik hava durumunu cek
                HavaDurumuServisi.HavaBilgisi hava = HavaDurumuServisi.guncelHavaGetir(sehir);

                String havaOzeti = String.format(
                        Locale.getDefault(),
                        "%s: %.1f°C, %s",
                        hava.sehirAdi, hava.sicaklik, hava.aciklama
                );

                runOnUiThread(() -> {
                    binding.txtHavaDurumu.setText(havaOzeti);
                    binding.txtPrompt.setText("2/2: Gemini AI fotoğrafı analiz ediyor ve dönüştürüyor (10-15 sn sürebilir)...");
                });

                // 2. Gercek Gemini AI ile analiz ve gorsel donusumu
                GeminiGorselServisi.AiSonuc sonuc = GeminiGorselServisi.gorselDonustur(secilenBitmap, hava);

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
            }  catch (UnknownHostException e) {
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

    private void karsilastirmaKirp(int yuzde) {
        int genislik = binding.imgSonra.getWidth();
        int yukseklik = binding.imgSonra.getHeight();
        if (genislik > 0 && yukseklik > 0) {
            int kesimX = (genislik * yuzde) / 100;
            binding.imgSonra.setClipBounds(new Rect(0, 0, kesimX, yukseklik));
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        executor.shutdown();
    }
}