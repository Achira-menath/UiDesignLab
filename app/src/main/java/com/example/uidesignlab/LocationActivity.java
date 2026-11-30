package com.example.uidesignlab;


import android.Manifest;
import android.annotation.SuppressLint;
import android.content.pm.PackageManager;
import android.location.Location;
import android.os.Bundle;
import android.os.Looper;
import android.util.Log;
import android.widget.Button;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationCallback;
import com.google.android.gms.location.LocationRequest;
import com.google.android.gms.location.LocationResult;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.Priority;
import com.google.android.gms.tasks.CancellationTokenSource;

import android.speech.tts.TextToSpeech;


import java.util.Locale;


public class LocationActivity extends AppCompatActivity
        implements TextToSpeech.OnInitListener {


    private static final String TAG = "LocationLab";

    private TextView txtLocation;

    private FusedLocationProviderClient fusedLocationClient;
    private LocationCallback locationCallback;

    private boolean pendingLiveUpdates = false;

    private TextToSpeech locationTts;
    private boolean ttsReady = false;


    private final ActivityResultLauncher<String[]>
            permissionLauncher =
            registerForActivityResult(
                    new ActivityResultContracts.RequestMultiplePermissions(),
                    result -> {

                        if (hasLocationPermission()) {

                            if (pendingLiveUpdates) {
                                startUpdates();
                            } else {
                                getLocation();
                            }

                        } else {
                            txtLocation.setText(
                                    "Location permission denied");
                        }
                    });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        setContentView(R.layout.activity_location);

        txtLocation = findViewById(R.id.txtLocation);

        Button btnGetLocation =
                findViewById(R.id.btnGetLocation);

        Button btnStartUpdates =
                findViewById(R.id.btnStartUpdates);

        Button btnStopUpdates =
                findViewById(R.id.btnStopUpdates);

        fusedLocationClient =
                LocationServices.getFusedLocationProviderClient(this);

        btnGetLocation.setOnClickListener(v -> {
            pendingLiveUpdates = false;
            checkPermissionAndRun();
        });

        btnStartUpdates.setOnClickListener(v -> {
            pendingLiveUpdates = true;
            checkPermissionAndRun();
        });

        btnStopUpdates.setOnClickListener(v -> {
            stopUpdates();
            txtLocation.setText("Location updates stopped");
        });

        locationTts = new TextToSpeech(this, this);

    }

    @Override
    public void onInit(int status) {

        if (status == TextToSpeech.SUCCESS
                && locationTts != null) {

            int result = locationTts.setLanguage(Locale.US);

            if (result != TextToSpeech.LANG_MISSING_DATA
                    && result != TextToSpeech.LANG_NOT_SUPPORTED) {

                ttsReady = true;
            }
        }
    }


    private boolean hasLocationPermission() {

        boolean fine = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED;

        boolean coarse = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_COARSE_LOCATION)
                == PackageManager.PERMISSION_GRANTED;

        return fine || coarse;
    }

    private void checkPermissionAndRun() {

        if (hasLocationPermission()) {

            if (pendingLiveUpdates) {
                startUpdates();
            } else {
                getLocation();
            }

        } else {

            txtLocation.setText(
                    "Please allow location permission");

            permissionLauncher.launch(new String[]{
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
            });
        }
    }

    @SuppressLint("MissingPermission")
    private void getLocation() {

        if (!hasLocationPermission()) return;

        txtLocation.setText("Getting location...");

        fusedLocationClient.getLastLocation()
                .addOnSuccessListener(this, location -> {


                    if (location != null) {
                        showLocation(location);
                        speakCoordinates(location);
                    } else {
                        requestFreshLocation();
                    }

                })
                .addOnFailureListener(this, e -> {
                    Log.e(TAG, "Location error", e);
                    txtLocation.setText(
                            "Could not get location");
                });
    }

    @SuppressLint("MissingPermission")
    private void requestFreshLocation() {

        if (!hasLocationPermission()) return;

        CancellationTokenSource tokenSource =
                new CancellationTokenSource();

        fusedLocationClient.getCurrentLocation(
                        Priority.PRIORITY_HIGH_ACCURACY,
                        tokenSource.getToken())
                .addOnSuccessListener(this, location -> {

                    if (location != null) {
                        showLocation(location);
                    } else {
                        txtLocation.setText(
                                "Location is not available");
                    }
                })
                .addOnFailureListener(this, e -> {
                    Log.e(TAG, "Fresh location error", e);
                    txtLocation.setText(
                            "Could not get fresh location");
                });
    }

    @SuppressLint("MissingPermission")
    private void startUpdates() {

        if (!hasLocationPermission()) return;

        if (locationCallback != null) {
            return;
        }

        txtLocation.setText(
                "Starting live location updates...");

        LocationRequest request =
                new LocationRequest.Builder(
                        Priority.PRIORITY_HIGH_ACCURACY,
                        5000)
                        .setMinUpdateIntervalMillis(2000)
                        .build();

        locationCallback = new LocationCallback() {

            @Override
            public void onLocationResult(LocationResult result) {

                Location location = result.getLastLocation();

                if (location != null) {
                    showLocation(location);
                }
            }
        };

        fusedLocationClient.requestLocationUpdates(
                        request,
                        locationCallback,
                        Looper.getMainLooper())
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Update error", e);
                    txtLocation.setText(
                            "Could not start location updates");
                    stopUpdates();
                });

        Log.d(TAG, "Location updates started");
    }

    private void stopUpdates() {

        if (locationCallback != null) {

            fusedLocationClient.removeLocationUpdates(
                    locationCallback);

            locationCallback = null;

            Log.d(TAG, "Location updates stopped");
        }
    }


    private void showLocation(Location location) {

        // Display current location
        String text = String.format(
                Locale.US,
                "Lat: %.5f\nLon: %.5f\nAccuracy: %.0f m",
                location.getLatitude(),
                location.getLongitude(),
                location.getAccuracy());

        // Create Colombo location
        Location colombo = new Location("manual");

        colombo.setLatitude(6.9271);
        colombo.setLongitude(79.8612);

        // Calculate distance
        float distanceMetres =
                location.distanceTo(colombo);

        float distanceKm = distanceMetres / 1000;

        // Display distance
        String distanceText = String.format(
                Locale.US,
                "\nDistance to Colombo: %.2f km",
                distanceKm);

        txtLocation.setText(text + distanceText);

        Log.d(TAG, text + distanceText);
    }


    private void speakCoordinates(Location location) {

        if (locationTts == null || !ttsReady) {
            return;
        }

        String message = String.format(
                Locale.US,
                "Latitude %.5f. Longitude %.5f.",
                location.getLatitude(),
                location.getLongitude());

        locationTts.speak(
                message,
                TextToSpeech.QUEUE_FLUSH,
                null,
                "location_001");
    }


    @Override
    protected void onStop() {
        stopUpdates();
        super.onStop();
    }

    @Override
    protected void onDestroy() {

        if (locationTts != null) {
            locationTts.stop();
            locationTts.shutdown();
        }

        super.onDestroy();
    }

}
