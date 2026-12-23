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
import androidx.fragment.app.Fragment;
import androidx.navigation.fragment.NavHostFragment;
import androidx.palette.graphics.Palette;
import androidx.recyclerview.widget.StaggeredGridLayoutManager;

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
import com.google.firebase.firestore.SetOptions;
import com.google.firebase.firestore.WriteBatch;
import com.kameri.app.R;
import com.kameri.app.databinding.FragmentGirisProfilBinding;
import com.kameri.app.databinding.ItemAkisPaylasimBinding;
import com.kameri.app.util.KayitliHesapYoneticisi;
import com.kameri.app.util.TakipServisi;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Kameri - Giriş Ekranı, Kendi Sosyal Profili / Ayarları ve Başkasının Profili.
 */
public class GirisProfilFragment extends Fragment {

    public static final String ARG_HEDEF_UID = "hedefUid";

    private FragmentGirisProfilBinding binding;
    private FirebaseAuth auth;
    private FirebaseFirestore db;
    private AkisAdapter paylasimAdapter;
    private AkisTakipYoneticisi takip;

    private final List<AkisAdapter.Paylasim> tumProfilPaylasimlari = new ArrayList<>();
    private final Set<String> profilRenkPaleti = new LinkedHashSet<>();
    @Nullable private String seciliRenkHex = null;
    @Nullable private Bitmap profilSahibiAvatar = null;
    private String profilSahibiEtiket = "@kullanici";
    @Nullable private ValueAnimator temaAnimasyonu;
    @Nullable private TextView btnProfildenPaylas;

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

        // Tıklanabilir Takipçi / Takip listeleri
        binding.alanTakipci.setOnClickListener(v -> takipListesiniAc(goruntulenenUid(), true));
        binding.alanTakip.setOnClickListener(v -> takipListesiniAc(goruntulenenUid(), false));

        // Köşedeki ayarlar ikonu ve ayarlardan dönüş
        binding.btnProfilAyarlar.setOnClickListener(v -> ayarlarMenusunuAc());
        binding.btnAyarlardanDon.setOnClickListener(v -> ayarlarGorunumunuAyarla(false));

        // Giriş ekranı butonları
        binding.btnGirisYap.setOnClickListener(v -> girisYap());
        binding.btnSifremiUnuttum.setOnClickListener(v -> girisEkranindanSifreSifirla());
        binding.btnKayitEkraninaGit.setOnClickListener(v ->
                NavHostFragment.findNavController(this).navigate(R.id.giristen_kayita));

        // Profil ve hesap ayarları butonları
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

