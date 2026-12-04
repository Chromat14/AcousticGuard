package com.project.acousticguard.comparison.service;

import com.project.acousticguard.audio.dto.AudioFeatures;
import com.project.acousticguard.comparison.dto.ComparisonReport;
import com.project.acousticguard.comparison.dto.MatchedSegment;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
public class SimilarityEngineService {

    private static final int WINDOW_FRAMES = 215; // ~5 seconds
    private static final int STEP_FRAMES = 43;    // ~1 second slide

    public ComparisonReport compareTracks(AudioFeatures orig, AudioFeatures suspect) {
        List<Integer> origIntervals = toNoteIntervals(orig.midiNotes());
        List<Integer> suspectIntervals = toNoteIntervals(suspect.midiNotes());
        double melodyScore = calculateDtwSimilarity(origIntervals, suspectIntervals);

        List<MatchedSegment> sampledSegments = findSampledSegments(
                orig.mfccFrames(), suspect.mfccFrames());

        double overallTimbreScore = calculateGlobalTimbreSimilarity(
                orig.mfccFrames(), suspect.mfccFrames());

        double bpmDiff = Math.abs(orig.bpm() - suspect.bpm());
        String verdict = determineVerdict(melodyScore, overallTimbreScore, sampledSegments, bpmDiff);

        // Keep response clean when the entire track is already flagged as a direct copy
        List<MatchedSegment> finalSegments = verdict.equals("DIRECT_COPY")
                ? List.of()
                : sampledSegments;

        return new ComparisonReport(
                null,
                round(melodyScore),
                round(overallTimbreScore),
                orig.bpm(),
                suspect.bpm(),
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

    private double calculateDtwSimilarity(List<Integer> seq1, List<Integer> seq2) {
        if (seq1.isEmpty() || seq2.isEmpty()) return 0.0;
        int n = Math.min(seq1.size(), 500);
        int m = Math.min(seq2.size(), 500);

        double[][] dtw = new double[n + 1][m + 1];
        for (int i = 0; i <= n; i++) dtw[i][0] = Double.POSITIVE_INFINITY;
        for (int j = 0; j <= m; j++) dtw[0][j] = Double.POSITIVE_INFINITY;
        dtw[0][0] = 0;

        for (int i = 1; i <= n; i++) {
            for (int j = 1; j <= m; j++) {
                double cost = Math.abs(seq1.get(i - 1) - seq2.get(j - 1));
                dtw[i][j] = cost + Math.min(dtw[i - 1][j], Math.min(dtw[i][j - 1], dtw[i - 1][j - 1]));
            }
        }

        double normalizedDistance = dtw[n][m] / (n + m);
        return Math.max(0.0, 100.0 - (normalizedDistance * 15.0));
    }

    private List<MatchedSegment> findSampledSegments(List<float[]> origFrames, List<float[]> suspectFrames) {
        List<MatchedSegment> matches = new ArrayList<>();
        if (origFrames.size() < WINDOW_FRAMES || suspectFrames.size() < WINDOW_FRAMES) return matches;

        for (int sIdx = 0; sIdx <= suspectFrames.size() - WINDOW_FRAMES; sIdx += STEP_FRAMES) {
            float[] suspectChunkAvg = averageMfccWindow(suspectFrames, sIdx, WINDOW_FRAMES);

            for (int oIdx = 0; oIdx <= origFrames.size() - WINDOW_FRAMES; oIdx += STEP_FRAMES) {
                float[] origChunkAvg = averageMfccWindow(origFrames, oIdx, WINDOW_FRAMES);
                double sim = cosineSimilarity(origChunkAvg, suspectChunkAvg) * 100.0;

                // Tightened threshold (98.8%) so only genuinely identical audio slices trigger a match
                if (sim >= 98.8) {
                    double origStartSec = round(oIdx / 43.06);
                    double suspectStartSec = round(sIdx / 43.06);
                    matches.add(new MatchedSegment(
                            origStartSec, origStartSec + 5.0,
                            suspectStartSec, suspectStartSec + 5.0,
                            round(sim)
                    ));
                }
            }
        }
        return matches;
    }

    private double calculateGlobalTimbreSimilarity(List<float[]> orig, List<float[]> suspect) {
        if (orig.isEmpty() || suspect.isEmpty()) return 0.0;
        float[] avgOrig = averageMfccWindow(orig, 0, orig.size());
        float[] avgSuspect = averageMfccWindow(suspect, 0, suspect.size());
        return Math.max(0.0, cosineSimilarity(avgOrig, avgSuspect) * 100.0);
    }

    private float[] averageMfccWindow(List<float[]> frames, int start, int length) {
        int dims = frames.get(0).length;
        float[] avg = new float[dims];
        for (int i = start; i < start + length; i++) {
            float[] frame = frames.get(i);
            for (int d = 0; d < dims; d++) avg[d] += frame[d];
        }
        for (int d = 0; d < dims; d++) avg[d] /= length;
        return avg;
    }

    private double cosineSimilarity(float[] vecA, float[] vecB) {
        double dot = 0.0, normA = 0.0, normB = 0.0;
        for (int i = 0; i < vecA.length; i++) {
            dot += vecA[i] * vecB[i];
            normA += Math.pow(vecA[i], 2);
            normB += Math.pow(vecB[i], 2);
        }
        return (normA == 0 || normB == 0) ? 0.0 : dot / (Math.sqrt(normA) * Math.sqrt(normB));
    }

    private String determineVerdict(double melody, double timbre, List<MatchedSegment> samples, double bpmDiff) {
        if (melody >= 85.0 && timbre >= 85.0 && bpmDiff <= 2.0) {
            return "DIRECT_COPY";
        } else if (!samples.isEmpty()) {
            return "AUDIO_SAMPLED";
        } else if (melody >= 80.0 && timbre < 45.0) {
            return "MELODIC_PLAGIARISM";
        } else if (timbre >= 55.0 && bpmDiff <= 5.0) {
            return "STYLISTICALLY_SIMILAR";
        }
        return "ORIGINAL_UNRELATED";
    }

    private double round(double val) {
        return Math.round(val * 100.0) / 100.0;
    }
}
