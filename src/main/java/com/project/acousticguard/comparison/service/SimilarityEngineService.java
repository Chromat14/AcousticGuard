package com.project.acousticguard.comparison.service;

import com.project.acousticguard.audio.dto.AudioFeatures;
import com.project.acousticguard.comparison.dto.ComparisonReport;
import com.project.acousticguard.comparison.dto.MatchedSegment;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

@Service
public class SimilarityEngineService {

    private static final int WINDOW_FRAMES = 215; // ~5 seconds at 43.06 fps
    private static final int STEP_FRAMES = 86;    // ~2 second slide

    public ComparisonReport compareTracks(AudioFeatures orig, AudioFeatures suspect) {
        List<Integer> origIntervals = toNoteIntervals(orig.midiNotes());
        List<Integer> suspectIntervals = toNoteIntervals(suspect.midiNotes());

        double yinMelodyScore = calculateDtwSimilarity(origIntervals, suspectIntervals);
        double chromaHarmonyScore = calculateChromaSimilarity(orig.avgChromaVector(), suspect.avgChromaVector());

        // Heuristic blend: 60% monophonic interval contour + 40% polyphonic chroma distribution
        double melodyScore = (yinMelodyScore * 0.6) + (chromaHarmonyScore * 0.4);

        List<MatchedSegment> sampledSegments = findSampledSegments(
                orig.mfccFrames(), suspect.mfccFrames());

        double overallTimbreScore = calculateGlobalTimbreSimilarity(
                orig.mfccFrames(), suspect.mfccFrames());

        double bpmDiff = Math.abs(orig.bpm() - suspect.bpm());
        String verdict = determineVerdict(melodyScore, overallTimbreScore, sampledSegments, bpmDiff);

        // Keep localized segment list concise when full-track acoustic match is already detected
        List<MatchedSegment> finalSegments = verdict.equals("HIGH_ACOUSTIC_SIMILARITY")
                ? List.of()
                : sampledSegments;

        return new ComparisonReport(
                null,
                round(melodyScore),
                round(overallTimbreScore),
                orig.bpm(),
                suspect.bpm(),
                orig.detectedKey(),
                suspect.detectedKey(),
                orig.noteNamesPreview(),
                suspect.noteNamesPreview(),
                verdict,
                "",
                finalSegments
        );
    }

    private List<Integer> toNoteIntervals(List<Integer> notes) {
        List<Integer> intervals = new ArrayList<>();
        for (int i = 1; i < notes.size(); i++) {
            intervals.add(notes.get(i) - notes.get(i - 1));
        }
        return intervals;
    }

    // Space-optimized O(m) Rolling-Row Dynamic Time Warping
    private double calculateDtwSimilarity(List<Integer> seq1, List<Integer> seq2) {
        if (seq1.isEmpty() || seq2.isEmpty()) return 0.0;
        int n = Math.min(seq1.size(), 500);
        int m = Math.min(seq2.size(), 500);

        double[] prev = new double[m + 1];
        double[] curr = new double[m + 1];
        Arrays.fill(prev, Double.POSITIVE_INFINITY);
        prev[0] = 0.0;

        for (int i = 1; i <= n; i++) {
            curr[0] = Double.POSITIVE_INFINITY;
            int val1 = seq1.get(i - 1);
            for (int j = 1; j <= m; j++) {
                double cost = Math.abs(val1 - seq2.get(j - 1));
                curr[j] = cost + Math.min(prev[j], Math.min(curr[j - 1], prev[j - 1]));
            }
            double[] temp = prev;
            prev = curr;
            curr = temp;
        }

        double normalizedDistance = prev[m] / (n + m);
        return Math.max(0.0, 100.0 - (normalizedDistance * 15.0));
    }

    private double calculateChromaSimilarity(double[] chromaA, double[] chromaB) {
        if (chromaA == null || chromaB == null || chromaA.length < 12 || chromaB.length < 12) return 0.0;
        double dot = 0.0, normA = 0.0, normB = 0.0;
        for (int i = 0; i < 12; i++) {
            dot += chromaA[i] * chromaB[i];
            normA += chromaA[i] * chromaA[i];
            normB += chromaB[i] * chromaB[i];
        }
        double sim = (normA == 0 || normB == 0) ? 0.0 : dot / (Math.sqrt(normA) * Math.sqrt(normB));
        return Math.max(0.0, sim * 100.0);
    }

