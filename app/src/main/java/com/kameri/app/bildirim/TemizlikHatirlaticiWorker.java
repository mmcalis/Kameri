package com.kameri.app.bildirim;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import com.kameri.app.data.AppDatabase;

/**
 * T26 - Haftada bir arka planda çalışır (Baran Alihan Değer).
 * WorkManager bunu kendi arka plan thread'inde çağırdığı için Room'a doğrudan erişebiliriz.
 */
public class TemizlikHatirlaticiWorker extends Worker {

    public TemizlikHatirlaticiWorker(@NonNull Context context, @NonNull WorkerParameters parametreler) {
        super(context, parametreler);
    }

    @NonNull
    @Override
    public Result doWork() {
        Context context = getApplicationContext();
        int bekleyen = AppDatabase.getInstance(context)
                .temizlikOnerisiDao().bekleyenOnerileriGetir().size();
        HaftalikTemizlikBildirimi.goster(context, bekleyen);
        return Result.success();
    }
}
