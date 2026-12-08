package com.project.acousticguard.comparison.controller;

import com.project.acousticguard.audio.dto.AudioFeatures;
import com.project.acousticguard.audio.service.AudioPreprocessingService;
import com.project.acousticguard.audio.service.FeatureExtractionService;
import com.project.acousticguard.audio.service.YoutubeAudioService;
import com.project.acousticguard.auth.entity.AppUser;
import com.project.acousticguard.comparison.dto.ComparisonReport;
import com.project.acousticguard.comparison.entity.ComparisonHistory;
import com.project.acousticguard.comparison.repository.ComparisonHistoryRepository;
import com.project.acousticguard.comparison.service.AiExplanationService;
import com.project.acousticguard.comparison.service.SimilarityEngineService;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.util.List;

@RestController
@RequestMapping("/api/v1/audio")
@CrossOrigin(origins = "http://localhost:5173")
public class AudioComparisonController {

    private final AudioPreprocessingService preprocessingService;
    private final YoutubeAudioService youtubeAudioService;
    private final FeatureExtractionService extractionService;
    private final SimilarityEngineService similarityService;
    private final AiExplanationService aiExplanationService;
    private final ComparisonHistoryRepository historyRepository;

    public AudioComparisonController(
            AudioPreprocessingService preprocessingService,
            YoutubeAudioService youtubeAudioService,
            FeatureExtractionService extractionService,
            SimilarityEngineService similarityService,
            AiExplanationService aiExplanationService,
            ComparisonHistoryRepository historyRepository) {
        this.preprocessingService = preprocessingService;
        this.youtubeAudioService = youtubeAudioService;
        this.extractionService = extractionService;
        this.similarityService = similarityService;
        this.aiExplanationService = aiExplanationService;
        this.historyRepository = historyRepository;
    }

    @PostMapping(value = "/compare", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ComparisonReport> compareSongs(
            @RequestPart(value = "original", required = false) MultipartFile originalFile,
            @RequestPart(value = "suspect", required = false) MultipartFile suspectFile,
            @RequestParam(value = "originalUrl", required = false) String originalUrl,
            @RequestParam(value = "suspectUrl", required = false) String suspectUrl,
            @AuthenticationPrincipal AppUser currentUser) throws Exception {

        File origWav = null;
        File suspectWav = null;
        try {
            String origName;
            if (originalFile != null && !originalFile.isEmpty()) {
                origWav = preprocessingService.convertToStandardWav(originalFile);
                origName = originalFile.getOriginalFilename();
            } else if (originalUrl != null && !originalUrl.isBlank()) {
                origWav = youtubeAudioService.downloadAndConvertToWav(originalUrl);
                origName = "YouTube (" + extractVideoId(originalUrl) + ")";
            } else {
                throw new IllegalArgumentException("Provide either an original audio file or a YouTube URL.");
            }

            String suspectName;
            if (suspectFile != null && !suspectFile.isEmpty()) {
                suspectWav = preprocessingService.convertToStandardWav(suspectFile);
                suspectName = suspectFile.getOriginalFilename();
            } else if (suspectUrl != null && !suspectUrl.isBlank()) {
                suspectWav = youtubeAudioService.downloadAndConvertToWav(suspectUrl);
                suspectName = "YouTube (" + extractVideoId(suspectUrl) + ")";
            } else {
                throw new IllegalArgumentException("Provide either a suspect audio file or a YouTube URL.");
            }

            AudioFeatures origFeatures = extractionService.extractFeatures(origWav);
            AudioFeatures suspectFeatures = extractionService.extractFeatures(suspectWav);

            ComparisonReport rawReport = similarityService.compareTracks(origFeatures, suspectFeatures);

            String summary = aiExplanationService.generateSummary(
                    rawReport.melodySimilarityPercent(),
                    rawReport.timbreSimilarityPercent(),
                    rawReport.originalBpm(),
                    rawReport.suspectBpm(),
                    rawReport.verdict(),
                    rawReport.matchedSegments().size()
            );

            Long reportId = null;
            if (currentUser != null) {
                ComparisonHistory saved = historyRepository.save(new ComparisonHistory(
                        origName,
                        suspectName,
                        rawReport.melodySimilarityPercent(),
                        rawReport.timbreSimilarityPercent(),
                        rawReport.originalBpm(),
                        rawReport.suspectBpm(),
                        rawReport.verdict(),
                        rawReport.matchedSegments().size(),
                        summary,
                        currentUser
                ));
                reportId = saved.getId();
            }

            ComparisonReport finalReport = new ComparisonReport(
                    reportId,
                    rawReport.melodySimilarityPercent(),
                    rawReport.timbreSimilarityPercent(),
                    rawReport.originalBpm(),
                    rawReport.suspectBpm(),
                    rawReport.originalKey(),
                    rawReport.suspectKey(),
                    rawReport.originalNotesPreview(),
                    rawReport.suspectNotesPreview(),
                    rawReport.verdict(),
                    summary,
                    rawReport.matchedSegments()
            );

            return ResponseEntity.ok(finalReport);
        } finally {
            if (origWav != null) origWav.delete();
            if (suspectWav != null) suspectWav.delete();
        }
    }

    @GetMapping("/history")
    public ResponseEntity<List<ComparisonHistory>> getHistory(@AuthenticationPrincipal AppUser currentUser) {
        return ResponseEntity.ok(historyRepository.findByOwnerOrderByComparedAtDesc(currentUser));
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
