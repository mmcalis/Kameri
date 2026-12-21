package com.kameri.app.ui;

import android.content.Intent;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Menu;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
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

import java.util.List;

public class GaleriFragment extends Fragment {

    private static final String RENK_SECIMI = "temelRenk";
    private static final int MENU_BUGUNKU_HALI = 4001;
    private String temelRenk;
    private AlertDialog renkPenceresi;
    private ConnectivityManager baglanti;
    private ConnectivityManager.NetworkCallback izleyici;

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

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        if (savedInstanceState != null) temelRenk = savedInstanceState.getString(RENK_SECIMI);
        FragmentGaleriBinding binding = FragmentGaleriBinding.bind(view);
        GaleriAdapter adapter = new GaleriAdapter();
        GaleriArama arama = new GaleriArama();
        binding.fotograflar.setLayoutManager(new GridLayoutManager(requireContext(), 2));
        binding.fotograflar.setAdapter(adapter);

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
            NavController controller = NavHostFragment.findNavController(this);
            if (controller.getCurrentDestination() != null
                    && controller.getCurrentDestination().getId() == R.id.galeri) {
                controller.navigate(R.id.galeriden_ani_ekle);
            }
        });
        binding.btnBugunkuHali.setOnClickListener(v ->
                startActivity(new Intent(requireContext(), AiBugunkuHalActivity.class)));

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

        binding.renkSecimi.setOnCheckedStateChangeListener((group, ids) ->
                goster(binding, adapter, arama));

        // Tümü zaten işaretliyken de dokunma, seçilen temel rengi kaldırmalı.
        binding.filtreTumu.setOnClickListener(v -> {
            temelRenk = null;
            goster(binding, adapter, arama);
        });

        binding.temelRenkSec.setEnabled(false);
        GaleriRenkSecici.guncelle(binding.temelRenkSec, temelRenk);
        binding.temelRenkSec.setOnClickListener(v -> {
            // Seçili temel renk, diğer daireleri gizlemesin.
            List<Ani> adaylar = arama.ara(binding.aramaMetni.getText(),
                    kategori(binding.renkSecimi.getCheckedChipId()));
            renkPenceresi = GaleriRenkSecici.ac(requireContext(), adaylar, temelRenk, ad -> {
                temelRenk = ad;
                goster(binding, adapter, arama);
            });
        });

        binding.filtreSifirla.setOnClickListener(v -> {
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
                });
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString(RENK_SECIMI, temelRenk);
    }

    @Override
    public void onDestroyView() {
        if (renkPenceresi != null) renkPenceresi.dismiss();
        renkPenceresi = null;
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