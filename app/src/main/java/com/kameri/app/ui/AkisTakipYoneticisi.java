package com.kameri.app.ui;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.text.TextUtils;
import android.view.View;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.android.gms.tasks.Task;
import com.google.android.material.button.MaterialButton;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.kameri.app.R;
import com.kameri.app.util.TakipServisi;

import java.lang.ref.WeakReference;
import java.util.HashSet;
import java.util.Set;

/**
 * Akış ve profil ekranlarının takip yöneticisi.
 */
final class AkisTakipYoneticisi {

    private final Context uygulama;
    private final Runnable ekraniYenile;
    private final Set<String> takipEdilenler = new HashSet<>();

    @Nullable private ListenerRegistration dinleyici;
    @Nullable private String dinlenenUid;
    private boolean filtreAcik;

    @Nullable private WeakReference<MaterialButton> bagliButonRef;
    @Nullable private String bagliHedefUid;

    AkisTakipYoneticisi(@NonNull Context context, @NonNull Runnable ekraniYenile) {
        this.uygulama = context.getApplicationContext();
        this.ekraniYenile = ekraniYenile;
    }

    void kullaniciyiEsitle() {
        String uid = aktifUid();
        if (TextUtils.equals(uid, dinlenenUid)) {
            bagliButonuTazele();
            return;
        }

        durdur();
        dinlenenUid = uid;
        if (uid == null) {
            filtreAcik = false;
            bagliButonuTazele();
            ekraniYenile.run();
            return;
        }
        dinleyici = FirebaseFirestore.getInstance()
                .collection("users").document(uid).collection("following")
                .addSnapshotListener((snapshot, hata) -> {
                    if (hata != null || snapshot == null) return;
                    takipEdilenler.clear();
                    for (DocumentSnapshot doc : snapshot.getDocuments()) {
                        takipEdilenler.add(doc.getId());
                    }
                    bagliButonuTazele();
                    ekraniYenile.run();
                });
    }

    void durdur() {
        if (dinleyici != null) dinleyici.remove();
        dinleyici = null;
        dinlenenUid = null;
        takipEdilenler.clear();
        bagliButonRef = null;
        bagliHedefUid = null;
    }

    boolean filtreyiAc() {
        if (aktifUid() == null) {
            mesaj(R.string.takip_giris_gerekli);
            return false;
        }
        filtreAcik = true;
        return true;
    }

    void filtreyiKapat() {
        filtreAcik = false;
    }

    boolean filtreAcikMi() {
        return filtreAcik;
    }

    boolean gosterilsinMi(@NonNull AkisAdapter.Paylasim paylasim) {
        return !filtreAcik || takipEdilenler.contains(paylasim.yazarUid);
    }

    void filtreButonlariniBoya(@NonNull MaterialButton tumu, @NonNull MaterialButton takip) {
        boya(takip, filtreAcik);
        if (filtreAcik) boya(tumu, false);
    }

    private void boya(MaterialButton buton, boolean secili) {
        int siyah = Color.parseColor("#18181B");
        int yaziRengi = secili ? Color.WHITE : siyah;
        buton.setBackgroundTintList(ColorStateList.valueOf(secili ? siyah : Color.WHITE));
        buton.setTextColor(yaziRengi);
        buton.setIconTint(ColorStateList.valueOf(yaziRengi));
        buton.setStrokeColor(ColorStateList.valueOf(Color.parseColor("#D4D4D8")));
        buton.setStrokeWidth(secili ? 0 : Math.round(buton.getResources().getDisplayMetrics().density));
    }

    void detayButonunuBagla(@NonNull MaterialButton buton, @NonNull AkisAdapter.Paylasim paylasim) {
        String hedefUid = paylasim.yazarUid;
        if (TextUtils.isEmpty(hedefUid) || hedefUid.equals(aktifUid())) {
            buton.setVisibility(View.GONE);
            bagliButonRef = null;
            bagliHedefUid = null;
            return;
        }

        bagliButonRef = new WeakReference<>(buton);
        bagliHedefUid = hedefUid;

        buton.setVisibility(View.VISIBLE);
        butonMetni(buton, takipEdilenler.contains(hedefUid));

        buton.setOnClickListener(v -> {
            String benimUid = aktifUid();
            if (benimUid == null) {
                mesaj(R.string.takip_giris_gerekli);
                return;
            }
            boolean ediyordum = takipEdilenler.contains(hedefUid);
            Task<Void> islem = ediyordum
                    ? TakipServisi.takibiBirak(benimUid, hedefUid)
                    : TakipServisi.takipEt(benimUid, hedefUid);
            buton.setEnabled(false);
            islem.addOnCompleteListener(sonuc -> {
                buton.setEnabled(true);
                if (sonuc.isSuccessful()) {
                    if (ediyordum) {
                        takipEdilenler.remove(hedefUid);
                    } else {
                        takipEdilenler.add(hedefUid);
                    }
                    butonMetni(buton, !ediyordum);
                    ekraniYenile.run();
                } else {
                    butonMetni(buton, ediyordum);
                    mesaj(R.string.takip_hata);
                }
            });
        });
    }

    private void bagliButonuTazele() {
        if (bagliButonRef == null || TextUtils.isEmpty(bagliHedefUid)) return;
        MaterialButton buton = bagliButonRef.get();
        if (buton != null) {
            butonMetni(buton, takipEdilenler.contains(bagliHedefUid));
        }
    }

    private void butonMetni(MaterialButton buton, boolean takipEdiyorum) {
        int siyah = Color.parseColor("#18181B");
        int acikZemin = Color.parseColor("#F4F4F5");
        int cerceve = Color.parseColor("#D4D4D8");
        int kalinlik = Math.round(buton.getResources().getDisplayMetrics().density);

        if (takipEdiyorum) {
            buton.setText("✓ Takip Ediliyor");
            buton.setBackgroundTintList(ColorStateList.valueOf(acikZemin));
            buton.setTextColor(siyah);
            buton.setStrokeColor(ColorStateList.valueOf(cerceve));
            buton.setStrokeWidth(kalinlik);
        } else {
            buton.setText(R.string.takip_et);
            buton.setBackgroundTintList(ColorStateList.valueOf(siyah));
            buton.setTextColor(Color.WHITE);
            buton.setStrokeWidth(0);
        }
    }

    @Nullable
    private String aktifUid() {
        FirebaseUser kullanici = FirebaseAuth.getInstance().getCurrentUser();
        return kullanici != null ? kullanici.getUid() : null;
    }

    private void mesaj(int metin) {
        Toast.makeText(uygulama, metin, Toast.LENGTH_SHORT).show();
    }
}