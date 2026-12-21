package com.kameri.app.ui;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.kameri.app.R;
import com.kameri.app.data.Ani;
import com.kameri.app.data.AppDatabase;
import com.kameri.app.databinding.FragmentHaritaBinding;

import org.osmdroid.config.Configuration;
import org.osmdroid.tileprovider.tilesource.TileSourceFactory;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.overlay.Marker;

import java.text.DateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** T27 - Konumlu anıları haritada pin olarak gösterir (Baran Alihan Değer). */
public class HaritaFragment extends Fragment {

    private FragmentHaritaBinding binding;
    private AlertDialog pencere;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentHaritaBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        // OpenStreetMap kimin istek attığını bilmek ister; uygulama paket adımızı veriyoruz
        Configuration.getInstance().setUserAgentValue(requireContext().getPackageName());

        binding.harita.setTileSource(TileSourceFactory.MAPNIK);   // standart harita görünümü
        binding.harita.setMultiTouchControls(true);               // iki parmakla yakınlaştırma
        binding.harita.getController().setZoom(6.0);
        binding.harita.getController().setCenter(new GeoPoint(39.0, 35.0)); // Türkiye'nin ortası
        // Konumlu anılar değiştikçe pinleri yeniden çiz
        AppDatabase.getInstance(requireContext()).aniDao().konumlulariIzle()
                .observe(getViewLifecycleOwner(), this::pinleriGoster);
    }

    // Harita, ekran görünürken çalışmalı; arka plana geçince durmalı
    @Override
    public void onResume() {
        super.onResume();
        binding.harita.onResume();
    }

    @Override
    public void onPause() {
        super.onPause();
        binding.harita.onPause();
    }

    private void pinleriGoster(List<Ani> anilar) {
        binding.harita.getOverlays().clear();   // eski pinleri sil

        // Aynı yerde çekilen anılar üst üste binip birbirini gizliyordu;
        // bu yüzden yakın konumdakileri tek pinde topluyoruz
        for (List<Ani> grup : konumaGoreGrupla(anilar).values()) {
            Ani ilk = grup.get(0);
            Marker pin = new Marker(binding.harita);
            pin.setPosition(new GeoPoint(ilk.enlem, ilk.boylam));
            pin.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM);
            pin.setTitle(grup.size() == 1 ? ilk.konumAdi
                    : getString(R.string.harita_pin_coklu,
                            ilk.konumAdi == null ? "" : ilk.konumAdi, grup.size()).trim());

            // Tek anıysa doğrudan detaya git, birden fazlaysa hangisi olduğunu sor
            pin.setOnMarkerClickListener((tiklanan, harita) -> {
                if (grup.size() == 1) {
                    AniDetayActivity.ac(requireContext(), ilk.id);
                } else {
                    aniSecimiGoster(grup);
                }
                return true;
            });
            binding.harita.getOverlays().add(pin);
        }

        // Hiç konumlu anı yoksa üstteki bilgi kartını göster
        binding.kartBos.setVisibility(anilar.isEmpty() ? View.VISIBLE : View.GONE);
        binding.harita.invalidate();   // haritayı yeniden çiz
    }

    /** Koordinatları ~10 m hassasiyete yuvarlayıp aynı noktadaki anıları birleştirir. */
    static Map<String, List<Ani>> konumaGoreGrupla(List<Ani> anilar) {
        Map<String, List<Ani>> gruplar = new LinkedHashMap<>();
        for (Ani ani : anilar) {
            if (ani.enlem == null || ani.boylam == null) continue;
            String anahtar = Math.round(ani.enlem * 10000) + ":" + Math.round(ani.boylam * 10000);
            List<Ani> grup = gruplar.get(anahtar);
            if (grup == null) {
                grup = new ArrayList<>();
                gruplar.put(anahtar, grup);
            }
            grup.add(ani);
        }
        return gruplar;
    }

    private void aniSecimiGoster(List<Ani> grup) {
        DateFormat tarih = DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT);
        String[] satirlar = new String[grup.size()];
        for (int i = 0; i < grup.size(); i++) {
            Ani ani = grup.get(i);
            String zaman = tarih.format(new Date(ani.olusturmaTarihi));
            satirlar[i] = ani.notMetni == null || ani.notMetni.trim().isEmpty()
                    ? zaman : zaman + " · " + ani.notMetni.trim();
        }
        if (pencere != null) pencere.dismiss();
        pencere = new MaterialAlertDialogBuilder(requireContext())
                .setTitle(getString(R.string.harita_secim_baslik, grup.size()))
                .setItems(satirlar, (d, i) -> AniDetayActivity.ac(requireContext(), grup.get(i).id))
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    @Override
    public void onDestroyView() {
        if (pencere != null) pencere.dismiss();
        pencere = null;
        super.onDestroyView();
        binding = null;
    }
}
