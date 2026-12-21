package com.kameri.app.ui;

import androidx.appcompat.app.AlertDialog;
import com.kameri.app.R;
import com.kameri.app.util.BugunkuHalMotoru;
import com.kameri.app.util.BugunkuHalMotoru.Ornek;
import java.io.File;

import android.content.ContentValues;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Rect;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.provider.MediaStore;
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
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.text.SimpleDateFormat;
import java.util.Date;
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

    private static final String ONBELLEK_KLASORU = "o4_onbellek";

    private ActivityAiBugunkuHalBinding binding;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private Bitmap secilenBitmap = null;
    private Bitmap sonucBitmap = null;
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

        binding.btnIndir.setOnClickListener(v -> gorseliGaleriyeIndir());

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
        binding.btnIndir.setEnabled(!mesgul && sonucBitmap != null);
    }

    private void basla(int durum) {
        sonucBitmap = null;
        kilitle(true);
        binding.imgSonra.setImageDrawable(null);
        binding.seekBarKarsilastir.setEnabled(false);
        binding.txtHavaDurumu.setText(durum);
        binding.txtPrompt.setText("");
    }

    private void fotografiYukle(Uri uri) {
        secilenBitmap = null;
        sonucBitmap = null;
        secilenUri = null;
        binding.imgOnce.setImageDrawable(null);
        basla(R.string.t24_okuma);
        executor.execute(() -> {
            try {
                Bitmap bitmap = guvenliBitmapYukle(uri, 1280);
                if (bitmap == null) throw new java.io.IOException();
                ekranda(() -> {
                    secilenBitmap = bitmap;
                    secilenUri = uri;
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
            sonucBitmap = null;
            binding.txtHavaDurumu.setText(metin);
            binding.txtPrompt.setText(R.string.t24_ipucu);
            kilitle(false);
        });
    }

    private void sonuc(Bitmap gorsel, String baslik, String mesaj) {
        ekranda(() -> {
            sonucBitmap = gorsel;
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

    private void gorseliGaleriyeIndir() {
        Bitmap kaydedilecek = sonucBitmap;
        if (kaydedilecek == null) {
            Toast.makeText(this, "İndirilecek görsel henüz oluşturulmadı.", Toast.LENGTH_SHORT).show();
            return;
        }
        try {
            ContentValues values = new ContentValues();
            values.put(MediaStore.Images.Media.DISPLAY_NAME, "Kameri_BugunkuHal_" + System.currentTimeMillis() + ".jpg");
            values.put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg");
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                values.put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/Kameri");
            }
            Uri uri = getContentResolver().insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values);
            if (uri == null) {
                Toast.makeText(this, "Galeriye kayıt oluşturulamadı.", Toast.LENGTH_SHORT).show();
                return;
            }
            try (OutputStream os = getContentResolver().openOutputStream(uri)) {
                if (os != null) {
                    kaydedilecek.compress(Bitmap.CompressFormat.JPEG, 92, os);
                    Toast.makeText(this, "Görsel galeriye (Pictures/Kameri) kaydedildi.", Toast.LENGTH_LONG).show();
                }
            }
        } catch (Exception e) {
            Toast.makeText(this, "İndirme hatası: " + e.getLocalizedMessage(), Toast.LENGTH_SHORT).show();
        }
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
        final Uri uri = secilenUri;
        final Bitmap kaynak = secilenBitmap;
        if (uri == null || kaynak == null) return;
        basla(R.string.t24_istek);
        executor.execute(() -> {
            String anahtar = onbellekAnahtariOlustur(uri, sehir);
            OnbellekKaydi kayit = onbellektenOku(anahtar);
            if (kayit != null) {
                sonuc(kayit.gorsel, kayit.havaOzeti,
                        "Önbellekten Yüklendi (Aynı Gün)\n" + kayit.mesaj);
                return;
            }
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
                        GeminiGorselServisi.gorselDonustur(kaynak, hava);
                if (yanit.uygunDegil) {
                    sonuc(null, ozet, yanit.mesaj);
                    return;
                }
                int tur = yanit.yerelYedek ? R.string.t24_yedek : R.string.t24_gemini;
                String mesaj = getString(tur) + "\n" + yanit.mesaj;
                if (yanit.gorsel != null && !yanit.yerelYedek) {
                    onbellegeKaydet(anahtar, yanit.gorsel, ozet, mesaj);
                }
                sonuc(yanit.gorsel, ozet, mesaj);
            } catch (Exception e) {
                hata(R.string.t24_hata);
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
            binding.imgSonra.setClipBounds(new Rect(kesimX, 0, genislik, yukseklik));
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        executor.shutdown();
    }
}