package com.project.acousticguard.catalog.dto;

public record CatalogMatchDto(
        Long trackId,
        String title,
        String artistName,
        double melodySimilarityPercent,
        double timbreSimilarityPercent,
        double overallRiskScore,
        String verdict
) {}
