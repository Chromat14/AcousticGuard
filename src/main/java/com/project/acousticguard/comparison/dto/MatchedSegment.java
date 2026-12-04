package com.project.acousticguard.comparison.dto;

public record MatchedSegment(
        double origStartSec,
        double origEndSec,
        double suspectStartSec,
        double suspectEndSec,
        double confidenceScore
) {}
