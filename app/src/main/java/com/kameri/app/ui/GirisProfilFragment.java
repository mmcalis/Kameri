package com.kameri.app.ui;

import android.app.AlertDialog;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Bundle;
import android.text.InputType;
import android.text.TextUtils;
import android.util.Base64;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.fragment.NavHostFragment;

import com.google.android.material.button.MaterialButton;
import com.google.firebase.auth.AuthCredential;
import com.google.firebase.auth.EmailAuthProvider;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.SetOptions;
import com.kameri.app.R;
import com.kameri.app.databinding.FragmentGirisProfilBinding;
import com.kameri.app.util.KayitliHesapYoneticisi;
import com.kameri.app.util.TakipServisi;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Kameri - Giriş Ekranı (oturum kapalıyken) ve Detaylı Profil / Hesap Ayarları (oturum açıkken).
 * Kayıt ekranı ayrı olarak KayitFragment içinde tutulur.
 */
public class GirisProfilFragment extends Fragment {

    private FragmentGirisProfilBinding binding;
    private FirebaseAuth auth;
    private FirebaseFirestore db;
    private String mevcutKullaniciAdi = "";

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

        // Giriş ekranı butonları
        binding.btnGirisYap.setOnClickListener(v -> girisYap());
        binding.btnSifremiUnuttum.setOnClickListener(v -> girisEkranindanSifreSifirla());
        binding.btnKayitEkraninaGit.setOnClickListener(v ->
                NavHostFragment.findNavController(this).navigate(R.id.giristen_kayita));

        // Profil ve hesap ayarları butonları
        binding.btnAdGuncelle.setOnClickListener(v -> profiliKaydet());
        binding.btnFotoDegistir.setOnClickListener(v -> profilFotoSecici.launch("image/*"));
        binding.profilFotoKutusu.setOnClickListener(v -> profilFotoSecici.launch("image/*"));
        binding.btnSifreDegistir.setOnClickListener(v -> sifreDegistirDiyalogAc());
        binding.btnEpostaDogrula.setOnClickListener(v -> epostaDogrulamaGonder());
        binding.btnSifreSifirla.setOnClickListener(v -> sifreSifirlaGonder());
        binding.btnHesapDegistir.setOnClickListener(v -> hesapDegistirDiyalogAc());
        binding.btnCikisYap.setOnClickListener(v -> {
            auth.signOut();
            binding.etSifre.setText("");
            durumGoster("Çıkış yapıldı.");
            ekraniGuncelle();
        });

