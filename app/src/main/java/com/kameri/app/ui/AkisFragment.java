package com.kameri.app.ui;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.annotation.SuppressLint;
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
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.util.Base64;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.view.animation.DecelerateInterpolator;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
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
import androidx.recyclerview.widget.RecyclerView;
import androidx.recyclerview.widget.StaggeredGridLayoutManager;

import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.WriteBatch;
import com.kameri.app.R;
import com.kameri.app.databinding.FragmentAkisBinding;
import com.kameri.app.databinding.ItemAkisPaylasimBinding;
import com.kameri.app.util.TemaYoneticisi;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public class AkisFragment extends Fragment {

    private static final Map<String, Bitmap> avatarOnbellek = new HashMap<>();
    private static final Map<String, String> yazarAdOnbellek = new HashMap<>();
    private static final Map<String, String> gorselEtiketOnbellek = new HashMap<>();

    // Profilden geri dönünce aynı paylaşımı tekrar açmak için
    @Nullable private static String bekleyenDetayPaylasimId = null;
    private static boolean bekleyenDetayYorumAcik = false;

    private FragmentAkisBinding binding;
    private FirebaseAuth auth;
    private FirebaseFirestore db;
    private AkisAdapter adapter;

    private final List<AkisAdapter.Paylasim> tumListe = new ArrayList<>();
    private final Set<String> favoriIdleri = new HashSet<>();
    private AkisTakipYoneticisi takip;
    private String aramaSorgusu = "";

    // Satır içi açılır renk filtresi çubuğu
    @Nullable private String seciliRenkGrubu = null;
    @Nullable private MaterialCardView btnRenkFiltreKarti = null;
    @Nullable private HorizontalScrollView renkCubuguScroll = null;
    @Nullable private LinearLayout renkCubuguIcerik = null;
    private boolean renkCubuguAcik = false;

    // Aranan kullanıcıları gösteren yatay şerit
    @Nullable private HorizontalScrollView kullaniciAramaScroll = null;
    @Nullable private LinearLayout kullaniciAramaIcerik = null;

    // Pinterest tarzı kaydırmada gizlenen/açılan filtre satırı
    @Nullable private View filtreSatiri = null;
    private int filtreSatiriYukseklik = 0;
    private boolean filtreSatiriGizli = false;
    @Nullable private ValueAnimator filtreAnimasyonu = null;

    private final Set<String> avatarYuklenenler = new HashSet<>();

    private final ActivityResultLauncher<String> fotoSecici =
            registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
                if (uri != null) {
                    paylasimDiyalogunuAc(uri);
                }
            });

    public AkisFragment() {
        super(R.layout.fragment_akis);
    }

    @SuppressLint("ClickableViewAccessibility")
    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        binding = FragmentAkisBinding.bind(view);
        auth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        avatarYuklenenler.clear();

        adapter = new AkisAdapter(new AkisAdapter.EtkilesimDinleyici() {
            @Override
            public void onKartTiklandi(AkisAdapter.Paylasim paylasim) {
                renkCubugunuKapat();
                paylasimDetayPaneliniAc(paylasim, false);
            }

            @Override
            public void onSilTiklandi(AkisAdapter.Paylasim paylasim) {
                paylasimiSilOnayla(paylasim, null);
            }

            @Override
            public void onYazarTiklandi(AkisAdapter.Paylasim paylasim) {
                renkCubugunuKapat();
                kullaniciProfiliniAc(paylasim.yazarUid, null, false);
            }
        });

        StaggeredGridLayoutManager layoutManager =
                new StaggeredGridLayoutManager(2, StaggeredGridLayoutManager.VERTICAL);
        layoutManager.setGapStrategy(StaggeredGridLayoutManager.GAP_HANDLING_MOVE_ITEMS_BETWEEN_SPANS);
        binding.rvAkis.setLayoutManager(layoutManager);
        binding.rvAkis.setAdapter(adapter);

        filtreSatiri = filtreSatiriniBul();
        filtreSatiriGizli = false;
        filtreSatiriYukseklik = 0;

        binding.rvAkis.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override
            public void onScrollStateChanged(@NonNull RecyclerView recyclerView, int newState) {
                if (newState == RecyclerView.SCROLL_STATE_DRAGGING && renkCubuguAcik) {
                    renkCubugunuKapat();
                }
            }

            @Override
            public void onScrolled(@NonNull RecyclerView recyclerView, int dx, int dy) {
                if (Math.abs(dy) > 4 && renkCubuguAcik) {
                    renkCubugunuKapat();
                }
                if (dy > 10 && !filtreSatiriGizli) {
                    filtreSatiriniGosterGizle(false);
                } else if ((dy < -10 || !recyclerView.canScrollVertically(-1)) && filtreSatiriGizli) {
                    filtreSatiriniGosterGizle(true);
                }
            }
        });

        final float[] dokunmaBaslangicY = {0f};
        binding.rvAkis.setOnTouchListener((v, event) -> {
            if (event.getAction() == MotionEvent.ACTION_DOWN) {
                dokunmaBaslangicY[0] = event.getY();
                if (renkCubuguAcik) {
                    renkCubugunuKapat();
                }
            } else if (event.getAction() == MotionEvent.ACTION_MOVE) {
                float farkY = event.getY() - dokunmaBaslangicY[0];
                if (farkY > 40 && filtreSatiriGizli) {
                    filtreSatiriniGosterGizle(true);
                } else if (farkY < -40 && !filtreSatiriGizli) {
                    filtreSatiriniGosterGizle(false);
                }
            }
            return false;
        });

        binding.cardProfilAvatar.setOnClickListener(v -> {
            renkCubugunuKapat();
            NavHostFragment.findNavController(this).navigate(R.id.giris_profil_ekrani);
        });

        renkFiltresiButonunuEkle();
        renkCubugunuOlustur();
        kullaniciAramaSeridiniOlustur();

        binding.etAkisArama.setOnFocusChangeListener((v, hasFocus) -> {
            if (hasFocus && renkCubuguAcik) {
                renkCubugunuKapat();
            }
        });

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
            renkCubugunuKapat();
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

        // Favorilerim artık Profil ekranında; Akışta Tümü ve Takip Edilenler yer alır
        binding.btnFiltreFavoriler.setVisibility(View.GONE);
        binding.btnFiltreTakip.setText("Takip Edilenler");

        takip = new AkisTakipYoneticisi(requireContext(), () -> {
            filtreButonlariniGuncelle();
            listeyiFiltreleVeGoster();
        });
        binding.btnFiltreTakip.setOnClickListener(v -> {
            renkCubugunuKapat();
            if (!takip.filtreyiAc()) return;
            filtreButonlariniGuncelle();
            listeyiFiltreleVeGoster();
        });

        binding.btnFiltreTumu.setOnClickListener(v -> {
            renkCubugunuKapat();
            takip.filtreyiKapat();
            filtreButonlariniGuncelle();
            listeyiFiltreleVeGoster();
        });

        filtreButonlariniGuncelle();
        favorileriYukle();
        akisiYukle();
        profilAvatariniGuncelle();
    }

    private void kullaniciAramaSeridiniOlustur() {
        if (binding == null || !(binding.rvAkis.getParent() instanceof LinearLayout)) return;
        LinearLayout anaSutun = (LinearLayout) binding.rvAkis.getParent();
        int rvIndex = anaSutun.indexOfChild(binding.rvAkis);
        if (rvIndex < 0) return;

        float d = getResources().getDisplayMetrics().density;
        HorizontalScrollView scroll = new HorizontalScrollView(requireContext());
        scroll.setHorizontalScrollBarEnabled(false);
        scroll.setVisibility(View.GONE);
        scroll.setPadding(Math.round(4 * d), Math.round(4 * d), Math.round(4 * d), Math.round(6 * d));

        LinearLayout icerik = new LinearLayout(requireContext());
        icerik.setOrientation(LinearLayout.HORIZONTAL);
        icerik.setGravity(Gravity.CENTER_VERTICAL);
        scroll.addView(icerik, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        anaSutun.addView(scroll, rvIndex, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        kullaniciAramaScroll = scroll;
        kullaniciAramaIcerik = icerik;
    }

    private void kullaniciAramaSeridiniGuncelle() {
        if (kullaniciAramaScroll == null || kullaniciAramaIcerik == null || !isAdded()) return;
        String sorgu = aramaSorgusu.startsWith("@") ? aramaSorgusu.substring(1) : aramaSorgusu;
        if (sorgu.length() < 2) {
            kullaniciAramaScroll.setVisibility(View.GONE);
            kullaniciAramaIcerik.removeAllViews();
            return;
        }
        Locale tr = Locale.forLanguageTag("tr");
        db.collection("users").limit(40).get()
                .addOnSuccessListener(snap -> {
                    if (!isAdded() || kullaniciAramaScroll == null || kullaniciAramaIcerik == null) return;
                    kullaniciAramaIcerik.removeAllViews();
                    Context ctx = requireContext();
                    float d = getResources().getDisplayMetrics().density;
                    int chipZemin = TemaYoneticisi.karanlikModMu(ctx)
                            ? Color.parseColor("#27272A")
                            : Color.parseColor("#F4F4F5");
                    int bulunan = 0;

                    for (DocumentSnapshot doc : snap.getDocuments()) {
                        String kAdi = doc.getString("kullaniciAdi");
                        String ad = doc.getString("ad");
                        if (TextUtils.isEmpty(kAdi)) continue;
                        String kLow = kAdi.toLowerCase(tr);
                        String adLow = ad != null ? ad.toLowerCase(tr) : "";
                        if (!kLow.contains(sorgu) && !adLow.contains(sorgu)) continue;

                        bulunan++;
                        String uid = doc.getId();
                        MaterialCardView chip = new MaterialCardView(ctx);
                        chip.setRadius(18 * d);
                        chip.setCardElevation(0f);
                        chip.setCardBackgroundColor(chipZemin);
                        chip.setStrokeWidth(Math.round(1 * d));
                        chip.setStrokeColor(TemaYoneticisi.kenarlikRengi(ctx));

                        TextView tv = new TextView(ctx);
                        tv.setText("@" + kAdi.trim());
                        tv.setTextSize(13f);
                        tv.setTypeface(null, Typeface.BOLD);
                        tv.setTextColor(TemaYoneticisi.anaMetinRengi(ctx));
                        tv.setPadding(Math.round(12 * d), Math.round(7 * d), Math.round(12 * d), Math.round(7 * d));
                        chip.addView(tv);

                        chip.setOnClickListener(v -> kullaniciProfiliniAc(uid, null, false));
                        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                        lp.setMarginEnd(Math.round(8 * d));
                        kullaniciAramaIcerik.addView(chip, lp);
                    }
                    kullaniciAramaScroll.setVisibility(bulunan > 0 ? View.VISIBLE : View.GONE);
                });
    }

    @Nullable
    private View filtreSatiriniBul() {
        if (binding == null || !(binding.rvAkis.getParent() instanceof ViewGroup)) return null;
        ViewGroup anaSutun = (ViewGroup) binding.rvAkis.getParent();
        View mevcut = binding.btnFiltreTumu;
        while (mevcut != null && mevcut.getParent() instanceof View) {
            if (mevcut.getParent() == anaSutun) {
                return mevcut;
            }
            mevcut = (View) mevcut.getParent();
        }
        return null;
    }

    private void filtreSatiriniGosterGizle(boolean goster) {
        if (filtreSatiri == null) return;
        if (filtreAnimasyonu != null) {
            filtreAnimasyonu.cancel();
            filtreAnimasyonu = null;
        }

        if (!goster) {
            filtreSatiriGizli = true;
            int mevcutYukseklik = filtreSatiri.getHeight();
            if (mevcutYukseklik > 0 && filtreSatiriYukseklik <= 0) {
                filtreSatiriYukseklik = mevcutYukseklik;
            }
            if (mevcutYukseklik <= 0) {
                filtreSatiri.setVisibility(View.GONE);
                return;
            }
            ValueAnimator anim = ValueAnimator.ofInt(mevcutYukseklik, 0);
            anim.setDuration(180);
            anim.setInterpolator(new DecelerateInterpolator());
            anim.addUpdateListener(a -> {
                if (filtreSatiri == null) return;
                ViewGroup.LayoutParams lp = filtreSatiri.getLayoutParams();
                lp.height = (int) a.getAnimatedValue();
                filtreSatiri.setLayoutParams(lp);
            });
            anim.addListener(new AnimatorListenerAdapter() {
                @Override
                public void onAnimationEnd(Animator animation) {
                    if (filtreSatiri != null && filtreSatiriGizli) {
                        filtreSatiri.setVisibility(View.GONE);
                    }
                }
            });
            filtreAnimasyonu = anim;
            anim.start();
        } else {
            filtreSatiriGizli = false;
            filtreSatiri.setVisibility(View.VISIBLE);
            int hedef = filtreSatiriYukseklik;
            if (hedef <= 0) {
                ViewGroup.LayoutParams lp = filtreSatiri.getLayoutParams();
                lp.height = ViewGroup.LayoutParams.WRAP_CONTENT;
                filtreSatiri.setLayoutParams(lp);
                return;
            }
            int baslangic = filtreSatiri.getHeight();
            ValueAnimator anim = ValueAnimator.ofInt(baslangic, hedef);
            anim.setDuration(180);
            anim.setInterpolator(new DecelerateInterpolator());
            anim.addUpdateListener(a -> {
                if (filtreSatiri == null) return;
                ViewGroup.LayoutParams lp = filtreSatiri.getLayoutParams();
                lp.height = (int) a.getAnimatedValue();
                filtreSatiri.setLayoutParams(lp);
            });
            anim.addListener(new AnimatorListenerAdapter() {
                @Override
                public void onAnimationEnd(Animator animation) {
                    if (filtreSatiri != null && !filtreSatiriGizli) {
                        ViewGroup.LayoutParams lp = filtreSatiri.getLayoutParams();
                        lp.height = ViewGroup.LayoutParams.WRAP_CONTENT;
                        filtreSatiri.setLayoutParams(lp);
                    }
                }
            });
            filtreAnimasyonu = anim;
            anim.start();
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        profilAvatariniGuncelle();
        bekleyenDetayiKontrolEt();
    }

    private void renkFiltresiButonunuEkle() {
        if (binding == null) return;
        ViewGroup hedefSatir = null;
        int eklemeSirasi = -1;

        if (binding.cardProfilAvatar.getParent() instanceof LinearLayout) {
            hedefSatir = (LinearLayout) binding.cardProfilAvatar.getParent();
            eklemeSirasi = hedefSatir.indexOfChild(binding.cardProfilAvatar);
        } else if (binding.btnFiltreTakip.getParent() instanceof LinearLayout) {
            hedefSatir = (LinearLayout) binding.btnFiltreTakip.getParent();
            eklemeSirasi = hedefSatir.getChildCount();
        }
        if (hedefSatir == null || eklemeSirasi < 0) return;

        Context ctx = requireContext();
        float density = getResources().getDisplayMetrics().density;
        int kartBoyut = Math.round(40 * density);
        int carkBoyut = Math.round(22 * density);

        MaterialCardView kart = new MaterialCardView(ctx);
        kart.setRadius(12 * density);
        kart.setCardElevation(0f);
        kart.setCardBackgroundColor(TemaYoneticisi.kartZemini(ctx));
        kart.setStrokeWidth(Math.round(1f * density));
        kart.setStrokeColor(TemaYoneticisi.kenarlikRengi(ctx));
        kart.setContentDescription("Renk filtresi");

        View cark = new View(ctx);
        cark.setBackground(gokkusagiCarkiOlustur(0, Color.TRANSPARENT));

        FrameLayout.LayoutParams carkLp = new FrameLayout.LayoutParams(carkBoyut, carkBoyut);
        carkLp.gravity = Gravity.CENTER;
        kart.addView(cark, carkLp);

        LinearLayout.LayoutParams kartLp = new LinearLayout.LayoutParams(kartBoyut, kartBoyut);
        kartLp.gravity = Gravity.CENTER_VERTICAL;
        kartLp.setMarginEnd(Math.round(8 * density));
        hedefSatir.addView(kart, eklemeSirasi, kartLp);

        btnRenkFiltreKarti = kart;
        renkButonuGorunumunuGuncelle();
        kart.setOnClickListener(v -> {
            if (renkCubuguAcik) {
                renkCubugunuKapat();
            } else {
                renkCubugunuAc();
            }
        });
    }

    private void renkCubugunuOlustur() {
        if (binding == null) return;
        if (!(binding.rvAkis.getParent() instanceof LinearLayout)) return;
        LinearLayout anaSutun = (LinearLayout) binding.rvAkis.getParent();
        int rvIndex = anaSutun.indexOfChild(binding.rvAkis);
        if (rvIndex < 0) return;

        float density = getResources().getDisplayMetrics().density;

        HorizontalScrollView scroll = new HorizontalScrollView(requireContext());
        scroll.setHorizontalScrollBarEnabled(false);
        scroll.setVisibility(View.GONE);
        scroll.setPadding(Math.round(4 * density), Math.round(6 * density),
                Math.round(4 * density), Math.round(8 * density));

        LinearLayout icerik = new LinearLayout(requireContext());
        icerik.setOrientation(LinearLayout.HORIZONTAL);
        icerik.setGravity(Gravity.CENTER_VERTICAL);
        scroll.addView(icerik, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        LinearLayout.LayoutParams scrollLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        anaSutun.addView(scroll, rvIndex, scrollLp);

        renkCubuguScroll = scroll;
        renkCubuguIcerik = icerik;
    }

    private void renkCubugunuAc() {
        if (renkCubuguScroll == null || renkCubuguAcik) return;
        renkCubuguAcik = true;
        renkCubugunuDoldur();

        int genislik = binding != null ? binding.getRoot().getWidth() : 0;
        if (genislik <= 0) {
            renkCubuguScroll.setVisibility(View.VISIBLE);
        } else {
            renkCubuguScroll.setVisibility(View.VISIBLE);
            renkCubuguScroll.measure(
                    View.MeasureSpec.makeMeasureSpec(genislik, View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
            );
            int hedef = renkCubuguScroll.getMeasuredHeight();
            ViewGroup.LayoutParams lp = renkCubuguScroll.getLayoutParams();
            lp.height = 0;
            renkCubuguScroll.setLayoutParams(lp);

            ValueAnimator anim = ValueAnimator.ofInt(0, hedef);
            anim.setDuration(200);
            anim.setInterpolator(new DecelerateInterpolator());
            anim.addUpdateListener(a -> {
                if (renkCubuguScroll == null) return;
                ViewGroup.LayoutParams p = renkCubuguScroll.getLayoutParams();
                p.height = (int) a.getAnimatedValue();
                renkCubuguScroll.setLayoutParams(p);
            });
            anim.addListener(new AnimatorListenerAdapter() {
                @Override
                public void onAnimationEnd(Animator animation) {
                    if (renkCubuguScroll == null) return;
                    ViewGroup.LayoutParams p = renkCubuguScroll.getLayoutParams();
                    p.height = ViewGroup.LayoutParams.WRAP_CONTENT;
                    renkCubuguScroll.setLayoutParams(p);
                }
            });
            anim.start();
        }
        renkButonuGorunumunuGuncelle();
    }

    private void renkCubugunuKapat() {
        if (renkCubuguScroll == null || !renkCubuguAcik) return;
        renkCubuguAcik = false;

        int baslangic = renkCubuguScroll.getHeight();
        if (baslangic <= 0) {
            renkCubuguScroll.setVisibility(View.GONE);
            renkButonuGorunumunuGuncelle();
            return;
        }

        ValueAnimator anim = ValueAnimator.ofInt(baslangic, 0);
        anim.setDuration(170);
        anim.setInterpolator(new DecelerateInterpolator());
        anim.addUpdateListener(a -> {
            if (renkCubuguScroll == null) return;
            ViewGroup.LayoutParams p = renkCubuguScroll.getLayoutParams();
            p.height = (int) a.getAnimatedValue();
            renkCubuguScroll.setLayoutParams(p);
        });
        anim.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                if (renkCubuguScroll == null) return;
                renkCubuguScroll.setVisibility(View.GONE);
                ViewGroup.LayoutParams p = renkCubuguScroll.getLayoutParams();
                p.height = ViewGroup.LayoutParams.WRAP_CONTENT;
                renkCubuguScroll.setLayoutParams(p);
            }
        });
        anim.start();
        renkButonuGorunumunuGuncelle();
    }

    private void renkCubugunuDoldur() {
        if (renkCubuguIcerik == null || !isAdded()) return;
        renkCubuguIcerik.removeAllViews();
        Context ctx = requireContext();

        Map<String, Integer> mevcutRenkler = new LinkedHashMap<>();
        for (AkisAdapter.Paylasim p : tumListe) {
            if (TextUtils.isEmpty(p.baskinRenkHex)) continue;
            try {
                int renk = Color.parseColor(p.baskinRenkHex);
                String grup = renkGrubuBul(renk);
                if (!mevcutRenkler.containsKey(grup)) {
                    mevcutRenkler.put(grup, renkGrubuTemsilRengi(grup));
                }
            } catch (Exception ignored) {
            }
        }

        float density = getResources().getDisplayMetrics().density;
        int daireBoyut = Math.round(34 * density);
        int seciliCerceve = TemaYoneticisi.anaMetinRengi(ctx);
        int normalCerceve = TemaYoneticisi.karanlikModMu(ctx)
                ? Color.parseColor("#52525B")
                : Color.parseColor("#D4D4D8");

        boolean tumuSecili = (seciliRenkGrubu == null);
        renkCubuguIcerik.addView(renkCubuguOgesiOlustur(
                "Tümü",
                gokkusagiCarkiOlustur(
                        Math.round((tumuSecili ? 2.5f : 1f) * density),
                        tumuSecili ? seciliCerceve : normalCerceve
                ),
                tumuSecili,
                daireBoyut,
                density,
                v -> {
                    seciliRenkGrubu = null;
                    listeyiFiltreleVeGoster();
                    renkCubugunuKapat();
                }
        ));

        for (Map.Entry<String, Integer> entry : mevcutRenkler.entrySet()) {
            String grupAdi = entry.getKey();
            int renk = entry.getValue();
            boolean secili = grupAdi.equals(seciliRenkGrubu);

            GradientDrawable daireBg = new GradientDrawable();
            daireBg.setShape(GradientDrawable.OVAL);
            daireBg.setColor(renk);
            daireBg.setStroke(
                    Math.round((secili ? 2.5f : 1.2f) * density),
                    secili ? seciliCerceve : normalCerceve
            );

            renkCubuguIcerik.addView(renkCubuguOgesiOlustur(
                    grupAdi,
                    daireBg,
                    secili,
                    daireBoyut,
                    density,
                    v -> {
                        seciliRenkGrubu = grupAdi.equals(seciliRenkGrubu) ? null : grupAdi;
                        listeyiFiltreleVeGoster();
                        renkCubugunuKapat();
                    }
            ));
        }
    }

    private View renkCubuguOgesiOlustur(String etiket, GradientDrawable daireBg, boolean secili,
                                        int daireBoyut, float density, View.OnClickListener tiklama) {
        Context ctx = requireContext();
        LinearLayout oge = new LinearLayout(ctx);
        oge.setOrientation(LinearLayout.VERTICAL);
        oge.setGravity(Gravity.CENTER_HORIZONTAL);
        oge.setMinimumWidth(Math.round(64 * density));
        oge.setPadding(Math.round(6 * density), Math.round(4 * density),
                Math.round(6 * density), Math.round(4 * density));

        View daire = new View(ctx);
        daire.setBackground(daireBg);
        LinearLayout.LayoutParams daireLp = new LinearLayout.LayoutParams(daireBoyut, daireBoyut);
        daireLp.gravity = Gravity.CENTER_HORIZONTAL;
        oge.addView(daire, daireLp);

        TextView tvAd = new TextView(ctx);
        tvAd.setText(etiket);
        tvAd.setSingleLine(true);
        tvAd.setGravity(Gravity.CENTER);
        tvAd.setTextSize(11.5f);
        tvAd.setTypeface(null, secili ? Typeface.BOLD : Typeface.NORMAL);
        tvAd.setTextColor(secili ? TemaYoneticisi.anaMetinRengi(ctx) : TemaYoneticisi.ikincilMetinRengi(ctx));
        tvAd.setPadding(0, Math.round(4 * density), 0, 0);
        LinearLayout.LayoutParams adLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        adLp.gravity = Gravity.CENTER_HORIZONTAL;
        oge.addView(tvAd, adLp);

        oge.setOnClickListener(tiklama);
        return oge;
    }

    private GradientDrawable gokkusagiCarkiOlustur(int cerceveKalinlik, int cerceveRenk) {
        GradientDrawable bg = new GradientDrawable();
        bg.setShape(GradientDrawable.OVAL);
        bg.setGradientType(GradientDrawable.SWEEP_GRADIENT);
        bg.setColors(new int[]{
                Color.parseColor("#FF1744"),
                Color.parseColor("#FF9100"),
                Color.parseColor("#FFEA00"),
                Color.parseColor("#00E676"),
                Color.parseColor("#00B0FF"),
                Color.parseColor("#651FFF"),
                Color.parseColor("#FF1744")
        });
        if (cerceveKalinlik > 0) {
            bg.setStroke(cerceveKalinlik, cerceveRenk);
        }
        return bg;
    }

    private void renkButonuGorunumunuGuncelle() {
        if (btnRenkFiltreKarti == null || !isAdded()) return;
        Context ctx = requireContext();
        float density = getResources().getDisplayMetrics().density;
        btnRenkFiltreKarti.setCardBackgroundColor(TemaYoneticisi.kartZemini(ctx));
        if (seciliRenkGrubu != null || renkCubuguAcik) {
            btnRenkFiltreKarti.setStrokeColor(TemaYoneticisi.vurguZemini(ctx));
            btnRenkFiltreKarti.setStrokeWidth(Math.round(1.8f * density));
        } else {
            btnRenkFiltreKarti.setStrokeColor(TemaYoneticisi.kenarlikRengi(ctx));
            btnRenkFiltreKarti.setStrokeWidth(Math.round(1f * density));
        }
    }

    private String renkGrubuBul(int renk) {
        float[] hsv = new float[3];
        Color.colorToHSV(renk, hsv);
        float h = hsv[0];
        float s = hsv[1];
        float v = hsv[2];

        if (v < 0.22f) return "Siyah";
        if (s < 0.16f) return "Gri";
        if ((h >= 15f && h < 45f) && v < 0.65f) return "Kahverengi";
        if (h < 15f || h >= 340f) return "Kırmızı";
        if (h < 42f) return "Turuncu";
        if (h < 70f) return "Sarı";
        if (h < 165f) return "Yeşil";
        if (h < 255f) return "Mavi";
        return "Mor";
    }

    private int renkGrubuTemsilRengi(String grup) {
        switch (grup) {
            case "Siyah": return Color.parseColor("#18181B");
            case "Gri": return Color.parseColor("#71717A");
            case "Kırmızı": return Color.parseColor("#DC2626");
            case "Turuncu": return Color.parseColor("#EA580C");
            case "Sarı": return Color.parseColor("#EAB308");
            case "Yeşil": return Color.parseColor("#16A34A");
            case "Mavi": return Color.parseColor("#2563EB");
            case "Mor": return Color.parseColor("#7C3AED");
            case "Kahverengi": return Color.parseColor("#7C4A2D");
            default: return Color.parseColor("#3F3F46");
        }
    }

    private String gorselEtiketleriniGetir(AkisAdapter.Paylasim p) {
        if (TextUtils.isEmpty(p.id)) return "";
        String mevcut = gorselEtiketOnbellek.get(p.id);
        if (mevcut != null) return mevcut;

        if (TextUtils.isEmpty(p.fotoBase64)) return "";
        try {
            byte[] bytes = Base64.decode(p.fotoBase64, Base64.DEFAULT);
            BitmapFactory.Options opts = new BitmapFactory.Options();
            opts.inSampleSize = 8;
            Bitmap kucuk = BitmapFactory.decodeByteArray(bytes, 0, bytes.length, opts);
            if (kucuk == null) return "";

            String etiketler = bitmaptenEtiketCikar(kucuk);
            kucuk.recycle();
            gorselEtiketOnbellek.put(p.id, etiketler);
            return etiketler;
        } catch (Exception e) {
            return "";
        }
    }

    private String bitmaptenEtiketCikar(Bitmap bmp) {
        int w = bmp.getWidth();
        int h = bmp.getHeight();
        int adimX = Math.max(1, w / 16);
        int adimY = Math.max(1, h / 16);

        float toplamParlaklik = 0f;
        int toplamPiksel = 0;
        int koyuPiksel = 0;
        int maviPiksel = 0;
        int yesilPiksel = 0;
        int sicakPiksel = 0;
        int beyazPiksel = 0;
        float[] hsv = new float[3];

        for (int y = 0; y < h; y += adimY) {
            for (int x = 0; x < w; x += adimX) {
                int c = bmp.getPixel(x, y);
                Color.colorToHSV(c, hsv);
                float hue = hsv[0];
                float sat = hsv[1];
                float val = hsv[2];

                toplamParlaklik += val;
                toplamPiksel++;

                if (val < 0.28f) koyuPiksel++;
                if (val > 0.82f && sat < 0.18f) beyazPiksel++;
                if (sat > 0.22f && val > 0.20f) {
                    if (hue >= 180f && hue <= 260f) maviPiksel++;
                    else if (hue >= 70f && hue < 170f) yesilPiksel++;
                    else if (hue < 55f || hue >= 335f) sicakPiksel++;
                }
            }
        }
        if (toplamPiksel == 0) return "";

        float ortParlaklik = toplamParlaklik / toplamPiksel;
        float koyuOran = (float) koyuPiksel / toplamPiksel;
        float maviOran = (float) maviPiksel / toplamPiksel;
        float yesilOran = (float) yesilPiksel / toplamPiksel;
        float sicakOran = (float) sicakPiksel / toplamPiksel;
        float beyazOran = (float) beyazPiksel / toplamPiksel;

        StringBuilder sb = new StringBuilder();
        if (ortParlaklik < 0.36f || koyuOran > 0.45f) {
            sb.append("gece karanlık akşam yıldız ışık ");
        } else if (ortParlaklik > 0.62f) {
            sb.append("gündüz aydınlık güneş ");
        }
        if (maviOran > 0.22f) {
            sb.append("mavi gökyüzü deniz bulut ");
        }
        if (yesilOran > 0.20f) {
            sb.append("doğa yeşil ağaç orman manzara ");
        }
        if (sicakOran > 0.24f) {
            sb.append("sonbahar gün batımı sıcak turuncu sarı kırmızı ");
        }
        if (beyazOran > 0.35f) {
            sb.append("beyaz kar kış afiş belge ");
        }
        return sb.toString();
    }

    private void kullaniciProfiliniAc(@Nullable String hedefUid, @Nullable String donulecekPostId, boolean yorumlarAcikMi) {
        if (TextUtils.isEmpty(hedefUid)) return;
        bekleyenDetayPaylasimId = donulecekPostId;
        bekleyenDetayYorumAcik = yorumlarAcikMi;
        Bundle args = new Bundle();
        args.putString(GirisProfilFragment.ARG_HEDEF_UID, hedefUid);
        NavHostFragment.findNavController(this).navigate(R.id.giris_profil_ekrani, args);
    }

    private void bekleyenDetayiKontrolEt() {
        if (binding == null || TextUtils.isEmpty(bekleyenDetayPaylasimId) || tumListe.isEmpty()) return;
        String arananId = bekleyenDetayPaylasimId;
        boolean yorumAc = bekleyenDetayYorumAcik;
        for (AkisAdapter.Paylasim p : tumListe) {
            if (arananId.equals(p.id)) {
                bekleyenDetayPaylasimId = null;
                bekleyenDetayYorumAcik = false;
                binding.rvAkis.post(() -> {
                    if (isAdded() && binding != null) {
                        paylasimDetayPaneliniAc(p, yorumAc);
                    }
                });
                break;
            }
        }
    }

    private String etiketNormalizeEt(@Nullable String ham) {
        if (TextUtils.isEmpty(ham)) return "@kullanici";
        String temiz = ham.trim();
        if (temiz.startsWith("@") && !temiz.contains(" ") && temiz.length() > 1) {
            return temiz;
        }
        return "@kullanici";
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

    private void paylasimDetayPaneliniAc(AkisAdapter.Paylasim p, boolean yorumlariAcikBaslat) {
        Context ctx = requireContext();
        BottomSheetDialog sheet = new BottomSheetDialog(ctx);
        if (sheet.getWindow() != null) {
            sheet.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        }
        ItemAkisPaylasimBinding dBinding = ItemAkisPaylasimBinding.inflate(getLayoutInflater());
        float yogunluk = getResources().getDisplayMetrics().density;

        boolean karanlik = TemaYoneticisi.karanlikModMu(ctx);
        int renkAnaYazi = TemaYoneticisi.anaMetinRengi(ctx);
        int renkIkincilYazi = TemaYoneticisi.ikincilMetinRengi(ctx);
        int renkIkon = TemaYoneticisi.anaMetinRengi(ctx);
        int renkCerceve = TemaYoneticisi.kenarlikRengi(ctx);
        int renkButonZemin = TemaYoneticisi.kartZemini(ctx);
        int renkChipZemin = karanlik ? Color.parseColor("#27272A") : Color.parseColor("#F4F4F5");
        int renkKalpKirmizi = Color.parseColor("#F43F5E");
        int renkSilKirmizi = karanlik ? Color.parseColor("#F87171") : Color.parseColor("#DC2626");

        String yazarEtiket = etiketNormalizeEt(p.yazarAd);
        dBinding.tvYazar.setText(yazarEtiket);
        dBinding.tvYazar.setTextColor(renkAnaYazi);
        dBinding.tvYazar.setTextSize(16f);
        dBinding.tvYazar.setTypeface(null, Typeface.BOLD);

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
            dBinding.getRoot().setCardBackgroundColor(TemaYoneticisi.tonlaHarmanla(ctx, baskin, 0.92f, 0.84f));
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
        dBinding.cardRenkRozeti.setStrokeWidth(Math.round(1.2f * yogunluk));
        dBinding.cardRenkRozeti.setStrokeColor(TemaYoneticisi.cerceveHarmanla(ctx, baskin));
        dBinding.cardRenkRozeti.removeAllViews();
        dBinding.cardRenkRozeti.setVisibility(View.VISIBLE);

        Bitmap yazarAvatar = p.yazarAvatar != null
                ? p.yazarAvatar
                : (!TextUtils.isEmpty(p.yazarUid) ? avatarOnbellek.get(p.yazarUid) : null);
        if (yazarAvatar != null) {
            dBinding.cardRenkRozeti.setCardBackgroundColor(renkButonZemin);
            ImageView iv = new ImageView(ctx);
            iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
            iv.setImageBitmap(yazarAvatar);
            dBinding.cardRenkRozeti.addView(iv, new ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        } else {
            int rozetZemin = (karanlik && ColorUtils.calculateLuminance(baskin) < 0.08)
                    ? Color.parseColor("#3F3F46")
                    : baskin;
            dBinding.cardRenkRozeti.setCardBackgroundColor(rozetZemin);
            TextView tvHarf = new TextView(ctx);
            String harfKaynak = yazarEtiket.length() > 1 ? yazarEtiket.substring(1) : yazarEtiket;
            tvHarf.setText(harfKaynak.substring(0, 1).toUpperCase(Locale.ROOT));
            tvHarf.setGravity(Gravity.CENTER);
            tvHarf.setTextSize(14f);
            tvHarf.setTypeface(null, Typeface.BOLD);
            tvHarf.setTextColor(Color.WHITE);
            dBinding.cardRenkRozeti.addView(tvHarf, new ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        }

        Runnable butonlariYenile = () -> {
            dBinding.btnBegen.setText(String.valueOf(Math.max(0L, p.begeniSayisi)));
            dBinding.btnBegen.setTextColor(renkIkon);
            dBinding.btnBegen.setBackgroundTintList(ColorStateList.valueOf(renkButonZemin));
            dBinding.btnBegen.setStrokeColor(ColorStateList.valueOf(renkCerceve));
            dBinding.btnBegen.setStrokeWidth(Math.round(yogunluk));
            if (p.begenildiMi) {
                dBinding.btnBegen.setIconResource(R.drawable.ic_kalp_dolu);
                dBinding.btnBegen.setIconTint(ColorStateList.valueOf(renkKalpKirmizi));
            } else {
                dBinding.btnBegen.setIconResource(R.drawable.ic_kalp_bos);
                dBinding.btnBegen.setIconTint(ColorStateList.valueOf(renkIkon));
            }

            dBinding.btnYorum.setText(String.valueOf(Math.max(0L, p.yorumSayisi)));
            dBinding.btnYorum.setTextColor(renkIkon);
            dBinding.btnYorum.setIconTint(ColorStateList.valueOf(renkIkon));
            dBinding.btnYorum.setBackgroundTintList(ColorStateList.valueOf(renkButonZemin));
            dBinding.btnYorum.setStrokeColor(ColorStateList.valueOf(renkCerceve));
            dBinding.btnYorum.setStrokeWidth(Math.round(yogunluk));

            if (p.favoriMi) {
                dBinding.btnFavori.setIconResource(R.drawable.ic_favori_dolu);
                dBinding.btnFavori.setIconTint(ColorStateList.valueOf(renkIkon));
            } else {
                dBinding.btnFavori.setIconResource(R.drawable.ic_favori_bos);
                dBinding.btnFavori.setIconTint(ColorStateList.valueOf(renkIkon));
            }
            dBinding.btnIndir.setIconTint(ColorStateList.valueOf(renkIkon));
        };
        butonlariYenile.run();
        takip.detayButonunuBagla(dBinding.btnTakip, p);

        // Kök panel: üstte kaydırılabilir kart + yorumlar, altta sabit yanıt önizleme + yazma kutusu
        LinearLayout kokPanel = new LinearLayout(ctx);
        kokPanel.setOrientation(LinearLayout.VERTICAL);
        kokPanel.setBackgroundColor(TemaYoneticisi.zeminRengi(ctx));

        LinearLayout kapsayici = new LinearLayout(ctx);
        kapsayici.setOrientation(LinearLayout.VERTICAL);
        kapsayici.addView(dBinding.getRoot());

        LinearLayout inlineYorumAlani = new LinearLayout(ctx);
        inlineYorumAlani.setOrientation(LinearLayout.VERTICAL);
        inlineYorumAlani.setVisibility(yorumlariAcikBaslat ? View.VISIBLE : View.GONE);
        inlineYorumAlani.setPadding(Math.round(4 * yogunluk), Math.round(14 * yogunluk),
                Math.round(4 * yogunluk), Math.round(12 * yogunluk));

        View.OnClickListener profilAc = v -> {
            if (!TextUtils.isEmpty(p.yazarUid)) {
                boolean acik = inlineYorumAlani.getVisibility() == View.VISIBLE;
                sheet.dismiss();
                kullaniciProfiliniAc(p.yazarUid, p.id, acik);
            }
        };
        dBinding.tvYazar.setOnClickListener(profilAc);
        dBinding.cardRenkRozeti.setOnClickListener(profilAc);

        TextView tvYorumBaslik = new TextView(ctx);
        tvYorumBaslik.setText("Yorumlar");
        tvYorumBaslik.setTextSize(15f);
        tvYorumBaslik.setTypeface(null, Typeface.BOLD);
        tvYorumBaslik.setTextColor(renkAnaYazi);
        inlineYorumAlani.addView(tvYorumBaslik);

        LinearLayout yorumListesiAlani = new LinearLayout(ctx);
        yorumListesiAlani.setOrientation(LinearLayout.VERTICAL);
        yorumListesiAlani.setPadding(0, Math.round(8 * yogunluk), 0, Math.round(8 * yogunluk));
        inlineYorumAlani.addView(yorumListesiAlani);
        kapsayici.addView(inlineYorumAlani);

        ScrollView scroll = new ScrollView(ctx);
        int pad = Math.round(14 * yogunluk);
        scroll.setPadding(pad, pad, pad, Math.round(8 * yogunluk));
        scroll.addView(kapsayici);
        kokPanel.addView(scroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        // Sabit alt çubuk (klavyenin hemen üstünde durur)
        LinearLayout altGirisAlani = new LinearLayout(ctx);
        altGirisAlani.setOrientation(LinearLayout.VERTICAL);
        altGirisAlani.setBackgroundColor(TemaYoneticisi.kartZemini(ctx));
        altGirisAlani.setVisibility(yorumlariAcikBaslat ? View.VISIBLE : View.GONE);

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

        // Yanıtlanan yorumun önizleme bandı (kim + ne yazmış)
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
        tvYanitBilgi.setTextColor(renkAnaYazi);
        yanitMetinSutun.addView(tvYanitBilgi);

        TextView tvYanitOnizleme = new TextView(ctx);
        tvYanitOnizleme.setTextSize(12.5f);
        tvYanitOnizleme.setTextColor(renkIkincilYazi);
        tvYanitOnizleme.setMaxLines(2);
        tvYanitOnizleme.setEllipsize(TextUtils.TruncateAt.END);
        yanitMetinSutun.addView(tvYanitOnizleme);

        yanitBilgiSatir.addView(yanitMetinSutun, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView btnYanitIptal = new TextView(ctx);
        btnYanitIptal.setText("✕");
        btnYanitIptal.setTextSize(15f);
        btnYanitIptal.setTextColor(renkAnaYazi);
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

        LinearLayout hizliYorumSatir = new LinearLayout(ctx);
        hizliYorumSatir.setOrientation(LinearLayout.HORIZONTAL);
        hizliYorumSatir.setGravity(Gravity.CENTER_VERTICAL);

        EditText etHizliYorum = new EditText(ctx);
        etHizliYorum.setHint("Yorum yaz...");
        etHizliYorum.setTextColor(renkAnaYazi);
        etHizliYorum.setHintTextColor(renkIkincilYazi);
        etHizliYorum.setTextSize(14f);
        etHizliYorum.setMaxLines(4);
        etHizliYorum.setImeOptions(EditorInfo.IME_FLAG_NO_EXTRACT_UI);
        hizliYorumSatir.addView(etHizliYorum, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        MaterialButton btnHizliGonder = new MaterialButton(ctx);
        btnHizliGonder.setText("Gönder");
        btnHizliGonder.setTextSize(12.5f);
        btnHizliGonder.setInsetTop(0);
        btnHizliGonder.setInsetBottom(0);
        btnHizliGonder.setMinHeight(Math.round(40 * yogunluk));
        LinearLayout.LayoutParams gonderLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        gonderLp.setMarginStart(Math.round(8 * yogunluk));
        hizliYorumSatir.addView(btnHizliGonder, gonderLp);
        altIcerik.addView(hizliYorumSatir);
        kokPanel.addView(altGirisAlani, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        ViewCompat.setOnApplyWindowInsetsListener(kokPanel, (v, insets) -> {
            Insets ime = insets.getInsets(WindowInsetsCompat.Type.ime() | WindowInsetsCompat.Type.systemBars());
            v.setPadding(0, 0, 0, ime.bottom);
            return insets;
        });

        etHizliYorum.setOnFocusChangeListener((v, hasFocus) -> {
            if (hasFocus) {
                sheet.getBehavior().setState(BottomSheetBehavior.STATE_EXPANDED);
            }
        });

        DocumentReference postRef = db.collection("posts").document(p.id);

        btnHizliGonder.setOnClickListener(v -> {
            FirebaseUser kullanici = auth.getCurrentUser();
            if (kullanici == null) {
                Toast.makeText(ctx, "Yorum için giriş yapmalısın.", Toast.LENGTH_SHORT).show();
                sheet.dismiss();
                NavHostFragment.findNavController(this).navigate(R.id.giris_profil_ekrani);
                return;
            }
            String metin = etHizliYorum.getText() != null ? etHizliYorum.getText().toString().trim() : "";
            if (TextUtils.isEmpty(metin)) return;

            String ustId = aktifUstYorumId[0];
            String yanitAd = aktifYanitlananAd[0];

            etHizliYorum.setText("");
            aktifUstYorumId[0] = null;
            aktifYanitlananAd[0] = null;
            yanitBilgiSatir.setVisibility(View.GONE);

            kullaniciAdiniAl(kullanici, yazarAd -> {
                Map<String, Object> yorum = new HashMap<>();
                yorum.put("yazarUid", kullanici.getUid());
                yorum.put("yazarAd", "@" + yazarAd);
                yorum.put("metin", metin);
                yorum.put("tarih", System.currentTimeMillis());
                yorum.put("begeniSayisi", 0L);
                if (!TextUtils.isEmpty(ustId)) {
                    yorum.put("ustYorumId", ustId);
                    yorum.put("yanitlananAd", yanitAd);
                }
                postRef.collection("comments").add(yorum);
            });
        });

        ListenerRegistration detayYorumDinleyici = postRef.collection("comments")
                .orderBy("tarih", Query.Direction.ASCENDING)
                .addSnapshotListener((snapshot, error) -> {
                    if (!isAdded() || error != null || snapshot == null) return;
                    yorumListesiAlani.removeAllViews();

                    List<YorumItem> anaYorumlar = new ArrayList<>();
                    Map<String, List<YorumItem>> yanitHaritasi = new HashMap<>();
                    FirebaseUser mevcutKullanici = auth.getCurrentUser();

                    for (DocumentSnapshot doc : snapshot.getDocuments()) {
                        YorumItem y = new YorumItem();
                        y.id = doc.getId();
                        y.yazarUid = doc.getString("yazarUid");
                        y.yazarAd = (!TextUtils.isEmpty(y.yazarUid) && yazarAdOnbellek.containsKey(y.yazarUid))
                                ? yazarAdOnbellek.get(y.yazarUid)
                                : etiketNormalizeEt(doc.getString("yazarAd"));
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
                    }

                    List<YorumItem> sirali = new ArrayList<>();
                    for (YorumItem ana : anaYorumlar) {
                        sirali.add(ana);
                        List<YorumItem> altlar = yanitHaritasi.get(ana.id);
                        if (altlar != null) sirali.addAll(altlar);
                    }

                    tvYorumBaslik.setText("Yorumlar (" + sirali.size() + ")");
                    p.yorumSayisi = sirali.size();
                    butonlariYenile.run();

                    if (sirali.isEmpty()) {
                        TextView bos = new TextView(ctx);
                        bos.setText("Henüz yorum yok. İlk yorumu sen yaz!");
                        bos.setTextSize(13.5f);
                        bos.setTextColor(renkIkincilYazi);
                        bos.setPadding(0, Math.round(6 * yogunluk), 0, Math.round(6 * yogunluk));
                        yorumListesiAlani.addView(bos);
                        return;
                    }

                    for (YorumItem y : sirali) {
                        boolean yanitMi = !TextUtils.isEmpty(y.ustYorumId);
                        String ad = etiketNormalizeEt(y.yazarAd);

                        LinearLayout satir = new LinearLayout(ctx);
                        satir.setOrientation(LinearLayout.VERTICAL);
                        satir.setPadding(Math.round((yanitMi ? 28 : 2) * yogunluk),
                                Math.round(8 * yogunluk), Math.round(2 * yogunluk), Math.round(8 * yogunluk));

                        LinearLayout ust = new LinearLayout(ctx);
                        ust.setOrientation(LinearLayout.HORIZONTAL);
                        ust.setGravity(Gravity.CENTER_VERTICAL);

                        int yAvatarBoyut = Math.round(30 * yogunluk);
                        MaterialCardView yAvatarKart = new MaterialCardView(ctx);
                        yAvatarKart.setRadius(yAvatarBoyut / 2f);
                        yAvatarKart.setCardElevation(0f);
                        yAvatarKart.setStrokeWidth(Math.round(1f * yogunluk));
                        yAvatarKart.setStrokeColor(renkCerceve);
                        yAvatarKart.setCardBackgroundColor(renkChipZemin);
                        LinearLayout.LayoutParams yAvLp = new LinearLayout.LayoutParams(yAvatarBoyut, yAvatarBoyut);
                        yAvLp.setMarginEnd(Math.round(8 * yogunluk));

                        yorumAvatariniDoldur(yAvatarKart, y.yazarUid, ad);

                        TextView tvAd = new TextView(ctx);
                        tvAd.setText(ad);
                        tvAd.setTextSize(14f);
                        tvAd.setTypeface(null, Typeface.BOLD);
                        tvAd.setTextColor(renkAnaYazi);

                        LinearLayout yazarTiklamaAlani = new LinearLayout(ctx);
                        yazarTiklamaAlani.setOrientation(LinearLayout.HORIZONTAL);
                        yazarTiklamaAlani.setGravity(Gravity.CENTER_VERTICAL);
                        yazarTiklamaAlani.setPadding(0, Math.round(2 * yogunluk), Math.round(8 * yogunluk), Math.round(2 * yogunluk));
                        yazarTiklamaAlani.addView(yAvatarKart, yAvLp);
                        yazarTiklamaAlani.addView(tvAd);
                        if (!TextUtils.isEmpty(y.yazarUid)) {
                            yazarTiklamaAlani.setOnClickListener(v -> {
                                sheet.dismiss();
                                kullaniciProfiliniAc(y.yazarUid, p.id, true);
                            });
                        }
                        ust.addView(yazarTiklamaAlani);

                        TextView tvZaman = new TextView(ctx);
                        tvZaman.setText("·  " + zamanFarkiYaz(y.tarih));
                        tvZaman.setTextSize(12f);
                        tvZaman.setTextColor(renkIkincilYazi);
                        ust.addView(tvZaman);

                        TextView tvMetin = new TextView(ctx);
                        String gosterilecekMetin = (yanitMi && !TextUtils.isEmpty(y.yanitlananAd))
                                ? (y.yanitlananAd + " " + (y.metin != null ? y.metin : ""))
                                : (y.metin != null ? y.metin : "");
                        tvMetin.setText(gosterilecekMetin);
                        tvMetin.setTextSize(14f);
                        tvMetin.setTextColor(renkAnaYazi);
                        tvMetin.setPadding(Math.round(38 * yogunluk), Math.round(4 * yogunluk),
                                0, Math.round(6 * yogunluk));

                        LinearLayout aksiyonlar = new LinearLayout(ctx);
                        aksiyonlar.setOrientation(LinearLayout.HORIZONTAL);
                        aksiyonlar.setGravity(Gravity.CENTER_VERTICAL);
                        aksiyonlar.setPadding(Math.round(34 * yogunluk), 0, 0, 0);

                        TextView tvYanitla = yorumAksiyonButonuOlustur("Yanıtla", renkIkon, renkChipZemin, yogunluk);
                        tvYanitla.setOnClickListener(v -> {
                            aktifUstYorumId[0] = yanitMi ? y.ustYorumId : y.id;
                            aktifYanitlananAd[0] = ad;
                            tvYanitBilgi.setText(ad + " kişisine yanıt veriliyor");
                            tvYanitOnizleme.setText(y.metin != null ? y.metin : "");
                            yanitBilgiSatir.setVisibility(View.VISIBLE);
                            altGirisAlani.setVisibility(View.VISIBLE);
                            sheet.getBehavior().setState(BottomSheetBehavior.STATE_EXPANDED);
                            etHizliYorum.requestFocus();
                        });
                        LinearLayout.LayoutParams yanitLp = new LinearLayout.LayoutParams(
                                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                        yanitLp.setMarginEnd(Math.round(10 * yogunluk));
                        aksiyonlar.addView(tvYanitla, yanitLp);

                        TextView tvBegen = yorumAksiyonButonuOlustur("♡  " + y.begeniSayisi, renkIkon, renkChipZemin, yogunluk);
                        tvBegen.setOnClickListener(v -> yorumBegenisiniDegistir(postRef, y, sheet));
                        aksiyonlar.addView(tvBegen);

                        if (mevcutKullanici != null) {
                            postRef.collection("comments").document(y.id)
                                    .collection("likes").document(mevcutKullanici.getUid())
                                    .get()
                                    .addOnSuccessListener(likeDoc -> {
                                        if (!isAdded()) return;
                                        boolean begendi = likeDoc.exists();
                                        tvBegen.setText((begendi ? "♥  " : "♡  ") + y.begeniSayisi);
                                        tvBegen.setTextColor(begendi ? renkKalpKirmizi : renkIkon);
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
                        yorumListesiAlani.addView(satir);
                    }
                });

        sheet.setOnDismissListener(d -> detayYorumDinleyici.remove());

        dBinding.btnBegen.setOnClickListener(v -> begeniyiDegistir(p, butonlariYenile));
        dBinding.btnYorum.setOnClickListener(v -> {
            boolean acik = inlineYorumAlani.getVisibility() == View.VISIBLE;
            altGirisAlani.setVisibility(acik ? View.GONE : View.VISIBLE);
            yorumAlaniniAnimasyonlaAcKapa(inlineYorumAlani, kapsayici, scroll, !acik);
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
            ImageButton silBtn = new ImageButton(ctx);
            silBtn.setImageResource(R.drawable.ic_sil);
            silBtn.setScaleType(ImageView.ScaleType.FIT_CENTER);
            silBtn.setImageTintList(ColorStateList.valueOf(renkIkon));
            silBtn.setBackgroundColor(Color.TRANSPARENT);
            silBtn.setContentDescription("Paylaşımı Sil");
            silBtn.setPadding(icBosluk, icBosluk, icBosluk, icBosluk);
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(boyut, boyut);
            params.setMarginStart(Math.round(2 * yogunluk));
            satir.addView(silBtn, params);
            silBtn.setOnClickListener(v -> paylasimiSilOnayla(p, sheet));
        }

        sheet.setContentView(kokPanel);
        sheet.getBehavior().setSkipCollapsed(true);
        if (yorumlariAcikBaslat) {
            sheet.getBehavior().setState(BottomSheetBehavior.STATE_EXPANDED);
        }
        sheet.show();
    }

    private void yorumAlaniniAnimasyonlaAcKapa(View yorumAlani, ViewGroup kapsayici, ScrollView scroll, boolean ac) {
        if (ac) {
            int genislik = kapsayici.getWidth();
            if (genislik <= 0) {
                yorumAlani.setVisibility(View.VISIBLE);
                return;
            }
            yorumAlani.setVisibility(View.VISIBLE);
            yorumAlani.measure(
                    View.MeasureSpec.makeMeasureSpec(genislik, View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
            );
            int hedefYukseklik = yorumAlani.getMeasuredHeight();
            ViewGroup.LayoutParams lp = yorumAlani.getLayoutParams();
            lp.height = 0;
            yorumAlani.setLayoutParams(lp);

            ValueAnimator anim = ValueAnimator.ofInt(0, hedefYukseklik);
            anim.setDuration(260);
            anim.setInterpolator(new DecelerateInterpolator());
            anim.addUpdateListener(a -> {
                ViewGroup.LayoutParams params = yorumAlani.getLayoutParams();
                params.height = (int) a.getAnimatedValue();
                yorumAlani.setLayoutParams(params);
            });
            anim.addListener(new AnimatorListenerAdapter() {
                @Override
                public void onAnimationEnd(Animator animation) {
                    ViewGroup.LayoutParams params = yorumAlani.getLayoutParams();
                    params.height = ViewGroup.LayoutParams.WRAP_CONTENT;
                    yorumAlani.setLayoutParams(params);
                    scroll.post(() -> scroll.smoothScrollTo(0, yorumAlani.getTop()));
                }
            });
            anim.start();
        } else {
            int baslangicYukseklik = yorumAlani.getHeight();
            ValueAnimator anim = ValueAnimator.ofInt(baslangicYukseklik, 0);
            anim.setDuration(220);
            anim.setInterpolator(new DecelerateInterpolator());
            anim.addUpdateListener(a -> {
                ViewGroup.LayoutParams params = yorumAlani.getLayoutParams();
                params.height = (int) a.getAnimatedValue();
                yorumAlani.setLayoutParams(params);
            });
            anim.addListener(new AnimatorListenerAdapter() {
                @Override
                public void onAnimationEnd(Animator animation) {
                    yorumAlani.setVisibility(View.GONE);
                    ViewGroup.LayoutParams params = yorumAlani.getLayoutParams();
                    params.height = ViewGroup.LayoutParams.WRAP_CONTENT;
                    yorumAlani.setLayoutParams(params);
                }
            });
            anim.start();
        }
    }

    private TextView yorumAksiyonButonuOlustur(String metin, int yaziRengi, int arkaPlan, float yogunluk) {
        TextView tv = new TextView(requireContext());
        tv.setText(metin);
        tv.setTextSize(13f);
        tv.setTypeface(null, Typeface.BOLD);
        tv.setTextColor(yaziRengi);
        tv.setGravity(Gravity.CENTER);
        tv.setMinHeight(Math.round(34 * yogunluk));
        tv.setPadding(Math.round(12 * yogunluk), Math.round(6 * yogunluk),
                Math.round(12 * yogunluk), Math.round(6 * yogunluk));
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(arkaPlan);
        bg.setCornerRadius(17 * yogunluk);
        tv.setBackground(bg);
        return tv;
    }

    private void yorumAvatariniDoldur(MaterialCardView kart, @Nullable String uid, String etiket) {
        kart.removeAllViews();
        Context ctx = requireContext();
        if (!TextUtils.isEmpty(uid) && avatarOnbellek.containsKey(uid)) {
            ImageView iv = new ImageView(ctx);
            iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
            iv.setImageBitmap(avatarOnbellek.get(uid));
            kart.addView(iv, new ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
            return;
        }

        TextView tvHarf = new TextView(ctx);
        String harfKaynak = etiket.length() > 1 ? etiket.substring(1) : etiket;
        tvHarf.setText(harfKaynak.substring(0, 1).toUpperCase(Locale.ROOT));
        tvHarf.setGravity(Gravity.CENTER);
        tvHarf.setTextSize(12.5f);
        tvHarf.setTypeface(null, Typeface.BOLD);
        tvHarf.setTextColor(TemaYoneticisi.anaMetinRengi(ctx));
        kart.addView(tvHarf, new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        if (!TextUtils.isEmpty(uid) && !avatarYuklenenler.contains(uid)) {
            avatarYuklenenler.add(uid);
            db.collection("users").document(uid).get()
                    .addOnSuccessListener(userDoc -> {
                        if (!isAdded()) return;
                        String kAdi = userDoc.getString("kullaniciAdi");
                        if (!TextUtils.isEmpty(kAdi)) {
                            yazarAdOnbellek.put(uid, "@" + kAdi.trim());
                        }
                        String b64 = userDoc.getString("profilFotoBase64");
                        if (!TextUtils.isEmpty(b64)) {
                            try {
                                byte[] bytes = Base64.decode(b64, Base64.DEFAULT);
                                Bitmap bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.length);
                                if (bmp != null) {
                                    avatarOnbellek.put(uid, bmp);
                                    kart.removeAllViews();
                                    ImageView iv = new ImageView(requireContext());
                                    iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
                                    iv.setImageBitmap(bmp);
                                    kart.addView(iv, new ViewGroup.LayoutParams(
                                            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
                                }
                            } catch (Exception ignored) {
                            }
                        }
                    });
        }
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
            binding.ivAkisProfilFoto.setImageResource(R.drawable.ic_profil_varsayilan);
            binding.ivAkisProfilFoto.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
            binding.ivAkisProfilFoto.setVisibility(View.VISIBLE);
            binding.tvAkisProfilHarf.setVisibility(View.GONE);
            favoriIdleri.clear();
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

    private void filtreButonunuBoya(MaterialButton btn, boolean secili, int seciliArkaPlan,
                                    int seciliYazi, int normalArkaPlan, int normalYazi, int cerceve, int kalinlik) {
        if (secili) {
            btn.setBackgroundTintList(ColorStateList.valueOf(seciliArkaPlan));
            btn.setTextColor(seciliYazi);
            btn.setIconTint(ColorStateList.valueOf(seciliYazi));
            btn.setStrokeWidth(0);
        } else {
            btn.setBackgroundTintList(ColorStateList.valueOf(normalArkaPlan));
            btn.setTextColor(normalYazi);
            btn.setIconTint(ColorStateList.valueOf(normalYazi));
            btn.setStrokeColor(ColorStateList.valueOf(cerceve));
            btn.setStrokeWidth(kalinlik);
        }
    }

    private void filtreButonlariniGuncelle() {
        if (binding == null || !isAdded()) return;
        Context ctx = requireContext();
        int seciliArkaPlan = TemaYoneticisi.vurguZemini(ctx);
        int seciliYazi = TemaYoneticisi.vurguUstuRengi(ctx);
        int normalArkaPlan = TemaYoneticisi.kartZemini(ctx);
        int normalYazi = TemaYoneticisi.anaMetinRengi(ctx);
        int cerceve = TemaYoneticisi.kenarlikRengi(ctx);
        int kalinlik = Math.round(getResources().getDisplayMetrics().density);

        boolean takipSecili = takip != null && takip.filtreAcikMi();
        boolean tumuSecili = !takipSecili;

        filtreButonunuBoya(binding.btnFiltreTumu, tumuSecili,
                seciliArkaPlan, seciliYazi, normalArkaPlan, normalYazi, cerceve, kalinlik);
        filtreButonunuBoya(binding.btnFiltreTakip, takipSecili,
                seciliArkaPlan, seciliYazi, normalArkaPlan, normalYazi, cerceve, kalinlik);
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
                        if (!TextUtils.isEmpty(yazarUid) && avatarOnbellek.containsKey(yazarUid)) {
                            p.yazarAvatar = avatarOnbellek.get(yazarUid);
                        }

                        p.fotoBase64 = doc.getString("fotoBase64");
                        p.notMetni = doc.getString("notMetni");
                        p.konumAdi = doc.getString("konumAdi");
                        p.baskinRenkHex = doc.getString("baskinRenkHex");
                        String aiEtiket = doc.getString("aiEtiketler");
                        if (!TextUtils.isEmpty(aiEtiket)) {
                            gorselEtiketOnbellek.put(p.id, aiEtiket.toLowerCase(Locale.forLanguageTag("tr")));
                        }

                        Long begeni = doc.getLong("begeniSayisi");
                        p.begeniSayisi = begeni != null ? Math.max(0L, begeni) : 0L;
                        p.yorumSayisi = 0L;
                        p.favoriMi = favoriIdleri.contains(p.id);
                        tumListe.add(p);

                        if (!TextUtils.isEmpty(yazarUid) && !avatarYuklenenler.contains(yazarUid)) {
                            avatarYuklenenler.add(yazarUid);
                            db.collection("users").document(yazarUid).get()
                                    .addOnSuccessListener(userDoc -> {
                                        String kAdi = userDoc.getString("kullaniciAdi");
                                        String etiket = !TextUtils.isEmpty(kAdi)
                                                ? ("@" + kAdi.trim())
                                                : "@kullanici";
                                        yazarAdOnbellek.put(yazarUid, etiket);

                                        Bitmap avatarBmp = null;
                                        String fotoB64 = userDoc.getString("profilFotoBase64");
                                        if (!TextUtils.isEmpty(fotoB64)) {
                                            try {
                                                byte[] bytes = Base64.decode(fotoB64, Base64.DEFAULT);
                                                avatarBmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.length);
                                                if (avatarBmp != null) {
                                                    avatarOnbellek.put(yazarUid, avatarBmp);
                                                }
                                            } catch (Exception ignored) {
                                            }
                                        }

                                        for (AkisAdapter.Paylasim item : tumListe) {
                                            if (yazarUid.equals(item.yazarUid)) {
                                                item.yazarAd = etiket;
                                                if (avatarBmp != null) {
                                                    item.yazarAvatar = avatarBmp;
                                                }
                                            }
                                        }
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

                    if (renkCubuguAcik) {
                        renkCubugunuDoldur();
                    }
                    listeyiFiltreleVeGoster();
                    bekleyenDetayiKontrolEt();
                });
    }

    private void listeyiFiltreleVeGoster() {
        if (binding == null) return;
        kullaniciAramaSeridiniGuncelle();
        Locale tr = Locale.forLanguageTag("tr");
        List<AkisAdapter.Paylasim> gorunen = new ArrayList<>();
        for (AkisAdapter.Paylasim p : tumListe) {
            if (!takip.gosterilsinMi(p)) continue;

            if (seciliRenkGrubu != null) {
                if (TextUtils.isEmpty(p.baskinRenkHex)) continue;
                try {
                    String pGrup = renkGrubuBul(Color.parseColor(p.baskinRenkHex));
                    if (!seciliRenkGrubu.equals(pGrup)) continue;
                } catch (Exception e) {
                    continue;
                }
            }

            if (!TextUtils.isEmpty(aramaSorgusu)) {
                String konum = p.konumAdi != null ? p.konumAdi.toLowerCase(tr) : "";
                String not = p.notMetni != null ? p.notMetni.toLowerCase(tr) : "";
                String yazar = p.yazarAd != null ? p.yazarAd.toLowerCase(tr) : "";
                String gorselEtiket = gorselEtiketleriniGetir(p);
                if (!konum.contains(aramaSorgusu)
                        && !not.contains(aramaSorgusu)
                        && !yazar.contains(aramaSorgusu)
                        && !gorselEtiket.contains(aramaSorgusu)) {
                    continue;
                }
            }
            gorunen.add(p);
        }
        adapter.listeyiGuncelle(gorunen);
        if (gorunen.isEmpty()) {
            if (!TextUtils.isEmpty(aramaSorgusu)) {
                binding.tvAkisBos.setText("\"" + aramaSorgusu + "\" için paylaşım bulunamadı.");
            } else if (seciliRenkGrubu != null) {
                binding.tvAkisBos.setText(seciliRenkGrubu + " renginde paylaşım bulunamadı.");
            } else {
                binding.tvAkisBos.setText("Henüz paylaşım yok. İlk anıyı sen paylaş!");
            }
            if (takip.filtreAcikMi() && TextUtils.isEmpty(aramaSorgusu) && seciliRenkGrubu == null) {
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
            String aiEtiketler = bitmaptenEtiketCikar(kucuk);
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
                post.put("aiEtiketler", aiEtiketler);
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
            Toast.makeText(requireContext(), "Favorilere eklendi (Profilinden görebilirsin).", Toast.LENGTH_SHORT).show();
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

    private void yorumBegenisiniDegistir(DocumentReference postRef, YorumItem yorum, BottomSheetDialog sheet) {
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
        if (filtreAnimasyonu != null) {
            filtreAnimasyonu.cancel();
            filtreAnimasyonu = null;
        }
        takip.durdur();
        binding = null;
    }
}