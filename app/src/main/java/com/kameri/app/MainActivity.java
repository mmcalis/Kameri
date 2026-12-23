package com.kameri.app;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.view.MenuItem;
import android.view.View;

import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;
import androidx.navigation.ui.AppBarConfiguration;
import androidx.navigation.ui.NavigationUI;

import com.kameri.app.bildirim.HaftalikTemizlikBildirimi;
import com.kameri.app.databinding.ActivityMainBinding;
import com.kameri.app.ui.TemizlikActivity;
import com.kameri.app.util.TemaYoneticisi;

public class MainActivity extends AppCompatActivity {

    // T26: Android 13+ bildirim izni. Reddedilirse uygulama normal çalışır, sadece hatırlatıcı gelmez.
    private final ActivityResultLauncher<String> bildirimIzni =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), verildi -> { });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        TemaYoneticisi.uygula(this);
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        ActivityMainBinding binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        // T26: haftalık temizlik hatırlatıcısını kur (zaten kuruluysa dokunmaz)
        HaftalikTemizlikBildirimi.planla(this);
        if (savedInstanceState == null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            bildirimIzni.launch(Manifest.permission.POST_NOTIFICATIONS);
        }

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

        MenuItem temizlik = binding.ustCubuk.getMenu().add(R.string.galeri_temizlik);
        temizlik.setShowAsAction(MenuItem.SHOW_AS_ACTION_ALWAYS);
        temizlik.setOnMenuItemClickListener(item -> {
            startActivity(new Intent(this, TemizlikActivity.class));
            return true;
        });

        controller.addOnDestinationChangedListener((nav, hedef, args) -> {
            boolean anaSekme = binding.altMenu.getMenu().findItem(hedef.getId()) != null;
            binding.altMenu.setVisibility(anaSekme ? View.VISIBLE : View.GONE);
            temizlik.setVisible(hedef.getId() == R.id.galeri);
        });

    }
}