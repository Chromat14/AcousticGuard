package com.project.acousticguard.audio.dto;

import java.util.List;

public record AudioFeatures(
        List<Integer> midiNotes,
        List<String> noteNamesPreview,
        String detectedKey,
        double bpm,
        List<float[]> mfccFrames,
        double[] avgChromaVector
) {}
