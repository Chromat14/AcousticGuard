package com.project.acousticguard.catalog.service;

import com.project.acousticguard.audio.dto.AudioFeatures;
import com.project.acousticguard.audio.service.AudioPreprocessingService;
import com.project.acousticguard.audio.service.FeatureExtractionService;
import com.project.acousticguard.catalog.dto.CatalogMatchDto;
import com.project.acousticguard.catalog.entity.ProtectedTrack;
import com.project.acousticguard.catalog.repository.ProtectedTrackRepository;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class CatalogService {

    private final AudioPreprocessingService preprocessingService;
    private final FeatureExtractionService extractionService;
    private final ProtectedTrackRepository trackRepository;

    public CatalogService(AudioPreprocessingService preprocessingService,
                          FeatureExtractionService extractionService,
                          ProtectedTrackRepository trackRepository) {
        this.preprocessingService = preprocessingService;
        this.extractionService = extractionService;
        this.trackRepository = trackRepository;
    }

    // 1. Register an original copyrighted track into the database
    public ProtectedTrack registerTrack(String title, String artistName, MultipartFile audioFile) throws Exception {
        File wav = null;
        try {
            wav = preprocessingService.convertToStandardWav(audioFile);
            AudioFeatures features = extractionService.extractFeatures(wav);

            String serializedNotes = features.midiNotes().stream()
                    .limit(600)
                    .map(String::valueOf)
                    .collect(Collectors.joining(","));

            float[] avgMfcc = computeAverageMfcc(features.mfccFrames());
            String serializedMfcc = serializeFloatArray(avgMfcc);

            ProtectedTrack track = new ProtectedTrack(
                    title,
                    artistName,
                    audioFile.getOriginalFilename(),
                    features.bpm(),
                    serializedNotes,
                    serializedMfcc
            );
            return trackRepository.save(track);
        } finally {
            if (wav != null) wav.delete();
        }
    }

    // 2. Scan 1 suspect track against ALL registered catalog tracks
    public List<CatalogMatchDto> scanAgainstCatalog(MultipartFile suspectFile) throws Exception {
        List<ProtectedTrack> allTracks = trackRepository.findAll();
        if (allTracks.isEmpty()) return List.of();

        File wav = null;
        try {
            wav = preprocessingService.convertToStandardWav(suspectFile);
            AudioFeatures suspectFeatures = extractionService.extractFeatures(wav);

            List<Integer> suspectIntervals = toIntervals(suspectFeatures.midiNotes());
            float[] suspectAvgMfcc = computeAverageMfcc(suspectFeatures.mfccFrames());

            List<CatalogMatchDto> results = new ArrayList<>();

            for (ProtectedTrack ref : allTracks) {
                List<Integer> refNotes = deserializeIntList(ref.getSerializedMidiNotes());
                List<Integer> refIntervals = toIntervals(refNotes);
                float[] refAvgMfcc = deserializeFloatArray(ref.getSerializedAvgMfcc());

                double melodySim = calculateDtwSimilarity(refIntervals, suspectIntervals);
                double timbreSim = Math.max(0.0, cosineSimilarity(refAvgMfcc, suspectAvgMfcc) * 100.0);
                double riskScore = round((melodySim * 0.6) + (timbreSim * 0.4));

                String verdict = classifyCatalogMatch(melodySim, timbreSim);

                results.add(new CatalogMatchDto(
                        ref.getId(),
                        ref.getTitle(),
                        ref.getArtistName(),
                        round(melodySim),
                        round(timbreSim),
                        riskScore,
                        verdict
                ));
            }

            // Rank highest risk matches first and return Top 5
            return results.stream()
                    .sorted(Comparator.comparingDouble(CatalogMatchDto::overallRiskScore).reversed())
                    .limit(5)
                    .toList();
        } finally {
            if (wav != null) wav.delete();
        }
    }

    public List<ProtectedTrack> getAllProtectedTracks() {
        return trackRepository.findAllByOrderByRegisteredAtDesc();
    }

    // --- Helper Methods ---

    private float[] computeAverageMfcc(List<float[]> frames) {
        if (frames.isEmpty()) return new float[13];
        int dims = frames.get(0).length;
        float[] avg = new float[dims];
        for (float[] frame : frames) {
            for (int d = 0; d < dims; d++) avg[d] += frame[d];
        }
        for (int d = 0; d < dims; d++) avg[d] /= frames.size();
        return avg;
    }

    private String serializeFloatArray(float[] arr) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < arr.length; i++) {
            if (i > 0) sb.append(",");
            sb.append(arr[i]);
        }
        return sb.toString();
    }

    private float[] deserializeFloatArray(String str) {
        if (str == null || str.isBlank()) return new float[13];
        String[] parts = str.split(",");
        float[] arr = new float[parts.length];
        for (int i = 0; i < parts.length; i++) arr[i] = Float.parseFloat(parts[i]);
        return arr;
    }

    private List<Integer> deserializeIntList(String str) {
        if (str == null || str.isBlank()) return List.of();
        return Arrays.stream(str.split(","))
                .map(Integer::parseInt)
                .toList();
    }

    private List<Integer> toIntervals(List<Integer> notes) {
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

    private double cosineSimilarity(float[] vecA, float[] vecB) {
        double dot = 0.0, normA = 0.0, normB = 0.0;
        // Start at index 1 to drop MFCC[0] (loudness/volume energy bias)
        for (int i = 1; i < Math.min(vecA.length, vecB.length); i++) {
            dot += vecA[i] * vecB[i];
            normA += vecA[i] * vecA[i];
            normB += vecB[i] * vecB[i];
        }
        return (normA == 0 || normB == 0) ? 0.0 : dot / (Math.sqrt(normA) * Math.sqrt(normB));
    }

    private String classifyCatalogMatch(double melody, double timbre) {
        if (melody >= 85.0 && timbre >= 85.0) return "DIRECT_COPY";
        if (melody >= 80.0 && timbre < 45.0) return "MELODIC_PLAGIARISM";
        if (timbre >= 85.0) return "TIMBRE_OR_SAMPLE_MATCH";
        if (melody >= 60.0 || timbre >= 60.0) return "MODERATE_SIMILARITY";
        return "NO_MATCH";
    }

    private double round(double val) {
        return Math.round(val * 100.0) / 100.0;
    }
}
