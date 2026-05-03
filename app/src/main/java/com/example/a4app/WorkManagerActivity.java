package com.example.a4app;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.work.*;

import java.io.BufferedInputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.security.SecureRandom;
import java.security.cert.X509Certificate;
import javax.net.ssl.HttpsURLConnection;
import javax.net.ssl.SSLContext;
import javax.net.ssl.TrustManager;
import javax.net.ssl.X509TrustManager;

public class WorkManagerActivity extends AppCompatActivity {
    
    private TextView tvStatus;
    private ImageView ivImage;
    private ProgressBar progressBar;
    private StringBuilder statusLog;
    
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_workmanager);
        
        tvStatus = findViewById(R.id.tvStatus);
        ivImage = findViewById(R.id.ivImage);
        progressBar = findViewById(R.id.progressBar);
        statusLog = new StringBuilder();
        
        addStatus("Готов к работе...");
        
        findViewById(R.id.btnSequential).setOnClickListener(v -> runTasks("Последовательная"));
        findViewById(R.id.btnParallel).setOnClickListener(v -> runTasks("Параллельная"));
        findViewById(R.id.btnLoadImage).setOnClickListener(v -> loadImageViaWorker());
        
        View btnDog = findViewById(R.id.btnLoadDog);
        if (btnDog != null) {
            btnDog.setOnClickListener(v -> loadImageViaWorker());
        }
        
        // Настройка доверия всем сертификатам (ТОЛЬКО ДЛЯ УЧЕБНЫХ ЦЕЛЕЙ)
        handleSSL();
    }
    
    private void handleSSL() {
        try {
            TrustManager[] trustAllCerts = new TrustManager[]{
                new X509TrustManager() {
                    public X509Certificate[] getAcceptedIssuers() { return null; }
                    public void checkClientTrusted(X509Certificate[] certs, String authType) { }
                    public void checkServerTrusted(X509Certificate[] certs, String authType) { }
                }
            };
            SSLContext sc = SSLContext.getInstance("SSL");
            sc.init(null, trustAllCerts, new SecureRandom());
            HttpsURLConnection.setDefaultSSLSocketFactory(sc.getSocketFactory());
            HttpsURLConnection.setDefaultHostnameVerifier((hostname, session) -> true);
        } catch (Exception e) {
            Log.e("SSL", "Error setting up SSL", e);
        }
    }

    private void addStatus(String message) {
        statusLog.append(message).append("\n");
        tvStatus.setText(statusLog.toString());
        Log.d("WorkManagerActivity", message);
    }

    private void loadImageViaWorker() {
        addStatus("\n🖼️ ЗАПУСК ВОРКЕРА...");
        progressBar.setVisibility(View.VISIBLE);
        ivImage.setImageResource(android.R.drawable.ic_menu_gallery);

        OneTimeWorkRequest request = new OneTimeWorkRequest.Builder(ImageLoaderWorker.class).build();
        WorkManager.getInstance(this).enqueue(request);

        WorkManager.getInstance(this).getWorkInfoByIdLiveData(request.getId())
            .observe(this, workInfo -> {
                if (workInfo != null && workInfo.getState().isFinished()) {
                    if (workInfo.getState() == WorkInfo.State.SUCCEEDED) {
                        String imageUrl = workInfo.getOutputData().getString("image_url");
                        addStatus("✅ Ссылка получена: " + imageUrl);
                        downloadAndShowImage(imageUrl);
                    } else {
                        addStatus("❌ Ошибка воркера");
                        progressBar.setVisibility(View.GONE);
                    }
                }
            });
    }

    private void downloadAndShowImage(String urlString) {
        new Thread(() -> {
            HttpURLConnection connection = null;
            InputStream in = null;
            try {
                String currentUrl = urlString;
                int redirects = 0;
                while (redirects < 5) {
                    URL url = new URL(currentUrl);
                    connection = (HttpURLConnection) url.openConnection();
                    connection.setInstanceFollowRedirects(false);
                    connection.connect();
                    
                    int responseCode = connection.getResponseCode();
                    if (responseCode == HttpURLConnection.HTTP_MOVED_PERM || responseCode == HttpURLConnection.HTTP_MOVED_TEMP || responseCode == 307 || responseCode == 308) {
                        String location = connection.getHeaderField("Location");
                        if (location != null) {
                            currentUrl = location;
                            redirects++;
                            connection.disconnect();
                            continue;
                        }
                    }
                    
                    if (responseCode == HttpURLConnection.HTTP_OK) {
                        in = new BufferedInputStream(connection.getInputStream());
                        Bitmap bitmap = BitmapFactory.decodeStream(in);
                        
                        runOnUiThread(() -> {
                            progressBar.setVisibility(View.GONE);
                            if (bitmap != null) {
                                ivImage.setImageBitmap(bitmap);
                                addStatus("✨ ИЗОБРАЖЕНИЕ ЗАГРУЖЕНО!");
                            } else {
                                addStatus("❌ Ошибка: Не удалось создать Bitmap");
                            }
                        });
                        return;
                    } else {
                        final int code = responseCode;
                        runOnUiThread(() -> {
                            addStatus("❌ Ошибка: HTTP " + code);
                            progressBar.setVisibility(View.GONE);
                        });
                        return;
                    }
                }
                runOnUiThread(() -> {
                    addStatus("❌ Ошибка: Слишком много редиректов");
                    progressBar.setVisibility(View.GONE);
                });
            } catch (Exception e) {
                runOnUiThread(() -> {
                    addStatus("❌ Ошибка сети: " + e.getMessage());
                    progressBar.setVisibility(View.GONE);
                });
            } finally {
                try { if (in != null) in.close(); } catch (Exception ignored) {}
                if (connection != null) connection.disconnect();
            }
        }).start();
    }

    private void runTasks(String type) {
        addStatus("\n🔵 Запуск: " + type + " задача");
        OneTimeWorkRequest task = new OneTimeWorkRequest.Builder(MyWorker.class)
                .setInputData(new Data.Builder().putString("task_name", type).build())
                .build();
        WorkManager.getInstance(this).enqueue(task);
        
        WorkManager.getInstance(this).getWorkInfoByIdLiveData(task.getId())
            .observe(this, workInfo -> {
                if (workInfo != null && workInfo.getState().isFinished()) {
                    if (workInfo.getState() == WorkInfo.State.SUCCEEDED) {
                        addStatus("✅ " + type + " завершена успешно!");
                    } else {
                        addStatus("❌ " + type + " завершена с ошибкой");
                    }
                }
            });
    }
}
