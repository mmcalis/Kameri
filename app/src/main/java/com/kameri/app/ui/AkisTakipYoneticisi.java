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

import java.util.HashSet;
import java.util.Set;

/**
 * Akış ekranının takip bölümü: takip listesini canlı dinler, "Takip Ettiklerim"
 * filtresini ve paylaşım detayındaki "Takip Et" butonunu yönetir.
 * AkisFragment yalnızca buradaki metotları çağırır.
 */
final class AkisTakipYoneticisi {

    private final Context uygulama;
    private final Runnable ekraniYenile;
    private final Set<String> takipEdilenler = new HashSet<>();

    @Nullable private ListenerRegistration dinleyici;
    @Nullable private String dinlenenUid;
    private boolean filtreAcik;

    /** @param ekraniYenile takip listesi veya filtre değişince akışı yeniden çizer */
    AkisTakipYoneticisi(@NonNull Context context, @NonNull Runnable ekraniYenile) {
        this.uygulama = context.getApplicationContext();
        this.ekraniYenile = ekraniYenile;
    }

    /** Giriş, çıkış veya hesap değişiminde doğru kullanıcının takip listesine geçer. */
    void kullaniciyiEsitle() {
        String uid = aktifUid();
        if (TextUtils.equals(uid, dinlenenUid)) return;

        durdur();
        dinlenenUid = uid;
        if (uid == null) {
            filtreAcik = false;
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
                    ekraniYenile.run();
                });
    }

    void durdur() {
        if (dinleyici != null) dinleyici.remove();
        dinleyici = null;
        dinlenenUid = null;
        takipEdilenler.clear();
    }

    // ---------- "Takip Ettiklerim" filtresi ----------

    /** Giriş yapılmamışsa filtre açılmaz ve false döner. */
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

    /** Filtre kapalıyken her paylaşım, açıkken yalnızca takip edilenlerinki gösterilir. */
    boolean gosterilsinMi(@NonNull AkisAdapter.Paylasim paylasim) {
        return !filtreAcik || takipEdilenler.contains(paylasim.yazarUid);
    }

    /** Filtre açıkken "Tümü" seçili görünmesin diye iki buton birlikte boyanır. */
    void filtreButonlariniBoya(@NonNull MaterialButton tumu, @NonNull MaterialButton takip) {
        boya(takip, filtreAcik);
        if (filtreAcik) boya(tumu, false);
    }

    private void boya(MaterialButton buton, boolean secili) {
        int siyah = Color.parseColor("#18181B");
        buton.setBackgroundTintList(ColorStateList.valueOf(secili ? siyah : Color.WHITE));
        buton.setTextColor(secili ? Color.WHITE : siyah);
        buton.setStrokeColor(ColorStateList.valueOf(Color.parseColor("#D4D4D8")));
        buton.setStrokeWidth(secili ? 0 : Math.round(buton.getResources().getDisplayMetrics().density));
    }

    // ---------- Paylaşım detayındaki "Takip Et" butonu ----------

    void detayButonunuBagla(@NonNull MaterialButton buton, @NonNull AkisAdapter.Paylasim paylasim) {
        String hedefUid = paylasim.yazarUid;
        if (TextUtils.isEmpty(hedefUid) || hedefUid.equals(aktifUid())) {
            buton.setVisibility(View.GONE);
            return;
        }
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
                butonMetni(buton, sonuc.isSuccessful() != ediyordum);
                if (!sonuc.isSuccessful()) mesaj(R.string.takip_hata);
            });
        });
    }

    private void butonMetni(MaterialButton buton, boolean takipEdiyorum) {
        buton.setText(takipEdiyorum ? R.string.takip_ediliyor : R.string.takip_et);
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
