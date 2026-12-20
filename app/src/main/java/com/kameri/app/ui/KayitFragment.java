package com.kameri.app.ui;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.graphics.Color;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.View;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.fragment.NavHostFragment;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.SetOptions;
import com.kameri.app.R;
import com.kameri.app.databinding.FragmentKayitBinding;
import com.kameri.app.util.KayitliHesapYoneticisi;

import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Kameri - Ayrı Yeni Hesap Oluşturma (Kayıt) Ekranı.
 * Kullanıcı adı seçimi, güçlü şifre önerici ve anlık şifre gücü kontrolü içerir.
 */
public class KayitFragment extends Fragment {

    private FragmentKayitBinding binding;
    private FirebaseAuth auth;
    private FirebaseFirestore db;

    public KayitFragment() {
        super(R.layout.fragment_kayit);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        binding = FragmentKayitBinding.bind(view);
        auth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        binding.btnKayitTamamla.setOnClickListener(v -> kayitOl());
        binding.btnGiriseDon.setOnClickListener(v ->
                NavHostFragment.findNavController(this).navigateUp());

        binding.btnGucluSifreOner.setOnClickListener(v -> {
            String onerilen = gucluSifreUret();
            binding.etKayitSifre.setText(onerilen);
            binding.etKayitSifreTekrar.setText(onerilen);
            ClipboardManager cm = (ClipboardManager) requireContext().getSystemService(Context.CLIPBOARD_SERVICE);
            if (cm != null) {
                cm.setPrimaryClip(ClipData.newPlainText("Kameri Şifre", onerilen));
            }
            Toast.makeText(requireContext(), "Güçlü şifre oluşturuldu ve panoya kopyalandı: " + onerilen, Toast.LENGTH_LONG).show();
        });

        binding.etKayitSifre.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                sifreGucunuGuncelle(s != null ? s.toString() : "");
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });
    }

    private String gucluSifreUret() {
        String buyuk = "ABCDEFGHJKLMNPQRSTUVWXYZ";
        String kucuk = "abcdefghijkmnopqrstuvwxyz";
        String rakam = "23456789";
        String sembol = "!@#$%*?_";
        String hepsi = buyuk + kucuk + rakam + sembol;

        SecureRandom rnd = new SecureRandom();
        List<Character> karakterler = new ArrayList<>();
        karakterler.add(buyuk.charAt(rnd.nextInt(buyuk.length())));
        karakterler.add(buyuk.charAt(rnd.nextInt(buyuk.length())));
        karakterler.add(kucuk.charAt(rnd.nextInt(kucuk.length())));
        karakterler.add(kucuk.charAt(rnd.nextInt(kucuk.length())));
        karakterler.add(rakam.charAt(rnd.nextInt(rakam.length())));
        karakterler.add(rakam.charAt(rnd.nextInt(rakam.length())));
        karakterler.add(sembol.charAt(rnd.nextInt(sembol.length())));
        while (karakterler.size() < 12) {
            karakterler.add(hepsi.charAt(rnd.nextInt(hepsi.length())));
        }
        Collections.shuffle(karakterler, rnd);
        StringBuilder sb = new StringBuilder();
        for (char c : karakterler) sb.append(c);
        return sb.toString();
    }

    private void sifreGucunuGuncelle(String sifre) {
        if (binding == null) return;
        if (sifre.isEmpty()) {
            binding.tvSifreGucu.setText("Şifre gücü: -");
            binding.tvSifreGucu.setTextColor(Color.GRAY);
            return;
        }
        int puan = 0;
        if (sifre.length() >= 8) puan++;
        if (sifre.length() >= 10) puan++;
        if (sifre.matches(".*[A-Z].*")) puan++;
        if (sifre.matches(".*[a-z].*")) puan++;
        if (sifre.matches(".*[0-9].*")) puan++;
        if (sifre.matches(".*[^A-Za-z0-9].*")) puan++;

        if (puan <= 2) {
            binding.tvSifreGucu.setText("Şifre gücü: Zayıf (büyük harf, rakam ve sembol ekle)");
            binding.tvSifreGucu.setTextColor(Color.parseColor("#C62828"));
        } else if (puan <= 4) {
            binding.tvSifreGucu.setText("Şifre gücü: Orta");
            binding.tvSifreGucu.setTextColor(Color.parseColor("#EF6C00"));
        } else {
            binding.tvSifreGucu.setText("Şifre gücü: Güçlü");
            binding.tvSifreGucu.setTextColor(Color.parseColor("#2E7D32"));
        }
    }

    private void kayitOl() {
        String ad = metinAl(binding.etKayitAd.getText());
        String kullaniciAdi = kullaniciAdiTemizle(metinAl(binding.etKayitKullaniciAdi.getText()));
        String eposta = metinAl(binding.etKayitEposta.getText());
        String sifre = metinAl(binding.etKayitSifre.getText());
        String sifreTekrar = metinAl(binding.etKayitSifreTekrar.getText());

        if (TextUtils.isEmpty(ad)) {
            durumGoster("Lütfen ad soyad girin.");
            return;
        }
        if (kullaniciAdi.length() < 3 || !kullaniciAdi.matches("^[a-z0-9._]{3,20}$")) {
            durumGoster("Kullanıcı adı 3–20 karakter olmalı ve yalnızca küçük harf, rakam, nokta veya alt çizgi içermelidir.");
            return;
        }
        if (TextUtils.isEmpty(eposta) || !eposta.contains("@")) {
            durumGoster("Geçerli bir e-posta adresi girin.");
            return;
        }
        if (sifre.length() < 6) {
            durumGoster("Şifre en az 6 karakter olmalıdır.");
            return;
        }
        if (!sifre.equals(sifreTekrar)) {
            durumGoster("Şifreler eşleşmiyor.");
            return;
        }

        yukleniyorAyarla(true);
        db.collection("users")
                .whereEqualTo("kullaniciAdi", kullaniciAdi)
                .limit(1)
                .get()
                .addOnSuccessListener(snapshot -> {
                    if (binding == null) return;
                    if (!snapshot.isEmpty()) {
                        yukleniyorAyarla(false);
                        durumGoster("@" + kullaniciAdi + " kullanıcı adı zaten kullanılıyor. Başka bir ad deneyin.");
                        return;
                    }
                    hesabiOlustur(ad, kullaniciAdi, eposta, sifre);
                })
                .addOnFailureListener(e -> {
                    if (binding == null) return;
                    yukleniyorAyarla(false);
                    durumGoster("Kullanıcı adı kontrol edilemedi: " + e.getLocalizedMessage());
                });
    }

    private void hesabiOlustur(String ad, String kullaniciAdi, String eposta, String sifre) {
        auth.createUserWithEmailAndPassword(eposta, sifre)
                .addOnSuccessListener(sonuc -> {
                    FirebaseUser kullanici = sonuc.getUser();
                    if (kullanici == null) {
                        yukleniyorAyarla(false);
                        return;
                    }

                    Map<String, Object> veri = new HashMap<>();
                    veri.put("ad", ad);
                    veri.put("kullaniciAdi", kullaniciAdi);
                    veri.put("eposta", eposta);
                    veri.put("sehir", "");
                    veri.put("biyografi", "");
                    veri.put("gizliHesap", false);
                    veri.put("profilFotoBase64", "");

                    db.collection("users").document(kullanici.getUid())
                            .set(veri, SetOptions.merge())
                            .addOnCompleteListener(t -> {
                                if (binding == null) return;
                                yukleniyorAyarla(false);
                                KayitliHesapYoneticisi.hesapKaydet(requireContext(), kullanici.getUid(), eposta, ad, kullaniciAdi);
                                if (t.isSuccessful()) {
                                    Toast.makeText(requireContext(), "Hesap oluşturuldu: @" + kullaniciAdi, Toast.LENGTH_LONG).show();
                                    NavHostFragment.findNavController(this).navigateUp();
                                } else {
                                    String hata = t.getException() != null
                                            ? t.getException().getLocalizedMessage()
                                            : "Bilinmeyen hata";
                                    durumGoster("Hesap açıldı ancak profil kaydedilemedi: " + hata);
                                }
                            });
                })
                .addOnFailureListener(e -> {
                    if (binding == null) return;
                    yukleniyorAyarla(false);
                    durumGoster("Kayıt başarısız: " + e.getLocalizedMessage());
                });
    }

    private String kullaniciAdiTemizle(String ham) {
        if (ham == null) return "";
        String temiz = ham.trim().toLowerCase(Locale.ROOT);
        if (temiz.startsWith("@")) {
            temiz = temiz.substring(1);
        }
        return temiz;
    }

    private void yukleniyorAyarla(boolean aktif) {
        if (binding == null) return;
        binding.kayitYukleniyor.setVisibility(aktif ? View.VISIBLE : View.GONE);
        binding.btnKayitTamamla.setEnabled(!aktif);
        binding.btnGiriseDon.setEnabled(!aktif);
        binding.btnGucluSifreOner.setEnabled(!aktif);
    }

    private void durumGoster(String mesaj) {
        if (binding == null) return;
        binding.tvKayitDurum.setText(mesaj);
        binding.tvKayitDurum.setVisibility(View.VISIBLE);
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