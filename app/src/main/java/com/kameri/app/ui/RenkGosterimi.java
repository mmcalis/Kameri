package com.kameri.app.ui;

import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.view.View;
import android.widget.TextView;

import com.kameri.app.R;

final class RenkGosterimi {
    private RenkGosterimi() { }

    static void yaz(TextView alan, String hex, String kategori) {
        alan.setVisibility(View.VISIBLE);
        alan.setCompoundDrawablesRelative(null, null, null, null);
        if (hex == null || !hex.matches("#[0-9a-fA-F]{6}") || kategori == null) {
            alan.setText(R.string.renk_yok);
            return;
        }
        float yogunluk = alan.getResources().getDisplayMetrics().density;
        int boy = Math.round(22 * yogunluk);
        GradientDrawable daire = new GradientDrawable();
        daire.setShape(GradientDrawable.OVAL);
        daire.setColor(Color.parseColor(hex));
        daire.setStroke(Math.max(1, Math.round(yogunluk)), alan.getCurrentTextColor());
        daire.setBounds(0, 0, boy, boy);
        alan.setCompoundDrawablesRelative(daire, null, null, null);
        alan.setText(alan.getContext().getString(R.string.renk_bilgisi, kategori, hex));
    }
}
