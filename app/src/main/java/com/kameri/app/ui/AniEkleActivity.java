package com.kameri.app.ui;

import android.content.ActivityNotFoundException;
import android.content.Context;
import android.net.Uri;
import android.os.Bundle;
import android.text.Editable;
import android.util.Log;
import android.view.View;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.os.BundleCompat;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

import com.bumptech.glide.Glide;
import com.google.android.material.chip.Chip;
import com.kameri.app.R;
import com.kameri.app.renk.RenkAnalizi;
import com.kameri.app.data.Ani;
import com.kameri.app.data.AppDatabase;
import com.kameri.app.databinding.ActivityAniEkleBinding;
import com.kameri.app.util.AppExecutors;
import com.kameri.app.util.FotoDosyalari;

/**
 * T15 + Ö2 + T16 (ekleme) - Anı ekleme ekranı (Baran Alihan Değer).
 *
 * Akış: fotoğraf çek / galeriden seç → önizle → duygu ve not gir → Kaydet.
 * Kaydet'te fotoğraf uygulama klasörüne kopyalanır ve Room'a yeni bir Ani yazılır.
 */
public class AniEkleActivity extends AppCompatActivity {

    private static final String TAG = "AniEkleActivity";

    // Ekran döndürülünce seçimin kaybolmaması için saklanan anahtarlar
    private static final String ANAHTAR_SECILEN_FOTO = "secilen_foto";
    private static final String ANAHTAR_KAMERA_URI = "kamera_uri";

    // XML'deki tüm elemanlara bu nesne üzerinden ulaşıyoruz (binding.btnKamera gibi)
    private ActivityAniEkleBinding binding;

    /** Önizlemede gösterilen ve kaydedilecek fotoğraf. Seçilmediyse null. */
    @Nullable
    private Uri secilenFoto;
    @Nullable
    private RenkAnalizi secilenRenk;
    private int secimNo;

    /** Kameraya verdiğimiz geçici dosyanın adresi (çekim bitene kadar tutulur). */
    @Nullable
    private Uri bekleyenKameraUri;

    // Galeri: Android'in fotoğraf seçicisi. İzin istemeye gerek yok.
    private final ActivityResultLauncher<PickVisualMediaRequest> galeriSecici =
            registerForActivityResult(new ActivityResultContracts.PickVisualMedia(), uri -> {
                if (uri != null) {
                    fotografiGoster(uri);
                }
            });

    // Kamera: sistemin kamera uygulaması verdiğimiz dosyaya çeker.
    // Manifest'te CAMERA izni olmadığı için ayrıca izin istemeye gerek yok.
    private final ActivityResultLauncher<Uri> kameraCekici =
            registerForActivityResult(new ActivityResultContracts.TakePicture(), basarili -> {
                if (Boolean.TRUE.equals(basarili) && bekleyenKameraUri != null) {
                    fotografiGoster(bekleyenKameraUri);
                }
                bekleyenKameraUri = null;
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.enableEdgeToEdge(getWindow());

        binding = ActivityAniEkleBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        binding.geriDon.setOnClickListener(v -> finish());

        ViewCompat.setOnApplyWindowInsetsListener(binding.getRoot(), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars()
                    | WindowInsetsCompat.Type.ime());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        // Ekran döndürüldüyse önceki seçimi geri yükle
        if (savedInstanceState != null) {
            bekleyenKameraUri = BundleCompat.getParcelable(
                    savedInstanceState, ANAHTAR_KAMERA_URI, Uri.class);
            Uri onceki = BundleCompat.getParcelable(
                    savedInstanceState, ANAHTAR_SECILEN_FOTO, Uri.class);
            if (onceki != null) {
                fotografiGoster(onceki);
            }
        }

        binding.btnGaleri.setOnClickListener(v -> galeriAc());
        binding.btnKamera.setOnClickListener(v -> kameraAc());
        binding.btnKaydet.setOnClickListener(v -> kaydet());
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putParcelable(ANAHTAR_SECILEN_FOTO, secilenFoto);
        outState.putParcelable(ANAHTAR_KAMERA_URI, bekleyenKameraUri);
    }

    private void galeriAc() {
        galeriSecici.launch(new PickVisualMediaRequest.Builder()
                .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE)
                .build());
    }

