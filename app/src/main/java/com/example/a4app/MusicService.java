package com.example.a4app;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Intent;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.util.Log;

import androidx.core.app.NotificationCompat;

public class MusicService extends Service {
    private static final String TAG = "MusicService";
    private static final String CHANNEL_ID = "TimerServiceChannel";
    
    private Handler handler;
    private Runnable timerRunnable;
    private int seconds = 0;  // Счетчик секунд
    private boolean isRunning = false;
    
    // Интерфейс для отправки данных в Activity
    public static TimerUpdateListener updateListener;
    
    public interface TimerUpdateListener {
        void onTimerUpdate(int seconds);
    }

    @Override
    public void onCreate() {
        super.onCreate();
        Log.d(TAG, "onCreate: Сервис создан");
        
        // Создаем канал уведомлений (для Android 8+)
        createNotificationChannel();
        
        // Создаем Handler для фонового потока
        handler = new Handler(Looper.getMainLooper());
        
        // Запускаем сервис в foreground режиме (чтобы система не убила его)
        startForeground(1, createNotification());
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        Log.d(TAG, "onStartCommand: Секундомер запущен");
        
        if (!isRunning) {
            startTimer();
        }
        
        return START_STICKY; // Сервис будет перезапущен, если система его убьет
    }
    
    private void startTimer() {
        isRunning = true;
        seconds = 0;
        
        timerRunnable = new Runnable() {
            @Override
            public void run() {
                if (isRunning) {
                    seconds++;
                    Log.d(TAG, "Секундомер: " + seconds + " сек");
                    
                    // Обновляем уведомление
                    updateNotification(seconds);
                    
                    // Отправляем обновление в Activity (если она активна)
                    if (updateListener != null) {
                        updateListener.onTimerUpdate(seconds);
                    }
                    
                    // Запускаем снова через 1 секунду
                    handler.postDelayed(this, 1000);
                }
            }
        };
        
        handler.post(timerRunnable);
    }
    
    private void updateNotification(int seconds) {
        NotificationManager manager = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        if (manager != null) {
            manager.notify(1, createNotification());
        }
    }
    
    private Notification createNotification() {
        // Форматируем время в ЧЧ:ММ:СС
        int hours = seconds / 3600;
        int minutes = (seconds % 3600) / 60;
        int secs = seconds % 60;
        String timeString = String.format("%02d:%02d:%02d", hours, minutes, secs);
        
        return new NotificationCompat.Builder(this, CHANNEL_ID)
                .setContentTitle("⏱ Секундомер")
                .setContentText("Прошло времени: " + timeString)
                .setSmallIcon(android.R.drawable.ic_media_play)
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .build();
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        Log.d(TAG, "onDestroy: Секундомер остановлен");
        isRunning = false;
        
        if (handler != null && timerRunnable != null) {
            handler.removeCallbacks(timerRunnable);
        }
        
        // Останавливаем foreground режим
        stopForeground(true);
    }
    
    @Override
    public IBinder onBind(Intent intent) {
        return null; // Сервис не поддерживает привязку
    }
    
    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    "Секундомер",
                    NotificationManager.IMPORTANCE_LOW
            );
            NotificationManager manager = getSystemService(NotificationManager.class);
            if (manager != null) {
                manager.createNotificationChannel(channel);
            }
        }
    }
}