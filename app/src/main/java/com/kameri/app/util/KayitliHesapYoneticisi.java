package com.kameri.app.util;

import android.content.Context;
import android.content.SharedPreferences;
import android.text.TextUtils;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/**
 * Cihazda daha once giris yapilmis hesaplari (sifre saklamadan) tutar ve
 * hesaplar arasi hizli gecis listesini yonetir.
 */
public class KayitliHesapYoneticisi {

    private static final String PREF_ADI = "kameri_kayitli_hesaplar";
    private static final String KEY_HESAPLAR = "hesaplar_json";

    public static class HesapBilgisi {
        public final String uid;
        public final String eposta;
        public final String ad;
        public final String kullaniciAdi;

        public HesapBilgisi(String uid, String eposta, String ad, String kullaniciAdi) {
            this.uid = uid != null ? uid : "";
            this.eposta = eposta != null ? eposta : "";
            this.ad = ad != null ? ad : "";
            this.kullaniciAdi = kullaniciAdi != null ? kullaniciAdi : "";
        }

        public String gorunenEtiket() {
            if (!TextUtils.isEmpty(kullaniciAdi)) {
                return ad + " (@" + kullaniciAdi + ")";
            }
            return !TextUtils.isEmpty(ad) ? ad : eposta;
        }
    }

    public static void hesapKaydet(Context context, String uid, String eposta, String ad, String kullaniciAdi) {
        if (context == null || TextUtils.isEmpty(eposta)) return;

        List<HesapBilgisi> liste = hesaplariGetir(context);
        List<HesapBilgisi> guncel = new ArrayList<>();
        guncel.add(new HesapBilgisi(uid, eposta.trim(), ad != null ? ad.trim() : "", kullaniciAdi != null ? kullaniciAdi.trim() : ""));

        for (HesapBilgisi h : liste) {
            if (!h.eposta.equalsIgnoreCase(eposta.trim())) {
                guncel.add(h);
            }
        }
        listeyiYaz(context, guncel);
    }

    public static void hesapSil(Context context, String eposta) {
        if (context == null || TextUtils.isEmpty(eposta)) return;
        List<HesapBilgisi> liste = hesaplariGetir(context);
        List<HesapBilgisi> guncel = new ArrayList<>();
        for (HesapBilgisi h : liste) {
            if (!h.eposta.equalsIgnoreCase(eposta.trim())) {
                guncel.add(h);
            }
        }
        listeyiYaz(context, guncel);
    }

    public static List<HesapBilgisi> hesaplariGetir(Context context) {
        List<HesapBilgisi> sonuc = new ArrayList<>();
        if (context == null) return sonuc;

        SharedPreferences prefs = context.getSharedPreferences(PREF_ADI, Context.MODE_PRIVATE);
        String ham = prefs.getString(KEY_HESAPLAR, "[]");
        try {
            JSONArray arr = new JSONArray(ham);
            for (int i = 0; i < arr.length(); i++) {
                JSONObject obj = arr.getJSONObject(i);
                sonuc.add(new HesapBilgisi(
                        obj.optString("uid", ""),
                        obj.optString("eposta", ""),
                        obj.optString("ad", ""),
                        obj.optString("kullaniciAdi", "")
                ));
            }
        } catch (Exception ignored) {
        }
        return sonuc;
    }

    private static void listeyiYaz(Context context, List<HesapBilgisi> liste) {
        JSONArray arr = new JSONArray();
        try {
            for (HesapBilgisi h : liste) {
                JSONObject obj = new JSONObject();
                obj.put("uid", h.uid);
                obj.put("eposta", h.eposta);
                obj.put("ad", h.ad);
                obj.put("kullaniciAdi", h.kullaniciAdi);
                arr.put(obj);
            }
        } catch (Exception ignored) {
        }
        context.getSharedPreferences(PREF_ADI, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_HESAPLAR, arr.toString())
                .apply();
    }
}