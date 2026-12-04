package com.project.acousticguard.audio.dto;

import java.util.List;
import java.util.Map;

public record SingleTrackAnalysisDto(
        String fileName,
        String detectedKey,
        double bpm,
        int totalDetectedNotes,
        List<String> noteNamesPreview,
        Map<String, Double> pitchClassDistribution
) {}
