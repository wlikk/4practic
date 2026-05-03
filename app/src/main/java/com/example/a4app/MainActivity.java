package com.example.a4app;

import android.Manifest;
import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.app.Dialog;
import android.app.TimePickerDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.Button;
import android.widget.DatePicker;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.TimePicker;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import java.util.Calendar;

public class MainActivity extends AppCompatActivity implements MusicService.TimerUpdateListener {

    private TextView tvDateResult, tvTimeResult, tvNameResult, tvServiceStatus;
    private TextView tvTimerValue;  // Для отображения времени секундомера
    private int year, month, day, hour, minute;
    private Handler uiHandler;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        
        // Запрашиваем разрешения для Android 13+
        requestPermissions();

        // Регистрируем слушатель для получения данных из сервиса
        MusicService.updateListener = this;

        // Инициализация текстовых полей
        tvDateResult = findViewById(R.id.tvDateResult);
        tvTimeResult = findViewById(R.id.tvTimeResult);
        tvNameResult = findViewById(R.id.tvNameResult);
        tvServiceStatus = findViewById(R.id.tvServiceStatus);
        tvTimerValue = findViewById(R.id.tvTimerValue); // Инициализируем новое поле

        // Получаем текущую дату и время
        Calendar calendar = Calendar.getInstance();
        year = calendar.get(Calendar.YEAR);
        month = calendar.get(Calendar.MONTH);
        day = calendar.get(Calendar.DAY_OF_MONTH);
        hour = calendar.get(Calendar.HOUR_OF_DAY);
        minute = calendar.get(Calendar.MINUTE);
        
        uiHandler = new Handler(Looper.getMainLooper());

        // ===== КНОПКИ ДЛЯ СЕРВИСА =====
        Button btnStartService = findViewById(R.id.btnStartService);
        Button btnStopService = findViewById(R.id.btnStopService);

