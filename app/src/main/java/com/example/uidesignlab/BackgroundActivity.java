package com.example.uidesignlab;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import android.content.Intent;


import java.lang.ref.WeakReference;


public class BackgroundActivity extends AppCompatActivity {

    private static final String TAG = "BackgroundLab";

    private final ExecutorService executor =
            Executors.newSingleThreadExecutor();

    private final Handler mainHandler =
            new Handler(Looper.getMainLooper());

    private TextView txtStatus;
    private ProgressBar progressBar;
    private Button btnStartHeavy;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_background);

        txtStatus = findViewById(R.id.txtStatus);
        progressBar = findViewById(R.id.progressBar);
        btnStartHeavy = findViewById(R.id.btnStartHeavy);

        Button btnFreezeUi =
                findViewById(R.id.btnFreezeUi);

        btnStartHeavy.setOnClickListener(
                v -> startHeavyTask());

        btnFreezeUi.setOnClickListener(
                v -> freezeTheUi());


        Button btnStartService =
                findViewById(R.id.btnStartService);


        btnStartService.setOnClickListener(v -> {

            Intent intent = new Intent(
                    BackgroundActivity.this,
                    DownloadService.class);

            intent.putExtra("fileName", "my_document.pdf");

            startService(intent);
        });


        Button btnStopService =
                findViewById(R.id.btnStopService);

        btnStopService.setOnClickListener(v -> {

            Intent intent = new Intent(
                    BackgroundActivity.this,
                    DownloadService.class);

            stopService(intent);

            txtStatus.setText("Stop Service requested");
        });



        Button btnStartLeaky =
                findViewById(R.id.btnStartLeaky);


        btnStartLeaky.setOnClickListener(
                v -> startSafeTask());



    }

    // BAD EXAMPLE: Work on the main thread
    private void freezeTheUi() {

        Log.d(TAG, "Freeze thread: " +
                Thread.currentThread().getName());

        txtStatus.setText("Freezing UI...");

        try {
            Thread.sleep(8000);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return;
        }

        txtStatus.setText(
                "Done (the screen was frozen)");
    }

    // GOOD EXAMPLE: Work on a background thread

    private void startHeavyTask() {

        btnStartHeavy.setEnabled(false);
        progressBar.setProgress(0);
        progressBar.setVisibility(View.VISIBLE);
        txtStatus.setText("Working...");

        executor.execute(() -> {

            Log.d(TAG, "Heavy task thread: " +
                    Thread.currentThread().getName());

            for (int i = 1; i <= 5; i++) {


                if (Thread.currentThread().isInterrupted()) {
                    return;
                }

                long result = calculatePrimeSum(400000);

                Log.d(TAG, "Prime number sum: " + result);


                final int step = i;

                mainHandler.post(() -> {

                    if (isDestroyed()) return;

                    progressBar.setProgress(step);
                    txtStatus.setText(
                            "Working... " + step + "/5");
                });
            }

            mainHandler.post(() -> {

                if (isDestroyed()) return;

                txtStatus.setText(
                        "Task Completed Successfully!");

                progressBar.setVisibility(View.GONE);
                btnStartHeavy.setEnabled(true);
            });
        });
    }


    private long calculatePrimeSum(int limit) {

        long sum = 0;

        for (int number = 2; number < limit; number++) {

            if (Thread.currentThread().isInterrupted()) {
                return sum;
            }

            boolean isPrime = true;

            for (int d = 2; d * d <= number; d++) {

                if (number % d == 0) {
                    isPrime = false;
                    break;
                }
            }

            if (isPrime) {
                sum += number;
            }
        }

        return sum;
    }




    private void startLeakyTask() {

        txtStatus.setText("Leaky task started");

        executor.execute(new Runnable() {

            @Override
            public void run() {

                for (int i = 1; i <= 120; i++) {

                    try {
                        Thread.sleep(1000);
                    } catch (InterruptedException e) {

                        Log.d(TAG,
                                "Leaky task was interrupted: stop");

                        Thread.currentThread().interrupt();
                        return;
                    }

                    if (i % 10 == 0) {

                        Log.d(TAG,
                                "Leaky task alive, activity id = "
                                        + System.identityHashCode(
                                        BackgroundActivity.this));
                    }
                }
            }
        });
    }

    private static class SafeTask implements Runnable {

        private final WeakReference<BackgroundActivity> activityRef;

        SafeTask(BackgroundActivity activity) {

            activityRef = new WeakReference<>(activity);
        }

        @Override
        public void run() {

            for (int i = 1; i <= 120; i++) {

                try {
                    Thread.sleep(1000);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    return;
                }

                BackgroundActivity activity =
                        activityRef.get();

                if (activity == null || activity.isDestroyed()) {

                    Log.d(TAG,
                            "Safe task: the screen is gone, stop work");

                    return;
                }

                if (i % 10 == 0) {

                    Log.d(TAG,
                            "Safe task alive, activity id = "
                                    + System.identityHashCode(activity));
                }
            }
        }
    }

    private void startSafeTask() {

        txtStatus.setText("Safe task started");

        executor.execute(new SafeTask(this));
    }




    @Override
    protected void onDestroy() {
        super.onDestroy();

        executor.shutdownNow();

        Log.d(TAG, "BackgroundActivity onDestroy");
    }
}