package com.kameri.app.ui;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.drawable.GradientDrawable;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.style.ReplacementSpan;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.kameri.app.R;
import com.kameri.app.data.Ani;
import com.kameri.app.renk.TemelRenk;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

final class RenkGosterimi {
    private RenkGosterimi() { }

    static void yaz(TextView alan, String hex, String kategori) {
        alan.setVisibility(View.VISIBLE);
        alan.setCompoundDrawablesRelative(null, null, null, null);
        String ad = TemelRenk.adi(hex);
        if (ad == null) {
            alan.setText(R.string.renk_yok);
            return;
        }
        Context context = alan.getContext();
        GradientDrawable daire = daire(context, hex, 22, alan.getCurrentTextColor());
        alan.setCompoundDrawablesRelative(daire, null, null, null);
        String metin = kategori == null || kategori.trim().isEmpty()
                ? context.getString(R.string.renk_kategorisiz, hex, ad)
                : context.getString(R.string.renk_bilgisi, kategori, hex, ad);
        alan.setText(etiket(metin, ad));
    }

    // Galeride "Tüm renkler" filtreyi kaldırır. Albümlerde yalnızca dolu gruplar görünür.
    static AlertDialog sec(Context context, Map<String, List<Ani>> gruplar,
                           @Nullable String secili, @Nullable Integer toplam,
                           Consumer<String> secim) {
        List<String> adlar = new ArrayList<>(gruplar.keySet());
        if (toplam != null) adlar.add(0, null);
        CharSequence[] satirlar = new CharSequence[adlar.size()];
        for (int i = 0; i < adlar.size(); i++) {
            String ad = adlar.get(i);
            if (ad == null) {
                satirlar[i] = context.getString(R.string.temel_renk_sayi,
                        context.getString(R.string.temel_renk_tumu), toplam);
                continue;
            }
            String metin = context.getString(R.string.temel_renk_sayi, ad, gruplar.get(ad).size());
            satirlar[i] = etiket(metin, ad);
        }
        return new MaterialAlertDialogBuilder(context)
                .setTitle(R.string.temel_renk_baslik)
                .setSingleChoiceItems(satirlar, adlar.indexOf(secili), (d, i) -> {
                    d.dismiss();
                    secim.accept(adlar.get(i));
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    // Material düğmesinin köşelerini ve dokunma efektini koru.
    static void dugme(Button dugme, @Nullable String ad) {
        RenkKutusu kutu = RenkKutusu.bul(ad);
        ColorStateList[] tema = (ColorStateList[]) dugme.getTag(R.id.renk_kutusu_tema);
        if (kutu == null) {
            if (tema != null) {
                dugme.setBackgroundTintList(tema[0]);
                dugme.setTextColor(tema[1]);
                dugme.setTag(R.id.renk_kutusu_tema, null);
            }
            return;
        }
        if (tema == null) {
            dugme.setTag(R.id.renk_kutusu_tema, new ColorStateList[]{
                    dugme.getBackgroundTintList(), dugme.getTextColors()});
        }
        dugme.setBackgroundTintList(ColorStateList.valueOf(kutu.zemin));
        dugme.setTextColor(kutu.yazi);
    }

    // Yalnızca renk adını boya. HEX, kategori ve adet tema renginde kalır.
    private static CharSequence etiket(String metin, String ad) {
        RenkKutusu kutu = RenkKutusu.bul(ad);
        if (kutu == null) return metin;
        int bas = metin.lastIndexOf(ad);
        if (bas < 0) return metin;
        SpannableString satir = new SpannableString(metin);
        satir.setSpan(new RenkEtiketi(kutu), bas, bas + ad.length(),
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        return satir;
    }

    private static final class RenkEtiketi extends ReplacementSpan {
        private final RenkKutusu kutu;
        private final Paint firca = new Paint();

        RenkEtiketi(RenkKutusu kutu) { this.kutu = kutu; }

        @Override public int getSize(@NonNull Paint boya, CharSequence metin,
                                     int bas, int son, @Nullable Paint.FontMetricsInt fm) {
            if (fm != null) {
                boya.getFontMetricsInt(fm);
                int pay = (int) Math.ceil(boya.getTextSize() * 0.12f);
                fm.ascent -= pay;
                fm.descent += pay;
                fm.top = Math.min(fm.ascent, fm.top);
                fm.bottom = Math.max(fm.descent, fm.bottom);
            }
            return (int) Math.ceil(boya.measureText(metin, bas, son) + boya.getTextSize());
        }

        @Override public void draw(@NonNull Canvas tuval, CharSequence metin, int bas, int son,
                                   float x, int ust, int y, int alt, @NonNull Paint boya) {
            float boy = boya.getTextSize();
            float sag = x + getSize(boya, metin, bas, son, null);
            float yukari = y + boya.ascent() - boy * 0.12f;
            float asagi = y + boya.descent() + boy * 0.12f;
            float kose = boy * 0.48f;
            firca.set(boya);
            firca.setAntiAlias(true);
            firca.setStyle(Paint.Style.FILL);
            firca.setColor(kutu.zemin);
            tuval.drawRoundRect(x, yukari, sag, asagi, kose, kose, firca);
            if (kutu == RenkKutusu.BEYAZ || kutu == RenkKutusu.SIYAH) {
                firca.setStyle(Paint.Style.STROKE);
                firca.setStrokeWidth(Math.max(1f, boy / 17f));
                firca.setColor(0xFF858585);
                tuval.drawRoundRect(x, yukari, sag, asagi, kose, kose, firca);
                firca.setStyle(Paint.Style.FILL);
            }
            firca.setColor(kutu.yazi);
            tuval.drawText(metin, bas, son, x + boy / 2, y, firca);
        }
    }

    private static GradientDrawable daire(Context context, String hex, int dp, int cerceve) {
        float yogunluk = context.getResources().getDisplayMetrics().density;
        int boy = Math.round(dp * yogunluk);
        GradientDrawable daire = new GradientDrawable();
        daire.setShape(GradientDrawable.OVAL);
        daire.setColor(Color.parseColor(hex));
        daire.setStroke(Math.max(1, Math.round(yogunluk)), cerceve);
        daire.setBounds(0, 0, boy, boy);
        return daire;
    }
}
