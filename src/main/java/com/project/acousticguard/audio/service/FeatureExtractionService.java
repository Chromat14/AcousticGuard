package com.project.acousticguard.audio.service;

import be.tarsos.dsp.AudioDispatcher;
import be.tarsos.dsp.AudioEvent;
import be.tarsos.dsp.AudioProcessor;
import be.tarsos.dsp.io.jvm.AudioDispatcherFactory;
import be.tarsos.dsp.mfcc.MFCC;
import be.tarsos.dsp.onsets.OnsetHandler;
import be.tarsos.dsp.onsets.PercussionOnsetDetector;
import be.tarsos.dsp.pitch.PitchDetectionHandler;
import be.tarsos.dsp.pitch.PitchProcessor;
import be.tarsos.dsp.util.fft.FFT;
import com.project.acousticguard.audio.dto.AudioFeatures;
import com.project.acousticguard.common.util.NoteConverter;
import org.springframework.stereotype.Service;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

@Service
public class FeatureExtractionService {

    public AudioFeatures extractFeatures(File wavFile) throws Exception {
        int sampleRate = 44100;
        int bufferSize = 2048;
        int overlap = 1024;

        AudioDispatcher dispatcher = AudioDispatcherFactory.fromPipe(
                wavFile.getAbsolutePath(), sampleRate, bufferSize, overlap);

        List<Integer> midiNotes = new ArrayList<>();
        List<Double> beatTimestamps = new ArrayList<>();
        List<float[]> mfccFrames = new ArrayList<>();
        double[] totalChroma = new double[12];

        // 1. Monophonic Pitch & Musical Note Detection (YIN Algorithm)
        PitchDetectionHandler pitchHandler = (result, audioEvent) -> {
            float pitchInHz = result.getPitch();
            if (pitchInHz != -1 && result.getProbability() > 0.85) {
                int midi = NoteConverter.frequencyToMidi(pitchInHz);
                if (midiNotes.isEmpty() || midiNotes.get(midiNotes.size() - 1) != midi) {
                    midiNotes.add(midi);
                }
            }
        };
        dispatcher.addAudioProcessor(new PitchProcessor(
                PitchProcessor.PitchEstimationAlgorithm.YIN, sampleRate, bufferSize, pitchHandler));

        // 2. Beat / BPM Detection
        OnsetHandler onsetHandler = (time, salience) -> beatTimestamps.add(time);
        dispatcher.addAudioProcessor(new PercussionOnsetDetector(
                sampleRate, bufferSize, onsetHandler, 45, 3));

        // 3. 13-Band MFCC (Timbre Fingerprint)
        MFCC mfcc = new MFCC(bufferSize, sampleRate, 13, 40, 133.33f, 8000f);
        dispatcher.addAudioProcessor(mfcc);

        // 4. Polyphonic 12-Bin FFT Chromagram + MFCC Frame Collector
        FFT fft = new FFT(bufferSize);
        float[] fftBuffer = new float[bufferSize * 2];
        float[] amplitudes = new float[bufferSize / 2];

        dispatcher.addAudioProcessor(new AudioProcessor() {
            @Override
            public boolean process(AudioEvent audioEvent) {
                mfccFrames.add(mfcc.getMFCC().clone());

                // Fold FFT spectrum magnitudes into 12 musical pitch classes (C..B)
                float[] audioBuffer = audioEvent.getFloatBuffer();
                System.arraycopy(audioBuffer, 0, fftBuffer, 0, Math.min(audioBuffer.length, bufferSize));
                fft.forwardTransform(fftBuffer);
                fft.modulus(fftBuffer, amplitudes);

                for (int bin = 1; bin < amplitudes.length; bin++) {
                    double freq = fft.binToHz(bin, sampleRate);
                    if (freq >= 65.41 && freq <= 1046.5) { // C2 to C6 musical range
                        int midi = NoteConverter.frequencyToMidi((float) freq);
                        if (midi >= 0) {
                            totalChroma[midi % 12] += amplitudes[bin];
                        }
                    }
                }
                return true;
            }

            @Override
            public void processingFinished() {}
        });

        dispatcher.run();

        // Normalize 12-bin chroma vector so volume differences don't skew harmony comparison
        double[] normalizedChroma = normalizeVector(totalChroma);
        double estimatedBpm = calculateBpm(beatTimestamps);
        String detectedKey = NoteConverter.detectHybridKey(midiNotes, normalizedChroma);
        List<String> notePreview = NoteConverter.toNoteNamesPreview(midiNotes, 32);

        return new AudioFeatures(midiNotes, notePreview, detectedKey, estimatedBpm, mfccFrames, normalizedChroma);
    }

    private double[] normalizeVector(double[] vec) {
        double norm = 0.0;
        for (double v : vec) norm += v * v;
        norm = Math.sqrt(norm);
        if (norm == 0) return vec;
        double[] normalized = new double[vec.length];
        for (int i = 0; i < vec.length; i++) normalized[i] = vec[i] / norm;
        return normalized;
    }

    private double calculateBpm(List<Double> beats) {
        if (beats.size() < 2) return 0.0;

        List<Double> cleanBeats = new ArrayList<>();
        cleanBeats.add(beats.get(0));
        for (int i = 1; i < beats.size(); i++) {
            if (beats.get(i) - cleanBeats.get(cleanBeats.size() - 1) >= 0.25) {
                cleanBeats.add(beats.get(i));
            }
        }

        if (cleanBeats.size() < 2) return 0.0;

        double totalInterval = 0.0;
        int validIntervals = 0;
        for (int i = 1; i < cleanBeats.size(); i++) {
            double interval = cleanBeats.get(i) - cleanBeats.get(i - 1);
            if (interval <= 1.5) {
                totalInterval += interval;
                validIntervals++;
            }
        }

        if (validIntervals == 0) return 0.0;
        double bpm = 60.0 / (totalInterval / validIntervals);

        while (bpm < 70) bpm *= 2;
        while (bpm > 160) bpm /= 2;

        return Math.round(bpm);
    }
}
