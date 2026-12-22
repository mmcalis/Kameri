package com.kameri.app.ui;

import android.app.AlertDialog;
import android.content.ContentValues;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.provider.MediaStore;
import android.text.Editable;
import android.text.InputType;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.util.Base64;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.graphics.ColorUtils;
import androidx.fragment.app.Fragment;
import androidx.navigation.fragment.NavHostFragment;
import androidx.palette.graphics.Palette;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.recyclerview.widget.StaggeredGridLayoutManager;

import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.button.MaterialButton;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.WriteBatch;
import com.kameri.app.R;
import com.kameri.app.databinding.BottomSheetYorumlarBinding;
import com.kameri.app.databinding.FragmentAkisBinding;
import com.kameri.app.databinding.ItemAkisPaylasimBinding;
import com.kameri.app.util.KayitliHesapYoneticisi;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public class AkisFragment extends Fragment {

    private FragmentAkisBinding binding;
    private FirebaseAuth auth;
    private FirebaseFirestore db;
    private AkisAdapter adapter;

    private final List<AkisAdapter.Paylasim> tumListe = new ArrayList<>();
    private final Set<String> favoriIdleri = new HashSet<>();
    private boolean sadeceFavoriler = false;
    private AkisTakipYoneticisi takip;
    private String aramaSorgusu = "";

    private final Map<String, Bitmap> avatarOnbellek = new HashMap<>();
    private final Map<String, String> yazarAdOnbellek = new HashMap<>();
    private final Set<String> avatarYuklenenler = new HashSet<>();
    private String aktifKullaniciEtiketi = "Profilim";

    private final ActivityResultLauncher<String> fotoSecici =
            registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
                if (uri != null) {
                    paylasimDiyalogunuAc(uri);
                }
            });

    public AkisFragment() {
        super(R.layout.fragment_akis);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        binding = FragmentAkisBinding.bind(view);
        auth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        avatarOnbellek.clear();
        yazarAdOnbellek.clear();
        avatarYuklenenler.clear();

        adapter = new AkisAdapter(new AkisAdapter.EtkilesimDinleyici() {
            @Override
            public void onKartTiklandi(AkisAdapter.Paylasim paylasim) {
                paylasimDetayPaneliniAc(paylasim);
            }

            @Override
            public void onSilTiklandi(AkisAdapter.Paylasim paylasim) {
                paylasimiSilOnayla(paylasim, null);
            }
        });

        StaggeredGridLayoutManager layoutManager =
                new StaggeredGridLayoutManager(2, StaggeredGridLayoutManager.VERTICAL);
        layoutManager.setGapStrategy(StaggeredGridLayoutManager.GAP_HANDLING_MOVE_ITEMS_BETWEEN_SPANS);
        binding.rvAkis.setLayoutManager(layoutManager);
        binding.rvAkis.setAdapter(adapter);

        binding.cardProfilAvatar.setOnClickListener(v -> profilMenusuAc());

        binding.etAkisArama.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                aramaSorgusu = s != null ? s.toString().trim().toLowerCase(Locale.forLanguageTag("tr")) : "";
                listeyiFiltreleVeGoster();
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });

        binding.btnYeniPaylasim.setOnClickListener(v -> {
            FirebaseUser kullanici = auth.getCurrentUser();
            if (kullanici == null) {
                Toast.makeText(requireContext(), "Paylaşım yapmak için önce giriş yapmalısın.", Toast.LENGTH_SHORT).show();
                NavHostFragment.findNavController(this).navigate(R.id.giris_profil_ekrani);
                return;
            }
            db.collection("users").document(kullanici.getUid()).get()
                    .addOnSuccessListener(doc -> {
                        if (binding == null) return;
                        String kAdi = doc.getString("kullaniciAdi");
                        if (TextUtils.isEmpty(kAdi)) {
                            Toast.makeText(requireContext(),
                                    "Paylaşım yapmak için önce profilinden bir kullanıcı adı (@nickname) belirlemelisin.",
                                    Toast.LENGTH_LONG).show();
                            NavHostFragment.findNavController(this).navigate(R.id.giris_profil_ekrani);
                        } else {
                            fotoSecici.launch("image/*");
                        }
                    })
                    .addOnFailureListener(e ->
                            Toast.makeText(requireContext(), "Profil kontrol edilemedi: " + e.getLocalizedMessage(), Toast.LENGTH_SHORT).show());
        });

        // Takip sistemi: ayrıntılar AkisTakipYoneticisi sınıfında
        takip = new AkisTakipYoneticisi(requireContext(), () -> {
            filtreButonlariniGuncelle();
            listeyiFiltreleVeGoster();
        });
        binding.btnFiltreTakip.setOnClickListener(v -> {
            if (!takip.filtreyiAc()) return;
            sadeceFavoriler = false;
            filtreButonlariniGuncelle();
            listeyiFiltreleVeGoster();
        });

        binding.btnFiltreTumu.setOnClickListener(v -> {
            sadeceFavoriler = false;
            takip.filtreyiKapat();
            filtreButonlariniGuncelle();
            listeyiFiltreleVeGoster();
        });

        binding.btnFiltreFavoriler.setOnClickListener(v -> {
            if (auth.getCurrentUser() == null) {
                Toast.makeText(requireContext(), "Favorilerini görmek için giriş yapmalısın.", Toast.LENGTH_SHORT).show();
                NavHostFragment.findNavController(this).navigate(R.id.giris_profil_ekrani);
                return;
            }
            sadeceFavoriler = true;
            takip.filtreyiKapat();
            filtreButonlariniGuncelle();
            listeyiFiltreleVeGoster();
        });

        filtreButonlariniGuncelle();
        favorileriYukle();
        akisiYukle();
        profilAvatariniGuncelle();
    }

    @Override
    public void onResume() {
        super.onResume();
        profilAvatariniGuncelle();
    }

    private String etiketNormalizeEt(@Nullable String ham) {
        if (TextUtils.isEmpty(ham)) return "@kullanici";
        String temiz = ham.trim();
        if (temiz.startsWith("@") && !temiz.contains(" ") && temiz.length() > 1) {
            return temiz;
        }
        return "@kullanici";
    }

    private void paylasimDetayPaneliniAc(AkisAdapter.Paylasim p) {
        BottomSheetDialog sheet = new BottomSheetDialog(requireContext());
        ItemAkisPaylasimBinding dBinding = ItemAkisPaylasimBinding.inflate(getLayoutInflater());
        float yogunluk = getResources().getDisplayMetrics().density;

        int renkAnaYazi = Color.parseColor("#09090B");
        int renkIkincilYazi = Color.parseColor("#71717A");
        int renkIkonKoyu = Color.parseColor("#18181B");
        int renkCerceve = Color.parseColor("#D4D4D8");
        int renkKalpKirmizi = Color.parseColor("#E11D48");

        dBinding.tvYazar.setText(etiketNormalizeEt(p.yazarAd));
        dBinding.tvYazar.setTextColor(renkAnaYazi);

        if (!TextUtils.isEmpty(p.konumAdi)) {
            dBinding.tvKonum.setText(p.konumAdi);
            dBinding.tvKonum.setTextColor(renkIkincilYazi);
            dBinding.tvKonum.setVisibility(View.VISIBLE);
        } else {
            dBinding.tvKonum.setVisibility(View.GONE);
        }

        if (!TextUtils.isEmpty(p.notMetni)) {
            dBinding.tvNot.setText(p.notMetni);
            dBinding.tvNot.setTextColor(renkAnaYazi);
            dBinding.tvNot.setVisibility(View.VISIBLE);
        } else {
            dBinding.tvNot.setVisibility(View.GONE);
        }

        dBinding.ivPaylasimFoto.setAdjustViewBounds(true);
        dBinding.ivPaylasimFoto.setScaleType(ImageView.ScaleType.FIT_CENTER);
        dBinding.ivPaylasimFoto.setMaxHeight(Math.round(420 * yogunluk));
        ViewGroup.LayoutParams fotoParams = dBinding.ivPaylasimFoto.getLayoutParams();
        fotoParams.height = ViewGroup.LayoutParams.WRAP_CONTENT;
        dBinding.ivPaylasimFoto.setLayoutParams(fotoParams);

        if (!TextUtils.isEmpty(p.fotoBase64)) {
            try {
                byte[] bytes = Base64.decode(p.fotoBase64, Base64.DEFAULT);
                Bitmap bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.length);
                dBinding.ivPaylasimFoto.setImageBitmap(bmp);
                dBinding.ivPaylasimFoto.setVisibility(View.VISIBLE);
            } catch (Exception e) {
                dBinding.ivPaylasimFoto.setVisibility(View.GONE);
            }
        } else {
            dBinding.ivPaylasimFoto.setVisibility(View.GONE);
        }

        try {
            int baskin = Color.parseColor(!TextUtils.isEmpty(p.baskinRenkHex) ? p.baskinRenkHex : "#18181B");
            dBinding.getRoot().setCardBackgroundColor(ColorUtils.blendARGB(baskin, Color.WHITE, 0.94f));
            dBinding.getRoot().setStrokeColor(ColorUtils.blendARGB(baskin, Color.WHITE, 0.72f));
            dBinding.getRoot().setStrokeWidth(Math.round(yogunluk));
            dBinding.cardRenkRozeti.setCardBackgroundColor(baskin);
            dBinding.cardRenkRozeti.setVisibility(View.VISIBLE);
        } catch (Exception ignored) {
        }

        Runnable butonlariYenile = () -> {
            dBinding.btnBegen.setText(String.valueOf(Math.max(0L, p.begeniSayisi)));
            dBinding.btnBegen.setTextColor(renkIkonKoyu);
            dBinding.btnBegen.setBackgroundTintList(ColorStateList.valueOf(Color.WHITE));
            dBinding.btnBegen.setStrokeColor(ColorStateList.valueOf(renkCerceve));
            dBinding.btnBegen.setStrokeWidth(Math.round(yogunluk));
            if (p.begenildiMi) {
                dBinding.btnBegen.setIconResource(R.drawable.ic_kalp_dolu);
                dBinding.btnBegen.setIconTint(ColorStateList.valueOf(renkKalpKirmizi));
            } else {
                dBinding.btnBegen.setIconResource(R.drawable.ic_kalp_bos);
                dBinding.btnBegen.setIconTint(ColorStateList.valueOf(renkIkonKoyu));
            }

            dBinding.btnYorum.setText(String.valueOf(Math.max(0L, p.yorumSayisi)));
            dBinding.btnYorum.setTextColor(renkIkonKoyu);
            dBinding.btnYorum.setIconTint(ColorStateList.valueOf(renkIkonKoyu));
            dBinding.btnYorum.setBackgroundTintList(ColorStateList.valueOf(Color.WHITE));
            dBinding.btnYorum.setStrokeColor(ColorStateList.valueOf(renkCerceve));
            dBinding.btnYorum.setStrokeWidth(Math.round(yogunluk));

            if (p.favoriMi) {
                dBinding.btnFavori.setIconResource(R.drawable.ic_favori_dolu);
                dBinding.btnFavori.setIconTint(ColorStateList.valueOf(renkIkonKoyu));
            } else {
                dBinding.btnFavori.setIconResource(R.drawable.ic_favori_bos);
                dBinding.btnFavori.setIconTint(ColorStateList.valueOf(renkIkonKoyu));
            }
            dBinding.btnIndir.setIconTint(ColorStateList.valueOf(renkIkonKoyu));
        };
        butonlariYenile.run();
        takip.detayButonunuBagla(dBinding.btnTakip, p);

        dBinding.btnBegen.setOnClickListener(v -> begeniyiDegistir(p, butonlariYenile));
        dBinding.btnYorum.setOnClickListener(v -> {
            sheet.dismiss();
            yorumPaneliniAc(p);
        });
        dBinding.btnFavori.setOnClickListener(v -> {
            favoriyiDegistir(p);
            p.favoriMi = !p.favoriMi;
            butonlariYenile.run();
        });
        dBinding.btnIndir.setOnClickListener(v -> fotografiGaleriyeIndir(p));

        if (p.benimPaylasimim && dBinding.btnIndir.getParent() instanceof LinearLayout) {
            LinearLayout satir = (LinearLayout) dBinding.btnIndir.getParent();
            int boyut = Math.round(36 * yogunluk);
            int icBosluk = Math.round(8 * yogunluk);
            ImageButton silBtn = new ImageButton(requireContext());
            silBtn.setImageResource(R.drawable.ic_sil);
            silBtn.setScaleType(ImageView.ScaleType.FIT_CENTER);
            silBtn.setImageTintList(ColorStateList.valueOf(renkIkonKoyu));
            silBtn.setBackgroundColor(Color.TRANSPARENT);
            silBtn.setContentDescription("Paylaşımı Sil");
            silBtn.setPadding(icBosluk, icBosluk, icBosluk, icBosluk);
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(boyut, boyut);
            params.setMarginStart(Math.round(2 * yogunluk));
            satir.addView(silBtn, params);
            silBtn.setOnClickListener(v -> paylasimiSilOnayla(p, sheet));
        }

        ScrollView scroll = new ScrollView(requireContext());
        int pad = Math.round(14 * yogunluk);
        scroll.setPadding(pad, pad, pad, pad);
        scroll.addView(dBinding.getRoot());
        sheet.setContentView(scroll);
        sheet.show();
    }

    private void paylasimiSilOnayla(AkisAdapter.Paylasim paylasim, @Nullable BottomSheetDialog kapatilacakSheet) {
        FirebaseUser kullanici = auth.getCurrentUser();
        if (kullanici == null || !kullanici.getUid().equals(paylasim.yazarUid)) {
            Toast.makeText(requireContext(), "Yalnızca kendi paylaşımlarını silebilirsin.", Toast.LENGTH_SHORT).show();
            return;
        }

        new AlertDialog.Builder(requireContext())
                .setTitle("Paylaşımı Sil")
                .setMessage("Bu görseli ve altındaki yorumları kalıcı olarak silmek istediğine emin misin?")
                .setPositiveButton("Sil", (d, w) -> {
                    if (kapatilacakSheet != null) kapatilacakSheet.dismiss();
                    paylasimiSil(paylasim);
                })
                .setNegativeButton("Vazgeç", null)
                .show();
    }

    private void paylasimiSil(AkisAdapter.Paylasim paylasim) {
        FirebaseUser kullanici = auth.getCurrentUser();
        if (kullanici == null) return;

        DocumentReference postRef = db.collection("posts").document(paylasim.id);
        postRef.collection("comments").get()
                .addOnSuccessListener(commentSnap ->
                        postRef.collection("likes").get()
                                .addOnSuccessListener(likeSnap -> {
                                    WriteBatch batch = db.batch();
                                    for (DocumentSnapshot c : commentSnap.getDocuments()) {
                                        batch.delete(c.getReference());
                                    }
                                    for (DocumentSnapshot l : likeSnap.getDocuments()) {
                                        batch.delete(l.getReference());
                                    }
                                    batch.delete(db.collection("users").document(kullanici.getUid())
                                            .collection("favorites").document(paylasim.id));
                                    batch.delete(postRef);

                                    batch.commit()
                                            .addOnSuccessListener(unused ->
                                                    Toast.makeText(requireContext(), "Paylaşım silindi.", Toast.LENGTH_SHORT).show())
                                            .addOnFailureListener(e ->
                                                    Toast.makeText(requireContext(), "Silme hatası: " + e.getLocalizedMessage(), Toast.LENGTH_SHORT).show());
                                })
                                .addOnFailureListener(e ->
                                        postRef.delete()
                                                .addOnSuccessListener(u ->
                                                        Toast.makeText(requireContext(), "Paylaşım silindi.", Toast.LENGTH_SHORT).show())))
                .addOnFailureListener(e ->
                        postRef.delete()
                                .addOnSuccessListener(u ->
                                        Toast.makeText(requireContext(), "Paylaşım silindi.", Toast.LENGTH_SHORT).show())
                                .addOnFailureListener(err ->
                                        Toast.makeText(requireContext(), "Silme hatası: " + err.getLocalizedMessage(), Toast.LENGTH_SHORT).show()));
    }

    private void profilAvatariniGuncelle() {
        if (binding == null) return;
        takip.kullaniciyiEsitle();
        FirebaseUser kullanici = auth.getCurrentUser();
        if (kullanici == null) {
            aktifKullaniciEtiketi = "Giriş Yap";
            binding.ivAkisProfilFoto.setImageResource(R.drawable.ic_profil_varsayilan);
            binding.ivAkisProfilFoto.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
            binding.ivAkisProfilFoto.setVisibility(View.VISIBLE);
            binding.tvAkisProfilHarf.setVisibility(View.GONE);
            if (sadeceFavoriler) {
                sadeceFavoriler = false;
                favoriIdleri.clear();
                filtreButonlariniGuncelle();
                listeyiFiltreleVeGoster();
            }
            return;
        }

        String varsayilan = kullanici.getEmail() != null ? kullanici.getEmail().split("@")[0] : "K";
        binding.tvAkisProfilHarf.setText(varsayilan.substring(0, 1).toUpperCase(Locale.ROOT));
        binding.ivAkisProfilFoto.setVisibility(View.GONE);
        binding.tvAkisProfilHarf.setVisibility(View.VISIBLE);

        db.collection("users").document(kullanici.getUid()).get()
                .addOnSuccessListener(doc -> {
                    if (binding == null) return;
                    String kAdi = doc.getString("kullaniciAdi");
                    String gorunen = !TextUtils.isEmpty(kAdi) ? ("@" + kAdi.trim()) : ("@" + varsayilan);
                    aktifKullaniciEtiketi = gorunen;

                    String harfKaynak = !TextUtils.isEmpty(kAdi) ? kAdi.trim() : varsayilan;
                    binding.tvAkisProfilHarf.setText(harfKaynak.substring(0, 1).toUpperCase(Locale.ROOT));

                    String base64 = doc.getString("profilFotoBase64");
                    if (!TextUtils.isEmpty(base64)) {
                        try {
                            byte[] bytes = Base64.decode(base64, Base64.DEFAULT);
                            Bitmap bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.length);
                            if (bmp != null) {
                                binding.ivAkisProfilFoto.setScaleType(ImageView.ScaleType.CENTER_CROP);
                                binding.ivAkisProfilFoto.setImageBitmap(bmp);
                                binding.ivAkisProfilFoto.setVisibility(View.VISIBLE);
                                binding.tvAkisProfilHarf.setVisibility(View.GONE);
                                return;
                            }
                        } catch (Exception ignored) {
                        }
                    }
                    binding.ivAkisProfilFoto.setVisibility(View.GONE);
                    binding.tvAkisProfilHarf.setVisibility(View.VISIBLE);
                });
    }

    private void profilMenusuAc() {
        FirebaseUser kullanici = auth.getCurrentUser();
        if (kullanici == null) {
            NavHostFragment.findNavController(this).navigate(R.id.giris_profil_ekrani);
            return;
        }

        String baslik = aktifKullaniciEtiketi
                + (kullanici.getEmail() != null ? "\n" + kullanici.getEmail() : "");
        String[] secenekler = {
                "Profil ve Hesap Ayarları",
                "Hesap Değiştir",
                "Çıkış Yap"
        };

        new AlertDialog.Builder(requireContext())
                .setTitle(baslik)
                .setItems(secenekler, (dialog, which) -> {
                    if (which == 0) {
                        NavHostFragment.findNavController(this).navigate(R.id.giris_profil_ekrani);
                    } else if (which == 1) {
                        hesapDegistirDiyalogAc();
                    } else if (which == 2) {
                        auth.signOut();
                        Toast.makeText(requireContext(), "Çıkış yapıldı.", Toast.LENGTH_SHORT).show();
                        profilAvatariniGuncelle();
                        akisiYukle();
                    }
                })
                .show();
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
                        profilAvatariniGuncelle();
                        NavHostFragment.findNavController(this).navigate(R.id.giris_profil_ekrani);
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
                    String sifre = etSifre.getText() != null ? etSifre.getText().toString().trim() : "";
                    if (TextUtils.isEmpty(sifre)) {
                        Toast.makeText(requireContext(), "Şifre boş bırakılamaz.", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    auth.signInWithEmailAndPassword(hedef.eposta, sifre)
                            .addOnSuccessListener(sonuc -> {
                                Toast.makeText(requireContext(), hedef.gorunenEtiket() + " hesabına geçildi.", Toast.LENGTH_SHORT).show();
                                avatarOnbellek.clear();
                                yazarAdOnbellek.clear();
                                avatarYuklenenler.clear();
                                profilAvatariniGuncelle();
                                favorileriYukle();
                                akisiYukle();
                            })
                            .addOnFailureListener(e ->
                                    Toast.makeText(requireContext(), "Hesap geçişi başarısız: " + e.getLocalizedMessage(), Toast.LENGTH_LONG).show());
                })
                .setNeutralButton("Listeden Kaldır", (d, w) -> {
                    KayitliHesapYoneticisi.hesapSil(requireContext(), hedef.eposta);
                    Toast.makeText(requireContext(), "Hesap listeden kaldırıldı.", Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("İptal", null)
                .show();
    }

    private void filtreButonlariniGuncelle() {
        if (binding == null) return;
        int seciliArkaPlan = Color.parseColor("#18181B");
        int seciliYazi = Color.WHITE;
        int normalArkaPlan = Color.WHITE;
        int normalYazi = Color.parseColor("#18181B");
        int cerceve = Color.parseColor("#D4D4D8");
        int kalinlik = Math.round(getResources().getDisplayMetrics().density);

        if (sadeceFavoriler) {
            binding.btnFiltreFavoriler.setBackgroundTintList(ColorStateList.valueOf(seciliArkaPlan));
            binding.btnFiltreFavoriler.setTextColor(seciliYazi);
            binding.btnFiltreFavoriler.setStrokeWidth(0);

            binding.btnFiltreTumu.setBackgroundTintList(ColorStateList.valueOf(normalArkaPlan));
            binding.btnFiltreTumu.setTextColor(normalYazi);
            binding.btnFiltreTumu.setStrokeColor(ColorStateList.valueOf(cerceve));
            binding.btnFiltreTumu.setStrokeWidth(kalinlik);
        } else {
            binding.btnFiltreTumu.setBackgroundTintList(ColorStateList.valueOf(seciliArkaPlan));
            binding.btnFiltreTumu.setTextColor(seciliYazi);
            binding.btnFiltreTumu.setStrokeWidth(0);

            binding.btnFiltreFavoriler.setBackgroundTintList(ColorStateList.valueOf(normalArkaPlan));
            binding.btnFiltreFavoriler.setTextColor(normalYazi);
            binding.btnFiltreFavoriler.setStrokeColor(ColorStateList.valueOf(cerceve));
            binding.btnFiltreFavoriler.setStrokeWidth(kalinlik);
        }
        takip.filtreButonlariniBoya(binding.btnFiltreTumu, binding.btnFiltreTakip);
    }

    private void favorileriYukle() {
        FirebaseUser kullanici = auth.getCurrentUser();
        if (kullanici == null) return;
        db.collection("users").document(kullanici.getUid())
                .collection("favorites")
                .addSnapshotListener((snapshot, error) -> {
                    if (error != null || snapshot == null) return;
                    favoriIdleri.clear();
                    for (DocumentSnapshot doc : snapshot.getDocuments()) {
                        favoriIdleri.add(doc.getId());
                    }
                    for (AkisAdapter.Paylasim p : tumListe) {
                        p.favoriMi = favoriIdleri.contains(p.id);
                    }
                    listeyiFiltreleVeGoster();
                });
    }

    private void akisiYukle() {
        if (binding == null) return;
        binding.akisYukleniyor.setVisibility(View.VISIBLE);

        db.collection("posts")
                .orderBy("tarih", Query.Direction.DESCENDING)
                .limit(30)
                .addSnapshotListener((snapshot, error) -> {
                    if (binding == null) return;
                    binding.akisYukleniyor.setVisibility(View.GONE);
                    if (error != null || snapshot == null) {
                        return;
                    }

                    tumListe.clear();
                    FirebaseUser kullanici = auth.getCurrentUser();

                    for (DocumentSnapshot doc : snapshot.getDocuments()) {
                        AkisAdapter.Paylasim p = new AkisAdapter.Paylasim();
                        p.id = doc.getId();
                        String yazarUid = doc.getString("yazarUid");
                        p.yazarUid = yazarUid;
                        p.benimPaylasimim = kullanici != null && !TextUtils.isEmpty(yazarUid)
                                && kullanici.getUid().equals(yazarUid);

                        String hamYazarAd = doc.getString("yazarAd");
                        if (!TextUtils.isEmpty(yazarUid) && yazarAdOnbellek.containsKey(yazarUid)) {
                            p.yazarAd = etiketNormalizeEt(yazarAdOnbellek.get(yazarUid));
                        } else {
                            p.yazarAd = etiketNormalizeEt(hamYazarAd);
                        }
                        p.fotoBase64 = doc.getString("fotoBase64");
                        p.notMetni = doc.getString("notMetni");
                        p.konumAdi = doc.getString("konumAdi");
                        p.baskinRenkHex = doc.getString("baskinRenkHex");
                        Long begeni = doc.getLong("begeniSayisi");
                        p.begeniSayisi = begeni != null ? Math.max(0L, begeni) : 0L;
                        p.yorumSayisi = 0L;
                        p.favoriMi = favoriIdleri.contains(p.id);
                        tumListe.add(p);

                        if (!TextUtils.isEmpty(yazarUid) && !yazarAdOnbellek.containsKey(yazarUid)) {
                            db.collection("users").document(yazarUid).get()
                                    .addOnSuccessListener(userDoc -> {
                                        String kAdi = userDoc.getString("kullaniciAdi");
                                        String etiket = !TextUtils.isEmpty(kAdi)
                                                ? ("@" + kAdi.trim())
                                                : "@kullanici";
                                        yazarAdOnbellek.put(yazarUid, etiket);
                                        p.yazarAd = etiket;
                                        listeyiFiltreleVeGoster();
                                    });
                        }

                        db.collection("posts").document(p.id)
                                .collection("comments")
                                .get()
                                .addOnSuccessListener(commentSnap -> {
                                    p.yorumSayisi = commentSnap.size();
                                    listeyiFiltreleVeGoster();
                                });

                        if (kullanici != null) {
                            db.collection("posts").document(p.id)
                                    .collection("likes").document(kullanici.getUid())
                                    .get()
                                    .addOnSuccessListener(likeDoc -> {
                                        p.begenildiMi = likeDoc.exists();
                                        listeyiFiltreleVeGoster();
                                    });
                        }
                    }

                    listeyiFiltreleVeGoster();
                });
    }

    private void listeyiFiltreleVeGoster() {
        if (binding == null) return;
        Locale tr = Locale.forLanguageTag("tr");
        List<AkisAdapter.Paylasim> gorunen = new ArrayList<>();
        for (AkisAdapter.Paylasim p : tumListe) {
            if (sadeceFavoriler && !p.favoriMi) continue;
            if (!takip.gosterilsinMi(p)) continue;
            if (!TextUtils.isEmpty(aramaSorgusu)) {
                String konum = p.konumAdi != null ? p.konumAdi.toLowerCase(tr) : "";
                String not = p.notMetni != null ? p.notMetni.toLowerCase(tr) : "";
                String yazar = p.yazarAd != null ? p.yazarAd.toLowerCase(tr) : "";
                if (!konum.contains(aramaSorgusu) && !not.contains(aramaSorgusu) && !yazar.contains(aramaSorgusu)) {
                    continue;
                }
            }
            gorunen.add(p);
        }
        adapter.listeyiGuncelle(gorunen);
        if (gorunen.isEmpty()) {
            if (!TextUtils.isEmpty(aramaSorgusu)) {
                binding.tvAkisBos.setText("\"" + aramaSorgusu + "\" için paylaşım bulunamadı.");
            } else {
                binding.tvAkisBos.setText(sadeceFavoriler
                        ? "Henüz favori anın yok. Fotoğrafa dokunup yer imi ikonuyla ekleyebilirsin."
                        : "Henüz paylaşım yok. İlk anıyı sen paylaş!");
            }
            if (takip.filtreAcikMi() && TextUtils.isEmpty(aramaSorgusu)) {
                binding.tvAkisBos.setText(R.string.takip_akis_bos);
            }
            binding.tvAkisBos.setVisibility(View.VISIBLE);
        } else {
            binding.tvAkisBos.setVisibility(View.GONE);
        }
    }

    private void paylasimDiyalogunuAc(Uri fotoUri) {
        LinearLayout layout = new LinearLayout(requireContext());
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(48, 24, 48, 8);

        EditText etNot = new EditText(requireContext());
        etNot.setHint("Anı notu (isteğe bağlı)");
        layout.addView(etNot);

        EditText etKonum = new EditText(requireContext());
        etKonum.setHint("Konum / Şehir (isteğe bağlı)");
        layout.addView(etKonum);

        new AlertDialog.Builder(requireContext())
                .setTitle("Akışta Paylaş")
                .setView(layout)
                .setPositiveButton("Paylaş", (d, w) -> {
                    String notMetni = etNot.getText().toString().trim();
                    String konum = etKonum.getText().toString().trim();
                    paylasimiGonder(fotoUri, notMetni, konum);
                })
                .setNegativeButton("İptal", null)
                .show();
    }

    private void paylasimiGonder(Uri fotoUri, String notMetni, String konumAdi) {
        FirebaseUser kullanici = auth.getCurrentUser();
        if (kullanici == null) return;
        Context appContext = requireContext().getApplicationContext();

        new Thread(() -> {
            Bitmap kucuk = uriKucukBitmapOku(appContext, fotoUri);
            if (kucuk == null) {
                if (getActivity() != null) {
                    getActivity().runOnUiThread(() ->
                            Toast.makeText(appContext, "Fotoğraf okunamadı.", Toast.LENGTH_SHORT).show());
                }
                return;
            }

            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            kucuk.compress(Bitmap.CompressFormat.JPEG, 70, baos);
            String base64Foto = Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP);

            Palette palette = Palette.from(kucuk).generate();
            kucuk.recycle();

            int varsayilan = Color.parseColor("#18181B");
            int baskinRenk = palette.getVibrantColor(palette.getDominantColor(varsayilan));
            String renkHex = String.format("#%06X", (0xFFFFFF & baskinRenk));

            kullaniciAdiniAl(kullanici, yazarAd -> {
                Map<String, Object> post = new HashMap<>();
                post.put("yazarUid", kullanici.getUid());
                post.put("yazarAd", "@" + yazarAd);
                post.put("fotoBase64", base64Foto);
                post.put("baskinRenkHex", renkHex);
                post.put("notMetni", notMetni);
                post.put("konumAdi", konumAdi);
                post.put("begeniSayisi", 0L);
                post.put("tarih", System.currentTimeMillis());

                db.collection("posts").add(post)
                        .addOnSuccessListener(ref ->
                                Toast.makeText(appContext, "Anı paylaşıldı!", Toast.LENGTH_SHORT).show())
                        .addOnFailureListener(e ->
                                Toast.makeText(appContext, "Paylaşım hatası: " + e.getLocalizedMessage(), Toast.LENGTH_SHORT).show());
            });
        }).start();
    }

    private Bitmap uriKucukBitmapOku(Context context, Uri uri) {
        final int maksKenar = 720;
        try (InputStream is = context.getContentResolver().openInputStream(uri)) {
            if (is == null) return null;
            Bitmap orijinal = BitmapFactory.decodeStream(is);
            if (orijinal == null) return null;

            int w = orijinal.getWidth();
            int h = orijinal.getHeight();
            if (w > maksKenar || h > maksKenar) {
                float oran = Math.min((float) maksKenar / w, (float) maksKenar / h);
                Bitmap kucuk = Bitmap.createScaledBitmap(orijinal, Math.round(w * oran), Math.round(h * oran), true);
                orijinal.recycle();
                return kucuk;
            }
            return orijinal;
        } catch (Exception e) {
            return null;
        }
    }

    private void begeniyiDegistir(AkisAdapter.Paylasim paylasim, @Nullable Runnable onGuncellendi) {
        FirebaseUser kullanici = auth.getCurrentUser();
        if (kullanici == null) {
            Toast.makeText(requireContext(), "Beğenmek için giriş yapmalısın.", Toast.LENGTH_SHORT).show();
            NavHostFragment.findNavController(this).navigate(R.id.giris_profil_ekrani);
            return;
        }

        DocumentReference postRef = db.collection("posts").document(paylasim.id);
        DocumentReference likeRef = postRef.collection("likes").document(kullanici.getUid());

        db.runTransaction(transaction -> {
            DocumentSnapshot postSnap = transaction.get(postRef);
            DocumentSnapshot likeSnap = transaction.get(likeRef);
            Long mevcut = postSnap.getLong("begeniSayisi");
            long guvenliMevcut = mevcut != null ? Math.max(0L, mevcut) : 0L;

            if (likeSnap.exists()) {
                transaction.delete(likeRef);
                transaction.update(postRef, "begeniSayisi", Math.max(0L, guvenliMevcut - 1));
                return false;
            } else {
                Map<String, Object> veri = new HashMap<>();
                veri.put("tarih", System.currentTimeMillis());
                transaction.set(likeRef, veri);
                transaction.update(postRef, "begeniSayisi", guvenliMevcut + 1);
                return true;
            }
        }).addOnSuccessListener(yeniDurum -> {
            boolean begenildi = Boolean.TRUE.equals(yeniDurum);
            paylasim.begenildiMi = begenildi;
            paylasim.begeniSayisi = Math.max(0L, paylasim.begeniSayisi + (begenildi ? 1 : -1));
            if (onGuncellendi != null) onGuncellendi.run();
            listeyiFiltreleVeGoster();
        });
    }

    private void favoriyiDegistir(AkisAdapter.Paylasim paylasim) {
        FirebaseUser kullanici = auth.getCurrentUser();
        if (kullanici == null) {
            Toast.makeText(requireContext(), "Favorilere eklemek için giriş yapmalısın.", Toast.LENGTH_SHORT).show();
            NavHostFragment.findNavController(this).navigate(R.id.giris_profil_ekrani);
            return;
        }

        DocumentReference favRef = db.collection("users").document(kullanici.getUid())
                .collection("favorites").document(paylasim.id);

        if (paylasim.favoriMi) {
            favRef.delete();
            Toast.makeText(requireContext(), "Favorilerden çıkarıldı.", Toast.LENGTH_SHORT).show();
        } else {
            Map<String, Object> veri = new HashMap<>();
            veri.put("tarih", System.currentTimeMillis());
            favRef.set(veri);
            Toast.makeText(requireContext(), "Favorilere eklendi.", Toast.LENGTH_SHORT).show();
        }
    }

    private void fotografiGaleriyeIndir(AkisAdapter.Paylasim paylasim) {
        if (TextUtils.isEmpty(paylasim.fotoBase64)) {
            Toast.makeText(requireContext(), "İndirilecek fotoğraf yok.", Toast.LENGTH_SHORT).show();
            return;
        }
        try {
            byte[] bytes = Base64.decode(paylasim.fotoBase64, Base64.DEFAULT);
            ContentValues values = new ContentValues();
            values.put(MediaStore.Images.Media.DISPLAY_NAME, "Kameri_" + System.currentTimeMillis() + ".jpg");
            values.put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg");
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                values.put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/Kameri");
            }
            Uri uri = requireContext().getContentResolver()
                    .insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values);
            if (uri != null) {
                try (OutputStream os = requireContext().getContentResolver().openOutputStream(uri)) {
                    if (os != null) {
                        os.write(bytes);
                        Toast.makeText(requireContext(), "Fotoğraf galeriye (Pictures/Kameri) kaydedildi.", Toast.LENGTH_LONG).show();
                    }
                }
            }
        } catch (Exception e) {
            Toast.makeText(requireContext(), "İndirme hatası: " + e.getLocalizedMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private static class YorumItem {
        String id;
        String yazarUid;
        String yazarAd;
        String metin;
        long tarih;
        long begeniSayisi;
        boolean begenildiMi;
        String ustYorumId;
        String yanitlananAd;
    }

    private void yorumPaneliniAc(AkisAdapter.Paylasim paylasim) {
        BottomSheetDialog sheet = new BottomSheetDialog(requireContext());
        BottomSheetYorumlarBinding sheetBinding = BottomSheetYorumlarBinding.inflate(getLayoutInflater());
        sheet.setContentView(sheetBinding.getRoot());

        final String[] aktifUstYorumId = {null};
        final String[] aktifYanitlananAd = {null};

        List<YorumItem> siraliYorumlar = new ArrayList<>();
        DocumentReference postRef = db.collection("posts").document(paylasim.id);
        float yogunluk = getResources().getDisplayMetrics().density;

        RecyclerView.Adapter<RecyclerView.ViewHolder> yorumAdapter = new RecyclerView.Adapter<RecyclerView.ViewHolder>() {
            @NonNull
            @Override
            public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
                View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_yorum, parent, false);
                return new RecyclerView.ViewHolder(v) {};
            }

            @Override
            public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
                YorumItem y = siraliYorumlar.get(position);
                View itemView = holder.itemView;

                TextView tvAvatar = itemView.findViewById(R.id.tv_avatar_harf);
                ImageView ivAvatar = itemView.findViewById(R.id.iv_yorum_avatar);
                TextView tvYazar = itemView.findViewById(R.id.tv_yorum_yazar);
                TextView tvZaman = itemView.findViewById(R.id.tv_yorum_zaman);
                TextView tvYanitEtiket = itemView.findViewById(R.id.tv_yanit_etiketi);
                TextView tvMetin = itemView.findViewById(R.id.tv_yorum_metin);
                MaterialButton btnBegen = itemView.findViewById(R.id.btn_yorum_begen);
                TextView btnYanitla = itemView.findViewById(R.id.btn_yorum_yanitla);
                TextView btnSil = itemView.findViewById(R.id.btn_yorum_sil);

                String guncelAd = (!TextUtils.isEmpty(y.yazarUid) && yazarAdOnbellek.containsKey(y.yazarUid))
                        ? yazarAdOnbellek.get(y.yazarUid)
                        : y.yazarAd;
                String ad = etiketNormalizeEt(guncelAd);
                String harfKaynak = ad.length() > 1 ? ad.substring(1) : ad;
                tvAvatar.setText(harfKaynak.substring(0, 1).toUpperCase(Locale.ROOT));

                if (!TextUtils.isEmpty(y.yazarUid) && avatarOnbellek.containsKey(y.yazarUid)) {
                    ivAvatar.setImageBitmap(avatarOnbellek.get(y.yazarUid));
                    ivAvatar.setVisibility(View.VISIBLE);
                    tvAvatar.setVisibility(View.GONE);
                } else {
                    ivAvatar.setVisibility(View.GONE);
                    tvAvatar.setVisibility(View.VISIBLE);
                }

                if (!TextUtils.isEmpty(y.yazarUid) && !avatarYuklenenler.contains(y.yazarUid)) {
                    avatarYuklenenler.add(y.yazarUid);
                    db.collection("users").document(y.yazarUid).get()
                            .addOnSuccessListener(userDoc -> {
                                boolean degisti = false;
                                String kAdi = userDoc.getString("kullaniciAdi");
                                String yeniAd = !TextUtils.isEmpty(kAdi) ? ("@" + kAdi.trim()) : "@kullanici";
                                yazarAdOnbellek.put(y.yazarUid, yeniAd);
                                degisti = true;
                                String base64 = userDoc.getString("profilFotoBase64");
                                if (!TextUtils.isEmpty(base64)) {
                                    try {
                                        byte[] bytes = Base64.decode(base64, Base64.DEFAULT);
                                        Bitmap bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.length);
                                        if (bmp != null) {
                                            avatarOnbellek.put(y.yazarUid, bmp);
                                            degisti = true;
                                        }
                                    } catch (Exception ignored) {
                                    }
                                }
                                if (degisti) {
                                    notifyDataSetChanged();
                                }
                            });
                }

                tvYazar.setText(ad);
                tvZaman.setText(zamanFarkiYaz(y.tarih));
                tvMetin.setText(y.metin != null ? y.metin : "");

                boolean yanitMi = !TextUtils.isEmpty(y.ustYorumId);
                int solBosluk = Math.round((yanitMi ? 36 : 4) * yogunluk);
                itemView.setPadding(solBosluk, itemView.getPaddingTop(), itemView.getPaddingRight(), itemView.getPaddingBottom());

                if (yanitMi && !TextUtils.isEmpty(y.yanitlananAd)) {
                    String etiket = etiketNormalizeEt(y.yanitlananAd);
                    tvYanitEtiket.setText(etiket);
                    tvYanitEtiket.setVisibility(View.VISIBLE);
                } else {
                    tvYanitEtiket.setVisibility(View.GONE);
                }

                btnBegen.setText(String.valueOf(Math.max(0L, y.begeniSayisi)));
                if (y.begenildiMi) {
                    btnBegen.setIconResource(R.drawable.ic_kalp_dolu);
                    btnBegen.setIconTint(ColorStateList.valueOf(Color.parseColor("#E11D48")));
                } else {
                    btnBegen.setIconResource(R.drawable.ic_kalp_bos);
                    btnBegen.setIconTint(btnBegen.getTextColors());
                }

                btnBegen.setOnClickListener(v -> yorumBegenisiniDegistir(postRef, y, this, sheet));

                btnYanitla.setOnClickListener(v -> {
                    aktifUstYorumId[0] = yanitMi ? y.ustYorumId : y.id;
                    aktifYanitlananAd[0] = ad;
                    sheetBinding.tvYanitBilgi.setText(ad + " kişisine yanıt veriliyor");
                    sheetBinding.yanitBilgiAlani.setVisibility(View.VISIBLE);
                    sheetBinding.etYorumYaz.requestFocus();
                });

                FirebaseUser mevcut = auth.getCurrentUser();
                boolean kendiYorumu = mevcut != null && mevcut.getUid().equals(y.yazarUid);
                btnSil.setVisibility(kendiYorumu ? View.VISIBLE : View.GONE);
                btnSil.setOnClickListener(v ->
                        new AlertDialog.Builder(requireContext())
                                .setTitle("Yorumu Sil")
                                .setMessage(yanitMi
                                        ? "Bu yanıtı silmek istediğine emin misin?"
                                        : "Bu yorumu ve altındaki yanıtları silmek istediğine emin misin?")
                                .setPositiveButton("Sil", (d, w) -> yorumuVeYanitlariniSil(postRef, y.id))
                                .setNegativeButton("Vazgeç", null)
                                .show()
                );
            }

            @Override
            public int getItemCount() {
                return siraliYorumlar.size();
            }
        };

        sheetBinding.rvYorumlar.setLayoutManager(new LinearLayoutManager(requireContext()));
        sheetBinding.rvYorumlar.setAdapter(yorumAdapter);

        sheetBinding.btnYanitIptal.setOnClickListener(v -> {
            aktifUstYorumId[0] = null;
            aktifYanitlananAd[0] = null;
            sheetBinding.yanitBilgiAlani.setVisibility(View.GONE);
        });

        ListenerRegistration dinleyici = postRef.collection("comments")
                .orderBy("tarih", Query.Direction.ASCENDING)
                .addSnapshotListener((snapshot, error) -> {
                    if (error != null || snapshot == null) return;

                    List<YorumItem> anaYorumlar = new ArrayList<>();
                    Map<String, List<YorumItem>> yanitHaritasi = new HashMap<>();
                    FirebaseUser kullanici = auth.getCurrentUser();

                    for (DocumentSnapshot doc : snapshot.getDocuments()) {
                        YorumItem y = new YorumItem();
                        y.id = doc.getId();
                        y.yazarUid = doc.getString("yazarUid");
                        y.yazarAd = etiketNormalizeEt(doc.getString("yazarAd"));
                        y.metin = doc.getString("metin");
                        Long t = doc.getLong("tarih");
                        y.tarih = t != null ? t : 0L;
                        Long b = doc.getLong("begeniSayisi");
                        y.begeniSayisi = b != null ? Math.max(0L, b) : 0L;
                        y.ustYorumId = doc.getString("ustYorumId");
                        y.yanitlananAd = etiketNormalizeEt(doc.getString("yanitlananAd"));

                        if (TextUtils.isEmpty(y.ustYorumId)) {
                            anaYorumlar.add(y);
                        } else {
                            List<YorumItem> altListe = yanitHaritasi.get(y.ustYorumId);
                            if (altListe == null) {
                                altListe = new ArrayList<>();
                                yanitHaritasi.put(y.ustYorumId, altListe);
                            }
                            altListe.add(y);
                        }

                        if (kullanici != null) {
                            postRef.collection("comments").document(y.id)
                                    .collection("likes").document(kullanici.getUid())
                                    .get()
                                    .addOnSuccessListener(likeDoc -> {
                                        y.begenildiMi = likeDoc.exists();
                                        yorumAdapter.notifyDataSetChanged();
                                    });
                        }
                    }

                    siraliYorumlar.clear();
                    for (YorumItem ana : anaYorumlar) {
                        siraliYorumlar.add(ana);
                        List<YorumItem> altlar = yanitHaritasi.get(ana.id);
                        if (altlar != null) {
                            siraliYorumlar.addAll(altlar);
                        }
                    }

                    yorumAdapter.notifyDataSetChanged();
                    sheetBinding.tvYorumSayisi.setText(String.valueOf(siraliYorumlar.size()));
                    sheetBinding.tvYorumBos.setVisibility(siraliYorumlar.isEmpty() ? View.VISIBLE : View.GONE);

                    paylasim.yorumSayisi = siraliYorumlar.size();
                    listeyiFiltreleVeGoster();
                });

        sheetBinding.btnYorumGonder.setOnClickListener(v -> {
            FirebaseUser kullanici = auth.getCurrentUser();
            if (kullanici == null) {
                Toast.makeText(requireContext(), "Yorum için giriş yapmalısın.", Toast.LENGTH_SHORT).show();
                sheet.dismiss();
                NavHostFragment.findNavController(this).navigate(R.id.giris_profil_ekrani);
                return;
            }
            String metin = sheetBinding.etYorumYaz.getText() != null
                    ? sheetBinding.etYorumYaz.getText().toString().trim() : "";
            if (TextUtils.isEmpty(metin)) return;

            String gonderilecekUstId = aktifUstYorumId[0];
            String gonderilecekYanitAd = aktifYanitlananAd[0];

            sheetBinding.etYorumYaz.setText("");
            aktifUstYorumId[0] = null;
            aktifYanitlananAd[0] = null;
            sheetBinding.yanitBilgiAlani.setVisibility(View.GONE);

            kullaniciAdiniAl(kullanici, yazarAd -> {
                Map<String, Object> yorum = new HashMap<>();
                yorum.put("yazarUid", kullanici.getUid());
                yorum.put("yazarAd", "@" + yazarAd);
                yorum.put("metin", metin);
                yorum.put("tarih", System.currentTimeMillis());
                yorum.put("begeniSayisi", 0L);
                if (!TextUtils.isEmpty(gonderilecekUstId)) {
                    yorum.put("ustYorumId", gonderilecekUstId);
                    yorum.put("yanitlananAd", gonderilecekYanitAd);
                }
                postRef.collection("comments").add(yorum);
            });
        });

        sheet.setOnDismissListener(d -> dinleyici.remove());
        sheet.show();
    }

    private void yorumuVeYanitlariniSil(DocumentReference postRef, String yorumId) {
        postRef.collection("comments")
                .whereEqualTo("ustYorumId", yorumId)
                .get()
                .addOnSuccessListener(snapshot -> {
                    WriteBatch batch = db.batch();
                    batch.delete(postRef.collection("comments").document(yorumId));
                    for (DocumentSnapshot doc : snapshot.getDocuments()) {
                        batch.delete(doc.getReference());
                    }
                    batch.commit();
                });
    }

    private void yorumBegenisiniDegistir(DocumentReference postRef, YorumItem yorum,
                                         RecyclerView.Adapter<?> yorumAdapter, BottomSheetDialog sheet) {
        FirebaseUser kullanici = auth.getCurrentUser();
        if (kullanici == null) {
            Toast.makeText(requireContext(), "Beğenmek için giriş yapmalısın.", Toast.LENGTH_SHORT).show();
            sheet.dismiss();
            NavHostFragment.findNavController(this).navigate(R.id.giris_profil_ekrani);
            return;
        }
        DocumentReference yorumRef = postRef.collection("comments").document(yorum.id);
        DocumentReference likeRef = yorumRef.collection("likes").document(kullanici.getUid());

        db.runTransaction(transaction -> {
            DocumentSnapshot ySnap = transaction.get(yorumRef);
            DocumentSnapshot lSnap = transaction.get(likeRef);
            Long mevcut = ySnap.getLong("begeniSayisi");
            long guvenliMevcut = mevcut != null ? Math.max(0L, mevcut) : 0L;

            if (lSnap.exists()) {
                transaction.delete(likeRef);
                transaction.update(yorumRef, "begeniSayisi", Math.max(0L, guvenliMevcut - 1));
                return false;
            } else {
                Map<String, Object> veri = new HashMap<>();
                veri.put("tarih", System.currentTimeMillis());
                transaction.set(likeRef, veri);
                transaction.update(yorumRef, "begeniSayisi", guvenliMevcut + 1);
                return true;
            }
        }).addOnSuccessListener(yeniDurum -> {
            yorum.begenildiMi = Boolean.TRUE.equals(yeniDurum);
            yorumAdapter.notifyDataSetChanged();
        });
    }

    private String zamanFarkiYaz(long tarihMs) {
        if (tarihMs <= 0) return "";
        long farkSn = Math.max(0, (System.currentTimeMillis() - tarihMs) / 1000);
        if (farkSn < 60) return "Az önce";
        long farkDk = farkSn / 60;
        if (farkDk < 60) return farkDk + " dk";
        long farkSa = farkDk / 60;
        if (farkSa < 24) return farkSa + " sa";
        long farkGun = farkSa / 24;
        return farkGun + " gün";
    }

    private interface AdCallback {
        void onAdHazir(String ad);
    }

    private void kullaniciAdiniAl(FirebaseUser kullanici, AdCallback callback) {
        String varsayilan = kullanici.getEmail() != null ? kullanici.getEmail().split("@")[0] : "kullanici";
        db.collection("users").document(kullanici.getUid()).get()
                .addOnCompleteListener(task -> {
                    String ad = varsayilan;
                    if (task.isSuccessful() && task.getResult() != null) {
                        String kullaniciAdi = task.getResult().getString("kullaniciAdi");
                        if (!TextUtils.isEmpty(kullaniciAdi)) {
                            ad = kullaniciAdi.trim();
                        }
                    }
                    callback.onAdHazir(ad);
                });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        takip.durdur();
        binding = null;
    }
}