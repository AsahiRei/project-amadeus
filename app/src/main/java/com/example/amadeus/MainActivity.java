package com.example.amadeus;

import android.annotation.SuppressLint;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import android.speech.tts.TextToSpeech;
import android.util.Log;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.ai.client.generativeai.GenerativeModel;
import com.google.ai.client.generativeai.java.GenerativeModelFutures;
import com.google.ai.client.generativeai.type.Content;
import com.google.ai.client.generativeai.type.GenerateContentResponse;
import com.google.common.util.concurrent.FutureCallback;
import com.google.common.util.concurrent.Futures;
import com.google.common.util.concurrent.MoreExecutors;
import com.google.mlkit.nl.translate.TranslateLanguage;
import com.google.mlkit.nl.translate.Translation;
import com.google.mlkit.nl.translate.Translator;
import com.google.mlkit.nl.translate.TranslatorOptions;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class MainActivity extends AppCompatActivity {
    private static final String TAG = "MainActivity";
    private static final int PERMISSION_REQUEST_CODE = 1;
    private static final String GEMINI_MODEL = "gemini-2.5-flash-lite";
    private static final String GEMINI_API_KEY = "AIzaSyCalsWq893zGL6Oi5L_uTcSsE6zJ8DKQGA";
    private static final long TYPEWRITER_DELAY_MS = 30;
    private static final Pattern MOOD_PATTERN = Pattern.compile(
            "MOOD:\\s*\\(?\\s*(happy|sad|angry|normal)\\s*\\)?",
            Pattern.CASE_INSENSITIVE
    );
    private static final Pattern RESPONSE_PATTERN = Pattern.compile(
            "RESPONSE:\\s*(.+)",
            Pattern.CASE_INSENSITIVE | Pattern.DOTALL
    );

    private ImageView imgMakise;
    private TextView txtResponse;
    private Button btnMic;
    private SpeechRecognizer speechRecognizer;
    private Intent speechIntent;
    private ModelManager modelManager;
    private TextToSpeech tts;
    private Translator translator;
    private GenerativeModelFutures geminiModel;
    private Handler mainHandler;
    private boolean isTtsReady = false;
    private boolean isTranslatorReady = false;

    @SuppressLint("ClickableViewAccessibility")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);

        setupWindowInsets();
        requestMicPermissionIfNeeded();
        initViews();
        initHandler();
        initTts();
        initTranslator();
        initGemini();
        initSpeechRecognizer();
        initModelManager();
        setupMicButton();
    }

    private void setupWindowInsets() {
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });
    }

    private void requestMicPermissionIfNeeded() {
        if (checkSelfPermission(android.Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{android.Manifest.permission.RECORD_AUDIO}, PERMISSION_REQUEST_CODE);
        }
    }

    private void initViews() {
        btnMic = findViewById(R.id.btnMic);
        txtResponse = findViewById(R.id.txtResponse);
        imgMakise = findViewById(R.id.imgMakise);
    }

    private void initHandler() {
        mainHandler = new Handler(Looper.getMainLooper());
    }

    private void initTts() {
        tts = new TextToSpeech(this, status -> {
            if (status == TextToSpeech.SUCCESS) {
                tts.setLanguage(Locale.JAPANESE);
                tts.setPitch(1.35f);
                tts.setSpeechRate(1.2f);
                isTtsReady = true;
            }
        });
    }

    private void initTranslator() {
        TranslatorOptions options = new TranslatorOptions.Builder()
                .setSourceLanguage(TranslateLanguage.ENGLISH)
                .setTargetLanguage(TranslateLanguage.JAPANESE)
                .build();
        translator = Translation.getClient(options);
        translator.downloadModelIfNeeded()
                .addOnSuccessListener(unused -> isTranslatorReady = true)
                .addOnFailureListener(e -> Log.e(TAG, "Translator download failed", e));
    }

    private void initGemini() {
        GenerativeModel model = new GenerativeModel(GEMINI_MODEL, GEMINI_API_KEY);
        geminiModel = GenerativeModelFutures.from(model);
    }

    private void initSpeechRecognizer() {
        speechRecognizer = SpeechRecognizer.createSpeechRecognizer(this);
        speechIntent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        speechIntent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        speechIntent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault());
        speechRecognizer.setRecognitionListener(new SpeechListener());
    }

    private void initModelManager() {
        try {
            modelManager = new ModelManager(this);
        } catch (IOException e) {
            Log.e(TAG, "Failed to initialize ModelManager", e);
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    private void setupMicButton() {
        btnMic.setOnTouchListener((v, event) -> {
            switch (event.getAction()) {
                case android.view.MotionEvent.ACTION_DOWN:
                    btnMic.setText("Listening...");
                    speechRecognizer.startListening(speechIntent);
                    return true;
                case android.view.MotionEvent.ACTION_UP:
                    btnMic.setText("Hold to Speak");
                    speechRecognizer.stopListening();
                    return true;
            }
            return false;
        });
    }

    private void processUserInput(String userInput) {
        String localResponse = modelManager.getResponse(userInput);
        String localMood = modelManager.getMood(userInput);

        String prompt = buildPrompt(userInput);
        Content content = new Content.Builder().addText(prompt).build();

        Futures.addCallback(
                geminiModel.generateContent(content),
                new GeminiCallback(localResponse, localMood),
                MoreExecutors.directExecutor()
        );
    }

    // KEY FIX: Tightened prompt so Gemini follows the format strictly
    private String buildPrompt(String userInput) {
        return "You are Kurisu Makise from Steins;Gate. Logical, concise, mildly tsundere.\n" +
                "If asked who made you, say: Arn Christian.\n" +
                "Reply under 12 words.\n" +
                "You MUST respond ONLY in this exact format with no extra text, no markdown, no explanation:\n" +
                "MOOD:happy RESPONSE:your reply here\n" +
                "MOOD must be exactly one of: happy, sad, angry, normal\n" +
                "User: " + userInput;
    }

    // Returns null if no match found (instead of fallback) so caller can detect failure
    private String extractMood(String text) {
        Matcher matcher = MOOD_PATTERN.matcher(text);
        if (matcher.find()) {
            return matcher.group(1).trim().toLowerCase();
        }
        return null;
    }

    private String extractResponse(String text) {
        Matcher matcher = RESPONSE_PATTERN.matcher(text);
        if (matcher.find()) {
            return matcher.group(1).trim();
        }
        return null;
    }

    private void respond(String response, String mood) {
        imgMakise.setImageResource(getMoodDrawable(mood));
        typeWriter(response);
        speakResponse(response);
    }

    private int getMoodDrawable(String mood) {
        if (mood == null) return R.drawable.normal;
        switch (mood.toLowerCase()) {
            case "happy":  return R.drawable.happy;
            case "sad":    return R.drawable.sad;
            case "angry":  return R.drawable.angry;
            default:       return R.drawable.normal;
        }
    }
    private void speakResponse(String response) {
        if (!isTtsReady) return;

        if (isTranslatorReady) {
            translator.translate(response)
                    .addOnSuccessListener(japaneseText -> tts.speak(japaneseText, TextToSpeech.QUEUE_FLUSH, null, null))
                    .addOnFailureListener(e -> tts.speak(response, TextToSpeech.QUEUE_FLUSH, null, null));
        } else {
            tts.speak(response, TextToSpeech.QUEUE_FLUSH, null, null);
        }
    }
    private void typeWriter(String text) {
        txtResponse.setText("");
        final int[] index = {0};
        Runnable runnable = new Runnable() {
            @Override
            public void run() {
                if (index[0] < text.length()) {
                    txtResponse.append(String.valueOf(text.charAt(index[0]++)));
                    mainHandler.postDelayed(this, TYPEWRITER_DELAY_MS);
                }
            }
        };
        mainHandler.post(runnable);
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == PERMISSION_REQUEST_CODE) {
            String message = (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED)
                    ? "Mic permission granted" : "Mic permission denied";
            Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (modelManager != null) modelManager.close();
        if (speechRecognizer != null) speechRecognizer.destroy();
        if (tts != null) {
            tts.stop();
            tts.shutdown();
        }
        if (translator != null) translator.close();
    }

    private class SpeechListener implements RecognitionListener {
        @Override
        public void onResults(Bundle results) {
            ArrayList<String> matches = results.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
            if (matches != null && !matches.isEmpty()) {
                processUserInput(matches.get(0));
            }
        }

        @Override public void onReadyForSpeech(Bundle params) {}
        @Override public void onBeginningOfSpeech() {}
        @Override public void onRmsChanged(float rmsdB) {}
        @Override public void onBufferReceived(byte[] buffer) {}
        @Override public void onEndOfSpeech() {}
        @Override public void onError(int error) { Log.e(TAG, "Speech Recognition Error: " + error); }
        @Override public void onPartialResults(Bundle partialResults) {}
        @Override public void onEvent(int eventType, Bundle params) {}
    }

    private class GeminiCallback implements FutureCallback<GenerateContentResponse> {
        private final String localResponse;
        private final String localMood;

        GeminiCallback(String localResponse, String localMood) {
            this.localResponse = localResponse;
            this.localMood = localMood;
        }

        @Override
        public void onSuccess(GenerateContentResponse result) {
            String geminiText = result.getText();
            Log.d(TAG, "Gemini raw output: " + geminiText);
            String mood = localMood;
            String response = localResponse;

            if (geminiText != null && !geminiText.trim().isEmpty()) {
                String extractedMood = extractMood(geminiText);
                String extractedResponse = extractResponse(geminiText);

                Log.d(TAG, "Extracted mood: " + extractedMood);
                Log.d(TAG, "Extracted response: " + extractedResponse);

                if (extractedMood != null) mood = extractedMood;
                if (extractedResponse != null) response = extractedResponse;
            }

            final String finalMood = mood;
            final String finalResponse = response;
            runOnUiThread(() -> respond(finalResponse, finalMood));
        }

        @Override
        public void onFailure(@NonNull Throwable t) {
            Log.e(TAG, "Gemini API call failed", t);
            runOnUiThread(() -> respond(localResponse, localMood));
        }
    }
}