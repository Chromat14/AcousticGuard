package com.project.acousticguard.common.util;

import java.util.List;

public class NoteConverter {
    private static final String[] NOTE_NAMES = {
            "C", "C#", "D", "D#", "E", "F", "F#", "G", "G#", "A", "A#", "B"
    };

    // Krumhansl-Schmuckler Major & Minor pitch-class tonal profiles
    private static final double[] MAJOR_PROFILE = {6.35, 2.23, 3.48, 2.33, 4.38, 4.09, 2.52, 5.19, 2.39, 3.66, 2.29, 2.88};
    private static final double[] MINOR_PROFILE = {6.33, 2.68, 3.52, 5.38, 2.60, 3.53, 2.54, 4.75, 3.98, 2.69, 3.34, 3.17};

    public static int frequencyToMidi(float hz) {
        if (hz <= 0) return -1;
        return (int) Math.round(69 + 12 * (Math.log(hz / 440.0) / Math.log(2)));
    }

    public static String midiToNoteName(int midiNote) {
        if (midiNote < 0) return "REST";
        int octave = (midiNote / 12) - 1;
        return NOTE_NAMES[midiNote % 12] + octave;
    }

    public static List<String> toNoteNamesPreview(List<Integer> midiNotes, int maxNotes) {
        return midiNotes.stream()
                .filter(n -> n >= 0)
                .limit(maxNotes)
                .map(NoteConverter::midiToNoteName)
                .toList();
    }

    public static String detectMusicalKey(List<Integer> midiNotes) {
        if (midiNotes == null || midiNotes.size() < 5) return "Unknown";

        double[] pitchClassCounts = new double[12];
        for (int midi : midiNotes) {
            if (midi >= 0) {
                pitchClassCounts[midi % 12]++;
            }
        }
        return detectKeyFromChroma(pitchClassCounts);
    }

    public static String detectHybridKey(List<Integer> midiNotes, double[] chromaEnergy) {
        double[] combined = new double[12];
        int validNotes = 0;

        if (midiNotes != null) {
            for (int midi : midiNotes) {
                if (midi >= 0) {
                    combined[midi % 12] += 1.0;
                    validNotes++;
                }
            }
        }

        // Blend 70% clean YIN pitch-class distribution + 30% polyphonic Chroma energy
        if (validNotes > 0) {
            for (int i = 0; i < 12; i++) {
                combined[i] = (combined[i] / validNotes) * 0.70;
            }
        }
        if (chromaEnergy != null && chromaEnergy.length >= 12) {
            double chromaWeight = (validNotes >= 5) ? 0.30 : 1.0;
            for (int i = 0; i < 12; i++) {
                combined[i] += chromaEnergy[i] * chromaWeight;
            }
        }

        return detectKeyFromChroma(combined);
    }

    public static String detectKeyFromChroma(double[] pitchClassEnergy) {
        if (pitchClassEnergy == null || pitchClassEnergy.length < 12) return "Unknown";

        double bestCorrelation = Double.NEGATIVE_INFINITY;
        String bestKey = "Unknown";

        for (int root = 0; root < 12; root++) {
            double majorCorr = correlateProfile(pitchClassEnergy, MAJOR_PROFILE, root);
            if (majorCorr > bestCorrelation) {
                bestCorrelation = majorCorr;
                bestKey = NOTE_NAMES[root] + " Major";
            }

            double minorCorr = correlateProfile(pitchClassEnergy, MINOR_PROFILE, root);
            if (minorCorr > bestCorrelation) {
                bestCorrelation = minorCorr;
                bestKey = NOTE_NAMES[root] + " Minor";
            }
        }
        return bestKey;
    }

    // True Pearson correlation (mean-centered) so minor profiles don't dominate by raw sum
    private static double correlateProfile(double[] counts, double[] profile, int rootShift) {
        double meanCounts = 0.0;
        double meanProfile = 0.0;
        for (int i = 0; i < 12; i++) {
            meanCounts += counts[i];
            meanProfile += profile[i];
        }
        meanCounts /= 12.0;
        meanProfile /= 12.0;

        double numerator = 0.0;
        double denomCounts = 0.0;
        double denomProfile = 0.0;

        for (int i = 0; i < 12; i++) {
            double diffC = counts[(i + rootShift) % 12] - meanCounts;
            double diffP = profile[i] - meanProfile;
            numerator += diffC * diffP;
            denomCounts += diffC * diffC;
            denomProfile += diffP * diffP;
        }

        double denom = Math.sqrt(denomCounts * denomProfile);
        return (denom == 0) ? 0.0 : numerator / denom;
    }
}
