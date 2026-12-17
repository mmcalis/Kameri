package com.kameri.app.ui;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;
import androidx.recyclerview.widget.GridLayoutManager;

import com.kameri.app.R;
import com.kameri.app.renk.RenkKurali;
import com.kameri.app.renk.RenkAnalizi;
import com.kameri.app.data.Ani;
import com.kameri.app.data.AppDatabase;
import com.kameri.app.databinding.FragmentGaleriBinding;

import java.util.List;

public class GaleriFragment extends Fragment {

    public GaleriFragment() {
        super(R.layout.fragment_galeri);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        FragmentGaleriBinding binding = FragmentGaleriBinding.bind(view);
        GaleriAdapter adapter = new GaleriAdapter();
        GaleriArama arama = new GaleriArama();
        binding.fotograflar.setLayoutManager(new GridLayoutManager(requireContext(), 2));
        binding.fotograflar.setAdapter(adapter);

        binding.aniEkle.setOnClickListener(button -> {
            NavController controller = NavHostFragment.findNavController(this);
            if (controller.getCurrentDestination() != null
                    && controller.getCurrentDestination().getId() == R.id.galeri) {
                controller.navigate(R.id.galeriden_ani_ekle);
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

        binding.renkSecimi.setOnCheckedStateChangeListener((group, ids) ->
                goster(binding, adapter, arama));

        RenkAnalizi.eksikleriTamamla(requireContext());
        AppDatabase.getInstance(requireContext()).aniDao().galeriyiIzle()
                .observe(getViewLifecycleOwner(), anilar -> {
                    arama.guncelle(anilar);
                    goster(binding, adapter, arama);
                });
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

    private static void goster(FragmentGaleriBinding binding, GaleriAdapter adapter,
                               GaleriArama arama) {
        List<Ani> sonuc = arama.ara(binding.aramaMetni.getText(),
                kategori(binding.renkSecimi.getCheckedChipId()));
        boolean bos = sonuc.isEmpty();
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
