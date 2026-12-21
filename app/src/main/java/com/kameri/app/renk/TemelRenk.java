package com.kameri.app.renk;

import java.util.regex.Pattern;

/** Tek bir baskın HEX değerini yaklaşık bir temel renge indirger. Room'a yazmaz. */
public final class TemelRenk {
    private static final Pattern HEX = Pattern.compile("#[0-9a-fA-F]{6}");

    private TemelRenk() { }

    /** Geçersiz ya da eksik renk hiçbir gruba girmez. */
    public static String adi(String hex) {
        if (hex == null || !HEX.matcher(hex).matches()) return null;
        int rgb = Integer.parseInt(hex.substring(1), 16);
        int r = rgb >> 16;
        int g = (rgb >> 8) & 255;
        int b = rgb & 255;
        int enBuyuk = Math.max(r, Math.max(g, b));
        int fark = enBuyuk - Math.min(r, Math.min(g, b));

        // Siyah ve nötr tonlarda renk açısı güvenilir değildir.
        if (enBuyuk < 30) return "Siyah";
        float doygunluk = (float) fark / enBuyuk;
        if (doygunluk < 0.12f) return enBuyuk >= 235 ? "Beyaz" : "Gri";

        // HSV renk açısı (0–360 derece). Eski kategori eşikleri aynen kalır.
        float ton;
        if (enBuyuk == r) ton = 60f * (g - b) / fark;
        else if (enBuyuk == g) ton = 120f + 60f * (b - r) / fark;
        else ton = 240f + 60f * (r - g) / fark;
        if (ton < 0) ton += 360f;

        // Koyu turuncular kahverengiye, açık kırmızılar pembeye yaklaşır.
        if (enBuyuk < 185 && ton < 46 && (ton >= 12 || doygunluk < 0.8f)) {
            return "Kahverengi";
        }
        if (enBuyuk >= 190 && doygunluk < 0.55f && (ton >= 340 || ton < 12)) {
            return "Pembe";
        }
        if (ton < 15 || ton >= 345) return "Kırmızı";
        if (ton < 45) return "Turuncu";
        if (ton < 70) return "Sarı";
        if (ton < 165) return "Yeşil";
        if (ton < 195) return "Turkuaz";
        if (ton < 255) return "Mavi";
        if (ton < 300 || (ton < 320 && enBuyuk < 190)) return "Mor";
        return "Pembe";
    }
}
