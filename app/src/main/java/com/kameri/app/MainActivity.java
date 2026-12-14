package com.kameri.app;

import android.os.Bundle;
import android.view.View;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;
import androidx.navigation.ui.AppBarConfiguration;
import androidx.navigation.ui.NavigationUI;

import com.kameri.app.databinding.ActivityMainBinding;

public class MainActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        ActivityMainBinding binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        ViewCompat.setOnApplyWindowInsetsListener(binding.getRoot(), (view, insets) -> {
            Insets safe = insets.getInsets(WindowInsetsCompat.Type.systemBars()
                    | WindowInsetsCompat.Type.displayCutout());
            view.setPadding(safe.left, safe.top, safe.right, safe.bottom);
            return insets.inset(safe.left, safe.top, safe.right, safe.bottom);
        });

        NavHostFragment host = (NavHostFragment) getSupportFragmentManager()
                .findFragmentById(R.id.gezinme_alani);
        if (host == null) {
            throw new IllegalStateException("Ana ekranın gezinme alanı eksik.");
        }
        NavController controller = host.getNavController();
        AppBarConfiguration anaSekmeler = new AppBarConfiguration.Builder(
                R.id.galeri, R.id.albumler, R.id.harita, R.id.akis).build();
        NavigationUI.setupWithNavController(binding.ustCubuk, controller, anaSekmeler);
        NavigationUI.setupWithNavController(binding.altMenu, controller);
        controller.addOnDestinationChangedListener((nav, hedef, args) -> {
            boolean anaSekme = binding.altMenu.getMenu().findItem(hedef.getId()) != null;
            binding.altMenu.setVisibility(anaSekme ? View.VISIBLE : View.GONE);
        });
    }
}
