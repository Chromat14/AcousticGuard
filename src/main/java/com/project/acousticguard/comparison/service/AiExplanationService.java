package com.project.acousticguard.comparison.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.time.Duration;
import java.util.List;
import java.util.Map;

@Service
public class AiExplanationService {

    private final RestClient restClient;
    private final String apiKey;

    public AiExplanationService(@Value("${gemini.api.key:}") String apiKey) {
        this.apiKey = apiKey;

        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(Duration.ofSeconds(5));
        requestFactory.setReadTimeout(Duration.ofSeconds(12));

        this.restClient = RestClient.builder()
                .baseUrl("https://googleapis.com")
                .requestFactory(requestFactory)
                .build();
    }

    public String generateSummary(double melodyScore, double timbreScore,
                                  double origBpm, double suspectBpm,
                                  String verdict, int matchedSegmentsCount) {
        if (apiKey == null || apiKey.isBlank() || apiKey.equals("YOUR_GEMINI_API_KEY_HERE")) {
            return buildFallbackSummary(melodyScore, timbreScore, origBpm, suspectBpm, verdict);
        }

        String prompt = String.format(
                "You are an objective music information retrieval analyst. Summarize these computed acoustic similarity metrics " +
                        "in 2-3 clear, neutral sentences for a technical audio report. Explain what the numbers indicate about melody, " +
                        "timbre, and tempo, without making legal copyright or plagiarism rulings. " +
                        "Metrics: Classification=%s, Melody-Harmony Alignment=%.1f%%, Timbre Similarity (MFCC)=%.1f%%, " +
                        "Original BPM=%.0f, Suspect BPM=%.0f, Matched 5s Segments=%d.",
                verdict, melodyScore, timbreScore, origBpm, suspectBpm, matchedSegmentsCount
        );

        Map<String, Object> requestBody = Map.of(
                "contents", List.of(Map.of("parts", List.of(Map.of("text", prompt))))
        );

        try {
            Map<?, ?> response = restClient.post()
                    .uri("/v1beta/models/gemini-2.5-flash:generateContent")
                    .header("x-goog-api-key", apiKey)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(requestBody)
                    .retrieve()
                    .body(Map.class);

            if (response == null || !(response.get("candidates") instanceof List<?> candidates) || candidates.isEmpty()) {
                return buildFallbackSummary(melodyScore, timbreScore, origBpm, suspectBpm, verdict);
            }
            if (!(candidates.get(0) instanceof Map<?, ?> firstCandidate)
                    || !(firstCandidate.get("content") instanceof Map<?, ?> content)
                    || !(content.get("parts") instanceof List<?> parts)
                    || parts.isEmpty()
                    || !(parts.get(0) instanceof Map<?, ?> firstPart)
                    || firstPart.get("text") == null) {
                return buildFallbackSummary(melodyScore, timbreScore, origBpm, suspectBpm, verdict);
            }

            return firstPart.get("text").toString().trim();
        } catch (Exception e) {
            return buildFallbackSummary(melodyScore, timbreScore, origBpm, suspectBpm, verdict);
        }
    }

    private String buildFallbackSummary(double melody, double timbre, double origBpm, double suspectBpm, String verdict) {
        return String.format(
                "Acoustic analysis classified this pair as %s with %.1f%% melodic-harmonic alignment and %.1f%% timbral similarity (%.0f BPM vs %.0f BPM). Note: These heuristic measurements indicate acoustic similarity for technical review and do not constitute a legal determination.",
                verdict.replace("_", " "), melody, timbre, origBpm, suspectBpm
        );
    }
}
