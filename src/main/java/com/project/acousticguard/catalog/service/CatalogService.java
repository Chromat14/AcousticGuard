package com.project.acousticguard.catalog.service;

import com.project.acousticguard.audio.dto.AudioFeatures;
import com.project.acousticguard.audio.service.AudioPreprocessingService;
import com.project.acousticguard.audio.service.FeatureExtractionService;
import com.project.acousticguard.auth.entity.AppUser;
import com.project.acousticguard.auth.entity.Role;
import com.project.acousticguard.catalog.dto.CatalogMatchDto;
import com.project.acousticguard.catalog.entity.ProtectedTrack;
import com.project.acousticguard.catalog.repository.ProtectedTrackRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.nio.file.Files;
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

    // 1. Register an original copyrighted track linked to the authenticated owner
    public ProtectedTrack registerTrack(String title, String artistName, MultipartFile audioFile, AppUser owner) throws Exception {
        File wav = null;
        try {
            wav = preprocessingService.convertToStandardWav(audioFile);
            AudioFeatures features = extractionService.extractFeatures(wav);

            String serializedNotes = features.midiNotes().stream()
                    .limit(600)
                    .map(String::valueOf)
                    .collect(Collectors.joining(","));

            float[] mfccStats = computeMfccStats(features.mfccFrames());
            String serializedMfcc = serializeFloatArray(mfccStats);

            ProtectedTrack track = new ProtectedTrack(
                    title,
                    artistName,
                    audioFile.getOriginalFilename(),
                    features.bpm(),
                    serializedNotes,
                    serializedMfcc,
                    owner
            );
            return trackRepository.save(track);
        } finally {
            if (wav != null) Files.deleteIfExists(wav.toPath());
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
            float[] suspectMfccStats = computeMfccStats(suspectFeatures.mfccFrames());

            List<CatalogMatchDto> results = new ArrayList<>();

            for (ProtectedTrack ref : allTracks) {
                List<Integer> refNotes = deserializeIntList(ref.getSerializedMidiNotes());
                List<Integer> refIntervals = toIntervals(refNotes);
                float[] refMfccStats = deserializeFloatArray(ref.getSerializedAvgMfcc());

                double melodySim = calculateDtwSimilarity(refIntervals, suspectIntervals);
                double timbreSim = Math.max(0.0, cosineSimilarity(refMfccStats, suspectMfccStats) * 100.0);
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

            return results.stream()
                    .sorted(Comparator.comparingDouble(CatalogMatchDto::overallRiskScore).reversed())
                    .limit(5)
                    .toList();
        } finally {
            if (wav != null) Files.deleteIfExists(wav.toPath());
        }
    }

    public List<ProtectedTrack> getAllProtectedTracks() {
        return trackRepository.findAllByOrderByRegisteredAtDesc();
    }

    public List<ProtectedTrack> getUserProtectedTracks(AppUser owner) {
        return trackRepository.findByOwnerOrderByRegisteredAtDesc(owner);
    }

    public void deleteTrack(Long trackId, AppUser currentUser) {
        ProtectedTrack track = trackRepository.findById(trackId)
                .orElseThrow(() -> new IllegalArgumentException("Protected track not found."));

        boolean isOwner = track.getOwner() != null && track.getOwner().getId().equals(currentUser.getId());
        boolean isAdmin = currentUser.getRole() == Role.ADMIN;

        if (!isOwner && !isAdmin) {
            throw new AccessDeniedException("You can only delete tracks registered to your own vault.");
        }
        trackRepository.delete(track);
    }

    // --- Shared 24-Dim MFCC Stats (12 Means + 12 StdDevs of MFCC[1..12]) ---

    private float[] computeMfccStats(List<float[]> frames) {
        int bands = 12;
        float[] features = new float[bands * 2];
        if (frames.isEmpty()) return features;

        for (float[] frame : frames) {
            for (int b = 0; b < bands; b++) features[b] += frame[b + 1];
        }
        for (int b = 0; b < bands; b++) features[b] /= frames.size();

        for (float[] frame : frames) {
            for (int b = 0; b < bands; b++) {
                float diff = frame[b + 1] - features[b];
                features[bands + b] += diff * diff;
            }
        }
        for (int b = 0; b < bands; b++) {
            features[bands + b] = (float) Math.sqrt(features[bands + b] / frames.size());
        }
        return features;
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
        if (str == null || str.isBlank()) return new float[24];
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

    private double cosineSimilarity(float[] vecA, float[] vecB) {
        double dot = 0.0, normA = 0.0, normB = 0.0;
        int len = Math.min(vecA.length, vecB.length);
        for (int i = 0; i < len; i++) {
            dot += vecA[i] * vecB[i];
            normA += vecA[i] * vecA[i];
            normB += vecB[i] * vecB[i];
        }
        return (normA == 0 || normB == 0) ? 0.0 : dot / (Math.sqrt(normA) * Math.sqrt(normB));
    }

    private String classifyCatalogMatch(double melody, double timbre) {
        if (melody >= 85.0 && timbre >= 85.0) return "HIGH_ACOUSTIC_SIMILARITY";
        if (melody >= 80.0 && timbre < 45.0) return "HIGH_MELODIC_SIMILARITY";
        if (timbre >= 85.0) return "TIMBRE_OR_SAMPLE_MATCH";
        if (melody >= 60.0 || timbre >= 60.0) return "MODERATE_SIMILARITY";
        return "NO_SIGNIFICANT_SIMILARITY";
    }

    private double round(double val) {
        return Math.round(val * 100.0) / 100.0;
    }
}
