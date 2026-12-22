package com.kameri.app.util;

import androidx.annotation.NonNull;

import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;
import com.google.firebase.firestore.AggregateQuerySnapshot;
import com.google.firebase.firestore.AggregateSource;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.WriteBatch;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Takip sistemi (Firestore).
 * users/{ben}/following/{hedef} ve users/{hedef}/followers/{ben} belgeleri
 * tek bir WriteBatch ile birlikte yazılır/silinir. Sayaç alanı tutulmaz;
 * sayılar alt koleksiyonlardan count() ile hesaplanır.
 */
public final class TakipServisi {

    /** Profil ekranındaki "takipçi · takip" sayıları için. */
    public interface SayiDinleyici {
        void sayilarGeldi(long takipci, long takipEdilen);
    }

    private TakipServisi() {}

    /** Ben → hedef takibini başlatır. */
    public static Task<Void> takipEt(@NonNull String benimUid, @NonNull String hedefUid) {
        FirebaseFirestore db = FirebaseFirestore.getInstance();
        Map<String, Object> veri = new HashMap<>();
        veri.put("tarih", System.currentTimeMillis());

        WriteBatch batch = db.batch();
        batch.set(takipEdilenRef(db, benimUid, hedefUid), veri);
        batch.set(takipciRef(db, benimUid, hedefUid), veri);
        return batch.commit();
    }

    /** Ben → hedef takibini bırakır. */
    public static Task<Void> takibiBirak(@NonNull String benimUid, @NonNull String hedefUid) {
        FirebaseFirestore db = FirebaseFirestore.getInstance();
        WriteBatch batch = db.batch();
        batch.delete(takipEdilenRef(db, benimUid, hedefUid));
        batch.delete(takipciRef(db, benimUid, hedefUid));
        return batch.commit();
    }

    /** Kullanıcının takipçi ve takip ettiği kişi sayısını sunucudan sayar. */
    public static void sayilariGetir(@NonNull String uid, @NonNull SayiDinleyici dinleyici) {
        FirebaseFirestore db = FirebaseFirestore.getInstance();
        Task<AggregateQuerySnapshot> takipci = db.collection("users").document(uid)
                .collection("followers").count().get(AggregateSource.SERVER);
        Task<AggregateQuerySnapshot> takipEdilen = db.collection("users").document(uid)
                .collection("following").count().get(AggregateSource.SERVER);

        Tasks.whenAllSuccess(takipci, takipEdilen).addOnSuccessListener(sonuclar -> {
            List<Object> liste = sonuclar;
            long a = ((AggregateQuerySnapshot) liste.get(0)).getCount();
            long b = ((AggregateQuerySnapshot) liste.get(1)).getCount();
            dinleyici.sayilarGeldi(a, b);
        });
    }

    // users/{ben}/following/{hedef}
    private static DocumentReference takipEdilenRef(FirebaseFirestore db, String ben, String hedef) {
        return db.collection("users").document(ben).collection("following").document(hedef);
    }

    // users/{hedef}/followers/{ben}
    private static DocumentReference takipciRef(FirebaseFirestore db, String ben, String hedef) {
        return db.collection("users").document(hedef).collection("followers").document(ben);
    }
}
