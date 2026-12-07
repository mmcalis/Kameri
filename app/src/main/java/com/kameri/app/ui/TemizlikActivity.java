package com.kameri.app.ui;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.kameri.app.data.AppDatabase;
import com.kameri.app.data.TemizlikOnerisi;
import com.kameri.app.data.TemizlikOnerisiDao;
import com.kameri.app.databinding.ActivityTemizlikBinding;
import com.kameri.app.temizlik.GaleriTemizlikAnalizoru;

import java.io.InputStream;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class TemizlikActivity extends AppCompatActivity {

    private ActivityTemizlikBinding binding;
    private TemizlikOnerisiDao dao;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private long aktifOneriId = -1;

    // Galeriden fotograf secme baslaticisi
    private final ActivityResultLauncher<String> fotoSecici =
            registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
                if (uri != null) {
                    fotografiIsle(uri);
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityTemizlikBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        ViewCompat.setOnApplyWindowInsetsListener(binding.main, (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        dao = AppDatabase.getInstance(this).temizlikOnerisiDao();
        veritabaniOzetiniGuncelle();

        binding.btnFotoSec.setOnClickListener(v -> fotoSecici.launch("image/*"));

        binding.btnTut.setOnClickListener(v -> {
            if (aktifOneriId != -1) {
                karariKaydet(aktifOneriId, "tut", "Fotoğraf tutuldu olarak işaretlendi.");
            }
        });

        binding.btnSil.setOnClickListener(v -> {
            if (aktifOneriId != -1) {
                new AlertDialog.Builder(this)
                        .setTitle("Silme Onayı")
                        .setMessage("Bu fotoğrafı silindi olarak işaretlemek istiyor musun?")
                        .setPositiveButton("Evet, Sil", (dialog, which) ->
                                karariKaydet(aktifOneriId, "silindi", "Öneri silindi olarak güncellendi."))
                        .setNegativeButton("Vazgeç", null)
                        .show();
            }
        });
    }

    private void fotografiIsle(Uri uri) {
        binding.imgOnizleme.setImageURI(uri);
        binding.txtSonuc.setText("Analiz ediliyor...");
        binding.layoutKararButonlari.setVisibility(View.GONE);
        aktifOneriId = -1;

        executor.execute(() -> {
            try (InputStream is = getContentResolver().openInputStream(uri)) {
                Bitmap bitmap = BitmapFactory.decodeStream(is);
                if (bitmap == null) {
                    runOnUiThread(() -> binding.txtSonuc.setText("Fotoğraf okunamadı."));
                    return;
                }

                String uriMetni = uri.toString();
                GaleriTemizlikAnalizoru.AnalizSonucu sonuc =
                        GaleriTemizlikAnalizoru.fotografiAnalizEt(uriMetni, bitmap);

                long kaydedilenId = -1;
                if (sonuc.silmeOnerisi) {
                    if (dao.uriVarMi(uriMetni) == 0) {
                        TemizlikOnerisi oneri = new TemizlikOnerisi();
                        oneri.medyaUri = uriMetni;
                        oneri.tur = sonuc.tur;
                        oneri.skor = sonuc.skor;
                        oneri.durum = "oneri";
                        oneri.taramaTarihi = System.currentTimeMillis();
                        kaydedilenId = dao.ekle(oneri);
                    }
                }

                final long finalId = kaydedilenId;
                runOnUiThread(() -> {
                    int netlikYuzdesi = (int) Math.min(100, Math.round((sonuc.skor / 1000.0) * 100));
                    String mesaj = "Durum: " + sonuc.tur + " | Netlik: %" + netlikYuzdesi;
                    if (sonuc.silmeOnerisi) {
                        binding.txtSonuc.setText(mesaj + "\nBunu silmek isteyebilirsin.");
                        if (finalId != -1) {
                            aktifOneriId = finalId;
                            binding.layoutKararButonlari.setVisibility(View.VISIBLE);
                        }
                    } else {
                        binding.txtSonuc.setText(mesaj + "\nBu fotoğraf temiz görünüyor.");
                    }
                    veritabaniOzetiniGuncelle();
                });
            } catch (Exception e) {
                runOnUiThread(() -> binding.txtSonuc.setText("Hata: " + e.getMessage()));
            }
        });
    }

    private void karariKaydet(long id, String yeniDurum, String bilgiMesaji) {
        executor.execute(() -> {
            dao.durumGuncelle(id, yeniDurum);
            runOnUiThread(() -> {
                Toast.makeText(this, bilgiMesaji, Toast.LENGTH_SHORT).show();
                binding.layoutKararButonlari.setVisibility(View.GONE);
                aktifOneriId = -1;
                veritabaniOzetiniGuncelle();
            });
        });
    }

    private void veritabaniOzetiniGuncelle() {
        executor.execute(() -> {
            List<TemizlikOnerisi> bekleyenler = dao.bekleyenOnerileriGetir();
            runOnUiThread(() ->
                    binding.txtVeritabaniOzeti.setText("Veritabanında bekleyen öneri: " + bekleyenler.size()));
        });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        executor.shutdown();
    }
}