        btnStartService.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(MainActivity.this, MusicService.class);
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    startForegroundService(intent);
                } else {
                    startService(intent);
                }
                tvServiceStatus.setText("Статус: ⏱ СЕКУНДОМЕР ЗАПУЩЕН");
                Toast.makeText(MainActivity.this, "Секундомер запущен! Смотрите в уведомлениях", Toast.LENGTH_SHORT).show();
            }
        });

        btnStopService.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(MainActivity.this, MusicService.class);
                stopService(intent);
                tvServiceStatus.setText("Статус: ⏱ СЕКУНДОМЕР ОСТАНОВЛЕН");
                if (tvTimerValue != null) {
                    tvTimerValue.setText("Время: 00:00:00");
                }
                Toast.makeText(MainActivity.this, "Секундомер остановлен!", Toast.LENGTH_SHORT).show();
            }
        });

        // ===== КНОПКИ ДЛЯ ДИАЛОГОВ =====
        Button btnAlertDialog = findViewById(R.id.btnAlertDialog);
        Button btnDatePickerDialog = findViewById(R.id.btnDatePickerDialog);
        Button btnTimePickerDialog = findViewById(R.id.btnTimePickerDialog);
        Button btnCustomDialog = findViewById(R.id.btnCustomDialog);

        btnAlertDialog.setOnClickListener(v -> showAlertDialog());
        btnDatePickerDialog.setOnClickListener(v -> showDatePickerDialog());
        btnTimePickerDialog.setOnClickListener(v -> showTimePickerDialog());
        btnCustomDialog.setOnClickListener(v -> showCustomDialog());

        // Кнопка перехода к WorkManagerActivity
        Button btnGoToWorkManager = findViewById(R.id.btnGoToWorkManager);
        btnGoToWorkManager.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(MainActivity.this, WorkManagerActivity.class);
                startActivity(intent);
            }
        });
    }

    private void requestPermissions() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.POST_NOTIFICATIONS}, 101);
            }
        }
    }
    
    // Получаем обновления из сервиса (каждую секунду)
    @Override
    public void onTimerUpdate(int seconds) {
        // Обновляем UI в главном потоке
        runOnUiThread(new Runnable() {
            @Override
            public void run() {
                if (tvTimerValue != null) {
                    int hours = seconds / 3600;
                    int minutes = (seconds % 3600) / 60;
                    int secs = seconds % 60;
                    String timeString = String.format("%02d:%02d:%02d", hours, minutes, secs);
                    tvTimerValue.setText("⏱ " + timeString);
                }
            }
        });
    }

    // ===== МЕТОДЫ ДЛЯ ДИАЛОГОВ =====

    private void showAlertDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(MainActivity.this);
        builder.setTitle("Подтверждение действия");
        builder.setMessage("Вы уверены, что хотите подтвердить это действие?");
        builder.setIcon(android.R.drawable.ic_dialog_alert);
        
        builder.setPositiveButton("Да", new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialog, int which) {
                Toast.makeText(MainActivity.this, "Вы нажали ДА!", Toast.LENGTH_SHORT).show();
                tvServiceStatus.setText("Статус: действие подтверждено");
            }
        });
        
        builder.setNegativeButton("Нет", new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialog, int which) {
                Toast.makeText(MainActivity.this, "Вы нажали НЕТ", Toast.LENGTH_SHORT).show();
                dialog.dismiss();
            }
        });
        
        builder.setNeutralButton("Отмена", new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialog, int which) {
                Toast.makeText(MainActivity.this, "Действие отменено", Toast.LENGTH_SHORT).show();
            }
        });
        
        AlertDialog dialog = builder.create();
        dialog.show();
    }

    private void showDatePickerDialog() {
        DatePickerDialog datePickerDialog = new DatePickerDialog(
                MainActivity.this,
                new DatePickerDialog.OnDateSetListener() {
                    @Override
                    public void onDateSet(DatePicker view, int selectedYear, int selectedMonth, int selectedDay) {
                        year = selectedYear;
                        month = selectedMonth;
                        day = selectedDay;
                        String dateString = day + "." + (month + 1) + "." + year;
                        tvDateResult.setText("Дата: " + dateString);
                        Toast.makeText(MainActivity.this, "Выбрана дата: " + dateString, Toast.LENGTH_SHORT).show();
                    }
                },
                year, month, day
        );
        datePickerDialog.show();
    }

    private void showTimePickerDialog() {
        TimePickerDialog timePickerDialog = new TimePickerDialog(
                MainActivity.this,
                new TimePickerDialog.OnTimeSetListener() {
                    @Override
                    public void onTimeSet(TimePicker view, int selectedHour, int selectedMinute) {
                        hour = selectedHour;
                        minute = selectedMinute;
                        String timeString = String.format("%02d:%02d", hour, minute);
                        tvTimeResult.setText("Время: " + timeString);
                        Toast.makeText(MainActivity.this, "Выбрано время: " + timeString, Toast.LENGTH_SHORT).show();
                    }
                },
                hour, minute, true
        );
        timePickerDialog.show();
    }

    private void showCustomDialog() {
        Dialog dialog = new Dialog(MainActivity.this);
        dialog.setContentView(R.layout.custom_dialog);
        
        EditText etName = dialog.findViewById(R.id.etName);
        Button btnSave = dialog.findViewById(R.id.btnSave);
        Button btnCancel = dialog.findViewById(R.id.btnCancel);
        
        btnSave.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String name = etName.getText().toString().trim();
                if (!name.isEmpty()) {
                    tvNameResult.setText("Имя: " + name);
                    Toast.makeText(MainActivity.this, "Имя сохранено: " + name, Toast.LENGTH_SHORT).show();
                    dialog.dismiss();
                } else {
                    Toast.makeText(MainActivity.this, "Пожалуйста, введите имя!", Toast.LENGTH_SHORT).show();
                }
            }
        });
        
        btnCancel.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                dialog.dismiss();
            }
        });
        
        dialog.show();
    }
    
    @Override
    protected void onDestroy() {
        super.onDestroy();
        // Отключаем слушатель при закрытии Activity
        MusicService.updateListener = null;
    }
}