        ekraniGuncelle();
    }

    @Override
    public void onResume() {
        super.onResume();
        ekraniGuncelle();
    }

    private void ekraniGuncelle() {
        if (binding == null) return;
        FirebaseUser kullanici = auth.getCurrentUser();
        if (kullanici == null) {
            binding.girisAlani.setVisibility(View.VISIBLE);
            binding.profilAlani.setVisibility(View.GONE);
            kayitliHesaplariGoster();
        } else {
            binding.girisAlani.setVisibility(View.GONE);
            binding.profilAlani.setVisibility(View.VISIBLE);
            binding.tvProfilEposta.setText(kullanici.getEmail() != null ? kullanici.getEmail() : "");
            boolean dogrulandi = kullanici.isEmailVerified();
            binding.tvEpostaDurum.setText(dogrulandi ? "E-posta doğrulandı" : "E-posta doğrulanmadı");
            binding.btnEpostaDogrula.setVisibility(dogrulandi ? View.GONE : View.VISIBLE);
            kullaniciBilgisiniYukle(kullanici);
            takipSayilariniGoster(kullanici.getUid());
        }
    }

    /** Takip sistemi: "3 takipçi · 5 takip" satırı. */
    private void takipSayilariniGoster(String uid) {
        binding.tvTakipSayilari.setText(R.string.takip_sayilari_bos);
        TakipServisi.sayilariGetir(uid, (takipci, takipEdilen) -> {
            if (binding == null) return;
            binding.tvTakipSayilari.setText(
                    getString(R.string.takip_sayilari, (int) takipci, (int) takipEdilen));
        });
    }

    private void kayitliHesaplariGoster() {
        if (binding == null) return;
        List<KayitliHesapYoneticisi.HesapBilgisi> hesaplar = KayitliHesapYoneticisi.hesaplariGetir(requireContext());
        binding.kayitliHesaplarListesi.removeAllViews();

        if (hesaplar.isEmpty()) {
            binding.kayitliHesaplarKarti.setVisibility(View.GONE);
            return;
        }

        binding.kayitliHesaplarKarti.setVisibility(View.VISIBLE);
        for (KayitliHesapYoneticisi.HesapBilgisi h : hesaplar) {
            MaterialButton btn = new MaterialButton(requireContext(), null,
                    com.google.android.material.R.attr.materialButtonOutlinedStyle);
            btn.setText(h.gorunenEtiket() + " (" + h.eposta + ")");
            btn.setAllCaps(false);
            btn.setOnClickListener(v -> {
                binding.etEposta.setText(h.eposta);
                binding.etSifre.setText("");
                binding.etSifre.requestFocus();
                Toast.makeText(requireContext(), h.eposta + " seçildi, şifreni girip giriş yapabilirsin.", Toast.LENGTH_SHORT).show();
            });
            binding.kayitliHesaplarListesi.addView(btn);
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
                    String kullaniciAdi = doc.getString("kullaniciAdi");
                    mevcutKullaniciAdi = kullaniciAdi != null ? kullaniciAdi.trim() : "";

                    binding.tvProfilAd.setText(ad);
                    binding.tvProfilKullaniciAdi.setText(
                            TextUtils.isEmpty(mevcutKullaniciAdi)
                                    ? "Kullanıcı adı seçilmedi"
                                    : "@" + mevcutKullaniciAdi
                    );
                    binding.tvProfilHarf.setText(ad.substring(0, 1).toUpperCase(Locale.ROOT));
                    binding.etYeniAd.setText(ad);
                    binding.etKullaniciAdi.setText(mevcutKullaniciAdi);

                    String biyo = doc.getString("biyografi");
                    binding.etBiyografi.setText(biyo != null ? biyo : "");

                    Boolean gizli = doc.getBoolean("gizliHesap");
                    binding.swGizliHesap.setChecked(Boolean.TRUE.equals(gizli));

                    String fotoBase64 = doc.getString("profilFotoBase64");
                    profilFotosuGoster(fotoBase64);

                    if (!TextUtils.isEmpty(kullanici.getEmail())) {
                        KayitliHesapYoneticisi.hesapKaydet(
                                requireContext(), kullanici.getUid(), kullanici.getEmail(), ad, mevcutKullaniciAdi);
                    }
                })
                .addOnFailureListener(e -> {
                    if (binding == null) return;
                    String varsayilan = kullanici.getEmail() != null ? kullanici.getEmail().split("@")[0] : "Kullanıcı";
                    binding.tvProfilAd.setText(varsayilan);
                    binding.tvProfilKullaniciAdi.setText("Kullanıcı adı seçilmedi");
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
                    binding.etSifre.setText("");
                    durumGoster("Giriş başarılı.");
                    ekraniGuncelle();
                })
                .addOnFailureListener(e -> {
                    yukleniyorAyarla(false);
                    durumGoster("Giriş başarısız: " + e.getLocalizedMessage());
                });
    }

    private void girisEkranindanSifreSifirla() {
        String eposta = metinAl(binding.etEposta.getText());
        if (TextUtils.isEmpty(eposta) || !eposta.contains("@")) {
            durumGoster("Şifre sıfırlamak için önce e-posta adresini yaz.");
            return;
        }
        yukleniyorAyarla(true);
        auth.sendPasswordResetEmail(eposta)
                .addOnSuccessListener(unused -> {
                    yukleniyorAyarla(false);
                    Toast.makeText(requireContext(), "Şifre sıfırlama bağlantısı gönderildi.", Toast.LENGTH_LONG).show();
                })
                .addOnFailureListener(e -> {
                    yukleniyorAyarla(false);
                    durumGoster("Hata: " + e.getLocalizedMessage());
                });
    }

    private void profiliKaydet() {
        FirebaseUser kullanici = auth.getCurrentUser();
        if (kullanici == null) return;

        String yeniAd = metinAl(binding.etYeniAd.getText());
        String yeniKullaniciAdi = kullaniciAdiTemizle(metinAl(binding.etKullaniciAdi.getText()));
        String biyografi = metinAl(binding.etBiyografi.getText());
        boolean gizliHesap = binding.swGizliHesap.isChecked();

        if (TextUtils.isEmpty(yeniAd)) {
            durumGoster("Görünen ad boş bırakılamaz.");
            return;
        }
        if (yeniKullaniciAdi.length() < 3 || !yeniKullaniciAdi.matches("^[a-z0-9._]{3,20}$")) {
            durumGoster("Kullanıcı adı 3–20 karakter olmalı ve yalnızca küçük harf, rakam, nokta veya alt çizgi içermelidir.");
            return;
        }

        yukleniyorAyarla(true);
        if (yeniKullaniciAdi.equals(mevcutKullaniciAdi)) {
            profiliVeritabaninaYaz(kullanici, yeniAd, yeniKullaniciAdi, biyografi, gizliHesap);
            return;
        }

        db.collection("users")
                .whereEqualTo("kullaniciAdi", yeniKullaniciAdi)
                .get()
                .addOnSuccessListener(snapshot -> {
                    if (binding == null) return;
                    for (DocumentSnapshot doc : snapshot.getDocuments()) {
                        if (!doc.getId().equals(kullanici.getUid())) {
                            yukleniyorAyarla(false);
                            durumGoster("@" + yeniKullaniciAdi + " kullanıcı adı başka bir kullanıcı tarafından alınmış.");
                            return;
                        }
                    }
                    profiliVeritabaninaYaz(kullanici, yeniAd, yeniKullaniciAdi, biyografi, gizliHesap);
                })
                .addOnFailureListener(e -> {
                    yukleniyorAyarla(false);
                    durumGoster("Kullanıcı adı kontrol hatası: " + e.getLocalizedMessage());
                });
    }

    private void profiliVeritabaninaYaz(FirebaseUser kullanici, String yeniAd, String yeniKullaniciAdi,
                                        String biyografi, boolean gizliHesap) {
        Map<String, Object> veri = new HashMap<>();
        veri.put("ad", yeniAd);
        veri.put("kullaniciAdi", yeniKullaniciAdi);
        veri.put("biyografi", biyografi);
        veri.put("gizliHesap", gizliHesap);

        db.collection("users").document(kullanici.getUid())
                .set(veri, SetOptions.merge())
                .addOnSuccessListener(unused -> {
                    yukleniyorAyarla(false);
                    mevcutKullaniciAdi = yeniKullaniciAdi;
                    if (binding != null) {
                        binding.tvProfilAd.setText(yeniAd);
                        binding.tvProfilKullaniciAdi.setText("@" + yeniKullaniciAdi);
                        binding.tvProfilHarf.setText(yeniAd.substring(0, 1).toUpperCase(Locale.ROOT));
                    }
                    if (!TextUtils.isEmpty(kullanici.getEmail())) {
                        KayitliHesapYoneticisi.hesapKaydet(
                                requireContext(), kullanici.getUid(), kullanici.getEmail(), yeniAd, yeniKullaniciAdi);
                    }
                    Toast.makeText(requireContext(), "Profil ve hesap ayarları kaydedildi.", Toast.LENGTH_SHORT).show();
                })
                .addOnFailureListener(e -> {
                    yukleniyorAyarla(false);
                    durumGoster("Güncelleme hatası: " + e.getLocalizedMessage());
                });
    }

    private void sifreDegistirDiyalogAc() {
        FirebaseUser kullanici = auth.getCurrentUser();
        if (kullanici == null || TextUtils.isEmpty(kullanici.getEmail())) return;

        LinearLayout layout = new LinearLayout(requireContext());
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(48, 24, 48, 8);

        EditText etMevcut = new EditText(requireContext());
        etMevcut.setHint("Mevcut şifreniz");
        etMevcut.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        layout.addView(etMevcut);

        EditText etYeni = new EditText(requireContext());
        etYeni.setHint("Yeni şifre (en az 6 karakter)");
        etYeni.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        layout.addView(etYeni);

        new AlertDialog.Builder(requireContext())
                .setTitle("Şifre Değiştir")
                .setView(layout)
                .setPositiveButton("Güncelle", (d, w) -> {
                    String mevcutSifre = metinAl(etMevcut.getText());
                    String yeniSifre = metinAl(etYeni.getText());
                    if (TextUtils.isEmpty(mevcutSifre) || yeniSifre.length() < 6) {
                        Toast.makeText(requireContext(), "Mevcut şifreyi ve en az 6 karakterli yeni şifreyi girin.", Toast.LENGTH_LONG).show();
                        return;
                    }
                    yukleniyorAyarla(true);
                    AuthCredential cred = EmailAuthProvider.getCredential(kullanici.getEmail(), mevcutSifre);
                    kullanici.reauthenticate(cred)
                            .addOnSuccessListener(unused -> kullanici.updatePassword(yeniSifre)
                                    .addOnSuccessListener(u2 -> {
                                        yukleniyorAyarla(false);
                                        Toast.makeText(requireContext(), "Şifreniz başarıyla güncellendi.", Toast.LENGTH_LONG).show();
                                    })
                                    .addOnFailureListener(e -> {
                                        yukleniyorAyarla(false);
                                        durumGoster("Şifre güncellenemedi: " + e.getLocalizedMessage());
                                    }))
                            .addOnFailureListener(e -> {
                                yukleniyorAyarla(false);
                                durumGoster("Mevcut şifre doğrulanamadı: " + e.getLocalizedMessage());
                            });
                })
                .setNegativeButton("Vazgeç", null)
                .show();
    }

    private void epostaDogrulamaGonder() {
        FirebaseUser kullanici = auth.getCurrentUser();
        if (kullanici == null) return;
        yukleniyorAyarla(true);
        kullanici.sendEmailVerification()
                .addOnSuccessListener(unused -> {
                    yukleniyorAyarla(false);
                    Toast.makeText(requireContext(), "Doğrulama bağlantısı e-postana gönderildi.", Toast.LENGTH_LONG).show();
                })
                .addOnFailureListener(e -> {
                    yukleniyorAyarla(false);
                    durumGoster("Hata: " + e.getLocalizedMessage());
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

    private void hesapDegistirDiyalogAc() {
        FirebaseUser aktif = auth.getCurrentUser();
        String aktifEposta = aktif != null && aktif.getEmail() != null ? aktif.getEmail() : "";
        List<KayitliHesapYoneticisi.HesapBilgisi> hesaplar = KayitliHesapYoneticisi.hesaplariGetir(requireContext());

        String[] secenekler = new String[hesaplar.size() + 1];
        for (int i = 0; i < hesaplar.size(); i++) {
            KayitliHesapYoneticisi.HesapBilgisi h = hesaplar.get(i);
            String aktifIsaret = h.eposta.equalsIgnoreCase(aktifEposta) ? " (Aktif)" : "";
            secenekler[i] = h.gorunenEtiket() + "\n" + h.eposta + aktifIsaret;
        }
        secenekler[hesaplar.size()] = "+ Başka Hesapla Giriş Yap";

        new AlertDialog.Builder(requireContext())
                .setTitle("Hesaplar Arası Geçiş")
                .setItems(secenekler, (dialog, which) -> {
                    if (which == hesaplar.size()) {
                        auth.signOut();
                        binding.etEposta.setText("");
                        binding.etSifre.setText("");
                        ekraniGuncelle();
                        return;
                    }
                    KayitliHesapYoneticisi.HesapBilgisi secilen = hesaplar.get(which);
                    if (secilen.eposta.equalsIgnoreCase(aktifEposta)) {
                        Toast.makeText(requireContext(), "Zaten bu hesaptasınız.", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    hizliHesapGecisSifreSor(secilen);
                })
                .setNegativeButton("Kapat", null)
                .show();
    }

    private void hizliHesapGecisSifreSor(KayitliHesapYoneticisi.HesapBilgisi hedef) {
        EditText etSifre = new EditText(requireContext());
        etSifre.setHint(hedef.eposta + " şifresi");
        etSifre.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);

        LinearLayout layout = new LinearLayout(requireContext());
        layout.setPadding(48, 24, 48, 8);
        layout.addView(etSifre, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        new AlertDialog.Builder(requireContext())
                .setTitle(hedef.gorunenEtiket() + " Hesabına Geç")
                .setView(layout)
                .setPositiveButton("Geçiş Yap", (d, w) -> {
                    String sifre = metinAl(etSifre.getText());
                    if (TextUtils.isEmpty(sifre)) {
                        Toast.makeText(requireContext(), "Şifre boş bırakılamaz.", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    yukleniyorAyarla(true);
                    auth.signInWithEmailAndPassword(hedef.eposta, sifre)
                            .addOnSuccessListener(sonuc -> {
                                yukleniyorAyarla(false);
                                Toast.makeText(requireContext(), hedef.gorunenEtiket() + " hesabına geçildi.", Toast.LENGTH_SHORT).show();
                                ekraniGuncelle();
                            })
                            .addOnFailureListener(e -> {
                                yukleniyorAyarla(false);
                                durumGoster("Hesap geçişi başarısız: " + e.getLocalizedMessage());
                            });
                })
                .setNeutralButton("Listeden Kaldır", (d, w) -> {
                    KayitliHesapYoneticisi.hesapSil(requireContext(), hedef.eposta);
                    Toast.makeText(requireContext(), "Hesap listeden kaldırıldı.", Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("İptal", null)
                .show();
    }

    private String kullaniciAdiTemizle(String ham) {
        if (ham == null) return "";
        String temiz = ham.trim().toLowerCase(Locale.ROOT).replace(" ", "_");
        if (temiz.startsWith("@")) {
            temiz = temiz.substring(1);
        }
        return temiz.replaceAll("[^a-z0-9._]", "");
    }

    private void yukleniyorAyarla(boolean aktif) {
        if (binding == null) return;
        binding.yukleniyor.setVisibility(aktif ? View.VISIBLE : View.GONE);
        binding.btnGirisYap.setEnabled(!aktif);
        binding.btnKayitEkraninaGit.setEnabled(!aktif);
        binding.btnAdGuncelle.setEnabled(!aktif);
        binding.btnFotoDegistir.setEnabled(!aktif);
        binding.btnSifreDegistir.setEnabled(!aktif);
        binding.btnSifreSifirla.setEnabled(!aktif);
        binding.btnEpostaDogrula.setEnabled(!aktif);
        binding.btnHesapDegistir.setEnabled(!aktif);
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