package com.kameri.app.ui;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.InsetDrawable;
import android.graphics.drawable.RippleDrawable;
import android.text.TextUtils;
import android.view.Gravity;
import android.widget.FrameLayout;
import android.widget.GridLayout;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.ScrollView;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.kameri.app.R;
import com.kameri.app.data.Ani;

import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/** Galerideki kare düğme ve yalnızca dairelerden oluşan renk seçenekleri. */
final class GaleriRenkSecici {
    private GaleriRenkSecici() { }

    static void guncelle(ImageButton dugme, @Nullable String ad) {
        Context context = dugme.getContext();
        RenkKutusu renk = RenkKutusu.bul(ad);
        String bilgi = context.getString(R.string.galeri_renk_aciklama,
                renk == null ? context.getString(R.string.temel_renk_tumu) : renk.ad);
        if (dugme.getDrawable() != null && TextUtils.equals(dugme.getContentDescription(), bilgi)) {
            return;
        }
        dugme.setImageDrawable(daire(context, renk));
        dugme.setContentDescription(bilgi);
    }

    static AlertDialog ac(Context context, List<Ani> adaylar, @Nullable String secili,
                          Consumer<String> secim) {
        Map<String, List<Ani>> gruplar = AlbumGruplari.grupla(adaylar, AlbumGruplari.TEMEL_RENK);
        GridLayout palet = new GridLayout(context);
        palet.setColumnCount(4);
        palet.setPadding(0, dp(context, 12), 0, dp(context, 4));
        ScrollView kaydirma = new ScrollView(context);
        kaydirma.addView(palet, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.CENTER_HORIZONTAL));

        AlertDialog pencere = new MaterialAlertDialogBuilder(context)
                .setTitle(R.string.galeri_renk_baslik)
                .setView(kaydirma)
                .setNeutralButton(R.string.temel_renk_tumu, (d, i) -> secim.accept(null))
                .setNegativeButton(R.string.galeri_renk_vazgec, null)
                .create();

        // Yerleri sabit tut. Arama veya kategoriyle eşleşmeyen daireleri soluk göster.
        for (RenkKutusu renk : RenkKutusu.values()) {
            List<Ani> anilar = gruplar.get(renk.ad);
            int adet = anilar == null ? 0 : anilar.size();
            boolean isaretli = renk.ad.equals(secili);
            ImageButton hucre = new ImageButton(context);
            hucre.setPadding(0, 0, 0, 0);
            hucre.setBackground(new RippleDrawable(ColorStateList.valueOf(0x40808080),
                    new InsetDrawable(daire(context, renk), dp(context, 8)), null));
            hucre.setScaleType(ImageView.ScaleType.CENTER);
            hucre.setContentDescription(context.getString(R.string.temel_renk_sayi, renk.ad, adet));
            hucre.setSelected(isaretli);
            if (isaretli) {
                hucre.setImageResource(R.drawable.ic_galeri_renk_onay);
                hucre.setImageTintList(ColorStateList.valueOf(renk.yazi));
            }
            hucre.setEnabled(adet > 0);
            hucre.setAlpha(adet > 0 ? 1f : 0.26f);
            hucre.setOnClickListener(v -> {
                pencere.dismiss();
                secim.accept(renk.ad);
            });
            GridLayout.LayoutParams boyut = new GridLayout.LayoutParams();
            boyut.width = boyut.height = dp(context, 52);
            palet.addView(hucre, boyut);
        }
        pencere.show();
        return pencere;
    }

    private static GradientDrawable daire(Context context, @Nullable RenkKutusu renk) {
        GradientDrawable simge = new GradientDrawable();
        simge.setShape(GradientDrawable.OVAL);
        if (renk == null) {
            simge.setGradientType(GradientDrawable.SWEEP_GRADIENT);
            simge.setColors(new int[]{RenkKutusu.KIRMIZI.zemin, RenkKutusu.TURUNCU.zemin,
                    RenkKutusu.SARI.zemin, RenkKutusu.YESIL.zemin, RenkKutusu.TURKUAZ.zemin,
                    RenkKutusu.MAVI.zemin, RenkKutusu.MOR.zemin, RenkKutusu.PEMBE.zemin,
                    RenkKutusu.KIRMIZI.zemin});
        } else {
            simge.setColor(renk.zemin);
        }
        int kenar = renk == RenkKutusu.BEYAZ || renk == RenkKutusu.SIYAH
                ? 0xFF858585 : 0x30000000;
        simge.setStroke(Math.max(1, dp(context, 1)), kenar);
        return simge;
    }

    private static int dp(Context context, int deger) {
        return Math.round(context.getResources().getDisplayMetrics().density * deger);
    }
}
