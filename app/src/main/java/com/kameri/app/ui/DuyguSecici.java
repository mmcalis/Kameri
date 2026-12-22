package com.kameri.app.ui;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Ö2: Birden fazla duygu seçimi. Seçilen duygular Ani.duyguEtiketi alanına
 * "Mutlu, Huzurlu" biçiminde tek metin olarak yazılır; veritabanı şeması değişmez.
 */
final class DuyguSecici {

    private static final String AYIRICI = ", ";

    private DuyguSecici() { }

    /** Seçili çipleri tek metinde birleştirir; seçim yoksa null. */
    @Nullable
    static String secilenler(@NonNull ChipGroup grup) {
        List<String> secilen = new ArrayList<>();
        for (int i = 0; i < grup.getChildCount(); i++) {
            Chip chip = (Chip) grup.getChildAt(i);
            if (chip.isChecked()) {
                secilen.add(chip.getText().toString());
            }
        }
        return birlestir(secilen);
    }

    /** Kayıtlı metindeki duygulara ait çipleri işaretler, diğerlerini kaldırır. */
    static void isaretle(@NonNull ChipGroup grup, @Nullable String kayitli) {
        Set<String> duygular = ayir(kayitli);
        for (int i = 0; i < grup.getChildCount(); i++) {
            Chip chip = (Chip) grup.getChildAt(i);
            chip.setChecked(duygular.contains(chip.getText().toString()));
        }
    }

    @Nullable
    static String birlestir(@NonNull List<String> duygular) {
        return duygular.isEmpty() ? null : String.join(AYIRICI, duygular);
    }

    @NonNull
    static Set<String> ayir(@Nullable String kayitli) {
        Set<String> sonuc = new LinkedHashSet<>();
        if (kayitli == null) {
            return sonuc;
        }
        for (String parca : kayitli.split(",")) {
            String duygu = parca.trim();
            if (!duygu.isEmpty()) {
                sonuc.add(duygu);
            }
        }
        return sonuc;
    }
}
