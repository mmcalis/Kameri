package com.kameri.app.ui;

import androidx.appcompat.app.AlertDialog;
import com.kameri.app.R;
import com.kameri.app.util.BugunkuHalMotoru;
import com.kameri.app.util.BugunkuHalMotoru.Ornek;
import java.io.File;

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

    static final String FOTO = "com.kameri.app.ani.foto";
    static final String KONUM = "com.kameri.app.ani.konum";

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
            new AlertDialog.Builder(this)
                    .setTitle(R.string.t24_canli)
                    .setMessage(R.string.t24_izin)
                    .setNegativeButton(android.R.string.cancel, null)
                    .setPositiveButton(R.string.t24_devam, (d, i) -> bugunkuHaliniUret(sehir))
                    .show();
        });

        binding.btnYerel.setOnClickListener(v -> {
            if (secilenBitmap == null) return;
            new AlertDialog.Builder(this)
                    .setTitle(R.string.t24_yerel)
                    .setItems(R.array.t24_secenekler, (d, i) -> {
                        basla(R.string.t24_analiz);
                        executor.execute(() -> ornekGoster(Ornek.values()[i], R.string.t24_el));
                    })
                    .setNegativeButton(android.R.string.cancel, null)
                    .show();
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
        String konum = getIntent().getStringExtra(KONUM);
        if (konum != null && savedInstanceState == null) {
            binding.edtSehir.setText(konum.split("/", -1)[0].trim(), false);
        }
        String yol = getIntent().getStringExtra(FOTO);
        if (yol != null && !yol.trim().isEmpty()) {
            Uri uri = Uri.parse(yol);
            if (uri.getScheme() == null) {
                File dosya = new File(yol);
                uri = Uri.fromFile(dosya.isAbsolute() ? dosya : new File(getFilesDir(), yol));
            }
            fotografiYukle(uri);
        }
    }

    private void ekranda(Runnable adim) {
        runOnUiThread(() -> {
            if (!isFinishing() && !isDestroyed()) adim.run();
        });
    }

    private void kilitle(boolean mesgul) {
        binding.btnFotoSec.setEnabled(!mesgul);
        binding.edtSehir.setEnabled(!mesgul);
        binding.btnUret.setEnabled(!mesgul && secilenBitmap != null);
        binding.btnYerel.setEnabled(!mesgul && secilenBitmap != null);
    }

    private void basla(int durum) {
        kilitle(true);
        binding.imgSonra.setImageDrawable(null);
        binding.seekBarKarsilastir.setEnabled(false);
        binding.txtHavaDurumu.setText(durum);
        binding.txtPrompt.setText("");
    }

    private void fotografiYukle(Uri uri) {
        secilenBitmap = null;
        binding.imgOnce.setImageDrawable(null);
        basla(R.string.t24_okuma);
        executor.execute(() -> {
            try {
                Bitmap bitmap = guvenliBitmapYukle(uri, 1280);
                if (bitmap == null) throw new java.io.IOException();
                ekranda(() -> {
                    secilenBitmap = bitmap;
                    binding.imgOnce.setImageBitmap(bitmap);
                    binding.txtHavaDurumu.setText(R.string.t24_hazir);
                    binding.txtPrompt.setText(R.string.t24_ipucu);
                    kilitle(false);
                });
            } catch (Exception e) {
                hata(R.string.t24_okunamadi);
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

    private void hata(int metin) {
        ekranda(() -> {
            binding.txtHavaDurumu.setText(metin);
            binding.txtPrompt.setText(R.string.t24_ipucu);
            kilitle(false);
        });
    }

    private void sonuc(Bitmap gorsel, String baslik, String mesaj) {
        ekranda(() -> {
            binding.txtHavaDurumu.setText(baslik);
            binding.txtPrompt.setText(mesaj);
            binding.imgSonra.setImageBitmap(gorsel);
            binding.seekBarKarsilastir.setEnabled(gorsel != null);
            if (gorsel != null) {
                binding.seekBarKarsilastir.setProgress(50);
                binding.imgSonra.post(() -> karsilastirmaKirp(binding.seekBarKarsilastir.getProgress()));
            }
            kilitle(false);
        });
    }

    private void ornekGoster(Ornek secim, int neden) {
        try {
            String ad = getResources().getStringArray(R.array.t24_secenekler)[secim.ordinal()];
            sonuc(BugunkuHalMotoru.ornekUygula(secilenBitmap, secim),
                    getString(R.string.t24_ornek, ad), getString(neden));
        } catch (RuntimeException e) {
            hata(R.string.t24_hata);
        }
    }

    private void bugunkuHaliniUret(String sehir) {
        basla(R.string.t24_istek);
        executor.execute(() -> {
            HavaDurumuServisi.HavaBilgisi hava;
            try {
                hava = HavaDurumuServisi.guncelHavaGetir(sehir);
            } catch (Exception e) {
                ornekGoster(Ornek.BULUT, R.string.t24_kesinti);
                return;
            }
            if (executor.isShutdown()) return;
            String ozet = String.format(Locale.getDefault(), "%s · %.1f °C · %s",
                    hava.sehirAdi, hava.sicaklik, hava.aciklama);
            ekranda(() -> {
                binding.txtHavaDurumu.setText(ozet);
                binding.txtPrompt.setText(R.string.t24_analiz);
            });
            try {
                GeminiGorselServisi.AiSonuc yanit =
                        GeminiGorselServisi.gorselDonustur(secilenBitmap, hava);
                if (yanit.uygunDegil) {
                    sonuc(null, ozet, yanit.mesaj);
                    return;
                }
                int tur = yanit.yerelYedek ? R.string.t24_yedek : R.string.t24_gemini;
                sonuc(yanit.gorsel, ozet, getString(tur) + "\n" + yanit.mesaj);
            } catch (Exception e) {
                hata(R.string.t24_hata);
            }
        });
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