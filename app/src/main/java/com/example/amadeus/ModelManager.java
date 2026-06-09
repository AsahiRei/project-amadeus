package com.example.amadeus;

import android.content.Context;

import org.tensorflow.lite.Interpreter;

import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ModelManager {
    Interpreter interpreter;
    List<IntentHelper.Intent> intents;
    Context context;

    public ModelManager(Context context) throws IOException {
        this.context = context;
        // Load model
        interpreter = new Interpreter(ModelHelper.loadModelFile(context, "chatbot_model.tflite"));
        // Load intents
        intents = IntentHelper.loadIntents(context, "intents.json");
    }

    public Map<String, Object> predictIntent(String inputText) {
        // Use the intent helper to find the best matching intent
        return IntentHelper.findBestMatchingIntent(inputText, intents);
    }

    public String getResponse(String inputText) {
        Map<String, Object> prediction = predictIntent(inputText);
        return (String) prediction.get("response");
    }

    public String getTag(String inputText) {
        Map<String, Object> prediction = predictIntent(inputText);
        return (String) prediction.get("tag");
    }

    public String getMood(String inputText) {
        Map<String, Object> prediction = predictIntent(inputText);
        return (String) prediction.get("mood");
    }

    public double getConfidence(String inputText) {
        Map<String, Object> prediction = predictIntent(inputText);
        //noinspection DataFlowIssue
        return (double) prediction.get("confidence");
    }

    public void close() {
        if (interpreter != null) {
            interpreter.close();
        }
    }
}
