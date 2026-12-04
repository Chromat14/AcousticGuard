package com.project.acousticguard.comparison.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Map;

@Service
public class AiExplanationService {

    private final RestClient restClient;
    private final String apiKey;

    public AiExplanationService(@Value("${gemini.api.key:}") String apiKey) {
        this.apiKey = apiKey;
        this.restClient = RestClient.create("https://googleapis.com");
    }

    public String generateSummary(double melodyScore, double timbreScore,
                                  double origBpm, double suspectBpm,
                                  String verdict, int matchedSegmentsCount) {
        if (apiKey == null || apiKey.isBlank() || apiKey.equals("YOUR_GEMINI_API_KEY_HERE")) {
            return buildFallbackSummary(melodyScore, timbreScore, origBpm, suspectBpm, verdict);
        }

        String prompt = String.format(
                "You are a forensic musicologist. Summarize this audio comparison in 2-3 clear, objective sentences for a copyright report. " +
                        "Metrics: Verdict=%s, Melody Similarity (DTW)=%.1f%%, Timbre Similarity (MFCC)=%.1f%%, Original BPM=%.0f, Suspect BPM=%.0f, Matched 5s Segments=%d.",
                verdict, melodyScore, timbreScore, origBpm, suspectBpm, matchedSegmentsCount
        );

        Map<String, Object> requestBody = Map.of(
                "contents", List.of(Map.of("parts", List.of(Map.of("text", prompt))))
        );

        try {
            Map<?, ?> response = restClient.post()
                    .uri("/v1beta/models/gemini-2.5-flash:generateContent?key=" + apiKey)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(requestBody)
                    .retrieve()
                    .body(Map.class);

            List<?> candidates = (List<?>) response.get("candidates");
            Map<?, ?> firstCandidate = (Map<?, ?>) candidates.get(0);
            Map<?, ?> content = (Map<?, ?>) firstCandidate.get("content");
            List<?> parts = (List<?>) content.get("parts");
            Map<?, ?> firstPart = (Map<?, ?>) parts.get(0);
            return firstPart.get("text").toString().trim();
        } catch (Exception e) {
            return buildFallbackSummary(melodyScore, timbreScore, origBpm, suspectBpm, verdict);
        }
    }

    private String buildFallbackSummary(double melody, double timbre, double origBpm, double suspectBpm, String verdict) {
        return String.format(
                "Acoustic analysis classified this pair as %s with %.1f%% melodic alignment and %.1f%% timbral similarity (%.0f BPM vs %.0f BPM).",
                verdict.replace("_", " "), melody, timbre, origBpm, suspectBpm
        );
    }
}
