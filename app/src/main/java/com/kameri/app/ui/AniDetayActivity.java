package com.kameri.app.ui;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.util.Log;
import android.view.View;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

import com.bumptech.glide.Glide;
import com.google.android.material.chip.Chip;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.kameri.app.R;
import com.kameri.app.data.Ani;
import com.kameri.app.data.AniDao;
import com.kameri.app.data.AppDatabase;
import com.kameri.app.databinding.ActivityAniDetayBinding;
import com.kameri.app.util.AniPaylasici;
import com.kameri.app.util.AppExecutors;
import com.kameri.app.util.FotoDosyalari;
import com.kameri.app.util.HavaServisi;

import java.io.File;
import java.text.DateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.Map;

/**
 * T16 - Anı detay ekranı (Baran Alihan Değer).
 *
 * CRUD'un R (tek anıyı oku), U (duygu/not güncelle) ve D (sil) kısımları.
 * Galeriden açmak için: AniDetayActivity.ac(context, ani.id)
 */
public class AniDetayActivity extends AppCompatActivity {

    private static final String TAG = "AniDetayActivity";
    private static final String EKSTRA_ANI_ID = "ani_id";

    /** Ö3: bugünkü hava bir kez çekilsin diye. */
    private boolean bugunkuHavaIstendi;

    private ActivityAniDetayBinding binding;
    private AniDao aniDao;

    /** Veritabanından okunan anı. Yüklenene kadar null. */
    @Nullable
    private Ani mevcutAni;

    /** Başka ekranlardan (ör. galeri) bu ekranı açmak için kısayol. */
    public static void ac(@NonNull Context context, long aniId) {
        Intent intent = new Intent(context, AniDetayActivity.class);
        intent.putExtra(EKSTRA_ANI_ID, aniId);
        context.startActivity(intent);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.enableEdgeToEdge(getWindow());

        binding = ActivityAniDetayBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        binding.geriDon.setOnClickListener(v -> finish());
        binding.btnBugun.setOnClickListener(v -> {
            Ani ani = mevcutAni;
            if (ani == null) return;
            Intent onizleme = new Intent(this, AiBugunkuHalActivity.class);
            onizleme.putExtra(AiBugunkuHalActivity.FOTO, ani.fotoYolu);
            onizleme.putExtra(AiBugunkuHalActivity.KONUM, KonumEtiketi.sehir(ani.konumAdi));
            startActivity(onizleme);
        });

        ViewCompat.setOnApplyWindowInsetsListener(binding.getRoot(), (v, insets) -> {
            Insets bosluk = insets.getInsets(WindowInsetsCompat.Type.systemBars()
                    | WindowInsetsCompat.Type.ime());
            v.setPadding(bosluk.left, bosluk.top, bosluk.right, bosluk.bottom);
            return insets;
        });

        long aniId = getIntent().getLongExtra(EKSTRA_ANI_ID, -1);
        if (aniId == -1) {
            finish();
            return;
        }
        aniDao = AppDatabase.getInstance(this).aniDao();

        binding.btnGuncelle.setOnClickListener(v -> guncelle());
        binding.btnSil.setOnClickListener(v -> silmeyiOnayla());
        binding.btnPaylas.setOnClickListener(v -> paylasmayiOnayla());

        // Ekran döndürüldüyse kullanıcının yaptığı değişiklikler (seçili çip, yazılan not)
        // Android tarafından zaten geri yükleniyor; o yüzden formu sadece ilk açılışta dolduruyoruz.
        boolean formuDoldur = savedInstanceState == null;
        aniyiYukle(aniId, formuDoldur);
        aniDao.detayiIzle(aniId).observe(this, ani -> {
            if (ani != null) {
                RenkGosterimi.yaz(binding.renkBilgisi, ani.baskinRenkHex, ani.renkKategorisi);
            }
        });
    }

    // ---------- R: Oku ----------

    private void aniyiYukle(long aniId, boolean formuDoldur) {
        AppExecutors.runInBackground(() -> {
            Ani ani = aniDao.idIleGetir(aniId);
            AppExecutors.runOnMain(() -> {
                if (isDestroyed()) {
                    return;
                }
                if (ani == null) {
                    Toast.makeText(this, R.string.ani_detay_bulunamadi, Toast.LENGTH_SHORT).show();
                    finish();
                    return;
                }
                mevcutAni = ani;
                ekranaYaz(ani, formuDoldur);
            });
        });
    }

