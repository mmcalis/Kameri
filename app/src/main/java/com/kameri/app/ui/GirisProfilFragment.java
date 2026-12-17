package com.kameri.app.ui;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Base64;
import android.view.View;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.SetOptions;
import com.kameri.app.R;
import com.kameri.app.databinding.FragmentGirisProfilBinding;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Kameri - Giris, Kayit ve Profil (fotograf, ad, biyografi, sifre sifirlama) yonetim ekrani.
 */
public class GirisProfilFragment extends Fragment {

    private FragmentGirisProfilBinding binding;
    private FirebaseAuth auth;
    private FirebaseFirestore db;

    private final ActivityResultLauncher<String> profilFotoSecici =
            registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
                if (uri != null) {
                    profilFotosuGuncelle(uri);
                }
            });

    public GirisProfilFragment() {
        super(R.layout.fragment_giris_profil);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        binding = FragmentGirisProfilBinding.bind(view);
        auth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        binding.btnGirisYap.setOnClickListener(v -> girisYap());
        binding.btnKayitOl.setOnClickListener(v -> kayitOl());
        binding.btnAdGuncelle.setOnClickListener(v -> profiliKaydet());
        binding.btnFotoDegistir.setOnClickListener(v -> profilFotoSecici.launch("image/*"));
        binding.profilFotoKutusu.setOnClickListener(v -> profilFotoSecici.launch("image/*"));
        binding.btnSifreSifirla.setOnClickListener(v -> sifreSifirlaGonder());
        binding.btnCikisYap.setOnClickListener(v -> {
            auth.signOut();
            durumGoster("Çıkış yapıldı.");
            ekraniGuncelle();
        });

        ekraniGuncelle();
    }

    private void ekraniGuncelle() {
        if (binding == null) return;
        FirebaseUser kullanici = auth.getCurrentUser();
        if (kullanici == null) {
            binding.girisAlani.setVisibility(View.VISIBLE);
            binding.profilAlani.setVisibility(View.GONE);
        } else {
            binding.girisAlani.setVisibility(View.GONE);
            binding.profilAlani.setVisibility(View.VISIBLE);
            binding.tvProfilEposta.setText(kullanici.getEmail() != null ? kullanici.getEmail() : "");
            kullaniciBilgisiniYukle(kullanici);
        }
    }

    private void kullaniciBilgisiniYukle(FirebaseUser kullanici) {
        db.collection("users").document(kullanici.getUid()).get()
                .addOnSuccessListener(doc -> {
                    if (binding == null) return;
                    String ad = doc.getString("ad");
                    if (TextUtils.isEmpty(ad)) {
                        ad = kullanici.getEmail() != null ? kullanici.getEmail().split("@")[0] : "Kullanıcı";
                    }
                    binding.tvProfilAd.setText(ad);
                    binding.tvProfilHarf.setText(ad.substring(0, 1).toUpperCase(Locale.ROOT));
                    binding.etYeniAd.setText(ad);

                    String biyo = doc.getString("biyografi");
                    binding.etBiyografi.setText(biyo != null ? biyo : "");

                    String fotoBase64 = doc.getString("profilFotoBase64");
                    profilFotosuGoster(fotoBase64);
                })
                .addOnFailureListener(e -> {
                    if (binding == null) return;
                    String varsayilan = kullanici.getEmail() != null ? kullanici.getEmail().split("@")[0] : "Kullanıcı";
                    binding.tvProfilAd.setText(varsayilan);
                    binding.tvProfilHarf.setText(varsayilan.substring(0, 1).toUpperCase(Locale.ROOT));
                });
    }

    private void profilFotosuGoster(String base64) {
        if (binding == null) return;
        if (!TextUtils.isEmpty(base64)) {
            try {
                byte[] bytes = Base64.decode(base64, Base64.DEFAULT);
                Bitmap bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.length);
                if (bmp != null) {
                    binding.ivProfilFoto.setImageBitmap(bmp);
                    binding.ivProfilFoto.setVisibility(View.VISIBLE);
                    binding.tvProfilHarf.setVisibility(View.GONE);
                    return;
                }
            } catch (Exception ignored) {
            }
        }
        binding.ivProfilFoto.setVisibility(View.GONE);
        binding.tvProfilHarf.setVisibility(View.VISIBLE);
    }

    private void profilFotosuGuncelle(Uri uri) {
        FirebaseUser kullanici = auth.getCurrentUser();
        if (kullanici == null) return;

        String base64 = profilFotoBase64Cevir(uri);
        if (TextUtils.isEmpty(base64)) {
            durumGoster("Fotoğraf işlenemedi.");
            return;
        }

        yukleniyorAyarla(true);
        Map<String, Object> veri = new HashMap<>();
        veri.put("profilFotoBase64", base64);
        db.collection("users").document(kullanici.getUid())
                .set(veri, SetOptions.merge())
                .addOnSuccessListener(unused -> {
                    yukleniyorAyarla(false);
                    profilFotosuGoster(base64);
                    Toast.makeText(requireContext(), "Profil fotoğrafı güncellendi.", Toast.LENGTH_SHORT).show();
                })
                .addOnFailureListener(e -> {
                    yukleniyorAyarla(false);
                    durumGoster("Fotoğraf kaydetme hatası: " + e.getLocalizedMessage());
                });
    }

    private String profilFotoBase64Cevir(Uri uri) {
        try (InputStream is = requireContext().getContentResolver().openInputStream(uri)) {
            if (is == null) return null;
            Bitmap orijinal = BitmapFactory.decodeStream(is);
            if (orijinal == null) return null;

            int maksKenar = 256;
            int w = orijinal.getWidth();
            int h = orijinal.getHeight();
            Bitmap kucuk = orijinal;
            if (w > maksKenar || h > maksKenar) {
                float oran = Math.min((float) maksKenar / w, (float) maksKenar / h);
                kucuk = Bitmap.createScaledBitmap(orijinal, Math.round(w * oran), Math.round(h * oran), true);
                orijinal.recycle();
            }

            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            kucuk.compress(Bitmap.CompressFormat.JPEG, 75, baos);
            kucuk.recycle();
            return Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP);
        } catch (Exception e) {
            return null;
        }
    }

    private void girisYap() {
        String eposta = metinAl(binding.etEposta.getText());
        String sifre = metinAl(binding.etSifre.getText());

        if (TextUtils.isEmpty(eposta) || TextUtils.isEmpty(sifre)) {
            durumGoster("E-posta ve şifre boş bırakılamaz.");
            return;
        }

        yukleniyorAyarla(true);
        auth.signInWithEmailAndPassword(eposta, sifre)
                .addOnSuccessListener(sonuc -> {
                    yukleniyorAyarla(false);
                    durumGoster("Giriş başarılı.");
                    ekraniGuncelle();
                })
                .addOnFailureListener(e -> {
                    yukleniyorAyarla(false);
                    durumGoster("Giriş başarısız: " + e.getLocalizedMessage());
                });
    }

    private void kayitOl() {
        String ad = metinAl(binding.etAdSoyad.getText());
        String eposta = metinAl(binding.etEposta.getText());
        String sifre = metinAl(binding.etSifre.getText());

        if (TextUtils.isEmpty(eposta) || sifre.length() < 6) {
            durumGoster("Geçerli bir e-posta ve en az 6 karakterli şifre girin.");
            return;
        }
        if (TextUtils.isEmpty(ad)) {
            ad = eposta.split("@")[0];
        }

        String finalAd = ad;
        yukleniyorAyarla(true);
        auth.createUserWithEmailAndPassword(eposta, sifre)
                .addOnSuccessListener(sonuc -> {
                    FirebaseUser kullanici = sonuc.getUser();
                    if (kullanici != null) {
                        Map<String, Object> veri = new HashMap<>();
                        veri.put("ad", finalAd);
                        veri.put("biyografi", "");
                        veri.put("profilFotoBase64", "");
                        db.collection("users").document(kullanici.getUid())
                                .set(veri, SetOptions.merge())
                                .addOnCompleteListener(t -> {
                                    yukleniyorAyarla(false);
                                    if (t.isSuccessful()) {
                                        durumGoster("Hesap oluşturuldu.");
                                    } else {
                                        String hata = t.getException() != null
                                                ? t.getException().getLocalizedMessage()
                                                : "Bilinmeyen hata";
                                        durumGoster("Hesap açıldı ancak profil kaydedilemedi: " + hata);
                                    }
                                    ekraniGuncelle();
                                });
                    } else {
                        yukleniyorAyarla(false);
                        ekraniGuncelle();
                    }
                })
                .addOnFailureListener(e -> {
                    yukleniyorAyarla(false);
                    durumGoster("Kayıt başarısız: " + e.getLocalizedMessage());
                });
    }

    private void profiliKaydet() {
        FirebaseUser kullanici = auth.getCurrentUser();
        if (kullanici == null) return;

        String yeniAd = metinAl(binding.etYeniAd.getText());
        String biyografi = metinAl(binding.etBiyografi.getText());
        if (TextUtils.isEmpty(yeniAd)) {
            durumGoster("Ad boş bırakılamaz.");
            return;
        }

        yukleniyorAyarla(true);
        Map<String, Object> veri = new HashMap<>();
        veri.put("ad", yeniAd);
        veri.put("biyografi", biyografi);
        db.collection("users").document(kullanici.getUid())
                .set(veri, SetOptions.merge())
                .addOnSuccessListener(unused -> {
                    yukleniyorAyarla(false);
                    if (binding != null) {
                        binding.tvProfilAd.setText(yeniAd);
                        binding.tvProfilHarf.setText(yeniAd.substring(0, 1).toUpperCase(Locale.ROOT));
                    }
                    Toast.makeText(requireContext(), "Profil güncellendi.", Toast.LENGTH_SHORT).show();
                })
                .addOnFailureListener(e -> {
                    yukleniyorAyarla(false);
                    durumGoster("Güncelleme hatası: " + e.getLocalizedMessage());
                });
    }

    private void sifreSifirlaGonder() {
        FirebaseUser kullanici = auth.getCurrentUser();
        if (kullanici == null || TextUtils.isEmpty(kullanici.getEmail())) return;

        yukleniyorAyarla(true);
        auth.sendPasswordResetEmail(kullanici.getEmail())
                .addOnSuccessListener(unused -> {
                    yukleniyorAyarla(false);
                    Toast.makeText(requireContext(), "Şifre sıfırlama bağlantısı e-postana gönderildi.", Toast.LENGTH_LONG).show();
                })
                .addOnFailureListener(e -> {
                    yukleniyorAyarla(false);
                    durumGoster("Hata: " + e.getLocalizedMessage());
                });
    }

    private void yukleniyorAyarla(boolean aktif) {
        if (binding == null) return;
        binding.yukleniyor.setVisibility(aktif ? View.VISIBLE : View.GONE);
        binding.btnGirisYap.setEnabled(!aktif);
        binding.btnKayitOl.setEnabled(!aktif);
        binding.btnAdGuncelle.setEnabled(!aktif);
        binding.btnFotoDegistir.setEnabled(!aktif);
        binding.btnSifreSifirla.setEnabled(!aktif);
    }

    private void durumGoster(String mesaj) {
        if (binding == null) return;
        binding.tvDurumMesaji.setText(mesaj);
        binding.tvDurumMesaji.setVisibility(View.VISIBLE);
    }

    private String metinAl(CharSequence cs) {
        return cs != null ? cs.toString().trim() : "";
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}