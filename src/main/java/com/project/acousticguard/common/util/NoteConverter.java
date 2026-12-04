package com.project.acousticguard.common.util;

public class NoteConverter {
    private static final String[] NOTE_NAMES = {
            "C", "C#", "D", "D#", "E", "F", "F#", "G", "G#", "A", "A#", "B"
    };

    public static int frequencyToMidi(float hz) {
        if (hz <= 0) return -1;
        return (int) Math.round(69 + 12 * (Math.log(hz / 440.0) / Math.log(2)));
    }

    public static String midiToNoteName(int midiNote) {
        if (midiNote < 0) return "REST";
        int octave = (midiNote / 12) - 1;
        return NOTE_NAMES[midiNote % 12] + octave;
    }
}