    private List<MatchedSegment> findSampledSegments(List<float[]> origFrames, List<float[]> suspectFrames) {
        List<MatchedSegment> matches = new ArrayList<>();
        if (origFrames.size() < WINDOW_FRAMES || suspectFrames.size() < WINDOW_FRAMES) return matches;

        for (int sIdx = 0; sIdx <= suspectFrames.size() - WINDOW_FRAMES; sIdx += STEP_FRAMES) {
            float[] suspectChunkFeatures = extractWindowMfccStats(suspectFrames, sIdx, WINDOW_FRAMES);
            double bestSim = 0.0;
            int bestOrigIdx = -1;

            for (int oIdx = 0; oIdx <= origFrames.size() - WINDOW_FRAMES; oIdx += STEP_FRAMES) {
                float[] origChunkFeatures = extractWindowMfccStats(origFrames, oIdx, WINDOW_FRAMES);
                double sim = cosineSimilarity(origChunkFeatures, suspectChunkFeatures) * 100.0;
                if (sim > bestSim) {
                    bestSim = sim;
                    bestOrigIdx = oIdx;
                }
            }

            if (bestSim >= 98.5 && bestOrigIdx != -1) {
                double origStartSec = round(bestOrigIdx / 43.06);
                double suspectStartSec = round(sIdx / 43.06);
                matches.add(new MatchedSegment(
                        origStartSec, origStartSec + 5.0,
                        suspectStartSec, suspectStartSec + 5.0,
                        round(bestSim)
                ));
            }
        }
        return matches;
    }

    private double calculateGlobalTimbreSimilarity(List<float[]> orig, List<float[]> suspect) {
        if (orig.isEmpty() || suspect.isEmpty()) return 0.0;
        float[] statsOrig = extractWindowMfccStats(orig, 0, orig.size());
        float[] statsSuspect = extractWindowMfccStats(suspect, 0, suspect.size());
        return Math.max(0.0, cosineSimilarity(statsOrig, statsSuspect) * 100.0);
    }

    // 24-dim texture vector: [Mean of MFCC 1..12, StdDev of MFCC 1..12] (drops MFCC[0] loudness)
    private float[] extractWindowMfccStats(List<float[]> frames, int start, int length) {
        int bands = 12;
        float[] features = new float[bands * 2];

        for (int i = start; i < start + length; i++) {
            float[] frame = frames.get(i);
            for (int b = 0; b < bands; b++) {
                features[b] += frame[b + 1];
            }
        }
        for (int b = 0; b < bands; b++) {
            features[b] /= length;
        }

        for (int i = start; i < start + length; i++) {
            float[] frame = frames.get(i);
            for (int b = 0; b < bands; b++) {
                float diff = frame[b + 1] - features[b];
                features[bands + b] += diff * diff;
            }
        }
        for (int b = 0; b < bands; b++) {
            features[bands + b] = (float) Math.sqrt(features[bands + b] / length);
        }

        return features;
    }

    private double cosineSimilarity(float[] vecA, float[] vecB) {
        double dot = 0.0, normA = 0.0, normB = 0.0;
        for (int i = 0; i < vecA.length; i++) {
            dot += vecA[i] * vecB[i];
            normA += vecA[i] * vecA[i];
            normB += vecB[i] * vecB[i];
        }
        return (normA == 0 || normB == 0) ? 0.0 : dot / (Math.sqrt(normA) * Math.sqrt(normB));
    }

    private String determineVerdict(double melody, double timbre, List<MatchedSegment> samples, double bpmDiff) {
        if (melody >= 85.0 && timbre >= 85.0 && bpmDiff <= 2.0) {
            return "HIGH_ACOUSTIC_SIMILARITY";
        } else if (!samples.isEmpty()) {
            return "LOCALIZED_AUDIO_SIMILARITY";
        } else if (melody >= 80.0 && timbre < 45.0) {
            return "HIGH_MELODIC_SIMILARITY";
        } else if (timbre >= 55.0 && bpmDiff <= 5.0) {
            return "MODERATE_STYLISTIC_SIMILARITY";
        }
        return "NO_SIGNIFICANT_SIMILARITY";
    }

    private double round(double val) {
        return Math.round(val * 100.0) / 100.0;
    }
}