    private void kameraAc() {
        bekleyenKameraUri = FotoDosyalari.kameraIcinGeciciUri(this);
        try {
            kameraCekici.launch(bekleyenKameraUri);
        } catch (ActivityNotFoundException e) {
            bekleyenKameraUri = null;
            Toast.makeText(this, R.string.ani_formu_hata_kamera, Toast.LENGTH_SHORT).show();
        }
    }

    /** Fotoğrafı önizleme kutusunda gösterir ve Kaydet butonunu açar. */
    private void fotografiGoster(@NonNull Uri uri) {
        secilenFoto = uri;
        Glide.with(this).load(uri).centerCrop().into(binding.imgOnizleme);
        int buSecim = ++secimNo;
        secilenRenk = null;
        binding.btnKaydet.setEnabled(false);
        binding.renkBilgisi.setVisibility(View.VISIBLE);
        binding.renkBilgisi.setCompoundDrawablesRelative(null, null, null, null);
        binding.renkBilgisi.setText(R.string.renk_hesaplaniyor);
        Context uygulama = getApplicationContext();
        AppExecutors.runInBackground(() -> {
            RenkAnalizi renk = RenkAnalizi.oku(uygulama, uri);
            AppExecutors.runOnMain(() -> {
                if (buSecim != secimNo || isDestroyed() || isFinishing()) return;
                secilenRenk = renk;
                RenkGosterimi.yaz(binding.renkBilgisi,
                        renk == null ? null : renk.hex, renk == null ? null : renk.kategori);
                binding.btnKaydet.setEnabled(true);
            });
        });
    }

    /** Seçili duygu çipinin metnini döndürür; seçim yoksa null. */
    @Nullable
    private String secilenDuygu() {
        int id = binding.grupDuygu.getCheckedChipId();
        if (id == View.NO_ID) {
            return null;
        }
        Chip chip = binding.grupDuygu.findViewById(id);
        return chip.getText().toString();
    }

    @Nullable
    private String girilenNot() {
        Editable metin = binding.etNot.getText();
        if (metin == null) {
            return null;
        }
        String not = metin.toString().trim();
        return not.isEmpty() ? null : not;
    }

    private void kaydet() {
        if (secilenFoto == null) {
            return;
        }
        // Çift tıklayınca iki kayıt oluşmasın
        kaydetmeDurumu(true);

        // Arka plan thread'ine sadece ihtiyacı olan değerleri veriyoruz
        Context uygulama = getApplicationContext();
        Uri kaynak = secilenFoto;
        RenkAnalizi renk = secilenRenk;
        String duygu = secilenDuygu();
        String not = girilenNot();

        AppExecutors.runInBackground(() -> {
            try {
                Ani ani = new Ani();
                ani.fotoYolu = FotoDosyalari.uygulamayaKopyala(uygulama, kaynak);
                ani.duyguEtiketi = duygu;
                ani.notMetni = not;
                ani.olusturmaTarihi = System.currentTimeMillis();
                if (renk != null) {
                    ani.baskinRenkHex = renk.hex;
                    ani.renkKategorisi = renk.kategori;
                }

                AppDatabase.getInstance(uygulama).aniDao().ekle(ani);
                FotoDosyalari.kameraGecicileriniSil(uygulama);

                AppExecutors.runOnMain(() -> {
                    Toast.makeText(uygulama, R.string.ani_formu_kaydedildi, Toast.LENGTH_SHORT).show();
                    if (!isFinishing() && !isDestroyed()) {
                        setResult(RESULT_OK);
                        finish();
                    }
                });
            } catch (Exception e) {
                Log.e(TAG, "Anı kaydedilemedi", e);
                AppExecutors.runOnMain(() -> {
                    Toast.makeText(uygulama, R.string.ani_formu_hata_kaydet, Toast.LENGTH_SHORT).show();
                    if (!isDestroyed()) {
                        kaydetmeDurumu(false);
                    }
                });
            }
        });
    }

    /** Kayıt sürerken butonları kilitler, bitince geri açar. */
    private void kaydetmeDurumu(boolean kaydediliyor) {
        binding.btnKaydet.setEnabled(!kaydediliyor && secilenFoto != null);
        binding.btnKaydet.setText(kaydediliyor
                ? R.string.ani_formu_kaydediliyor : R.string.ani_formu_kaydet);
        binding.btnKamera.setEnabled(!kaydediliyor);
        binding.btnGaleri.setEnabled(!kaydediliyor);
    }
}
