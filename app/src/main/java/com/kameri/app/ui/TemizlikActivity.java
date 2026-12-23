package com.kameri.app.ui;

import android.Manifest;
import android.app.Activity;
import android.app.PendingIntent;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.MediaStore;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.IntentSenderRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.bumptech.glide.Glide;
import com.kameri.app.data.AppDatabase;
import com.kameri.app.data.TemizlikOnerisi;
import com.kameri.app.data.TemizlikOnerisiDao;
import com.kameri.app.databinding.ActivityTemizlikBinding;
import com.kameri.app.temizlik.GaleriTarayici;
import com.kameri.app.temizlik.GaleriTemizlikAnalizoru;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class TemizlikActivity extends AppCompatActivity {

    private static final String FILTRE_TUMU = "tumu";
    private static final String FILTRE_EKRAN = "ekran_goruntusu";
    private static final String FILTRE_INDIRILEN = "indirilen";
    private static final String FILTRE_BULANIK = "bulanik";
    private static final String FILTRE_BENZER = "benzer";

    private ActivityTemizlikBinding binding;
    private TemizlikOnerisiDao dao;
    private TemizlikOneriAdapter adapter;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    private final List<TemizlikOnerisi> tumBekleyenOneriler = new ArrayList<>();
    private final List<TemizlikOnerisi> silmeBekleyenOneriler = new ArrayList<>();
    private String aktifFiltre = FILTRE_TUMU;
    private boolean taramaDevamEdiyor = false;

    private long izinIstemeZamaniMs = 0L;
    private boolean yenidenSecimIstendi = false;
    private boolean ayarlardanDonusBekleniyor = false;

    private final ActivityResultLauncher<String[]> izinBaslatici =
            registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(), sonuclar -> {
                long gecenSure = System.currentTimeMillis() - izinIstemeZamaniMs;
                boolean tekrarSecimDenendi = yenidenSecimIstendi;
                yenidenSecimIstendi = false;

                if (tekrarSecimDenendi && kismiGaleriIzniMi() && gecenSure < 350L) {
                    new AlertDialog.Builder(this)
                            .setTitle("Yeni Fotoğraf Ekle")
                            .setMessage("Android seçim penceresini tekrar açmadı. Ayarlar > İzinler > Fotoğraflar ve videolar bölümünden yeni fotoğraflar seçebilir veya tüm galeriye izin verebilirsin.")
                            .setPositiveButton("İzin Ayarlarını Aç", (d, w) -> uygulamaIzinAyarlariniAc())
                            .setNegativeButton("Mevcut Seçimle Tara", (d, w) -> taramayiBaslat())
                            .show();
                    return;
                }

                if (galeriIzniVarMi()) {
                    taramayiBaslat();
                } else {
                    Toast.makeText(this, "Galeri taraması için fotoğraf erişim izni gerekli.", Toast.LENGTH_LONG).show();
                }
            });

    private final ActivityResultLauncher<IntentSenderRequest> silmeOnayBaslatici =
            registerForActivityResult(new ActivityResultContracts.StartIntentSenderForResult(), result -> {
                if (result.getResultCode() == Activity.RESULT_OK) {
                    List<TemizlikOnerisi> silinenler = new ArrayList<>(silmeBekleyenOneriler);
                    silmeBekleyenOneriler.clear();
                    veritabanindaSilindiIsaretle(silinenler, silinenler.size() + " fotoğraf galeriden silindi.");
                } else {
                    silmeBekleyenOneriler.clear();
                    Toast.makeText(this, "Silme işlemi iptal edildi.", Toast.LENGTH_SHORT).show();
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityTemizlikBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        ViewCompat.setOnApplyWindowInsetsListener(binding.main, (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            int p = Math.round(16f * getResources().getDisplayMetrics().density);
            v.setPadding(systemBars.left + p, systemBars.top + p, systemBars.right + p, systemBars.bottom + p);
            return insets;
        });

        dao = AppDatabase.getInstance(this).temizlikOnerisiDao();

        adapter = new TemizlikOneriAdapter(new TemizlikOneriAdapter.OneriIslemDinleyici() {
            @Override
            public void onTutTiklandi(TemizlikOnerisi oneri) {
                karariKaydet(oneri.id, "tut", "Fotoğraf tutuldu olarak işaretlendi.");
            }

            @Override
            public void onSilTiklandi(TemizlikOnerisi oneri) {
                silmeSureciniBaslat(Collections.singletonList(oneri));
            }

            @Override
            public void onGorselTiklandi(TemizlikOnerisi oneri) {
                buyukOnizlemeGoster(oneri);
            }

            @Override
            public void onSecimDegisti(int seciliSayisi) {
                topluSecimButonunuGuncelle(seciliSayisi);
            }
        });

        binding.rvOneriler.setLayoutManager(new LinearLayoutManager(this));
        binding.rvOneriler.setAdapter(adapter);

        binding.btnGaleriyiTara.setOnClickListener(v -> izinKontrolEtVeTara());

        binding.btnFiltreTumu.setOnClickListener(v -> filtreDegistir(FILTRE_TUMU));
        binding.btnFiltreEkran.setOnClickListener(v -> filtreDegistir(FILTRE_EKRAN));
        binding.btnFiltreIndirilen.setOnClickListener(v -> filtreDegistir(FILTRE_INDIRILEN));
        binding.btnFiltreBulanik.setOnClickListener(v -> filtreDegistir(FILTRE_BULANIK));
        binding.btnFiltreBenzer.setOnClickListener(v -> filtreDegistir(FILTRE_BENZER));

        binding.btnTumunuSec.setOnClickListener(v -> adapter.tumunuSecVeyaKaldir());
        binding.btnSecilenleriSil.setOnClickListener(v -> {
            List<TemizlikOnerisi> secilenler = adapter.seciliOnerileriGetir();
            if (!secilenler.isEmpty()) {
                silmeSureciniBaslat(secilenler);
            }
        });

        onerileriYukle();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (ayarlardanDonusBekleniyor) {
            ayarlardanDonusBekleniyor = false;
            if (galeriIzniVarMi() && !taramaDevamEdiyor) {
                taramayiBaslat();
            }
        }
    }

    private boolean galeriIzniVarMi() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            boolean tamIzin = ContextCompat.checkSelfPermission(this, Manifest.permission.READ_MEDIA_IMAGES)
                    == PackageManager.PERMISSION_GRANTED;
            boolean kismiIzin = Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE
                    && ContextCompat.checkSelfPermission(this, Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED)
                    == PackageManager.PERMISSION_GRANTED;
            return tamIzin || kismiIzin;
        }
        return ContextCompat.checkSelfPermission(this, Manifest.permission.READ_EXTERNAL_STORAGE)
                == PackageManager.PERMISSION_GRANTED;
    }

    private boolean kismiGaleriIzniMi() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            boolean tamIzin = ContextCompat.checkSelfPermission(this, Manifest.permission.READ_MEDIA_IMAGES)
                    == PackageManager.PERMISSION_GRANTED;
            boolean kismiIzin = ContextCompat.checkSelfPermission(this, Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED)
                    == PackageManager.PERMISSION_GRANTED;
            return !tamIzin && kismiIzin;
        }
        return false;
    }

    private String[] istenecekGaleriIzinleri() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            return new String[]{
                    Manifest.permission.READ_MEDIA_IMAGES,
                    Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED
            };
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            return new String[]{Manifest.permission.READ_MEDIA_IMAGES};
        } else {
            return new String[]{Manifest.permission.READ_EXTERNAL_STORAGE};
        }
    }

    private void uygulamaIzinAyarlariniAc() {
        ayarlardanDonusBekleniyor = true;
        Intent intent = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
        intent.setData(Uri.fromParts("package", getPackageName(), null));
        startActivity(intent);
    }

    private void izinKontrolEtVeTara() {
        if (taramaDevamEdiyor) {
            return;
        }
        if (kismiGaleriIzniMi()) {
            new AlertDialog.Builder(this)
                    .setTitle("Kısıtlı Fotoğraf Erişimi")
                    .setMessage("Şu an yalnızca seçili fotoğraflara erişim izni var. Yeni fotoğraf ekleyebilir veya izin ayarlarından tüm galeriye erişim verebilirsin.")
                    .setPositiveButton("Fotoğrafları Yeniden Seç", (d, w) -> {
                        yenidenSecimIstendi = true;
                        izinIstemeZamaniMs = System.currentTimeMillis();
                        izinBaslatici.launch(istenecekGaleriIzinleri());
                    })
                    .setNeutralButton("İzin Ayarlarını Aç", (d, w) -> uygulamaIzinAyarlariniAc())
                    .setNegativeButton("Mevcut Seçimle Tara", (d, w) -> taramayiBaslat())
                    .show();
        } else if (galeriIzniVarMi()) {
            taramayiBaslat();
        } else {
            yenidenSecimIstendi = false;
            izinIstemeZamaniMs = System.currentTimeMillis();
            izinBaslatici.launch(istenecekGaleriIzinleri());
        }
    }

    private void taramayiBaslat() {
        taramaDevamEdiyor = true;
        binding.btnGaleriyiTara.setEnabled(false);
        binding.layoutTaramaDurumu.setVisibility(View.VISIBLE);
        binding.progressTarama.setProgress(0);
        binding.txtTaramaDurumu.setText("Galeri taranıyor...");

        executor.execute(() -> GaleriTarayici.galeriyiTara(getApplicationContext(), dao, new GaleriTarayici.TaramaDinleyici() {
            @Override
            public void onIlerleme(int taranan, int toplam, int yeniOneri) {
                runOnUiThread(() -> {
                    int yuzde = toplam > 0 ? Math.round((taranan * 100f) / toplam) : 0;
                    binding.progressTarama.setProgress(yuzde);
                    binding.txtTaramaDurumu.setText(String.format(
                            Locale.forLanguageTag("tr"),
                            "Taranıyor: %d / %d fotoğraf (%d yeni öneri)",
                            taranan, toplam, yeniOneri
                    ));
                });
            }

            @Override
            public void onTamamlandi(int taranan, int yeniOneri) {
                runOnUiThread(() -> {
                    taramaDevamEdiyor = false;
                    binding.btnGaleriyiTara.setEnabled(true);
                    binding.layoutTaramaDurumu.setVisibility(View.GONE);
                    String ozet = taranan == 0
                            ? "Galeride taranacak fotoğraf bulunamadı."
                            : String.format(Locale.forLanguageTag("tr"),
                            "Tarama tamamlandı: %d fotoğraf incelendi, %d yeni öneri bulundu.", taranan, yeniOneri);
                    Toast.makeText(TemizlikActivity.this, ozet, Toast.LENGTH_LONG).show();
                    onerileriYukle();
                });
            }

            @Override
            public void onHata(String hataMesaji) {
                runOnUiThread(() -> {
                    taramaDevamEdiyor = false;
                    binding.btnGaleriyiTara.setEnabled(true);
                    binding.layoutTaramaDurumu.setVisibility(View.GONE);
                    Toast.makeText(TemizlikActivity.this, hataMesaji, Toast.LENGTH_LONG).show();
                });
            }
        }));
    }

    private void onerileriYukle() {
        executor.execute(() -> {
            List<TemizlikOnerisi> bekleyenler = dao.bekleyenOnerileriGetir();
            List<TemizlikOnerisi> gecerliOneriler = new ArrayList<>();
            boolean izinVar = galeriIzniVarMi();

            if (bekleyenler != null) {
                for (TemizlikOnerisi oneri : bekleyenler) {
                    if (oneri.medyaUri == null || oneri.medyaUri.trim().isEmpty()) {
                        continue;
                    }
                    if (!izinVar || GaleriTemizlikAnalizoru.uriOkunabilirMi(getContentResolver(), Uri.parse(oneri.medyaUri))) {
                        gecerliOneriler.add(oneri);
                    }
                }
            }

            runOnUiThread(() -> {
                tumBekleyenOneriler.clear();
                tumBekleyenOneriler.addAll(gecerliOneriler);
                filtreyiUygula();
            });
        });
    }

    private void filtreDegistir(String yeniFiltre) {
        aktifFiltre = yeniFiltre;
        adapter.secimiTemizle();
        filtreyiUygula();
    }

    private void filtreyiUygula() {
        int ekranSayisi = 0;
        int indirilenSayisi = 0;
        int bulanikSayisi = 0;
        int benzerSayisi = 0;

        List<TemizlikOnerisi> filtrelenen = new ArrayList<>();
        for (TemizlikOnerisi oneri : tumBekleyenOneriler) {
            String tur = oneri.tur != null ? oneri.tur : "";
            if (FILTRE_EKRAN.equals(tur)) {
                ekranSayisi++;
            } else if (FILTRE_INDIRILEN.equals(tur)) {
                indirilenSayisi++;
            } else if (FILTRE_BENZER.equals(tur)) {
                benzerSayisi++;
            } else {
                bulanikSayisi++;
            }

            if (FILTRE_TUMU.equals(aktifFiltre) || aktifFiltre.equals(tur)) {
                filtrelenen.add(oneri);
            }
        }

        Locale tr = Locale.forLanguageTag("tr");
        binding.txtOzet.setText(String.format(tr, "Bekleyen temizlik önerisi: %d", tumBekleyenOneriler.size()));
        binding.btnFiltreTumu.setText(String.format(tr, "Tümü (%d)", tumBekleyenOneriler.size()));
        binding.btnFiltreEkran.setText(String.format(tr, "Ekran (%d)", ekranSayisi));
        binding.btnFiltreIndirilen.setText(String.format(tr, "İndirilen (%d)", indirilenSayisi));
        binding.btnFiltreBulanik.setText(String.format(tr, "Bulanık (%d)", bulanikSayisi));
        binding.btnFiltreBenzer.setText(String.format(tr, "Benzer (%d)", benzerSayisi));

        filtreButonRenkleriniGuncelle();
        adapter.listeyiGuncelle(filtrelenen);

        boolean bosMu = filtrelenen.isEmpty();
        binding.txtBosDurum.setVisibility(bosMu ? View.VISIBLE : View.GONE);
        binding.rvOneriler.setVisibility(bosMu ? View.GONE : View.VISIBLE);
        binding.layoutTopluIslem.setVisibility(bosMu ? View.GONE : View.VISIBLE);

        if (bosMu) {
            binding.txtBosDurum.setText(tumBekleyenOneriler.isEmpty()
                    ? "Henüz bekleyen temizlik önerisi yok.\nYukarıdaki butona basarak galerini tarayabilirsin."
                    : "Bu kategoride bekleyen temizlik önerisi yok.");
        }
    }

    private void filtreButonRenkleriniGuncelle() {
        butonSeciliAyarla(binding.btnFiltreTumu, FILTRE_TUMU.equals(aktifFiltre));
        butonSeciliAyarla(binding.btnFiltreEkran, FILTRE_EKRAN.equals(aktifFiltre));
        butonSeciliAyarla(binding.btnFiltreIndirilen, FILTRE_INDIRILEN.equals(aktifFiltre));
        butonSeciliAyarla(binding.btnFiltreBulanik, FILTRE_BULANIK.equals(aktifFiltre));
        butonSeciliAyarla(binding.btnFiltreBenzer, FILTRE_BENZER.equals(aktifFiltre));
    }

    private void butonSeciliAyarla(Button buton, boolean secili) {
        buton.setBackgroundColor(secili ? Color.parseColor("#1B263B") : Color.parseColor("#DDE2E8"));
        buton.setTextColor(secili ? Color.WHITE : Color.parseColor("#1B263B"));
    }

    private void topluSecimButonunuGuncelle(int seciliSayisi) {
        binding.btnSecilenleriSil.setEnabled(seciliSayisi > 0);
        binding.btnSecilenleriSil.setText(String.format(
                Locale.forLanguageTag("tr"),
                "Seçilenleri Sil (%d)",
                seciliSayisi
        ));
        boolean tumuSecili = adapter.getItemCount() > 0 && seciliSayisi == adapter.getItemCount();
        binding.btnTumunuSec.setText(tumuSecili ? "Seçimi Kaldır" : "Tümünü Seç");
    }

    private void silmeSureciniBaslat(List<TemizlikOnerisi> hedefler) {
        if (hedefler == null || hedefler.isEmpty()) {
            return;
        }

        List<Uri> mediaUris = new ArrayList<>();
        for (TemizlikOnerisi oneri : hedefler) {
            if (oneri.medyaUri != null && oneri.medyaUri.startsWith("content://media/")) {
                mediaUris.add(Uri.parse(oneri.medyaUri));
            }
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && mediaUris.size() == hedefler.size()) {
            try {
                silmeBekleyenOneriler.clear();
                silmeBekleyenOneriler.addAll(hedefler);
                PendingIntent deleteIntent = MediaStore.createDeleteRequest(getContentResolver(), mediaUris);
                IntentSenderRequest request = new IntentSenderRequest.Builder(deleteIntent.getIntentSender()).build();
                silmeOnayBaslatici.launch(request);
                return;
            } catch (Exception e) {
                silmeBekleyenOneriler.clear();
            }
        }

        manuelSilmeOnayiGoster(hedefler);
    }

    private void manuelSilmeOnayiGoster(List<TemizlikOnerisi> hedefler) {
        String mesaj = hedefler.size() == 1
                ? "Bu fotoğrafı cihazdan ve öneri listesinden kaldırmak istiyor musun?"
                : hedefler.size() + " fotoğrafı cihazdan ve öneri listesinden kaldırmak istiyor musun?";

        new AlertDialog.Builder(this)
                .setTitle("Silme Onayı")
                .setMessage(mesaj)
                .setPositiveButton("Evet, Sil", (dialog, which) -> executor.execute(() -> {
                    int silinenSayisi = 0;
                    for (TemizlikOnerisi oneri : hedefler) {
                        boolean silindi = false;
                        try {
                            if (oneri.medyaUri != null && !oneri.medyaUri.trim().isEmpty()) {
                                int silinenSatir = getContentResolver().delete(Uri.parse(oneri.medyaUri), null, null);
                                silindi = silinenSatir > 0;
                            }
                        } catch (Exception ignored) {
                            silindi = false;
                        }

                        if (silindi) {
                            dao.durumGuncelle(oneri.id, "silindi");
                            silinenSayisi++;
                        }
                    }

                    int toplamSilinen = silinenSayisi;
                    int silinemeyen = hedefler.size() - toplamSilinen;
                    runOnUiThread(() -> {
                        String sonucMesaji;
                        if (toplamSilinen == 0) {
                            sonucMesaji = "Silme işlemi başarısız oldu, kayıtlar korundu.";
                        } else if (silinemeyen > 0) {
                            sonucMesaji = toplamSilinen + " fotoğraf silindi, " + silinemeyen + " fotoğraf silinemedi.";
                        } else {
                            sonucMesaji = toplamSilinen + " fotoğraf galeriden silindi.";
                        }
                        Toast.makeText(this, sonucMesaji, Toast.LENGTH_SHORT).show();
                        onerileriYukle();
                    });
                }))
                .setNegativeButton("Vazgeç", null)
                .show();
    }

    private void veritabanindaSilindiIsaretle(List<TemizlikOnerisi> silinenler, String bilgiMesaji) {
        executor.execute(() -> {
            for (TemizlikOnerisi oneri : silinenler) {
                dao.durumGuncelle(oneri.id, "silindi");
            }
            runOnUiThread(() -> {
                Toast.makeText(this, bilgiMesaji, Toast.LENGTH_SHORT).show();
                onerileriYukle();
            });
        });
    }

    private void karariKaydet(long id, String yeniDurum, String bilgiMesaji) {
        executor.execute(() -> {
            dao.durumGuncelle(id, yeniDurum);
            runOnUiThread(() -> {
                Toast.makeText(this, bilgiMesaji, Toast.LENGTH_SHORT).show();
                onerileriYukle();
            });
        });
    }

    private void buyukOnizlemeGoster(TemizlikOnerisi oneri) {
        if (oneri.medyaUri == null) {
            return;
        }
        float density = getResources().getDisplayMetrics().density;
        int pad = Math.round(12f * density);
        int gorselYukseklik = Math.round(380f * density);

        LinearLayout konteyner = new LinearLayout(this);
        konteyner.setOrientation(LinearLayout.VERTICAL);
        konteyner.setPadding(pad, pad, pad, pad);

        ImageView imageView = new ImageView(this);
        LinearLayout.LayoutParams imgParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                gorselYukseklik
        );
        imageView.setLayoutParams(imgParams);
        imageView.setBackgroundColor(Color.parseColor("#121212"));
        imageView.setScaleType(ImageView.ScaleType.FIT_CENTER);

        Glide.with(this)
                .load(Uri.parse(oneri.medyaUri))
                .fitCenter()
                .error(android.R.drawable.ic_menu_report_image)
                .into(imageView);

        String baslik;
        String aciklama;
        Locale tr = Locale.forLanguageTag("tr");
        if ("ekran_goruntusu".equals(oneri.tur)) {
            baslik = "Ekran Görüntüsü Önizleme";
            aciklama = "Bu görsel ekran görüntüsü olarak tespit edildi.";
        } else if ("indirilen".equals(oneri.tur)) {
            baslik = "İndirilen Görsel Önizleme";
            aciklama = "Bu görsel İndirilenler klasöründen tespit edildi.";
        } else if ("benzer".equals(oneri.tur)) {
            baslik = "Benzer Kare Önizleme";
            aciklama = String.format(tr, "Benzerlik oranı: %%%d", Math.round(oneri.skor));
        } else {
            baslik = "Bulanık Kare Önizleme";
            int netlik = GaleriTemizlikAnalizoru.netlikYuzdesiHesapla(oneri.skor);
            aciklama = String.format(tr, "Ölçülen odak netliği: %%%d (Düşük)", netlik);
        }

        TextView txtBilgi = new TextView(this);
        txtBilgi.setText(aciklama);
        txtBilgi.setTextColor(Color.parseColor("#37474F"));
        txtBilgi.setTextSize(14f);
        txtBilgi.setGravity(Gravity.CENTER_HORIZONTAL);
        txtBilgi.setPadding(0, Math.round(10f * density), 0, 0);

        konteyner.addView(imageView);
        konteyner.addView(txtBilgi);

        new AlertDialog.Builder(this)
                .setTitle(baslik)
                .setView(konteyner)
                .setPositiveButton("Kapat", null)
                .setNeutralButton("Tut", (d, w) -> karariKaydet(oneri.id, "tut", "Fotoğraf tutuldu."))
                .setNegativeButton("Sil", (d, w) -> silmeSureciniBaslat(Collections.singletonList(oneri)))
                .show();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        executor.shutdown();
    }
}