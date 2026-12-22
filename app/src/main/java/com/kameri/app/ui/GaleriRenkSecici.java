package com.kameri.app.ui;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.drawable.GradientDrawable;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.kameri.app.R;
import com.kameri.app.data.Ani;

import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/** Galerideki sabit renk düğmesi ve mevcut renklerin seçildiği pencere. */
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
        Map<RenkKutusu, Integer> renkler = RenkPaleti.secenekler(adaylar);
        MaterialAlertDialogBuilder kurucu = new MaterialAlertDialogBuilder(context)
                .setTitle(R.string.galeri_renk_baslik)
                .setNeutralButton(R.string.temel_renk_tumu, (d, i) -> secim.accept(null))
                .setNegativeButton(R.string.galeri_renk_vazgec, null);
        if (renkler.isEmpty()) {
            return kurucu.setMessage(R.string.galeri_renk_bos).show();
        }

        Context tema = kurucu.getContext();
        ScrollView kaydirma = new ScrollView(tema);
        int yan = dp(tema, 12);
        kaydirma.setPadding(yan, yan, yan, dp(tema, 4));
        Palet palet = new Palet(tema);
        kaydirma.addView(palet, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        AlertDialog pencere = kurucu.setView(kaydirma).create();
        LayoutInflater inflater = LayoutInflater.from(tema);
        renkler.forEach((renk, adet) -> {
            View hucre = inflater.inflate(R.layout.galeri_renk_secenegi, palet, false);
            ImageView ornek = hucre.findViewById(R.id.renk_ornegi);
            TextView etiket = hucre.findViewById(R.id.renk_etiketi);
            ornek.setBackground(daire(tema, renk));
            etiket.setText(renk.ad);
            hucre.setContentDescription(tema.getString(R.string.temel_renk_sayi, renk.ad, adet));
            hucre.setSelected(renk.ad.equals(secili));
            if (hucre.isSelected()) {
                ornek.setImageResource(R.drawable.ic_galeri_renk_onay);
                ornek.setImageTintList(ColorStateList.valueOf(renk.yazi));
            }
            hucre.setOnClickListener(v -> {
                pencere.dismiss();
                secim.accept(renk.ad);
            });
            palet.addView(hucre);
        });
        pencere.show();
        return pencere;
    }

    /** Pencere genişliğine ve etiketlerin gerçek yazı boyutuna göre satırları ortalar. */
    private static final class Palet extends ViewGroup {
        private int[] satirlar = new int[0];
        private int hucreEn, hucreBoy;

        Palet(Context context) {
            super(context);
        }

        @Override
        protected void onMeasure(int enSpec, int boySpec) {
            int adet = getChildCount();
            int serbest = MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED);
            int enGenis = 1;
            for (int i = 0; i < adet; i++) {
                View hucre = getChildAt(i);
                hucre.measure(serbest, serbest);
                enGenis = Math.max(enGenis, hucre.getMeasuredWidth());
            }
            int en = resolveSize(Math.min(adet, 3) * enGenis, enSpec);
            int kapasite = Math.min(3, Math.max(1, en / enGenis));
            satirlar = RenkPaleti.satirlar(adet, kapasite);
            int sutun = satirlar.length == 0 ? 1 : satirlar[0];
            hucreEn = Math.min(en / sutun, enGenis + dp(getContext(), 20));
            int sabitEn = MeasureSpec.makeMeasureSpec(hucreEn, MeasureSpec.EXACTLY);
            hucreBoy = 0;
            for (int i = 0; i < adet; i++) {
                View hucre = getChildAt(i);
                hucre.measure(sabitEn, serbest);
                hucreBoy = Math.max(hucreBoy, hucre.getMeasuredHeight());
            }
            setMeasuredDimension(en, resolveSize(hucreBoy * satirlar.length, boySpec));
        }

        @Override
        protected void onLayout(boolean degisti, int sol, int ust, int sag, int alt) {
            int i = 0, y = 0;
            for (int adet : satirlar) {
                int x = (getWidth() - adet * hucreEn) / 2;
                for (int j = 0; j < adet; j++) {
                    getChildAt(i++).layout(x, y, x + hucreEn, y + hucreBoy);
                    x += hucreEn;
                }
                y += hucreBoy;
            }
        }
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
