package com.kameri.app.ui;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.kameri.app.data.Ani;
import com.kameri.app.data.AppDatabase;
import com.kameri.app.databinding.FragmentHaritaBinding;

import org.osmdroid.config.Configuration;
import org.osmdroid.tileprovider.tilesource.TileSourceFactory;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.overlay.Marker;

import java.util.List;

/** T27 - Konumlu anıları haritada pin olarak gösterir (Baran Alihan Değer). */
public class HaritaFragment extends Fragment {

    private FragmentHaritaBinding binding;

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

        for (Ani ani : anilar) {
            Marker pin = new Marker(binding.harita);
            pin.setPosition(new GeoPoint(ani.enlem, ani.boylam));
            pin.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM);
            pin.setTitle(ani.konumAdi);

            // Pine dokununca o anının detay ekranı açılsın
            pin.setOnMarkerClickListener((tiklanan, harita) -> {
                AniDetayActivity.ac(requireContext(), ani.id);
                return true;
            });
            binding.harita.getOverlays().add(pin);
        }

        // Hiç konumlu anı yoksa üstteki bilgi kartını göster
        binding.kartBos.setVisibility(anilar.isEmpty() ? View.VISIBLE : View.GONE);
        binding.harita.invalidate();   // haritayı yeniden çiz
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