    private void ekranaYaz(@NonNull Ani ani, boolean formuDoldur) {
        if (ani.fotoYolu != null) {
            Glide.with(this).load(new File(ani.fotoYolu)).centerCrop().into(binding.imgFoto);
        }

        DateFormat bicim = DateFormat.getDateTimeInstance(
                DateFormat.LONG, DateFormat.SHORT, Locale.forLanguageTag("tr"));
        binding.txtTarih.setText(bicim.format(new Date(ani.olusturmaTarihi)));

        boolean konumVar = ani.konumAdi != null && !ani.konumAdi.isEmpty();
        binding.txtKonumAdi.setVisibility(konumVar ? View.VISIBLE : View.GONE);
        if (konumVar) {
            binding.txtKonumAdi.setText(ani.konumAdi);
        }

        havaKartiniGoster(ani);

        if (formuDoldur) {
            duyguyuSec(ani.duyguEtiketi);
            binding.etNot.setText(ani.notMetni);
        }

        binding.btnBugun.setEnabled(true);
        binding.btnGuncelle.setEnabled(true);
        binding.btnSil.setEnabled(true);
        binding.btnPaylas.setEnabled(true);
    }

    /** Ö3: konumu olan anıda "o gün" havasını yazar, "bugün" havasını aynı yerden çeker. */
    private void havaKartiniGoster(@NonNull Ani ani) {
        if (ani.enlem == null || ani.boylam == null) {
            binding.kartHava.setVisibility(View.GONE);
            return;
        }
        binding.kartHava.setVisibility(View.VISIBLE);
        if (ani.cekildigiHava != null) {
            binding.txtHavaOGun.setText(ani.cekildigiHava);
        } else {
            binding.txtHavaOGun.setText(R.string.hava_kayit_yok);
        }

        // Güncelle'den sonra ekran yeniden yazılınca bugünkü havayı tekrar çekme
        if (bugunkuHavaIstendi) {
            return;
        }
        bugunkuHavaIstendi = true;
        double enlem = ani.enlem;
        double boylam = ani.boylam;
        AppExecutors.runInBackground(() -> {
            String bugun = HavaServisi.anlikHava(enlem, boylam);
            AppExecutors.runOnMain(() -> {
                if (isDestroyed()) {
                    return;
                }
                if (bugun != null) {
                    binding.txtHavaBugun.setText(bugun);
                } else {
                    binding.txtHavaBugun.setText(R.string.hava_alinamadi);
                }
            });
        });
    }

    /** Kayıtlı duygu metnine sahip çipi işaretler (ör. "Mutlu"). */
    private void duyguyuSec(@Nullable String duygu) {
        binding.grupDuygu.clearCheck();
        if (duygu == null) {
            return;
        }
        for (int i = 0; i < binding.grupDuygu.getChildCount(); i++) {
            Chip chip = (Chip) binding.grupDuygu.getChildAt(i);
            if (duygu.contentEquals(chip.getText())) {
                chip.setChecked(true);
                return;
            }
        }
    }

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

    // ---------- U: Güncelle ----------

    private void guncelle() {
        Ani ani = mevcutAni;
        if (ani == null) {
            return;
        }
        butonlariKilitle(true);
        ani.duyguEtiketi = secilenDuygu();
        ani.notMetni = girilenNot();

        Context uygulama = getApplicationContext();
        AppExecutors.runInBackground(() -> {
            try {
                // Renk ve konum gibi sonradan gelen alanları eski değerlerle ezme.
                if (aniDao.notVeDuyguYaz(ani.id, ani.notMetni, ani.duyguEtiketi) != 1) {
                    throw new IllegalStateException("Anı bulunamadı");
                }
                AppExecutors.runOnMain(() -> {
                    Toast.makeText(uygulama, R.string.ani_detay_guncellendi, Toast.LENGTH_SHORT).show();
                    if (!isDestroyed()) {
                        finish();
                    }
                });
            } catch (Exception e) {
                Log.e(TAG, "Anı güncellenemedi", e);
                hataGoster(uygulama);
            }
        });
    }

    // ---------- D: Sil ----------

