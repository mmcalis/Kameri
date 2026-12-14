package com.kameri.app;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import com.kameri.app.databinding.ActivityMainBinding;
import com.kameri.app.data.Ani;
import com.kameri.app.data.AppDatabase;
import com.kameri.app.ui.AniDetayActivity;
import com.kameri.app.ui.AniEkleActivity;
import com.kameri.app.util.AppExecutors;

import java.util.List;

public class MainActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        ActivityMainBinding binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        // GEÇİCİ (T15): T12 sekmeleri gelince "Ekle" sekmesine taşınacak
        binding.btnGeciciAniEkle.setOnClickListener(v ->
                startActivity(new Intent(this, AniEkleActivity.class)));

        // GEÇİCİ (T16): Mustafa'nın galerisi (T13) gelince oradaki karta tıklayınca
        // AniDetayActivity.ac(context, ani.id) çağrılacak ve bu buton silinecek
        binding.btnGeciciSonAni.setOnClickListener(v -> sonAniyiAc());
    }

    private void sonAniyiAc() {
        AppExecutors.runInBackground(() -> {
            List<Ani> anilar = AppDatabase.getInstance(this).aniDao().tumunuGetir();
            AppExecutors.runOnMain(() -> {
                if (anilar.isEmpty()) {
                    Toast.makeText(this, R.string.ani_detay_hic_ani_yok, Toast.LENGTH_SHORT).show();
                } else {
                    AniDetayActivity.ac(this, anilar.get(0).id); // liste yeniden eskiye sıralı
                }
            });
        });
    }
}