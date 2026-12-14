package com.kameri.app.ui;

import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.kameri.app.R;
import com.kameri.app.databinding.FragmentBolumBinding;

/** İçerikleri geliştirilirken bölümlerin ilk görünümünü çizer. */
public class BolumFragment extends Fragment {

    public BolumFragment() {
        super(R.layout.fragment_bolum);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        FragmentBolumBinding binding = FragmentBolumBinding.bind(view);
        Bundle args = requireArguments();
        binding.simge.setImageResource(args.getInt("simge"));
        binding.bolumBasligi.setText(args.getInt("baslik"));
        binding.aciklama.setText(args.getInt("aciklama"));
    }
}
