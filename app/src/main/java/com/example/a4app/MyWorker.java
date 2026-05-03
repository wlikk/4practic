package com.example.a4app;

import android.content.Context;
import android.util.Log;
import androidx.annotation.NonNull;
import androidx.work.Data;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

public class MyWorker extends Worker {
    private static final String TAG = "MyWorker";
    
    public MyWorker(@NonNull Context context, @NonNull WorkerParameters workerParams) {
        super(context, workerParams);
    }
    
    @NonNull
    @Override
    public Result doWork() {
        // Получаем входные данные (имя задачи)
        String taskName = getInputData().getString("task_name");
        if (taskName == null) taskName = "Unknown";
        
        // Логируем начало
        Log.d(TAG, "🔵 " + taskName + ": НАЧАЛО работы в потоке " + Thread.currentThread().getName());
        
        try {
            // Имитируем долгую работу (2 секунды)
            for (int i = 1; i <= 4; i++) {
                Thread.sleep(500);
                Log.d(TAG, "⏳ " + taskName + ": выполняется... " + (i * 25) + "%");
            }
        } catch (InterruptedException e) {
            e.printStackTrace();
            Log.e(TAG, "🔴 " + taskName + ": ПРЕРВАНА");
            return Result.failure();
        }
        
        Log.d(TAG, "🟢 " + taskName + ": ЗАВЕРШЕНА успешно!");
        
        // Возвращаем результат
        Data outputData = new Data.Builder()
                .putString("result", taskName + " выполнена успешно!")
                .putString("task_name", taskName)
                .build();
        
        return Result.success(outputData);
    }
}
