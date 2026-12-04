package com.project.acousticguard.comparison.dto;

import java.util.List;

public record ComparisonReport(
        Long reportId,
        double melodySimilarityPercent,
        double timbreSimilarityPercent,
        double originalBpm,
        double suspectBpm,
        String originalKey,
        String suspectKey,
        List<String> originalNotesPreview,
        List<String> suspectNotesPreview,
        String verdict,
        String aiSummary,
        List<MatchedSegment> matchedSegments
) {}
