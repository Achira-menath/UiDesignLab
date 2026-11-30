package com.example.uidesignlab;

import android.Manifest;
import android.app.AlarmManager;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.util.Log;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import java.text.DateFormat;
import java.util.Date;

public class AlarmActivity extends AppCompatActivity {

    private static final String TAG = "AlarmLab";

    public static final String CHANNEL_ID = "notify_001";

    private EditText editSeconds;
    private TextView txtAlarmStatus;

    private final ActivityResultLauncher<String>
            notificationPermissionLauncher =
            registerForActivityResult(
                    new ActivityResultContracts.RequestPermission(),
                    granted -> {

                        if (granted) {
                            scheduleAlarm();
                        } else {
                            txtAlarmStatus.setText(
                                    "Notification permission denied");
                        }
                    });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        setContentView(R.layout.activity_alarm);

        editSeconds = findViewById(R.id.editSeconds);
        txtAlarmStatus = findViewById(R.id.txtAlarmStatus);

        Button btnScheduleAlarm =
                findViewById(R.id.btnScheduleAlarm);

        Button btnCancelAlarm =
                findViewById(R.id.btnCancelAlarm);

        createNotificationChannel();

        btnScheduleAlarm.setOnClickListener(
                v -> scheduleAlarm());

        btnCancelAlarm.setOnClickListener(
                v -> cancelAlarm());
    }

    private void createNotificationChannel() {

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {

            NotificationChannel channel =
                    new NotificationChannel(
                            CHANNEL_ID,
                            getString(R.string.channel_name),
                            NotificationManager.IMPORTANCE_DEFAULT);

            channel.setDescription(
                    getString(R.string.channel_description));

            NotificationManager manager =
                    getSystemService(NotificationManager.class);

            manager.createNotificationChannel(channel);
        }
    }

    private PendingIntent buildPendingIntent() {

        Intent intent = new Intent(
                this, AlarmReceiver.class);

        return PendingIntent.getBroadcast(
                this,
                0,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT
                        | PendingIntent.FLAG_IMMUTABLE);
    }


    private void scheduleAlarm() {

        // Check notification permission
        if (Build.VERSION.SDK_INT >=
                Build.VERSION_CODES.TIRAMISU
                && ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {

            notificationPermissionLauncher.launch(
                    Manifest.permission.POST_NOTIFICATIONS);

            return;
        }

        // Read the seconds
        int seconds;

        try {
            seconds = Integer.parseInt(
                    editSeconds.getText().toString().trim());

        } catch (NumberFormatException e) {

            Toast.makeText(
                    this,
                    "Please enter valid seconds",
                    Toast.LENGTH_SHORT).show();

            return;
        }

        if (seconds <= 0) {
            Toast.makeText(
                    this,
                    "Enter a number greater than zero",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        // Get AlarmManager
        AlarmManager alarmManager =
                (AlarmManager) getSystemService(ALARM_SERVICE);

        // Calculate the alarm time
        long triggerTime =
                System.currentTimeMillis()
                        + seconds * 1000L;

        // Check exact alarm permission
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
                && !alarmManager.canScheduleExactAlarms()) {

            // Fallback: use an inexact alarm
            alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerTime,
                    buildPendingIntent());

            txtAlarmStatus.setText(
                    "Inexact alarm scheduled. It may be late.");

            Toast.makeText(
                    this,
                    "Inexact alarm scheduled",
                    Toast.LENGTH_SHORT).show();

            Log.d(TAG, "Inexact alarm scheduled");

            return;
        }

        // Exact alarm
        try {
            alarmManager.setExact(
                    AlarmManager.RTC_WAKEUP,
                    triggerTime,
                    buildPendingIntent());

        } catch (SecurityException e) {

            Log.e(TAG, "Exact alarm access missing", e);

            txtAlarmStatus.setText(
                    "Could not schedule exact alarm");

            return;
        }

        txtAlarmStatus.setText(
                "Exact alarm scheduled for "
                        + seconds + " seconds");

        Toast.makeText(
                this,
                "Alarm Scheduled for "
                        + seconds + " seconds!",
                Toast.LENGTH_SHORT).show();

        Log.d(TAG, "Exact alarm scheduled");
    }


    private void cancelAlarm() {

        AlarmManager alarmManager =
                (AlarmManager) getSystemService(
                        ALARM_SERVICE);

        alarmManager.cancel(buildPendingIntent());

        txtAlarmStatus.setText("Alarm cancelled");

        Toast.makeText(
                this,
                "Alarm cancelled",
                Toast.LENGTH_SHORT).show();

        Log.d(TAG, "Alarm cancelled");
    }
}
