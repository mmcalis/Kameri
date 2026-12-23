package com.kameri.app.ui;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.annotation.SuppressLint;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.Menu;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.DecelerateInterpolator;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.view.MenuProvider;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.Lifecycle;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;
import androidx.recyclerview.widget.GridLayoutManager;

import com.kameri.app.R;
import com.kameri.app.data.Ani;
import com.kameri.app.data.AppDatabase;
import com.kameri.app.databinding.FragmentGaleriBinding;
import com.kameri.app.renk.RenkAnalizi;
import com.kameri.app.renk.RenkKurali;
import com.kameri.app.util.TemaYoneticisi;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class GaleriFragment extends Fragment {

    private static final String RENK_SECIMI = "temelRenk";
    private static final int MENU_BUGUNKU_HALI = 4001;
    private static final String[] TUM_RENK_ADLARI = {
            "Kırmızı", "Turuncu", "Sarı", "Yeşil", "Mavi",
            "Mor", "Pembe", "Kahverengi", "Siyah", "Gri", "Beyaz"
    };

    private String temelRenk;
    private ConnectivityManager baglanti;
    private ConnectivityManager.NetworkCallback izleyici;

    @Nullable private HorizontalScrollView renkCubuguScroll;
    @Nullable private LinearLayout renkCubuguIcerik;
    private boolean renkCubuguAcik = false;

    @Override
    public void onStart() {
        super.onStart();
        View uyari = requireView().findViewById(R.id.cevrimdisi);
        baglanti = requireContext().getSystemService(ConnectivityManager.class);
        if (baglanti == null) return;
        izleyici = new ConnectivityManager.NetworkCallback() {
            private void yenile() {
                uyari.post(() -> {
                    if (izleyici == this) agDurumu(uyari);
                });
            }

            @Override public void onAvailable(@NonNull Network ag) { yenile(); }
            @Override public void onLost(@NonNull Network ag) { yenile(); }
            @Override public void onCapabilitiesChanged(@NonNull Network ag,
                                                        @NonNull NetworkCapabilities bilgi) { yenile(); }
        };
        baglanti.registerDefaultNetworkCallback(izleyici);
        agDurumu(uyari);
    }

    private void agDurumu(View uyari) {
        Network ag = baglanti.getActiveNetwork();
        NetworkCapabilities bilgi = ag == null ? null : baglanti.getNetworkCapabilities(ag);
        boolean erisim = bilgi != null
                && bilgi.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED);
        uyari.setVisibility(erisim ? View.GONE : View.VISIBLE);
    }

    @Override
    public void onStop() {
        if (izleyici != null) baglanti.unregisterNetworkCallback(izleyici);
        izleyici = null;
        baglanti = null;
        super.onStop();
    }

    public GaleriFragment() {
        super(R.layout.fragment_galeri);
    }

    @SuppressLint("ClickableViewAccessibility")
    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        if (savedInstanceState != null) temelRenk = savedInstanceState.getString(RENK_SECIMI);
        FragmentGaleriBinding binding = FragmentGaleriBinding.bind(view);
        GaleriAdapter adapter = new GaleriAdapter();
        GaleriArama arama = new GaleriArama();
        binding.fotograflar.setLayoutManager(new GridLayoutManager(requireContext(), 2));
        binding.fotograflar.setAdapter(adapter);

        renkCubugunuOlustur(binding);

        requireActivity().addMenuProvider(new MenuProvider() {
            @Override
            public void onCreateMenu(@NonNull Menu menu, @NonNull MenuInflater menuInflater) {
                MenuItem item = menu.add(Menu.NONE, MENU_BUGUNKU_HALI, Menu.NONE, "BUGÜNKÜ HÂLİ");
                item.setShowAsAction(MenuItem.SHOW_AS_ACTION_IF_ROOM);
            }

            @Override
            public boolean onMenuItemSelected(@NonNull MenuItem menuItem) {
                if (menuItem.getItemId() == MENU_BUGUNKU_HALI) {
                    startActivity(new Intent(requireContext(), AiBugunkuHalActivity.class));
                    return true;
                }
                return false;
            }
        }, getViewLifecycleOwner(), Lifecycle.State.RESUMED);

        binding.aniEkle.setOnClickListener(button -> {
            renkCubugunuKapat();
            NavController controller = NavHostFragment.findNavController(this);
            if (controller.getCurrentDestination() != null
                    && controller.getCurrentDestination().getId() == R.id.galeri) {
                controller.navigate(R.id.galeriden_ani_ekle);
            }
        });
        binding.btnBugunkuHali.setOnClickListener(v -> {
            renkCubugunuKapat();
            startActivity(new Intent(requireContext(), AiBugunkuHalActivity.class));
        });

        binding.fotograflar.setOnTouchListener((v, event) -> {
            if (event.getAction() == MotionEvent.ACTION_DOWN && renkCubuguAcik) {
                renkCubugunuKapat();
            }
            return false;
        });

        binding.aramaMetni.setOnFocusChangeListener((v, hasFocus) -> {
            if (hasFocus && renkCubuguAcik) {
                renkCubugunuKapat();
            }
        });

        binding.aramaMetni.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) { }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) { }

            @Override
            public void afterTextChanged(Editable s) {
                goster(binding, adapter, arama);
            }
        });

        binding.renkSecimi.setOnCheckedStateChangeListener((group, ids) -> {
            renkCubugunuKapat();
            goster(binding, adapter, arama);
        });

        // Tümü zaten işaretliyken de dokunma, seçilen temel rengi kaldırmalı.
        binding.filtreTumu.setOnClickListener(v -> {
            renkCubugunuKapat();
            temelRenk = null;
            goster(binding, adapter, arama);
        });

        binding.temelRenkSec.setEnabled(false);
        GaleriRenkSecici.guncelle(binding.temelRenkSec, temelRenk);
        binding.temelRenkSec.setOnClickListener(v -> {
            if (renkCubuguAcik) {
                renkCubugunuKapat();
            } else {
                renkCubugunuAc(binding, adapter, arama);
            }
        });

        binding.filtreSifirla.setOnClickListener(v -> {
            renkCubugunuKapat();
            temelRenk = null;
            binding.aramaMetni.setText("");
            binding.aramaMetni.clearFocus();
            binding.renkSecimi.check(R.id.filtre_tumu);
            binding.filtreKaydirma.smoothScrollTo(0, 0);
            goster(binding, adapter, arama);
        });

        RenkAnalizi.eksikleriTamamla(requireContext());
        AppDatabase.getInstance(requireContext()).aniDao().galeriyiIzle()
                .observe(getViewLifecycleOwner(), anilar -> {
                    arama.guncelle(anilar);
                    binding.galeriYukleniyor.setVisibility(View.GONE);
                    goster(binding, adapter, arama);
                    if (renkCubuguAcik) {
                        renkCubugunuDoldur(binding, adapter, arama);
                    }
                });
    }

    private void renkCubugunuOlustur(FragmentGaleriBinding binding) {
        if (!(binding.getRoot() instanceof LinearLayout)) return;
        LinearLayout anaSutun = (LinearLayout) binding.getRoot();
        int eklemeSirasi = anaSutun.indexOfChild(binding.btnBugunkuHali);
        if (eklemeSirasi < 0) return;

        float density = getResources().getDisplayMetrics().density;
        HorizontalScrollView scroll = new HorizontalScrollView(requireContext());
        scroll.setHorizontalScrollBarEnabled(false);
        scroll.setVisibility(View.GONE);
        scroll.setPadding(Math.round(12 * density), Math.round(4 * density),
                Math.round(12 * density), Math.round(6 * density));

        LinearLayout icerik = new LinearLayout(requireContext());
        icerik.setOrientation(LinearLayout.HORIZONTAL);
        icerik.setGravity(Gravity.CENTER_VERTICAL);
        scroll.addView(icerik, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        anaSutun.addView(scroll, eklemeSirasi, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        renkCubuguScroll = scroll;
        renkCubuguIcerik = icerik;
    }

    private void renkCubugunuAc(FragmentGaleriBinding binding, GaleriAdapter adapter, GaleriArama arama) {
        if (renkCubuguScroll == null || renkCubuguAcik) return;
        renkCubuguAcik = true;
        renkCubugunuDoldur(binding, adapter, arama);

        int genislik = binding.getRoot().getWidth();
        if (genislik <= 0) {
            renkCubuguScroll.setVisibility(View.VISIBLE);
            return;
        }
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

    private void renkCubugunuKapat() {
        if (renkCubuguScroll == null || !renkCubuguAcik) return;
        renkCubuguAcik = false;
        int baslangic = renkCubuguScroll.getHeight();
        if (baslangic <= 0) {
            renkCubuguScroll.setVisibility(View.GONE);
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
    }

    private void renkCubugunuDoldur(FragmentGaleriBinding binding, GaleriAdapter adapter, GaleriArama arama) {
        if (renkCubuguIcerik == null || !isAdded()) return;
        renkCubuguIcerik.removeAllViews();
        Context ctx = requireContext();

        CharSequence sorgu = binding.aramaMetni.getText();
        String kat = kategori(binding.renkSecimi.getCheckedChipId());

        Map<String, Integer> mevcutRenkler = new LinkedHashMap<>();
        for (String ad : TUM_RENK_ADLARI) {
            List<Ani> eslesen = arama.ara(sorgu, kat, ad);
            if (eslesen != null && !eslesen.isEmpty()) {
                mevcutRenkler.put(ad, renkTemsilKodu(ad));
            }
        }

        float density = getResources().getDisplayMetrics().density;
        int daireBoyut = Math.round(34 * density);
        int seciliCerceve = TemaYoneticisi.anaMetinRengi(ctx);
        int normalCerceve = TemaYoneticisi.karanlikModMu(ctx)
                ? Color.parseColor("#52525B")
                : Color.parseColor("#D4D4D8");

        boolean tumuSecili = (temelRenk == null);
        renkCubuguIcerik.addView(renkOgesiOlustur(
                "Tümü",
                parlakCarkOlustur(
                        Math.round((tumuSecili ? 2.5f : 1f) * density),
                        tumuSecili ? seciliCerceve : normalCerceve
                ),
                tumuSecili,
                daireBoyut,
                density,
                v -> {
                    temelRenk = null;
                    goster(binding, adapter, arama);
                    renkCubugunuKapat();
                }
        ));

        for (Map.Entry<String, Integer> entry : mevcutRenkler.entrySet()) {
            String ad = entry.getKey();
            int renk = entry.getValue();
            boolean secili = ad.equals(temelRenk);

            GradientDrawable bg = new GradientDrawable();
            bg.setShape(GradientDrawable.OVAL);
            bg.setColor(renk);
            bg.setStroke(
                    Math.round((secili ? 2.5f : 1.2f) * density),
                    secili ? seciliCerceve : normalCerceve
            );

            renkCubuguIcerik.addView(renkOgesiOlustur(
                    ad,
                    bg,
                    secili,
                    daireBoyut,
                    density,
                    v -> {
                        temelRenk = ad.equals(temelRenk) ? null : ad;
                        goster(binding, adapter, arama);
                        renkCubugunuKapat();
                    }
            ));
        }
    }

    private View renkOgesiOlustur(String etiket, GradientDrawable daireBg, boolean secili,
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

    private GradientDrawable parlakCarkOlustur(int cerceveKalinlik, int cerceveRenk) {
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

    private int renkTemsilKodu(String ad) {
        switch (ad) {
            case "Kırmızı": return Color.parseColor("#DC2626");
            case "Turuncu": return Color.parseColor("#EA580C");
            case "Sarı": return Color.parseColor("#EAB308");
            case "Yeşil": return Color.parseColor("#16A34A");
            case "Mavi": return Color.parseColor("#2563EB");
            case "Mor": return Color.parseColor("#7C3AED");
            case "Pembe": return Color.parseColor("#EC4899");
            case "Kahverengi": return Color.parseColor("#7C4A2D");
            case "Siyah": return Color.parseColor("#18181B");
            case "Gri": return Color.parseColor("#71717A");
            case "Beyaz": return Color.parseColor("#F4F4F5");
            default: return Color.parseColor("#3F3F46");
        }
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString(RENK_SECIMI, temelRenk);
    }

    @Override
    public void onDestroyView() {
        renkCubuguScroll = null;
        renkCubuguIcerik = null;
        renkCubuguAcik = false;
        super.onDestroyView();
    }

    @Nullable
    private static String kategori(int secim) {
        if (secim == R.id.filtre_sicak) return RenkKurali.SICAK;
        if (secim == R.id.filtre_soguk) return RenkKurali.SOGUK;
        if (secim == R.id.filtre_doga) return RenkKurali.DOGA;
        if (secim == R.id.filtre_pastel) return RenkKurali.PASTEL;
        if (secim == R.id.filtre_monokrom) return RenkKurali.MONOKROM;
        return null;
    }

    private void goster(FragmentGaleriBinding binding, GaleriAdapter adapter, GaleriArama arama) {
        if (binding.galeriYukleniyor.getVisibility() == View.VISIBLE) return;
        if (arama.galeriBos()) temelRenk = null;
        binding.temelRenkSec.setEnabled(!arama.galeriBos());
        GaleriRenkSecici.guncelle(binding.temelRenkSec, temelRenk);
        List<Ani> sonuc = arama.ara(binding.aramaMetni.getText(),
                kategori(binding.renkSecimi.getCheckedChipId()), temelRenk);
        boolean bos = sonuc.isEmpty();
        binding.filtreSifirla.setVisibility(bos && !arama.galeriBos() ? View.VISIBLE : View.GONE);
        if (bos) {
            boolean ilkAcilis = arama.galeriBos();
            binding.bosGaleri.simge.setImageResource(ilkAcilis
                    ? R.drawable.ic_galeri : R.drawable.ic_galeri_ara);
            binding.bosGaleri.bolumBasligi.setText(ilkAcilis
                    ? R.string.galeri_bos_baslik : R.string.arama_bos_baslik);
            binding.bosGaleri.aciklama.setText(ilkAcilis
                    ? R.string.galeri_bos_aciklama : R.string.arama_bos_aciklama);
        }
        binding.bosGaleri.getRoot().setVisibility(bos ? View.VISIBLE : View.GONE);
        binding.fotograflar.setVisibility(bos ? View.GONE : View.VISIBLE);
        adapter.submitList(sonuc);
    }
}