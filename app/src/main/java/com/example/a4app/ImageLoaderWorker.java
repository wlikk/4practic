package com.example.a4app;

import android.content.Context;
import androidx.annotation.NonNull;
import androidx.work.Data;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

public class ImageLoaderWorker extends Worker {
    public ImageLoaderWorker(@NonNull Context context, @NonNull WorkerParameters workerParams) {
        super(context, workerParams);
    }

    @NonNull
    @Override
    public Result doWork() {
        // Используем HTTP версию picsum.photos, чтобы избежать проблем с SSL сертификатами
        // на старых устройствах/эмуляторах (Trust anchor not found).
        String imageUrl = "http://picsum.photos/id/237/600/600";
        
        Data outputData = new Data.Builder()
                .putString("image_url", imageUrl)
                .build();
        return Result.success(outputData);
    }
}
