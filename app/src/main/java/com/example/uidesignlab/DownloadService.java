package com.example.uidesignlab;

import android.app.Service;
import android.content.Intent;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.util.Log;
import android.widget.Toast;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class DownloadService extends Service {

    private static final String TAG = "BackgroundLab";

    private final ExecutorService executor =
            Executors.newSingleThreadExecutor();

    private final Handler mainHandler =
            new Handler(Looper.getMainLooper());

    private volatile boolean running = true;

    @Override
    public void onCreate() {
        super.onCreate();

        Log.d(TAG, "DownloadService onCreate");
    }

    @Override
    public int onStartCommand(
            Intent intent, int flags, int startId) {

        String fileName = null;

        if (intent != null) {
            fileName = intent.getStringExtra("fileName");
        }

        Log.d(TAG, "File name received: " + fileName);


        Log.d(TAG,
                "DownloadService onStartCommand, startId = "
                        + startId);

        Toast.makeText(this,
                "Download started",
                Toast.LENGTH_SHORT).show();

        executor.execute(() -> {

            for (int i = 1; i <= 5; i++) {

                if (!running) {
                    return;
                }

                try {
                    Thread.sleep(1000);
                } catch (InterruptedException e) {

                    Thread.currentThread().interrupt();

                    Log.d(TAG,
                            "Download task interrupted");

                    return;
                }

                if (!running) {
                    return;
                }

                int progress = i * 20;

                Log.d(TAG, "Download progress: "
                        + progress + "%");
            }

            mainHandler.post(() -> {

                if (!running) return;

                Toast.makeText(
                        getApplicationContext(),
                        "Download finished",
                        Toast.LENGTH_SHORT).show();

                stopSelf(startId);
            });
        });

        return START_NOT_STICKY;
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override
    public void onDestroy() {

        running = false;

        executor.shutdownNow();

        Log.d(TAG, "DownloadService onDestroy");

        super.onDestroy();
    }
}

