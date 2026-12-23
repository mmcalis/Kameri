package com.kameri.app.ui;

import android.animation.ArgbEvaluator;
import android.animation.ValueAnimator;
import android.app.AlertDialog;
import android.app.Dialog;
import android.content.ContentValues;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.provider.MediaStore;
import android.text.InputType;
import android.text.TextUtils;
import android.util.Base64;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.FrameLayout;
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
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;
import androidx.navigation.fragment.NavHostFragment;
import androidx.palette.graphics.Palette;
import androidx.recyclerview.widget.StaggeredGridLayoutManager;

import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.firebase.auth.AuthCredential;
import com.google.firebase.auth.EmailAuthProvider;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.SetOptions;
import com.google.firebase.firestore.WriteBatch;
import com.kameri.app.R;
import com.kameri.app.databinding.FragmentGirisProfilBinding;
import com.kameri.app.databinding.ItemAkisPaylasimBinding;
import com.kameri.app.util.KayitliHesapYoneticisi;
import com.kameri.app.util.TakipServisi;
import com.kameri.app.util.TemaYoneticisi;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public class GirisProfilFragment extends Fragment {

    public static final String ARG_HEDEF_UID = "hedefUid";

    private FragmentGirisProfilBinding binding;
    private FirebaseAuth auth;
    private FirebaseFirestore db;
    private AkisAdapter paylasimAdapter;
    private AkisTakipYoneticisi takip;

    private final List<AkisAdapter.Paylasim> tumProfilPaylasimlari = new ArrayList<>();
    private final List<AkisAdapter.Paylasim> favoriPaylasimlar = new ArrayList<>();
    private final Set<String> favoriIdleri = new HashSet<>();
    private final Set<String> profilRenkPaleti = new LinkedHashSet<>();
    @Nullable private String seciliRenkHex = null;
    @Nullable private Bitmap profilSahibiAvatar = null;
    private String profilSahibiEtiket = "@kullanici";
    @Nullable private ValueAnimator temaAnimasyonu;
    @Nullable private TextView btnProfildenPaylas;

    @Nullable private LinearLayout profilSekmeSatiri;
    @Nullable private TextView btnSekmePaylasimlar;
    @Nullable private TextView btnSekmeFavoriler;
    private boolean favorilerSekmesiAcik = false;
    private int favoriYuklemeSayaci = 0;

    private String mevcutKullaniciAdi = "";
    private String hedefUid;
    private boolean baskasininProfili = false;
    private boolean ayarlarAcik = false;

    private final ActivityResultLauncher<String> profilFotoSecici =
            registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
                if (uri != null && !baskasininProfili) {
                    profilFotosuGuncelle(uri);
                }
            });

    private final ActivityResultLauncher<String> paylasimFotoSecici =
            registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
                if (uri != null && !baskasininProfili) {
                    paylasimDiyalogunuAc(uri);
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

        hedefUid = getArguments() != null ? getArguments().getString(ARG_HEDEF_UID) : null;

        paylasimAdapter = new AkisAdapter(new AkisAdapter.EtkilesimDinleyici() {
            @Override
            public void onKartTiklandi(AkisAdapter.Paylasim paylasim) {
                paylasimOnizlemeAc(paylasim);
            }

            @Override
            public void onSilTiklandi(AkisAdapter.Paylasim paylasim) {
                paylasimiSilOnayla(paylasim, null);
            }

            @Override
            public void onFavoriKaldirTiklandi(AkisAdapter.Paylasim paylasim) {
                favoridenKaldirOnayla(paylasim);
            }
        });

        StaggeredGridLayoutManager layoutManager =
                new StaggeredGridLayoutManager(2, StaggeredGridLayoutManager.VERTICAL);
        layoutManager.setGapStrategy(StaggeredGridLayoutManager.GAP_HANDLING_MOVE_ITEMS_BETWEEN_SPANS);
        binding.rvProfilPaylasimlar.setLayoutManager(layoutManager);
        binding.rvProfilPaylasimlar.setAdapter(paylasimAdapter);

        profildenPaylasimButonunuEkle();

        takip = new AkisTakipYoneticisi(requireContext(), () -> {
            if (binding == null) return;
            String aktifUid = goruntulenenUid();
            if (!TextUtils.isEmpty(aktifUid)) {
                takipSayilariniGoster(aktifUid);
            }
        });

        binding.alanTakipci.setOnClickListener(v -> takipListesiniAc(goruntulenenUid(), true));
        binding.alanTakip.setOnClickListener(v -> takipListesiniAc(goruntulenenUid(), false));

        binding.btnProfilAyarlar.setColorFilter(TemaYoneticisi.anaMetinRengi(requireContext()));
        binding.btnProfilAyarlar.setOnClickListener(v -> ayarlarMenusunuAc());
        binding.btnAyarlardanDon.setOnClickListener(v -> ayarlarGorunumunuAyarla(false));

        binding.btnGirisYap.setOnClickListener(v -> girisYap());
        binding.btnSifremiUnuttum.setOnClickListener(v -> girisEkranindanSifreSifirla());
        binding.btnKayitEkraninaGit.setOnClickListener(v ->
                NavHostFragment.findNavController(this).navigate(R.id.giristen_kayita));

        binding.btnAdGuncelle.setOnClickListener(v -> profiliKaydet());
        binding.btnFotoDegistir.setOnClickListener(v -> profilFotoSecici.launch("image/*"));
        binding.profilFotoKutusu.setOnClickListener(v -> {
            if (!baskasininProfili) {
                profilFotoSecici.launch("image/*");
            }
        });
        binding.btnSifreDegistir.setOnClickListener(v -> sifreDegistirDiyalogAc());
        binding.btnEpostaDogrula.setOnClickListener(v -> epostaDogrulamaGonder());
        binding.btnSifreSifirla.setOnClickListener(v -> sifreSifirlaGonder());
        binding.btnHesapDegistir.setOnClickListener(v -> hesapDegistirDiyalogAc());
        binding.btnCikisYap.setOnClickListener(v -> {
            auth.signOut();
            ayarlarAcik = false;
            favorilerSekmesiAcik = false;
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

    private void profildenPaylasimButonunuEkle() {
        if (binding == null) return;
        ViewGroup parent = (ViewGroup) binding.paylasimlarBaslik.getParent();
        if (parent == null) return;

        int index = parent.indexOfChild(binding.paylasimlarBaslik);
        if (index < 0) return;

        Context ctx = requireContext();
        float d = getResources().getDisplayMetrics().density;
        ViewGroup.MarginLayoutParams eskiLp =
                (ViewGroup.MarginLayoutParams) binding.paylasimlarBaslik.getLayoutParams();

        LinearLayout baslikSatiri = new LinearLayout(ctx);
        baslikSatiri.setOrientation(LinearLayout.HORIZONTAL);
        baslikSatiri.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams satirLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        satirLp.topMargin = eskiLp != null ? eskiLp.topMargin : Math.round(14 * d);
        satirLp.bottomMargin = Math.round(8 * d);

        parent.removeViewAt(index);
        LinearLayout.LayoutParams baslikLp = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        baslikSatiri.addView(binding.paylasimlarBaslik, baslikLp);

        int boyut = Math.round(34 * d);
        TextView btnArti = new TextView(ctx);
        btnArti.setText("+");
        btnArti.setGravity(Gravity.CENTER);
        btnArti.setTextSize(20f);
        btnArti.setTypeface(null, Typeface.BOLD);
        btnArti.setTextColor(TemaYoneticisi.vurguUstuRengi(ctx));
        btnArti.setContentDescription("Akışa Yeni Paylaşım Ekle");
        GradientDrawable artiBg = new GradientDrawable();
        artiBg.setShape(GradientDrawable.OVAL);
        artiBg.setColor(TemaYoneticisi.vurguZemini(ctx));
        btnArti.setBackground(artiBg);
        btnArti.setOnClickListener(v -> profildenPaylasimBaslat());

        baslikSatiri.addView(btnArti, new LinearLayout.LayoutParams(boyut, boyut));
        parent.addView(baslikSatiri, index, satirLp);
        btnProfildenPaylas = btnArti;

        LinearLayout sekmeSatiri = new LinearLayout(ctx);
        sekmeSatiri.setOrientation(LinearLayout.HORIZONTAL);
        sekmeSatiri.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams sekmeLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        sekmeLp.bottomMargin = Math.round(10 * d);

        TextView tvPaylasim = new TextView(ctx);
        tvPaylasim.setText("Paylaşımlarım");
        tvPaylasim.setTextSize(13f);
        tvPaylasim.setTypeface(null, Typeface.BOLD);
        tvPaylasim.setGravity(Gravity.CENTER);
        tvPaylasim.setPadding(Math.round(14 * d), Math.round(7 * d), Math.round(14 * d), Math.round(7 * d));
        tvPaylasim.setOnClickListener(v -> {
            if (!favorilerSekmesiAcik) return;
            favorilerSekmesiAcik = false;
            sekmeGorunumunuGuncelle();
            profilPaylasimlariniFiltrele();
        });

        TextView tvFavori = new TextView(ctx);
        tvFavori.setText("Favorilerim");
        tvFavori.setTextSize(13f);
        tvFavori.setTypeface(null, Typeface.BOLD);
        tvFavori.setGravity(Gravity.CENTER);
        tvFavori.setPadding(Math.round(14 * d), Math.round(7 * d), Math.round(14 * d), Math.round(7 * d));
        tvFavori.setOnClickListener(v -> {
            if (favorilerSekmesiAcik) return;
            favorilerSekmesiAcik = true;
            sekmeGorunumunuGuncelle();
            profilPaylasimlariniFiltrele();
        });

        LinearLayout.LayoutParams btnLp1 = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        btnLp1.setMarginEnd(Math.round(8 * d));
        sekmeSatiri.addView(tvPaylasim, btnLp1);
        sekmeSatiri.addView(tvFavori, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        parent.addView(sekmeSatiri, index + 1, sekmeLp);
        profilSekmeSatiri = sekmeSatiri;
        btnSekmePaylasimlar = tvPaylasim;
        btnSekmeFavoriler = tvFavori;
        sekmeGorunumunuGuncelle();
    }

    private void sekmeGorunumunuGuncelle() {
        if (!isAdded() || btnSekmePaylasimlar == null || btnSekmeFavoriler == null) return;
        Context ctx = requireContext();
        float d = getResources().getDisplayMetrics().density;
        sekmeButonunuBoya(btnSekmePaylasimlar, !favorilerSekmesiAcik, ctx, d);
        sekmeButonunuBoya(btnSekmeFavoriler, favorilerSekmesiAcik, ctx, d);
    }

    private void sekmeButonunuBoya(TextView tv, boolean secili, Context ctx, float d) {
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(18 * d);
        if (secili) {
            bg.setColor(TemaYoneticisi.vurguZemini(ctx));
            tv.setTextColor(TemaYoneticisi.vurguUstuRengi(ctx));
        } else {
            bg.setColor(TemaYoneticisi.kartZemini(ctx));
            bg.setStroke(Math.round(1 * d), TemaYoneticisi.kenarlikRengi(ctx));
            tv.setTextColor(TemaYoneticisi.anaMetinRengi(ctx));
        }
        tv.setBackground(bg);
    }

    private void profildenPaylasimBaslat() {
        FirebaseUser kullanici = auth.getCurrentUser();
        if (kullanici == null || baskasininProfili) return;

        if (!TextUtils.isEmpty(mevcutKullaniciAdi)) {
            paylasimFotoSecici.launch("image/*");
            return;
        }

        db.collection("users").document(kullanici.getUid()).get()
                .addOnSuccessListener(doc -> {
                    if (binding == null) return;
                    String kAdi = doc.getString("kullaniciAdi");
                    if (TextUtils.isEmpty(kAdi)) {
                        Toast.makeText(requireContext(),
                                "Paylaşım yapmak için önce bir kullanıcı adı (@nickname) belirlemelisin.",
                                Toast.LENGTH_LONG).show();
                        ayarlarGorunumunuAyarla(true);
                    } else {
                        mevcutKullaniciAdi = kAdi.trim();
                        paylasimFotoSecici.launch("image/*");
                    }
                })
                .addOnFailureListener(e ->
                        Toast.makeText(requireContext(), "Profil kontrol edilemedi: " + e.getLocalizedMessage(), Toast.LENGTH_SHORT).show());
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
                    String notMetni = etNot.getText() != null ? etNot.getText().toString().trim() : "";
                    String konum = etKonum.getText() != null ? etKonum.getText().toString().trim() : "";
                    paylasimiGonder(fotoUri, notMetni, konum);
                })
                .setNegativeButton("İptal", null)
                .show();
    }

    private void paylasimiGonder(Uri fotoUri, String notMetni, String konumAdi) {
        FirebaseUser kullanici = auth.getCurrentUser();
        if (kullanici == null) return;
        Context appContext = requireContext().getApplicationContext();

        yukleniyorAyarla(true);
        new Thread(() -> {
            Bitmap kucuk = uriKucukBitmapOku(appContext, fotoUri);
            if (kucuk == null) {
                if (getActivity() != null) {
                    getActivity().runOnUiThread(() -> {
                        yukleniyorAyarla(false);
                        Toast.makeText(appContext, "Fotoğraf okunamadı.", Toast.LENGTH_SHORT).show();
                    });
                }
                return;
            }

            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            kucuk.compress(Bitmap.CompressFormat.JPEG, 70, baos);
            String base64Foto = Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP);

            Palette palette = Palette.from(kucuk).generate();
            String aiEtiketler = bitmaptenEtiketCikar(kucuk);
            kucuk.recycle();

            int varsayilan = Color.parseColor("#18181B");
            int baskinRenk = palette.getVibrantColor(palette.getDominantColor(varsayilan));
            String renkHex = String.format("#%06X", (0xFFFFFF & baskinRenk));

            String yazarAd = !TextUtils.isEmpty(mevcutKullaniciAdi)
                    ? ("@" + mevcutKullaniciAdi)
                    : profilSahibiEtiket;

            Map<String, Object> post = new HashMap<>();
            post.put("yazarUid", kullanici.getUid());
            post.put("yazarAd", yazarAd);
            post.put("fotoBase64", base64Foto);
            post.put("baskinRenkHex", renkHex);
            post.put("aiEtiketler", aiEtiketler);
            post.put("notMetni", notMetni);
            post.put("konumAdi", konumAdi);
            post.put("begeniSayisi", 0L);
            post.put("tarih", System.currentTimeMillis());

            db.collection("posts").add(post)
                    .addOnSuccessListener(ref -> {
                        if (getActivity() != null) {
                            getActivity().runOnUiThread(() -> {
                                yukleniyorAyarla(false);
                                Toast.makeText(appContext, "Anı akışta paylaşıldı!", Toast.LENGTH_SHORT).show();
                                if (isAdded() && binding != null) {
                                    kullaniciPaylasimlariniYukle(kullanici.getUid());
                                }
                            });
                        }
                    })
                    .addOnFailureListener(e -> {
                        if (getActivity() != null) {
                            getActivity().runOnUiThread(() -> {
                                yukleniyorAyarla(false);
                                Toast.makeText(appContext, "Paylaşım hatası: " + e.getLocalizedMessage(), Toast.LENGTH_SHORT).show();
                            });
                        }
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

    private String bitmaptenEtiketCikar(Bitmap bmp) {
        int w = bmp.getWidth();
        int h = bmp.getHeight();
        int adimX = Math.max(1, w / 16);
        int adimY = Math.max(1, h / 16);

        float toplamParlaklik = 0f;
        int toplamPiksel = 0, koyuPiksel = 0, maviPiksel = 0, yesilPiksel = 0, sicakPiksel = 0, beyazPiksel = 0;
        float[] hsv = new float[3];

        for (int y = 0; y < h; y += adimY) {
            for (int x = 0; x < w; x += adimX) {
                Color.colorToHSV(bmp.getPixel(x, y), hsv);
                toplamParlaklik += hsv[2];
                toplamPiksel++;
                if (hsv[2] < 0.28f) koyuPiksel++;
                if (hsv[2] > 0.82f && hsv[1] < 0.18f) beyazPiksel++;
                if (hsv[1] > 0.22f && hsv[2] > 0.20f) {
                    if (hsv[0] >= 180f && hsv[0] <= 260f) maviPiksel++;
                    else if (hsv[0] >= 70f && hsv[0] < 170f) yesilPiksel++;
                    else if (hsv[0] < 55f || hsv[0] >= 335f) sicakPiksel++;
                }
            }
        }
        if (toplamPiksel == 0) return "";
        StringBuilder sb = new StringBuilder();
        if ((toplamParlaklik / toplamPiksel) < 0.36f || ((float) koyuPiksel / toplamPiksel) > 0.45f) {
            sb.append("gece karanlık akşam yıldız ışık ");
        } else if ((toplamParlaklik / toplamPiksel) > 0.62f) {
            sb.append("gündüz aydınlık güneş ");
        }
        if ((float) maviPiksel / toplamPiksel > 0.22f) sb.append("mavi gökyüzü deniz bulut ");
        if ((float) yesilPiksel / toplamPiksel > 0.20f) sb.append("doğa yeşil ağaç orman manzara ");
        if ((float) sicakPiksel / toplamPiksel > 0.24f) sb.append("sonbahar gün batımı sıcak turuncu sarı kırmızı ");
        if ((float) beyazPiksel / toplamPiksel > 0.35f) sb.append("beyaz kar kış afiş belge ");
        return sb.toString();
    }

    private void favoridenKaldirOnayla(AkisAdapter.Paylasim paylasim) {
        FirebaseUser kullanici = auth.getCurrentUser();
        if (kullanici == null) return;

        new AlertDialog.Builder(requireContext())
                .setTitle("Favorilerden Kaldır")
                .setMessage("Bu görseli favorilerinden kaldırmak istediğine emin misin?")
                .setPositiveButton("Kaldır", (d, w) -> {
                    db.collection("users").document(kullanici.getUid())
                            .collection("favorites").document(paylasim.id)
                            .delete()
                            .addOnSuccessListener(unused -> {
                                if (!isAdded()) return;
                                paylasim.favoriMi = false;
                                favoriIdleri.remove(paylasim.id);
                                favoriPaylasimlar.removeIf(item -> paylasim.id.equals(item.id));
                                profilPaylasimlariniFiltrele();
                                Toast.makeText(requireContext(), "Favorilerden kaldırıldı.", Toast.LENGTH_SHORT).show();
                            });
                })
                .setNegativeButton("Vazgeç", null)
                .show();
    }

    private void paylasimiSilOnayla(AkisAdapter.Paylasim paylasim, @Nullable BottomSheetDialog kapatilacakSheet) {
        FirebaseUser kullanici = auth.getCurrentUser();
        if (kullanici == null || !kullanici.getUid().equals(paylasim.yazarUid)) {
            Toast.makeText(requireContext(), "Yalnızca kendi paylaşımlarını silebilirsin.", Toast.LENGTH_SHORT).show();
            return;
        }

        new AlertDialog.Builder(requireContext())
                .setTitle("Paylaşımı Sil")
                .setMessage("Bu görseli profilinden ve herkesin akışından kalıcı olarak silmek istediğine emin misin?")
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
        Runnable silmeSonrasi = () -> {
            if (!isAdded()) return;
            Toast.makeText(requireContext(), "Paylaşım silindi.", Toast.LENGTH_SHORT).show();
            kullaniciPaylasimlariniYukle(kullanici.getUid());
            favoriPaylasimlariYukle(kullanici.getUid());
        };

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
                                            .addOnSuccessListener(u -> silmeSonrasi.run())
                                            .addOnFailureListener(e ->
                                                    Toast.makeText(requireContext(), "Silme hatası: " + e.getLocalizedMessage(), Toast.LENGTH_SHORT).show());
                                })
                                .addOnFailureListener(e ->
                                        postRef.delete().addOnSuccessListener(u -> silmeSonrasi.run())))
                .addOnFailureListener(e ->
                        postRef.delete()
                                .addOnSuccessListener(u -> silmeSonrasi.run())
                                .addOnFailureListener(err ->
                                        Toast.makeText(requireContext(), "Silme hatası: " + err.getLocalizedMessage(), Toast.LENGTH_SHORT).show()));
    }

    private void ayarlarMenusunuAc() {
        Context ctx = requireContext();
        BottomSheetDialog sheet = new BottomSheetDialog(ctx);
        float density = getResources().getDisplayMetrics().density;
        int pad = Math.round(16 * density);

        LinearLayout kok = new LinearLayout(ctx);
        kok.setOrientation(LinearLayout.VERTICAL);
        kok.setPadding(pad, pad, pad, pad);

        TextView baslik = new TextView(ctx);
        baslik.setText("Hesap ve Ayarlar");
        baslik.setTextSize(16f);
        baslik.setTypeface(null, Typeface.BOLD);
        baslik.setTextColor(TemaYoneticisi.anaMetinRengi(ctx));
        baslik.setPadding(Math.round(4 * density), 0, 0, Math.round(10 * density));
        kok.addView(baslik);

        String temaButonMetni = TemaYoneticisi.karanlikModMu(ctx)
                ? "Açık Moda Geç"
                : "Karanlık Moda Geç";
        kok.addView(menuButonuOlustur(temaButonMetni, false, v -> {
            sheet.dismiss();
            TemaYoneticisi.tekTiklaDegistir(ctx);
        }));

        kok.addView(menuButonuOlustur("Profili Düzenle ve Güvenlik", false, v -> {
            sheet.dismiss();
            ayarlarGorunumunuAyarla(true);
        }));

        kok.addView(menuButonuOlustur("Hesap Değiştir", false, v -> {
            sheet.dismiss();
            hesapDegistirDiyalogAc();
        }));

        kok.addView(menuButonuOlustur("Çıkış Yap", true, v -> {
            sheet.dismiss();
            auth.signOut();
            ayarlarAcik = false;
            favorilerSekmesiAcik = false;
            binding.etSifre.setText("");
            durumGoster("Çıkış yapıldı.");
            ekraniGuncelle();
        }));

        sheet.setContentView(kok);
        sheet.show();
    }

    private MaterialButton menuButonuOlustur(String metin, boolean kirmizi, View.OnClickListener tiklama) {
        Context ctx = requireContext();
        MaterialButton btn = new MaterialButton(ctx, null,
                com.google.android.material.R.attr.materialButtonOutlinedStyle);
        btn.setText(metin);
        btn.setAllCaps(false);
        btn.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
        int kirmiziRenk = TemaYoneticisi.karanlikModMu(ctx)
                ? Color.parseColor("#F87171")
                : Color.parseColor("#DC2626");
        btn.setTextColor(kirmizi ? kirmiziRenk : TemaYoneticisi.anaMetinRengi(ctx));
        btn.setStrokeColor(ColorStateList.valueOf(TemaYoneticisi.kenarlikRengi(ctx)));
        btn.setOnClickListener(tiklama);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = Math.round(8 * getResources().getDisplayMetrics().density);
        btn.setLayoutParams(lp);
        return btn;
    }

    private void ayarlarGorunumunuAyarla(boolean acik) {
        ayarlarAcik = acik;
        if (binding == null) return;
        binding.profilVitrinAlani.setVisibility(acik ? View.GONE : View.VISIBLE);
        binding.ayarlarBolumu.setVisibility(acik ? View.VISIBLE : View.GONE);
    }

    @Nullable
    private String goruntulenenUid() {
        FirebaseUser kullanici = auth.getCurrentUser();
        if (!TextUtils.isEmpty(hedefUid)) {
            return hedefUid;
        }
        return kullanici != null ? kullanici.getUid() : null;
    }

    private void profilYaziRenkleriniGuncelle(Context ctx) {
        if (binding == null) return;
        int anaYazi = TemaYoneticisi.anaMetinRengi(ctx);
        int ikincilYazi = TemaYoneticisi.ikincilMetinRengi(ctx);

        binding.tvProfilKullaniciAdi.setTextColor(anaYazi);
        binding.tvProfilAd.setTextColor(ikincilYazi);
        binding.tvProfilBiyografi.setTextColor(anaYazi);
        binding.tvGonderiSayisi.setTextColor(anaYazi);
        binding.tvTakipciSayisi.setTextColor(anaYazi);
        binding.tvTakipSayisi.setTextColor(anaYazi);
        binding.paylasimlarBaslik.setTextColor(anaYazi);
        binding.tvProfilPaylasimBos.setTextColor(ikincilYazi);
        binding.btnProfilAyarlar.setColorFilter(anaYazi);

        altEtiketleriRenklendir(binding.alanTakipci, binding.tvTakipciSayisi, ikincilYazi);
        altEtiketleriRenklendir(binding.alanTakip, binding.tvTakipSayisi, ikincilYazi);
        if (binding.tvGonderiSayisi.getParent() instanceof ViewGroup) {
            altEtiketleriRenklendir((ViewGroup) binding.tvGonderiSayisi.getParent(),
                    binding.tvGonderiSayisi, ikincilYazi);
        }
        altEtiketleriRenklendir(binding.renkPaletiAlani, null, ikincilYazi);
        sekmeGorunumunuGuncelle();
    }

    private void altEtiketleriRenklendir(@Nullable ViewGroup grup, @Nullable View haricView, int renk) {
        if (grup == null) return;
        for (int i = 0; i < grup.getChildCount(); i++) {
            View child = grup.getChildAt(i);
            if (child instanceof TextView && child != haricView) {
                ((TextView) child).setTextColor(renk);
            }
        }
    }

    private void ekraniGuncelle() {
        if (binding == null || !isAdded()) return;
        Context ctx = requireContext();
        profilYaziRenkleriniGuncelle(ctx);
        takip.kullaniciyiEsitle();
        FirebaseUser kullanici = auth.getCurrentUser();
        baskasininProfili = !TextUtils.isEmpty(hedefUid)
                && (kullanici == null || !hedefUid.equals(kullanici.getUid()));

        paylasimAdapter.setProfilSilButonuGoster(!baskasininProfili);

        if (!baskasininProfili && kullanici == null) {
            temaAnimasyonunuDurdur();
            binding.girisAlani.setVisibility(View.VISIBLE);
            binding.profilAlani.setVisibility(View.GONE);
            binding.profilScroll.setBackgroundColor(TemaYoneticisi.zeminRengi(ctx));
            kayitliHesaplariGoster();
            return;
        }

        binding.girisAlani.setVisibility(View.GONE);
        binding.profilAlani.setVisibility(View.VISIBLE);

        String uid = goruntulenenUid();
        if (TextUtils.isEmpty(uid)) return;

        seciliRenkHex = null;

        if (baskasininProfili) {
            ayarlarAcik = false;
            favorilerSekmesiAcik = false;
            binding.profilVitrinAlani.setVisibility(View.VISIBLE);
            binding.ayarlarBolumu.setVisibility(View.GONE);
            binding.btnProfilAyarlar.setVisibility(View.GONE);
            binding.btnProfilTakip.setVisibility(View.VISIBLE);
            if (btnProfildenPaylas != null) btnProfildenPaylas.setVisibility(View.GONE);
            if (profilSekmeSatiri != null) profilSekmeSatiri.setVisibility(View.GONE);

            AkisAdapter.Paylasim sahte = new AkisAdapter.Paylasim();
            sahte.yazarUid = uid;
            sahte.benimPaylasimim = false;
            takip.detayButonunuBagla(binding.btnProfilTakip, sahte);
        } else {
            binding.btnProfilAyarlar.setVisibility(View.VISIBLE);
            binding.btnProfilTakip.setVisibility(View.GONE);
            if (btnProfildenPaylas != null) btnProfildenPaylas.setVisibility(View.VISIBLE);
            if (profilSekmeSatiri != null) profilSekmeSatiri.setVisibility(View.VISIBLE);
            ayarlarGorunumunuAyarla(ayarlarAcik);

            binding.tvProfilEposta.setText(kullanici.getEmail() != null ? kullanici.getEmail() : "");
            boolean dogrulandi = kullanici.isEmailVerified();
            binding.tvEpostaDurum.setText(dogrulandi ? "E-posta doğrulandı" : "E-posta doğrulanmadı");
            binding.btnEpostaDogrula.setVisibility(dogrulandi ? View.GONE : View.VISIBLE);

            favoriPaylasimlariYukle(uid);
        }

        kullaniciBilgisiniYukle(uid, kullanici);
        takipSayilariniGoster(uid);
        kullaniciPaylasimlariniYukle(uid);
    }

    private void favoriPaylasimlariYukle(String uid) {
        final int istekNo = ++favoriYuklemeSayaci;
        FirebaseUser aktif = auth.getCurrentUser();
        db.collection("users").document(uid).collection("favorites")
                .orderBy("tarih", Query.Direction.DESCENDING)
                .get()
                .addOnSuccessListener(favSnap -> {
                    if (binding == null || !isAdded() || istekNo != favoriYuklemeSayaci) return;
                    favoriIdleri.clear();
                    List<DocumentSnapshot> favDocs = favSnap.getDocuments();
                    if (favDocs.isEmpty()) {
                        favoriPaylasimlar.clear();
                        if (favorilerSekmesiAcik) profilPaylasimlariniFiltrele();
                        return;
                    }

                    Map<String, AkisAdapter.Paylasim> tekilHarita = new LinkedHashMap<>();
                    final int[] kalan = {favDocs.size()};

                    for (DocumentSnapshot favDoc : favDocs) {
                        String postId = favDoc.getId();
                        favoriIdleri.add(postId);
                        tekilHarita.put(postId, null);

                        db.collection("posts").document(postId).get()
                                .addOnCompleteListener(task -> {
                                    if (istekNo != favoriYuklemeSayaci) return;
                                    if (task.isSuccessful() && task.getResult() != null && task.getResult().exists()) {
                                        DocumentSnapshot doc = task.getResult();
                                        AkisAdapter.Paylasim p = new AkisAdapter.Paylasim();
                                        p.id = doc.getId();
                                        p.yazarUid = doc.getString("yazarUid");
                                        p.benimPaylasimim = aktif != null && !TextUtils.isEmpty(p.yazarUid)
                                                && aktif.getUid().equals(p.yazarUid);
                                        String hamAd = doc.getString("yazarAd");
                                        p.yazarAd = (!TextUtils.isEmpty(hamAd) && hamAd.startsWith("@") && !hamAd.contains(" "))
                                                ? hamAd.trim()
                                                : "@kullanici";
                                        p.fotoBase64 = doc.getString("fotoBase64");
                                        p.notMetni = doc.getString("notMetni");
                                        p.konumAdi = doc.getString("konumAdi");
                                        p.baskinRenkHex = doc.getString("baskinRenkHex");
                                        Long begeni = doc.getLong("begeniSayisi");
                                        p.begeniSayisi = begeni != null ? Math.max(0L, begeni) : 0L;
                                        p.favoriMi = true;
                                        tekilHarita.put(postId, p);

                                        db.collection("posts").document(p.id).collection("comments").get()
                                                .addOnSuccessListener(cSnap -> p.yorumSayisi = cSnap.size());
                                        if (aktif != null) {
                                            db.collection("posts").document(p.id)
                                                    .collection("likes").document(aktif.getUid()).get()
                                                    .addOnSuccessListener(lDoc -> p.begenildiMi = lDoc.exists());
                                        }
                                    }
                                    kalan[0]--;
                                    if (kalan[0] <= 0 && isAdded() && binding != null && istekNo == favoriYuklemeSayaci) {
                                        favoriPaylasimlar.clear();
                                        for (AkisAdapter.Paylasim item : tekilHarita.values()) {
                                            if (item != null) favoriPaylasimlar.add(item);
                                        }
                                        if (favorilerSekmesiAcik) {
                                            profilPaylasimlariniFiltrele();
                                        }
                                    }
                                });
                    }
                });
    }

    private void takipSayilariniGoster(String uid) {
        if (binding == null) return;
        TakipServisi.sayilariGetir(uid, (takipci, takipEdilen) -> {
            if (binding == null) return;
            binding.tvTakipciSayisi.setText(String.valueOf(takipci));
            binding.tvTakipSayisi.setText(String.valueOf(takipEdilen));
        });
    }

    private void takipListesiniAc(@Nullable String uid, boolean takipciMi) {
        if (TextUtils.isEmpty(uid)) return;
        Context ctx = requireContext();
        BottomSheetDialog sheet = new BottomSheetDialog(ctx);
        float density = getResources().getDisplayMetrics().density;
        int pad = Math.round(18 * density);

        LinearLayout kok = new LinearLayout(ctx);
        kok.setOrientation(LinearLayout.VERTICAL);
        kok.setPadding(pad, pad, pad, pad);

        TextView baslik = new TextView(ctx);
        baslik.setText(takipciMi ? "Takipçiler" : "Takip Edilenler");
        baslik.setTextSize(17f);
        baslik.setTypeface(null, Typeface.BOLD);
        baslik.setTextColor(TemaYoneticisi.anaMetinRengi(ctx));
        kok.addView(baslik);

        TextView durum = new TextView(ctx);
        durum.setText("Yükleniyor...");
        durum.setTextSize(13f);
        durum.setTextColor(TemaYoneticisi.ikincilMetinRengi(ctx));
        durum.setPadding(0, Math.round(12 * density), 0, Math.round(8 * density));
        kok.addView(durum);

        LinearLayout listeAlani = new LinearLayout(ctx);
        listeAlani.setOrientation(LinearLayout.VERTICAL);
        kok.addView(listeAlani);

        ScrollView scroll = new ScrollView(ctx);
        scroll.addView(kok);
        sheet.setContentView(scroll);
        sheet.show();

        String koleksiyon = takipciMi ? "followers" : "following";
        db.collection("users").document(uid).collection(koleksiyon).get()
                .addOnSuccessListener(snapshot -> {
                    if (!isAdded()) return;
                    List<DocumentSnapshot> docs = snapshot.getDocuments();
                    if (docs.isEmpty()) {
                        durum.setText(takipciMi ? "Henüz takipçi yok." : "Henüz kimse takip edilmiyor.");
                        return;
                    }
                    durum.setVisibility(View.GONE);
                    for (DocumentSnapshot d : docs) {
                        String kisiUid = d.getId();
                        db.collection("users").document(kisiUid).get()
                                .addOnSuccessListener(userDoc -> {
                                    if (!isAdded()) return;
                                    String kAdi = userDoc.getString("kullaniciAdi");
                                    String etiket = !TextUtils.isEmpty(kAdi) ? ("@" + kAdi.trim()) : "@kullanici";
                                    String fotoBase64 = userDoc.getString("profilFotoBase64");
                                    listeAlani.addView(takipSatiriOlustur(kisiUid, etiket, fotoBase64, sheet));
                                });
                    }
                })
                .addOnFailureListener(e -> {
                    if (!isAdded()) return;
                    durum.setText("Liste yüklenemedi.");
                });
    }

    private View takipSatiriOlustur(String kisiUid, String etiket, @Nullable String fotoBase64, BottomSheetDialog sheet) {
        Context ctx = requireContext();
        float density = getResources().getDisplayMetrics().density;
        LinearLayout satir = new LinearLayout(ctx);
        satir.setOrientation(LinearLayout.HORIZONTAL);
        satir.setGravity(Gravity.CENTER_VERTICAL);
        int dikeyPad = Math.round(10 * density);
        satir.setPadding(0, dikeyPad, 0, dikeyPad);

        int avatarBoyut = Math.round(38 * density);
        int avatarZemin = TemaYoneticisi.karanlikModMu(ctx)
                ? Color.parseColor("#27272A")
                : Color.parseColor("#F4F4F5");
        MaterialCardView avatarKart = new MaterialCardView(ctx);
        avatarKart.setRadius(avatarBoyut / 2f);
        avatarKart.setCardElevation(0f);
        avatarKart.setStrokeWidth(Math.round(1 * density));
        avatarKart.setStrokeColor(TemaYoneticisi.kenarlikRengi(ctx));
        avatarKart.setCardBackgroundColor(avatarZemin);
        LinearLayout.LayoutParams avatarLp = new LinearLayout.LayoutParams(avatarBoyut, avatarBoyut);
        avatarLp.setMarginEnd(Math.round(12 * density));

        Bitmap bmp = null;
        if (!TextUtils.isEmpty(fotoBase64)) {
            try {
                byte[] bytes = Base64.decode(fotoBase64, Base64.DEFAULT);
                bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.length);
            } catch (Exception ignored) {
            }
        }
        if (bmp != null) {
            ImageView iv = new ImageView(ctx);
            iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
            iv.setImageBitmap(bmp);
            avatarKart.addView(iv, new ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        } else {
            TextView tvHarf = new TextView(ctx);
            String harf = etiket.length() > 1 ? etiket.substring(1, 2).toUpperCase(Locale.ROOT) : "K";
            tvHarf.setText(harf);
            tvHarf.setGravity(Gravity.CENTER);
            tvHarf.setTextSize(15f);
            tvHarf.setTypeface(null, Typeface.BOLD);
            tvHarf.setTextColor(TemaYoneticisi.anaMetinRengi(ctx));
            avatarKart.addView(tvHarf, new ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        }
        satir.addView(avatarKart, avatarLp);

        TextView tvEtiket = new TextView(ctx);
        tvEtiket.setText(etiket);
        tvEtiket.setTextSize(14.5f);
        tvEtiket.setTypeface(null, Typeface.BOLD);
        tvEtiket.setTextColor(TemaYoneticisi.anaMetinRengi(ctx));
        LinearLayout.LayoutParams etiketLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        satir.addView(tvEtiket, etiketLp);

        TextView tvGit = new TextView(ctx);
        tvGit.setText("Profili Gör");
        tvGit.setTextSize(12f);
        tvGit.setTextColor(TemaYoneticisi.ikincilMetinRengi(ctx));
        satir.addView(tvGit);

        satir.setOnClickListener(v -> {
            sheet.dismiss();
            Bundle args = new Bundle();
            args.putString(ARG_HEDEF_UID, kisiUid);
            NavHostFragment.findNavController(this).navigate(R.id.giris_profil_ekrani, args);
        });

        return satir;
    }

    private void kullaniciPaylasimlariniYukle(String uid) {
        FirebaseUser aktif = auth.getCurrentUser();
        db.collection("posts")
                .whereEqualTo("yazarUid", uid)
                .get()
                .addOnSuccessListener(snapshot -> {
                    if (binding == null) return;
                    List<DocumentSnapshot> docs = new ArrayList<>(snapshot.getDocuments());
                    Collections.sort(docs, (a, b) -> {
                        long tA = a.getLong("tarih") != null ? a.getLong("tarih") : 0L;
                        long tB = b.getLong("tarih") != null ? b.getLong("tarih") : 0L;
                        return Long.compare(tB, tA);
                    });

                    tumProfilPaylasimlari.clear();
                    profilRenkPaleti.clear();

                    for (DocumentSnapshot doc : docs) {
                        AkisAdapter.Paylasim p = new AkisAdapter.Paylasim();
                        p.id = doc.getId();
                        p.yazarUid = doc.getString("yazarUid");
                        p.benimPaylasimim = aktif != null && !TextUtils.isEmpty(p.yazarUid)
                                && aktif.getUid().equals(p.yazarUid);
                        String hamAd = doc.getString("yazarAd");
                        p.yazarAd = (!TextUtils.isEmpty(hamAd) && hamAd.startsWith("@") && !hamAd.contains(" "))
                                ? hamAd.trim()
                                : profilSahibiEtiket;
                        p.yazarAvatar = profilSahibiAvatar;
                        p.fotoBase64 = doc.getString("fotoBase64");
                        p.notMetni = doc.getString("notMetni");
                        p.konumAdi = doc.getString("konumAdi");
                        p.baskinRenkHex = doc.getString("baskinRenkHex");

                        if (TextUtils.isEmpty(p.baskinRenkHex) && !TextUtils.isEmpty(p.fotoBase64)) {
                            p.baskinRenkHex = fotoBaskinRenkBul(p.fotoBase64);
                        }

                        Long begeni = doc.getLong("begeniSayisi");
                        p.begeniSayisi = begeni != null ? Math.max(0L, begeni) : 0L;
                        p.yorumSayisi = 0L;
                        p.favoriMi = favoriIdleri.contains(p.id);
                        tumProfilPaylasimlari.add(p);

                        db.collection("posts").document(p.id).collection("comments").get()
                                .addOnSuccessListener(cSnap -> p.yorumSayisi = cSnap.size());

                        if (aktif != null) {
                            db.collection("posts").document(p.id)
                                    .collection("likes").document(aktif.getUid()).get()
                                    .addOnSuccessListener(lDoc -> p.begenildiMi = lDoc.exists());
                        }

                        if (!TextUtils.isEmpty(p.baskinRenkHex) && profilRenkPaleti.size() < 8) {
                            profilRenkPaleti.add(p.baskinRenkHex.toUpperCase(Locale.ROOT));
                        }
                    }

                    binding.tvGonderiSayisi.setText(String.valueOf(tumProfilPaylasimlari.size()));
                    renkPaletiniCiz();
                    profilPaylasimlariniFiltrele();
                    profilTemaAnimasyonunuBaslat();
                });
    }

    private String fotoBaskinRenkBul(String base64) {
        try {
            byte[] bytes = Base64.decode(base64, Base64.DEFAULT);
            Bitmap bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.length);
            if (bmp == null) return "#18181B";
            Palette palette = Palette.from(bmp).generate();
            bmp.recycle();
            int varsayilan = Color.parseColor("#18181B");
            int renk = palette.getVibrantColor(palette.getDominantColor(varsayilan));
            return String.format("#%06X", (0xFFFFFF & renk));
        } catch (Exception e) {
            return "#18181B";
        }
    }

    private void profilPaylasimlariniFiltrele() {
        if (binding == null) return;
        boolean favoriModu = !baskasininProfili && favorilerSekmesiAcik;
        paylasimAdapter.setFavoriKaldirButonuGoster(favoriModu);

        List<AkisAdapter.Paylasim> kaynak = favoriModu ? favoriPaylasimlar : tumProfilPaylasimlari;
        List<AkisAdapter.Paylasim> gorunen = new ArrayList<>();
        for (AkisAdapter.Paylasim p : kaynak) {
            if (seciliRenkHex == null
                    || (p.baskinRenkHex != null && p.baskinRenkHex.equalsIgnoreCase(seciliRenkHex))) {
                gorunen.add(p);
            }
        }
        paylasimAdapter.listeyiGuncelle(gorunen);
        binding.tvProfilPaylasimBos.setVisibility(gorunen.isEmpty() ? View.VISIBLE : View.GONE);
        if (gorunen.isEmpty()) {
            binding.tvProfilPaylasimBos.setText(favoriModu
                    ? "Henüz favori paylaşımın yok. Akışta bir gönderiyi yer imiyle favoriye ekleyebilirsin."
                    : "Henüz paylaşım yok.");
        }
        String temelBaslik = favoriModu ? "Favorilerim" : "Paylaşımlar";
        binding.paylasimlarBaslik.setText(seciliRenkHex == null
                ? temelBaslik
                : temelBaslik + " (Renk Filtresi · " + gorunen.size() + ")");
    }

    private void renkPaletiniCiz() {
        if (binding == null || !isAdded()) return;
        Context ctx = requireContext();
        binding.renkPaletiSeridi.removeAllViews();
        if (profilRenkPaleti.isEmpty()) {
            binding.renkPaletiAlani.setVisibility(View.GONE);
            return;
        }
        binding.renkPaletiAlani.setVisibility(View.VISIBLE);
        float density = getResources().getDisplayMetrics().density;
        int boyut = Math.round(22 * density);
        int bosluk = Math.round(4 * density);

        int seciliCerceve = TemaYoneticisi.anaMetinRengi(ctx);
        int normalCerceve = TemaYoneticisi.karanlikModMu(ctx)
                ? Color.parseColor("#52525B")
                : Color.parseColor("#D4D4D8");

        boolean tumuSecili = (seciliRenkHex == null);
        TextView tvTumu = new TextView(ctx);
        tvTumu.setText("Tümü");
        tvTumu.setTextSize(11.5f);
        tvTumu.setTypeface(null, Typeface.BOLD);
        tvTumu.setTextColor(tumuSecili ? TemaYoneticisi.vurguUstuRengi(ctx) : TemaYoneticisi.anaMetinRengi(ctx));
        tvTumu.setPadding(Math.round(10 * density), Math.round(4 * density),
                Math.round(10 * density), Math.round(4 * density));
        GradientDrawable tumuBg = new GradientDrawable();
        tumuBg.setCornerRadius(14 * density);
        tumuBg.setColor(tumuSecili ? TemaYoneticisi.vurguZemini(ctx) : TemaYoneticisi.kartZemini(ctx));
        tumuBg.setStroke(Math.round(1f * density),
                tumuSecili ? TemaYoneticisi.vurguZemini(ctx) : normalCerceve);
        tvTumu.setBackground(tumuBg);
        tvTumu.setOnClickListener(v -> {
            seciliRenkHex = null;
            renkPaletiniCiz();
            profilPaylasimlariniFiltrele();
        });
        LinearLayout.LayoutParams tumuLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tumuLp.setMargins(0, 0, bosluk + Math.round(3 * density), 0);
        binding.renkPaletiSeridi.addView(tvTumu, tumuLp);

        for (String hex : profilRenkPaleti) {
            try {
                int renk = Color.parseColor(hex);
                boolean secili = hex.equalsIgnoreCase(seciliRenkHex);
                View nokta = new View(ctx);
                GradientDrawable bg = new GradientDrawable();
                bg.setShape(GradientDrawable.OVAL);
                bg.setColor(renk);
                bg.setStroke(
                        Math.round((secili ? 2.2f : 1.2f) * density),
                        secili ? seciliCerceve : normalCerceve
                );
                nokta.setBackground(bg);
                nokta.setOnClickListener(v -> {
                    seciliRenkHex = hex.equalsIgnoreCase(seciliRenkHex) ? null : hex;
                    renkPaletiniCiz();
                    profilPaylasimlariniFiltrele();
                });

                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(boyut, boyut);
                lp.setMargins(bosluk, 0, bosluk, 0);
                binding.renkPaletiSeridi.addView(nokta, lp);
            } catch (Exception ignored) {
            }
        }
    }

    private void profilTemaAnimasyonunuBaslat() {
        if (binding == null || !isAdded()) return;
        if (profilSahibiAvatar != null) {
            Palette.from(profilSahibiAvatar).generate(palette -> {
                if (palette != null && isAdded()) {
                    int varsayilan = Color.parseColor("#3F3F46");
                    int c1 = palette.getVibrantColor(palette.getDominantColor(varsayilan));
                    int c2 = palette.getMutedColor(palette.getLightVibrantColor(
                            ColorUtils.blendARGB(c1, Color.WHITE, 0.35f)));
                    nefesAlanTemaAnimasyonuCalistir(c1, c2);
                }
            });
            return;
        }
        List<Integer> renkler = new ArrayList<>();
        for (String hex : profilRenkPaleti) {
            try {
                renkler.add(Color.parseColor(hex));
            } catch (Exception ignored) {
            }
        }
        if (renkler.isEmpty()) {
            binding.profilScroll.setBackgroundColor(TemaYoneticisi.zeminRengi(requireContext()));
            return;
        }
        int renk1 = renkler.get(0);
        int renk2 = renkler.size() > 1 ? renkler.get(1) : ColorUtils.blendARGB(renk1, Color.WHITE, 0.45f);
        nefesAlanTemaAnimasyonuCalistir(renk1, renk2);
    }

    private void nefesAlanTemaAnimasyonuCalistir(int renk1, int renk2) {
        if (binding == null || !isAdded()) return;
        Context ctx = requireContext();
        temaAnimasyonunuDurdur();

        int acik1 = TemaYoneticisi.tonlaHarmanla(ctx, renk1, 0.72f, 0.74f);
        int acik2 = TemaYoneticisi.tonlaHarmanla(ctx, renk2, 0.78f, 0.80f);
        int acik3 = TemaYoneticisi.tonlaHarmanla(ctx, renk1, 0.90f, 0.88f);
        int cerceve1 = TemaYoneticisi.cerceveHarmanla(ctx, renk1);
        int cerceve2 = TemaYoneticisi.cerceveHarmanla(ctx, renk2);
        int zeminRengi = TemaYoneticisi.tonlaHarmanla(ctx, renk1, 0.94f, 0.92f);

        binding.profilScroll.setBackgroundColor(zeminRengi);

        GradientDrawable degrade = new GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                new int[]{acik1, acik3, acik2}
        );
        binding.profilKartIcerik.setBackground(degrade);

        ArgbEvaluator evaluator = new ArgbEvaluator();
        temaAnimasyonu = ValueAnimator.ofFloat(0f, 1f);
        temaAnimasyonu.setDuration(2600);
        temaAnimasyonu.setRepeatCount(ValueAnimator.INFINITE);
        temaAnimasyonu.setRepeatMode(ValueAnimator.REVERSE);
        temaAnimasyonu.addUpdateListener(anim -> {
            if (binding == null) return;
            float oran = (float) anim.getAnimatedValue();
            int cStart = (int) evaluator.evaluate(oran, acik1, acik2);
            int cEnd = (int) evaluator.evaluate(oran, acik2, acik1);
            int anlikCerceve = (int) evaluator.evaluate(oran, cerceve1, cerceve2);
            degrade.setColors(new int[]{cStart, acik3, cEnd});
            binding.profilUstKart.setStrokeColor(anlikCerceve);
        });
        temaAnimasyonu.start();
    }

    private void temaAnimasyonunuDurdur() {
        if (temaAnimasyonu != null) {
            temaAnimasyonu.cancel();
            temaAnimasyonu = null;
        }
    }

    private static class YorumItem {
        String id;
        String yazarUid;
        String yazarAd;
        String metin;
        long tarih;
        long begeniSayisi;
        String ustYorumId;
        String yanitlananAd;
    }

    private void paylasimOnizlemeAc(AkisAdapter.Paylasim p) {
        Context ctx = requireContext();
        BottomSheetDialog sheet = new BottomSheetDialog(ctx);
        if (sheet.getWindow() != null) {
            sheet.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        }
        ItemAkisPaylasimBinding dBinding = ItemAkisPaylasimBinding.inflate(getLayoutInflater());
        float yogunluk = getResources().getDisplayMetrics().density;

        boolean karanlik = TemaYoneticisi.karanlikModMu(ctx);
        int renkAna = TemaYoneticisi.anaMetinRengi(ctx);
        int renkIkincil = TemaYoneticisi.ikincilMetinRengi(ctx);
        int renkCerceve = TemaYoneticisi.kenarlikRengi(ctx);
        int renkButonZemin = TemaYoneticisi.kartZemini(ctx);
        int renkChipZemin = karanlik ? Color.parseColor("#27272A") : Color.parseColor("#F4F4F5");
        int renkKalpKirmizi = Color.parseColor("#F43F5E");
        int renkSilKirmizi = karanlik ? Color.parseColor("#F87171") : Color.parseColor("#DC2626");

        String etiket = !TextUtils.isEmpty(p.yazarAd) ? p.yazarAd : profilSahibiEtiket;
        dBinding.tvYazar.setText(etiket);
        dBinding.tvYazar.setTextColor(renkAna);
        dBinding.tvYazar.setTextSize(16f);
        dBinding.tvYazar.setTypeface(null, Typeface.BOLD);
        dBinding.btnTakip.setVisibility(View.GONE);
        dBinding.btnBegen.setVisibility(View.VISIBLE);
        dBinding.btnYorum.setVisibility(View.VISIBLE);
        dBinding.btnFavori.setVisibility(View.VISIBLE);
        dBinding.btnIndir.setVisibility(View.VISIBLE);
        dBinding.btnIndir.setIconTint(ColorStateList.valueOf(renkAna));
        dBinding.btnIndir.setOnClickListener(v -> fotografiGaleriyeIndir(p));

        if (p.benimPaylasimim && dBinding.btnIndir.getParent() instanceof LinearLayout) {
            LinearLayout satir = (LinearLayout) dBinding.btnIndir.getParent();
            int boyut = Math.round(36 * yogunluk);
            int icBosluk = Math.round(8 * yogunluk);
            ImageButton silBtn = new ImageButton(ctx);
            silBtn.setImageResource(R.drawable.ic_sil);
            silBtn.setScaleType(ImageView.ScaleType.FIT_CENTER);
            silBtn.setImageTintList(ColorStateList.valueOf(renkSilKirmizi));
            silBtn.setBackgroundColor(Color.TRANSPARENT);
            silBtn.setContentDescription("Paylaşımı Sil");
            silBtn.setPadding(icBosluk, icBosluk, icBosluk, icBosluk);
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(boyut, boyut);
            params.setMarginStart(Math.round(4 * yogunluk));
            satir.addView(silBtn, params);
            silBtn.setOnClickListener(v -> paylasimiSilOnayla(p, sheet));
        }

        if (!TextUtils.isEmpty(p.konumAdi)) {
            dBinding.tvKonum.setText(p.konumAdi);
            dBinding.tvKonum.setTextColor(renkIkincil);
            dBinding.tvKonum.setVisibility(View.VISIBLE);
        } else {
            dBinding.tvKonum.setVisibility(View.GONE);
        }

        if (!TextUtils.isEmpty(p.notMetni)) {
            dBinding.tvNot.setText(p.notMetni);
            dBinding.tvNot.setTextColor(renkAna);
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
                dBinding.ivPaylasimFoto.setOnClickListener(v -> tamEkranGorselAc(bmp));
            } catch (Exception e) {
                dBinding.ivPaylasimFoto.setVisibility(View.GONE);
            }
        } else {
            dBinding.ivPaylasimFoto.setVisibility(View.GONE);
        }

        int baskin = Color.parseColor("#18181B");
        try {
            baskin = Color.parseColor(!TextUtils.isEmpty(p.baskinRenkHex) ? p.baskinRenkHex : "#18181B");
            dBinding.getRoot().setCardBackgroundColor(TemaYoneticisi.tonlaHarmanla(ctx, baskin, 0.90f, 0.84f));
            dBinding.getRoot().setStrokeColor(TemaYoneticisi.cerceveHarmanla(ctx, baskin));
            dBinding.getRoot().setStrokeWidth(Math.round(1.2f * yogunluk));
        } catch (Exception ignored) {
        }

        int avatarBoyut = Math.round(36 * yogunluk);
        ViewGroup.LayoutParams rozetLp = dBinding.cardRenkRozeti.getLayoutParams();
        if (rozetLp != null) {
            rozetLp.width = avatarBoyut;
            rozetLp.height = avatarBoyut;
            dBinding.cardRenkRozeti.setLayoutParams(rozetLp);
        }
        dBinding.cardRenkRozeti.setRadius(avatarBoyut / 2f);
        dBinding.cardRenkRozeti.removeAllViews();
        dBinding.cardRenkRozeti.setVisibility(View.VISIBLE);

        Bitmap avatarBmp = p.yazarAvatar != null ? p.yazarAvatar : (p.benimPaylasimim ? profilSahibiAvatar : null);
        if (avatarBmp != null) {
            dBinding.cardRenkRozeti.setCardBackgroundColor(renkButonZemin);
            ImageView iv = new ImageView(ctx);
            iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
            iv.setImageBitmap(avatarBmp);
            dBinding.cardRenkRozeti.addView(iv, new ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        } else {
            int rozetZemin = (karanlik && ColorUtils.calculateLuminance(baskin) < 0.08)
                    ? Color.parseColor("#3F3F46")
                    : baskin;
            dBinding.cardRenkRozeti.setCardBackgroundColor(rozetZemin);
            TextView tvHarf = new TextView(ctx);
            String harf = etiket.length() > 1 ? etiket.substring(1, 2).toUpperCase(Locale.ROOT) : "K";
            tvHarf.setText(harf);
            tvHarf.setGravity(Gravity.CENTER);
            tvHarf.setTextSize(14f);
            tvHarf.setTypeface(null, Typeface.BOLD);
            tvHarf.setTextColor(Color.WHITE);
            dBinding.cardRenkRozeti.addView(tvHarf, new ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        }

        Runnable butonlariYenile = () -> {
            dBinding.btnBegen.setText(String.valueOf(Math.max(0L, p.begeniSayisi)));
            dBinding.btnBegen.setTextColor(renkAna);
            dBinding.btnBegen.setBackgroundTintList(ColorStateList.valueOf(renkButonZemin));
            dBinding.btnBegen.setStrokeColor(ColorStateList.valueOf(renkCerceve));
            dBinding.btnBegen.setStrokeWidth(Math.round(yogunluk));
            if (p.begenildiMi) {
                dBinding.btnBegen.setIconResource(R.drawable.ic_kalp_dolu);
                dBinding.btnBegen.setIconTint(ColorStateList.valueOf(renkKalpKirmizi));
            } else {
                dBinding.btnBegen.setIconResource(R.drawable.ic_kalp_bos);
                dBinding.btnBegen.setIconTint(ColorStateList.valueOf(renkAna));
            }

            dBinding.btnYorum.setText(String.valueOf(Math.max(0L, p.yorumSayisi)));
            dBinding.btnYorum.setTextColor(renkAna);
            dBinding.btnYorum.setIconTint(ColorStateList.valueOf(renkAna));
            dBinding.btnYorum.setBackgroundTintList(ColorStateList.valueOf(renkButonZemin));
            dBinding.btnYorum.setStrokeColor(ColorStateList.valueOf(renkCerceve));
            dBinding.btnYorum.setStrokeWidth(Math.round(yogunluk));

            dBinding.btnFavori.setIconResource(p.favoriMi ? R.drawable.ic_favori_dolu : R.drawable.ic_favori_bos);
            dBinding.btnFavori.setIconTint(ColorStateList.valueOf(renkAna));
        };
        butonlariYenile.run();

        LinearLayout kokPanel = new LinearLayout(ctx);
        kokPanel.setOrientation(LinearLayout.VERTICAL);
        kokPanel.setBackgroundColor(TemaYoneticisi.zeminRengi(ctx));

        LinearLayout kapsayici = new LinearLayout(ctx);
        kapsayici.setOrientation(LinearLayout.VERTICAL);
        kapsayici.addView(dBinding.getRoot());

        LinearLayout yorumAlani = new LinearLayout(ctx);
        yorumAlani.setOrientation(LinearLayout.VERTICAL);
        yorumAlani.setPadding(Math.round(4 * yogunluk), Math.round(14 * yogunluk),
                Math.round(4 * yogunluk), Math.round(12 * yogunluk));

        TextView tvYorumBaslik = new TextView(ctx);
        tvYorumBaslik.setText("Yorumlar (" + Math.max(0L, p.yorumSayisi) + ")");
        tvYorumBaslik.setTextSize(15f);
        tvYorumBaslik.setTypeface(null, Typeface.BOLD);
        tvYorumBaslik.setTextColor(renkAna);
        yorumAlani.addView(tvYorumBaslik);

        LinearLayout yorumListesi = new LinearLayout(ctx);
        yorumListesi.setOrientation(LinearLayout.VERTICAL);
        yorumListesi.setPadding(0, Math.round(8 * yogunluk), 0, Math.round(8 * yogunluk));
        yorumAlani.addView(yorumListesi);
        kapsayici.addView(yorumAlani);

        ScrollView scroll = new ScrollView(ctx);
        int pad = Math.round(14 * yogunluk);
        scroll.setPadding(pad, pad, pad, Math.round(8 * yogunluk));
        scroll.addView(kapsayici);
        kokPanel.addView(scroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        LinearLayout altGirisAlani = new LinearLayout(ctx);
        altGirisAlani.setOrientation(LinearLayout.VERTICAL);
        altGirisAlani.setBackgroundColor(TemaYoneticisi.kartZemini(ctx));

        View ayirici = new View(ctx);
        ayirici.setBackgroundColor(renkCerceve);
        altGirisAlani.addView(ayirici, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, Math.round(yogunluk))));

        LinearLayout altIcerik = new LinearLayout(ctx);
        altIcerik.setOrientation(LinearLayout.VERTICAL);
        altIcerik.setPadding(pad, Math.round(8 * yogunluk), pad, Math.round(10 * yogunluk));
        altGirisAlani.addView(altIcerik);

        final String[] aktifUstYorumId = {null};
        final String[] aktifYanitlananAd = {null};

        LinearLayout yanitBilgiSatir = new LinearLayout(ctx);
        yanitBilgiSatir.setOrientation(LinearLayout.HORIZONTAL);
        yanitBilgiSatir.setGravity(Gravity.CENTER_VERTICAL);
        GradientDrawable yanitBg = new GradientDrawable();
        yanitBg.setColor(renkChipZemin);
        yanitBg.setCornerRadius(10 * yogunluk);
        yanitBg.setStroke(Math.round(1 * yogunluk), renkCerceve);
        yanitBilgiSatir.setBackground(yanitBg);
        yanitBilgiSatir.setPadding(Math.round(12 * yogunluk), Math.round(8 * yogunluk),
                Math.round(8 * yogunluk), Math.round(8 * yogunluk));
        yanitBilgiSatir.setVisibility(View.GONE);

        LinearLayout yanitMetinSutun = new LinearLayout(ctx);
        yanitMetinSutun.setOrientation(LinearLayout.VERTICAL);

        TextView tvYanitBilgi = new TextView(ctx);
        tvYanitBilgi.setTextSize(12f);
        tvYanitBilgi.setTypeface(null, Typeface.BOLD);
        tvYanitBilgi.setTextColor(renkAna);
        yanitMetinSutun.addView(tvYanitBilgi);

        TextView tvYanitOnizleme = new TextView(ctx);
        tvYanitOnizleme.setTextSize(12.5f);
        tvYanitOnizleme.setTextColor(renkIkincil);
        tvYanitOnizleme.setMaxLines(2);
        tvYanitOnizleme.setEllipsize(TextUtils.TruncateAt.END);
        yanitMetinSutun.addView(tvYanitOnizleme);

        yanitBilgiSatir.addView(yanitMetinSutun, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView btnYanitIptal = new TextView(ctx);
        btnYanitIptal.setText("✕");
        btnYanitIptal.setTextSize(15f);
        btnYanitIptal.setTextColor(renkAna);
        btnYanitIptal.setPadding(Math.round(12 * yogunluk), Math.round(4 * yogunluk),
                Math.round(6 * yogunluk), Math.round(4 * yogunluk));
        btnYanitIptal.setOnClickListener(v -> {
            aktifUstYorumId[0] = null;
            aktifYanitlananAd[0] = null;
            yanitBilgiSatir.setVisibility(View.GONE);
        });
        yanitBilgiSatir.addView(btnYanitIptal);
        LinearLayout.LayoutParams yanitBilgiLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        yanitBilgiLp.bottomMargin = Math.round(8 * yogunluk);
        altIcerik.addView(yanitBilgiSatir, yanitBilgiLp);

        LinearLayout yorumGirisSatir = new LinearLayout(ctx);
        yorumGirisSatir.setOrientation(LinearLayout.HORIZONTAL);
        yorumGirisSatir.setGravity(Gravity.CENTER_VERTICAL);

        EditText etYorum = new EditText(ctx);
        etYorum.setHint("Yorum yaz...");
        etYorum.setTextColor(renkAna);
        etYorum.setHintTextColor(renkIkincil);
        etYorum.setTextSize(14f);
        etYorum.setMaxLines(4);
        etYorum.setImeOptions(EditorInfo.IME_FLAG_NO_EXTRACT_UI);
        yorumGirisSatir.addView(etYorum, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        MaterialButton btnGonder = new MaterialButton(ctx);
        btnGonder.setText("Gönder");
        btnGonder.setTextSize(12.5f);
        btnGonder.setInsetTop(0);
        btnGonder.setInsetBottom(0);
        btnGonder.setMinHeight(Math.round(40 * yogunluk));
        LinearLayout.LayoutParams gonderLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        gonderLp.setMarginStart(Math.round(8 * yogunluk));
        yorumGirisSatir.addView(btnGonder, gonderLp);
        altIcerik.addView(yorumGirisSatir);
        kokPanel.addView(altGirisAlani, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        ViewCompat.setOnApplyWindowInsetsListener(kokPanel, (v, insets) -> {
            Insets ime = insets.getInsets(WindowInsetsCompat.Type.ime() | WindowInsetsCompat.Type.systemBars());
            v.setPadding(0, 0, 0, ime.bottom);
            return insets;
        });

        etYorum.setOnFocusChangeListener((v, hasFocus) -> {
            if (hasFocus) {
                sheet.getBehavior().setState(BottomSheetBehavior.STATE_EXPANDED);
            }
        });

        DocumentReference postRef = db.collection("posts").document(p.id);

        dBinding.btnBegen.setOnClickListener(v -> begeniyiDegistir(p, butonlariYenile));
        dBinding.btnYorum.setOnClickListener(v -> {
            boolean acik = yorumAlani.getVisibility() == View.VISIBLE;
            yorumAlani.setVisibility(acik ? View.GONE : View.VISIBLE);
            altGirisAlani.setVisibility(acik ? View.GONE : View.VISIBLE);
            if (!acik) {
                scroll.post(() -> scroll.smoothScrollTo(0, yorumAlani.getTop()));
            }
        });
        dBinding.btnFavori.setOnClickListener(v -> favoriyiDegistir(p, butonlariYenile));

        btnGonder.setOnClickListener(v -> {
            FirebaseUser kullanici = auth.getCurrentUser();
            if (kullanici == null) {
                Toast.makeText(ctx, "Yorum için giriş yapmalısın.", Toast.LENGTH_SHORT).show();
                return;
            }
            String metin = etYorum.getText() != null ? etYorum.getText().toString().trim() : "";
            if (TextUtils.isEmpty(metin)) return;

            String ustId = aktifUstYorumId[0];
            String yanitAd = aktifYanitlananAd[0];

            etYorum.setText("");
            aktifUstYorumId[0] = null;
            aktifYanitlananAd[0] = null;
            yanitBilgiSatir.setVisibility(View.GONE);

            String yazarAd = !TextUtils.isEmpty(mevcutKullaniciAdi) ? ("@" + mevcutKullaniciAdi) : profilSahibiEtiket;
            Map<String, Object> yorum = new HashMap<>();
            yorum.put("yazarUid", kullanici.getUid());
            yorum.put("yazarAd", yazarAd);
            yorum.put("metin", metin);
            yorum.put("tarih", System.currentTimeMillis());
            yorum.put("begeniSayisi", 0L);
            if (!TextUtils.isEmpty(ustId)) {
                yorum.put("ustYorumId", ustId);
                yorum.put("yanitlananAd", yanitAd);
            }
            postRef.collection("comments").add(yorum);
        });

        ListenerRegistration yorumDinleyici = postRef.collection("comments")
                .orderBy("tarih", Query.Direction.ASCENDING)
                .addSnapshotListener((snapshot, error) -> {
                    if (!isAdded() || error != null || snapshot == null) return;
                    yorumListesi.removeAllViews();

                    List<YorumItem> anaYorumlar = new ArrayList<>();
                    Map<String, List<YorumItem>> yanitHaritasi = new HashMap<>();

                    for (DocumentSnapshot doc : snapshot.getDocuments()) {
                        YorumItem y = new YorumItem();
                        y.id = doc.getId();
                        y.yazarUid = doc.getString("yazarUid");
                        String hamAd = doc.getString("yazarAd");
                        y.yazarAd = !TextUtils.isEmpty(hamAd) ? hamAd : "@kullanici";
                        y.metin = doc.getString("metin");
                        Long t = doc.getLong("tarih");
                        y.tarih = t != null ? t : 0L;
                        Long b = doc.getLong("begeniSayisi");
                        y.begeniSayisi = b != null ? Math.max(0L, b) : 0L;
                        y.ustYorumId = doc.getString("ustYorumId");
                        y.yanitlananAd = doc.getString("yanitlananAd");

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
                    }

                    List<YorumItem> sirali = new ArrayList<>();
                    for (YorumItem ana : anaYorumlar) {
                        sirali.add(ana);
                        List<YorumItem> altlar = yanitHaritasi.get(ana.id);
                        if (altlar != null) sirali.addAll(altlar);
                    }

                    p.yorumSayisi = sirali.size();
                    tvYorumBaslik.setText("Yorumlar (" + sirali.size() + ")");
                    butonlariYenile.run();

                    if (sirali.isEmpty()) {
                        TextView bos = new TextView(ctx);
                        bos.setText("Henüz yorum yok. İlk yorumu sen yaz!");
                        bos.setTextSize(13.5f);
                        bos.setTextColor(renkIkincil);
                        bos.setPadding(0, Math.round(6 * yogunluk), 0, Math.round(6 * yogunluk));
                        yorumListesi.addView(bos);
                        return;
                    }

                    FirebaseUser mevcutKullanici = auth.getCurrentUser();
                    for (YorumItem y : sirali) {
                        boolean yanitMi = !TextUtils.isEmpty(y.ustYorumId);

                        LinearLayout satir = new LinearLayout(ctx);
                        satir.setOrientation(LinearLayout.VERTICAL);
                        satir.setPadding(Math.round((yanitMi ? 24 : 2) * yogunluk),
                                Math.round(8 * yogunluk), Math.round(2 * yogunluk), Math.round(8 * yogunluk));

                        LinearLayout ust = new LinearLayout(ctx);
                        ust.setOrientation(LinearLayout.HORIZONTAL);
                        ust.setGravity(Gravity.CENTER_VERTICAL);

                        TextView tvAd = new TextView(ctx);
                        tvAd.setText(y.yazarAd);
                        tvAd.setTextSize(14f);
                        tvAd.setTypeface(null, Typeface.BOLD);
                        tvAd.setTextColor(renkAna);
                        ust.addView(tvAd);

                        TextView tvZaman = new TextView(ctx);
                        tvZaman.setText("  ·  " + zamanFarkiYaz(y.tarih));
                        tvZaman.setTextSize(12f);
                        tvZaman.setTextColor(renkIkincil);
                        ust.addView(tvZaman);

                        TextView tvMetin = new TextView(ctx);
                        String icerik = (yanitMi && !TextUtils.isEmpty(y.yanitlananAd))
                                ? (y.yanitlananAd + " " + (y.metin != null ? y.metin : ""))
                                : (y.metin != null ? y.metin : "");
                        tvMetin.setText(icerik);
                        tvMetin.setTextSize(14f);
                        tvMetin.setTextColor(renkAna);
                        tvMetin.setPadding(0, Math.round(4 * yogunluk), 0, Math.round(6 * yogunluk));

                        LinearLayout aksiyonlar = new LinearLayout(ctx);
                        aksiyonlar.setOrientation(LinearLayout.HORIZONTAL);
                        aksiyonlar.setGravity(Gravity.CENTER_VERTICAL);

                        TextView tvYanitla = yorumAksiyonButonuOlustur("Yanıtla", renkAna, renkChipZemin, yogunluk);
                        tvYanitla.setOnClickListener(v -> {
                            aktifUstYorumId[0] = yanitMi ? y.ustYorumId : y.id;
                            aktifYanitlananAd[0] = y.yazarAd;
                            tvYanitBilgi.setText(y.yazarAd + " kişisine yanıt veriliyor");
                            tvYanitOnizleme.setText(y.metin != null ? y.metin : "");
                            yanitBilgiSatir.setVisibility(View.VISIBLE);
                            altGirisAlani.setVisibility(View.VISIBLE);
                            sheet.getBehavior().setState(BottomSheetBehavior.STATE_EXPANDED);
                            etYorum.requestFocus();
                        });
                        LinearLayout.LayoutParams yanitLp = new LinearLayout.LayoutParams(
                                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                        yanitLp.setMarginEnd(Math.round(8 * yogunluk));
                        aksiyonlar.addView(tvYanitla, yanitLp);

                        TextView tvBegen = yorumAksiyonButonuOlustur("♡  " + y.begeniSayisi, renkAna, renkChipZemin, yogunluk);
                        tvBegen.setOnClickListener(v -> yorumBegenisiniDegistir(postRef, y.id));
                        aksiyonlar.addView(tvBegen);

                        if (mevcutKullanici != null) {
                            postRef.collection("comments").document(y.id)
                                    .collection("likes").document(mevcutKullanici.getUid())
                                    .get()
                                    .addOnSuccessListener(likeDoc -> {
                                        if (!isAdded()) return;
                                        boolean begendi = likeDoc.exists();
                                        tvBegen.setText((begendi ? "♥  " : "♡  ") + y.begeniSayisi);
                                        tvBegen.setTextColor(begendi ? renkKalpKirmizi : renkAna);
                                    });
                        }

                        if (mevcutKullanici != null && mevcutKullanici.getUid().equals(y.yazarUid)) {
                            View bosluk = new View(ctx);
                            aksiyonlar.addView(bosluk, new LinearLayout.LayoutParams(0, 1, 1f));

                            TextView tvSil = yorumAksiyonButonuOlustur("Sil", renkSilKirmizi, renkChipZemin, yogunluk);
                            tvSil.setOnClickListener(v ->
                                    new AlertDialog.Builder(ctx)
                                            .setTitle("Yorumu Sil")
                                            .setMessage(yanitMi
                                                    ? "Bu yanıtı silmek istediğine emin misin?"
                                                    : "Bu yorumu ve altındaki yanıtları silmek istediğine emin misin?")
                                            .setPositiveButton("Sil", (d, w) -> yorumuVeYanitlariniSil(postRef, y.id))
                                            .setNegativeButton("Vazgeç", null)
                                            .show());
                            aksiyonlar.addView(tvSil);
                        }

                        satir.addView(ust);
                        satir.addView(tvMetin);
                        satir.addView(aksiyonlar);
                        yorumListesi.addView(satir);
                    }
                });

        sheet.setOnDismissListener(d -> yorumDinleyici.remove());
        sheet.setContentView(kokPanel);
        sheet.getBehavior().setSkipCollapsed(true);
        sheet.show();
    }

    private TextView yorumAksiyonButonuOlustur(String metin, int yaziRengi, int arkaPlan, float yogunluk) {
        TextView tv = new TextView(requireContext());
        tv.setText(metin);
        tv.setTextSize(12.5f);
        tv.setTypeface(null, Typeface.BOLD);
        tv.setTextColor(yaziRengi);
        tv.setGravity(Gravity.CENTER);
        tv.setMinHeight(Math.round(32 * yogunluk));
        tv.setPadding(Math.round(12 * yogunluk), Math.round(5 * yogunluk),
                Math.round(12 * yogunluk), Math.round(5 * yogunluk));
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(arkaPlan);
        bg.setCornerRadius(16 * yogunluk);
        tv.setBackground(bg);
        return tv;
    }

    private void yorumBegenisiniDegistir(DocumentReference postRef, String yorumId) {
        FirebaseUser kullanici = auth.getCurrentUser();
        if (kullanici == null) {
            Toast.makeText(requireContext(), "Beğenmek için giriş yapmalısın.", Toast.LENGTH_SHORT).show();
            return;
        }
        DocumentReference yorumRef = postRef.collection("comments").document(yorumId);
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
        });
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

    private void favoriyiDegistir(AkisAdapter.Paylasim paylasim, @Nullable Runnable onGuncellendi) {
        FirebaseUser kullanici = auth.getCurrentUser();
        if (kullanici == null) {
            Toast.makeText(requireContext(), "Favori işlemi için giriş yapmalısın.", Toast.LENGTH_SHORT).show();
            return;
        }
        DocumentReference favRef = db.collection("users").document(kullanici.getUid())
                .collection("favorites").document(paylasim.id);

        if (paylasim.favoriMi) {
            favRef.delete();
            paylasim.favoriMi = false;
            favoriIdleri.remove(paylasim.id);
            Toast.makeText(requireContext(), "Favorilerden çıkarıldı.", Toast.LENGTH_SHORT).show();
        } else {
            Map<String, Object> veri = new HashMap<>();
            veri.put("tarih", System.currentTimeMillis());
            favRef.set(veri);
            paylasim.favoriMi = true;
            favoriIdleri.add(paylasim.id);
            Toast.makeText(requireContext(), "Favorilere eklendi.", Toast.LENGTH_SHORT).show();
        }
        if (onGuncellendi != null) onGuncellendi.run();
        if (!baskasininProfili) {
            favoriPaylasimlariYukle(kullanici.getUid());
        }
    }

    private void begeniyiDegistir(AkisAdapter.Paylasim paylasim, @Nullable Runnable onGuncellendi) {
        FirebaseUser kullanici = auth.getCurrentUser();
        if (kullanici == null) {
            Toast.makeText(requireContext(), "Beğenmek için giriş yapmalısın.", Toast.LENGTH_SHORT).show();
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
        return (farkSa / 24) + " gün";
    }

    private void tamEkranGorselAc(@Nullable Bitmap bmp) {
        if (bmp == null) return;
        Dialog dialog = new Dialog(requireContext(), android.R.style.Theme_Black_NoTitleBar_Fullscreen);
        FrameLayout kok = new FrameLayout(requireContext());
        kok.setBackgroundColor(Color.BLACK);

        ImageView iv = new ImageView(requireContext());
        iv.setImageBitmap(bmp);
        iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
        kok.addView(iv, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        float density = getResources().getDisplayMetrics().density;
        TextView kapat = new TextView(requireContext());
        kapat.setText("✕");
        kapat.setTextColor(Color.WHITE);
        kapat.setTextSize(20f);
        kapat.setPadding(Math.round(16 * density), Math.round(12 * density),
                Math.round(16 * density), Math.round(12 * density));
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.gravity = Gravity.TOP | Gravity.END;
        lp.topMargin = Math.round(24 * density);
        lp.rightMargin = Math.round(12 * density);
        kok.addView(kapat, lp);

        kok.setOnClickListener(v -> dialog.dismiss());
        kapat.setOnClickListener(v -> dialog.dismiss());
        dialog.setContentView(kok);
        dialog.show();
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

    private void kullaniciBilgisiniYukle(String uid, @Nullable FirebaseUser aktifKullanici) {
        db.collection("users").document(uid).get()
                .addOnSuccessListener(doc -> {
                    if (binding == null) return;
                    String ad = doc.getString("ad");
                    String kullaniciAdi = doc.getString("kullaniciAdi");
                    String kAdiTemiz = kullaniciAdi != null ? kullaniciAdi.trim() : "";
                    String biyo = doc.getString("biyografi");
                    boolean gizli = Boolean.TRUE.equals(doc.getBoolean("gizliHesap"));

                    profilSahibiEtiket = TextUtils.isEmpty(kAdiTemiz) ? "@kullanici" : ("@" + kAdiTemiz);
                    binding.tvProfilKullaniciAdi.setText(profilSahibiEtiket);

                    String harfKaynak = !TextUtils.isEmpty(kAdiTemiz)
                            ? kAdiTemiz
                            : (baskasininProfili ? "K" : (!TextUtils.isEmpty(ad) ? ad : "K"));
                    binding.tvProfilHarf.setText(harfKaynak.substring(0, 1).toUpperCase(Locale.ROOT));

                    if (baskasininProfili) {
                        binding.tvProfilAd.setVisibility(View.GONE);
                        if (gizli) {
                            binding.tvProfilBiyografi.setText("Gizli hesap");
                            binding.tvProfilBiyografi.setVisibility(View.VISIBLE);
                        } else if (!TextUtils.isEmpty(biyo)) {
                            binding.tvProfilBiyografi.setText(biyo.trim());
                            binding.tvProfilBiyografi.setVisibility(View.VISIBLE);
                        } else {
                            binding.tvProfilBiyografi.setVisibility(View.GONE);
                        }
                    } else {
                        mevcutKullaniciAdi = kAdiTemiz;
                        if (TextUtils.isEmpty(ad)) {
                            ad = aktifKullanici != null && aktifKullanici.getEmail() != null
                                    ? aktifKullanici.getEmail().split("@")[0]
                                    : "Kullanıcı";
                        }
                        binding.tvProfilAd.setText(ad);
                        binding.tvProfilAd.setVisibility(View.VISIBLE);

                        if (!TextUtils.isEmpty(biyo)) {
                            binding.tvProfilBiyografi.setText(biyo.trim());
                            binding.tvProfilBiyografi.setVisibility(View.VISIBLE);
                        } else {
                            binding.tvProfilBiyografi.setVisibility(View.GONE);
                        }

                        binding.etYeniAd.setText(ad);
                        binding.etKullaniciAdi.setText(mevcutKullaniciAdi);
                        binding.etBiyografi.setText(biyo != null ? biyo : "");
                        binding.swGizliHesap.setChecked(gizli);

                        if (aktifKullanici != null && !TextUtils.isEmpty(aktifKullanici.getEmail())) {
                            KayitliHesapYoneticisi.hesapKaydet(
                                    requireContext(), aktifKullanici.getUid(), aktifKullanici.getEmail(), ad, mevcutKullaniciAdi);
                        }
                    }

                    String fotoBase64 = doc.getString("profilFotoBase64");
                    profilFotosuGoster(fotoBase64);

                    for (AkisAdapter.Paylasim item : tumProfilPaylasimlari) {
                        item.yazarAd = profilSahibiEtiket;
                        item.yazarAvatar = profilSahibiAvatar;
                    }
                    profilPaylasimlariniFiltrele();
                    profilTemaAnimasyonunuBaslat();
                })
                .addOnFailureListener(e -> {
                    if (binding == null) return;
                    binding.tvProfilKullaniciAdi.setText("@kullanici");
                    binding.tvProfilHarf.setText("K");
                });
    }

    private void profilFotosuGoster(String base64) {
        if (binding == null) return;
        profilSahibiAvatar = null;
        if (!TextUtils.isEmpty(base64)) {
            try {
                byte[] bytes = Base64.decode(base64, Base64.DEFAULT);
                Bitmap bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.length);
                if (bmp != null) {
                    profilSahibiAvatar = bmp;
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
                    for (AkisAdapter.Paylasim item : tumProfilPaylasimlari) {
                        item.yazarAvatar = profilSahibiAvatar;
                    }
                    profilPaylasimlariniFiltrele();
                    profilTemaAnimasyonunuBaslat();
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
                    profilSahibiEtiket = "@" + yeniKullaniciAdi;
                    if (binding != null) {
                        binding.tvProfilAd.setText(yeniAd);
                        binding.tvProfilKullaniciAdi.setText(profilSahibiEtiket);
                        binding.tvProfilHarf.setText(yeniKullaniciAdi.substring(0, 1).toUpperCase(Locale.ROOT));
                        if (!TextUtils.isEmpty(biyografi)) {
                            binding.tvProfilBiyografi.setText(biyografi);
                            binding.tvProfilBiyografi.setVisibility(View.VISIBLE);
                        } else {
                            binding.tvProfilBiyografi.setVisibility(View.GONE);
                        }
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
                        ayarlarAcik = false;
                        favorilerSekmesiAcik = false;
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
        temaAnimasyonunuDurdur();
        btnProfildenPaylas = null;
        profilSekmeSatiri = null;
        btnSekmePaylasimlar = null;
        btnSekmeFavoriler = null;
        if (takip != null) takip.durdur();
        binding = null;
    }
}