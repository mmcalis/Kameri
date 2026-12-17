package com.kameri.app.ui;

import android.Manifest;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationManager;
import android.net.Uri;
import android.os.Bundle;
import android.os.CancellationSignal;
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
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.location.LocationManagerCompat;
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
import com.kameri.app.util.HavaServisi;
import com.kameri.app.util.SehirBulucu;

/**
 * T15 + Ö2 + T16 (ekleme) + T20 (konum) + Ö3 (hava) - Anı ekleme ekranı (Baran Alihan Değer).
 *
 * Akış: fotoğraf çek / galeriden seç → önizle → duygu ve not gir → Kaydet.
 * Kaydet'te fotoğraf uygulama klasörüne kopyalanır ve Room'a yeni bir Ani yazılır.
 * Ekran açılınca konum izni istenir; izin verilirse konum ve şehir adı da kaydedilir.
 */
public class AniEkleActivity extends AppCompatActivity {

    private static final String TAG = "AniEkleActivity";

    // Ekran döndürülünce seçimin kaybolmaması için saklanan anahtarlar
    private static final String ANAHTAR_SECILEN_FOTO = "secilen_foto";
    private static final String ANAHTAR_KAMERA_URI = "kamera_uri";
    private static final String ANAHTAR_ENLEM = "enlem";
    private static final String ANAHTAR_BOYLAM = "boylam";
    private static final String ANAHTAR_KONUM_ADI = "konum_adi";
    private static final String ANAHTAR_KONUM_YAZISI = "konum_yazisi";
    private static final String ANAHTAR_HAVA = "hava";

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

    /** T20: bulunan konum. İzin yoksa veya bulunamadıysa null kalır. */
    @Nullable
    private Double enlem;
    @Nullable
    private Double boylam;
    @Nullable
    private String konumAdi;

    /** Ö3: kayıt anındaki hava ("12°C · Parçalı Bulutlu"). Konum yoksa null. */
    @Nullable
    private String hava;

    /** Ekran kapanırsa süren konum isteğini iptal etmek için. */
    @Nullable
    private CancellationSignal konumIptal;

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

    // T20: konum izni. Kullanıcı yaklaşık konuma izin verse de yeterli.
    private final ActivityResultLauncher<String[]> konumIzni =
            registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(), sonuc -> {
                if (konumIzniVar()) {
                    konumuAl();
                } else {
                    binding.txtKonum.setText(R.string.konum_izin_yok);
                }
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

        // T20: konum daha önce bulunduysa tekrar sorma, yoksa izin iste
        if (savedInstanceState != null && savedInstanceState.containsKey(ANAHTAR_KONUM_YAZISI)) {
            if (savedInstanceState.containsKey(ANAHTAR_ENLEM)) {
                enlem = savedInstanceState.getDouble(ANAHTAR_ENLEM);
                boylam = savedInstanceState.getDouble(ANAHTAR_BOYLAM);
            }
            konumAdi = savedInstanceState.getString(ANAHTAR_KONUM_ADI);
            binding.txtKonum.setText(savedInstanceState.getCharSequence(ANAHTAR_KONUM_YAZISI));
            havayiGoster(savedInstanceState.getString(ANAHTAR_HAVA));
        } else if (konumIzniVar()) {
            konumuAl();
        } else {
            konumIzni.launch(new String[]{
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION});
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
        // Konum hâlâ aranıyorsa saklama; döndürülünce yeniden aransın
        if (konumIptal == null) {
            if (enlem != null && boylam != null) {
                outState.putDouble(ANAHTAR_ENLEM, enlem);
                outState.putDouble(ANAHTAR_BOYLAM, boylam);
            }
            outState.putString(ANAHTAR_KONUM_ADI, konumAdi);
            outState.putCharSequence(ANAHTAR_KONUM_YAZISI, binding.txtKonum.getText());
            outState.putString(ANAHTAR_HAVA, hava);
        }
    }

    @Override
    protected void onDestroy() {
        if (konumIptal != null) {
            konumIptal.cancel();
        }
        super.onDestroy();
    }

    private boolean konumIzniVar() {
        return ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED
                || ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION)
                == PackageManager.PERMISSION_GRANTED;
    }

    /** Cihazdan güncel konumu ister. Sonuç gelince konumGeldi() çalışır. */
    @SuppressWarnings("MissingPermission") // konumIzniVar() ile kontrol edildikten sonra çağrılıyor
    private void konumuAl() {
        LocationManager yonetici = ContextCompat.getSystemService(this, LocationManager.class);
        if (yonetici == null || !LocationManagerCompat.isLocationEnabled(yonetici)) {
            binding.txtKonum.setText(R.string.konum_bulunamadi);
            return;
        }
        // GPS açıksa onu, değilse ağ konumunu kullan
        String saglayici = yonetici.isProviderEnabled(LocationManager.GPS_PROVIDER)
                ? LocationManager.GPS_PROVIDER : LocationManager.NETWORK_PROVIDER;

        binding.txtKonum.setText(R.string.konum_bekleniyor);
        konumIptal = new CancellationSignal();
        LocationManagerCompat.getCurrentLocation(yonetici, saglayici, konumIptal,
                ContextCompat.getMainExecutor(this), konum -> {
                    konumIptal = null;
                    if (konum == null) {
                        // Taze konum gelmediyse son bilinen konumu dene
                        konum = yonetici.getLastKnownLocation(saglayici);
                    }
                    konumGeldi(konum);
                });
    }

    /** Konumu saklar; şehir adını ve anlık havayı arka planda bulup ekrana yazar. */
    private void konumGeldi(@Nullable Location konum) {
        if (konum == null) {
            binding.txtKonum.setText(R.string.konum_bulunamadi);
            return;
        }
        double bulunanEnlem = konum.getLatitude();
        double bulunanBoylam = konum.getLongitude();
        enlem = bulunanEnlem;
        boylam = bulunanBoylam;

        Context uygulama = getApplicationContext();
        AppExecutors.runInBackground(() -> {
            String yerAdi = SehirBulucu.yerAdiBul(uygulama, bulunanEnlem, bulunanBoylam);
            String bulunanHava = HavaServisi.anlikHava(bulunanEnlem, bulunanBoylam);
            AppExecutors.runOnMain(() -> {
                if (isDestroyed()) {
                    return;
                }
                konumAdi = yerAdi;
                if (yerAdi != null) {
                    binding.txtKonum.setText(yerAdi);
                } else {
                    binding.txtKonum.setText(R.string.konum_sehir_yok);
                }
                havayiGoster(bulunanHava);
            });
        });
    }

    /** Ö3: havayı saklar; bulunduysa konumun altında gösterir. */
    private void havayiGoster(@Nullable String bulunanHava) {
        hava = bulunanHava;
        binding.txtHava.setVisibility(bulunanHava != null ? View.VISIBLE : View.GONE);
        binding.txtHava.setText(bulunanHava);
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
        Double kayitEnlem = enlem;
        Double kayitBoylam = boylam;
        String kayitKonumAdi = konumAdi;
        String kayitHava = hava;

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
                ani.enlem = kayitEnlem;
                ani.boylam = kayitBoylam;
                ani.konumAdi = kayitKonumAdi;
                ani.cekildigiHava = kayitHava;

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
