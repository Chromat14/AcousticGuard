package com.project.acousticguard.audio.dto;

import java.util.List;

public record AudioFeatures(
        List<Integer> midiNotes,
        double bpm,
        List<float[]> mfccFrames
) {}
