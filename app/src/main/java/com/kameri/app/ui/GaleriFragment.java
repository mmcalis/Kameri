package com.kameri.app.ui;

import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;
import androidx.recyclerview.widget.GridLayoutManager;

import com.kameri.app.R;
import com.kameri.app.data.AppDatabase;
import com.kameri.app.databinding.FragmentGaleriBinding;

public class GaleriFragment extends Fragment {

    public GaleriFragment() {
        super(R.layout.fragment_galeri);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        FragmentGaleriBinding binding = FragmentGaleriBinding.bind(view);
        GaleriAdapter adapter = new GaleriAdapter();
        binding.fotograflar.setLayoutManager(new GridLayoutManager(requireContext(), 2));
        binding.fotograflar.setAdapter(adapter);

        binding.bosGaleri.simge.setImageResource(R.drawable.ic_galeri);
        binding.bosGaleri.bolumBasligi.setText(R.string.galeri_bos_baslik);
        binding.bosGaleri.aciklama.setText(R.string.galeri_bos_aciklama);

        binding.aniEkle.setOnClickListener(button -> {
            NavController controller = NavHostFragment.findNavController(this);
            if (controller.getCurrentDestination() != null
                    && controller.getCurrentDestination().getId() == R.id.galeri) {
                controller.navigate(R.id.galeriden_ani_ekle);
            }
        });

        AppDatabase.getInstance(requireContext()).aniDao().galeriyiIzle()
                .observe(getViewLifecycleOwner(), anilar -> {
                    boolean bos = anilar == null || anilar.isEmpty();
                    binding.bosGaleri.getRoot().setVisibility(bos ? View.VISIBLE : View.GONE);
                    binding.fotograflar.setVisibility(bos ? View.GONE : View.VISIBLE);
                    adapter.submitList(anilar);
                });
    }
}