    /** "Paylaşımlar" başlığının sağına akışa yeni fotoğraf eklemek için "+" butonu yerleştirir. */
    private void profildenPaylasimButonunuEkle() {
        if (binding == null) return;
        ViewGroup parent = (ViewGroup) binding.paylasimlarBaslik.getParent();
        if (parent == null) return;

        int index = parent.indexOfChild(binding.paylasimlarBaslik);
        if (index < 0) return;

        float d = getResources().getDisplayMetrics().density;
        ViewGroup.MarginLayoutParams eskiLp =
                (ViewGroup.MarginLayoutParams) binding.paylasimlarBaslik.getLayoutParams();

        LinearLayout baslikSatiri = new LinearLayout(requireContext());
        baslikSatiri.setOrientation(LinearLayout.HORIZONTAL);
        baslikSatiri.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams satirLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        satirLp.topMargin = eskiLp != null ? eskiLp.topMargin : Math.round(14 * d);
        satirLp.bottomMargin = eskiLp != null ? eskiLp.bottomMargin : Math.round(6 * d);

        parent.removeViewAt(index);
        LinearLayout.LayoutParams baslikLp = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        baslikSatiri.addView(binding.paylasimlarBaslik, baslikLp);

        int boyut = Math.round(34 * d);
        TextView btnArti = new TextView(requireContext());
        btnArti.setText("+");
        btnArti.setGravity(Gravity.CENTER);
        btnArti.setTextSize(20f);
        btnArti.setTypeface(null, Typeface.BOLD);
        btnArti.setTextColor(Color.WHITE);
        btnArti.setContentDescription("Akışa Yeni Paylaşım Ekle");
        GradientDrawable artiBg = new GradientDrawable();
        artiBg.setShape(GradientDrawable.OVAL);
        artiBg.setColor(Color.parseColor("#18181B"));
        btnArti.setBackground(artiBg);
        btnArti.setOnClickListener(v -> profildenPaylasimBaslat());

        baslikSatiri.addView(btnArti, new LinearLayout.LayoutParams(boyut, boyut));
        parent.addView(baslikSatiri, index, satirLp);
        btnProfildenPaylas = btnArti;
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
                        yukleniyorAyarla(false);
                        Toast.makeText(appContext, "Anı akışta paylaşıldı!", Toast.LENGTH_SHORT).show();
                        if (isAdded() && binding != null) {
                            kullaniciPaylasimlariniYukle(kullanici.getUid());
                        }
                    })
                    .addOnFailureListener(e -> {
                        yukleniyorAyarla(false);
                        Toast.makeText(appContext, "Paylaşım hatası: " + e.getLocalizedMessage(), Toast.LENGTH_SHORT).show();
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
        BottomSheetDialog sheet = new BottomSheetDialog(requireContext());
        float density = getResources().getDisplayMetrics().density;
        int pad = Math.round(16 * density);

        LinearLayout kok = new LinearLayout(requireContext());
        kok.setOrientation(LinearLayout.VERTICAL);
        kok.setPadding(pad, pad, pad, pad);

        TextView baslik = new TextView(requireContext());
        baslik.setText("Hesap ve Ayarlar");
        baslik.setTextSize(16f);
        baslik.setTypeface(null, Typeface.BOLD);
        baslik.setTextColor(Color.parseColor("#09090B"));
        baslik.setPadding(Math.round(4 * density), 0, 0, Math.round(10 * density));
        kok.addView(baslik);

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
            binding.etSifre.setText("");
            durumGoster("Çıkış yapıldı.");
            ekraniGuncelle();
        }));

        sheet.setContentView(kok);
        sheet.show();
    }

    private MaterialButton menuButonuOlustur(String metin, boolean kirmizi, View.OnClickListener tiklama) {
        MaterialButton btn = new MaterialButton(requireContext(), null,
                com.google.android.material.R.attr.materialButtonOutlinedStyle);
        btn.setText(metin);
        btn.setAllCaps(false);
        btn.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
        btn.setTextColor(kirmizi ? Color.parseColor("#DC2626") : Color.parseColor("#18181B"));
        btn.setStrokeColor(ColorStateList.valueOf(Color.parseColor("#E4E4E7")));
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

    private void ekraniGuncelle() {
        if (binding == null) return;
        takip.kullaniciyiEsitle();
        FirebaseUser kullanici = auth.getCurrentUser();
        baskasininProfili = !TextUtils.isEmpty(hedefUid)
                && (kullanici == null || !hedefUid.equals(kullanici.getUid()));

        if (!baskasininProfili && kullanici == null) {
            temaAnimasyonunuDurdur();
            binding.girisAlani.setVisibility(View.VISIBLE);
            binding.profilAlani.setVisibility(View.GONE);
            binding.profilScroll.setBackgroundColor(Color.WHITE);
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
            binding.profilVitrinAlani.setVisibility(View.VISIBLE);
            binding.ayarlarBolumu.setVisibility(View.GONE);
            binding.btnProfilAyarlar.setVisibility(View.GONE);
            binding.btnProfilTakip.setVisibility(View.VISIBLE);
            if (btnProfildenPaylas != null) btnProfildenPaylas.setVisibility(View.GONE);

            AkisAdapter.Paylasim sahte = new AkisAdapter.Paylasim();
            sahte.yazarUid = uid;
            sahte.benimPaylasimim = false;
            takip.detayButonunuBagla(binding.btnProfilTakip, sahte);
        } else {
            binding.btnProfilAyarlar.setVisibility(View.VISIBLE);
            binding.btnProfilTakip.setVisibility(View.GONE);
            if (btnProfildenPaylas != null) btnProfildenPaylas.setVisibility(View.VISIBLE);
            ayarlarGorunumunuAyarla(ayarlarAcik);

            binding.tvProfilEposta.setText(kullanici.getEmail() != null ? kullanici.getEmail() : "");
            boolean dogrulandi = kullanici.isEmailVerified();
            binding.tvEpostaDurum.setText(dogrulandi ? "E-posta doğrulandı" : "E-posta doğrulanmadı");
            binding.btnEpostaDogrula.setVisibility(dogrulandi ? View.GONE : View.VISIBLE);
        }

        kullaniciBilgisiniYukle(uid, kullanici);
        takipSayilariniGoster(uid);
        kullaniciPaylasimlariniYukle(uid);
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
        BottomSheetDialog sheet = new BottomSheetDialog(requireContext());
        float density = getResources().getDisplayMetrics().density;
        int pad = Math.round(18 * density);

        LinearLayout kok = new LinearLayout(requireContext());
        kok.setOrientation(LinearLayout.VERTICAL);
        kok.setPadding(pad, pad, pad, pad);

        TextView baslik = new TextView(requireContext());
        baslik.setText(takipciMi ? "Takipçiler" : "Takip Edilenler");
        baslik.setTextSize(17f);
        baslik.setTypeface(null, Typeface.BOLD);
        baslik.setTextColor(Color.parseColor("#09090B"));
        kok.addView(baslik);

        TextView durum = new TextView(requireContext());
        durum.setText("Yükleniyor...");
        durum.setTextSize(13f);
        durum.setTextColor(Color.parseColor("#71717A"));
        durum.setPadding(0, Math.round(12 * density), 0, Math.round(8 * density));
        kok.addView(durum);

        LinearLayout listeAlani = new LinearLayout(requireContext());
        listeAlani.setOrientation(LinearLayout.VERTICAL);
        kok.addView(listeAlani);

        ScrollView scroll = new ScrollView(requireContext());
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
        float density = getResources().getDisplayMetrics().density;
        LinearLayout satir = new LinearLayout(requireContext());
        satir.setOrientation(LinearLayout.HORIZONTAL);
        satir.setGravity(Gravity.CENTER_VERTICAL);
        int dikeyPad = Math.round(10 * density);
        satir.setPadding(0, dikeyPad, 0, dikeyPad);

        int avatarBoyut = Math.round(38 * density);
        MaterialCardView avatarKart = new MaterialCardView(requireContext());
        avatarKart.setRadius(avatarBoyut / 2f);
        avatarKart.setCardElevation(0f);
        avatarKart.setStrokeWidth(Math.round(1 * density));
        avatarKart.setStrokeColor(Color.parseColor("#E4E4E7"));
        avatarKart.setCardBackgroundColor(Color.parseColor("#F4F4F5"));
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
            ImageView iv = new ImageView(requireContext());
            iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
            iv.setImageBitmap(bmp);
            avatarKart.addView(iv, new ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        } else {
            TextView tvHarf = new TextView(requireContext());
            String harf = etiket.length() > 1 ? etiket.substring(1, 2).toUpperCase(Locale.ROOT) : "K";
            tvHarf.setText(harf);
            tvHarf.setGravity(Gravity.CENTER);
            tvHarf.setTextSize(15f);
            tvHarf.setTypeface(null, Typeface.BOLD);
            tvHarf.setTextColor(Color.parseColor("#18181B"));
            avatarKart.addView(tvHarf, new ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        }
        satir.addView(avatarKart, avatarLp);

        TextView tvEtiket = new TextView(requireContext());
        tvEtiket.setText(etiket);
        tvEtiket.setTextSize(14.5f);
        tvEtiket.setTypeface(null, Typeface.BOLD);
        tvEtiket.setTextColor(Color.parseColor("#09090B"));
        LinearLayout.LayoutParams etiketLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        satir.addView(tvEtiket, etiketLp);

        TextView tvGit = new TextView(requireContext());
        tvGit.setText("Profili Gör");
        tvGit.setTextSize(12f);
        tvGit.setTextColor(Color.parseColor("#71717A"));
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
                        tumProfilPaylasimlari.add(p);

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
        List<AkisAdapter.Paylasim> gorunen = new ArrayList<>();
        for (AkisAdapter.Paylasim p : tumProfilPaylasimlari) {
            if (seciliRenkHex == null
                    || (p.baskinRenkHex != null && p.baskinRenkHex.equalsIgnoreCase(seciliRenkHex))) {
                gorunen.add(p);
            }
        }
        paylasimAdapter.listeyiGuncelle(gorunen);
        binding.tvProfilPaylasimBos.setVisibility(gorunen.isEmpty() ? View.VISIBLE : View.GONE);
        binding.paylasimlarBaslik.setText(seciliRenkHex == null
                ? "Paylaşımlar"
                : "Paylaşımlar (Renk Filtresi · " + gorunen.size() + ")");
    }

    private void renkPaletiniCiz() {
        if (binding == null) return;
        binding.renkPaletiSeridi.removeAllViews();
        if (profilRenkPaleti.isEmpty()) {
            binding.renkPaletiAlani.setVisibility(View.GONE);
            return;
        }
        binding.renkPaletiAlani.setVisibility(View.VISIBLE);
        float density = getResources().getDisplayMetrics().density;
        int boyut = Math.round(22 * density);
        int bosluk = Math.round(4 * density);

        boolean tumuSecili = (seciliRenkHex == null);
        TextView tvTumu = new TextView(requireContext());
        tvTumu.setText("Tümü");
        tvTumu.setTextSize(11.5f);
        tvTumu.setTypeface(null, Typeface.BOLD);
        tvTumu.setTextColor(tumuSecili ? Color.WHITE : Color.parseColor("#18181B"));
        tvTumu.setPadding(Math.round(10 * density), Math.round(4 * density),
                Math.round(10 * density), Math.round(4 * density));
        GradientDrawable tumuBg = new GradientDrawable();
        tumuBg.setCornerRadius(14 * density);
        tumuBg.setColor(tumuSecili ? Color.parseColor("#18181B") : Color.WHITE);
        tumuBg.setStroke(Math.round(1f * density),
                tumuSecili ? Color.parseColor("#18181B") : Color.parseColor("#D4D4D8"));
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
                View nokta = new View(requireContext());
                GradientDrawable bg = new GradientDrawable();
                bg.setShape(GradientDrawable.OVAL);
                bg.setColor(renk);
                bg.setStroke(
                        Math.round((secili ? 2f : 1f) * density),
                        secili ? Color.parseColor("#09090B") : Color.parseColor("#D4D4D8")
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

    /** Önce kullanıcının profil fotoğrafındaki baskın renge, yoksa paylaşım paletine göre tema animasyonu başlatır. */
    private void profilTemaAnimasyonunuBaslat() {
        if (binding == null) return;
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
        if (renkler.isEmpty()) return;
        int renk1 = renkler.get(0);
        int renk2 = renkler.size() > 1 ? renkler.get(1) : ColorUtils.blendARGB(renk1, Color.WHITE, 0.45f);
        nefesAlanTemaAnimasyonuCalistir(renk1, renk2);
    }

    private void nefesAlanTemaAnimasyonuCalistir(int renk1, int renk2) {
        if (binding == null) return;
        temaAnimasyonunuDurdur();

        int acik1 = ColorUtils.blendARGB(renk1, Color.WHITE, 0.72f);
        int acik2 = ColorUtils.blendARGB(renk2, Color.WHITE, 0.78f);
        int acik3 = ColorUtils.blendARGB(renk1, Color.WHITE, 0.90f);
        int cerceve1 = ColorUtils.blendARGB(renk1, Color.WHITE, 0.35f);
        int cerceve2 = ColorUtils.blendARGB(renk2, Color.WHITE, 0.45f);
        int zeminRengi = ColorUtils.blendARGB(renk1, Color.WHITE, 0.94f);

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

    private void paylasimOnizlemeAc(AkisAdapter.Paylasim p) {
        BottomSheetDialog sheet = new BottomSheetDialog(requireContext());
        ItemAkisPaylasimBinding dBinding = ItemAkisPaylasimBinding.inflate(getLayoutInflater());
        float yogunluk = getResources().getDisplayMetrics().density;
        int renkIkonKoyu = Color.parseColor("#18181B");

        String etiket = !TextUtils.isEmpty(p.yazarAd) ? p.yazarAd : profilSahibiEtiket;
        dBinding.tvYazar.setText(etiket);
        dBinding.tvYazar.setTextSize(16f);
        dBinding.tvYazar.setTypeface(null, Typeface.BOLD);
        dBinding.btnTakip.setVisibility(View.GONE);
        dBinding.btnBegen.setVisibility(View.GONE);
        dBinding.btnYorum.setVisibility(View.GONE);
        dBinding.btnFavori.setVisibility(View.GONE);
        dBinding.btnIndir.setVisibility(View.VISIBLE);
        dBinding.btnIndir.setIconTint(ColorStateList.valueOf(renkIkonKoyu));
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
            params.setMarginStart(Math.round(4 * yogunluk));
            satir.addView(silBtn, params);
            silBtn.setOnClickListener(v -> paylasimiSilOnayla(p, sheet));
        }

        if (!TextUtils.isEmpty(p.konumAdi)) {
            dBinding.tvKonum.setText(p.konumAdi);
            dBinding.tvKonum.setVisibility(View.VISIBLE);
        } else {
            dBinding.tvKonum.setVisibility(View.GONE);
        }

        if (!TextUtils.isEmpty(p.notMetni)) {
            dBinding.tvNot.setText(p.notMetni);
            dBinding.tvNot.setVisibility(View.VISIBLE);
        } else {
            dBinding.tvNot.setVisibility(View.GONE);
        }

        dBinding.ivPaylasimFoto.setAdjustViewBounds(true);
        dBinding.ivPaylasimFoto.setScaleType(ImageView.ScaleType.FIT_CENTER);
        dBinding.ivPaylasimFoto.setMaxHeight(Math.round(460 * yogunluk));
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
            dBinding.getRoot().setCardBackgroundColor(ColorUtils.blendARGB(baskin, Color.WHITE, 0.90f));
            dBinding.getRoot().setStrokeColor(ColorUtils.blendARGB(baskin, Color.WHITE, 0.45f));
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

        if (profilSahibiAvatar != null) {
            dBinding.cardRenkRozeti.setCardBackgroundColor(Color.WHITE);
            ImageView iv = new ImageView(requireContext());
            iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
            iv.setImageBitmap(profilSahibiAvatar);
            dBinding.cardRenkRozeti.addView(iv, new ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        } else {
            dBinding.cardRenkRozeti.setCardBackgroundColor(baskin);
            TextView tvHarf = new TextView(requireContext());
            String harf = etiket.length() > 1 ? etiket.substring(1, 2).toUpperCase(Locale.ROOT) : "K";
            tvHarf.setText(harf);
            tvHarf.setGravity(Gravity.CENTER);
            tvHarf.setTextSize(14f);
            tvHarf.setTypeface(null, Typeface.BOLD);
            tvHarf.setTextColor(Color.WHITE);
            dBinding.cardRenkRozeti.addView(tvHarf, new ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        }

        ScrollView scroll = new ScrollView(requireContext());
        int pad = Math.round(14 * yogunluk);
        scroll.setPadding(pad, pad, pad, pad);
        scroll.addView(dBinding.getRoot());
        sheet.setContentView(scroll);
        sheet.show();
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
        if (takip != null) takip.durdur();
        binding = null;
    }
}