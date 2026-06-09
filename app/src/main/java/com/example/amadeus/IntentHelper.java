package com.example.amadeus;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class IntentHelper {

    public static class Intent {
        public String tag;
        public String mood;
        public List<String> patterns;
        public List<String> responses;

        public Intent(String tag, String mood, List<String> patterns, List<String> responses) {
            this.tag = tag;
            this.mood = mood;
            this.patterns = patterns;
            this.responses = responses;
        }
    }

    public static List<Intent> loadIntents(Context context, String fileName) throws IOException {
        List<Intent> intents = new ArrayList<>();
        BufferedReader reader = new BufferedReader(
                new InputStreamReader(context.getAssets().open(fileName)));

        StringBuilder sb = new StringBuilder();
        String line;
        while ((line = reader.readLine()) != null) {
            sb.append(line);
        }
        reader.close();

        try {
            JSONObject jsonObject = new JSONObject(sb.toString());
            JSONArray intentsArray = jsonObject.getJSONArray("intents");

            for (int i = 0; i < intentsArray.length(); i++) {
                JSONObject intentObj = intentsArray.getJSONObject(i);
                String tag = intentObj.getString("tag");
                String mood = intentObj.getString("mood");

                List<String> patterns = new ArrayList<>();
                JSONArray patternsArray = intentObj.getJSONArray("patterns");
                for (int j = 0; j < patternsArray.length(); j++) {
                    patterns.add(patternsArray.getString(j));
                }

                List<String> responses = new ArrayList<>();
                JSONArray responsesArray = intentObj.getJSONArray("responses");
                for (int j = 0; j < responsesArray.length(); j++) {
                    responses.add(responsesArray.getString(j));
                }

                intents.add(new Intent(tag, mood, patterns, responses));
            }
        } catch (Exception e) {
            e.printStackTrace();
        }

        return intents;
    }

    public static Map<String, Object> findBestMatchingIntent(String input, List<Intent> intents) {
        Map<String, Object> result = new HashMap<>();
        String bestTag = null;
        double bestScore = 0;
        String bestResponse = null;

        String inputLower = input.toLowerCase().trim();

        String bestMood = null;
        for (Intent intent : intents) {
            for (String pattern : intent.patterns) {
                double score = calculateSimilarity(inputLower, pattern.toLowerCase());
                if (score > bestScore) {
                    bestScore = score;
                    bestTag = intent.tag;
                    bestMood = intent.mood;
                    bestResponse = intent.responses.get((int) (Math.random() * intent.responses.size()));
                }
            }
        }

        result.put("tag", bestTag);
        result.put("mood", bestMood);
        result.put("response", bestResponse);
        result.put("confidence", bestScore);

        return result;
    }

    private static double calculateSimilarity(String s1, String s2) {
        String longer = s1.length() > s2.length() ? s1 : s2;
        String shorter = s1.length() > s2.length() ? s2 : s1;

        if (longer.length() == 0) {
            return 1.0;
        }

        int editDistance = computeLevenshteinDistance(longer, shorter);
        return (longer.length() - editDistance) / (double) longer.length();
    }

    private static int computeLevenshteinDistance(String s1, String s2) {
        int[][] distances = new int[s1.length() + 1][s2.length() + 1];

        for (int i = 0; i <= s1.length(); i++) {
            distances[i][0] = i;
        }
        for (int j = 0; j <= s2.length(); j++) {
            distances[0][j] = j;
        }

        for (int i = 1; i <= s1.length(); i++) {
            for (int j = 1; j <= s2.length(); j++) {
                int cost = s1.charAt(i - 1) == s2.charAt(j - 1) ? 0 : 1;
                distances[i][j] = Math.min(Math.min(
                        distances[i - 1][j] + 1,
                        distances[i][j - 1] + 1),
                        distances[i - 1][j - 1] + cost);
            }
        }

        return distances[s1.length()][s2.length()];
    }
}
