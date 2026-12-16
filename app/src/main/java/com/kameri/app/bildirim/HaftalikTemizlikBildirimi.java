package com.kameri.app.bildirim;

import android.Manifest;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;

import androidx.annotation.NonNull;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;
import androidx.work.ExistingPeriodicWorkPolicy;
import androidx.work.PeriodicWorkRequest;
import androidx.work.WorkManager;

import com.kameri.app.R;
import com.kameri.app.ui.TemizlikActivity;

import java.util.concurrent.TimeUnit;

/**
 * T26 - Haftalık galeri temizliği hatırlatıcısı (Baran Alihan Değer).
 *
 * WorkManager haftada bir {@link TemizlikHatirlaticiWorker}'ı çalıştırır; o da bekleyen
 * temizlik önerilerini sayıp bildirim gösterir. Bildirime dokununca temizlik ekranı açılır.
 */
public final class HaftalikTemizlikBildirimi {

    private static final String IS_ADI = "haftalik_temizlik_hatirlatici";
    static final String KANAL_ID = "temizlik_hatirlatici";
    private static final int BILDIRIM_ID = 2601;

    private HaftalikTemizlikBildirimi() {
    }

    /**
     * Haftalık işi kurar. Zaten kuruluysa dokunmaz (KEEP), bu yüzden her açılışta
     * çağırmak güvenlidir ve sayaç sıfırlanmaz.
     */
    public static void planla(@NonNull Context context) {
        kanalOlustur(context);
        PeriodicWorkRequest is = new PeriodicWorkRequest.Builder(
                TemizlikHatirlaticiWorker.class, 7, TimeUnit.DAYS)
                // İlk bildirim uygulama ilk açıldıktan bir hafta sonra gelsin
                .setInitialDelay(7, TimeUnit.DAYS)
                .build();
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                IS_ADI, ExistingPeriodicWorkPolicy.KEEP, is);
    }

    /** Android 8+ bildirim kanalı ister; kullanıcı ayarlardan bu kanalı kapatabilir. */
    private static void kanalOlustur(@NonNull Context context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            return;
        }
        NotificationChannel kanal = new NotificationChannel(KANAL_ID,
                context.getString(R.string.bildirim_kanal_adi),
                NotificationManager.IMPORTANCE_DEFAULT);
        kanal.setDescription(context.getString(R.string.bildirim_kanal_aciklama));
        NotificationManager yonetici = context.getSystemService(NotificationManager.class);
        if (yonetici != null) {
            yonetici.createNotificationChannel(kanal);
        }
    }

    /** Bekleyen öneri sayısına göre metni seçip bildirimi gösterir. İzin yoksa sessizce geçer. */
    static void goster(@NonNull Context context, int bekleyenSayisi) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            return;
        }
        kanalOlustur(context);

        Intent ac = new Intent(context, TemizlikActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent dokununca = PendingIntent.getActivity(context, 0, ac,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        String metin = bekleyenSayisi > 0
                ? context.getResources().getQuantityString(
                        R.plurals.bildirim_bekleyen_oneri, bekleyenSayisi, bekleyenSayisi)
                : context.getString(R.string.bildirim_tarama_zamani);

        NotificationCompat.Builder bildirim = new NotificationCompat.Builder(context, KANAL_ID)
                .setSmallIcon(R.drawable.ic_bildirim_temizlik)
                .setContentTitle(context.getString(R.string.bildirim_baslik))
                .setContentText(metin)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(metin))
                .setContentIntent(dokununca)
                .setAutoCancel(true)
                .setPriority(NotificationCompat.PRIORITY_DEFAULT);

        NotificationManagerCompat.from(context).notify(BILDIRIM_ID, bildirim.build());
    }
}