    private void silmeyiOnayla() {
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.ani_detay_sil_baslik)
                .setMessage(R.string.ani_detay_sil_mesaj)
                .setNegativeButton(R.string.ani_detay_vazgec, null)
                .setPositiveButton(R.string.ani_detay_sil_onay, (dialog, hangi) -> sil())
                .show();
    }

    private void sil() {
        Ani ani = mevcutAni;
        if (ani == null) {
            return;
        }
        butonlariKilitle(true);

        Context uygulama = getApplicationContext();
        AppExecutors.runInBackground(() -> {
            try {
                // Albüm bağlantıları (album_anilari) ForeignKey CASCADE ile kendiliğinden silinir
                aniDao.sil(ani);
                FotoDosyalari.aniFotografiniSil(uygulama, ani.fotoYolu);
                AppExecutors.runOnMain(() -> {
                    Toast.makeText(uygulama, R.string.ani_detay_silindi, Toast.LENGTH_SHORT).show();
                    if (!isDestroyed()) {
                        finish();
                    }
                });
            } catch (Exception e) {
                Log.e(TAG, "Anı silinemedi", e);
                hataGoster(uygulama);
            }
        });
    }

    // ---------- Yardımcılar ----------

    private void hataGoster(@NonNull Context uygulama) {
        AppExecutors.runOnMain(() -> {
            Toast.makeText(uygulama, R.string.ani_detay_hata, Toast.LENGTH_SHORT).show();
            if (!isDestroyed()) {
                butonlariKilitle(false);
            }
        });
    }

    /** İşlem sürerken iki kez basılmasın diye butonları kapatır. */
    private void butonlariKilitle(boolean kilitli) {
        binding.btnBugun.setEnabled(!kilitli && mevcutAni != null);
        binding.btnGuncelle.setEnabled(!kilitli);
        binding.btnSil.setEnabled(!kilitli);
        binding.btnPaylas.setEnabled(!kilitli);
    }

    // ---------- T21: Akışa paylaş ----------

    private void paylasmayiOnayla() {
        if (mevcutAni == null) {
            return;
        }
        // Giriş ekranı Kenan'ın Akış sekmesinde; giriş yapılmadıysa oraya yönlendir
        if (FirebaseAuth.getInstance().getCurrentUser() == null) {
            Toast.makeText(this, R.string.paylasim_giris_gerekli, Toast.LENGTH_LONG).show();
            return;
        }
        // Not ve konum varsayılan olarak işaretli; kullanıcı istemediğinin tikini kaldırır
        String[] secenekler = {
                getString(R.string.paylasim_not_ekle),
                getString(R.string.paylasim_konum_ekle)
        };
        boolean[] secili = {true, true};

        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.paylasim_onay_baslik)
                .setMultiChoiceItems(secenekler, secili, (d, hangisi, isaretli) -> secili[hangisi] = isaretli)
                .setNegativeButton(R.string.ani_detay_vazgec, null)
                .setPositiveButton(R.string.paylasim_onay, (d, w) -> paylas(secili[0], secili[1]))
                .show();
    }

    private void paylas(boolean notuEkle, boolean konumuEkle) {
        FirebaseUser kullanici = FirebaseAuth.getInstance().getCurrentUser();
        if (kullanici == null || mevcutAni == null) {
            return;
        }
        butonlariKilitle(true);
        binding.btnPaylas.setText(R.string.paylasim_gonderiliyor);

        Context uygulama = getApplicationContext();
        FirebaseFirestore db = FirebaseFirestore.getInstance();
        Ani ani = mevcutAni;
        String uid = kullanici.getUid();
        String varsayilanAd = kullanici.getEmail() != null
                ? kullanici.getEmail().split("@")[0] : "Kullanıcı";

        // Akışta görünecek adı Kenan'ın profil ekranındaki "users/{uid}.ad" alanından al
        db.collection("users").document(uid).get().addOnCompleteListener(gorev -> {
            String ad = varsayilanAd;
            if (gorev.isSuccessful() && gorev.getResult() != null) {
                String kayitliAd = gorev.getResult().getString("ad");
                if (kayitliAd != null && !kayitliAd.isEmpty()) {
                    ad = kayitliAd;
                }
            }
            String yazarAd = ad;
            // Fotoğrafı küçültüp Base64'e çevirmek ağır iş, arka planda yap
            AppExecutors.runInBackground(() -> {
                Map<String, Object> paylasim = AniPaylasici.paylasimHazirla(ani, uid, yazarAd, notuEkle, konumuEkle);
                AppExecutors.runOnMain(() -> {
                    if (paylasim == null) {
                        paylasimBitti(uygulama, false);
                        return;
                    }
                    db.collection(AniPaylasici.KOLEKSIYON).add(paylasim)
                            .addOnSuccessListener(ref -> paylasimBitti(uygulama, true))
                            .addOnFailureListener(e -> {
                                Log.e(TAG, "Paylaşım gönderilemedi", e);
                                paylasimBitti(uygulama, false);
                            });
                });
            });
        });
    }

    private void paylasimBitti(@NonNull Context uygulama, boolean basarili) {
        Toast.makeText(uygulama, basarili ? R.string.paylasim_basarili : R.string.paylasim_hata,
                Toast.LENGTH_SHORT).show();
        if (!isDestroyed()) {
            binding.btnPaylas.setText(R.string.paylasim_buton);
            butonlariKilitle(false);
        }
    }
}
