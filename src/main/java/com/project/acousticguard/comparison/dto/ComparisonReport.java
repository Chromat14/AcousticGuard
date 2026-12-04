package com.project.acousticguard.comparison.dto;

import java.util.List;

public record ComparisonReport(
        Long reportId,
        double melodySimilarityPercent,
        double timbreSimilarityPercent,
        double originalBpm,
        double suspectBpm,
        String verdict,
        String aiSummary,
        List<MatchedSegment> matchedSegments
) {}
