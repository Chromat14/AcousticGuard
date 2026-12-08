package com.project.acousticguard.audio.controller;

import com.project.acousticguard.audio.dto.AudioFeatures;
import com.project.acousticguard.audio.dto.SingleTrackAnalysisDto;
import com.project.acousticguard.audio.entity.SingleTrackHistory;
import com.project.acousticguard.audio.repository.SingleTrackHistoryRepository;
import com.project.acousticguard.audio.service.AudioPreprocessingService;
import com.project.acousticguard.audio.service.FeatureExtractionService;
import com.project.acousticguard.audio.service.FileStorageService;
import com.project.acousticguard.audio.service.YoutubeAudioService;
import com.project.acousticguard.auth.entity.AppUser;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/audio")
@CrossOrigin(origins = "http://localhost:5173")
public class UploadTestController {

    private final FileStorageService storageService;
    private final AudioPreprocessingService preprocessingService;
    private final YoutubeAudioService youtubeAudioService;
    private final FeatureExtractionService extractionService;
    private final SingleTrackHistoryRepository singleHistoryRepository;

    public UploadTestController(FileStorageService storageService,
                                AudioPreprocessingService preprocessingService,
                                YoutubeAudioService youtubeAudioService,
                                FeatureExtractionService extractionService,
                                SingleTrackHistoryRepository singleHistoryRepository) {
        this.storageService = storageService;
        this.preprocessingService = preprocessingService;
        this.youtubeAudioService = youtubeAudioService;
        this.extractionService = extractionService;
        this.singleHistoryRepository = singleHistoryRepository;
    }

    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<?> uploadTwoSongs(
            @RequestPart("original") MultipartFile originalSong,
            @RequestPart("suspect") MultipartFile suspectSong) {
        try {
            Path origPath = storageService.saveFile(originalSong);
            Path suspectPath = storageService.saveFile(suspectSong);

            return ResponseEntity.ok(Map.of(
                    "message", "Both audio files uploaded successfully!",
                    "originalSavedAs", origPath.getFileName().toString(),
                    "suspectSavedAs", suspectPath.getFileName().toString(),
                    "originalSizeKB", originalSong.getSize() / 1024,
                    "suspectSizeKB", suspectSong.getSize() / 1024
            ));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @PostMapping(value = "/analyze", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<SingleTrackAnalysisDto> analyzeSingleTrack(
            @RequestPart(value = "file", required = false) MultipartFile file,
            @RequestParam(value = "url", required = false) String youtubeUrl,
            @AuthenticationPrincipal AppUser currentUser) throws Exception {

        File wav = null;
        try {
            String trackName;
            if (file != null && !file.isEmpty()) {
                wav = preprocessingService.convertToStandardWav(file);
                trackName = file.getOriginalFilename();
            } else if (youtubeUrl != null && !youtubeUrl.isBlank()) {
                wav = youtubeAudioService.downloadAndConvertToWav(youtubeUrl);
                trackName = "YouTube (" + extractVideoId(youtubeUrl) + ")";
            } else {
                throw new IllegalArgumentException("Provide either an audio file or a YouTube URL.");
            }

            AudioFeatures features = extractionService.extractFeatures(wav);

            String[] notes = {"C", "C#", "D", "D#", "E", "F", "F#", "G", "G#", "A", "A#", "B"};
            Map<String, Double> chromaMap = new LinkedHashMap<>();
            double[] chroma = features.avgChromaVector();
            for (int i = 0; i < 12; i++) {
                chromaMap.put(notes[i], Math.round(chroma[i] * 1000.0) / 10.0);
            }

            // Persist single-track analysis only for authenticated users
            if (currentUser != null) {
                singleHistoryRepository.save(new SingleTrackHistory(
                        trackName,
                        features.detectedKey(),
                        features.bpm(),
                        features.midiNotes().size(),
                        String.join(", ", features.noteNamesPreview()),
                        currentUser
                ));
            }

            return ResponseEntity.ok(new SingleTrackAnalysisDto(
                    trackName,
                    features.detectedKey(),
                    features.bpm(),
                    features.midiNotes().size(),
                    features.noteNamesPreview(),
                    chromaMap
            ));
        } finally {
            if (wav != null) wav.delete();
        }
    }

    @GetMapping("/analyze/history")
    public ResponseEntity<List<SingleTrackHistory>> getSingleAnalysisHistory(
            @AuthenticationPrincipal AppUser currentUser) {
        return ResponseEntity.ok(singleHistoryRepository.findByOwnerOrderByAnalyzedAtDesc(currentUser));
    }

    private String extractVideoId(String url) {
        if (url.contains("v=")) {
            String part = url.substring(url.indexOf("v=") + 2);
            return part.contains("&") ? part.substring(0, part.indexOf("&")) : part;
        } else if (url.contains("youtu.be/")) {
            String part = url.substring(url.indexOf("youtu.be/") + 9);
            return part.contains("?") ? part.substring(0, part.indexOf("?")) : part;
        }
        return url;
    }
}
