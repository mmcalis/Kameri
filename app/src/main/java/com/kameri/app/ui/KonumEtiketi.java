package com.kameri.app.ui;

/** Konumun orijinal metnini değiştirmeden şehir başlığını alır. */
final class KonumEtiketi {
    private KonumEtiketi() { }

    static String sehir(String konum) {
        if (konum == null) return null;
        // T20: "Kadıköy, İstanbul". Önceki kayıtlar: "İstanbul / Kadıköy" veya "İstanbul".
        int virgul = konum.lastIndexOf(',');
        int egik = konum.indexOf('/');
        String ad = virgul >= 0 ? konum.substring(virgul + 1)
                : egik >= 0 ? konum.substring(0, egik) : konum;
        ad = ad.trim();
        return ad.isEmpty() ? null : ad;
    }
}
