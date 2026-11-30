package com.example.uidesignlab;

import android.os.Bundle;
import android.speech.tts.TextToSpeech;
import android.speech.tts.UtteranceProgressListener;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import java.util.Locale;

public class TtsActivity extends AppCompatActivity
        implements TextToSpeech.OnInitListener {

    private TextToSpeech tts;

    private EditText editSpeech;
    private TextView txtTtsStatus;
    private Button btnSpeak;
    private Button btnStopSpeaking;

    private boolean ttsReady = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        setContentView(R.layout.activity_tts);

        editSpeech = findViewById(R.id.editSpeech);
        txtTtsStatus = findViewById(R.id.txtTtsStatus);

        btnSpeak = findViewById(R.id.btnSpeak);
        btnStopSpeaking =
                findViewById(R.id.btnStopSpeaking);

        btnSpeak.setEnabled(false);

        btnSpeak.setOnClickListener(v -> speak());

        btnStopSpeaking.setOnClickListener(v -> {

            if (tts != null) {
                tts.stop();
                txtTtsStatus.setText("Stopped");
            }
        });

        tts = new TextToSpeech(this, this);
    }

    @Override
    public void onInit(int status) {

        if (status != TextToSpeech.SUCCESS) {

            tts.setSpeechRate(0.8f);
            tts.setPitch(1.2f);

            runOnUiThread(() ->
                    txtTtsStatus.setText(
                            "Text-to-Speech could not start"));

            return;
        }


        Locale sinhala = new Locale("si", "LK");

        int available = tts.isLanguageAvailable(sinhala);

        if (available == TextToSpeech.LANG_MISSING_DATA
                || available == TextToSpeech.LANG_NOT_SUPPORTED) {

            txtTtsStatus.setText(
                    "Sinhala voice is not available");

            return;
        }

        int result = tts.setLanguage(sinhala);


        if (result == TextToSpeech.LANG_MISSING_DATA
                || result == TextToSpeech.LANG_NOT_SUPPORTED) {

            runOnUiThread(() ->
                    txtTtsStatus.setText(
                            "Language not available"));

            return;
        }

        tts.setOnUtteranceProgressListener(
                new UtteranceProgressListener() {

                    @Override
                    public void onStart(String utteranceId) {

                        runOnUiThread(() ->
                                txtTtsStatus.setText(
                                        "Speaking..."));
                    }

                    @Override
                    public void onDone(String utteranceId) {

                        runOnUiThread(() ->
                                txtTtsStatus.setText("Done"));
                    }

                    @Override
                    public void onError(String utteranceId) {

                        runOnUiThread(() ->
                                txtTtsStatus.setText(
                                        "Speech error"));
                    }
                });

        ttsReady = true;

        runOnUiThread(() -> {
            btnSpeak.setEnabled(true);
            txtTtsStatus.setText("Ready");
        });
    }

    private void speak() {

        if (!ttsReady || tts == null) {
            return;
        }

        String message =
                editSpeech.getText().toString().trim();

        if (message.isEmpty()) {

            Toast.makeText(this,
                    "Please enter some text",
                    Toast.LENGTH_SHORT).show();

            return;
        }

        tts.speak(
                message,
                TextToSpeech.QUEUE_FLUSH,
                null,
                "speech_001");
    }

    @Override
    protected void onDestroy() {

        if (tts != null) {
            tts.stop();
            tts.shutdown();
        }

        super.onDestroy();
    }
}
