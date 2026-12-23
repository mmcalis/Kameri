package com.kameri.app.util;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.graphics.Color;

import androidx.appcompat.app.AppCompatDelegate;
import androidx.core.graphics.ColorUtils;

/**
 * Kameri - Tek tıkla Açık / Karanlık mod yönetimi ve gece uyumlu renk yardımcıları.
 */
public final class TemaYoneticisi {

    public static final int MOD_ACIK = 1;
    public static final int MOD_KARANLIK = 2;

    private static final String PREF_ADI = "kameri_tema_ayarlari";
    private static final String KEY_MOD = "tema_modu";

    private TemaYoneticisi() {
    }

    /** Uygulama açılışında kayıtlı tema tercihini uygular (varsayılan: Açık Mod). */
    public static void uygula(Context context) {
        moduUygula(kayitliModuGetir(context));
    }

    public static int kayitliModuGetir(Context context) {
        SharedPreferences sp = context.getSharedPreferences(PREF_ADI, Context.MODE_PRIVATE);
        return sp.getInt(KEY_MOD, MOD_ACIK);
    }

    /** Tek tıkla Açık Mod <-> Karanlık Mod geçişi yapar. */
    public static void tekTiklaDegistir(Context context) {
        int yeniMod = karanlikModMu(context) ? MOD_ACIK : MOD_KARANLIK;
        SharedPreferences sp = context.getSharedPreferences(PREF_ADI, Context.MODE_PRIVATE);
        sp.edit().putInt(KEY_MOD, yeniMod).apply();
        moduUygula(yeniMod);
    }

    private static void moduUygula(int mod) {
        if (mod == MOD_KARANLIK) {
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES);
        } else {
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);
        }
    }

    public static boolean karanlikModMu(Context context) {
        int gece = context.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK;
        return gece == Configuration.UI_MODE_NIGHT_YES;
    }

    public static int zeminRengi(Context context) {
        return karanlikModMu(context) ? Color.parseColor("#0F0F12") : Color.WHITE;
    }

    public static int kartZemini(Context context) {
        return karanlikModMu(context) ? Color.parseColor("#18181C") : Color.WHITE;
    }

    public static int anaMetinRengi(Context context) {
        return karanlikModMu(context) ? Color.parseColor("#F4F4F5") : Color.parseColor("#09090B");
    }

    public static int ikincilMetinRengi(Context context) {
        return karanlikModMu(context) ? Color.parseColor("#A1A1AA") : Color.parseColor("#71717A");
    }

    public static int kenarlikRengi(Context context) {
        return karanlikModMu(context) ? Color.parseColor("#2E2E36") : Color.parseColor("#E4E4E7");
    }

    public static int vurguZemini(Context context) {
        return karanlikModMu(context) ? Color.parseColor("#F4F4F5") : Color.parseColor("#18181B");
    }

    public static int vurguUstuRengi(Context context) {
        return karanlikModMu(context) ? Color.parseColor("#09090B") : Color.WHITE;
    }

    public static int tonlaHarmanla(Context context, int baskinRenk, float gunduzBeyazOrani, float geceKoyuOrani) {
        if (karanlikModMu(context)) {
            return ColorUtils.blendARGB(baskinRenk, Color.parseColor("#141418"), geceKoyuOrani);
        }
        return ColorUtils.blendARGB(baskinRenk, Color.WHITE, gunduzBeyazOrani);
    }

    public static int cerceveHarmanla(Context context, int baskinRenk) {
        if (karanlikModMu(context)) {
            double parlaklik = ColorUtils.calculateLuminance(baskinRenk);
            if (parlaklik < 0.08) {
                return Color.parseColor("#3F3F46");
            }
            return ColorUtils.blendARGB(baskinRenk, Color.WHITE, 0.15f);
        }
        return ColorUtils.blendARGB(baskinRenk, Color.WHITE, 0.42f);
    }
}